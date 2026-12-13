package stocksense;

import java.io.IOException;
import java.util.Collection;
import java.util.List;

/**
 * Abstraction over "where products are stored".
 * Today it is a CSV file (FileDataStore); tomorrow it could be a database
 * without changing the rest of the application.
 */
public interface DataStore {
    void save(Collection<Product> products) throws IOException;

    List<Product> load() throws IOException;
}
