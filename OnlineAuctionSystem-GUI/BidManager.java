import java.io.*;

public class BidManager {
    private static final String BIDS_FILE = "bids.txt";
    private java.util.Scanner scanner;
    private ItemManager itemManager;
    private PaymentProcessor paymentProcessor;

    public BidManager(java.util.Scanner scanner, ItemManager itemManager,
                      PaymentProcessor paymentProcessor) {
        this.scanner = scanner;
        this.itemManager = itemManager;
        this.paymentProcessor = paymentProcessor;
    }

    public void placeBid(String bidderName) {
        System.out.print("Enter the Item ID you want to bid on: ");
        String itemId = scanner.nextLine();

        Item item;
        try {
            item = itemManager.findById(itemId);
        } catch (Exception e) {
            System.out.println("Error reading items.");
            return;
        }

        if (item == null) {
            System.out.println("Error: Item with ID '" + itemId + "' not found!");
            return;
        }

        try {
            if (AuctionTimer.isExpired(item.getDeadline())) {
                System.out.println("This auction has ended. No more bids are accepted.");
                return;
            }
        } catch (IllegalArgumentException e) {
            System.out.println("This item's auction deadline is invalid. Please contact the seller.");
            return;
        }

        double currentPrice = itemManager.getHighestBid(item);
        System.out.println("Item Found: " + item.getName()
                + " | Current Highest Bid: $" + currentPrice);
        System.out.println("Total bids so far: " + itemManager.getBidCount(itemId));
        System.out.println("Time Remaining: " + AuctionTimer.getRemainingTime(item.getDeadline()));
        System.out.print("Enter your bid amount ($): ");

        double bidAmount;
        try {
            bidAmount = Double.parseDouble(scanner.nextLine());
        } catch (NumberFormatException e) {
            System.out.println("Please enter a valid number.");
            return;
        }

        if (!Double.isFinite(bidAmount)) {
            System.out.println("Please enter a valid number.");
            return;
        }

        if (bidAmount <= currentPrice) {
            System.out.println("Failed: Your bid must be higher than the current highest bid ($"
                    + currentPrice + ").");
            return;
        }

        System.out.println("\n[SUCCESS] Bid amount accepted! Proceeding to payment...");
        boolean paymentSuccess = paymentProcessor.processPayment(bidAmount);

        if (paymentSuccess) {
            if (AuctionTimer.isExpired(item.getDeadline())) {
                System.out.println("The auction ended while payment was being processed. Your bid was not recorded.");
                System.out.println("Please contact the project administrator regarding the simulated payment.");
                return;
            }

            // Check again in case another bid was recorded during payment.
            double latestHighest = itemManager.getHighestBid(item);
            if (bidAmount <= latestHighest) {
                System.out.println("Another bidder placed a higher bid while payment was processing.");
                System.out.println("Your bid was not recorded. Current highest bid: $" + latestHighest);
                return;
            }

            Bid bid = new Bid(itemId, item.getName(), bidderName, bidAmount);
            try (PrintWriter out = new PrintWriter(new FileWriter(BIDS_FILE, true))) {
                out.println(bid.toFileLine());
                System.out.println("\n[FINAL SUCCESS] Your bid of $" + bidAmount
                        + " for '" + item.getName() + "' has been officially placed.");
            } catch (IOException e) {
                System.out.println("Error saving your bid.");
            }
        } else {
            System.out.println("\nBid Placement Failed due to unsuccessful payment.");
        }
    }
}
