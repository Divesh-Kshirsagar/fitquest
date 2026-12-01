"""Gate D — migration 0005 round-trips on the test path, both ends pinned.

Why this file exists
--------------------
0005 creates ``app_config``, seeds one row, and is the first migration in this
repository to carry Row Level Security, a policy and grants. None of the three
existing alembic tests looks at any of that: they reach 0005 only incidentally,
through ``upgrade head`` succeeding.

That matters more here than for a plain ``add_column``. The RLS/policy/grant
statements are PostgreSQL-only and are guarded by dialect, so the SQLite path
this suite runs proves the *other* half of the contract: that the table, its
constraints and its seeded row are portable, and that the guard did not leak
PostgreSQL-only DDL into a dialect that cannot parse it. An unguarded
``ALTER TABLE ... ENABLE ROW LEVEL SECURITY``, or a ``CHECK`` written with the
``~`` regex operator, would take down ``upgrade head`` — which runs once, by
hand, against the one database that matters.

The PostgreSQL half is not testable from here: there is no PostgreSQL in the
suite, and tests never open a connection to the live project. It is verified by
the application gate's catalog queries, recorded in the ledger alongside this
file's expectations of the *portable* schema.

Both ends are pinned to explicit revisions (``0005`` and ``0004``) rather than
``head``/``-1``, for the reason recorded in test_rag.py: a relative target
silently re-points when a revision is stacked above this one, and the assertions
then describe the wrong migration.
"""
import os
import subprocess
import sys
from pathlib import Path

import pytest

API_DIR = Path(__file__).resolve().parents[1]

# The revision under test and the one immediately below it.
APP_CONFIG_REVISION = "0005"
APP_CONFIG_PARENT = "0004"

# The schema contract the Android client depends on: it filters on `key`
# (?key=eq.backend_base_url), selects `value`, and PostgREST answers with an
# array — so both have to be real, correctly typed, non-nullable columns.
APP_CONFIG_COLUMNS = {"key", "value", "updated_at"}
APP_CONFIG_KEY = "backend_base_url"
APP_CONFIG_VALUE = "https://fitquestv1-production.up.railway.app/"

# Pre-existing tables, from opposite ends of the chain. 0005's downgrade must
# leave them alone; without this control, a downgrade that dropped the whole
# schema would satisfy every assertion about app_config being gone.
UNRELATED_TABLES = {"user", "runsession", "ragchunk"}


def _run_alembic(db_url: str, *args: str) -> subprocess.CompletedProcess:
    """Run alembic in a subprocess, so it sees this DATABASE_URL and nothing
    the imported test app has already done to its own engine."""
    return subprocess.run(
        [sys.executable, "-m", "alembic", "-c", "alembic.ini", *args],
        cwd=API_DIR,
        env={**os.environ, "DATABASE_URL": db_url},
        capture_output=True,
        text=True,
        timeout=120,
    )


def test_app_config_migration_applies_and_reverts_cleanly(tmp_path):
    from sqlalchemy import create_engine, inspect, text
    from sqlalchemy.exc import IntegrityError

    db_url = f"sqlite:///{(tmp_path / 'app_config_migration.db').as_posix()}"

    # ── Upgrade ──────────────────────────────────────────────────────────────
    upgrade = _run_alembic(db_url, "upgrade", APP_CONFIG_REVISION)
    assert upgrade.returncode == 0, upgrade.stderr

    engine = create_engine(db_url)
    try:
        inspector = inspect(engine)

        assert "app_config" in inspector.get_table_names()
        assert {c["name"] for c in inspector.get_columns("app_config")} == APP_CONFIG_COLUMNS

        # `key` is the arbiter: the client filters on it, and the seed's
        # ON CONFLICT (key) only works because it is the primary key.
        assert set(
            inspector.get_pk_constraint("app_config")["constrained_columns"]
        ) == {"key"}

        # Every column NOT NULL. A nullable `value` would let the row exist and
        # answer the client with nothing, which reads as "no override" rather
        # than as the misconfiguration it is.
        nullability = {
            c["name"]: c["nullable"] for c in inspector.get_columns("app_config")
        }
        assert nullability == {"key": False, "value": False, "updated_at": False}

        with engine.connect() as connection:
            revision = connection.execute(
                text("select version_num from alembic_version")
            ).scalar()
            assert revision == APP_CONFIG_REVISION

            # The seeded row, exactly one of it.
            rows = connection.execute(
                text("select key, value, updated_at from app_config")
            ).all()
            assert len(rows) == 1
            assert rows[0].key == APP_CONFIG_KEY
            assert rows[0].value == APP_CONFIG_VALUE
            # The server default fired. A NULL here would mean the Android app
            # never sees when the row last changed.
            assert rows[0].updated_at is not None

        with engine.begin() as connection:
            # The CHECK is enforced, not decorative: a cleartext or non-URL
            # value cannot be stored, so the row can never be the thing that
            # points every bearer token at `http://`.
            with pytest.raises(IntegrityError):
                connection.execute(
                    text(
                        "insert into app_config (key, value) "
                        "values ('probe_cleartext', 'http://nope.example.com/')"
                    )
                )
            # Positive control: the constraint refuses the bad value, not values.
            connection.execute(
                text(
                    "insert into app_config (key, value) "
                    "values ('probe_ok', 'https://probe.example.com/')"
                )
            )
            # And the primary key is unique, so `key` can never be ambiguous.
            with pytest.raises(IntegrityError):
                connection.execute(
                    text(
                        "insert into app_config (key, value) "
                        f"values ('{APP_CONFIG_KEY}', 'https://other.example.com/')"
                    )
                )
            connection.execute(text("delete from app_config where key like 'probe_%'"))

        # Positive control on the upgrade: it added its table and left the rest
        # of the chain's schema in place.
        assert UNRELATED_TABLES <= set(inspector.get_table_names())
    finally:
        engine.dispose()

    # ── Downgrade ────────────────────────────────────────────────────────────
    downgrade = _run_alembic(db_url, "downgrade", APP_CONFIG_PARENT)
    assert downgrade.returncode == 0, downgrade.stderr

    engine = create_engine(db_url)
    try:
        inspector = inspect(engine)
        assert "app_config" not in inspector.get_table_names()
        # ...and nothing else went with it.
        assert UNRELATED_TABLES <= set(inspector.get_table_names())

        with engine.connect() as connection:
            revision = connection.execute(
                text("select version_num from alembic_version")
            ).scalar()
            assert revision == APP_CONFIG_PARENT
    finally:
        engine.dispose()


def test_re_running_the_upgrade_is_a_no_op(tmp_path):
    """The runbook has an operator type the upgrade command; a retry must be safe.

    Alembic tracks the applied revision, so a second ``upgrade 0005`` finds the
    database already at the target and does nothing — it does not re-create the
    table and does not re-run the seed. That is what makes the command safe to
    re-issue after an ambiguous failure (a dropped connection, a closed
    terminal), which is exactly when someone would.

    Asserted rather than assumed because both failure modes are quiet ones: a
    duplicated table would leave PostgREST with an ambiguous relation, and a
    re-run seed would be the thing that overwrites an operator's value.
    """
    from sqlalchemy import create_engine, inspect, text

    db_url = f"sqlite:///{(tmp_path / 'app_config_rerun.db').as_posix()}"

    first = _run_alembic(db_url, "upgrade", APP_CONFIG_REVISION)
    assert first.returncode == 0, first.stderr

    second = _run_alembic(db_url, "upgrade", APP_CONFIG_REVISION)
    assert second.returncode == 0, second.stderr

    engine = create_engine(db_url)
    try:
        tables = [t for t in inspect(engine).get_table_names() if t == "app_config"]
        assert len(tables) == 1

        with engine.connect() as connection:
            assert connection.execute(
                text("select count(*) from app_config")
            ).scalar() == 1
            assert connection.execute(
                text("select value from app_config where key = :k"),
                {"k": APP_CONFIG_KEY},
            ).scalar() == APP_CONFIG_VALUE
    finally:
        engine.dispose()
