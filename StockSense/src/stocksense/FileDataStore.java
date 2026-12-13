package stocksense;

import java.io.BufferedReader;
import java.io.BufferedWriter;
import java.io.IOException;
import java.nio.charset.StandardCharsets;
import java.nio.file.Files;
import java.nio.file.Path;
import java.nio.file.Paths;
import java.nio.file.StandardCopyOption;
import java.util.ArrayList;
import java.util.Collection;
import java.util.List;

/**
 * File handling: stores products in a CSV file.
 * Saving writes to a temporary file first and then replaces the real file,
 * so a crash in the middle of saving can never corrupt the data.
 */
public class FileDataStore implements DataStore {

    private static final String HEADER = "category,id,name,quantity,price,extra";
    private final Path file;

    public FileDataStore(String fileName) {
        this.file = Paths.get(fileName);
    }

    @Override
    public synchronized void save(Collection<Product> products) throws IOException {
        Path temp = Paths.get(file.toString() + ".tmp");
        try (BufferedWriter writer = Files.newBufferedWriter(temp, StandardCharsets.UTF_8)) {
            writer.write(HEADER);
            writer.newLine();
            for (Product p : products) {
                writer.write(p.toCsv());
                writer.newLine();
            }
        }
        Files.move(temp, file, StandardCopyOption.REPLACE_EXISTING);
    }

    @Override
    public synchronized List<Product> load() throws IOException {
        List<Product> products = new ArrayList<>();
        if (!Files.exists(file)) {
            return products; // first run - nothing saved yet
        }
        try (BufferedReader reader = Files.newBufferedReader(file, StandardCharsets.UTF_8)) {
            String line;
            int lineNumber = 0;
            while ((line = reader.readLine()) != null) {
                lineNumber++;
                if (line.trim().isEmpty() || line.startsWith("category,")) {
                    continue; // skip blank lines and the header
                }
                try {
                    products.add(ProductFactory.fromCsv(line));
                } catch (RuntimeException e) {
                    System.err.println("  Warning: skipped damaged line " + lineNumber
                            + " in " + file + " (" + e.getMessage() + ")");
                }
            }
        }
        return products;
    }
}
