package stocksense;

import java.time.LocalDate;

/** Food and other items that expire (inheritance + polymorphism). */
public class PerishableProduct extends Product {

    private LocalDate expiryDate;

    public PerishableProduct(String name, int quantity, double price, LocalDate expiryDate) {
        super(name, quantity, price);
        setExpiryDate(expiryDate);
    }

    public PerishableProduct(String productId, String name, int quantity, double price, LocalDate expiryDate) {
        super(productId, name, quantity, price);
        setExpiryDate(expiryDate);
    }

    public LocalDate getExpiryDate() {
        return expiryDate;
    }

    public final void setExpiryDate(LocalDate expiryDate) {
        if (expiryDate == null) {
            throw new InvalidInputException("Expiry date cannot be empty.");
        }
        this.expiryDate = expiryDate;
    }

    public boolean isExpired() {
        return expiryDate.isBefore(LocalDate.now());
    }

    @Override
    public String getCategory() {
        return "Perishable";
    }

    @Override
    public double getGstRate() {
        return 5.0;
    }

    @Override
    public String getExtraInfo() {
        return "Expires: " + expiryDate + (isExpired() ? " (EXPIRED)" : "");
    }

    @Override
    protected String getExtraValue() {
        return expiryDate.toString();
    }
}
