-- ============================================================================
-- Chill Restaurant Mobile Ordering System
-- Optional Sample Seed Data for Local Development & Testing
-- ============================================================================

INSERT INTO categories (name, slug, description, display_order, is_active)
VALUES
    ('Signature Grills', 'signature-grills', 'Charcoal-grilled platters, ribs, and smoky chicken', 1, TRUE),
    ('Artisan Burgers', 'artisan-burgers', 'Handcrafted gourmet burgers on toasted brioche buns', 2, TRUE),
    ('Rice & Bowls', 'rice-and-bowls', 'Spiced jollof rice, fried rice, and hearty protein bowls', 3, TRUE),
    ('Chilled Drinks', 'chilled-drinks', 'Fresh fruit mocktails, smoothies, and artisanal sodas', 4, TRUE),
    ('Desserts', 'desserts', 'Warm chocolate lava cakes, waffles, and gelato', 5, TRUE)
ON CONFLICT (slug) DO NOTHING;

INSERT INTO food_items (
    category_id, name, slug, description, price, estimated_prep_minutes,
    is_available, is_featured, calories, spicy_level
)
SELECT
    c.id,
    'Smoky Peri-Peri Half Chicken',
    'smoky-peri-peri-half-chicken',
    'Flame-grilled half chicken marinated for 24 hours in our house herb & peri-peri glaze, served with seasoned wedges.',
    8500.00,
    25,
    TRUE,
    TRUE,
    780,
    2
FROM categories c WHERE c.slug = 'signature-grills'
ON CONFLICT (slug) DO NOTHING;

INSERT INTO food_items (
    category_id, name, slug, description, price, estimated_prep_minutes,
    is_available, is_featured, calories, spicy_level
)
SELECT
    c.id,
    'Double Smash Truffle Burger',
    'double-smash-truffle-burger',
    'Two seared prime beef patties, aged cheddar, caramelized onions, crispy shallots, and black truffle aioli on brioche.',
    7200.00,
    18,
    TRUE,
    TRUE,
    840,
    0
FROM categories c WHERE c.slug = 'artisan-burgers'
ON CONFLICT (slug) DO NOTHING;

INSERT INTO food_items (
    category_id, name, slug, description, price, estimated_prep_minutes,
    is_available, is_featured, calories, spicy_level
)
SELECT
    c.id,
    'Firewood Jollof & Grilled Prawns Bowl',
    'firewood-jollof-grilled-prawns-bowl',
    'Classic smoky party jollof rice topped with garlic-butter tiger prawns, sweet fried plantain, and fresh slaw.',
    9800.00,
    22,
    TRUE,
    TRUE,
    690,
    2
FROM categories c WHERE c.slug = 'rice-and-bowls'
ON CONFLICT (slug) DO NOTHING;

INSERT INTO food_items (
    category_id, name, slug, description, price, estimated_prep_minutes,
    is_available, is_featured, calories, spicy_level
)
SELECT
    c.id,
    'Passionfruit & Mint Cooler',
    'passionfruit-mint-cooler',
    'Freshly pressed passionfruit juice infused with muddled garden mint, lime zest, and sparkling water over crushed ice.',
    2800.00,
    8,
    TRUE,
    FALSE,
    140,
    0
FROM categories c WHERE c.slug = 'chilled-drinks'
ON CONFLICT (slug) DO NOTHING;
