import java.security.SecureRandom;
import java.time.Duration;
import java.time.Instant;

/** Creates short-lived, single-use 4-digit PIN verification codes. */
public class OTPManager {
    private static final int OTP_LIFETIME_MINUTES = 5;
    private static final int MAX_ATTEMPTS = 3;
    private final SecureRandom random = new SecureRandom();

    private String activeCode;
    private Instant expiresAt;
    private int attempts;

    /** Generates a 4-digit PIN (0000-9999, zero-padded). */
    public String createOTP() {
        activeCode = String.format("%04d", random.nextInt(10_000));
        expiresAt = Instant.now().plus(Duration.ofMinutes(OTP_LIFETIME_MINUTES));
        attempts = 0;
        return activeCode;
    }

    /** Returns true only once. Expired or repeatedly incorrect codes are rejected. */
    public boolean verify(String enteredCode) {
        if (activeCode == null || expiresAt == null || Instant.now().isAfter(expiresAt)) {
            clear();
            System.out.println("OTP expired. Please request a new code.");
            return false;
        }
        if (attempts >= MAX_ATTEMPTS) {
            clear();
            System.out.println("Maximum OTP attempts exceeded. Please request a new code.");
            return false;
        }
        attempts++;
        if (activeCode.equals(enteredCode == null ? "" : enteredCode.trim())) {
            clear();
            return true;
        }
        if (attempts >= MAX_ATTEMPTS) {
            clear();
            System.out.println("Maximum OTP attempts exceeded.");
        } else {
            System.out.println("Incorrect OTP. Attempts remaining: " + (MAX_ATTEMPTS - attempts));
        }
        return false;
    }

    public void clear() {
        activeCode = null;
        expiresAt = null;
        attempts = 0;
    }
}
