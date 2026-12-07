import java.io.*;
import java.util.*;
import java.util.regex.Pattern;

public class UserManager {
    private static final String USER_FILE = "users.txt";
    private static final Pattern EMAIL_PATTERN = Pattern.compile("^[A-Za-z0-9._%+-]+@[A-Za-z0-9.-]+\\.[A-Za-z]{2,}$");
    private static final int MIN_PASSWORD_LENGTH = 8;
    private static final Pattern PASSWORD_PATTERN = Pattern.compile(
            "^(?=.*[a-z])(?=.*[A-Z])(?=.*\\d)(?=.*[^A-Za-z0-9]).{8,}$");
    private final Scanner scanner;
    private final EmailService emailService = new EmailService();
    private final OTPManager otpManager = new OTPManager();

    public UserManager(Scanner scanner) {
        this.scanner = scanner;
    }

    public void registerUser() {
        System.out.println("\n--- REGISTER NEW ACCOUNT ---");
        System.out.print("Enter Username: ");
        String username = scanner.nextLine().trim();
        System.out.print("Enter email (any address, demo only - no real email is sent): ");
        String email = scanner.nextLine().trim();
        printPasswordRequirements();
        String password;
        while (true) {
            System.out.print("Enter Password: ");
            password = scanner.nextLine();
            if (isValidPassword(password)) break;
            System.out.println("Error: Password does not follow the rules. Please try again.");
        }
        System.out.print("Enter Role (Seller/Bidder): ");
        String role = scanner.nextLine().trim().toUpperCase(Locale.ROOT);

        if (username.isEmpty() || username.contains(",")) {
            System.out.println("Username must not be empty or contain commas.");
            return;
        }
        if (!EMAIL_PATTERN.matcher(email).matches() || email.contains(",")) {
            System.out.println("Please enter a valid email address.");
            return;
        }
        if (!role.equals("SELLER") && !role.equals("BIDDER")) {
            System.out.println("Invalid Role! Must be 'Seller' or 'Bidder'.");
            return;
        }
        if (accountExists(username, email)) {
            System.out.println("That username or email is already registered.");
            return;
        }
        if (!emailService.isConfigured()) {
            showEmailSetupMessage();
            return;
        }

        String otp = otpManager.createOTP();
        if (!emailService.sendOTP(email, otp, "new account registration")) {
            otpManager.clear();
            return;
        }
        System.out.println("A verification code has been sent to " + maskEmail(email) + " (demo: shown above).");
        if (!verifyOTPFromConsole()) {
            System.out.println("Registration cancelled. Please try again.");
            return;
        }

        User user = new User(username, password, role, email);
        try (PrintWriter out = new PrintWriter(new FileWriter(USER_FILE, true))) {
            out.println(user.toFileLine());
            System.out.println("Email verified! Registration successful. You can now log in.");
        } catch (IOException e) {
            System.out.println("Error saving user data: " + e.getMessage());
        }
    }

    public User loginUserWithCredentials(String username, String password) {
        try (BufferedReader br = new BufferedReader(new FileReader(USER_FILE))) {
            String line;
            while ((line = br.readLine()) != null) {
                String[] d = line.split(",", -1);
                if ((d.length == 3 || d.length == 4) && d[0].equals(username) && d[1].equals(password)) {
                    String email = d.length == 4 ? d[3] : "";
                    User user = new User(d[0], d[1], d[2], email);
                    System.out.println("\nLogin Successful! Welcome " + username + " (" + user.getRole() + ")");
                    return user;
                }
            }
        } catch (IOException e) { System.out.println("Could not read user data."); return null; }
        System.out.println("Invalid Username or Password!");
        return null;
    }

    public User loginUser() {
        System.out.print("Enter Username: ");
        String username = scanner.nextLine();
        System.out.print("Enter Password: ");
        String password = scanner.nextLine();

        try (BufferedReader br = new BufferedReader(new FileReader(USER_FILE))) {
            String line;
            while ((line = br.readLine()) != null) {
                String[] details = line.split(",", -1);
                // Accept old 3-column records for backward-compatible login.
                if ((details.length == 3 || details.length == 4)
                        && details[0].equals(username) && details[1].equals(password)) {
                    String email = details.length == 4 ? details[3] : "";
                    User user = new User(details[0], details[1], details[2], email);
                    System.out.println("\nLogin Successful! Welcome " + username + " (" + user.getRole() + ")");
                    return user;
                }
            }
        } catch (FileNotFoundException e) {
            System.out.println("No users registered yet.");
            return null;
        } catch (IOException e) {
            System.out.println("Error reading user data.");
            return null;
        }
        System.out.println("Invalid Username or Password!");
        return null;
    }

    public void forgotPassword() {
        System.out.println("\n--- PASSWORD RECOVERY ---");
        System.out.print("Enter your username: ");
        String username = scanner.nextLine().trim();
        List<String> lines = new ArrayList<>();
        String registeredEmail = null;
        boolean userFound = false;

        try (BufferedReader br = new BufferedReader(new FileReader(USER_FILE))) {
            String line;
            while ((line = br.readLine()) != null) {
                String[] details = line.split(",", -1);
                if ((details.length == 3 || details.length == 4) && details[0].equals(username)) {
                    userFound = true;
                    if (details.length == 4 && !details[3].isEmpty()) registeredEmail = details[3];
                }
                lines.add(line);
            }
        } catch (FileNotFoundException e) {
            System.out.println("No registered users found.");
            return;
        } catch (IOException e) {
            System.out.println("Could not read user data.");
            return;
        }

        if (!userFound) {
            System.out.println("Username not found.");
            return;
        }
        if (registeredEmail == null) {
            // Demo mode: older accounts can link any (fake) email on the spot.
            System.out.println("This older account has no email linked. Demo mode: enter an email to link it.");
            System.out.print("Enter email (any, e.g. demo@example.com): ");
            String newEmail = scanner.nextLine().trim();
            if (!EMAIL_PATTERN.matcher(newEmail).matches() || newEmail.contains(",")) {
                System.out.println("Please enter a valid email address.");
                return;
            }
            registeredEmail = newEmail;
            for (int i = 0; i < lines.size(); i++) {
                String[] d = lines.get(i).split(",", -1);
                if ((d.length == 3 || d.length == 4) && d[0].equals(username))
                    lines.set(i, new User(d[0], d[1], d[2], newEmail).toFileLine());
            }
        }
        if (!emailService.isConfigured()) {
            showEmailSetupMessage();
            return;
        }

        String otp = otpManager.createOTP();
        if (!emailService.sendOTP(registeredEmail, otp, "password reset")) {
            otpManager.clear();
            return;
        }
        System.out.println("A password-reset code has been sent to " + maskEmail(registeredEmail) + " (demo: shown above).");
        if (!verifyOTPFromConsole()) {
            System.out.println("Password was not changed.");
            return;
        }

        printPasswordRequirements();
        String newPassword;
        while (true) {
            System.out.print("New password: ");
            newPassword = scanner.nextLine();
            if (newPassword.contains(",")) {
                System.out.println("Password must not contain commas.");
                continue;
            }
            if (isValidPassword(newPassword)) break;
            System.out.println("Error: Password does not follow the rules. Please try again.");
        }
        System.out.print("Confirm password: ");
        String confirmPassword = scanner.nextLine();
        if (!newPassword.equals(confirmPassword)) {
            System.out.println("Passwords do not match. Password was not changed.");
            return;
        }

        List<String> updatedLines = new ArrayList<>();
        for (String line : lines) {
            String[] details = line.split(",", -1);
            if ((details.length == 3 || details.length == 4) && details[0].equals(username)) {
                String email = details.length == 4 ? details[3] : "";
                updatedLines.add(new User(details[0], newPassword, details[2], email).toFileLine());
            } else updatedLines.add(line);
        }

        File tempFile = new File(USER_FILE + ".tmp");
        try (PrintWriter out = new PrintWriter(new FileWriter(tempFile))) {
            for (String line : updatedLines) out.println(line);
        } catch (IOException e) {
            System.out.println("Could not write updated password.");
            return;
        }
        try {
            java.nio.file.Files.move(tempFile.toPath(), new File(USER_FILE).toPath(),
                    java.nio.file.StandardCopyOption.REPLACE_EXISTING,
                    java.nio.file.StandardCopyOption.ATOMIC_MOVE);
        } catch (IOException moveError) {
            System.out.println("Could not replace user data file. Password was not changed.");
            tempFile.delete();
            return;
        }
        System.out.println("Email verified! Password reset successful. You can now log in.");
    }

    private boolean verifyOTPFromConsole() {
        for (int attempt = 0; attempt < 3; attempt++) {
            System.out.print("Enter the 4-digit OTP (valid for 5 minutes): ");
            if (otpManager.verify(scanner.nextLine())) return true;
        }
        return false;
    }

    private boolean accountExists(String username, String email) {
        File file = new File(USER_FILE);
        if (!file.exists()) return false;
        try (BufferedReader br = new BufferedReader(new FileReader(file))) {
            String line;
            while ((line = br.readLine()) != null) {
                String[] d = line.split(",", -1);
                if (d.length >= 3 && (d[0].equalsIgnoreCase(username)
                        || (d.length >= 4 && d[3].equalsIgnoreCase(email)))) return true;
            }
        } catch (IOException e) {
            System.out.println("Could not check existing accounts: " + e.getMessage());
            return true;
        }
        return false;
    }

    // Real-life style password policy: at least 8 characters with a mix of
    // uppercase, lowercase, digit and special character.
    private static boolean isValidPassword(String password) {
        return password != null && password.length() >= MIN_PASSWORD_LENGTH && !password.contains(",") && PASSWORD_PATTERN.matcher(password).matches();
    }

    private static void printPasswordRequirements() {
        System.out.println("Password rules: 8+ characters, with uppercase, lowercase, number and special character.");
    }

    private static String maskEmail(String email) {
        int at = email.indexOf('@');
        if (at <= 1) return "***" + email.substring(Math.max(0, at));
        return email.charAt(0) + "***" + email.substring(at - 1);
    }

    private static void showEmailSetupMessage() {
        System.out.println("Email sending is not configured. Please follow README_EMAIL_SETUP.txt before registering or resetting passwords.");
    }
}
