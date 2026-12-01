-- V3: profile (calculation inputs) + nutrition goal history
--
-- A profile row exists only once onboarding is complete, so all calculation
-- inputs are NOT NULL. A user without a profile is sent to onboarding.

CREATE TABLE profiles (
    user_id        uuid          PRIMARY KEY REFERENCES users (id) ON DELETE CASCADE,
    display_name   text,
    sex            text          NOT NULL,             -- used by Mifflin-St Jeor
    date_of_birth  date          NOT NULL,
    height_cm      numeric(4,1)  NOT NULL,
    activity_level text          NOT NULL,             -- factors 1.2 / 1.375 / 1.55 / 1.725 / 1.9
    objective      text          NOT NULL,             -- -500 / 0 / +300 kcal
    updated_at     timestamptz   NOT NULL DEFAULT now(),
    CONSTRAINT profiles_sex_check      CHECK (sex IN ('MALE', 'FEMALE')),
    CONSTRAINT profiles_activity_check CHECK (activity_level IN
        ('SEDENTARY', 'LIGHT', 'MODERATE', 'VERY_ACTIVE', 'EXTRA_ACTIVE')),
    CONSTRAINT profiles_objective_check CHECK (objective IN ('LOSE', 'MAINTAIN', 'GAIN')),
    CONSTRAINT profiles_height_range   CHECK (height_cm BETWEEN 100 AND 250),
    -- 18+ only in the MVP. Backstop for the app-level check; stays true as
    -- time passes, so dump/restore is safe.
    CONSTRAINT profiles_adult CHECK (date_of_birth <= (current_date - interval '18 years')::date)
);

-- History of targets: every change adds a row, the newest row is active.
-- The calorie floor (1,200 female / 1,500 male) depends on the profile, so
-- the app enforces it; the database only guards against nonsense values.
CREATE TABLE nutrition_goals (
    id            bigint       GENERATED ALWAYS AS IDENTITY PRIMARY KEY,
    user_id       uuid         NOT NULL REFERENCES users (id) ON DELETE CASCADE,
    effective_from date        NOT NULL DEFAULT current_date,
    suggested_kcal int         NOT NULL,               -- calculated result
    target_kcal   int          NOT NULL,               -- active target (user may adjust)
    protein_g     int          NOT NULL,
    carbs_g       int          NOT NULL,
    fat_g         int          NOT NULL,
    weight_kg_used numeric(5,1) NOT NULL,              -- input snapshot
    calc_version  text         NOT NULL,               -- e.g. 'MSJ-v1'
    created_at    timestamptz  NOT NULL DEFAULT now(),
    CONSTRAINT nutrition_goals_suggested_range CHECK (suggested_kcal BETWEEN 500 AND 8000),
    CONSTRAINT nutrition_goals_target_range    CHECK (target_kcal    BETWEEN 500 AND 8000),
    CONSTRAINT nutrition_goals_macros_check    CHECK (protein_g >= 0 AND carbs_g >= 0 AND fat_g >= 0)
);
-- Active goal = first row of this index for a user.
CREATE INDEX idx_nutrition_goals_active ON nutrition_goals (user_id, effective_from DESC, id DESC);

ALTER TABLE profiles        ENABLE ROW LEVEL SECURITY;
ALTER TABLE nutrition_goals ENABLE ROW LEVEL SECURITY;
