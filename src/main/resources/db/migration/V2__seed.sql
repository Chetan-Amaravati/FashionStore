-- ============================================================================
-- V2__seed.sql
-- Initial catalog seed data: categories, sizes, colors, 32 products & variants
-- ============================================================================

INSERT INTO categories (category_id, category_name) VALUES
    (1, 'Men'),
    (2, 'Women'),
    (3, 'Kids'),
    (4, 'Accessories');

INSERT INTO sizes (size_id, size_name) VALUES
    (1, 'XS'),
    (2, 'S'),
    (3, 'M'),
    (4, 'L'),
    (5, 'XL'),
    (6, 'XXL'),
    (7, 'FREE');

INSERT INTO colors (color_id, color_name) VALUES
    (1, 'Black'),
    (2, 'Navy'),
    (3, 'Ivory'),
    (4, 'Burgundy'),
    (5, 'Olive'),
    (6, 'Charcoal'),
    (7, 'Camel'),
    (8, 'Crimson');

INSERT INTO products (product_id, name, description, price, category_id, image_url) VALUES
    -- Men (1..10)
    (1,  'Tailored Oxford Cotton Shirt', 'Crisp 100% Giza cotton Oxford shirt with mother-of-pearl buttons and a relaxed tailored cut.', 1899.00, 1, 'men-shirt.jpg'),
    (2,  'Italian Wool Blend Blazer', 'Half-canvassed single-breasted blazer crafted from breathable superfine wool blend.', 6499.00, 1, 'men.jpg'),
    (3,  'Linen Mandarin Collar Shirt', 'Airy European flax linen shirt ideal for warm evenings and smart-casual layering.', 2199.00, 1, 'men-shirt.jpg'),
    (4,  'Slim Pleated Chino Trousers', 'Stretch cotton-twill chinos with clean front pleats and tapered leg.', 2299.00, 1, 'men.jpg'),
    (5,  'Merino Knit Crewneck Sweater', 'Fine-gauge 12gg Merino wool knit sweater with ribbed cuffs and collar.', 2999.00, 1, 'men.jpg'),
    (6,  'Poplin Formal Dress Shirt', 'Two-ply cotton poplin dress shirt with spread collar and French placket.', 2499.00, 1, 'men-shirt.jpg'),
    (7,  'Structured Suede Overshirt', 'Supple brushed faux-suede overshirt featuring dual chest utility pockets.', 3799.00, 1, 'men.jpg'),
    (8,  'Selvedge Indigo Denim Shirt', 'Washed Japanese-inspired chambray denim shirt with contrast topstitching.', 2599.00, 1, 'men-shirt.jpg'),
    (9,  'Cashmere Blend Overcoat', 'Double-faced wool-cashmere tailored overcoat built for effortless winter elegance.', 8999.00, 1, 'men.jpg'),
    (10, 'Pima Cotton Polo Shirt', 'Mercerized Pima cotton pique polo with tipping detail on collar.', 1499.00, 1, 'men-shirt.jpg'),

    -- Women (11..20)
    (11, 'Silk Bias-Cut Midi Dress', 'Fluid satin midi dress draped along the bias for a graceful evening silhouette.', 4299.00, 2, 'women-dress.jpg'),
    (12, 'Double-Breasted Trench Coat', 'Classic water-repellent cotton gabardine trench coat with storm flap and belt.', 5999.00, 2, 'women.jpg'),
    (13, 'Pleated Georgette Wrap Dress', 'Flowing floral-inspired silhouette with cinch tie waist and flutter sleeves.', 3499.00, 2, 'women-dress.jpg'),
    (14, 'Tailored High-Rise Trousers', 'Wide-leg pleated trousers in fluid crepe suiting fabric.', 2799.00, 2, 'women.jpg'),
    (15, 'Satin Draped Slip Dress', 'Minimalist cowl-neck evening slip dress with adjustable delicate straps.', 3199.00, 2, 'women-dress.jpg'),
    (16, 'Structured Boucle Jacket', 'Textured ivory boucle cropped jacket finished with antique gold buttons.', 4899.00, 2, 'women.jpg'),
    (17, 'Embroidered Linen Sundress', 'Breathable A-line linen midi sundress with tonal geometric embroidery.', 2899.00, 2, 'women-dress.jpg'),
    (18, 'Cashmere Ribbed Cardigan', 'Ultra-soft longline ribbed knit cardigan with horn buttons.', 3999.00, 2, 'women.jpg'),
    (19, 'Velvet Evening Cocktail Dress', 'Rich jewel-toned velvet fitted dress with tailored sweetheart neckline.', 4599.00, 2, 'women-dress.jpg'),
    (20, 'Organza Tiered Maxi Dress', 'Sheer layered organza maxi dress lined in soft modal jersey.', 5299.00, 2, 'women-dress.jpg'),

    -- Kids (21..26)
    (21, 'Kids Organic Cotton Polo Set', 'Soft combed organic cotton polo and shorts matching two-piece set.', 1299.00, 3, 'kids-fashion.jpg'),
    (22, 'Junior Denim Jacket', 'Durable stretch-denim classic trucker jacket with soft flannel lining.', 1799.00, 3, 'kids-fashion.jpg'),
    (23, 'Kids Festive Linen Kurta Shirt', 'Breathable cotton-linen mandarin collar shirt tailored for celebrations.', 1199.00, 3, 'kids-fashion.jpg'),
    (24, 'Junior Hooded Fleece Sweatshirt', 'Brushed French terry pullover hoodie with embroidered crest.', 1099.00, 3, 'kids-fashion.jpg'),
    (25, 'Kids Tiered Party Dress', 'Soft tulle and cotton-lined celebration dress with bow sash.', 1699.00, 3, 'kids-fashion.jpg'),
    (26, 'Junior Stretch Chino Joggers', 'Play-ready pull-on twill joggers with reinforced knee stitching.', 999.00, 3, 'kids-fashion.jpg'),

    -- Accessories (27..32)
    (27, 'Full-Grain Leather Tote Bag', 'Structured Italian pebble-grain leather tote with detachable shoulder strap.', 5499.00, 4, 'accessories.jpg'),
    (28, 'Hand-Rolled Silk Pocket Square & Scarf', 'Mulberry silk twill scarf featuring heritage border print.', 1899.00, 4, 'accessories.jpg'),
    (29, 'Reversible Calfskin Dress Belt', 'Brushed gold buckle belt reversing from classic black to rich espresso.', 1599.00, 4, 'accessories.jpg'),
    (30, 'Acetate Polarized Aviator Sunglasses', 'Hand-finished cellulose acetate frames with UV400 polarized lenses.', 2499.00, 4, 'accessories.jpg'),
    (31, 'Cashmere Heritage Check Muffler', 'Lightweight woven winter scarf finished with twisted fringe.', 2199.00, 4, 'accessories.jpg'),
    (32, 'Minimalist Leather Cardholder', 'Slim RFID-shielded vegetable-tanned leather wallet with six card slots.', 1299.00, 4, 'accessories.jpg');

-- Variants for Men (1..10): sizes S(2), M(3), L(4), XL(5) across select colors
INSERT INTO product_variants (product_id, size_id, color_id, stock_quantity) VALUES
    (1, 2, 3, 14), (1, 3, 3, 18), (1, 4, 3, 12), (1, 5, 3, 6),
    (1, 3, 2, 10), (1, 4, 2, 3),  (1, 5, 1, 0),
    (2, 3, 1, 8),  (2, 4, 1, 5),  (2, 5, 2, 4),  (2, 4, 6, 2),
    (3, 2, 3, 15), (3, 3, 3, 11), (3, 4, 5, 9),  (3, 5, 5, 4),
    (4, 2, 7, 12), (4, 3, 7, 16), (4, 4, 2, 10), (4, 5, 6, 7),
    (5, 3, 6, 9),  (5, 4, 6, 11), (5, 3, 4, 3),  (5, 5, 1, 5),
    (6, 2, 3, 14), (6, 3, 3, 20), (6, 4, 2, 13), (6, 5, 2, 8),
    (7, 3, 7, 6),  (7, 4, 7, 4),  (7, 5, 5, 3),  (7, 4, 1, 2),
    (8, 2, 2, 11), (8, 3, 2, 14), (8, 4, 2, 9),  (8, 5, 6, 5),
    (9, 3, 6, 4),  (9, 4, 6, 3),  (9, 4, 7, 2),  (9, 5, 1, 1),
    (10, 2, 1, 18), (10, 3, 1, 22), (10, 4, 2, 15), (10, 5, 4, 7);

-- Variants for Women (11..20): sizes XS(1), S(2), M(3), L(4), XL(5)
INSERT INTO product_variants (product_id, size_id, color_id, stock_quantity) VALUES
    (11, 1, 4, 6),  (11, 2, 4, 12), (11, 3, 4, 9),  (11, 4, 1, 5),
    (11, 2, 1, 10), (11, 3, 3, 3),
    (12, 2, 7, 8),  (12, 3, 7, 10), (12, 4, 1, 7),  (12, 5, 2, 4),
    (13, 1, 8, 9),  (13, 2, 8, 14), (13, 3, 8, 11), (13, 4, 2, 6),
    (14, 2, 1, 15), (14, 3, 1, 18), (14, 4, 3, 10), (14, 5, 6, 5),
    (15, 1, 1, 7),  (15, 2, 1, 12), (15, 3, 4, 8),  (15, 4, 3, 0),
    (16, 2, 3, 6),  (16, 3, 3, 8),  (16, 4, 1, 4),  (16, 5, 2, 2),
    (17, 1, 3, 11), (17, 2, 5, 13), (17, 3, 5, 9),  (17, 4, 7, 6),
    (18, 2, 7, 10), (18, 3, 7, 12), (18, 4, 6, 7),  (18, 5, 4, 3),
    (19, 1, 4, 5),  (19, 2, 4, 8),  (19, 3, 1, 6),  (19, 4, 8, 3),
    (20, 2, 3, 7),  (20, 3, 3, 9),  (20, 4, 8, 4),  (20, 5, 1, 2);

-- Variants for Kids (21..26): sizes XS(1), S(2), M(3), L(4)
INSERT INTO product_variants (product_id, size_id, color_id, stock_quantity) VALUES
    (21, 1, 2, 16), (21, 2, 2, 18), (21, 3, 3, 12), (21, 4, 5, 8),
    (22, 1, 2, 9),  (22, 2, 2, 12), (22, 3, 1, 7),  (22, 4, 1, 4),
    (23, 1, 3, 14), (23, 2, 3, 15), (23, 3, 8, 10), (23, 4, 2, 6),
    (24, 1, 6, 18), (24, 2, 6, 20), (24, 3, 4, 14), (24, 4, 2, 9),
    (25, 1, 8, 10), (25, 2, 8, 11), (25, 3, 3, 8),  (25, 4, 4, 3),
    (26, 1, 5, 15), (26, 2, 5, 17), (26, 3, 1, 12), (26, 4, 7, 8);

-- Variants for Accessories (27..32): FREE size (7)
INSERT INTO product_variants (product_id, size_id, color_id, stock_quantity) VALUES
    (27, 7, 1, 14), (27, 7, 7, 9),  (27, 7, 4, 3),
    (28, 7, 3, 18), (28, 7, 4, 12), (28, 7, 2, 10),
    (29, 7, 1, 22), (29, 7, 7, 16),
    (30, 7, 1, 15), (30, 7, 7, 11),
    (31, 7, 7, 13), (31, 7, 6, 8),  (31, 7, 4, 4),
    (32, 7, 1, 25), (32, 7, 7, 19), (32, 7, 2, 14);
