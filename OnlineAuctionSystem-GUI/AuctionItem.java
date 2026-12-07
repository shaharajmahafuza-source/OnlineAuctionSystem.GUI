import java.time.LocalDate;

public class AuctionItem {

    private String id;
    private String name;
    private double startingPrice;
    private LocalDate deadline;
    private String seller;
    private String category;
    private boolean closed;

    public AuctionItem(
            String id,
            String name,
            double startingPrice,
            LocalDate deadline,
            String seller,
            String category) {

        this.id = id;
        this.name = name;
        this.startingPrice = startingPrice;
        this.deadline = deadline;
        this.seller = seller;
        this.category = category;
        this.closed = false;
    }

    public String getId() {
        return id;
    }

    public String getName() {
        return name;
    }

    public double getStartingPrice() {
        return startingPrice;
    }

    public LocalDate getDeadline() {
        return deadline;
    }

    public String getSeller() {
        return seller;
    }

    public String getCategory() {
        return category;
    }

    public boolean isClosed() {
        return closed;
    }

    public void closeAuction() {
        closed = true;
    }

    public boolean isExpired() {
        return LocalDate.now().isAfter(deadline);
    }

    public String toFileString() {

        return id + "," +
               name + "," +
               startingPrice + "," +
               deadline + "," +
               seller + "," +
               category;
    }
}