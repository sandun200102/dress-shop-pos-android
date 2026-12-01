CREATE TABLE accounts(username TEXT PRIMARY KEY COLLATE NOCASE, salt TEXT NOT NULL, hash TEXT NOT NULL);
CREATE TABLE settings(key TEXT PRIMARY KEY, value TEXT NOT NULL);
CREATE TABLE products(id INTEGER PRIMARY KEY, barcode TEXT UNIQUE NOT NULL, name TEXT NOT NULL, size TEXT NOT NULL, color TEXT NOT NULL, price INTEGER NOT NULL CHECK(price>=0), stock INTEGER NOT NULL DEFAULT 0 CHECK(stock>=0));
CREATE TABLE batches(id INTEGER PRIMARY KEY, product INTEGER NOT NULL REFERENCES products(id), remaining INTEGER NOT NULL CHECK(remaining>=0), cost INTEGER NOT NULL CHECK(cost>=0), received TEXT NOT NULL);
CREATE TABLE grns(id INTEGER PRIMARY KEY, supplier TEXT NOT NULL, product INTEGER NOT NULL REFERENCES products(id), qty INTEGER NOT NULL CHECK(qty>0), unit_cost INTEGER NOT NULL CHECK(unit_cost>=0), created TEXT NOT NULL);
CREATE TABLE sales(id INTEGER PRIMARY KEY, created TEXT NOT NULL, total INTEGER NOT NULL CHECK(total>=0), cash INTEGER NOT NULL CHECK(cash>=0), card INTEGER NOT NULL CHECK(card>=0), cost INTEGER NOT NULL CHECK(cost>=0), CHECK(cash+card=total));
CREATE TABLE lines(sale INTEGER NOT NULL REFERENCES sales(id), product INTEGER NOT NULL REFERENCES products(id), barcode TEXT NOT NULL, name TEXT NOT NULL, qty INTEGER NOT NULL CHECK(qty>0), price INTEGER NOT NULL CHECK(price>=0), cost INTEGER NOT NULL CHECK(cost>=0), PRIMARY KEY(sale,product));
CREATE INDEX batches_fifo ON batches(product,id);
CREATE INDEX sales_date ON sales(created);
CREATE TABLE user_roles(username TEXT PRIMARY KEY COLLATE NOCASE REFERENCES accounts(username),role TEXT NOT NULL CHECK(role IN ('admin','cashier')));
CREATE TABLE employees(id INTEGER PRIMARY KEY,name TEXT NOT NULL,monthly INTEGER NOT NULL CHECK(monthly>=0),hourly INTEGER NOT NULL CHECK(hourly>=0));
CREATE TABLE attendance(employee INTEGER REFERENCES employees(id),day TEXT, present INTEGER NOT NULL CHECK(present IN (0,1)),overtime INTEGER NOT NULL CHECK(overtime>=0),advance INTEGER NOT NULL CHECK(advance>=0),PRIMARY KEY(employee,day));

CREATE TABLE adjustments(id INTEGER PRIMARY KEY, sale INTEGER NOT NULL, product INTEGER NOT NULL, qty INTEGER NOT NULL CHECK(qty>0), credit INTEGER NOT NULL, cost INTEGER NOT NULL, replacement INTEGER REFERENCES sales(id), created TEXT NOT NULL, operator TEXT NOT NULL, method TEXT NOT NULL, FOREIGN KEY(sale,product) REFERENCES lines(sale,product));

CREATE TABLE user_permissions(username TEXT NOT NULL COLLATE NOCASE REFERENCES accounts(username) ON DELETE CASCADE, permission TEXT NOT NULL, PRIMARY KEY(username,permission));
CREATE TABLE permission_profiles(username TEXT PRIMARY KEY COLLATE NOCASE REFERENCES accounts(username) ON DELETE CASCADE);

CREATE TABLE IF NOT EXISTS ledger(id INTEGER PRIMARY KEY, kind TEXT NOT NULL CHECK(kind IN ('Income','Expense')), amount INTEGER NOT NULL CHECK(amount>0), note TEXT NOT NULL, method TEXT NOT NULL, created TEXT NOT NULL, operator TEXT NOT NULL);
CREATE TABLE IF NOT EXISTS payroll_paid(employee INTEGER REFERENCES employees(id), month TEXT NOT NULL, amount INTEGER NOT NULL, paid_at TEXT NOT NULL, operator TEXT NOT NULL, PRIMARY KEY(employee,month));
CREATE TABLE IF NOT EXISTS customers(id INTEGER PRIMARY KEY, name TEXT NOT NULL, phone TEXT UNIQUE NOT NULL, points INTEGER NOT NULL DEFAULT 0 CHECK(points>=0));
CREATE TABLE IF NOT EXISTS loyalty_sales(sale INTEGER PRIMARY KEY REFERENCES sales(id), customer INTEGER NOT NULL REFERENCES customers(id), points INTEGER NOT NULL);
CREATE TABLE IF NOT EXISTS settlements(day TEXT PRIMARY KEY, expected_cash INTEGER NOT NULL, expected_card INTEGER NOT NULL, counted_cash INTEGER NOT NULL, counted_card INTEGER NOT NULL, operator TEXT NOT NULL, created TEXT NOT NULL);
CREATE TABLE IF NOT EXISTS audit(id INTEGER PRIMARY KEY, created TEXT NOT NULL, operator TEXT NOT NULL, action TEXT NOT NULL);

CREATE TABLE receipt_details(sale INTEGER PRIMARY KEY REFERENCES sales(id), cashier TEXT NOT NULL, tender INTEGER NOT NULL CHECK(tender>=0));
