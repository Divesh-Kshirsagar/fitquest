"""app_config: the runtime-configurable backend URL (Android Gate D)

Revision ID: 0005
Revises: 0004
Create Date: 2026-10-14

Additive: one table, one seeded row, one read policy. It is read by the Android
app over PostgREST as the `anon` role and is never read by this API.

- ``key`` is `text` PRIMARY KEY because the Android client filters on it
  (``?key=eq.backend_base_url``); ``value`` is `text` NOT NULL because it is
  selected (``&select=value``). PostgREST answers with a JSON array, so the
  client needs real columns, not a name/value JSON blob.
- ``updated_at`` defaults to NOW() so an operator's update is self-documenting.
- The seeded row is the production Railway host. It is inserted with
  ``ON CONFLICT (key) DO NOTHING``: re-running must never overwrite a value an
  operator has already chosen.
- The CHECK requires an ``https://`` prefix. Like the pgvector steps in 0003,
  every RLS/policy/grant operation is PostgreSQL-only: this migration also runs
  on SQLite, where the test suite executes ``upgrade head`` and ``downgrade
  base``.

The table is deliberately NOT in ``SQLModel.metadata`` — nothing in this API
queries it — so ``alembic revision --autogenerate`` would read it as a removed
table and emit ``drop_table('app_config')``. Do not accept that; write the next
revision by hand instead.

Before applying this, check that ``public.app_config`` does not already exist.
If someone created it by hand (the Supabase SQL Editor path), ``op.create_table``
fails loudly with a duplicate-table error rather than diverging silently; the
remediation is to reconcile the existing table with the definition below and
``alembic stamp 0005``.
"""

from typing import Sequence, Union

from alembic import op
import sqlalchemy as sa

# revision identifiers, used by Alembic.
revision: str = "0005"
down_revision: Union[str, None] = "0004"
branch_labels: Union[str, Sequence[str], None] = None
depends_on: Union[str, Sequence[str], None] = None

BACKEND_BASE_URL_KEY = "backend_base_url"
BACKEND_BASE_URL_VALUE = "https://fitquestv1-production.up.railway.app/"

# The same prefix test as `value ~ '^https://'`, in the one spelling that also
# parses on SQLite. On PostgreSQL the two accept exactly the same values — a
# case-sensitive `https://` prefix, no other pattern characters. (SQLite's LIKE
# is case-insensitive for ASCII, so that dialect is slightly more permissive;
# it is the test path, not the deployed one.) The real validation is
# BackendUrlPolicy inside the APK; this is a guardrail against an obvious
# mistake such as a cleartext or non-URL value, not a URL parser.
_HTTPS_CHECK = "value LIKE 'https://%'"


def upgrade() -> None:
    is_postgresql = op.get_bind().dialect.name == "postgresql"

    op.create_table(
        "app_config",
        sa.Column("key", sa.Text(), nullable=False),
        sa.Column("value", sa.Text(), nullable=False),
        sa.Column(
            "updated_at",
            sa.DateTime(timezone=True),
            nullable=False,
            server_default=sa.text("NOW()" if is_postgresql else "CURRENT_TIMESTAMP"),
        ),
        sa.PrimaryKeyConstraint("key", name="pk_app_config"),
        sa.CheckConstraint(_HTTPS_CHECK, name="ck_app_config_value_https"),
    )

    # Literals rather than bind parameters, so `upgrade head --sql` (offline)
    # renders this too. Both values are module constants with no quotes in them,
    # and nothing here is ever read from settings or user input.
    op.execute(
        "INSERT INTO app_config (key, value) VALUES "
        f"('{BACKEND_BASE_URL_KEY}', '{BACKEND_BASE_URL_VALUE}') "
        "ON CONFLICT (key) DO NOTHING"
    )

    if is_postgresql:
        op.execute("ALTER TABLE public.app_config ENABLE ROW LEVEL SECURITY")

        # Supabase's default ACL on `public` hands anon/authenticated arwdDxtm
        # on every newly created table, so without this a new table would carry
        # INSERT/UPDATE/DELETE grants the client must never have. RLS with only
        # a SELECT policy already denies those writes; revoking the unused
        # grants as well makes the denial explicit at the privilege layer, so a
        # later policy edit cannot quietly re-open a write path.
        op.execute(
            "REVOKE ALL PRIVILEGES ON TABLE public.app_config "
            "FROM anon, authenticated"
        )
        op.execute("GRANT SELECT ON TABLE public.app_config TO anon, authenticated")

        # The only policy. No INSERT/UPDATE/DELETE policy exists, so those are
        # denied for every non-owner role. FORCE ROW LEVEL SECURITY is
        # deliberately not set: it would subject the owner — the role the
        # dashboard and SQL editor use — to this SELECT-only policy and lock the
        # operator out of maintaining the row. `service_role` and `postgres`
        # keep their privileges for the same reason: they are the trusted
        # server-side roles, and the value is public anyway.
        op.execute(
            "CREATE POLICY app_config_public_read ON public.app_config "
            "FOR SELECT TO anon, authenticated USING (true)"
        )


def downgrade() -> None:
    # The seeded row goes with the table, which is what a downgrade means here:
    # the value is a URL, not data. Its policies and grants are dropped with it,
    # so no explicit REVOKE or DROP POLICY is needed.
    op.drop_table("app_config")
