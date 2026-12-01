# CaliTrack – database ERD

Source of truth for the Flyway migrations in `src/main/resources/db/migration`.

```mermaid
erDiagram
    users ||--o| profiles : "has"
    users ||--o{ refresh_tokens : "has"
    users ||--o{ password_reset_codes : "requests"
    users ||--o{ nutrition_goals : "has history of"
    users ||--o{ foods : "owns (custom, private)"
    users |o--o{ foods : "created (community)"
    users ||--o{ diary_entries : "logs"
    users ||--o{ weight_measurements : "records"
    users ||--o{ daily_notes : "writes"
    users ||--o{ recipes : "owns"
    foods ||--o{ food_portions : "has local units"
    foods |o--o{ diary_entries : "logged as"
    recipes |o--o{ diary_entries : "logged as"
    recipes ||--|{ recipe_ingredients : "contains"
    foods |o--o{ recipe_ingredients : "used in"
    food_portions |o--o{ recipe_ingredients : "measured in"
    food_portions |o--o{ diary_entries : "measured in"

    users {
        uuid id PK
        text email UK "lower-case unique"
        text password_hash "BCrypt"
        timestamptz created_at
        timestamptz updated_at
    }
    refresh_tokens {
        bigint id PK
        uuid user_id FK "cascade"
        text token_hash UK
        timestamptz expires_at
        timestamptz revoked_at "null = active"
        timestamptz created_at
    }
    password_reset_codes {
        bigint id PK
        uuid user_id FK "cascade"
        text code_hash "6-digit code, hashed"
        smallint attempts
        timestamptz expires_at
        timestamptz used_at
        timestamptz created_at
    }
    profiles {
        uuid user_id PK, FK "1:1, cascade"
        text display_name
        text sex "MALE | FEMALE"
        date date_of_birth "18+ checked in app"
        numeric height_cm
        text activity_level "SEDENTARY..EXTRA_ACTIVE"
        text objective "LOSE | MAINTAIN | GAIN"
        timestamptz updated_at
    }
    nutrition_goals {
        bigint id PK
        uuid user_id FK "cascade"
        date effective_from "latest = active"
        int suggested_kcal "Mifflin-St Jeor result"
        int target_kcal "user may adjust, >= floor"
        int protein_g
        int carbs_g
        int fat_g
        numeric weight_kg_used "input snapshot"
        text calc_version "e.g. MSJ-v1"
        timestamptz created_at
    }
    foods {
        bigint id PK
        text source "OFF | SEED | COMMUNITY | CUSTOM"
        text name "trigram index"
        text brand
        text barcode "OFF code; unique per source"
        text basis "G | ML (per 100)"
        numeric kcal_per_100 "NOT NULL"
        numeric protein_per_100 "nullable"
        numeric carbs_per_100 "nullable"
        numeric fat_per_100 "nullable"
        uuid owner_id FK "CUSTOM only, cascade"
        uuid created_by FK "COMMUNITY, set null"
        boolean verified "false for community"
        text external_id "non-barcode ids only (USDA fdcId)"
        timestamptz external_last_modified "OFF last_modified_t, update only if newer"
        timestamptz synced_at "when we imported or fetched it"
        text image_ref "OFF only: front image key+rev, e.g. front_en.4"
        timestamptz off_pushed_at "COMMUNITY: pushed to OFF, stretch goal"
        timestamptz created_at
        timestamptz updated_at
    }
    food_portions {
        bigint id PK
        bigint food_id FK "cascade"
        text label "1 roti, 1 serving"
        numeric amount "grams or ml"
        boolean is_default
        smallint sort_order
    }
    diary_entries {
        bigint id PK
        uuid user_id FK "cascade"
        date entry_date
        text meal "BREAKFAST | LUNCH | DINNER | SNACK"
        bigint food_id FK "nullable, set null"
        bigint recipe_id FK "nullable, set null"
        bigint portion_id FK "nullable, set null"
        numeric quantity "e.g. 1.5 portions"
        numeric amount "grams/ml total, NULL for recipes"
        text food_name "snapshot"
        text portion_label "snapshot"
        numeric kcal "snapshot"
        numeric protein_g "snapshot"
        numeric carbs_g "snapshot"
        numeric fat_g "snapshot"
        timestamptz created_at
        timestamptz updated_at
    }
    recipes {
        bigint id PK
        uuid user_id FK "cascade"
        text name
        numeric servings "> 0"
        timestamptz created_at
        timestamptz updated_at
    }
    recipe_ingredients {
        bigint id PK
        bigint recipe_id FK "cascade"
        bigint food_id FK "nullable, set null"
        bigint portion_id FK "nullable, set null"
        numeric quantity
        numeric amount "grams/ml total"
        smallint sort_order
        text food_name "snapshot"
        numeric kcal "snapshot"
        numeric protein_g "snapshot"
        numeric carbs_g "snapshot"
        numeric fat_g "snapshot"
    }
    weight_measurements {
        bigint id PK
        uuid user_id FK "cascade"
        date measured_on
        numeric weight_kg "1 decimal"
        text note
        timestamptz created_at
    }
    daily_notes {
        bigint id PK
        uuid user_id FK "cascade"
        date note_date "unique per user"
        text content
        timestamptz updated_at
    }
    off_sync_runs {
        bigint id PK
        text kind "FULL | DELTA"
        text file_name "DELTA: imported once. FULL may repeat"
        text status "RUNNING | DONE | FAILED"
        timestamptz started_at
        timestamptz finished_at
        timestamptz changes_from "DELTA: first change in file name"
        timestamptz changes_to "DELTA: last change, gap check"
        int rows_read
        int rows_inserted
        int rows_updated
        int rows_skipped "no kcal, other country, not newer"
        text error
    }
    barcode_lookups {
        text barcode PK
        text status "NOT_FOUND | INCOMPLETE"
        jsonb prefill "what OFF had, for the S09 form"
        timestamptz checked_at "ask OFF again after N days"
    }
```
