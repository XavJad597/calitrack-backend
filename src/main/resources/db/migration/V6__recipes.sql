-- V6: recipes (servings only; cooked yield is post-MVP)
--
-- Recipe nutrition = sum of ingredient nutrition / servings.
-- Ingredients keep a nutrition snapshot (spec 3.4), so a recipe does not
-- silently change when a food is edited, and still works when the food is
-- removed (e.g. an OFF product dropped by a full re-import): food_id becomes
-- NULL, the snapshot stays.

CREATE TABLE recipes (
    id         bigint       GENERATED ALWAYS AS IDENTITY PRIMARY KEY,
    user_id    uuid         NOT NULL REFERENCES users (id) ON DELETE CASCADE,
    name       text         NOT NULL,
    servings   numeric(6,2) NOT NULL,
    created_at timestamptz  NOT NULL DEFAULT now(),
    updated_at timestamptz  NOT NULL DEFAULT now(),
    CONSTRAINT recipes_name_not_blank CHECK (btrim(name) <> ''),
    CONSTRAINT recipes_servings_positive CHECK (servings > 0)
);
CREATE INDEX idx_recipes_user ON recipes (user_id);

CREATE TABLE recipe_ingredients (
    id         bigint       GENERATED ALWAYS AS IDENTITY PRIMARY KEY,
    recipe_id  bigint       NOT NULL REFERENCES recipes (id) ON DELETE CASCADE,
    food_id    bigint       REFERENCES foods (id) ON DELETE SET NULL,
    portion_id bigint       REFERENCES food_portions (id) ON DELETE SET NULL,
    quantity   numeric(8,2) NOT NULL,                  -- e.g. 2 (x "1 roti")
    amount     numeric(9,2) NOT NULL,                  -- total grams / ml
    sort_order smallint     NOT NULL DEFAULT 0,
    -- snapshot of this ingredient's nutrition for `amount`
    food_name  text         NOT NULL,
    kcal       numeric(8,2) NOT NULL,
    protein_g  numeric(7,2),
    carbs_g    numeric(7,2),
    fat_g      numeric(7,2),
    CONSTRAINT recipe_ingredients_quantity_positive CHECK (quantity > 0),
    CONSTRAINT recipe_ingredients_amount_positive   CHECK (amount > 0),
    CONSTRAINT recipe_ingredients_nutrition_check   CHECK (
        kcal >= 0 AND protein_g >= 0 AND carbs_g >= 0 AND fat_g >= 0)
);
CREATE INDEX idx_recipe_ingredients_recipe  ON recipe_ingredients (recipe_id);
-- Make ON DELETE SET NULL cheap when many foods are removed at once.
CREATE INDEX idx_recipe_ingredients_food    ON recipe_ingredients (food_id)    WHERE food_id    IS NOT NULL;
CREATE INDEX idx_recipe_ingredients_portion ON recipe_ingredients (portion_id) WHERE portion_id IS NOT NULL;

ALTER TABLE recipes            ENABLE ROW LEVEL SECURITY;
ALTER TABLE recipe_ingredients ENABLE ROW LEVEL SECURITY;
