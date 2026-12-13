-- Datos de ejemplo de diciembre 2026 (solo perfil demo).
-- Ingresos 3420.00 / Gastos 1645.80 / Balance 1774.20. Idempotente por id fijo.
INSERT INTO transactions (id, type, amount, currency, category_code, description, transaction_date, created_at) VALUES
 ('0b7d4c11-3f7e-4a0b-8c2d-6a9e5b1f0e21', 'EXPENSE',  850.00, 'EUR', 'HOUSING',     'Alquiler',                '2026-12-01', '2026-12-01T08:00:00Z'),
 ('0b7d4c11-3f7e-4a0b-8c2d-6a9e5b1f0e22', 'INCOME',  2650.00, 'EUR', 'SALARY',      'Nómina',                  '2026-12-01', '2026-12-01T09:00:00Z'),
 ('0b7d4c11-3f7e-4a0b-8c2d-6a9e5b1f0e23', 'EXPENSE',   95.00, 'EUR', 'TRANSPORT',   'Abono transporte',        '2026-12-02', '2026-12-02T08:00:00Z'),
 ('0b7d4c11-3f7e-4a0b-8c2d-6a9e5b1f0e24', 'EXPENSE',  200.00, 'EUR', 'GROCERIES',   'Compra mensual',          '2026-12-04', '2026-12-04T17:00:00Z'),
 ('0b7d4c11-3f7e-4a0b-8c2d-6a9e5b1f0e25', 'EXPENSE',  128.50, 'EUR', 'UTILITIES',   'Luz, agua e internet',    '2026-12-05', '2026-12-05T10:00:00Z'),
 ('0b7d4c11-3f7e-4a0b-8c2d-6a9e5b1f0e26', 'INCOME',   620.00, 'EUR', 'FREELANCE',   'Proyecto freelance',      '2026-12-07', '2026-12-07T12:00:00Z'),
 ('0b7d4c11-3f7e-4a0b-8c2d-6a9e5b1f0e27', 'EXPENSE',  230.00, 'EUR', 'LEISURE',     'Ocio y restaurantes',     '2026-12-09', '2026-12-09T21:00:00Z'),
 ('0b7d4c11-3f7e-4a0b-8c2d-6a9e5b1f0e28', 'INCOME',   150.00, 'EUR', 'INVESTMENTS', 'Dividendos',              '2026-12-10', '2026-12-10T09:00:00Z'),
 ('0b7d4c11-3f7e-4a0b-8c2d-6a9e5b1f0e29', 'EXPENSE',  142.30, 'EUR', 'GROCERIES',   'Compra Mercadona',        '2026-12-11', '2026-12-11T18:30:00Z')
ON CONFLICT (id) DO NOTHING;
