-- V4: food catalogue
--
-- One table for every source (see docs/ERD.md):
--   OFF       Open Food Facts product (filtered import, delta sync, live fallback)
--   SEED      curated Surinamese dishes + USDA generic foods
--   COMMUNITY shared product added after an unknown barcode scan ("community, unverified")
--   CUSTOM    private food of one user
-- Nutrition is always per 100 g or per 100 ml (basis).
--
-- Keep this table lean: the OFF import can add hundreds of thousands of rows
-- and Supabase's free plan has 500 MB. No images, no raw OFF JSON, no per-row
-- attribution text (attribution is derived from `source`).

CREATE TABLE foods (
    id                     bigint       GENERATED ALWAYS AS IDENTITY PRIMARY KEY,
    source                 text         NOT NULL,
    name                   text         NOT NULL,
    brand                  text,
    barcode                text,                       -- for OFF this is the OFF product code
    basis                  text         NOT NULL DEFAULT 'G',
    kcal_per_100           numeric(7,2) NOT NULL,      -- OFF products without kcal are never stored as OFF rows
    protein_per_100        numeric(6,2),               -- NULL = unknown, shown as "-"
    carbs_per_100          numeric(6,2),
    fat_per_100            numeric(6,2),
    owner_id               uuid         REFERENCES users (id) ON DELETE CASCADE,    -- CUSTOM only
    created_by             uuid         REFERENCES users (id) ON DELETE SET NULL,   -- COMMUNITY: survives account deletion
    verified               boolean      NOT NULL DEFAULT false,  -- meaningful for COMMUNITY ("unverified" badge)
    external_id            text,                       -- ids that are not barcodes (e.g. USDA fdcId)
    external_last_modified timestamptz,                -- OFF last_modified_t: update only if newer
    synced_at              timestamptz,                -- when we imported / fetched it
    -- OFF only: key + revision of the selected front image, e.g. 'front_en.4'.
    -- No image is stored. The app builds the URL (needs the barcode too):
    --   https://images.openfoodfacts.org/images/products/<folder>/<image_ref>.<100|200|400|full>.jpg
    -- <folder> = barcode left-padded to 13 digits, split 3/3/3/rest (343/566/076/8163).
    -- Kept here because the revision is only available during the (expensive) import.
    -- Images are CC BY-SA: show attribution wherever one is displayed.
    image_ref              text,
    off_pushed_at          timestamptz,                -- COMMUNITY: when pushed to OFF (stretch goal); NULL = not pushed
    created_at             timestamptz  NOT NULL DEFAULT now(),
    updated_at             timestamptz  NOT NULL DEFAULT now(),

    CONSTRAINT foods_source_check CHECK (source IN ('OFF', 'SEED', 'COMMUNITY', 'CUSTOM')),
    CONSTRAINT foods_basis_check  CHECK (basis IN ('G', 'ML')),
    CONSTRAINT foods_name_not_blank CHECK (btrim(name) <> ''),

    -- Sanity ranges. The OFF import must validate and skip bad rows
    -- (counted in off_sync_runs.rows_skipped) so one bad row cannot fail a batch.
    CONSTRAINT foods_kcal_range    CHECK (kcal_per_100    BETWEEN 0 AND 1000),
    CONSTRAINT foods_protein_range CHECK (protein_per_100 BETWEEN 0 AND 100),
    CONSTRAINT foods_carbs_range   CHECK (carbs_per_100   BETWEEN 0 AND 100),
    CONSTRAINT foods_fat_range     CHECK (fat_per_100     BETWEEN 0 AND 100),

    -- Ownership / identity rules per source.
    CONSTRAINT foods_owner_only_custom  CHECK ((source = 'CUSTOM') = (owner_id IS NOT NULL)),
    CONSTRAINT foods_off_needs_barcode  CHECK (source <> 'OFF' OR barcode IS NOT NULL),
    CONSTRAINT foods_custom_no_barcode  CHECK (source <> 'CUSTOM' OR barcode IS NULL),

    -- Full (not partial) unique constraint: the OFF import relies on
    --   INSERT ... ON CONFLICT (barcode, source) DO UPDATE ... WHERE <OFF version is newer>
    -- Rows without a barcode never conflict (NULLs are distinct).
    CONSTRAINT foods_barcode_source_key UNIQUE (barcode, source)
);

-- Fuzzy search on our own database only (never search the OFF API):
--   SELECT name FROM foods WHERE name % 'rotie' ORDER BY similarity(name, 'rotie') DESC LIMIT 5;
CREATE INDEX idx_foods_name_trgm  ON foods USING gin (name gin_trgm_ops);
-- A user's private foods, and cleanup when a creator deletes their account.
CREATE INDEX idx_foods_owner      ON foods (owner_id)   WHERE owner_id   IS NOT NULL;
CREATE INDEX idx_foods_created_by ON foods (created_by) WHERE created_by IS NOT NULL;

ALTER TABLE foods ENABLE ROW LEVEL SECURITY;
