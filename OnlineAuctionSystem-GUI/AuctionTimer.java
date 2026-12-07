import java.time.Duration;
import java.time.LocalDate;
import java.time.LocalDateTime;
import java.time.LocalTime;
import java.time.format.DateTimeFormatter;
import java.time.format.DateTimeParseException;

public class AuctionTimer {
    private static final DateTimeFormatter DATE_TIME_FORMAT =
            DateTimeFormatter.ofPattern("yyyy-MM-dd HH:mm");
    private static final DateTimeFormatter DATE_FORMAT =
            DateTimeFormatter.ISO_LOCAL_DATE;

    private AuctionTimer() { }

    // Supports both yyyy-MM-dd HH:mm and older yyyy-MM-dd deadlines.
    public static LocalDateTime parseDeadline(String value) {
        try {
            return LocalDateTime.parse(value, DATE_TIME_FORMAT);
        } catch (DateTimeParseException ignored) {
            try {
                return LocalDate.parse(value, DATE_FORMAT).atTime(LocalTime.MAX);
            } catch (DateTimeParseException ex) {
                throw new IllegalArgumentException(
                        "Invalid deadline. Use yyyy-MM-dd HH:mm.", ex);
            }
        }
    }

    public static boolean isExpired(String deadline) {
        return !LocalDateTime.now().isBefore(parseDeadline(deadline));
    }

    public static String getRemainingTime(String deadline) {
        Duration duration = Duration.between(
                LocalDateTime.now(), parseDeadline(deadline));

        if (duration.isNegative() || duration.isZero()) {
            return "00d 00:00:00 (CLOSED)";
        }

        long seconds = duration.getSeconds();
        long days = seconds / 86400;
        long hours = (seconds % 86400) / 3600;
        long minutes = (seconds % 3600) / 60;
        long remainingSeconds = seconds % 60;

        return String.format("%02dd %02d:%02d:%02d",
                days, hours, minutes, remainingSeconds);
    }
}
