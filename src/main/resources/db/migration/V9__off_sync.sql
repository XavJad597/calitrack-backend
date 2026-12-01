-- V9: Open Food Facts sync bookkeeping
--
-- OFF publishes a nightly full export plus daily delta files
-- (static.openfoodfacts.org/data/delta/index.txt, last 14 days, imported in
-- alphabetical order; each file name holds the first/last change timestamps).
-- Deltas never report deleted products - only a full import removes them.

CREATE TABLE off_sync_runs (
    id            bigint      GENERATED ALWAYS AS IDENTITY PRIMARY KEY,
    kind          text        NOT NULL,                -- FULL | DELTA
    file_name     text        NOT NULL,
    status        text        NOT NULL DEFAULT 'RUNNING',
    started_at    timestamptz NOT NULL DEFAULT now(),
    finished_at   timestamptz,
    changes_from  timestamptz,                         -- DELTA: first change in file (from file name)
    changes_to    timestamptz,                         -- DELTA: last change in file; used to detect a gap > 14 days
    rows_read     int         NOT NULL DEFAULT 0,
    rows_inserted int         NOT NULL DEFAULT 0,
    rows_updated  int         NOT NULL DEFAULT 0,
    rows_skipped  int         NOT NULL DEFAULT 0,      -- no kcal, other country, not newer, invalid values
    error         text,
    CONSTRAINT off_sync_runs_kind_check   CHECK (kind IN ('FULL', 'DELTA')),
    CONSTRAINT off_sync_runs_status_check CHECK (status IN ('RUNNING', 'DONE', 'FAILED'))
);
-- A delta file is imported once (running or done). A FAILED attempt can be
-- retried. FULL runs reuse the same export file name, so they are not unique.
CREATE UNIQUE INDEX idx_off_sync_runs_delta_once ON off_sync_runs (file_name)
    WHERE kind = 'DELTA' AND status IN ('RUNNING', 'DONE');

-- Cache for the live barcode fallback. OFF allows ~15 product reads/min per
-- IP, and all app users share the backend's IP, so ask OFF once and remember.
-- Found products with kcal are stored in foods (source 'OFF') instead.
CREATE TABLE barcode_lookups (
    barcode    text        PRIMARY KEY,
    status     text        NOT NULL,                   -- NOT_FOUND | INCOMPLETE
    prefill    jsonb,                                  -- INCOMPLETE: what OFF had, to pre-fill the S09 form
    checked_at timestamptz NOT NULL DEFAULT now(),     -- ask OFF again after N days
    CONSTRAINT barcode_lookups_status_check CHECK (status IN ('NOT_FOUND', 'INCOMPLETE'))
);

ALTER TABLE off_sync_runs   ENABLE ROW LEVEL SECURITY;
ALTER TABLE barcode_lookups ENABLE ROW LEVEL SECURITY;
