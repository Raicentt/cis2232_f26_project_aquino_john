package info.hccis.student.util;

import java.util.Scanner;

/**
 * Console input helpers shared by the menu and match model.
 * @author John Aquino
 * @since 20261210
 */
public class CisUtility {
    private static final Scanner INPUT = new Scanner(System.in);

    public static String getInputString(String prompt) {
        System.out.print(prompt);
        return INPUT.nextLine().trim();
    }

    public static String getInputString(String prompt, String current) {
        String value = getInputString(prompt + " [" + current + "]: ");
        return value.isEmpty() ? current : value;
    }

    public static int getInputInt(String prompt) {
        while (true) {
            try {
                return Integer.parseInt(getInputString(prompt));
            } catch (NumberFormatException ex) {
                System.out.println("Enter a whole number.");
            }
        }
    }

    public static int getInputInt(String prompt, int current) {
        while (true) {
            String value = getInputString(prompt + " [" + current + "]: ");
            if (value.isEmpty()) { return current; }
            try {
                return Integer.parseInt(value);
            } catch (NumberFormatException ex) {
                System.out.println("Enter a whole number.");
            }
        }
    }
}
