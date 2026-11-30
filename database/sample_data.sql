USE pharmatrack_db_test;

-- ========================================
-- OPTIONAL: RESET ALL TABLES
-- Uncomment to wipe existing data first (needed if you already ran an older seed script)
-- ========================================
-- SET FOREIGN_KEY_CHECKS = 0;
-- TRUNCATE TABLE transaction_item;
-- TRUNCATE TABLE sales_transaction;
-- TRUNCATE TABLE med_order_item;
-- TRUNCATE TABLE med_order;
-- TRUNCATE TABLE batch;
-- TRUNCATE TABLE medicine;
-- TRUNCATE TABLE `user`;
-- SET FOREIGN_KEY_CHECKS = 1;


-- ========================================
-- USERS
-- Password for both accounts is: admin123  (BCrypt hash)
-- ========================================
INSERT INTO `user`
(user_id, username, `password`, full_name, role, account_status)
VALUES
(1, 'admin',     '$2b$12$pdzdVcSj5rwsnmQGpUaB3ujJt7LVcdSPhDnuwPDo1h8p6umgTE52i', 'System Administrator', 'ADMIN',    'ACTIVE'),
(2, 'lowpez', '$2b$12$pdzdVcSj5rwsnmQGpUaB3ujJt7LVcdSPhDnuwPDo1h8p6umgTE52i', 'Dhan Paul Lopez',       'EMPLOYEE', 'ACTIVE');


-- ========================================
-- MEDICINES
-- ========================================
INSERT INTO medicine
(medicine_id, generic_med_name, med_brand, dosage_form, strength, category, selling_price, min_stock_level)
VALUES
(1, 'Paracetamol',   'Biogesic',  'Tablet',     '500mg',     'Analgesic',        5.00,   100),
(2, 'Paracetamol',   'Tempra',    'Suspension', '250mg/5mL', 'Analgesic',        120.00, 20),
(3, 'Ibuprofen',     'Medicol',   'Capsule',    '200mg',     'Anti-inflammatory', 8.00,  80),
(4, 'Amoxicillin',   'Amoxil',    'Capsule',    '500mg',     'Antibiotic',       15.00,  60),
(5, 'Cetirizine',    'Zyrtec',    'Tablet',     '10mg',      'Antihistamine',    20.00,  50),
(6, 'Omeprazole',    'Losec',     'Capsule',    '20mg',      'Gastrointestinal', 14.00,  50),
(7, 'Ascorbic Acid', 'Poten-Cee', 'Tablet',     '500mg',     'Vitamins',         8.00,   100),
(8, 'Loperamide',    'Diatabs',   'Capsule',    '2mg',       'Gastrointestinal', 9.00,   40);


-- ========================================
-- BATCHES
-- Medicine 3 (Medicol) and 8 (Diatabs) total remaining stock is below their minimum level
-- Batch 9 (Poten-Cee) expires soon (2026-12-20)
-- ========================================
INSERT INTO batch
(batch_id, medicine_id, batch_number, qnt_received, qnt_remaining, supplier, expiry_date, dt_received)
VALUES
(1,  1, 'BIO-2026-A01', 500, 320, 'Unilab Distribution Inc.',   '2028-03-31', '2026-09-15'),
(2,  1, 'BIO-2026-B02', 400, 400, 'Unilab Distribution Inc.',   '2028-08-31', '2026-11-03'),
(3,  2, 'TMP-2026-A01', 100,  45, 'MedExpress Pharmaceuticals', '2027-06-30', '2026-09-20'),
(4,  3, 'MED-2026-A01', 300,  60, 'Mercury Drug Wholesale',     '2027-12-31', '2026-08-25'),
(5,  4, 'AMX-2026-A01', 200, 150, 'Zuellig Pharma Corporation', '2027-10-31', '2026-10-05'),
(6,  4, 'AMX-2026-B02', 150, 150, 'Zuellig Pharma Corporation', '2028-01-31', '2026-11-10'),
(7,  5, 'ZYR-2026-A01', 200, 120, 'Southstar Wholesale',       '2027-09-30', '2026-09-10'),
(8,  6, 'LOS-2026-A01', 150,  90, 'MedExpress Pharmaceuticals', '2027-05-31', '2026-10-15'),
(9,  7, 'PTC-2026-A01', 300, 210, 'Mercury Drug Wholesale',     '2026-12-20', '2026-06-01'),
(10, 7, 'PTC-2026-B02', 300, 300, 'Mercury Drug Wholesale',     '2028-02-28', '2026-11-05'),
(11, 8, 'DTB-2026-A01', 120,  30, 'Southstar Wholesale',       '2027-08-31', '2026-09-25');


-- ========================================
-- MEDICINE ORDERS
-- ttl_amount starts at 0.00 and is calculated from the order items below
-- ========================================
INSERT INTO med_order
(order_id, supplier, ttl_amount, dt_ordered, dt_received, order_status)
VALUES
(1, 'Unilab Distribution Inc.',   0.00, '2026-10-05', '2026-10-08', 'RECEIVED'),
(2, 'MedExpress Pharmaceuticals', 0.00, '2026-10-12', '2026-10-15', 'RECEIVED'),
(3, 'Zuellig Pharma Corporation', 0.00, '2026-10-28', '2026-11-02', 'RECEIVED'),
(4, 'Southstar Wholesale',        0.00, '2026-11-10', NULL,         'CANCELLED'),
(5, 'Southstar Wholesale',        0.00, '2026-11-20', NULL,         'PENDING'),
(6, 'MedExpress Pharmaceuticals', 0.00, '2026-11-27', NULL,         'PENDING');


-- ========================================
-- MEDICINE ORDER ITEMS
-- item_price is the LINE TOTAL (quantity x unit price), matching the "Total Price" column in the app
-- The calculation is shown in each comment
-- ========================================
INSERT INTO med_order_item
(order_id, item_details, item_quantity, item_price)
VALUES
-- ORDER 1
(1, 'Paracetamol - Biogesic 500mg Tablet',        500, 1250.00),  -- 500 x 2.50
(1, 'Ibuprofen - Medicol 200mg Capsule',          300, 1350.00),  -- 300 x 4.50
(1, 'Ascorbic Acid - Poten-Cee 500mg Tablet',     300, 1500.00),  -- 300 x 5.00

-- ORDER 2
(2, 'Paracetamol - Tempra 250mg/5mL Suspension',  100, 9000.00),  -- 100 x 90.00
(2, 'Omeprazole - Losec 20mg Capsule',            150, 1200.00),  -- 150 x 8.00

-- ORDER 3
(3, 'Amoxicillin - Amoxil 500mg Capsule',         350, 3150.00),  -- 350 x 9.00
(3, 'Loperamide - Diatabs 2mg Capsule',           150,  900.00),  -- 150 x 6.00

-- ORDER 4 (cancelled)
(4, 'Cetirizine - Zyrtec 10mg Tablet',            200, 3000.00),  -- 200 x 15.00
(4, 'Loperamide - Diatabs 2mg Capsule',           200, 1200.00),  -- 200 x 6.00
(4, 'Ibuprofen - Medicol 200mg Capsule',          200,  900.00),  -- 200 x 4.50

-- ORDER 5
(5, 'Ibuprofen - Medicol 200mg Capsule',          400, 1800.00),  -- 400 x 4.50
(5, 'Loperamide - Diatabs 2mg Capsule',           200, 1200.00),  -- 200 x 6.00
(5, 'Cetirizine - Zyrtec 10mg Tablet',            100, 1500.00),  -- 100 x 15.00

-- ORDER 6
(6, 'Paracetamol - Tempra 250mg/5mL Suspension',   50, 4500.00),  -- 50 x 90.00
(6, 'Omeprazole - Losec 20mg Capsule',            100,  800.00);  -- 100 x 8.00


-- ========================================
-- CALCULATE ORDER TOTALS FROM THE ORDER ITEMS
-- (WHERE clause keeps MySQL Workbench safe update mode happy)
-- ========================================
UPDATE med_order o
JOIN (
    SELECT order_id, SUM(item_price) AS total
    FROM med_order_item
    GROUP BY order_id
) i ON o.order_id = i.order_id
SET o.ttl_amount = i.total
WHERE o.order_id > 0;


-- ========================================
-- SALES TRANSACTIONS
-- amount starts at 0.00 and is calculated from the transaction items below
-- ========================================
INSERT INTO sales_transaction
(transaction_id, user_id, transaction_dt, amount, payment_method)
VALUES
(1, 2, '2026-11-24 09:15:00', 0.00, 'Cash'),
(2, 2, '2026-11-24 14:40:00', 0.00, 'GCash'),
(3, 1, '2026-11-25 10:05:00', 0.00, 'Cash'),
(4, 2, '2026-11-26 16:20:00', 0.00, 'Credit Card'),
(5, 2, '2026-11-27 11:30:00', 0.00, 'Cash'),
(6, 1, '2026-11-28 13:10:00', 0.00, 'GCash'),
(7, 2, '2026-11-30 09:45:00', 0.00, 'Cash');


-- ========================================
-- TRANSACTION ITEMS (unit_price matches the medicine's selling_price)
-- ========================================
INSERT INTO transaction_item
(transaction_id, medicine_id, quantity, unit_price)
VALUES
(1, 1, 10,   5.00),
(1, 3,  6,   8.00),

(2, 5,  5,  20.00),
(2, 7, 10,   8.00),

(3, 4, 14,  15.00),
(3, 1,  6,   5.00),

(4, 2,  1, 120.00),
(4, 6,  7,  14.00),

(5, 8, 10,   9.00),
(5, 1, 20,   5.00),

(6, 3, 10,   8.00),
(6, 5,  3,  20.00),
(6, 7,  5,   8.00),

(7, 1, 12,   5.00),
(7, 4,  7,  15.00);


-- ========================================
-- CALCULATE TRANSACTION AMOUNTS FROM THE TRANSACTION ITEMS
-- ========================================
UPDATE sales_transaction st
JOIN (
    SELECT transaction_id, SUM(quantity * unit_price) AS total
    FROM transaction_item
    GROUP BY transaction_id
) ti ON st.transaction_id = ti.transaction_id
SET st.amount = ti.total
WHERE st.transaction_id > 0;


-- ========================================
-- VERIFY RESULTS
-- ========================================
SELECT o.order_id, o.supplier, o.ttl_amount, o.order_status,
       COUNT(i.item_id) AS total_items,
       SUM(i.item_price) AS items_sum
FROM med_order o
LEFT JOIN med_order_item i ON o.order_id = i.order_id
GROUP BY o.order_id
ORDER BY o.order_id;

SELECT transaction_id, user_id, transaction_dt, amount, payment_method
FROM sales_transaction
ORDER BY transaction_id;

SELECT m.medicine_id, m.med_brand, m.min_stock_level,
       COALESCE(SUM(b.qnt_remaining), 0) AS total_stock
FROM medicine m
LEFT JOIN batch b ON m.medicine_id = b.medicine_id
GROUP BY m.medicine_id
ORDER BY m.medicine_id;