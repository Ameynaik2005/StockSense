package stocksense;

/** Base class for all checked, business-level errors in the inventory system. */
public class InventoryException extends Exception {
    public InventoryException(String message) {
        super(message);
    }
}
