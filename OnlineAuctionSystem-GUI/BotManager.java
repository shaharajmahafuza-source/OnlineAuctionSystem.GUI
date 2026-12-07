import java.io.*;
import java.util.Scanner;

// Simple demo bots that place automatic bids without real payment.
public class BotManager {
    private final Scanner scanner;
    private final ItemManager itemManager;

    public BotManager(Scanner scanner, ItemManager itemManager) {
        this.scanner = scanner;
        this.itemManager = itemManager;
    }

    public void runBots() {
        System.out.println("\n--- AUCTION BOTS (SIMULATION) ---");
        System.out.println("Bots are demo bidders. They do not use real money.");
        System.out.print("Enter Item ID (or 0 to go back): ");
        String id = scanner.nextLine().trim();
        if (id.equals("0") || id.isEmpty()) return;

        Item item;
        try { item = itemManager.findById(id); }
        catch (Exception e) { System.out.println("Could not read auction data."); return; }
        if (item == null) { System.out.println("Item not found."); return; }
        if (AuctionTimer.isExpired(item.getDeadline())) {
            System.out.println("This auction is already closed."); return;
        }

        double current = itemManager.getHighestBid(item);
        System.out.print("How many bot bids? (1-5): ");
        int rounds;
        try { rounds = Integer.parseInt(scanner.nextLine()); }
        catch (NumberFormatException e) { System.out.println("Enter a number."); return; }
        if (rounds < 1 || rounds > 5) { System.out.println("Choose between 1 and 5."); return; }

        try (PrintWriter out = new PrintWriter(new FileWriter("bids.txt", true))) {
            for (int i = 1; i <= rounds; i++) {
                if (AuctionTimer.isExpired(item.getDeadline())) break;
                current += Math.max(1.0, current * 0.05);
                current = Math.round(current * 100.0) / 100.0;
                String bot = "AuctionBot" + i;
                out.println(id + "," + item.getName() + "," + bot + "," + current);
                System.out.println(bot + " placed a demo bid: $" + current);
            }
            System.out.println("Bot simulation completed.");
        } catch (IOException e) { System.out.println("Could not save bot bids."); }
    }
}
