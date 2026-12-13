package stocksense;

/** Everyday items with no expiry or warranty (stationery, tools, clothes...). */
public class GeneralProduct extends Product {

    public GeneralProduct(String name, int quantity, double price) {
        super(name, quantity, price);
    }

    public GeneralProduct(String productId, String name, int quantity, double price) {
        super(productId, name, quantity, price);
    }

    @Override
    public String getCategory() {
        return "General";
    }

    @Override
    public double getGstRate() {
        return 12.0;
    }

    @Override
    public String getExtraInfo() {
        return "-";
    }

    @Override
    protected String getExtraValue() {
        return "-";
    }
}
