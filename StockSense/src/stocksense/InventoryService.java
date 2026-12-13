package stocksense;

import java.util.ArrayList;
import java.util.Collection;
import java.util.Comparator;
import java.util.HashMap;
import java.util.HashSet;
import java.util.List;
import java.util.Map;
import java.util.Set;
import java.util.concurrent.atomic.AtomicBoolean;

/**
 * Business logic of the inventory.
 * Collections used:
 * HashMap  - productId -> Product (fast lookup by ID)
 * HashSet  - product names already in use (duplicate check)
 * ArrayList - sorted/filtered lists returned to the menu
 * Methods are synchronized because the menu thread, the auto-save thread
 * and the low-stock monitor thread all use this object.
 */
public class InventoryService {

    private static final Comparator<Product> BY_ID = Comparator
            .comparingInt((Product p) -> p.getProductId().length())
            .thenComparing(Product::getProductId);

    private final Map<String, Product> products = new HashMap<>();
    private final Set<String> usedNames = new HashSet<>();
    private final AtomicBoolean dirty = new AtomicBoolean(false);

    // ------------------------------------------------------------------ create
    public synchronized void addProduct(Product p) throws DuplicateProductException {
        register(p);
        dirty.set(true);
        AuditLog.log("ADD    " + p.getProductId() + " | " + p.getName() + " | qty=" + p.getQuantity());
    }

    /** Loads products read from the file. Returns how many were skipped as duplicates. */
    public synchronized int loadProducts(Collection<Product> loaded) {
        int skipped = 0;
        for (Product p : loaded) {
            try {
                register(p);
            } catch (DuplicateProductException e) {
                skipped++;
                System.err.println("  Warning: skipped duplicate while loading - " + e.getMessage());
            }
        }
        return skipped;
    }

    private void register(Product p) throws DuplicateProductException {
        String key = p.getName().toLowerCase();
        if (products.containsKey(p.getProductId())) {
            throw new DuplicateProductException("Product ID already exists: " + p.getProductId());
        }
        if (usedNames.contains(key)) {
            throw new DuplicateProductException("A product named '" + p.getName() + "' already exists.");
        }
        products.put(p.getProductId(), p);
        usedNames.add(key);
    }

    // -------------------------------------------------------------------- read
    public synchronized Product findById(String productId) throws ProductNotFoundException {
        String id = productId == null ? "" : productId.trim().toUpperCase();
        Product p = products.get(id);
        if (p == null) {
            throw new ProductNotFoundException(id);
        }
        return p;
    }

    public synchronized boolean nameExists(String name) {
        return usedNames.contains(Product.normalizeName(name).toLowerCase());
    }

    public synchronized List<Product> getAllProducts() {
        List<Product> list = new ArrayList<>(products.values());
        list.sort(BY_ID);
        return list;
    }

    public synchronized List<Product> getSorted(Comparator<Product> comparator) {
        List<Product> list = new ArrayList<>(products.values());
        list.sort(comparator);
        return list;
    }

    /** Matches the keyword against product ID, name and category. */
    public synchronized List<Product> searchByKeyword(String keyword) {
        String k = keyword.trim().toLowerCase();
        List<Product> result = new ArrayList<>();
        for (Product p : products.values()) {
            if (p.getName().toLowerCase().contains(k)
                    || p.getProductId().toLowerCase().contains(k)
                    || p.getCategory().toLowerCase().contains(k)) {
                result.add(p);
            }
        }
        result.sort(BY_ID);
        return result;
    }

    public synchronized List<Product> searchByStatus(StockStatus status) {
        List<Product> result = new ArrayList<>();
        for (Product p : products.values()) {
            if (p.getStockStatus() == status) {
                result.add(p);
            }
        }
        result.sort(BY_ID);
        return result;
    }

    /** Products that are low on stock or completely out of stock (lowest quantity first). */
    public synchronized List<Product> getLowStockProducts() {
        List<Product> result = new ArrayList<>();
        for (Product p : products.values()) {
            if (p.getStockStatus() != StockStatus.IN_STOCK) {
                result.add(p);
            }
        }
        result.sort(Comparator.comparingInt(Product::getQuantity).thenComparing(BY_ID));
        return result;
    }

    // ------------------------------------------------------------------ update
    public synchronized void updateName(String productId, String newName)
            throws ProductNotFoundException, DuplicateProductException {
        Product p = findById(productId);
        String oldName = p.getName();
        p.setName(newName); // validates; throws InvalidInputException if bad
        String oldKey = oldName.toLowerCase();
        String newKey = p.getName().toLowerCase();
        if (!newKey.equals(oldKey) && usedNames.contains(newKey)) {
            p.setName(oldName); // undo
            throw new DuplicateProductException("A product named '" + newName.trim() + "' already exists.");
        }
        usedNames.remove(oldKey);
        usedNames.add(newKey);
        dirty.set(true);
        AuditLog.log("UPDATE " + p.getProductId() + " | name: " + oldName + " -> " + p.getName());
    }

    public synchronized void updatePrice(String productId, double newPrice) throws ProductNotFoundException {
        Product p = findById(productId);
        double old = p.getPrice();
        p.setPrice(newPrice);
        dirty.set(true);
        AuditLog.log("UPDATE " + p.getProductId() + " | price: " + old + " -> " + p.getPrice());
    }

    public synchronized void setQuantity(String productId, int newQuantity) throws ProductNotFoundException {
        Product p = findById(productId);
        int old = p.getQuantity();
        p.setQuantity(newQuantity);
        dirty.set(true);
        AuditLog.log("UPDATE " + p.getProductId() + " | qty: " + old + " -> " + p.getQuantity());
    }

    public synchronized void stockIn(String productId, int amount) throws ProductNotFoundException {
        Product p = findById(productId);
        p.addStock(amount);
        dirty.set(true);
        AuditLog.log("STOCK+ " + p.getProductId() + " | +" + amount + " -> qty=" + p.getQuantity());
    }

    public synchronized void stockOut(String productId, int amount) throws ProductNotFoundException {
        Product p = findById(productId);
        p.removeStock(amount);
        dirty.set(true);
        AuditLog.log("STOCK- " + p.getProductId() + " | -" + amount + " -> qty=" + p.getQuantity());
    }

    // ------------------------------------------------------------------ delete
    public synchronized Product removeProduct(String productId) throws ProductNotFoundException {
        Product p = findById(productId);
        products.remove(p.getProductId());
        usedNames.remove(p.getName().toLowerCase());
        dirty.set(true);
        AuditLog.log("DELETE " + p.getProductId() + " | " + p.getName());
        return p;
    }

    // ------------------------------------------------------------------- stats
    public synchronized int getProductCount() {
        return products.size();
    }

    public synchronized long getTotalUnits() {
        long total = 0;
        for (Product p : products.values()) {
            total += p.getQuantity();
        }
        return total;
    }

    public synchronized double getTotalValue() {
        double total = 0;
        for (Product p : products.values()) {
            total += p.getTotalValue();
        }
        return total;
    }

    public synchronized Map<String, Integer> getCategoryCounts() {
        Map<String, Integer> counts = new HashMap<>();
        for (Product p : products.values()) {
            counts.merge(p.getCategory(), 1, Integer::sum);
        }
        return counts;
    }

    public synchronized Map<StockStatus, Integer> getStatusCounts() {
        Map<StockStatus, Integer> counts = new HashMap<>();
        for (Product p : products.values()) {
            counts.merge(p.getStockStatus(), 1, Integer::sum);
        }
        return counts;
    }

    // ------------------------------------------------- dirty flag (auto-save)
    /** Returns true (and resets the flag) if something changed since the last save. */
    public boolean consumeDirty() {
        return dirty.getAndSet(false);
    }

    public void markDirty() {
        dirty.set(true);
    }

    public void markClean() {
        dirty.set(false);
    }
}
