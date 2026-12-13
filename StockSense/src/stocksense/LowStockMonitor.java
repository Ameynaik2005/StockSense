package stocksense;

import java.util.HashMap;
import java.util.HashSet;
import java.util.List;
import java.util.Map;
import java.util.Set;

/**
 * Multithreading #2: a daemon thread that wakes up every few seconds,
 * looks for products that are low or out of stock and prints an alert.
 * Each product is announced only once per status change, so the
 * console is not flooded with repeated messages.
 */
public class LowStockMonitor extends Thread {

    private final InventoryService service;
    private final long intervalMillis;
    private final Map<String, StockStatus> alreadyAlerted = new HashMap<>();
    private volatile boolean running = true;

    public LowStockMonitor(InventoryService service, int intervalSeconds) {
        super("LowStockMonitor");
        setDaemon(true); // does not stop the program from exiting
        this.service = service;
        this.intervalMillis = intervalSeconds * 1000L;
    }

    @Override
    public void run() {
        while (running) {
            try {
                Thread.sleep(intervalMillis);
                checkStock();
            } catch (InterruptedException e) {
                break; // shutdown() was called
            } catch (RuntimeException e) {
                System.err.println("\n  [Monitor error] " + e.getMessage());
            }
        }
    }

    private void checkStock() {
        List<Product> problems = service.getLowStockProducts();
        Set<String> currentIds = new HashSet<>();
        for (Product p : problems) {
            currentIds.add(p.getProductId());
            StockStatus status = p.getStockStatus();
            if (alreadyAlerted.get(p.getProductId()) != status) {
                alreadyAlerted.put(p.getProductId(), status);
                System.out.println("\n  [ALERT] " + p.getName() + " (" + p.getProductId() + ") is "
                        + status + " - " + p.getQuantity() + " unit(s) left.");
            }
        }
        alreadyAlerted.keySet().retainAll(currentIds); // forget products that were restocked
    }

    public void shutdown() {
        running = false;
        interrupt();
    }
}
