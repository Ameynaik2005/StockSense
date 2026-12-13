package stocksense;

import java.time.LocalDate;
import java.time.format.DateTimeParseException;
import java.util.Scanner;

/**
 * Safe console input. Every method keeps asking until the user types a valid
 * value, so a typo can never crash the program (exception handling).
 * If the input stream is closed, Scanner throws NoSuchElementException,
 * which the main menu catches to exit cleanly.
 */
public class InputHelper {

    private final Scanner scanner;

    public InputHelper(Scanner scanner) {
        this.scanner = scanner;
    }

    public String readLine(String prompt) {
        System.out.print(prompt);
        return scanner.nextLine().trim();
    }

    public String readNonEmpty(String prompt) {
        while (true) {
            String s = readLine(prompt);
            if (!s.isEmpty()) {
                return s;
            }
            System.out.println("  This field cannot be empty.");
        }
    }

    public int readInt(String prompt, int min, int max) {
        while (true) {
            String s = readLine(prompt);
            try {
                int value = Integer.parseInt(s);
                if (value < min || value > max) {
                    System.out.println("  Please enter a number between " + min + " and " + max + ".");
                    continue;
                }
                return value;
            } catch (NumberFormatException e) {
                System.out.println("  Invalid number. Please enter a whole number.");
            }
        }
    }

    public double readDouble(String prompt, double min, double max) {
        while (true) {
            String s = readLine(prompt);
            try {
                double value = Double.parseDouble(s);
                if (Double.isNaN(value) || Double.isInfinite(value) || value < min || value > max) {
                    System.out.println("  Please enter an amount between " + min + " and " + (long) max + ".");
                    continue;
                }
                return value;
            } catch (NumberFormatException e) {
                System.out.println("  Invalid amount. Example: 49.99");
            }
        }
    }

    public LocalDate readDate(String prompt, LocalDate earliestAllowed) {
        while (true) {
            String s = readLine(prompt);
            try {
                LocalDate date = LocalDate.parse(s);
                if (date.isBefore(earliestAllowed)) {
                    System.out.println("  Date cannot be before " + earliestAllowed + ".");
                    continue;
                }
                return date;
            } catch (DateTimeParseException e) {
                System.out.println("  Invalid date. Use the format yyyy-MM-dd (example: 2027-03-15).");
            }
        }
    }

    public boolean confirm(String prompt) {
        while (true) {
            String s = readLine(prompt + " (y/n): ").toLowerCase();
            if (s.equals("y") || s.equals("yes")) {
                return true;
            }
            if (s.equals("n") || s.equals("no")) {
                return false;
            }
            System.out.println("  Please type y or n.");
        }
    }
}
