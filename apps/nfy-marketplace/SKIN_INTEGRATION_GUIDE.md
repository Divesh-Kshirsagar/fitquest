# Skin Integration Guide — App & Backend Implementation

> **Target Audience:** App/Game Developers (Frontend & Mobile) and Backend Developers  
> **Objective:** Everything needed to display bought skins in the app, let players apply or remove skins, update player database models, and connect with the marketplace via the player's Wallet ID.  
> **Note:** No smart contract or Web3/blockchain expertise is required. All interactions are handled via standard REST APIs and database records.

---

## 1. Overview & Concept

This platform is a marketplace where players purchase digital skins. 

* **Account Identifier:** On this marketplace, every player is identified by their **`wallet_id`** (e.g. `0x1234...abcd`).
* **Game/App Integration:** The game backend maps its existing player account to this `wallet_id`.
* **The Goal:** 
  1. Store the player's `wallet_id` in the game database.
  2. Query available skins purchased by that `wallet_id`.
  3. Store which skin is currently equipped/applied by the player.
  4. Expose clean endpoints for the game/app frontend to list, equip, and unequip skins.

```text
┌──────────────────────────────────────────────────────────┐
│                   Player / App Client                    │
│   (Displays Skin Inventory, Apply/Remove Buttons, 3D/2D) │
└────────────────────────────┬─────────────────────────────┘
                             │
                      REST API Calls
                             │
                             ▼
┌──────────────────────────────────────────────────────────┐
│                   Game / App Backend                     │
│   • Player Table (with wallet_id)                        │
│   • Applied Skin Table (active skin selection)           │
│   • Endpoints: /skins, /applied-skin (PUT/DELETE)        │
└──────────────┬────────────────────────────▲──────────────┘
               │                            │
   Fetches owned skins by wallet_id         │ (Syncs ownership)
               │                            │
               ▼                            │
┌──────────────────────────────────────────────────────────┐
│              Marketplace API Service                     │
│   • GET /nft/owner/:wallet                               │
│   • GET /nft/:skinId                                     │
└──────────────────────────────────────────────────────────┘
```

---

## 2. Database Changes (Backend)

The game backend needs to update its database schema to link players to their marketplace identity and persist applied skins.

### 2.1 Update Player / User Table

Add a `wallet_id` (or `wallet_address`) field to your existing user/player table:

| Field Name | Type | Constraints | Description |
|---|---|---|---|
| `wallet_id` | `VARCHAR(42)` / `String` | `UNIQUE`, `NULLABLE` or `INDEXED` | The player's marketplace wallet account ID (lowercase hex string). |
| `wallet_linked_at` | `TIMESTAMP` | `NULLABLE` | Timestamp when the player linked their wallet. |

**SQL Example:**
```sql
ALTER TABLE players 
  ADD COLUMN wallet_id VARCHAR(42) UNIQUE,
  ADD COLUMN wallet_linked_at TIMESTAMP WITH TIME ZONE;

CREATE INDEX idx_players_wallet_id ON players(wallet_id);
```

---

### 2.2 New Table: `player_applied_skins`

Persist the skin currently equipped by a player. Keeping this in a dedicated table allows supporting single or multiple equip slots (e.g., `character`, `weapon`, `background`, or just `default`).

| Field Name | Type | Constraints | Description |
|---|---|---|---|
| `id` | `UUID` / `BIGINT` | `PRIMARY KEY` | Unique record ID. |
| `player_id` | `UUID` / `BIGINT` | `FOREIGN KEY` (`players.id`), `NOT NULL` | The player who equipped the skin. |
| `slot` | `VARCHAR(50)` | `NOT NULL`, default: `'default'` | Slot category (e.g. `default`, `avatar`, `weapon`). |
| `skin_id` | `VARCHAR(64)` | `NOT NULL` | The unique ID of the skin (matches token ID from marketplace). |
| `applied_at` | `TIMESTAMP` | `NOT NULL`, default: `NOW()` | Timestamp when equipped. |
| `updated_at` | `TIMESTAMP` | `NOT NULL` | Timestamp when last updated. |

**Unique Constraint:** A player can only have **one** active skin per slot:
```sql
CREATE TABLE player_applied_skins (
    id UUID PRIMARY KEY DEFAULT gen_random_uuid(),
    player_id UUID NOT NULL REFERENCES players(id) ON DELETE CASCADE,
    slot VARCHAR(50) NOT NULL DEFAULT 'default',
    skin_id VARCHAR(64) NOT NULL,
    applied_at TIMESTAMP WITH TIME ZONE DEFAULT NOW(),
    updated_at TIMESTAMP WITH TIME ZONE DEFAULT NOW(),
    CONSTRAINT uq_player_slot UNIQUE (player_id, slot)
);

CREATE INDEX idx_applied_skins_player ON player_applied_skins(player_id);
```

*(Note: If your game only has a single global skin with no slots, you can alternatively add an `applied_skin_id` column directly to the `players` table).*

---

## 3. Endpoints the Game Backend Must Provide to the App

These are the REST endpoints your game backend exposes to the mobile app or frontend client.

### 3.1 Get Player Skins Inventory
**`GET /api/v1/player/skins`**

Returns all skins purchased and currently owned by the authenticated player, with their visual assets and applied status.

* **Headers:** `Authorization: Bearer <player_jwt_token>`
* **Response (200 OK):**
```json
{
  "success": true,
  "data": [
    {
      "skinId": "1",
      "name": "Desert Warrior",
      "rarity": "RARE",
      "thumbnailUrl": "https://gateway.pinata.cloud/ipfs/Qm.../image.png",
      "assetUrl": "https://gateway.pinata.cloud/ipfs/Qm.../skin1.png",
      "slot": "default",
      "isApplied": true
    },
    {
      "skinId": "4",
      "name": "Cyber Samurai",
      "rarity": "LEGENDARY",
      "thumbnailUrl": "https://gateway.pinata.cloud/ipfs/Qm.../image.png",
      "assetUrl": "https://gateway.pinata.cloud/ipfs/Qm.../skin4.png",
      "slot": "default",
      "isApplied": false
    }
  ]
}
```

---

### 3.2 Get Currently Applied Skin(s)
**`GET /api/v1/player/skins/applied`**

Quick lookup for the game client on launch or when rendering another player in multiplayer.

* **Headers:** `Authorization: Bearer <player_jwt_token>` (or public profile endpoint `/api/v1/players/:id/applied-skin`)
* **Response (200 OK):**
```json
{
  "success": true,
  "data": {
    "slot": "default",
    "skinId": "1",
    "name": "Desert Warrior",
    "assetUrl": "https://gateway.pinata.cloud/ipfs/Qm.../skin1.png",
    "appliedAt": "2026-11-04T12:00:00Z"
  }
}
```
*If no skin is applied:* Returns `data: null` (app falls back to the default game skin).

---

### 3.3 Apply / Equip a Skin
**`PUT /api/v1/player/skins/apply`**

Equips a skin for the player.

* **Headers:** `Authorization: Bearer <player_jwt_token>`
* **Request Body:**
```json
{
  "skinId": "4",
  "slot": "default"
}
```
* **Backend Validation Steps:**
  1. Retrieve player's `wallet_id` from database.
  2. Check marketplace service: Does this `wallet_id` actually own `skinId` "4"?
  3. If **not owned**: Return `403 Forbidden` (`{"error": "You do not own this skin"}`).
  4. If **owned**: Upsert into `player_applied_skins` table.
* **Response (200 OK):**
```json
{
  "success": true,
  "message": "Skin applied successfully",
  "data": {
    "slot": "default",
    "skinId": "4",
    "appliedAt": "2026-11-04T12:15:30Z"
  }
}
```

---

### 3.4 Remove / Unequip a Skin
**`DELETE /api/v1/player/skins/apply`** (or `POST /api/v1/player/skins/remove`)

Unequips the skin from the given slot, reverting the player to the default skin.

* **Headers:** `Authorization: Bearer <player_jwt_token>`
* **Request Body / Query Params:** `?slot=default`
* **Response (200 OK):**
```json
{
  "success": true,
  "message": "Skin removed. Default appearance restored."
}
```

---

## 4. Endpoints the Game Backend Calls (Marketplace Service)

To verify ownership and get skin metadata, the game backend calls the existing Marketplace API.

* **Base URL:** `http://localhost:3001` (Dev) or production marketplace API gateway.

### 4.1 Get All Skins Owned by a Player's Wallet
```http
GET /nft/owner/:walletAddress
```
* **Example:** `GET /nft/owner/0x95222290dd7278aa3ddd389cc1e1d165cc4bafe5`
* **Response:**
```json
{
  "success": true,
  "data": [
    {
      "tokenId": "1",
      "rarity": 1,
      "ipfsCID": "QmXoypizjW3WknFiJnKLwHCnL72vedxjQkDDP1mXWo6uco",
      "tokenURI": "ipfs://Qm.../metadata.json"
    },
    {
      "tokenId": "4",
      "rarity": 3,
      "ipfsCID": "QmZtmD2qtNmR43eDHxNjjg2cqwpw8R130mb2346KLjk2",
      "tokenURI": "ipfs://Qm.../metadata.json"
    }
  ]
}
```

### 4.2 Get Individual Skin Details
```http
GET /nft/:skinId
```
* **Example:** `GET /nft/4`
* **Response:**
```json
{
  "success": true,
  "data": {
    "tokenId": "4",
    "owner": "0x95222290dd7278aa3ddd389cc1e1d165cc4bafe5",
    "rarity": 3,
    "ipfsCID": "QmZtmD2qtNmR43eDHxNjjg2cqwpw8R130mb2346KLjk2",
    "tokenURI": "ipfs://Qm.../metadata.json",
    "listing": null
  }
}
```

---

## 5. Frontend & App UI Requirements

The frontend/mobile app developer needs to build an **In-Game Skin Wardrobe / Locker Interface**.

### 5.1 UI Screens & Elements

1. **Locker / Inventory Screen:**
   - Displays a grid/list of all owned skins fetched from `GET /api/v1/player/skins`.
   - Each skin card shows:
     - Skin thumbnail/preview image (`thumbnailUrl`)
     - Skin name and rarity tag (`COMMON`, `RARE`, `EPIC`, `LEGENDARY`, `MYTHIC`)
     - An **"Equipped"** badge if `isApplied === true`
     - An **"Equip"** button if `isApplied === false`
     - An **"Unequip"** button on the currently equipped skin
   - A **"Default Skin"** card to let the user clear custom skins at any time.

2. **Skin Preview Panel:**
   - Tapping an item previews the asset on the player's model/avatar.
   - Shows action buttons: `[ Apply Skin ]` or `[ Unequip ]`.

3. **Fallback & Loading States:**
   - If a skin asset URL fails to load or download, automatically display the **default built-in game appearance**.
   - If `wallet_id` is not linked, show an empty state: *"No wallet connected. Connect your wallet to access your marketplace skins."*

---

## 6. Ownership Sync & Edge Cases

Because players can sell, transfer, or trade skins on the marketplace, ownership is dynamic:

1. **Player Sells or Transfers an Applied Skin:**
   - If Player A sells Skin #4 on the marketplace, Player A no longer owns Skin #4.
   - **Backend Rule:** Whenever `GET /api/v1/player/skins` or `/api/v1/player/skins/applied` is requested, or at the start of a game session, verify that the applied skin is still present in the list returned by `/nft/owner/:wallet`.
   - If no longer owned: Automatically delete the record from `player_applied_skins` (or mark inactive) and revert the player to default.

2. **Player Purchases a New Skin:**
   - Once the transaction completes on the marketplace, the skin immediately appears in `GET /nft/owner/:wallet`.
   - The player can open their in-game locker and see the new skin ready to equip.

---

## 7. Implementation Checklist

### For Backend Developers:
- [ ] Add `wallet_id` column to `players` table.
- [ ] Create `player_applied_skins` table with unique `(player_id, slot)` constraint.
- [ ] Implement `GET /api/v1/player/skins` (aggregates marketplace `/nft/owner/:wallet` with database state).
- [ ] Implement `GET /api/v1/player/skins/applied`.
- [ ] Implement `PUT /api/v1/player/skins/apply` (checks ownership before saving).
- [ ] Implement `DELETE /api/v1/player/skins/apply` (unequips skin).
- [ ] Add session start sync to automatically unequip any skin that is no longer in the player's wallet.

### For Frontend / App Developers:
- [ ] Build the "Skin Locker / Inventory" UI screen.
- [ ] Call `GET /api/v1/player/skins` to populate available items.
- [ ] Call `PUT /api/v1/player/skins/apply` when user clicks "Equip".
- [ ] Call `DELETE /api/v1/player/skins/apply` when user clicks "Unequip".
- [ ] Display visual badge ("Equipped") on active skin.
- [ ] Implement fallback to default in-game texture/skin if no skin is applied or asset loading fails.

