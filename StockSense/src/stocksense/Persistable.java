package stocksense;

/** Anything that can be written to a file as one CSV line. */
public interface Persistable {
    String toCsv();
}
