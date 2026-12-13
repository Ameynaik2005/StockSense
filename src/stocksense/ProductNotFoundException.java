package stocksense;

/** Thrown when a product ID does not exist in the inventory. */
public class ProductNotFoundException extends InventoryException {
    public ProductNotFoundException(String productId) {
        super("No product found with ID: " + productId);
    }
}
