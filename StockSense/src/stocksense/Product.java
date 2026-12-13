package stocksense;

import java.util.Objects;

/**
 * Abstract base class for every product.
 * Demonstrates: abstraction, encapsulation, constructors, this, static members,
 * interfaces (Persistable, Comparable) and polymorphism (abstract methods
 * implemented differently in each subclass).
 */
public abstract class Product implements Persistable, Comparable<Product> {

    // ---- static members (shared by all products) ----
    public static final int LOW_STOCK_THRESHOLD = 10;
    public static final int MAX_QUANTITY = 1_000_000;
    public static final double MAX_PRICE = 10_000_000;
    private static int nextIdNumber = 1001;

    // ---- encapsulated state ----
    private final String productId;
    private String name;
    private int quantity;
    private double price;

    /** Creates a product with an auto-generated ID. */
    protected Product(String name, int quantity, double price) {
        this(generateId(), name, quantity, price);
    }

    /** Creates a product with a given ID (used when loading from file). */
    protected Product(String productId, String name, int quantity, double price) {
        if (productId == null || productId.trim().isEmpty()) {
            throw new InvalidInputException("Product ID cannot be empty.");
        }
        this.productId = productId.trim().toUpperCase();
        setName(name);
        setQuantity(quantity);
        setPrice(price);
        syncIdCounter(this.productId);
    }

    // ---- static helpers ----
    private static synchronized String generateId() {
        return "P" + nextIdNumber++;
    }

    /** Makes sure newly generated IDs never clash with IDs loaded from the file. */
    private static synchronized void syncIdCounter(String id) {
        if (id.matches("P\\d+")) {
            try {
                int number = Integer.parseInt(id.substring(1));
                if (number >= nextIdNumber) {
                    nextIdNumber = number + 1;
                }
            } catch (NumberFormatException ignored) {
                // very long numeric ID - just ignore it
            }
        }
    }

    /** Cleans a name the same way setName() does (used for duplicate checks). */
    public static String normalizeName(String raw) {
        return raw == null ? "" : raw.replace(',', ' ').trim();
    }

    // ---- getters / validated setters ----
    public String getProductId() {
        return productId;
    }

    public String getName() {
        return name;
    }

    public final void setName(String name) {
        String clean = normalizeName(name);
        if (clean.isEmpty()) {
            throw new InvalidInputException("Product name cannot be empty.");
        }
        if (clean.length() > 40) {
            throw new InvalidInputException("Product name must be 40 characters or fewer.");
        }
        this.name = clean;
    }

    public int getQuantity() {
        return quantity;
    }

    public final void setQuantity(int quantity) {
        if (quantity < 0 || quantity > MAX_QUANTITY) {
            throw new InvalidInputException("Quantity must be between 0 and " + MAX_QUANTITY + ".");
        }
        this.quantity = quantity;
    }

    public double getPrice() {
        return price;
    }

    public final void setPrice(double price) {
        if (Double.isNaN(price) || Double.isInfinite(price) || price < 0 || price > MAX_PRICE) {
            throw new InvalidInputException("Price must be between 0 and " + (long) MAX_PRICE + ".");
        }
        this.price = price;
    }

    // ---- business behaviour ----
    public void addStock(int amount) {
        if (amount <= 0) {
            throw new InvalidInputException("Amount must be greater than zero.");
        }
        if ((long) quantity + amount > MAX_QUANTITY) {
            throw new InvalidInputException("Stock cannot exceed " + MAX_QUANTITY + " units.");
        }
        quantity += amount;
    }

    public void removeStock(int amount) {
        if (amount <= 0) {
            throw new InvalidInputException("Amount must be greater than zero.");
        }
        if (amount > quantity) {
            throw new InvalidInputException("Not enough stock. Only " + quantity + " unit(s) available.");
        }
        quantity -= amount;
    }

    /** Stock status is derived from quantity, so it can never be out of sync. */
    public StockStatus getStockStatus() {
        if (quantity == 0) {
            return StockStatus.OUT_OF_STOCK;
        }
        if (quantity <= LOW_STOCK_THRESHOLD) {
            return StockStatus.LOW_STOCK;
        }
        return StockStatus.IN_STOCK;
    }

    public double getTotalValue() {
        return quantity * price;
    }

    public double getPriceWithGst() {
        return price * (1 + getGstRate() / 100.0);
    }

    // ---- polymorphic behaviour: every subclass answers differently ----
    public abstract String getCategory();

    /** GST percentage that applies to this kind of product. */
    public abstract double getGstRate();

    /** Human-readable extra detail (expiry date, warranty...). */
    public abstract String getExtraInfo();

    /** Raw extra value written to the CSV file. */
    protected abstract String getExtraValue();

    @Override
    public String toCsv() {
        return String.join(",",
                getCategory().toUpperCase(),
                productId,
                name,
                String.valueOf(quantity),
                String.valueOf(price),
                getExtraValue());
    }

    @Override
    public int compareTo(Product other) {
        int byName = name.compareToIgnoreCase(other.name);
        return byName != 0 ? byName : productId.compareTo(other.productId);
    }

    @Override
    public boolean equals(Object o) {
        if (this == o) {
            return true;
        }
        if (!(o instanceof Product)) {
            return false;
        }
        return productId.equals(((Product) o).productId);
    }

    @Override
    public int hashCode() {
        return Objects.hash(productId);
    }

    @Override
    public String toString() {
        return productId + " - " + name + " (" + quantity + " units, Rs." + price + ")";
    }
}
