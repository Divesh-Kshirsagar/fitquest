# FitQuest Synthetic Fitness Dataset Simulator

## Overview
Offline synthetic fitness dataset simulator, leakage-safe ML feature engineering pipeline (21 features), near-term disengagement target (`inactive_next_3d`), XGBoost pipeline-validation experiment, and real-telemetry compatibility/export bridge (`userdailyactivity` → ML-ready CSVs).

> ⚠ **This generates SYNTHETIC data.** Nothing in `output/` (or produced by `generator.py` / `features.py` / `target.py` / `xgboost_experiment.py`) is real FitQuest user data. It must **never** be presented as real user data in documentation, reports, metrics, demos, or research claims. Every synthetic row carries `data_source = "synthetic"`.

## Interface
- `generator.py`: `STREAK_MIN_STEPS` (`1000`), `ACTIVE_MINUTES_FLOOR_STEPS` (`1000`), `REST_STEPS_MAX` (`500`), `MAX_STEPS` (`25000`), `DATA_SOURCE` (`"synthetic"`), `COLUMNS`, `PROFILE_SPECS`, `PROFILE_NAMES`, `PROFILE_BY_NAME`, `generate_user_days(profile_name, synthetic_user_id, num_days, seed, start_date)`, `generate_dataset(num_users, num_days, seed, start_date, profiles)`, `write_dataset(rows, output_path)`, `read_dataset(input_path)`, `profile_from_user_id(synthetic_user_id)`, `summarize_dataset(rows)`, `format_summary(summary)`, `main(argv=None)`
- `features.py`: `METADATA_COLUMNS`, `EXCLUDED_METADATA`, `MODEL_FEATURES` (21 features), `OUTPUT_COLUMNS`, `FEATURE_MANIFEST`, `build_features(raw_rows)`, `write_features(rows, output_path)`, `read_features(input_path)`, `write_manifest(output_path, source_path=None)`, `main(argv=None)`
- `target.py`: `TARGET_NAME` (`"inactive_next_3d"`), `TARGET_DESCRIPTION`, `HORIZON_DAYS` (`3`), `INACTIVE_DAYS_REQUIRED` (`2`), `INACTIVE_STEPS_MAX` (`999`), `TRAIN_END`, `VAL_START`, `VAL_END`, `TEST_START`, `SPLIT_NAMES`, `assign_split(day_iso)`, `build_labels(raw_rows)`, `label_for(labels, user_id, day_iso)`, `summarize_labels(raw_rows)`, `format_summary(summary)`, `main(argv=None)`
- `xgboost_experiment.py`: `SEED` (`42`), `NUM_BOOST_ROUND` (`200`), `MODEL_PARAMS`, `SUCCESS_CRITERION_ROC_AUC_DELTA` (`0.05`), `roc_auc`, `average_precision`, `brier_score`, `classification_metrics`, `evaluate_scores`, `select_threshold`, `calibration_table`, `assemble_samples`, `assemble_from_raw`, `load_experiment_data`, `to_xy`, `majority_baseline_scores`, `persistence_scores`, `days_since_active_scores`, `fit_model`, `predict_scores`, `feature_importance`, `run_experiment`, `format_report`, `main(argv=None)`
- `real_telemetry_compat.py`: `REAL_DATA_SOURCE` (`"real"`), `TELEMETRY_FIELDS`, `REQUIRED_TELEMETRY_KEYS`, `telemetry_to_raw_rows(telemetry_rows)`, `verify_feature_compatibility(telemetry_rows)`
- `real_telemetry_export.py`: `SOURCE_TABLE` (`"userdailyactivity"`), `TELEMETRY_COLUMNS`, `DAILY_COLUMNS`, `FEATURE_COLUMNS`, `fetch_telemetry_rows(database_url, table)`, `validate_unique_telemetry(rows)`, `export_dataset(telemetry_rows)`, `feature_matrix(feature_rows)`, `write_raw_telemetry`, `write_daily`, `write_features`, `write_manifest`, `write_outputs`, `main(argv=None)`

## Invariants
- `[generator.py:generate_user_days]` Deterministic for a given seed; preserves the territory ledger `hexes_owned[t] = hexes_owned[t-1] + hexes_captured[t] - hexes_lost[t]` (`>= 0`, `hexes_lost[t] <= hexes_owned[t-1]`), derives `goal_completed` from `steps >= goal_steps`, and guarantees `active_minutes == 0` below `1000` steps and `>= 1` at/above `1000` steps.
- `[features.py:build_features]` Strict no-future-leakage and user-isolation policy: every feature on day `D` uses only days `<= D` of that same user; `MODEL_FEATURES` (21 columns) excludes `synthetic_user_id`, `day`, and `data_source`.
- `[target.py:build_labels]` `inactive_next_3d(D)` reads only `D+1..D+3` of the same user and returns `None` (never imputed) for the last `HORIZON_DAYS` (`3`) days; `assign_split` enforces a 3-day embargo (`2025-05-18..2025-05-20`) between `train` and `val`.
- `[xgboost_experiment.py:fit_model]` Trains strictly on `train` rows with fixed `NUM_BOOST_ROUND = 200` (no early stopping on `val`); `select_threshold` optimizes F1 on `val` only; `_verify_split_integrity` asserts non-overlapping chronological splits and embargo.
- `[real_telemetry_compat.py:telemetry_to_raw_rows]` Densifies calendar gaps between recorded days to zero-step rows, recomputes `streak`, labels `data_source="real"`, and emits `0` for `NULL` optional fields.
- `[real_telemetry_export.py:export_dataset]` Fails loudly on empty input, duplicate `(user_id, activity_date)` keys, or schema drift away from `FEATURE_COLUMNS`, and annotates `densified`, `hexes_lost_known`, and `defense_steps_known` provenance flags.

## Side Effects
- `[generator.py:write_dataset]`, `[features.py:write_features]`, `[features.py:write_manifest]`, `[xgboost_experiment.py:main]`, `[real_telemetry_export.py:write_outputs]` Writes CSV and JSON artifacts under `tools/synthetic_fitness/output/` (git-ignored).
- `[real_telemetry_export.py:fetch_telemetry_rows]` Opens a read-only SQLAlchemy connection to `DATABASE_URL` / `--database-url` to query `userdailyactivity`.

## Verification
- Run: `pytest` (from `apps/api`)

---

## Developer Notes & Usage

### Layout & Scope
- Pure Python standard library for `generator.py`, `features.py`, `target.py`, and `real_telemetry_compat.py`; `xgboost_experiment.py` adds `xgboost`; `real_telemetry_export.py` uses `sqlalchemy` to read `userdailyactivity`.
- Isolated from FastAPI request paths and migrations.
- Companion design reports in this directory: `target_design.md`, `xgboost_experiment.md`, `real_telemetry_gap_analysis.md`, `real_telemetry_export.md`.

### Profiles & Modeling Notes
- Seven profiles (`INACTIVE`, `CASUAL`, `CONSISTENT`, `HIGHLY_ACTIVE`, `LAPSED`, `RETURNING`, `TERRITORY_FOCUSED`) with structural tail/middle gaps for `LAPSED`/`RETURNING`.
- `active_minutes = round(steps * bout_share / cadence)` for `steps >= 1000`, `0` otherwise.

### CLI Commands (run from `apps/api`)
```bash
python tools/synthetic_fitness/generator.py --users 30 --days 180 --seed 42
python tools/synthetic_fitness/features.py
python tools/synthetic_fitness/target.py
python tools/synthetic_fitness/xgboost_experiment.py
python tools/synthetic_fitness/real_telemetry_export.py --out-dir tools/synthetic_fitness/output
```
