# InventoryManager

A desktop inventory management app I built with Java and JavaFX backed by SQLite. Meant for small businesses that need to track stock levels, catch low inventory early, and keep an audit trail of changes.

## Features

- Add, edit, and delete inventory items (SKU, category, supplier, price, reorder threshold)
- Transaction history with full audit trail — every quantity change is logged with the user and timestamp
- Low stock alerts with inline quantity update
- Reports: inventory summary, low stock, top items by value, stock movement — exportable to CSV or PDF
- Role-based access (Admin / Staff) with user management
- Bulk CSV import

## Tech Stack

- Java 17+, JavaFX 17
- SQLite via JDBC (no ORM)
- Apache PDFBox 3 for PDF generation
- OpenCSV for import/export
- BCrypt password hashing
- JUnit 5 for tests
- Maven

## Requirements

- JDK 17 or later
- Maven 3.6+

## Running

```powershell
$env:JAVA_HOME = "C:\Path\To\Your\JDK"
$env:PATH = "$env:JAVA_HOME\bin;" + $env:PATH
mvn javafx:run
```

The database file is created automatically on first launch. Default login:

| Username | Password | Role  |
|----------|----------|-------|
| admin    | admin    | Admin |

Worth changing the password after first login.

## Tests

```bash
mvn test
```

Tests run against an in-memory SQLite database so they don't touch the app database.

## Project Structure

```
src/main/java/com/inventorymanager/
├── model/      Item, Transaction, User, Category
├── db/         DAOs — one per table
├── service/    Business logic
└── gui/
    ├── controllers/
    └── views/  FXML + CSS
```

## Screens

| Screen | Access |
|--------|--------|
| Dashboard | All users |
| Inventory | All users (Staff read/edit only) |
| Transaction History | All users |
| Low Stock Alerts | All users |
| Reports | All users |
| User Management | Admin only |
