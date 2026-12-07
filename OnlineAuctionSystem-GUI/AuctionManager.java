import java.io.*;
import java.time.LocalDate;
import java.util.*;

public class AuctionManager {

    private static final String ITEMS_FILE = "items.txt";

    private Scanner scanner;

    public AuctionManager(Scanner scanner) {
        this.scanner = scanner;
    }

    public void addNewItem(String seller) {

        System.out.print("Enter Item ID: ");
        String id = scanner.nextLine();

        System.out.print("Enter Item Name: ");
        String name = scanner.nextLine();

        System.out.print("Enter Category: ");
        String category = scanner.nextLine();

        System.out.print("Enter Starting Price ($): ");
        double price = scanner.nextDouble();
        scanner.nextLine();

        System.out.print("Enter Deadline (YYYY-MM-DD): ");
        LocalDate deadline =
                LocalDate.parse(scanner.nextLine());

        AuctionItem item = new AuctionItem(
                id,
                name,
                price,
                deadline,
                seller,
                category
        );

        FileManager.save(ITEMS_FILE, item.toFileString());

        System.out.println("Item successfully listed!");
    }

    public void viewItems() {

        checkExpiredAuctions();

        System.out.println("\n---------------- AUCTIONS ----------------");

        try (BufferedReader br =
                     new BufferedReader(new FileReader(ITEMS_FILE))) {

            String line;

            while ((line = br.readLine()) != null) {

                String[] item = line.split(",");

                if (item.length >= 6) {

                    System.out.println(
                        "ID: " + item[0] +
                        " | " + item[1] +
                        " | Price: $" + item[2] +
                        " | Category: " + item[5] +
                        " | Deadline: " + item[3] +
                        " | Seller: " + item[4]
                    );
                }
            }

        } catch (IOException e) {
            System.out.println("Could not read items.");
        }
    }

    public void viewMyListings(String seller) {

        System.out.println("\n--------- MY LISTINGS ---------");

        try (BufferedReader br =
                     new BufferedReader(new FileReader(ITEMS_FILE))) {

            String line;

            while ((line = br.readLine()) != null) {

                String[] item = line.split(",");

                if (item.length >= 6 &&
                    item[4].equals(seller)) {

                    System.out.println(
                        item[0] + " | " +
                        item[1] + " | $" +
                        item[2] + " | " +
                        item[3]
                    );
                }
            }

        } catch (IOException e) {
            System.out.println("Could not read items.");
        }
    }

    public void searchByCategory() {

        System.out.print("Enter Category: ");
        String category = scanner.nextLine();

        try (BufferedReader br =
                     new BufferedReader(new FileReader(ITEMS_FILE))) {

            String line;

            while ((line = br.readLine()) != null) {

                String[] item = line.split(",");

                if (item.length >= 6 &&
                    item[5].equalsIgnoreCase(category)) {

                    System.out.println(
                        item[0] + " | " +
                        item[1] + " | $" +
                        item[2]
                    );
                }
            }

        } catch (IOException e) {
            System.out.println("Error searching auctions.");
        }
    }

    public void checkExpiredAuctions() {

        try (BufferedReader br =
                     new BufferedReader(new FileReader(ITEMS_FILE))) {

            String line;

            while ((line = br.readLine()) != null) {

                String[] item = line.split(",");

                if (item.length >= 6) {

                    LocalDate deadline =
                            LocalDate.parse(item[3]);

                    if (LocalDate.now().isAfter(deadline)) {

                        System.out.println(
                            "[AUCTION CLOSED] " + item[1]
                        );
                    }
                }
            }

        } catch (Exception e) {
            System.out.println("Error checking deadlines.");
        }
    }
}