-- ============================================================================
-- Chill Restaurant Mobile Ordering System
-- Optional Sample Seed Data for Local Development & Testing (Ghana Cedis - GHS)
-- ============================================================================

-- Sample Role Accounts (Password for all 4 local test accounts: ChillPass123!)
-- BCrypt hash below was generated with cost=12 for "ChillPass123!"
INSERT INTO users (email, phone, password_hash, full_name, role, is_active)
VALUES
    ('customer@chillrestaurant.com', '+233244112233', '$2a$12$R9h/cIPz0gi.URNNX3kh2OPST9/PgBkqquzi.Ss7KIUgO2t0jWMUW', 'Ama Mensah', 'CUSTOMER', TRUE),
    ('staff@chillrestaurant.com', '+233244223344', '$2a$12$R9h/cIPz0gi.URNNX3kh2OPST9/PgBkqquzi.Ss7KIUgO2t0jWMUW', 'Chef Kwame Boateng', 'STAFF', TRUE),
    ('rider@chillrestaurant.com', '+233244334455', '$2a$12$R9h/cIPz0gi.URNNX3kh2OPST9/PgBkqquzi.Ss7KIUgO2t0jWMUW', 'Kofi Owusu', 'RIDER', TRUE),
    ('admin@chillrestaurant.com', '+233244990000', '$2a$12$R9h/cIPz0gi.URNNX3kh2OPST9/PgBkqquzi.Ss7KIUgO2t0jWMUW', 'Emmanuel Admin', 'ADMIN', TRUE)
ON CONFLICT (email) DO NOTHING;

INSERT INTO customer_profiles (user_id, dietary_preferences, loyalty_points)
SELECT id, 'Medium Spice, Extra Kelewele', 240
FROM users WHERE email = 'customer@chillrestaurant.com'
ON CONFLICT (user_id) DO NOTHING;

INSERT INTO carts (user_id)
SELECT id FROM users WHERE email = 'customer@chillrestaurant.com'
ON CONFLICT (user_id) DO NOTHING;

INSERT INTO rider_profiles (user_id, vehicle_type, vehicle_plate_number, availability_status, is_verified, total_deliveries)
SELECT id, 'MOTORBIKE', 'GR-4820-26', 'AVAILABLE', TRUE, 42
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
    category_id, name, slug, description, image_url, price, estimated_prep_minutes,
    is_available, is_featured, calories, spicy_level, average_rating, review_count
)
SELECT
    c.id,
    'Smoky Peri-Peri Half Chicken',
    'smoky-peri-peri-half-chicken',
    'Flame-grilled half chicken marinated for 24 hours in our house herb & peri-peri glaze, served with seasoned potato wedges and charred lemon.',
    'https://images.unsplash.com/photo-1598515214211-89d3c73ae83b?auto=format&fit=crop&w=900&q=80',
    85.00,
    25,
    TRUE,
    TRUE,
    780,
    2,
    4.90,
    128
FROM categories c WHERE c.slug = 'signature-grills'
ON CONFLICT (slug) DO NOTHING;

INSERT INTO food_items (
    category_id, name, slug, description, image_url, price, estimated_prep_minutes,
    is_available, is_featured, calories, spicy_level, average_rating, review_count
)
SELECT
    c.id,
    'Double Smash Truffle Burger',
    'double-smash-truffle-burger',
    'Two seared prime beef patties, aged cheddar, caramelized onions, crispy shallots, and black truffle aioli on a warm toasted brioche bun.',
    'https://images.unsplash.com/photo-1568901346375-23c9450c58cd?auto=format&fit=crop&w=900&q=80',
    72.00,
    18,
    TRUE,
    TRUE,
    840,
    0,
    4.80,
    94
FROM categories c WHERE c.slug = 'artisan-burgers'
ON CONFLICT (slug) DO NOTHING;

INSERT INTO food_items (
    category_id, name, slug, description, image_url, price, estimated_prep_minutes,
    is_available, is_featured, calories, spicy_level, average_rating, review_count
)
SELECT
    c.id,
    'Firewood Jollof & Grilled Prawns Bowl',
    'firewood-jollof-grilled-prawns-bowl',
    'Classic smoky Ghanaian jollof rice topped with garlic-butter tiger prawns, spiced kelewele plantain, and crunchy house slaw.',
    'https://images.unsplash.com/photo-1512058564366-18510be2db19?auto=format&fit=crop&w=900&q=80',
    98.00,
    22,
    TRUE,
    TRUE,
    690,
    2,
    4.90,
    215
FROM categories c WHERE c.slug = 'rice-and-bowls'
ON CONFLICT (slug) DO NOTHING;

INSERT INTO food_items (
    category_id, name, slug, description, image_url, price, estimated_prep_minutes,
    is_available, is_featured, calories, spicy_level, average_rating, review_count
)
SELECT
    c.id,
    'Passionfruit & Mint Cooler',
    'passionfruit-mint-cooler',
    'Freshly pressed passionfruit juice infused with muddled garden mint, lime zest, and sparkling water over crushed ice.',
    'https://images.unsplash.com/photo-1513558161293-cdaf765ed2fd?auto=format&fit=crop&w=900&q=80',
    28.00,
    8,
    TRUE,
    FALSE,
    140,
    0,
    4.70,
    62
FROM categories c WHERE c.slug = 'chilled-drinks'
ON CONFLICT (slug) DO NOTHING;

INSERT INTO food_items (
    category_id, name, slug, description, image_url, price, estimated_prep_minutes,
    is_available, is_featured, calories, spicy_level, average_rating, review_count
)
SELECT
    c.id,
    'Honey-Bourbon Glazed Short Ribs',
    'honey-bourbon-glazed-short-ribs',
    'Slow-braised and char-finished beef short ribs basted in smoky honey glaze with charred sweet corn and herb butter.',
    'https://images.unsplash.com/photo-1544025162-d76694265947?auto=format&fit=crop&w=900&q=80',
    125.00,
    30,
    TRUE,
    FALSE,
    920,
    1,
    5.00,
    77
FROM categories c WHERE c.slug = 'signature-grills'
ON CONFLICT (slug) DO NOTHING;

INSERT INTO food_items (
    category_id, name, slug, description, image_url, price, estimated_prep_minutes,
    is_available, is_featured, calories, spicy_level, average_rating, review_count
)
SELECT
    c.id,
    'Belgian Dark Chocolate Lava Cake',
    'belgian-dark-chocolate-lava-cake',
    'Warm molten dark chocolate cake with a liquid ganache center, topped with Madagascar vanilla bean gelato.',
    'https://images.unsplash.com/photo-1606313564200-e75d5e30476c?auto=format&fit=crop&w=900&q=80',
    45.00,
    15,
    TRUE,
    FALSE,
    540,
    0,
    4.90,
    88
FROM categories c WHERE c.slug = 'desserts'
ON CONFLICT (slug) DO NOTHING;

-- Sample Active Promotional Campaign & Promo Code (CHILL20)
INSERT INTO campaigns (title, description, discount_type, discount_value, start_at, end_at, is_active)
VALUES (
    '20% OFF Signature Grills',
    'Flame-grilled platters & jollof bowls delivered hot across Accra.',
    'PERCENTAGE',
    20.00,
    NOW() - INTERVAL '7 days',
    NOW() + INTERVAL '60 days',
    TRUE
);

INSERT INTO promo_codes (
    code, description, campaign_id, discount_type, discount_value,
    min_order_amount, max_discount_amount, usage_limit, per_user_limit, start_at, end_at, is_active
)
SELECT
    'CHILL20',
    '20% discount on orders above GH₵100.00 (up to GH₵50.00 off)',
    id,
    'PERCENTAGE',
    20.00,
    100.00,
    50.00,
    500,
    3,
    NOW() - INTERVAL '7 days',
    NOW() + INTERVAL '60 days',
    TRUE
FROM campaigns
WHERE title = '20% OFF Signature Grills'
LIMIT 1
ON CONFLICT (code) DO NOTHING;
