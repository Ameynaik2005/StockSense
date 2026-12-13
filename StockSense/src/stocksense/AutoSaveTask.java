package stocksense;

import java.io.IOException;

/**
 * Multithreading #1: runs on a background thread (scheduled executor)
 * and saves the inventory to disk every few seconds - but only if
 * something actually changed since the last save.
 */
public class AutoSaveTask implements Runnable {

    private final InventoryService service;
    private final DataStore store;

    public AutoSaveTask(InventoryService service, DataStore store) {
        this.service = service;
        this.store = store;
    }

    @Override
    public void run() {
        try {
            if (service.consumeDirty()) {
                store.save(service.getAllProducts());
                AuditLog.log("AUTOSAVE inventory saved to disk");
            }
        } catch (IOException e) {
            service.markDirty(); // try again on the next round
            System.err.println("\n  [Auto-save failed] " + e.getMessage());
        } catch (RuntimeException e) {
            // never let an exception stop the scheduled task
            System.err.println("\n  [Auto-save error] " + e.getMessage());
        }
    }
}
