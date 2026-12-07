public class Bid {
    private String itemId;
    private String itemName;
    private String bidder;
    private double amount;

    public Bid(String itemId, String itemName, String bidder, double amount) {
        this.itemId = itemId;
        this.itemName = itemName;
        this.bidder = bidder;
        this.amount = amount;
    }

    public String getItemId() { return itemId; }
    public String getItemName() { return itemName; }
    public String getBidder() { return bidder; }
    public double getAmount() { return amount; }

    public String toFileLine() {
        return itemId + "," + itemName + "," + bidder + "," + amount;
    }
}
