-- V5: local portion units per food ("1 roti" = 250 g, "1 serving" = 200 g)
--
-- `amount` is grams or millilitres, following foods.basis. Plain g / ml are
-- implicit units in the app and do not need a row here.
-- For OFF foods the sync job replaces all portions of a food on every update
-- (they come from OFF's serving size).

CREATE TABLE food_portions (
    id         bigint       GENERATED ALWAYS AS IDENTITY PRIMARY KEY,
    food_id    bigint       NOT NULL REFERENCES foods (id) ON DELETE CASCADE,
    label      text         NOT NULL,
    amount     numeric(8,2) NOT NULL,
    is_default boolean      NOT NULL DEFAULT false,
    sort_order smallint     NOT NULL DEFAULT 0,
    CONSTRAINT food_portions_label_not_blank CHECK (btrim(label) <> ''),
    CONSTRAINT food_portions_amount_positive CHECK (amount > 0),
    CONSTRAINT food_portions_food_label_key  UNIQUE (food_id, label)
);
-- At most one default portion per food.
CREATE UNIQUE INDEX idx_food_portions_one_default ON food_portions (food_id) WHERE is_default;

ALTER TABLE food_portions ENABLE ROW LEVEL SECURITY;
