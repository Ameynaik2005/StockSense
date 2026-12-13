# StockSense - Smart Inventory Management System

A menu-driven Java console application that manages products, tracks stock levels in real time,
warns about low stock from a background thread, auto-saves to disk, and keeps an activity log.
Built as the Week 6 final project for the Internova Java internship.

## Features

| # | Menu option | What it does |
|---|-------------|--------------|
| 1 | Add Product | General, Perishable (expiry date) or Electronic (warranty) items with validation |
| 2 | View All Products | Formatted table with auto-calculated stock status |
| 3 | Search Product | By ID, by keyword (name/category) or by stock status |
| 4 | Update Product | Change name/price, set quantity, stock-in, stock-out |
| 5 | Delete Product | With confirmation |
| 6 | Low-Stock Report | Items that are low or out of stock |
| 7 | Sort Products | By name, price, quantity or stock value |
| 8 | Inventory Summary | Totals, stock value, counts by status and category |
| 9 | Export Report | Writes `inventory_report.txt` |
| 0 | Save & Exit | Saves and shuts down background threads |

**Stock status is calculated automatically:** 0 = Out of Stock, 1-10 = Low Stock, above 10 = In Stock.

## Java concepts used (and where)

| Requirement | Where |
|-------------|-------|
| Classes & objects, constructors, `this` | All classes; constructor chaining with `this(...)` in `Product` |
| `static` | `Product.LOW_STOCK_THRESHOLD`, auto-ID counter, `ProductFactory`, `AuditLog` |
| Inheritance | `GeneralProduct`, `PerishableProduct`, `ElectronicProduct` extend `Product` |
| Polymorphism | `getCategory()`, `getGstRate()`, `getExtraInfo()` behave differently per subclass |
| Encapsulation | Private fields + validated setters in `Product` |
| Abstraction | `abstract class Product`; `interface DataStore`; `interface Persistable` |
| Exception handling | Custom `ProductNotFoundException`, `DuplicateProductException`, `InvalidInputException`; safe input loops in `InputHelper`; menu loop never crashes |
| Collections | `HashMap` (ID lookup), `HashSet` (duplicate names), `ArrayList` (sorted/filtered lists), `Comparator` sorting |
| File handling | `FileDataStore` (CSV, safe write via temp file), `AuditLog` (append-only log), report export |
| Multithreading | `LowStockMonitor` (Thread subclass) + `AutoSaveTask` (Runnable on a ScheduledExecutorService); `synchronized` service methods |

## Project structure

```
StockSense/
  README.md
  src/stocksense/
    InventoryApp.java        main class + menu
    InventoryService.java    business logic (HashMap / HashSet / ArrayList)
    Product.java             abstract base class
    GeneralProduct.java
    PerishableProduct.java
    ElectronicProduct.java
    ProductFactory.java      builds the right subclass from a CSV line
    StockStatus.java         enum
    DataStore.java           interface
    Persistable.java         interface
    FileDataStore.java       CSV file handling
    AuditLog.java            activity.log writer
    AutoSaveTask.java        background auto-save
    LowStockMonitor.java     background low-stock alerts
    InputHelper.java         safe console input
    InventoryException.java, ProductNotFoundException.java,
    DuplicateProductException.java, InvalidInputException.java
```

## How to run (Java 11 or newer)

```bash
cd StockSense
javac -d out src/stocksense/*.java
java -cp out stocksense.InventoryApp
```

On the first run you can load 6 sample products for a quick demo.
Files created next to where you run the program: `inventory.csv`, `activity.log`, `inventory_report.txt`.

Optional: speed up the background threads for a demo

```bash
java -Dstocksense.monitorSeconds=5 -Dstocksense.autosaveSeconds=5 -cp out stocksense.InventoryApp
```

## Resume bullets (pick 2-3)

- Designed and built **StockSense**, a menu-driven Java inventory management system with full CRUD, search, sorting and reporting, using OOP principles (abstraction, inheritance, polymorphism, encapsulation).
- Implemented a **multithreaded** low-stock alert monitor and a scheduled auto-save service using `Thread`, `ScheduledExecutorService` and synchronized access to shared data.
- Built **CSV-based persistence** with atomic saves, damaged-record recovery and an append-only audit log; used `HashMap`/`HashSet`/`ArrayList` for O(1) lookups and duplicate prevention.
- Added robust **exception handling** with custom exceptions and validated input loops so the application never terminates on bad input.
