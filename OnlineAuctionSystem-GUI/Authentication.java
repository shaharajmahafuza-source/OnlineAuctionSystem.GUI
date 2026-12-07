import java.io.*;
import java.util.*;

public class Authentication {

    private static final String USER_FILE = "users.txt";

    private Scanner scanner;

    public Authentication(Scanner scanner) {
        this.scanner = scanner;
    }

    public void registerUser() {

        System.out.print("Enter Username: ");
        String username = scanner.nextLine();

        printPasswordRequirements();
        String password;
        while (true) {
            System.out.print("Enter Password: ");
            password = scanner.nextLine();
            if (isValidPassword(password)) break;
            System.out.println("Error: Password does not follow the rules. Please try again.");
        }

        System.out.print("Enter Role (Seller/Bidder): ");
        String role = scanner.nextLine().toUpperCase();

        if (!role.equals("SELLER") && !role.equals("BIDDER")) {
            System.out.println("Invalid Role!");
            return;
        }

        try (PrintWriter out =
                     new PrintWriter(new FileWriter(USER_FILE, true))) {

            out.println(username + "," + password + "," + role);

            System.out.println("Registration Successful!");

        } catch (IOException e) {
            System.out.println("Error saving user.");
        }
    }

    // Real-life style password policy: at least 8 characters with a mix of
    // uppercase, lowercase, digit and special character.
    private static boolean isValidPassword(String password) {
        return password != null
                && password.length() >= 8
                && password.matches(".*[a-z].*")
                && password.matches(".*[A-Z].*")
                && password.matches(".*\\d.*")
                && password.matches(".*[^A-Za-z0-9].*");
    }

    private static void printPasswordRequirements() {
        System.out.println("Password rules: 8+ characters, with uppercase, lowercase, number and special character.");
    }

    public User loginUser() {

        System.out.print("Enter Username: ");
        String username = scanner.nextLine();

        System.out.print("Enter Password: ");
        String password = scanner.nextLine();

        try (BufferedReader br =
                     new BufferedReader(new FileReader(USER_FILE))) {

            String line;

            while ((line = br.readLine()) != null) {

                String[] details = line.split(",");

                if (details.length == 3 &&
                    details[0].equals(username) &&
                    details[1].equals(password)) {

                    System.out.println(
                        "Login Successful! Welcome " + username
                    );

                    return new User(
                        details[0],
                        details[1],
                        details[2]
                    );
                }
            }

        } catch (IOException e) {
            System.out.println("No users registered yet.");
        }

        System.out.println("Invalid Username or Password!");

        return null;
    }
}