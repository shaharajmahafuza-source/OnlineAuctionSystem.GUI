import java.io.*;
import java.util.Scanner;

public class Admin {
    private final Scanner scanner;
    public Admin(Scanner scanner) { this.scanner = scanner; }

    public void adminMenu() {
        while (true) {
            System.out.println("\n========== ADMIN PANEL ==========");
            System.out.println("1. View Users");
            System.out.println("2. View All Auctions");
            System.out.println("3. View All Bids");
            System.out.println("4. Logout / Back");
            System.out.print("Choose: ");
            String choice = scanner.nextLine();
            switch (choice) {
                case "1": showFile("users.txt", "REGISTERED USERS"); break;
                case "2": showFile("items.txt", "ALL AUCTIONS"); break;
                case "3": showFile("bids.txt", "ALL BIDS"); break;
                case "4": return;
                default: System.out.println("Invalid choice!");
            }
        }
    }

    private void showFile(String file, String title) {
        System.out.println("\n--------- " + title + " ---------");
        try (BufferedReader br = new BufferedReader(new FileReader(file))) {
            String line;
            boolean found = false;
            while ((line = br.readLine()) != null) { System.out.println(line); found = true; }
            if (!found) System.out.println("No records found.");
        } catch (IOException e) { System.out.println("No data available yet."); }
    }
}
