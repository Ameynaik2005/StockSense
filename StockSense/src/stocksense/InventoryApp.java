package stocksense;

import java.io.BufferedWriter;
import java.io.IOException;
import java.nio.charset.StandardCharsets;
import java.nio.file.Files;
import java.nio.file.Paths;
import java.time.LocalDate;
import java.time.LocalDateTime;
import java.time.format.DateTimeFormatter;
import java.util.Comparator;
import java.util.List;
import java.util.Locale;
import java.util.Map;
import java.util.NoSuchElementException;
import java.util.Scanner;
import java.util.TreeMap;
import java.util.concurrent.Executors;
import java.util.concurrent.ScheduledExecutorService;
import java.util.concurrent.TimeUnit;

/**
 * StockSense - Smart Inventory Management System.
 * Entry point: menu-driven console application.
 */
public class InventoryApp {

    private static final String DATA_FILE = "inventory.csv";
    private static final String REPORT_FILE = "inventory_report.txt";
    private static final String ROW_FORMAT = "%-7s %-24s %-11s %7s %12s %-13s %s%n";

    private final InventoryService service = new InventoryService();
    private final DataStore store = new FileDataStore(DATA_FILE);
    private final InputHelper in = new InputHelper(new Scanner(System.in));

    private LowStockMonitor monitor;
    private ScheduledExecutorService autoSaver;

    public static void main(String[] args) {
        new InventoryApp().run();
    }

    // ===================================================================== main loop
    private void run() {
        printBanner();
        loadData();
        startBackgroundTasks();

        boolean running = true;
        while (running) {
            try {
                printMenu();
                int choice = in.readInt("Enter your choice: ", 0, 9);
                switch (choice) {
                    case 1: addProduct(); break;
                    case 2: viewAll(); break;
                    case 3: searchProduct(); break;
                    case 4: updateProduct(); break;
                    case 5: deleteProduct(); break;
                    case 6: lowStockReport(); break;
                    case 7: sortProducts(); break;
                    case 8: showSummary(); break;
                    case 9: exportReport(); break;
                    case 0: running = false; break;
                    default: break;
                }
            } catch (InventoryException | InvalidInputException e) {
                System.out.println("  Error: " + e.getMessage());
            } catch (NoSuchElementException e) {
                System.out.println("\n  Input closed - saving and exiting...");
                running = false;
            } catch (RuntimeException e) {
                System.out.println("  Unexpected problem: " + e.getMessage() + " (returning to menu)");
            }
        }
        shutdown();
    }

    // ================================================================= start / stop
    private void loadData() {
        try {
            List<Product> loaded = store.load();
            service.loadProducts(loaded);
            service.markClean();
            if (loaded.isEmpty()) {
                offerSampleData();
            } else {
                System.out.println("  Loaded " + service.getProductCount() + " product(s) from " + DATA_FILE + ".");
            }
        } catch (IOException e) {
            System.out.println("  Could not read " + DATA_FILE + ": " + e.getMessage());
            System.out.println("  Starting with an empty inventory.");
        }
    }

    private void offerSampleData() {
        try {
            if (in.confirm("  No saved data found. Load sample products for a quick demo?")) {
                LocalDate today = LocalDate.now();
                service.addProduct(new GeneralProduct("A4 Notebook", 120, 45.0));
                service.addProduct(new PerishableProduct("Milk 1L", 8, 28.0, today.plusDays(5)));
                service.addProduct(new ElectronicProduct("Wireless Mouse", 0, 599.0, 12));
                service.addProduct(new ElectronicProduct("USB Cable", 6, 149.0, 6));
                service.addProduct(new GeneralProduct("Pen Pack", 200, 60.0));
                service.addProduct(new PerishableProduct("Bread", 25, 40.0, today.plusDays(3)));
                System.out.println("  Added 6 sample products.");
            }
        } catch (DuplicateProductException | NoSuchElementException e) {
            // no sample data - continue with an empty inventory
        }
    }

    private void startBackgroundTasks() {
        int monitorSeconds = Integer.getInteger("stocksense.monitorSeconds", 30);
        int autosaveSeconds = Integer.getInteger("stocksense.autosaveSeconds", 15);

        monitor = new LowStockMonitor(service, monitorSeconds);
        monitor.start();

        autoSaver = Executors.newSingleThreadScheduledExecutor(runnable -> {
            Thread t = new Thread(runnable, "AutoSave");
            t.setDaemon(true);
            return t;
        });
        autoSaver.scheduleWithFixedDelay(new AutoSaveTask(service, store),
                autosaveSeconds, autosaveSeconds, TimeUnit.SECONDS);
    }

    private void shutdown() {
        monitor.shutdown();
        autoSaver.shutdown();
        try {
            autoSaver.awaitTermination(2, TimeUnit.SECONDS);
            store.save(service.getAllProducts());
            AuditLog.log("EXIT    inventory saved (" + service.getProductCount() + " products)");
            System.out.println("  Inventory saved to " + DATA_FILE + ". Goodbye!");
        } catch (IOException e) {
            System.out.println("  WARNING: could not save inventory - " + e.getMessage());
        } catch (InterruptedException e) {
            Thread.currentThread().interrupt();
        }
    }

    // ===================================================================== features
    private void addProduct() throws InventoryException {
        System.out.println("\n--- Add Product ---");
        System.out.println("  1. General    2. Perishable (has expiry)    3. Electronic (has warranty)");
        int type = in.readInt("Category (1-3): ", 1, 3);
        String name = in.readNonEmpty("Product name: ");
        if (service.nameExists(name)) {
            throw new DuplicateProductException("A product named '" + Product.normalizeName(name) + "' already exists.");
        }
        int quantity = in.readInt("Quantity (0-" + Product.MAX_QUANTITY + "): ", 0, Product.MAX_QUANTITY);
        double price = in.readDouble("Price in Rs.: ", 0, Product.MAX_PRICE);

        Product product;
        switch (type) {
            case 2: {
                LocalDate expiry = in.readDate("Expiry date (yyyy-MM-dd): ", LocalDate.now());
                product = new PerishableProduct(name, quantity, price, expiry);
                break;
            }
            case 3: {
                int months = in.readInt("Warranty in months (0-120): ", 0, 120);
                product = new ElectronicProduct(name, quantity, price, months);
                break;
            }
            default:
                product = new GeneralProduct(name, quantity, price);
                break;
        }
        service.addProduct(product);
        System.out.println("  Product added with ID " + product.getProductId()
                + " (status: " + product.getStockStatus() + ").");
    }

    private void viewAll() {
        System.out.println("\n--- All Products ---");
        System.out.print(formatTable(service.getAllProducts()));
    }

    private void searchProduct() throws InventoryException {
        System.out.println("\n--- Search Product ---");
        System.out.println("  1. By product ID    2. By keyword (name / category)    3. By stock status");
        int option = in.readInt("Search option (1-3): ", 1, 3);
        switch (option) {
            case 1: {
                Product p = service.findById(in.readNonEmpty("Enter product ID: "));
                System.out.print(formatTable(List.of(p)));
                System.out.println("  Price incl. " + p.getGstRate() + "% GST: Rs." + money(p.getPriceWithGst()));
                break;
            }
            case 2: {
                List<Product> found = service.searchByKeyword(in.readNonEmpty("Enter keyword: "));
                System.out.print(formatTable(found));
                break;
            }
            default: {
                StockStatus[] statuses = StockStatus.values();
                for (int i = 0; i < statuses.length; i++) {
                    System.out.println("  " + (i + 1) + ". " + statuses[i]);
                }
                int s = in.readInt("Status (1-3): ", 1, statuses.length);
                System.out.print(formatTable(service.searchByStatus(statuses[s - 1])));
                break;
            }
        }
    }

    private void updateProduct() throws InventoryException {
        System.out.println("\n--- Update Product ---");
        Product p = service.findById(in.readNonEmpty("Enter product ID to update: "));
        System.out.print(formatTable(List.of(p)));

        System.out.println("  1. Change name");
        System.out.println("  2. Change price");
        System.out.println("  3. Set exact quantity");
        System.out.println("  4. Stock in  (add units received)");
        System.out.println("  5. Stock out (remove units sold)");
        int option = in.readInt("What do you want to update (1-5): ", 1, 5);
        String id = p.getProductId();

        switch (option) {
            case 1:
                service.updateName(id, in.readNonEmpty("New name: "));
                break;
            case 2:
                service.updatePrice(id, in.readDouble("New price in Rs.: ", 0, Product.MAX_PRICE));
                break;
            case 3:
                service.setQuantity(id, in.readInt("New quantity: ", 0, Product.MAX_QUANTITY));
                break;
            case 4:
                service.stockIn(id, in.readInt("Units to add: ", 1, Product.MAX_QUANTITY));
                break;
            default:
                service.stockOut(id, in.readInt("Units to remove: ", 1, Product.MAX_QUANTITY));
                break;
        }
        System.out.println("  Updated successfully:");
        System.out.print(formatTable(List.of(service.findById(id))));
    }

    private void deleteProduct() throws InventoryException {
        System.out.println("\n--- Delete Product ---");
        Product p = service.findById(in.readNonEmpty("Enter product ID to delete: "));
        System.out.print(formatTable(List.of(p)));
        if (in.confirm("  Delete this product permanently?")) {
            service.removeProduct(p.getProductId());
            System.out.println("  Product " + p.getProductId() + " deleted.");
        } else {
            System.out.println("  Deletion cancelled.");
        }
    }

    private void lowStockReport() {
        System.out.println("\n--- Low-Stock & Out-of-Stock Report (low = " + Product.LOW_STOCK_THRESHOLD
                + " units or fewer) ---");
        List<Product> list = service.getLowStockProducts();
        if (list.isEmpty()) {
            System.out.println("  Great news - every product is well stocked.");
        } else {
            System.out.print(formatTable(list));
        }
    }

    private void sortProducts() {
        System.out.println("\n--- Sort Products ---");
        System.out.println("  1. Name (A-Z)");
        System.out.println("  2. Price (low to high)");
        System.out.println("  3. Price (high to low)");
        System.out.println("  4. Quantity (low to high)");
        System.out.println("  5. Stock value (high to low)");
        int option = in.readInt("Sort by (1-5): ", 1, 5);

        Comparator<Product> comparator;
        switch (option) {
            case 1: comparator = Comparator.naturalOrder(); break;
            case 2: comparator = Comparator.comparingDouble(Product::getPrice); break;
            case 3: comparator = Comparator.comparingDouble(Product::getPrice).reversed(); break;
            case 4: comparator = Comparator.comparingInt(Product::getQuantity); break;
            default: comparator = Comparator.comparingDouble(Product::getTotalValue).reversed(); break;
        }
        System.out.print(formatTable(service.getSorted(comparator)));
    }

    private void showSummary() {
        System.out.println("\n--- Inventory Summary ---");
        System.out.print(formatSummary());
    }

    private void exportReport() {
        System.out.println("\n--- Export Report ---");
        String timestamp = LocalDateTime.now().format(DateTimeFormatter.ofPattern("yyyy-MM-dd HH:mm:ss"));
        try (BufferedWriter writer = Files.newBufferedWriter(Paths.get(REPORT_FILE), StandardCharsets.UTF_8)) {
            writer.write("STOCKSENSE INVENTORY REPORT");
            writer.newLine();
            writer.write("Generated: " + timestamp);
            writer.newLine();
            writer.newLine();
            writer.write(formatTable(service.getAllProducts()));
            writer.newLine();
            writer.write(formatSummary());
            System.out.println("  Report saved to " + REPORT_FILE);
            AuditLog.log("EXPORT  report written to " + REPORT_FILE);
        } catch (IOException e) {
            System.out.println("  Could not write the report: " + e.getMessage());
        }
    }

    // ===================================================================== display
    private String formatTable(List<Product> list) {
        if (list.isEmpty()) {
            return "  No products found.\n";
        }
        StringBuilder sb = new StringBuilder();
        sb.append(String.format(ROW_FORMAT, "ID", "Name", "Category", "Qty", "Price(Rs.)", "Status", "Details"));
        sb.append("-".repeat(100)).append('\n');
        for (Product p : list) {
            sb.append(String.format(ROW_FORMAT,
                    p.getProductId(),
                    truncate(p.getName(), 24),
                    p.getCategory(),
                    p.getQuantity(),
                    money(p.getPrice()),
                    p.getStockStatus(),
                    p.getExtraInfo()));
        }
        sb.append("  ").append(list.size()).append(" product(s)\n");
        return sb.toString();
    }

    private String formatSummary() {
        StringBuilder sb = new StringBuilder();
        sb.append("  Total products     : ").append(service.getProductCount()).append('\n');
        sb.append("  Total units        : ").append(service.getTotalUnits()).append('\n');
        sb.append("  Total stock value  : Rs.").append(money(service.getTotalValue())).append('\n');

        Map<StockStatus, Integer> statusCounts = service.getStatusCounts();
        for (StockStatus s : StockStatus.values()) {
            sb.append(String.format("  %-19s: %d%n", s, statusCounts.getOrDefault(s, 0)));
        }
        sb.append("  By category:\n");
        Map<String, Integer> categories = new TreeMap<>(service.getCategoryCounts());
        for (Map.Entry<String, Integer> e : categories.entrySet()) {
            sb.append(String.format("    %-17s: %d%n", e.getKey(), e.getValue()));
        }
        return sb.toString();
    }

    private static String money(double amount) {
        return String.format(Locale.US, "%,.2f", amount);
    }

    private static String truncate(String text, int max) {
        return text.length() <= max ? text : text.substring(0, max - 3) + "...";
    }

    private void printBanner() {
        System.out.println("==============================================================");
        System.out.println("   STOCKSENSE - Smart Inventory Management System");
        System.out.println("   with Low-Stock Alerts, Auto-Save & Activity Logging");
        System.out.println("==============================================================");
    }

    private void printMenu() {
        System.out.println();
        System.out.println("================== MAIN MENU ==================");
        System.out.println("  1. Add Product");
        System.out.println("  2. View All Products");
        System.out.println("  3. Search Product");
        System.out.println("  4. Update Product");
        System.out.println("  5. Delete Product");
        System.out.println("  6. Low-Stock & Out-of-Stock Report");
        System.out.println("  7. Sort Products");
        System.out.println("  8. Inventory Summary");
        System.out.println("  9. Export Report to File");
        System.out.println("  0. Save & Exit");
        System.out.println("===============================================");
    }
}
