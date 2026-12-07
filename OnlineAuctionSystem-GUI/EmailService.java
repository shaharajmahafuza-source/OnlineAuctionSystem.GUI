/**
 * DEMO email service. No real email is sent and no internet/Gmail is needed.
 * The "email" is printed to the console as a simulated inbox message.
 */
public class EmailService {

    public boolean isConfigured() {
        return true; // nothing to configure in demo mode
    }

    public boolean sendOTP(String recipient, String otp, String purpose) {
        String line = "+------------------------------------------------+";
        System.out.println();
        System.out.println(line);
        System.out.println("|  [DEMO INBOX] Simulated email - not really sent |");
        System.out.println(line);
        System.out.println("  To     : " + recipient);
        System.out.println("  Subject: Online Auction System - Verification Code");
        System.out.println();
        System.out.println("  Your OTP for " + purpose + " is: " + otp);
        System.out.println("  Valid for 5 minutes. Do not share this code.");
        System.out.println(line);
        System.out.println();
        return true;
    }
}
