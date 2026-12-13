package stocksense;

/**
 * Stock status of a product. It is never typed in by the user -
 * it is derived automatically from the quantity (see Product.getStockStatus()).
 */
public enum StockStatus {
    IN_STOCK("In Stock"),
    LOW_STOCK("Low Stock"),
    OUT_OF_STOCK("Out of Stock");

    private final String label;

    StockStatus(String label) {
        this.label = label;
    }

    public String getLabel() {
        return label;
    }

    @Override
    public String toString() {
        return label;
    }
}
