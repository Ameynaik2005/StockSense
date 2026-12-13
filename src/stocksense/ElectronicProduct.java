package stocksense;

/** Electronic items that carry a warranty (inheritance + polymorphism). */
public class ElectronicProduct extends Product {

    private int warrantyMonths;

    public ElectronicProduct(String name, int quantity, double price, int warrantyMonths) {
        super(name, quantity, price);
        setWarrantyMonths(warrantyMonths);
    }

    public ElectronicProduct(String productId, String name, int quantity, double price, int warrantyMonths) {
        super(productId, name, quantity, price);
        setWarrantyMonths(warrantyMonths);
    }

    public int getWarrantyMonths() {
        return warrantyMonths;
    }

    public final void setWarrantyMonths(int warrantyMonths) {
        if (warrantyMonths < 0 || warrantyMonths > 120) {
            throw new InvalidInputException("Warranty must be between 0 and 120 months.");
        }
        this.warrantyMonths = warrantyMonths;
    }

    @Override
    public String getCategory() {
        return "Electronic";
    }

    @Override
    public double getGstRate() {
        return 18.0;
    }

    @Override
    public String getExtraInfo() {
        return "Warranty: " + warrantyMonths + " months";
    }

    @Override
    protected String getExtraValue() {
        return String.valueOf(warrantyMonths);
    }
}
