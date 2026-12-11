-- V10: starter SEED foods (generic items, approximate USDA FoodData Central values per 100 g / 100 ml).
-- Curated Surinamese dishes are added in a later migration.

INSERT INTO foods (source, name, basis, kcal_per_100, protein_per_100, carbs_per_100, fat_per_100, verified) VALUES
    ('SEED', 'White rice, cooked',        'G',  130,  2.7, 28.2,   0.3, true),
    ('SEED', 'Brown rice, cooked',        'G',  123,  2.7, 25.6,   1.0, true),
    ('SEED', 'Pasta, cooked',             'G',  158,  5.8, 30.9,   0.9, true),
    ('SEED', 'Oats, rolled, dry',         'G',  379, 13.2, 67.7,   6.5, true),
    ('SEED', 'Bread, white',              'G',  265,  9.0, 49.0,   3.2, true),
    ('SEED', 'Potato, boiled',            'G',   87,  1.9, 20.1,   0.1, true),
    ('SEED', 'Sweet potato, baked',       'G',   90,  2.0, 20.7,   0.2, true),
    ('SEED', 'Cassava, raw',              'G',  160,  1.4, 38.1,   0.3, true),
    ('SEED', 'Plantain, ripe, raw',       'G',  122,  1.3, 31.9,   0.4, true),
    ('SEED', 'Chicken breast, cooked',    'G',  165, 31.0,  0.0,   3.6, true),
    ('SEED', 'Egg, boiled',               'G',  155, 12.6,  1.1,  10.6, true),
    ('SEED', 'Salmon, cooked',            'G',  206, 22.1,  0.0,  12.4, true),
    ('SEED', 'Black beans, cooked',       'G',  132,  8.9, 23.7,   0.5, true),
    ('SEED', 'Banana',                    'G',   89,  1.1, 22.8,   0.3, true),
    ('SEED', 'Apple',                     'G',   52,  0.3, 13.8,   0.2, true),
    ('SEED', 'Avocado',                   'G',  160,  2.0,  8.5,  14.7, true),
    ('SEED', 'Tomato',                    'G',   18,  0.9,  3.9,   0.2, true),
    ('SEED', 'Carrot',                    'G',   41,  0.9,  9.6,   0.2, true),
    ('SEED', 'Yoghurt, plain, whole milk','G',   61,  3.5,  4.7,   3.3, true),
    ('SEED', 'Olive oil',                 'G',  884,  0.0,  0.0, 100.0, true),
    ('SEED', 'Milk, whole',               'ML',  61,  3.2,  4.8,   3.3, true);

INSERT INTO food_portions (food_id, label, amount, is_default, sort_order)
SELECT f.id, v.label, v.amount, true, 0
FROM (VALUES
    ('White rice, cooked',   '1 cup',    158),
    ('Brown rice, cooked',   '1 cup',    195),
    ('Pasta, cooked',        '1 cup',    140),
    ('Bread, white',         '1 slice',   25),
    ('Egg, boiled',          '1 egg',     50),
    ('Banana',               '1 medium', 118),
    ('Apple',                '1 medium', 182),
    ('Avocado',              '1 half',    68),
    ('Olive oil',            '1 tbsp',  13.5),
    ('Milk, whole',          '1 glass',  240)
) AS v (name, label, amount)
JOIN foods f ON f.source = 'SEED' AND f.name = v.name;
