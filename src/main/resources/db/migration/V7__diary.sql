-- V7: food diary
--
-- Each entry stores the nutrition used at the time of logging (snapshot,
-- spec 6.1), so history never changes when a food is edited or removed.
-- food_id / recipe_id / portion_id are links only: ON DELETE SET NULL keeps
-- the entry. After deletion the entry still shows food_name + portion_label.
--
-- Meaning of quantity / amount / portion_label:
--   portion unit : quantity = 1.5, portion_label = '1 roti', amount = 375 (g)
--   plain grams  : quantity = amount = 200, portion_label = 'g'  (or 'ml')
--   recipe       : quantity = servings, portion_label = 'serving', amount NULL

CREATE TABLE diary_entries (
    id            bigint       GENERATED ALWAYS AS IDENTITY PRIMARY KEY,
    user_id       uuid         NOT NULL REFERENCES users (id) ON DELETE CASCADE,
    entry_date    date         NOT NULL,
    meal          text         NOT NULL,
    food_id       bigint       REFERENCES foods (id)         ON DELETE SET NULL,
    recipe_id     bigint       REFERENCES recipes (id)       ON DELETE SET NULL,
    portion_id    bigint       REFERENCES food_portions (id) ON DELETE SET NULL,
    quantity      numeric(8,2) NOT NULL,
    amount        numeric(9,2),
    food_name     text         NOT NULL,                  -- snapshot
    portion_label text         NOT NULL,                  -- snapshot
    kcal          numeric(8,2) NOT NULL,                  -- snapshot
    protein_g     numeric(7,2),                           -- snapshot, NULL = unknown
    carbs_g       numeric(7,2),
    fat_g         numeric(7,2),
    created_at    timestamptz  NOT NULL DEFAULT now(),
    updated_at    timestamptz  NOT NULL DEFAULT now(),
    CONSTRAINT diary_entries_meal_check CHECK (meal IN ('BREAKFAST', 'LUNCH', 'DINNER', 'SNACK')),
    CONSTRAINT diary_entries_quantity_positive CHECK (quantity > 0),
    CONSTRAINT diary_entries_amount_positive   CHECK (amount IS NULL OR amount > 0),
    CONSTRAINT diary_entries_nutrition_check   CHECK (
        kcal >= 0 AND protein_g >= 0 AND carbs_g >= 0 AND fat_g >= 0),
    CONSTRAINT diary_entries_food_xor_recipe   CHECK (food_id IS NULL OR recipe_id IS NULL)
);
-- Day view and day totals.
CREATE INDEX idx_diary_entries_user_date   ON diary_entries (user_id, entry_date);
-- "Recent foods" chips.
CREATE INDEX idx_diary_entries_user_recent ON diary_entries (user_id, created_at DESC);
-- Make ON DELETE SET NULL cheap when many foods are removed at once.
CREATE INDEX idx_diary_entries_food    ON diary_entries (food_id)    WHERE food_id    IS NOT NULL;
CREATE INDEX idx_diary_entries_recipe  ON diary_entries (recipe_id)  WHERE recipe_id  IS NOT NULL;
CREATE INDEX idx_diary_entries_portion ON diary_entries (portion_id) WHERE portion_id IS NOT NULL;

ALTER TABLE diary_entries ENABLE ROW LEVEL SECURITY;
