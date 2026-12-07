import java.util.Random;
import java.util.Scanner;

public class Payment {

    private Scanner scanner;
    private Random random;

    public Payment(Scanner scanner) {
        this.scanner = scanner;
        this.random = new Random();
    }

    public void makePayment(String username, double amount) {

        System.out.println("\n========== CARD PAYMENT ==========");
        System.out.println("Username: " + username);
        System.out.println("Amount: $" + amount);

        System.out.print("\nEnter Card Number: ");
        String cardNumber = scanner.nextLine();

        System.out.print("Enter Expiry Date (MM/YY): ");
        String expiry = scanner.nextLine();

        System.out.print("Enter CVV: ");
        String cvv = scanner.nextLine();

        if (cardNumber.length() != 16) {
            System.out.println("Invalid card number!");
            return;
        }

        if (cvv.length() != 3) {
            System.out.println("Invalid CVV!");
            return;
        }

        if (!expiry.matches("(0[1-9]|1[0-2])/\\d{2}")) {
            System.out.println("Invalid expiry date! Use MM/YY format.");
            return;
        }

        int otp = 100000 + random.nextInt(900000);

        System.out.println("\nProcessing Payment...");

        System.out.println("[DUMMY OTP: " + otp + "]");

        System.out.print("Enter OTP: ");
        int enteredOTP = scanner.nextInt();
        scanner.nextLine();

        if (enteredOTP == otp) {

            System.out.println("\nPayment Successful!");
            System.out.println("Amount Paid: $" + amount);
            System.out.println("Payment Method: Card");
            System.out.println("Thank you, " + username + "!");

        } else {

            System.out.println("\nIncorrect OTP!");
            System.out.println("Payment Failed.");
        }
    }
}