public class Notification {

    public void outbidNotification(
            String username,
            String itemName,
            double newBid) {

        System.out.println(
            "\n[NOTIFICATION] " +
            username +
            ", you have been outbid on " +
            itemName +
            ". New bid: $" +
            newBid
        );
    }

    public void winnerNotification(
            String username,
            String itemName) {

        System.out.println(
            "\n[NOTIFICATION] Congratulations " +
            username +
            "! You won the auction for " +
            itemName + "!"
        );
    }
}