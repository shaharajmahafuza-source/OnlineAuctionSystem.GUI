import java.awt.GraphicsEnvironment;
import javax.swing.JOptionPane;
import javax.swing.SwingUtilities;
import javax.swing.UIManager;

/**
 * Main - entry point for the Online Auction System GUI (v2, "The Gavel House").
 *
 * This is the file you run first. It does NOT contain any auction, bidding,
 * login or payment rule of its own - every one of those rules still lives in
 * the original classes (ItemManager, UserManager, BidManager, PaymentProcessor,
 * OTPManager, AuctionTimer and the rest). What this file does is the honest
 * start-up work every desktop program needs before its first window appears:
 *
 *   1. Read the command line (GUI by default, terminal with --terminal).
 *   2. Check that the Java version is new enough to run the program.
 *   3. Check that we are not running headless (no screen at all).
 *   4. Set up the look-and-feel and text rendering for the whole program.
 *   5. Show the animated splash screen, then open the main window.
 *
 * How to run (from inside the project folder):
 *
 *   javac *.java
 *   java Main                  GUI version - start here (this file)
 *   java Main --terminal       terminal version (same as java OnlineAuctionSystem)
 *   java Main --help           show the options and exit
 *   java OnlineAuctionSystem   terminal version, run directly
 *
 * Logins (same as the terminal version):
 *
 *   Admin : admin / Admin@123
 *   Guest : "Continue as Guest" on the login screen (browse only)
 *   Other : register a new Seller / Bidder account, or log in with an
 *           account already saved in users.txt
 */
public class Main {

    /** Name shown in the banner, the splash screen and the window title. */
    public static final String APP_NAME = "The Gavel House - Online Auction System";

    /** Version of this GUI build. Bump this when the GUI itself changes. */
    public static final String VERSION = "2.0";

    /** Oldest Java this program is written for (no newer language features). */
    private static final int MIN_JAVA_MAJOR = 8;

    /** How the program was asked to start. */
    private enum Mode { GUI, TERMINAL, HELP }

    // ================================================================ ENTRY POINT

    public static void main(String[] args) {
        printBanner();

        Mode mode = parseArgs(args);
        if (mode == Mode.HELP) {
            printHelp();
            return;
        }

        if (!checkJavaVersion()) {
            System.err.println("This program needs Java " + MIN_JAVA_MAJOR
                    + " or newer. Please install a newer Java and try again.");
            System.exit(1);
        }

        if (mode == Mode.TERMINAL) {
            // Hand over to the original terminal program, untouched.
            System.out.println("Starting the terminal version...");
            System.out.println();
            OnlineAuctionSystem.main(new String[0]);
            return;
        }

        if (GraphicsEnvironment.isHeadless()) {
            System.err.println("No screen was found (headless environment).");
            System.err.println("The GUI cannot open here. Run the terminal");
            System.err.println("version instead:  java Main --terminal");
            System.exit(1);
        }

        configureLookAndFeel();
        checkDataFiles();
        launchGui();
    }

    /**
     * Open the GUI. Called from main() above, and also from AuctionGUI.main()
     * so that "java AuctionGUI" still works exactly as before - there is only
     * one launch path, and it lives here.
     */
    public static void launchGui() {
        SwingUtilities.invokeLater(new Runnable() {
            public void run() {
                try {
                    AuctionGUI.showSplash(new Runnable() {
                        public void run() {
                            AuctionGUI gui = new AuctionGUI();
                            gui.setVisible(true);
                        }
                    });
                } catch (Exception e) {
                    failGui("The auction window could not be opened.", e);
                }
            }
        });
    }

    // ================================================================ COMMAND LINE

    /**
     * Work out what the user asked for. Anything we do not recognise is
     * reported, but it does not stop the program - the GUI still opens.
     * Returns GUI when no option is given, which is the normal case.
     */
    private static Mode parseArgs(String[] args) {
        Mode mode = Mode.GUI;
        for (int i = 0; i < args.length; i++) {
            String arg = args[i];
            if (arg.equals("--terminal") || arg.equals("-t")
                    || arg.equals("--console") || arg.equals("terminal")) {
                mode = Mode.TERMINAL;
            } else if (arg.equals("--help") || arg.equals("-h")
                    || arg.equals("--version") || arg.equals("-v")) {
                mode = Mode.HELP;
            } else if (arg.equals("--gui")) {
                mode = Mode.GUI;
            } else {
                System.out.println("Unknown option ignored: " + arg);
                System.out.println("Run  java Main --help  to see the options.");
            }
        }
        return mode;
    }

    private static void printBanner() {
        System.out.println();
        System.out.println("==============================================");
        System.out.println("  " + APP_NAME);
        System.out.println("  GUI version " + VERSION
                + "  |  Java " + System.getProperty("java.version"));
        System.out.println("==============================================");
        System.out.println();
    }

    private static void printHelp() {
        System.out.println("Usage:");
        System.out.println();
        System.out.println("  javac *.java");
        System.out.println("  java Main                Open the GUI (default)");
        System.out.println("  java Main --terminal     Run the terminal version");
        System.out.println("  java Main --help         Show this help and exit");
        System.out.println();
        System.out.println("Logins: admin / Admin@123  (admin), or register a");
        System.out.println("new Seller / Bidder account, or Continue as Guest.");
        System.out.println("Data files: users.txt, items.txt, bids.txt - kept");
        System.out.println("in the same folder you run the program from.");
        System.out.println();
    }

    // ================================================================ START-UP CHECKS

    /**
     * Read java.version ("1.8.0_391", "11.0.19", "21.0.1" ...) and check the
     * major version against MIN_JAVA_MAJOR. Old "1.x" numbering is handled,
     * so Java 8 reports major 8, not 1.
     */
    private static boolean checkJavaVersion() {
        String version = System.getProperty("java.version", "");
        try {
            int major;
            if (version.startsWith("1.")) {
                major = Integer.parseInt(version.substring(2, 3));
            } else {
                int dot = version.indexOf('.');
                major = Integer.parseInt(dot == -1 ? version : version.substring(0, dot));
            }
            if (major < MIN_JAVA_MAJOR) {
                System.out.println("Java version found: " + version
                        + " (needs " + MIN_JAVA_MAJOR + " or newer)");
                return false;
            }
            return true;
        } catch (NumberFormatException e) {
            // An unusual version string: do not block the program for it.
            System.out.println("Could not read Java version (" + version
                    + ") - continuing anyway.");
            return true;
        }
    }

    /**
     * Tell the user which data files are already there. Nothing is created
     * here: the first run creates the default auction items itself
     * (ItemManager.setupDefaultItems), and users / bids files are created
     * the first time something is saved into them.
     */
    private static void checkDataFiles() {
        String[] files = {"users.txt", "items.txt", "bids.txt"};
        for (int i = 0; i < files.length; i++) {
            java.io.File f = new java.io.File(files[i]);
            if (f.exists()) {
                System.out.println("Found data file: " + files[i]);
            } else {
                System.out.println("No " + files[i] + " yet - it will be "
                        + "created automatically when it is first needed.");
            }
        }
        System.out.println();
    }

    // ================================================================ LOOK AND FEEL

    /**
     * Choose how every window, button and text field in the program looks,
     * before any window exists (changing it later would only affect windows
     * opened afterwards). Nimbus is tried first because it renders rounded
     * buttons and soft colours well; if it is missing, the system look is
     * used instead. Either way the program still runs - a failed look-and-
     * feel must never stop the auction from opening.
     */
    private static void configureLookAndFeel() {
        // Smooth text everywhere, on every platform that supports it.
        System.setProperty("awt.useSystemAAFontSettings", "on");
        System.setProperty("swing.aatext", "true");

        String[] preferred = {
            "javax.swing.plaf.nimbus.NimbusLookAndFeel",
            UIManager.getSystemLookAndFeelClassName()
        };
        for (int i = 0; i < preferred.length; i++) {
            try {
                UIManager.setLookAndFeel(preferred[i]);
                System.out.println("Look and feel: " + preferred[i]);
                return;
            } catch (Exception ignored) {
                // Try the next one; the default look is the last resort.
            }
        }
        System.out.println("Look and feel: default (Nimbus / system unavailable)");
    }

    // ================================================================ FAILURE

    /**
     * The GUI could not start at all. Say so in plain words, on screen when
     * there is a screen, and always on the console with the real error, so
     * the problem can actually be fixed instead of failing silently.
     */
    private static void failGui(String message, Exception e) {
        System.err.println(message);
        e.printStackTrace();
        try {
            JOptionPane.showMessageDialog(null,
                    message + "\n\n" + e.getMessage()
                            + "\n\nTry the terminal version instead:\n"
                            + "java Main --terminal",
                    APP_NAME, JOptionPane.ERROR_MESSAGE);
        } catch (Exception ignored) {
            // No screen to show the dialog on - the console message above
            // is the report in that case.
        }
        System.exit(1);
    }
}
