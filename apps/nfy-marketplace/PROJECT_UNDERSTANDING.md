# Project Understanding Document (PUD) — Skin Marketplace & Game Integration

> **Target Audience:** App/Game Frontend Developers and Backend Service Developers  
> **Purpose:** Universal blueprint defining how an external game or application integrates with this marketplace platform to let players use, view, and equip purchased skins using their Wallet Account ID.

---

## 1. System Overview

This repository hosts an NFT skin marketplace platform. 

* In this marketplace, every user is identified by their on-chain **Wallet Account ID** (e.g. `0x123...abc`).
* In your game/application, players have their own user accounts.
* To bridge the two systems, your backend simply needs to associate each player with their **Wallet ID**, query the marketplace API for skins owned by that wallet, and track which skin the player has currently equipped.
* **No Web3 / Smart Contract Coding Required:** The game team does not need to write Solidity, manage gas, or interact directly with the blockchain. All interactions happen through standard REST endpoints and database models.

```text
┌────────────────────────────────────────────────────────┐
│                   Game / App Client                    │
│   (Player wardrobe / inventory screen, 2D/3D preview)  │
└───────────────────────────┬────────────────────────────┘
                            │
               Standard REST API Calls
               (Auth Bearer / Session)
                            │
                            ▼
┌────────────────────────────────────────────────────────┐
│                  Game Backend Server                   │
│   • Player Model (stores wallet_id)                    │
│   • Applied Skins Model (stores equipped skin)         │
│   • Exposes /skins, /skins/applied, /skins/apply       │
└───────────────────────────┬────────────────────────────┘
                            │
            Queries Owned Skins by Wallet ID
                            │
                            ▼
┌────────────────────────────────────────────────────────┐
│                Marketplace API Service                 │
│   • GET /nft/owner/:walletAddress                      │
│   • GET /nft/:skinId                                   │
└────────────────────────────────────────────────────────┘
```

---

## 2. Identity & Database Requirements

### 2.1 Player / User Table Update

The backend team needs to store the player's wallet identity on the main user/player table.

| Field | Type | Description | Constraints |
|---|---|---|---|
| `wallet_id` (or `wallet_address`) | String (`VARCHAR(42)`) | The player's public wallet address from the marketplace. | Unique, lowercase |
| `wallet_linked_at` | Timestamp | When the player connected this wallet to their game account. | Optional |

**Database Migration Example:**
```sql
ALTER TABLE players
  ADD COLUMN wallet_id VARCHAR(42) UNIQUE,
  ADD COLUMN wallet_linked_at TIMESTAMP WITH TIME ZONE;

CREATE INDEX idx_players_wallet_id ON players(wallet_id);
```

---

### 2.2 Applied Skin Persistence: `player_applied_skins` Table

Do not store mutable image URLs in player profiles. Instead, store the active skin ID in an applied skins table. This allows easy expansion into multiple equipment slots (e.g., `default`, `head`, `body`, `weapon`).

| Field | Type | Description |
|---|---|---|
| `id` | UUID / ID | Unique record identifier. |
| `player_id` | Foreign Key (`players.id`) | Reference to the player. |
| `slot` | String (e.g. `VARCHAR(50)`) | Equip slot (default: `'default'`). |
| `skin_id` | String (`VARCHAR(64)`) | The unique ID of the skin (matches token ID from marketplace). |
| `applied_at` | Timestamp | Timestamp when the skin was equipped. |
| `updated_at` | Timestamp | Timestamp when last updated. |

**Unique Constraint:** A player may have only one equipped skin per slot:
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
```

---

## 3. API Endpoints Specification

### 3.1 Endpoints the Game Backend Provides to the Game Client

#### 1. `GET /api/v1/player/skins`
Returns all skins owned by the authenticated player and indicates whether each skin is currently applied.

* **Auth:** Player session (Bearer Token / JWT)
* **Response (200 OK):**
```json
{
  "success": true,
  "data": [
    {
      "skinId": "1",
      "name": "Desert Camo",
      "rarity": "RARE",
      "thumbnailUrl": "https://gateway.pinata.cloud/ipfs/Qm.../image.png",
      "assetUrl": "https://gateway.pinata.cloud/ipfs/Qm.../skin1.png",
      "slot": "default",
      "isApplied": true
    },
    {
      "skinId": "7",
      "name": "Neon Ronin",
      "rarity": "EPIC",
      "thumbnailUrl": "https://gateway.pinata.cloud/ipfs/Qm.../image.png",
      "assetUrl": "https://gateway.pinata.cloud/ipfs/Qm.../skin7.png",
      "slot": "default",
      "isApplied": false
    }
  ]
}
```

---

#### 2. `GET /api/v1/player/skins/applied`
Fetches the player's currently equipped skin(s). Used on game startup or character loading.

* **Auth:** Player session (Bearer Token / JWT)
* **Response (200 OK):**
```json
{
  "success": true,
  "data": {
    "slot": "default",
    "skinId": "1",
    "name": "Desert Camo",
    "assetUrl": "https://gateway.pinata.cloud/ipfs/Qm.../skin1.png",
    "appliedAt": "2026-11-04T12:00:00Z"
  }
}
```
*Note:* If no custom skin is equipped, `data` is `null` (app renders the default character model).

---

#### 3. `PUT /api/v1/player/skins/apply`
Applies a purchased skin to a slot.

* **Auth:** Player session
* **Request Body:**
```json
{
  "skinId": "7",
  "slot": "default"
}
```
* **Backend Processing Logic:**
  1. Look up player's `wallet_id`.
  2. Verify that the player's wallet currently holds `skinId` `"7"` (via marketplace lookup).
  3. If verified, upsert into `player_applied_skins` for `(player_id, slot)`.
  4. If not owned, reject with `403 Forbidden` (`{"error": "Skin not owned"}`).
* **Response (200 OK):**
```json
{
  "success": true,
  "message": "Skin equipped successfully",
  "data": {
    "slot": "default",
    "skinId": "7"
  }
}
```

---

#### 4. `DELETE /api/v1/player/skins/apply`
Unequips the skin from the specified slot, returning the player to the default game skin.

* **Auth:** Player session
* **Query Params:** `?slot=default`
* **Response (200 OK):**
```json
{
  "success": true,
  "message": "Skin unequipped"
}
```

---

### 3.2 Endpoints the Game Backend Calls on the Marketplace API

The marketplace provides lightweight REST endpoints for read operations. No blockchain nodes or private keys needed:

| Marketplace Endpoint | Method | Purpose |
|---|---|---|
| `/nft/owner/:walletAddress` | `GET` | Fetches all skin IDs owned by a wallet address. |
| `/nft/:skinId` | `GET` | Fetches visual metadata, image URLs, and current owner for a skin. |

---

## 4. Frontend & Mobile App Requirements

The app/frontend developer needs to build the user interface for browsing and equipping skins:

### 4.1 Wardrobe / Locker UI
1. **Skin Grid:** Display all skins fetched from `GET /api/v1/player/skins`.
2. **Visual Badging:**
   - Clearly highlight the currently **"Equipped"** skin.
   - Show an **"Equip"** button on unequipped skins.
   - Show an **"Unequip"** button on the equipped skin.
3. **Default Skin Tile:**
   - Always allow selecting the "Default Game Skin" (calls unequip).
4. **Empty State:**
   - If no skins are owned: *"You don't own any marketplace skins yet. Visit the Marketplace to get new skins."*
   - If no wallet is linked: *"Connect your marketplace account to access your skins."*

### 4.2 Asset Loading & Fallback Resilience
- The asset URL returned in the API is a direct HTTPS URL.
- **Graceful Fallback:** If a skin texture fails to download or render, the client must automatically fall back to the default built-in game appearance without crashing the game.

---

## 5. Ownership Verification & Marketplace Sync Rules

Skins bought on the marketplace are transferable. A player can sell or transfer their skin at any time.

* **Rule 1 — Ownership is authoritative:** A player can only equip or wear a skin if their linked `wallet_id` currently owns it.
* **Rule 2 — Auto-Unequip on Sale/Transfer:**
  - When a player starts a session or requests their inventory, the backend checks the owned skins list.
  - If the player previously equipped Skin #7, but now Skin #7 is no longer in their wallet (e.g., they sold it on the marketplace), the backend automatically clears the entry from `player_applied_skins`.
  - The game client then renders the default skin.

---

## 6. Implementation Summary

| Team | Responsibilities |
|---|---|
| **Backend Developer** | 1. Add `wallet_id` column to `players` table.<br>2. Create `player_applied_skins` table.<br>3. Implement endpoints: `/skins`, `/skins/applied`, `/skins/apply`, `/skins/remove`.<br>4. Integrate with marketplace `/nft/owner/:wallet` to verify ownership before applying. |
| **Frontend/App Developer** | 1. Create the Wardrobe/Locker screen.<br>2. Display owned skins with preview, rarity tags, and status badges.<br>3. Handle Equip/Unequip button actions.<br>4. Apply asset to game character with fallback to default appearance. |
