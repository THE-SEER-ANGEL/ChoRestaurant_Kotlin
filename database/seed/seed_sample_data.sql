-- ============================================================================
-- Chill Restaurant Mobile Ordering System
-- Optional Sample Seed Data for Local Development & Testing
-- ============================================================================

-- Sample Role Accounts (Password for all 4 local test accounts: ChillPass123!)
-- BCrypt hash below was generated with cost=12 for "ChillPass123!"
INSERT INTO users (email, phone, password_hash, full_name, role, is_active)
VALUES
    ('customer@chillrestaurant.com', '+2348031112233', '$2a$12$R9h/cIPz0gi.URNNX3kh2OPST9/PgBkqquzi.Ss7KIUgO2t0jWMUW', 'Ada Okafor', 'CUSTOMER', TRUE),
    ('staff@chillrestaurant.com', '+2348032223344', '$2a$12$R9h/cIPz0gi.URNNX3kh2OPST9/PgBkqquzi.Ss7KIUgO2t0jWMUW', 'Chef Tunde Bakare', 'STAFF', TRUE),
    ('rider@chillrestaurant.com', '+2348034445566', '$2a$12$R9h/cIPz0gi.URNNX3kh2OPST9/PgBkqquzi.Ss7KIUgO2t0jWMUW', 'Musa Ibrahim', 'RIDER', TRUE),
    ('admin@chillrestaurant.com', '+2348039990000', '$2a$12$R9h/cIPz0gi.URNNX3kh2OPST9/PgBkqquzi.Ss7KIUgO2t0jWMUW', 'Emmanuel Admin', 'ADMIN', TRUE)
ON CONFLICT (email) DO NOTHING;

INSERT INTO customer_profiles (user_id, dietary_preferences, loyalty_points)
SELECT id, 'Medium Spice, Extra Plantain', 240
FROM users WHERE email = 'customer@chillrestaurant.com'
ON CONFLICT (user_id) DO NOTHING;

INSERT INTO carts (user_id)
SELECT id FROM users WHERE email = 'customer@chillrestaurant.com'
ON CONFLICT (user_id) DO NOTHING;

INSERT INTO rider_profiles (user_id, vehicle_type, vehicle_plate_number, availability_status, is_verified, total_deliveries)
SELECT id, 'MOTORBIKE', 'LAG-482-CR', 'AVAILABLE', TRUE, 42
FROM users WHERE email = 'rider@chillrestaurant.com'
ON CONFLICT (user_id) DO NOTHING;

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
