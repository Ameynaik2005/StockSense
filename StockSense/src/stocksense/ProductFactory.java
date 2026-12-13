package stocksense;

import java.time.LocalDate;

/** Builds the correct Product subclass from a CSV line read from the data file. */
public final class ProductFactory {

    private ProductFactory() {
    }

    /**
     * Line format: CATEGORY,ID,NAME,QUANTITY,PRICE,EXTRA
     *
     * @throws RuntimeException (NumberFormatException, DateTimeParseException,
     *                          InvalidInputException) if the line is damaged
     */
    public static Product fromCsv(String line) {
        String[] f = line.split(",", -1);
        if (f.length != 6) {
            throw new InvalidInputException("Expected 6 fields but found " + f.length);
        }
        String category = f[0].trim().toUpperCase();
        String id = f[1].trim();
        String name = f[2];
        int quantity = Integer.parseInt(f[3].trim());
        double price = Double.parseDouble(f[4].trim());
        String extra = f[5].trim();

        switch (category) {
            case "PERISHABLE":
                return new PerishableProduct(id, name, quantity, price, LocalDate.parse(extra));
            case "ELECTRONIC":
                return new ElectronicProduct(id, name, quantity, price, Integer.parseInt(extra));
            case "GENERAL":
                return new GeneralProduct(id, name, quantity, price);
            default:
                throw new InvalidInputException("Unknown category: " + f[0]);
        }
    }
}
