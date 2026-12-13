package stocksense;

/** Thrown when a product with the same ID or name already exists. */
public class DuplicateProductException extends InventoryException {
    public DuplicateProductException(String message) {
        super(message);
    }
}
