-- Seed initial inventory data
INSERT INTO inventory (id, product_id, available_stock, version, updated_at)
VALUES (1, 1, 100, 0, CURRENT_TIMESTAMP)
ON CONFLICT (id) DO UPDATE SET available_stock = EXCLUDED.available_stock, version = EXCLUDED.version, updated_at = EXCLUDED.updated_at;

INSERT INTO inventory (id, product_id, available_stock, version, updated_at)
VALUES (2, 2, 50, 0, CURRENT_TIMESTAMP)
ON CONFLICT (id) DO UPDATE SET available_stock = EXCLUDED.available_stock, version = EXCLUDED.version, updated_at = EXCLUDED.updated_at;

INSERT INTO inventory (id, product_id, available_stock, version, updated_at)
VALUES (3, 3, 80, 0, CURRENT_TIMESTAMP)
ON CONFLICT (id) DO UPDATE SET available_stock = EXCLUDED.available_stock, version = EXCLUDED.version, updated_at = EXCLUDED.updated_at;

INSERT INTO inventory (id, product_id, available_stock, version, updated_at)
VALUES (4, 4, 120, 0, CURRENT_TIMESTAMP)
ON CONFLICT (id) DO UPDATE SET available_stock = EXCLUDED.available_stock, version = EXCLUDED.version, updated_at = EXCLUDED.updated_at;
