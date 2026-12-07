import java.util.*;

public class PaymentProcessor {
    private Scanner scanner;

    public PaymentProcessor(Scanner scanner) {
        this.scanner = scanner;
    }

    public boolean processPayment(double amount) {
        System.out.println("\n--- SECURE PAYMENT GATEWAY ---");
        System.out.println("Amount to be authorized: $" + amount);

        System.out.print("Enter 16-digit Card Number: ");
        String cardNumber = scanner.nextLine().trim();

        System.out.print("Enter Expiry Date (MM/YY): ");
        String exp = scanner.nextLine().trim();

        System.out.print("Enter CVV (3 digits): ");
        String cvv = scanner.nextLine().trim();

        if (!cardNumber.matches("\\d{16}")) {
            System.out.println("Invalid card number! Please enter a 16-digit card number. Payment failed.");
            return false;
        }

        if (!exp.matches("(0[1-9]|1[0-2])/\\d{2}")) {
            System.out.println("Invalid expiry date! Please use MM/YY format. Payment failed.");
            return false;
        }

        if (!cvv.matches("\\d{3}")) {
            System.out.println("Invalid CVV! Please enter a 3-digit CVV. Payment failed.");
            return false;
        }

        System.out.print("\nConnecting to Bank");
        try {
            for (int i = 0; i < 3; i++) {
                System.out.print(".");
                Thread.sleep(600);
            }
        } catch (InterruptedException e) {
            Thread.currentThread().interrupt();
        }

        int otp = 1000 + new Random().nextInt(9000);
        System.out.println("\n\n[BANK MESSAGE] An OTP has been sent to your registered mobile.");
        System.out.println("--> SIMULATED OTP: " + otp + " <--");

        System.out.print("Enter OTP to confirm payment: ");
        int enteredOtp;
        try {
            enteredOtp = Integer.parseInt(scanner.nextLine());
        } catch (NumberFormatException e) {
            System.out.println("Invalid OTP format.");
            return false;
        }

        if (enteredOtp == otp) {
            System.out.print("Processing Transaction");
            try {
                for (int i = 0; i < 3; i++) {
                    System.out.print(".");
                    Thread.sleep(600);
                }
            } catch (InterruptedException e) {
                Thread.currentThread().interrupt();
            }
            System.out.println("\n[SUCCESS] Payment Authorized Successfully!");
            return true;
        } else {
            System.out.println("\n[ERROR] Invalid OTP! Transaction Declined.");
            return false;
        }
    }
}
