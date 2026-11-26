INSERT INTO categories (name) VALUES
    ('Keyboards'),
    ('Mice'),
    ('Monitors'),
    ('Audio'),
    ('Storage');

INSERT INTO products (name, description, price, stock, created_at, category_id) VALUES
    ('Mechanical Keyboard TKL', 'Tenkeyless layout, hot-swappable switches', 349.90, 25, NOW(6), (SELECT id FROM categories WHERE name = 'Keyboards')),
    ('Wireless Slim Keyboard', 'Low-profile keys, Bluetooth 5.1', 179.00, 40, NOW(6), (SELECT id FROM categories WHERE name = 'Keyboards')),
    ('Gaming Keyboard RGB', 'Per-key RGB lighting, linear switches', 299.00, 18, NOW(6), (SELECT id FROM categories WHERE name = 'Keyboards')),
    ('Compact 60% Keyboard', 'USB-C, detachable cable', 249.50, 0, NOW(6), (SELECT id FROM categories WHERE name = 'Keyboards')),
    ('Wireless Mouse', '2.4 GHz receiver, 12 months battery life', 129.00, 60, NOW(6), (SELECT id FROM categories WHERE name = 'Mice')),
    ('Ergonomic Vertical Mouse', 'Reduces wrist strain, 6 buttons', 199.90, 22, NOW(6), (SELECT id FROM categories WHERE name = 'Mice')),
    ('Gaming Mouse 26K DPI', 'Lightweight 59 g, 8 programmable buttons', 259.00, 14, NOW(6), (SELECT id FROM categories WHERE name = 'Mice')),
    ('Travel Bluetooth Mouse', 'Foldable, silent clicks', 89.90, 75, NOW(6), (SELECT id FROM categories WHERE name = 'Mice')),
    ('27 inch IPS Monitor 1440p', '75 Hz, sRGB 99%, height adjustable', 1099.00, 9, NOW(6), (SELECT id FROM categories WHERE name = 'Monitors')),
    ('24 inch Full HD Monitor', 'IPS panel, 75 Hz, HDMI and VGA', 549.00, 31, NOW(6), (SELECT id FROM categories WHERE name = 'Monitors')),
    ('34 inch Ultrawide Monitor', '3440x1440, 100 Hz, USB-C 65 W', 1899.00, 5, NOW(6), (SELECT id FROM categories WHERE name = 'Monitors')),
    ('27 inch 4K Monitor', 'IPS, 60 Hz, factory calibrated', 1549.90, 3, NOW(6), (SELECT id FROM categories WHERE name = 'Monitors')),
    ('Studio Headphones', 'Closed-back, 40 mm drivers, detachable cable', 499.00, 12, NOW(6), (SELECT id FROM categories WHERE name = 'Audio')),
    ('Wireless Noise Cancelling Headphones', '30 hours battery, USB-C charging', 899.00, 16, NOW(6), (SELECT id FROM categories WHERE name = 'Audio')),
    ('USB Condenser Microphone', 'Cardioid pattern, plug and play', 329.00, 20, NOW(6), (SELECT id FROM categories WHERE name = 'Audio')),
    ('Desktop Speakers 2.0', '20 W RMS, Bluetooth and AUX', 219.90, 35, NOW(6), (SELECT id FROM categories WHERE name = 'Audio')),
    ('Portable SSD 1 TB', 'USB 3.2, up to 1050 MB/s', 449.00, 28, NOW(6), (SELECT id FROM categories WHERE name = 'Storage')),
    ('NVMe SSD 500 GB', 'PCIe 3.0, 3500 MB/s read', 259.00, 45, NOW(6), (SELECT id FROM categories WHERE name = 'Storage')),
    ('External HDD 2 TB', 'USB 3.0, shock resistant case', 379.90, 19, NOW(6), (SELECT id FROM categories WHERE name = 'Storage')),
    ('USB Flash Drive 128 GB', 'USB 3.1, metal casing', 49.90, 150, NOW(6), (SELECT id FROM categories WHERE name = 'Storage'));
