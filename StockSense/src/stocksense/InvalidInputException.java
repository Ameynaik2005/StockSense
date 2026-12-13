package stocksense;

/**
 * Thrown when a value breaks a rule (negative price, empty name, too much stock removed...).
 * It is unchecked so that the setters in Product stay easy to use.
 */
public class InvalidInputException extends IllegalArgumentException {
    public InvalidInputException(String message) {
        super(message);
    }
}
