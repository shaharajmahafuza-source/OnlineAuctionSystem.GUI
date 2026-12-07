import java.util.*;

public class OnlineAuctionSystem {
    private static Scanner scanner = new Scanner(System.in);
    private static User loggedInUser = null;

    private static UserManager userManager = new UserManager(scanner);
    private static ItemManager itemManager = new ItemManager(scanner);
    private static PaymentProcessor paymentProcessor = new PaymentProcessor(scanner);
    private static BidManager bidManager =
            new BidManager(scanner, itemManager, paymentProcessor);
    private static BotManager botManager = new BotManager(scanner, itemManager);
    private static Admin admin = new Admin(scanner);

    public static void main(String[] args) {
        itemManager.setupDefaultItems();
        System.out.println("Auction data folder: " + new java.io.File(".").getAbsolutePath());

        System.out.println("==========================================");
        System.out.println("       Welcome to Online Auction System");
        System.out.println("==========================================");

        while (true) {
            if (loggedInUser == null) showMainMenu();
            else if (loggedInUser.getRole().equals("GUEST")) showGuestMenu();
            else if (loggedInUser.getRole().equals("ADMIN")) adminMenu();
            else showDashboard();
        }
    }

    private static void showMainMenu() {
        System.out.println("\n1. Register");
        System.out.println("2. Login");
        System.out.println("3. Continue as Guest");
        System.out.println("4. Exit");
        System.out.print("Choose an option: ");

        int choice = readChoice();
        switch (choice) {
            case 1: userManager.registerUser(); break;
            case 2: showLoginMenu(); break;
            case 3:
                loggedInUser = new User("Guest", "", "GUEST");
                System.out.println("\nContinuing as Guest. You can view auctions, but cannot bid or sell items.");
                break;
            case 4:
                System.out.println("Exiting System. Goodbye!");
                System.exit(0);
                break;
            default: System.out.println("Invalid choice! Try again.");
        }
    }


    private static void showLoginMenu() {
        while (true) {
            System.out.println("\n--- LOGIN ---");
            System.out.println("1. Login to Account");
            System.out.println("2. Forgot Password");
            System.out.println("3. Back to Main Menu");
            System.out.print("Choose an option: ");

            int choice = readChoice();
            switch (choice) {
                case 1:
                    System.out.print("Enter Username: ");
                    String loginName = scanner.nextLine();
                    System.out.print("Enter Password: ");
                    String loginPass = scanner.nextLine();
                    if (loginName.equals("admin") && loginPass.equals("Admin@123")) {
                        loggedInUser = new User("admin", "", "ADMIN");
                        System.out.println("Admin login successful.");
                    } else {
                        // Reuse the existing login flow for regular accounts.
                        loggedInUser = userManager.loginUserWithCredentials(loginName, loginPass);
                    }
                    return;
                case 2:
                    userManager.forgotPassword();
                    return;
                case 3:
                    return;
                default:
                    System.out.println("Invalid choice! Try again.");
            }
        }
    }

    private static void showDashboard() {
        if (loggedInUser.getRole().equals("SELLER")) sellerMenu();
        else if (loggedInUser.getRole().equals("BIDDER")) bidderMenu();
    }

    private static void sellerMenu() {
        System.out.println("\n--- SELLER DASHBOARD ---");
        System.out.println("1. List New Item for Auction");
        System.out.println("2. View My Listings");
        System.out.println("3. Logout / Back to Main Menu");
        System.out.print("Choose an option: ");
        int choice = readChoice();
        switch (choice) {
            case 1: itemManager.addNewItem(loggedInUser.getUsername()); break;
            case 2: itemManager.viewItems(loggedInUser.getUsername()); break;
            case 3: case 0: logout(); break;
            default: System.out.println("Invalid choice!");
        }
    }

    private static void bidderMenu() {
        System.out.println("\n--- BIDDER DASHBOARD ---");
        System.out.println("1. View Active Auctions");
        System.out.println("2. Place a Bid");
        System.out.println("3. Run Auction Bots (demo)");
        System.out.println("4. Logout / Back to Main Menu");
        System.out.print("Choose an option: ");
        int choice = readChoice();
        switch (choice) {
            case 1: itemManager.viewActiveAuctions(); break;
            case 2: bidManager.placeBid(loggedInUser.getUsername()); break;
            case 3: botManager.runBots(); break;
            case 4: case 0: logout(); break;
            default: System.out.println("Invalid choice!");
        }
    }

    private static void adminMenu() {
        admin.adminMenu();
        logout();
    }

    private static void showGuestMenu() {
        System.out.println("\n--- GUEST MENU ---");
        System.out.println("1. View Active Auctions");
        System.out.println("2. Logout / Back to Main Menu");
        System.out.print("Choose an option: ");

        int choice = readChoice();
        switch (choice) {
            case 1: itemManager.viewActiveAuctions(); break;
            case 2: logout(); break;
            case 0: logout(); break;
            default: System.out.println("Invalid choice!");
        }
    }

    private static int readChoice() {
        try {
            int choice = Integer.parseInt(scanner.nextLine());
            return choice;
        } catch (NumberFormatException e) {
            return -1;
        } catch (java.util.NoSuchElementException e) {
            System.out.println("\nExiting System. Goodbye!");
            System.exit(0);
            return -1;
        }
    }

    private static void logout() {
        loggedInUser = null;
        System.out.println("Logged out successfully.");
    }
}
