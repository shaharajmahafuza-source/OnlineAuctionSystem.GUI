import java.io.*;
import java.util.*;
import java.time.LocalDateTime;
import java.time.format.DateTimeFormatter;

public class ItemManager {
    public static final String ITEMS_FILE = "items.txt";
    private Scanner scanner;

    public ItemManager(Scanner scanner) {
        this.scanner = scanner;
    }

    public void setupDefaultItems() {
        File file = new File(ITEMS_FILE);

        // Create sample auctions if the file is missing, empty, OR every
        // existing auction has already expired -- so the catalogue always
        // shows live, ongoing auctions instead of "No active auctions".
        boolean hasItems = false;
        if (file.exists()) {
            try (BufferedReader br = new BufferedReader(new FileReader(file))) {
                String line;
                while ((line = br.readLine()) != null) {
                    Item existing = Item.fromLine(line, true);
                    if (existing != null) {
                        try {
                            if (!AuctionTimer.isExpired(existing.getDeadline())) {
                                hasItems = true;
                                break;
                            }
                        } catch (IllegalArgumentException ignored) { }
                    }
                }
            } catch (IOException e) {
                System.out.println("Could not check items file. " + e.getMessage());
            }
        }

        if (!hasItems) {
            try (PrintWriter out = new PrintWriter(new FileWriter(ITEMS_FILE))) {
                DateTimeFormatter format = DateTimeFormatter.ofPattern("yyyy-MM-dd HH:mm");
                out.println("101,Vintage Rolex Submariner Watch,5000,"
                        + LocalDateTime.now().plusDays(2).format(format) + ",SuperSeller");
                out.println("102,Alienware Gaming Laptop (RTX 4090),2500,"
                        + LocalDateTime.now().plusDays(3).format(format) + ",TechStore");
                out.println("103,Rare 19th Century Gold Coin,1200,"
                        + LocalDateTime.now().plusDays(4).format(format) + ",AntiqueShop");
                out.println("104,Signed Lionel Messi Jersey,800,"
                        + LocalDateTime.now().plusDays(5).format(format) + ",SportsHub");
                out.println("105,Sony Alpha A7 IV Camera,1800,"
                        + LocalDateTime.now().plusDays(6).format(format) + ",GadgetPro");
            } catch (IOException e) {
                System.out.println("Error setting up default items.");
            }
        }
    }

    public void addNewItem(String seller) {
        System.out.print("Enter Item ID: ");
        String id = scanner.nextLine();
        System.out.print("Enter Item Name: ");
        String name = scanner.nextLine();
        System.out.print("Enter Starting Price ($): ");
        String price = scanner.nextLine();

        try {
            if (!Double.isFinite(Double.parseDouble(price)) || Double.parseDouble(price) < 0) {
                System.out.println("Price cannot be negative.");
                return;
            }
        } catch (NumberFormatException e) {
            System.out.println("Please enter a valid price.");
            return;
        }

        System.out.print("Enter Auction End Time (yyyy-MM-dd HH:mm, e.g. 2026-11-05 18:30): ");
        String deadline = scanner.nextLine();

        try {
            if (!LocalDateTime.now().isBefore(AuctionTimer.parseDeadline(deadline))) {
                System.out.println("Auction end time must be in the future.");
                return;
            }
        } catch (IllegalArgumentException e) {
            System.out.println(e.getMessage());
            return;
        }

        if (findByIdQuietly(id) != null) {
            System.out.println("An item with this ID already exists.");
            return;
        }

        Item item = new Item(id, name, price, deadline, seller);
        try (PrintWriter out = new PrintWriter(new FileWriter(ITEMS_FILE, true))) {
            out.println(item.toFileLine());
            System.out.println("Item successfully listed for auction!");
        } catch (IOException e) {
            System.out.println("Error saving item.");
        }
    }

    // Displays the active auction catalogue once. No loop and no screen clearing.
    public void viewActiveAuctions() {
        setupDefaultItems();
        System.out.println("\n==================== ACTIVE AUCTIONS ====================");
        System.out.printf("%-5s | %-29s | %-12s | %-8s | %-19s%n",
                "ID", "Item Name", "Highest Bid", "Bids", "Time Left");
        System.out.println("--------------------------------------------------------------------------------");

        boolean found = false;
        try (BufferedReader br = new BufferedReader(new FileReader(ITEMS_FILE))) {
            String line;
            while ((line = br.readLine()) != null) {
                Item item = Item.fromLine(line, true);
                if (item == null) continue;

                try {
                    if (!AuctionTimer.isExpired(item.getDeadline())) {
                        found = true;
                        double highest = getHighestBid(item);
                        int bidCount = getBidCount(item.getId());

                        System.out.printf("%-5s | %-29s | $%-11.2f | %-8d | %-19s%n",
                                item.getId(), item.getName(), highest, bidCount,
                                AuctionTimer.getRemainingTime(item.getDeadline()));
                    }
                } catch (IllegalArgumentException e) {
                    System.out.printf("%-5s | %-29s | INVALID DEADLINE%n",
                            item.getId(), item.getName());
                }
            }
        } catch (FileNotFoundException e) {
            System.out.println("No auction items found.");
        } catch (IOException e) {
            System.out.println("Could not read items file.");
        }

        if (!found) System.out.println("No active auctions available.");
        System.out.println("--------------------------------------------------------------------------------");

        System.out.print("Enter an Item ID to view details (or press ENTER to go back): ");
        String id = scanner.nextLine().trim();
        if (!id.isEmpty()) {
            viewAuctionDetails(id);
        }
    }

    public void viewAuctionDetails(String itemId) {
        Item item;
        try {
            item = findById(itemId);
        } catch (Exception e) {
            System.out.println("Could not read item details.");
            return;
        }

        if (item == null) {
            System.out.println("Item not found.");
            return;
        }

        boolean closed = AuctionTimer.isExpired(item.getDeadline());
        System.out.println("\n==================== AUCTION DETAILS ====================");
        System.out.println("Item ID:          " + item.getId());
        System.out.println("Item:             " + item.getName());
        System.out.println("Seller:           " + item.getSeller());
        System.out.println("Starting price:   $" + item.getPrice());
        System.out.println("Current highest:  $" + String.format("%.2f", getHighestBid(item)));
        System.out.println("Total bids:       " + getBidCount(item.getId()));
        System.out.println("Time remaining:   " + AuctionTimer.getRemainingTime(item.getDeadline()));
        System.out.println("Status:           " + (closed ? "CLOSED" : "ACTIVE"));

        System.out.println("\n--- BIDDING HISTORY ---");
        showBidHistory(item.getId());

        if (!closed) {
            System.out.println("\nTo place a bid, return to the dashboard and choose 'Place a Bid'.");
        }
        System.out.println("==========================================================");
    }

    public double getHighestBid(Item item) {
        double highest = item.getPriceValue();

        try (BufferedReader br = new BufferedReader(new FileReader("bids.txt"))) {
            String line;
            while ((line = br.readLine()) != null) {
                String[] parts = line.split(",", -1);
                if (parts.length == 4 && parts[0].equals(item.getId())) {
                    try {
                        double amount = Double.parseDouble(parts[3]);
                        if (amount > highest) highest = amount;
                    } catch (NumberFormatException ignored) { }
                }
            }
        } catch (IOException ignored) {
            // No bid history yet; starting price remains the current price.
        }
        return highest;
    }

    public int getBidCount(String itemId) {
        int count = 0;
        try (BufferedReader br = new BufferedReader(new FileReader("bids.txt"))) {
            String line;
            while ((line = br.readLine()) != null) {
                String[] parts = line.split(",", -1);
                if (parts.length == 4 && parts[0].equals(itemId)) count++;
            }
        } catch (IOException ignored) {
            // No bid file or no bids yet.
        }
        return count;
    }

    private void showBidHistory(String itemId) {
        boolean found = false;
        try (BufferedReader br = new BufferedReader(new FileReader("bids.txt"))) {
            String line;
            while ((line = br.readLine()) != null) {
                String[] parts = line.split(",", -1);
                if (parts.length == 4 && parts[0].equals(itemId)) {
                    found = true;
                    System.out.println("Bidder: " + parts[2] + " | Amount: $" + parts[3]);
                }
            }
        } catch (IOException ignored) {
            // No bid history.
        }
        if (!found) System.out.println("No bids have been placed yet.");
    }

    // Seller view: includes active and closed listings belonging to that seller.
    public void viewItems(String filterSeller) {
        System.out.println("\n-------------------------------------------------------------------------");
        System.out.printf("%-5s | %-29s | %-10s | %-12s | %-20s%n",
                "ID", "Item Name", "Price ($)", "Seller", "Time Left");
        System.out.println("----------------------------------------------------------------------------------------------------");

        boolean hasItems = false;
        try (BufferedReader br = new BufferedReader(new FileReader(ITEMS_FILE))) {
            String line;
            while ((line = br.readLine()) != null) {
                Item item = Item.fromLine(line, true);
                if (item != null &&
                        (filterSeller == null || item.getSeller().equals(filterSeller))) {
                    String remaining;
                    try {
                        remaining = AuctionTimer.getRemainingTime(item.getDeadline());
                    } catch (IllegalArgumentException ex) {
                        remaining = "INVALID DEADLINE";
                    }

                    System.out.printf("%-5s | %-29s | %-10s | %-12s | %-20s%n",
                            item.getId(), item.getName(), item.getPrice(),
                            item.getSeller(), remaining);

                    if (remaining.contains("CLOSED")) {
                        printWinner(item.getId(), item.getName());
                    }
                    hasItems = true;
                }
            }
        } catch (IOException e) {
            System.out.println("Could not read items file.");
        }

        System.out.println("----------------------------------------------------------------------------------------------------");
        if (!hasItems) System.out.println("No items found.");
    }

    private void printWinner(String itemId, String itemName) {
        String winner = null;
        double highestBid = -1;

        try (BufferedReader br = new BufferedReader(new FileReader("bids.txt"))) {
            String line;
            while ((line = br.readLine()) != null) {
                String[] parts = line.split(",", -1);
                if (parts.length == 4 && parts[0].equals(itemId)) {
                    double amount = Double.parseDouble(parts[3]);
                    if (amount > highestBid) {
                        highestBid = amount;
                        winner = parts[2];
                    }
                }
            }
        } catch (FileNotFoundException ignored) {
            // No bids have been placed yet.
        } catch (IOException | NumberFormatException e) {
            System.out.println("Could not read the auction's bid history.");
            return;
        }

        if (winner == null) {
            System.out.println("      -> " + itemName + " ended with no bids. Item is unsold.");
        } else {
            System.out.println("      -> Auction winner: " + winner
                    + " | Winning bid: $" + highestBid);
        }
    }

    private Item findByIdQuietly(String itemId) {
        try {
            return findById(itemId);
        } catch (Exception e) {
            return null;
        }
    }

    public Item findById(String itemId) throws Exception {
        try (BufferedReader br = new BufferedReader(new FileReader(ITEMS_FILE))) {
            String line;
            while ((line = br.readLine()) != null) {
                Item item = Item.fromLine(line, false);
                if (item != null && item.getId().equals(itemId)) {
                    item.getPriceValue();
                    return item;
                }
            }
        }
        return null;
    }
}
