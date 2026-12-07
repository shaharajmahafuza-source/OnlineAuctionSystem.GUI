import javax.swing.*;
import javax.swing.border.Border;
import javax.swing.border.EmptyBorder;
import javax.swing.event.DocumentEvent;
import javax.swing.event.DocumentListener;
import javax.swing.table.DefaultTableModel;
import java.awt.*;
import java.awt.event.*;
import java.io.File;
import java.io.IOException;
import java.io.PrintWriter;
import java.nio.charset.StandardCharsets;
import java.nio.file.*;
import java.time.LocalDateTime;
import java.time.format.DateTimeFormatter;
import java.util.*;
import java.util.List;
import java.util.regex.Pattern;

/**
 * AuctionGUI v2 — "The Gavel House": a light, premium auction-house Swing GUI
 * for the Online Auction System. Written from scratch (new visual identity,
 * new layout); only the business rules are carried over from the terminal app.
 *
 * HOW TO RUN:
 *   javac *.java
 *   java Main                (GUI — start here)
 *   java OnlineAuctionSystem (terminal version — unchanged)
 *
 * BUSINESS LOGIC IS UNCHANGED — same files, same rules, same flows:
 *   users.txt / items.txt / bids.txt (same CSV formats as the terminal version)
 *   Register: username non-empty/no comma, valid email, password 8+ with
 *     upper+lower+digit+special, role SELLER/BIDDER, duplicate username/email
 *     rejected, OTPManager 4-digit OTP (3 attempts, 5 min), EmailService demo.
 *   Login: admin / Admin@123 = ADMIN, else users.txt match. Guest can only view.
 *   Bid: item must exist and not be expired, bid must be > current highest,
 *     then demo payment (PaymentProcessor rules: card/expiry/CVV fields +
 *     4-digit OTP 1000-9999 shown as demo), then RE-CHECK expiry and highest
 *     bid before appending Bid.toFileLine() to bids.txt — exactly as BidManager.
 *   Bots: 1-5 demo bids, each +5% (min +$1), saved as AuctionBot1..5, no money.
 *   Seller: list item only if ID unique, price > 0 and numeric, deadline
 *     yyyy-MM-dd HH:mm in the future (AuctionTimer.parseDeadline).
 *   Default items 101-105 are created by ItemManager.setupDefaultItems() itself
 *     when no items exist — the GUI calls that method, it does not reinvent it.
 *   Winners: when a deadline passes, the highest bidder wins, else Unsold.
 *
 * WHAT IS NEW HERE (v2 only): light cream/teal/gold auction-house theme,
 * top header bar + tab bar (no sidebar), animated splash screen, live clock,
 * pulsing LIVE dots, per-card countdown + time-left bars, hover lift on cards,
 * search / sort / filter chips, item detail dialog with bid history,
 * quick-bid +5%/+10%, My Bids view, Sell Item form, Admin tables, toasts.
 * No network, no external libraries, plain JDK Swing (Java 8+ compatible).
 */
public class AuctionGUI extends JFrame {

    // ============================================================ THEME (v2)
    static final Color CREAM      = new Color(0xFAF7F2); // page background
    static final Color DEEP_TEAL  = new Color(0x0E3B36); // header bar
    static final Color TEAL       = new Color(0x0F766E); // primary buttons
    static final Color TEAL_DARK  = new Color(0x0B5E57); // button hover
    static final Color TEAL_SOFT  = new Color(0xE6F2F0); // tint
    static final Color GOLD       = new Color(0xC9A227); // accent
    static final Color GOLD_DARK  = new Color(0x9A7B14);
    static final Color GOLD_TINT  = new Color(0xF7F0D3);
    static final Color TERRA      = new Color(0xC2410C); // LIVE / ending soon
    static final Color TERRA_TINT = new Color(0xFDEDE3);
    static final Color PLUM       = new Color(0x7C3AED);
    static final Color PLUM_TINT  = new Color(0xEFE7FB);
    static final Color SLATE      = new Color(0x475569);
    static final Color SLATE_TINT = new Color(0xE8ECF1);
    static final Color INK        = new Color(0x1F2937); // headings / text
    static final Color MUTED      = new Color(0x6B7280); // secondary text
    static final Color LINE       = new Color(0xE5DDD2); // card borders
    static final Color CARD_BG    = Color.WHITE;

    static final Font SERIF_BIG   = new Font("Georgia", Font.BOLD, 26);
    static final Font SERIF       = new Font("Georgia", Font.BOLD, 20);
    static final Font SERIF_SM    = new Font("Georgia", Font.BOLD, 15);
    static final Font SERIF_CARD  = new Font("Georgia", Font.BOLD, 14);
    static final Font SANS        = new Font("SansSerif", Font.PLAIN, 13);
    static final Font SANS_B      = new Font("SansSerif", Font.BOLD, 13);
    static final Font SANS_SM     = new Font("SansSerif", Font.PLAIN, 11);
    static final Font SANS_SM_B   = new Font("SansSerif", Font.BOLD, 11);
    static final Font SANS_BIG_B  = new Font("SansSerif", Font.BOLD, 18);

    // Rotating colour band / tint palettes for item cards.
    static final Color[] BANDS = { TEAL, GOLD, TERRA, PLUM, SLATE };
    static final Color[] TINTS = { TEAL_SOFT, GOLD_TINT, TERRA_TINT, PLUM_TINT, SLATE_TINT };

    // ============================================================ DATA LAYER
    static final String USERS = "users.txt", ITEMS = "items.txt", BIDS = "bids.txt";
    static final Pattern EMAIL = Pattern.compile("^[A-Za-z0-9._%+-]+@[A-Za-z0-9.-]+\\.[A-Za-z]{2,}$");
    static final Pattern PASSWORD = Pattern.compile("^(?=.*[a-z])(?=.*[A-Z])(?=.*\\d)(?=.*[^A-Za-z0-9]).{8,}$");
    static final DateTimeFormatter FMT = DateTimeFormatter.ofPattern("yyyy-MM-dd HH:mm");
    static final DateTimeFormatter CLOCK_FMT = DateTimeFormatter.ofPattern("EEE, dd MMM yyyy  •  hh:mm:ss a");

    // The original managers take a Scanner they never use for the methods we
    // call; one shared dummy scanner keeps their constructors happy.
    static final Scanner DUMMY = new Scanner(System.in);
    final ItemManager itemManager = new ItemManager(DUMMY);
    final UserManager userManager = new UserManager(DUMMY);
    final OTPManager otpManager = new OTPManager();
    final EmailService emailService = new EmailService();

    static List<String> readLines(String f) {
        try { return Files.readAllLines(Paths.get(f), StandardCharsets.UTF_8); }
        catch (IOException e) { return new ArrayList<>(); }
    }

    static synchronized void appendLine(String f, String line) throws IOException {
        Path p = Paths.get(f);
        String prefix = "";
        if (Files.exists(p) && Files.size(p) > 0) {
            byte[] b = Files.readAllBytes(p);
            if (b[b.length - 1] != '\n') prefix = "\n";
        }
        Files.write(p, (prefix + line + "\n").getBytes(StandardCharsets.UTF_8),
                StandardOpenOption.CREATE, StandardOpenOption.APPEND);
    }

    static List<Item> loadItems() {
        List<Item> out = new ArrayList<>();
        for (String line : readLines(ITEMS)) {
            Item it = Item.fromLine(line, true);
            if (it != null) out.add(it);
        }
        return out;
    }

    /** bids.txt rows: [itemId, itemName, bidder, amount] (4 columns, as saved). */
    static List<String[]> loadBidRows() {
        List<String[]> out = new ArrayList<>();
        for (String line : readLines(BIDS)) {
            String[] p = line.split(",", -1);
            if (p.length == 4) out.add(p);
        }
        return out;
    }

    static boolean expired(Item it) {
        try { return AuctionTimer.isExpired(it.getDeadline()); }
        catch (IllegalArgumentException e) { return true; }
    }

    static String remaining(Item it) {
        try { return AuctionTimer.getRemainingTime(it.getDeadline()); }
        catch (IllegalArgumentException e) { return "INVALID DEADLINE"; }
    }

    /** Seconds until the deadline; <= 0 when closed/invalid. */
    static long secondsLeft(Item it) {
        try {
            return java.time.Duration.between(LocalDateTime.now(),
                    AuctionTimer.parseDeadline(it.getDeadline())).getSeconds();
        } catch (IllegalArgumentException e) { return 0; }
    }

    /** Winner of a closed auction: highest bidder, or null when there were no bids. */
    static String winnerOf(Item it) {
        String winner = null;
        double best = -1;
        for (String[] r : loadBidRows()) {
            if (!r[0].equals(it.getId())) continue;
            try {
                double a = Double.parseDouble(r[3]);
                if (a > best) { best = a; winner = r[2]; }
            } catch (NumberFormatException ignored) { }
        }
        return winner;
    }

    /** Word-wrap an item name into at most two lines for the card (~26 chars/line). */
    static String[] wrapName(String name) {
        String[] words = name.split(" ");
        StringBuilder line1 = new StringBuilder(), line2 = new StringBuilder();
        for (String w : words) {
            if (line1.length() > 0 && line1.length() + 1 + w.length() > 26) {
                if (line2.length() > 0) line2.append(' ');
                line2.append(w);
            } else {
                if (line1.length() > 0) line1.append(' ');
                line1.append(w);
            }
        }
        if (line2.length() == 0) return new String[] { line1.toString() };
        String l2 = line2.toString();
        if (l2.length() > 28) l2 = l2.substring(0, 27).trim() + "\u2026";
        return new String[] { line1.toString(), l2 };
    }

    static String money(double v) { return "$" + String.format(Locale.US, "%,.2f", v); }

    static String emojiFor(String name) {
        String n = name.toLowerCase(Locale.ROOT);
        if (n.contains("watch")) return "\u231A";            // ⌚
        if (n.contains("laptop") || n.contains("computer")) return "\uD83D\uDCBB"; // 💻
        if (n.contains("coin") || n.contains("gold")) return "\uD83E\uDE99";       // 🪙
        if (n.contains("jersey") || n.contains("shirt")) return "\u26BD";    // ⚽
        if (n.contains("camera")) return "\uD83D\uDCF7";     // 📷
        if (n.contains("phone")) return "\uD83D\uDCF1";      // 📱
        if (n.contains("car")) return "\uD83D\uDE97";        // 🚗
        if (n.contains("art") || n.contains("paint")) return "\uD83D\uDDBC";      // 🖼
        if (n.contains("book")) return "\uD83D\uDCD6";       // 📖
        if (n.contains("music") || n.contains("guitar") || n.contains("piano")) return "\uD83C\uDFB5"; // 🎵
        if (n.contains("shoe") || n.contains("sneaker")) return "\uD83D\uDC5F";   // 👟
        if (n.contains("headphone") || n.contains("earbud")) return "\uD83C\uDFA7"; // 🎧
        return "\uD83C\uDF81";                                // 🎁
    }

    static String categoryOf(String name) {
        String n = name.toLowerCase(Locale.ROOT);
        if (n.contains("watch")) return "Watches";
        if (n.contains("laptop") || n.contains("computer") || n.contains("phone")
                || n.contains("camera") || n.contains("headphone") || n.contains("earbud")) return "Tech";
        if (n.contains("coin") || n.contains("gold") || n.contains("antique") || n.contains("art")) return "Collectibles";
        if (n.contains("jersey") || n.contains("ball") || n.contains("sport")) return "Sports";
        return "Other";
    }

    // ============================================================ STATE
    User currentUser = null;
    final CardLayout cards = new CardLayout();
    final JPanel root = new JPanel(cards);

    // App shell
    JLabel clockLabel, userChip;
    JTextField searchField;
    JTabbedPane tabs;
    JPanel auctionsTab, myBidsTab, sellTab, adminTab;
    JPanel gridPanel;
    JComboBox<String> sortBox;
    String filter = "All";      // All | Active | Ending soon | Closed
    String category = "All";
    String searchQuery = "";
    String sortMode = "Ending soon";
    final List<CardRef> cardRefs = new ArrayList<>();   // live countdown targets
    final List<JLabel> liveDots = new ArrayList<>();    // pulsing LIVE dots
    boolean pulseOn = true;
    int tickCount = 0;

    // My Bids / Sell / Admin tables
    DefaultTableModel myBidsModel, myListingsModel;
    DefaultTableModel adminUsersModel, adminItemsModel, adminBidsModel;
    JTextField sellId, sellName, sellPrice;
    JComboBox<String> sellDuration;
    static final String[] DURATION_LABELS = { "1 hour", "6 hours", "1 day", "3 days", "7 days", "14 days" };
    static final long[] DURATION_MINUTES = { 60, 360, 1440, 4320, 10080, 20160 };

    /** End time = now + the duration the seller picked, in yyyy-MM-dd HH:mm. */
    String selectedDeadline() {
        return LocalDateTime.now().plusMinutes(DURATION_MINUTES[sellDuration.getSelectedIndex()]).format(FMT);
    }

    // ============================================================ ENTRY POINT
    // The real start-up (banner, Java check, look-and-feel, splash) lives
    // in Main.launchGui(); this only keeps "java AuctionGUI" working.
    public static void main(String[] args) {
        Main.launchGui();
    }

    public AuctionGUI() {
        super("The Gavel House — Online Auction System");
        setDefaultCloseOperation(EXIT_ON_CLOSE);
        setSize(1180, 780);
        setLocationRelativeTo(null);
        setBackground(CREAM);

        // Original rule: default items 101-105 appear when no items exist.
        itemManager.setupDefaultItems();

        root.setBackground(CREAM);
        root.add(buildLoginPanel(), "login");
        root.add(buildAppPanel(), "app");
        add(root);
        showLogin();

        // Live clock + countdowns every second; full grid refresh every 30s
        // so auctions that just closed flip to their winner automatically.
        new javax.swing.Timer(1000, new ActionListener() {
            public void actionPerformed(ActionEvent e) {
                tickCount++;
                if (clockLabel != null)
                    clockLabel.setText(LocalDateTime.now().format(CLOCK_FMT));
                pulseOn = !pulseOn;
                for (JLabel d : liveDots)
                    d.setBackground(pulseOn ? TERRA : new Color(0xE85D2A));
                for (CardRef r : cardRefs) r.refresh();
                if (tickCount % 30 == 0 && currentUser != null) refreshGrid();
            }
        }).start();
    }

    // ============================================================ SPLASH SCREEN
    static void showSplash(final Runnable after) {
        final JWindow splash = new JWindow();
        splash.setSize(480, 320);
        splash.setLocationRelativeTo(null);
        splash.setBackground(DEEP_TEAL);

        JPanel p = new JPanel(new BorderLayout());
        p.setBackground(DEEP_TEAL);
        p.setBorder(new EmptyBorder(28, 36, 28, 36));

        JLabel gavel = new JLabel("\uD83D\uDD28", SwingConstants.CENTER); // 🔨
        gavel.setFont(new Font("SansSerif", Font.PLAIN, 64));
        JLabel title = new JLabel("The Gavel House", SwingConstants.CENTER);
        title.setFont(SERIF_BIG);
        title.setForeground(Color.WHITE);
        JLabel sub = new JLabel("Online Auction System", SwingConstants.CENTER);
        sub.setFont(new Font("Georgia", Font.ITALIC, 15));
        sub.setForeground(new Color(0xD9C98A));
        final JLabel status = new JLabel("Polishing the gavel…", SwingConstants.CENTER);
        status.setFont(SANS_SM);
        status.setForeground(new Color(0xBFE3DE));

        JPanel center = new JPanel();
        center.setLayout(new BoxLayout(center, BoxLayout.Y_AXIS));
        center.setBackground(DEEP_TEAL);
        center.setBorder(new EmptyBorder(10, 0, 0, 0));
        for (JComponent c : new JComponent[]{ gavel, title, sub }) {
            c.setAlignmentX(Component.CENTER_ALIGNMENT);
            center.add(c);
            center.add(Box.createVerticalStrut(6));
        }
        final JProgressBar bar = new JProgressBar(0, 100);
        bar.setValue(0);
        bar.setForeground(GOLD);
        bar.setBackground(new Color(0x14524B));
        bar.setBorderPainted(false);
        bar.setPreferredSize(new Dimension(360, 8));

        JPanel bottom = new JPanel();
        bottom.setLayout(new BoxLayout(bottom, BoxLayout.Y_AXIS));
        bottom.setBackground(DEEP_TEAL);
        status.setAlignmentX(Component.CENTER_ALIGNMENT);
        bar.setAlignmentX(Component.CENTER_ALIGNMENT);
        bottom.add(status);
        bottom.add(Box.createVerticalStrut(10));
        bottom.add(bar);

        p.add(center, BorderLayout.CENTER);
        p.add(bottom, BorderLayout.SOUTH);
        splash.add(p);
        splash.setVisible(true);

        final String[] msgs = { "Polishing the gavel…", "Opening the auction hall…",
                "Arranging the lots…", "Checking the catalogue…" };
        new javax.swing.Timer(45, new ActionListener() {
            int v = 0;
            public void actionPerformed(ActionEvent e) {
                v += 2;
                bar.setValue(Math.min(100, v));
                status.setText(msgs[Math.min(msgs.length - 1, v / 28)]);
                if (v >= 100) {
                    ((javax.swing.Timer) e.getSource()).stop();
                    // Fade out, then hand over to the login screen.
                    new javax.swing.Timer(40, new ActionListener() {
                        float op = 1.0f;
                        public void actionPerformed(ActionEvent e2) {
                            op -= 0.12f;
                            if (op <= 0) {
                                ((javax.swing.Timer) e2.getSource()).stop();
                                splash.dispose();
                                after.run();
                            } else {
                                try { splash.setOpacity(op); } catch (Exception ignored) { }
                            }
                        }
                    }).start();
                }
            }
        }).start();
    }

    // ============================================================ SMALL UI HELPERS
    static JButton tealButton(String text) {
        JButton b = new JButton(text);
        b.setFont(SANS_B);
        b.setBackground(TEAL);
        b.setForeground(Color.WHITE);
        b.setFocusPainted(false);
        b.setBorder(new EmptyBorder(9, 18, 9, 18));
        b.setCursor(Cursor.getPredefinedCursor(Cursor.HAND_CURSOR));
        b.addMouseListener(new MouseAdapter() {
            public void mouseEntered(MouseEvent e) { b.setBackground(TEAL_DARK); }
            public void mouseExited(MouseEvent e) { b.setBackground(TEAL); }
        });
        return b;
    }

    static JButton goldButton(String text) {
        JButton b = new JButton(text);
        b.setFont(SANS_B);
        b.setBackground(GOLD);
        b.setForeground(Color.WHITE);
        b.setFocusPainted(false);
        b.setBorder(new EmptyBorder(9, 18, 9, 18));
        b.setCursor(Cursor.getPredefinedCursor(Cursor.HAND_CURSOR));
        b.addMouseListener(new MouseAdapter() {
            public void mouseEntered(MouseEvent e) { b.setBackground(GOLD_DARK); }
            public void mouseExited(MouseEvent e) { b.setBackground(GOLD); }
        });
        return b;
    }

    static JButton outlineButton(String text) {
        JButton b = new JButton(text);
        b.setFont(SANS_B);
        b.setBackground(Color.WHITE);
        b.setForeground(TEAL);
        b.setFocusPainted(false);
        b.setBorder(BorderFactory.createCompoundBorder(
                BorderFactory.createLineBorder(TEAL, 1), new EmptyBorder(8, 16, 8, 16)));
        b.setCursor(Cursor.getPredefinedCursor(Cursor.HAND_CURSOR));
        return b;
    }

    static JLabel label(String text, Font f, Color c) {
        JLabel l = new JLabel(text);
        l.setFont(f);
        l.setForeground(c);
        l.setAlignmentX(Component.LEFT_ALIGNMENT);
        return l;
    }

    /** Wraps long text so the label wraps instead of being cut off with "...". */
    static String wrap(String text, int px) {
        return "<html><div style='width:" + px + "px'>" + text + "</div></html>";
    }

    /** Sizes a dialog to fit its content (fonts/DPI scaling safe), never smaller than minW x minH. */
    static void fitDialog(JDialog d, int minW, int minH) {
        d.pack();
        Dimension sz = d.getSize();
        d.setSize(Math.max(sz.width + 30, minW), Math.max(sz.height + 20, minH));
        d.setMinimumSize(d.getSize());
    }

    static JTextField field(int cols) {
        JTextField t = new JTextField(cols);
        t.setFont(SANS);
        // Cap the height: in a vertical BoxLayout a JTextField's unbounded
        // maximum size would otherwise stretch it to fill the whole dialog.
        t.setMaximumSize(new Dimension(Integer.MAX_VALUE, 34));
        t.setBorder(BorderFactory.createCompoundBorder(
                BorderFactory.createLineBorder(LINE, 1), new EmptyBorder(7, 9, 7, 9)));
        return t;
    }

    static JPasswordField passField(int cols) {
        JPasswordField t = new JPasswordField(cols);
        t.setFont(SANS);
        t.setMaximumSize(new Dimension(Integer.MAX_VALUE, 34));
        t.setBorder(BorderFactory.createCompoundBorder(
                BorderFactory.createLineBorder(LINE, 1), new EmptyBorder(7, 9, 7, 9)));
        return t;
    }

    /** Rounded card border (white card, soft line). */
    static class RoundedBorder implements Border {
        final int arc; final Color color;
        RoundedBorder(int arc, Color color) { this.arc = arc; this.color = color; }
        public Insets getBorderInsets(Component c) { return new Insets(6, 6, 6, 6); }
        public boolean isBorderOpaque() { return false; }
        public void paintBorder(Component c, Graphics g, int x, int y, int w, int h) {
            Graphics2D g2 = (Graphics2D) g.create();
            g2.setRenderingHint(RenderingHints.KEY_ANTIALIASING, RenderingHints.VALUE_ANTIALIAS_ON);
            g2.setColor(color);
            g2.drawRoundRect(x, y, w - 1, h - 1, arc, arc);
            g2.dispose();
        }
    }

    void info(String msg) {
        JOptionPane.showMessageDialog(this, msg, "The Gavel House", JOptionPane.INFORMATION_MESSAGE);
    }

    void error(String msg) {
        JOptionPane.showMessageDialog(this, msg, "The Gavel House", JOptionPane.ERROR_MESSAGE);
    }

    /** Animated toast: slides up from the bottom-right corner, fades away. */
    void toast(final String msg) {
        final JWindow w = new JWindow(this);
        JPanel p = new JPanel(new BorderLayout());
        p.setBackground(DEEP_TEAL);
        p.setBorder(BorderFactory.createCompoundBorder(
                BorderFactory.createLineBorder(GOLD, 1), new EmptyBorder(10, 14, 10, 14)));
        JLabel l = new JLabel("\u2713  " + msg);
        l.setFont(SANS_B);
        l.setForeground(Color.WHITE);
        p.add(l);
        w.add(p);
        w.pack();
        Point loc = getLocationOnScreen();
        final int tx = loc.x + getWidth() - w.getWidth() - 24;
        final int ty = loc.y + getHeight() - w.getHeight() - 24;
        w.setLocation(tx, ty + 30);
        w.setVisible(true);
        new javax.swing.Timer(30, new ActionListener() {
            int step = 0;
            public void actionPerformed(ActionEvent e) {
                step++;
                w.setLocation(tx, ty + Math.max(0, 30 - step * 3));
                if (step >= 10) { ((javax.swing.Timer) e.getSource()).stop(); }
            }
        }).start();
        new javax.swing.Timer(3200, new ActionListener() {
            public void actionPerformed(ActionEvent e) {
                ((javax.swing.Timer) e.getSource()).stop();
                new javax.swing.Timer(40, new ActionListener() {
                    float op = 1.0f;
                    public void actionPerformed(ActionEvent e2) {
                        op -= 0.15f;
                        if (op <= 0) { ((javax.swing.Timer) e2.getSource()).stop(); w.dispose(); }
                        else { try { w.setOpacity(op); } catch (Exception ignored) { } }
                    }
                }).start();
            }
        }).start();
    }

    void showLogin() {
        currentUser = null;
        cards.show(root, "login");
        setTitle("The Gavel House — Online Auction System");
    }

    void showApp() {
        buildTabsForRole();
        refreshGrid();
        refreshMyBids();
        refreshSellTab();
        refreshAdmin();
        userChip.setText("\uD83D\uDC64  " + currentUser.getUsername()
                + "  •  " + currentUser.getRole());
        cards.show(root, "app");
        setTitle("The Gavel House — Welcome, " + currentUser.getUsername());
    }

    // ============================================================ LOGIN SCREEN
    JPanel buildLoginPanel() {
        JPanel outer = new JPanel(new GridBagLayout());
        outer.setBackground(CREAM);

        JPanel card = new JPanel();
        card.setLayout(new BoxLayout(card, BoxLayout.Y_AXIS));
        card.setBackground(CARD_BG);
        card.setBorder(BorderFactory.createCompoundBorder(
                new RoundedBorder(18, LINE), new EmptyBorder(30, 38, 30, 38)));

        JLabel logo = label("\uD83D\uDD28  The Gavel House", SERIF_BIG, DEEP_TEAL);
        logo.setAlignmentX(Component.CENTER_ALIGNMENT);
        JLabel tag = label("Bid. Win. Celebrate. — Online Auction System", SANS, MUTED);
        tag.setAlignmentX(Component.CENTER_ALIGNMENT);
        JSeparator sep = new JSeparator();
        sep.setForeground(GOLD);
        sep.setMaximumSize(new Dimension(320, 2));

        JLabel uLab = label("Username", SANS_B, INK);
        final JTextField userF = field(22);
        JLabel pLab = label("Password", SANS_B, INK);
        final JPasswordField passF = passField(22);

        JButton loginBtn = tealButton("  Log In  ");
        loginBtn.setAlignmentX(Component.CENTER_ALIGNMENT);
        JButton regBtn = goldButton("Create Account");
        regBtn.setAlignmentX(Component.CENTER_ALIGNMENT);
        JButton guestBtn = outlineButton("Continue as Guest");
        guestBtn.setAlignmentX(Component.CENTER_ALIGNMENT);
        JButton forgotBtn = new JButton("Forgot password?");
        forgotBtn.setFont(SANS_SM);
        forgotBtn.setForeground(TEAL);
        forgotBtn.setBorderPainted(false);
        forgotBtn.setContentAreaFilled(false);
        forgotBtn.setCursor(Cursor.getPredefinedCursor(Cursor.HAND_CURSOR));
        forgotBtn.setAlignmentX(Component.CENTER_ALIGNMENT);

        JLabel hint = label("Demo admin login:  admin  /  Admin@123", SANS_SM, MUTED);
        hint.setAlignmentX(Component.CENTER_ALIGNMENT);
        hint.setBorder(new EmptyBorder(8, 10, 8, 10));
        hint.setOpaque(true);
        hint.setBackground(GOLD_TINT);

        loginBtn.addActionListener(new ActionListener() {
            public void actionPerformed(ActionEvent e) { doLogin(userF.getText().trim(),
                    new String(passF.getPassword())); }
        });
        ActionListener enterLogin = new ActionListener() {
            public void actionPerformed(ActionEvent e) { loginBtn.doClick(); }
        };
        userF.addActionListener(enterLogin);
        passF.addActionListener(enterLogin);
        regBtn.addActionListener(new ActionListener() {
            public void actionPerformed(ActionEvent e) { showRegisterDialog(); }
        });
        guestBtn.addActionListener(new ActionListener() {
            public void actionPerformed(ActionEvent e) {
                currentUser = new User("Guest", "", "GUEST");
                toast("Welcome, Guest — you can browse, but not bid or sell.");
                showApp();
            }
        });
        forgotBtn.addActionListener(new ActionListener() {
            public void actionPerformed(ActionEvent e) { showForgotPasswordDialog(); }
        });

        for (JComponent c : new JComponent[]{ logo, tag }) card.add(c);
        card.add(Box.createVerticalStrut(8));
        card.add(sep);
        card.add(Box.createVerticalStrut(18));
        card.add(uLab); card.add(Box.createVerticalStrut(4)); card.add(userF);
        card.add(Box.createVerticalStrut(12));
        card.add(pLab); card.add(Box.createVerticalStrut(4)); card.add(passF);
        card.add(Box.createVerticalStrut(18));
        card.add(loginBtn);
        card.add(Box.createVerticalStrut(10));
        card.add(regBtn);
        card.add(Box.createVerticalStrut(10));
        card.add(guestBtn);
        card.add(Box.createVerticalStrut(6));
        card.add(forgotBtn);
        card.add(Box.createVerticalStrut(14));
        card.add(hint);

        outer.add(card);
        return outer;
    }

    /** Login — admin first, then users.txt, exactly like the terminal menu. */
    void doLogin(String username, String password) {
        if (username.isEmpty() || password.isEmpty()) {
            error("Please enter both username and password.");
            return;
        }
        if (username.equals("admin") && password.equals("Admin@123")) {
            currentUser = new User("admin", "", "ADMIN");
        } else {
            currentUser = userManager.loginUserWithCredentials(username, password);
        }
        if (currentUser == null) {
            error("Invalid username or password.");
            return;
        }
        toast("Welcome back, " + currentUser.getUsername() + "!");
        showApp();
    }

    // ============================================================ OTP DIALOG
    /**
     * Sends a demo OTP through EmailService (prints the demo inbox message to
     * the console, exactly like the terminal) and shows the code in a gold
     * DEMO box in the dialog. OTPManager enforces 3 attempts / 5 minutes.
     */
    boolean showOtpDialog(String recipient, String purpose) {
        if (!emailService.isConfigured()) {
            error("Email sending is not configured. Please follow README_EMAIL_SETUP.txt.");
            return false;
        }
        final String code = otpManager.createOTP();
        emailService.sendOTP(recipient, code, purpose);

        final JDialog d = new JDialog(this, "Verify Your Email — DEMO", true);
        d.setLayout(new BorderLayout());
        JPanel p = new JPanel();
        p.setLayout(new BoxLayout(p, BoxLayout.Y_AXIS));
        p.setBackground(CARD_BG);
        p.setBorder(new EmptyBorder(20, 24, 20, 24));

        p.add(label("Enter the verification code", SERIF_SM, DEEP_TEAL));
        p.add(Box.createVerticalStrut(6));
        p.add(label(wrap("A code was sent to " + maskEmail(recipient) + ". It is valid for 5 minutes.", 400),
                SANS, MUTED));
        p.add(Box.createVerticalStrut(12));
        JLabel demo = label(wrap("DEMO — no real email is sent.  Your code:  " + code, 380), SANS_B, GOLD_DARK);
        demo.setOpaque(true);
        demo.setBackground(GOLD_TINT);
        demo.setBorder(new EmptyBorder(10, 12, 10, 12));
        demo.setAlignmentX(Component.LEFT_ALIGNMENT);
        p.add(demo);
        p.add(Box.createVerticalStrut(14));
        final JTextField otpF = field(10);
        otpF.setFont(SANS_BIG_B);
        otpF.setHorizontalAlignment(JTextField.CENTER);
        otpF.setMaximumSize(new Dimension(200, 40));
        otpF.setAlignmentX(Component.LEFT_ALIGNMENT);
        p.add(otpF);
        p.add(Box.createVerticalStrut(8));
        final JLabel attemptsLab = label("3 attempts allowed", SANS_SM, MUTED);
        p.add(attemptsLab);
        p.add(Box.createVerticalStrut(14));
        JButton verifyBtn = tealButton("Verify Code");
        verifyBtn.setAlignmentX(Component.LEFT_ALIGNMENT);
        verifyBtn.setMinimumSize(new Dimension(160, 40));
        p.add(verifyBtn);

        final boolean[] ok = { false };
        final int[] attempts = { 0 };
        verifyBtn.addActionListener(new ActionListener() {
            public void actionPerformed(ActionEvent e) {
                if (otpManager.verify(otpF.getText())) { ok[0] = true; d.dispose(); }
                else {
                    attempts[0]++;
                    if (attempts[0] >= 3) {
                        JOptionPane.showMessageDialog(d, "Maximum OTP attempts exceeded.",
                                "The Gavel House", JOptionPane.ERROR_MESSAGE);
                        d.dispose();
                    } else {
                        attemptsLab.setText("Incorrect code — " + (3 - attempts[0])
                                + " attempt(s) left.");
                        attemptsLab.setForeground(TERRA);
                    }
                }
            }
        });
        otpF.addActionListener(new ActionListener() {
            public void actionPerformed(ActionEvent e) { verifyBtn.doClick(); }
        });
        d.add(p);
        fitDialog(d, 460, 340);
        d.setLocationRelativeTo(this);
        d.setVisible(true);
        return ok[0];
    }

    static String maskEmail(String email) {
        int at = email.indexOf('@');
        if (at <= 1) return "***" + email.substring(Math.max(0, at));
        return email.charAt(0) + "***" + email.substring(at - 1);
    }

    // ============================================================ REGISTER
    void showRegisterDialog() {
        final JDialog d = new JDialog(this, "Create Account", true);
        d.setLayout(new BorderLayout());
        d.setLocationRelativeTo(this);
        JPanel p = new JPanel();
        p.setLayout(new BoxLayout(p, BoxLayout.Y_AXIS));
        p.setBackground(CARD_BG);
        p.setBorder(new EmptyBorder(22, 26, 22, 26));

        p.add(label("Create your account", SERIF, DEEP_TEAL));
        p.add(Box.createVerticalStrut(4));
        p.add(label(wrap("Password rules: 8+ characters, with uppercase, lowercase, number and special character.", 400),
                SANS_SM, MUTED));
        p.add(Box.createVerticalStrut(14));

        final JTextField userF = field(22);
        final JTextField emailF = field(22);
        final JPasswordField passF = passField(22);
        final JComboBox<String> roleBox = new JComboBox<>(new String[]{ "BIDDER", "SELLER" });
        roleBox.setFont(SANS);
        roleBox.setMaximumSize(new Dimension(400, 34));

        p.add(label("Username", SANS_B, INK)); p.add(Box.createVerticalStrut(4)); p.add(userF);
        p.add(Box.createVerticalStrut(10));
        p.add(label("Email", SANS_B, INK)); p.add(Box.createVerticalStrut(4)); p.add(emailF);
        p.add(Box.createVerticalStrut(10));
        p.add(label("Password", SANS_B, INK)); p.add(Box.createVerticalStrut(4)); p.add(passF);
        p.add(Box.createVerticalStrut(10));
        p.add(label("I want to join as", SANS_B, INK)); p.add(Box.createVerticalStrut(4)); p.add(roleBox);
        p.add(Box.createVerticalStrut(18));
        JButton createBtn = goldButton("Verify Email & Create Account");
        createBtn.setAlignmentX(Component.LEFT_ALIGNMENT);
        p.add(createBtn);

        createBtn.addActionListener(new ActionListener() {
            public void actionPerformed(ActionEvent e) {
                String username = userF.getText().trim();
                String email = emailF.getText().trim();
                String password = new String(passF.getPassword());
                String role = (String) roleBox.getSelectedItem();

                // Same checks, same order, as UserManager.registerUser().
                if (username.isEmpty() || username.contains(",")) {
                    error("Username must not be empty or contain commas.");
                    return;
                }
                if (!EMAIL.matcher(email).matches() || email.contains(",")) {
                    error("Please enter a valid email address.");
                    return;
                }
                if (!PASSWORD.matcher(password).matches()) {
                    error("Password does not follow the rules: 8+ characters, with uppercase, lowercase, number and special character.");
                    return;
                }
                if (!role.equals("SELLER") && !role.equals("BIDDER")) {
                    error("Invalid role! Must be 'Seller' or 'Bidder'.");
                    return;
                }
                if (accountExists(username, email)) {
                    error("That username or email is already registered.");
                    return;
                }
                if (!showOtpDialog(email, "new account registration")) {
                    error("Registration cancelled. Please try again.");
                    return;
                }
                User user = new User(username, password, role, email);
                try {
                    appendLine(USERS, user.toFileLine());
                    toast("Email verified! Registration successful. You can now log in.");
                    d.dispose();
                } catch (IOException ex) {
                    error("Error saving user data: " + ex.getMessage());
                }
            }
        });
        d.add(p);
        fitDialog(d, 480, 480);
        d.setLocationRelativeTo(this);
        d.setVisible(true);
    }

    static boolean accountExists(String username, String email) {
        for (String line : readLines(USERS)) {
            String[] d = line.split(",", -1);
            if (d.length >= 3 && (d[0].equalsIgnoreCase(username)
                    || (d.length >= 4 && d[3].equalsIgnoreCase(email)))) return true;
        }
        return false;
    }

    // ============================================================ FORGOT PASSWORD
    void showForgotPasswordDialog() {
        final JDialog d = new JDialog(this, "Password Recovery", true);
        d.setLayout(new BorderLayout());
        d.setSize(460, 520);
        d.setLocationRelativeTo(this);
        final JPanel p = new JPanel();
        p.setLayout(new BoxLayout(p, BoxLayout.Y_AXIS));
        p.setBackground(CARD_BG);
        p.setBorder(new EmptyBorder(22, 26, 22, 26));
        p.add(label("Password recovery", SERIF, DEEP_TEAL));
        p.add(Box.createVerticalStrut(6));
        p.add(label("Step 1 — tell us your username", SANS, MUTED));
        p.add(Box.createVerticalStrut(14));
        p.add(label("Username", SANS_B, INK));
        p.add(Box.createVerticalStrut(4));
        final JTextField userF = field(22);
        p.add(userF);
        p.add(Box.createVerticalStrut(16));
        JButton nextBtn = tealButton("Send Verification Code");
        nextBtn.setAlignmentX(Component.CENTER_ALIGNMENT);
        p.add(nextBtn);
        nextBtn.addActionListener(new ActionListener() {
            public void actionPerformed(ActionEvent e) {
                String username = userF.getText().trim();
                List<String> lines = readLines(USERS);
                String registeredEmail = null;
                boolean found = false;
                for (String line : lines) {
                    String[] det = line.split(",", -1);
                    if ((det.length == 3 || det.length == 4) && det[0].equals(username)) {
                        found = true;
                        if (det.length == 4 && !det[3].isEmpty()) registeredEmail = det[3];
                    }
                }
                if (!found) { error("Username not found."); return; }
                if (registeredEmail == null) {
                    // Demo mode, same as the terminal: older accounts can link
                    // any (fake) email on the spot.
                    String newEmail = JOptionPane.showInputDialog(d,
                            "This older account has no email linked.\nDemo mode: enter an email to link it (e.g. demo@example.com):",
                            "Link an Email", JOptionPane.QUESTION_MESSAGE);
                    if (newEmail == null) return;
                    newEmail = newEmail.trim();
                    if (!EMAIL.matcher(newEmail).matches() || newEmail.contains(",")) {
                        error("Please enter a valid email address.");
                        return;
                    }
                    registeredEmail = newEmail;
                    for (int i = 0; i < lines.size(); i++) {
                        String[] det = lines.get(i).split(",", -1);
                        if ((det.length == 3 || det.length == 4) && det[0].equals(username))
                            lines.set(i, new User(det[0], det[1], det[2], newEmail).toFileLine());
                    }
                    if (!rewriteUsers(lines)) { error("Could not link the email. Please try again."); return; }
                }
                if (!showOtpDialog(registeredEmail, "password reset")) {
                    error("Password was not changed.");
                    return;
                }
                showNewPasswordStep(d, username);
            }
        });
        d.add(p);
        d.setVisible(true);
    }

    void showNewPasswordStep(final JDialog d, final String username) {
        d.getContentPane().removeAll();
        JPanel p = new JPanel();
        p.setLayout(new BoxLayout(p, BoxLayout.Y_AXIS));
        p.setBackground(CARD_BG);
        p.setBorder(new EmptyBorder(22, 26, 22, 26));
        p.add(label("Choose a new password", SERIF, DEEP_TEAL));
        p.add(Box.createVerticalStrut(6));
        p.add(label("Password rules: 8+ characters, with uppercase, lowercase, number and special character.",
                SANS_SM, MUTED));
        p.add(Box.createVerticalStrut(14));
        final JPasswordField newF = passField(22);
        final JPasswordField confF = passField(22);
        p.add(label("New password", SANS_B, INK)); p.add(Box.createVerticalStrut(4)); p.add(newF);
        p.add(Box.createVerticalStrut(10));
        p.add(label("Confirm password", SANS_B, INK)); p.add(Box.createVerticalStrut(4)); p.add(confF);
        p.add(Box.createVerticalStrut(18));
        JButton saveBtn = goldButton("Reset Password");
        saveBtn.setAlignmentX(Component.CENTER_ALIGNMENT);
        p.add(saveBtn);
        saveBtn.addActionListener(new ActionListener() {
            public void actionPerformed(ActionEvent e) {
                String np = new String(newF.getPassword());
                String cp = new String(confF.getPassword());
                if (np.contains(",")) { error("Password must not contain commas."); return; }
                if (!PASSWORD.matcher(np).matches()) {
                    error("Password does not follow the rules. Please try again.");
                    return;
                }
                if (!np.equals(cp)) { error("Passwords do not match. Password was not changed."); return; }
                List<String> lines = readLines(USERS);
                List<String> updated = new ArrayList<>();
                for (String line : lines) {
                    String[] det = line.split(",", -1);
                    if ((det.length == 3 || det.length == 4) && det[0].equals(username)) {
                        String email = det.length == 4 ? det[3] : "";
                        updated.add(new User(det[0], np, det[2], email).toFileLine());
                    } else updated.add(line);
                }
                if (!rewriteUsers(updated)) { error("Could not write updated password."); return; }
                toast("Email verified! Password reset successful. You can now log in.");
                d.dispose();
            }
        });
        d.add(p);
        d.revalidate();
        d.repaint();
    }

    /** Rewrites users.txt via a temp file + atomic move, like UserManager. */
    static boolean rewriteUsers(List<String> lines) {
        File tempFile = new File(USERS + ".tmp");
        try (PrintWriter out = new PrintWriter(new java.io.FileWriter(tempFile))) {
            for (String line : lines) out.println(line);
        } catch (IOException e) { return false; }
        try {
            Files.move(tempFile.toPath(), new File(USERS).toPath(),
                    StandardCopyOption.REPLACE_EXISTING, StandardCopyOption.ATOMIC_MOVE);
            return true;
        } catch (IOException e) {
            tempFile.delete();
            return false;
        }
    }

    // ============================================================ APP SHELL
    JPanel buildAppPanel() {
        JPanel app = new JPanel(new BorderLayout());
        app.setBackground(CREAM);

        // ---- Top header bar: logo | live clock | search | user chip | logout
        JPanel header = new JPanel(new BorderLayout(16, 0));
        header.setBackground(DEEP_TEAL);
        header.setBorder(new EmptyBorder(12, 20, 12, 20));

        JLabel logo = label("\uD83D\uDD28  The Gavel House", SERIF, Color.WHITE);
        header.add(logo, BorderLayout.WEST);

        JPanel center = new JPanel(new FlowLayout(FlowLayout.CENTER, 18, 0));
        center.setBackground(DEEP_TEAL);
        clockLabel = label(LocalDateTime.now().format(CLOCK_FMT), SANS_SM, new Color(0xBFE3DE));
        center.add(clockLabel);
        searchField = field(24);
        searchField.setToolTipText("Search by name, seller or ID — press Enter");
        searchField.putClientProperty("JTextField.placeholderText", "Search auctions…");
        searchField.getDocument().addDocumentListener(new DocumentListener() {
            public void insertUpdate(DocumentEvent e) { onSearch(); }
            public void removeUpdate(DocumentEvent e) { onSearch(); }
            public void changedUpdate(DocumentEvent e) { onSearch(); }
            void onSearch() {
                searchQuery = searchField.getText().trim().toLowerCase(Locale.ROOT);
                refreshGrid();
            }
        });
        JPanel searchWrap = new JPanel(new BorderLayout());
        searchWrap.setBackground(Color.WHITE);
        searchWrap.setBorder(BorderFactory.createCompoundBorder(
                BorderFactory.createLineBorder(GOLD, 1), new EmptyBorder(0, 4, 0, 4)));
        searchWrap.add(label("\uD83D\uDD0D", SANS, MUTED), BorderLayout.WEST);
        searchField.setBorder(new EmptyBorder(6, 6, 6, 6));
        searchWrap.add(searchField, BorderLayout.CENTER);
        center.add(searchWrap);
        header.add(center, BorderLayout.CENTER);

        JPanel right = new JPanel(new FlowLayout(FlowLayout.RIGHT, 12, 0));
        right.setBackground(DEEP_TEAL);
        userChip = label("", SANS_B, Color.WHITE);
        userChip.setOpaque(true);
        userChip.setBackground(new Color(0x14524B));
        userChip.setBorder(new EmptyBorder(7, 12, 7, 12));
        right.add(userChip);
        JButton logoutBtn = new JButton("Log Out");
        logoutBtn.setFont(SANS_B);
        logoutBtn.setBackground(GOLD);
        logoutBtn.setForeground(Color.WHITE);
        logoutBtn.setFocusPainted(false);
        logoutBtn.setBorder(new EmptyBorder(7, 14, 7, 14));
        logoutBtn.setCursor(Cursor.getPredefinedCursor(Cursor.HAND_CURSOR));
        logoutBtn.addActionListener(new ActionListener() {
            public void actionPerformed(ActionEvent e) {
                toast("Logged out. See you at the next auction!");
                showLogin();
            }
        });
        right.add(logoutBtn);
        header.add(right, BorderLayout.EAST);
        app.add(header, BorderLayout.NORTH);

        // ---- Tab bar
        tabs = new JTabbedPane();
        tabs.setFont(SANS_B);
        tabs.setBackground(CREAM);
        tabs.addChangeListener(new javax.swing.event.ChangeListener() {
            public void stateChanged(javax.swing.event.ChangeEvent e) {
                if (tabs.getSelectedComponent() == myBidsTab) refreshMyBids();
                else if (tabs.getSelectedComponent() == sellTab) refreshSellTab();
                else if (tabs.getSelectedComponent() == adminTab) refreshAdmin();
                else if (tabs.getSelectedComponent() == auctionsTab) refreshGrid();
            }
        });
        auctionsTab = buildAuctionsTab();
        myBidsTab = buildMyBidsTab();
        sellTab = buildSellTab();
        adminTab = buildAdminTab();
        app.add(tabs, BorderLayout.CENTER);
        return app;
    }

    void buildTabsForRole() {
        tabs.removeAll();
        tabs.addTab("\uD83C\uDFE0  Auctions", auctionsTab);
        if (currentUser != null && !currentUser.getRole().equals("GUEST"))
            tabs.addTab("\uD83D\uDCCB  My Bids", myBidsTab);
        if (currentUser != null && currentUser.getRole().equals("SELLER"))
            tabs.addTab("\u2795  Sell an Item", sellTab);
        if (currentUser != null && currentUser.getRole().equals("ADMIN"))
            tabs.addTab("\uD83D\uDD12  Admin", adminTab);
        tabs.setSelectedIndex(0);
    }

    // ============================================================ AUCTIONS TAB
    JPanel buildAuctionsTab() {
        JPanel tab = new JPanel(new BorderLayout());
        tab.setBackground(CREAM);

        // Filter chips row: status chips + category chips + sort
        JPanel chips = new JPanel(new FlowLayout(FlowLayout.LEFT, 8, 10));
        chips.setBackground(CREAM);
        chips.setBorder(new EmptyBorder(4, 14, 4, 14));
        chips.add(label("Show:", SANS_B, INK));
        final String[] filters = { "All", "Active", "Ending soon", "Closed" };
        final List<JButton> filterBtns = new ArrayList<>();
        for (final String f : filters) {
            final JButton b = chipButton(f, f.equals(filter));
            b.addActionListener(new ActionListener() {
                public void actionPerformed(ActionEvent e) {
                    filter = f;
                    for (JButton x : filterBtns) styleChip(x, x.getText().equals(filter));
                    refreshGrid();
                }
            });
            filterBtns.add(b);
            chips.add(b);
        }
        chips.add(Box.createHorizontalStrut(14));
        chips.add(label("Category:", SANS_B, INK));
        final String[] cats = { "All", "Watches", "Tech", "Collectibles", "Sports", "Other" };
        final List<JButton> catBtns = new ArrayList<>();
        for (final String c : cats) {
            final JButton b = chipButton(c, c.equals(category));
            b.addActionListener(new ActionListener() {
                public void actionPerformed(ActionEvent e) {
                    category = c;
                    for (JButton x : catBtns) styleChip(x, x.getText().equals(category));
                    refreshGrid();
                }
            });
            catBtns.add(b);
            chips.add(b);
        }
        chips.add(Box.createHorizontalStrut(14));
        chips.add(label("Sort:", SANS_B, INK));
        sortBox = new JComboBox<>(new String[]{ "Ending soon", "Highest bid", "Lowest price", "Most bids" });
        sortBox.setFont(SANS);
        sortBox.addActionListener(new ActionListener() {
            public void actionPerformed(ActionEvent e) {
                sortMode = (String) sortBox.getSelectedItem();
                refreshGrid();
            }
        });
        chips.add(sortBox);
        tab.add(chips, BorderLayout.NORTH);

        gridPanel = new JPanel(new GridLayout(0, 3, 18, 18));
        gridPanel.setBackground(CREAM);
        gridPanel.setBorder(new EmptyBorder(6, 18, 18, 18));
        JScrollPane scroll = new JScrollPane(gridPanel);
        scroll.setBorder(null);
        scroll.getVerticalScrollBar().setUnitIncrement(16);
        tab.add(scroll, BorderLayout.CENTER);
        return tab;
    }

    static JButton chipButton(String text, boolean active) {
        JButton b = new JButton(text);
        b.setFont(SANS_SM_B);
        b.setFocusPainted(false);
        b.setCursor(Cursor.getPredefinedCursor(Cursor.HAND_CURSOR));
        styleChip(b, active);
        return b;
    }

    static void styleChip(JButton b, boolean active) {
        if (active) {
            b.setBackground(TEAL);
            b.setForeground(Color.WHITE);
            b.setBorder(BorderFactory.createCompoundBorder(
                    BorderFactory.createLineBorder(TEAL, 1), new EmptyBorder(6, 12, 6, 12)));
        } else {
            b.setBackground(Color.WHITE);
            b.setForeground(INK);
            b.setBorder(BorderFactory.createCompoundBorder(
                    BorderFactory.createLineBorder(LINE, 1), new EmptyBorder(6, 12, 6, 12)));
        }
    }

    // ============================================================ CARD GRID
    void refreshGrid() {
        if (gridPanel == null) return;
        cardRefs.clear();
        liveDots.clear();
        gridPanel.removeAll();

        List<Item> items = loadItems();
        List<Item> shown = new ArrayList<>();
        for (Item it : items) {
            boolean closed = expired(it);
            long left = secondsLeft(it);
            if (filter.equals("Active") && closed) continue;
            if (filter.equals("Closed") && !closed) continue;
            if (filter.equals("Ending soon") && (closed || left >= 24 * 3600)) continue;
            if (!category.equals("All") && !categoryOf(it.getName()).equals(category)) continue;
            if (!searchQuery.isEmpty()) {
                String hay = (it.getId() + " " + it.getName() + " " + it.getSeller())
                        .toLowerCase(Locale.ROOT);
                if (!hay.contains(searchQuery)) continue;
            }
            shown.add(it);
        }
        Collections.sort(shown, new Comparator<Item>() {
            public int compare(Item a, Item b) {
                if (sortMode.equals("Highest bid"))
                    return Double.compare(itemManager.getHighestBid(b), itemManager.getHighestBid(a));
                if (sortMode.equals("Lowest price"))
                    return Double.compare(a.getPriceValue(), b.getPriceValue());
                if (sortMode.equals("Most bids"))
                    return Integer.compare(itemManager.getBidCount(b.getId()), itemManager.getBidCount(a.getId()));
                // Ending soon: earliest deadline first; invalid deadlines last.
                try {
                    return AuctionTimer.parseDeadline(a.getDeadline())
                            .compareTo(AuctionTimer.parseDeadline(b.getDeadline()));
                } catch (IllegalArgumentException e) { return 1; }
            }
        });

        if (shown.isEmpty()) {
            JPanel empty = new JPanel(new GridBagLayout());
            empty.setBackground(CREAM);
            JLabel l = label("No auctions match — try a different search or filter.", SERIF_SM, MUTED);
            empty.add(l);
            gridPanel.setLayout(new GridLayout(1, 1));
            gridPanel.add(empty);
        } else {
            gridPanel.setLayout(new GridLayout(0, 3, 18, 18));
            for (int i = 0; i < shown.size(); i++) gridPanel.add(buildCard(shown.get(i), i));
        }
        gridPanel.revalidate();
        gridPanel.repaint();
    }

    /** Live-updating handles for one card (countdown, bar, status). */
    class CardRef {
        final Item item;
        final JLabel countdown, statusLab;
        final JProgressBar bar;
        CardRef(Item item, JLabel countdown, JLabel statusLab, JProgressBar bar) {
            this.item = item; this.countdown = countdown; this.statusLab = statusLab; this.bar = bar;
        }
        void refresh() {
            boolean closed = expired(item);
            countdown.setText(closed ? "Auction closed" : "Ends in  " + remaining(item));
            countdown.setForeground(closed ? MUTED
                    : (secondsLeft(item) < 24 * 3600 ? TERRA : TEAL));
            // Time-left bar: fraction of a 7-day window remaining (defaults run 2-6 days).
            long left = Math.max(0, secondsLeft(item));
            bar.setValue((int) Math.min(100, left * 100L / (7 * 24 * 3600L)));
            bar.setForeground(closed ? SLATE
                    : (left < 24 * 3600 ? TERRA : TEAL));
            if (closed) {
                String w = winnerOf(item);
                statusLab.setText(w == null ? "Unsold — no bids were placed"
                        : "\uD83C\uDFC6 Winner: " + w);
                statusLab.setForeground(w == null ? MUTED : GOLD_DARK);
            }
        }
    }

    JPanel buildCard(final Item item, int index) {
        final boolean closed = expired(item);
        final double highest = itemManager.getHighestBid(item);
        final int bids = itemManager.getBidCount(item.getId());
        final long left = secondsLeft(item);
        final Color band = BANDS[index % BANDS.length];
        final Color tint = TINTS[index % TINTS.length];

        final JPanel card = new JPanel(new BorderLayout());
        card.setBackground(CARD_BG);
        card.setBorder(new RoundedBorder(14, LINE));
        card.setPreferredSize(new Dimension(330, 360));

        JPanel bandBar = new JPanel();
        bandBar.setBackground(band);
        bandBar.setPreferredSize(new Dimension(10, 7));
        card.add(bandBar, BorderLayout.NORTH);

        JPanel body = new JPanel();
        body.setLayout(new BoxLayout(body, BoxLayout.Y_AXIS));
        body.setBackground(CARD_BG);
        body.setBorder(new EmptyBorder(12, 16, 14, 16));

        JPanel emojiRow = new JPanel(new BorderLayout());
        emojiRow.setBackground(CARD_BG);
        JLabel emoji = new JLabel(emojiFor(item.getName()));
        emoji.setFont(new Font("SansSerif", Font.PLAIN, 40));
        emoji.setOpaque(true);
        emoji.setBackground(tint);
        emoji.setBorder(new EmptyBorder(6, 10, 6, 10));
        emojiRow.add(emoji, BorderLayout.WEST);
        JPanel statusBox = new JPanel();
        statusBox.setLayout(new BoxLayout(statusBox, BoxLayout.Y_AXIS));
        statusBox.setBackground(CARD_BG);
        statusBox.setBorder(new EmptyBorder(2, 10, 0, 0));
        JLabel statusLab;
        if (closed) {
            statusLab = label("CLOSED", SANS_SM_B, Color.WHITE);
            statusLab.setOpaque(true);
            statusLab.setBackground(SLATE);
        } else if (left < 24 * 3600) {
            statusLab = label("ENDING SOON", SANS_SM_B, Color.WHITE);
            statusLab.setOpaque(true);
            statusLab.setBackground(TERRA);
        } else {
            statusLab = label("●  LIVE", SANS_SM_B, Color.WHITE);
            statusLab.setOpaque(true);
            statusLab.setBackground(TERRA);
            liveDots.add(statusLab);
        }
        statusLab.setBorder(new EmptyBorder(3, 8, 3, 8));
        statusBox.add(statusLab);
        statusBox.add(Box.createVerticalStrut(6));
        statusBox.add(label("Lot #" + item.getId() + "  •  " + categoryOf(item.getName()), SANS_SM, MUTED));
        emojiRow.add(statusBox, BorderLayout.CENTER);
        body.add(emojiRow);
        body.add(Box.createVerticalStrut(10));

        JPanel nameLab = new JPanel();
        nameLab.setLayout(new BoxLayout(nameLab, BoxLayout.Y_AXIS));
        nameLab.setOpaque(false);
        for (String line : wrapName(item.getName())) {
            JLabel l = new JLabel(line);
            l.setFont(SERIF_CARD);
            l.setForeground(INK);
            l.setAlignmentX(Component.LEFT_ALIGNMENT);
            nameLab.add(l);
        }
        nameLab.setMaximumSize(new Dimension(290, 60));
        nameLab.setAlignmentX(Component.LEFT_ALIGNMENT);
        body.add(nameLab);
        body.add(Box.createVerticalStrut(2));
        body.add(label("Seller: " + item.getSeller(), SANS_SM, MUTED));
        body.add(Box.createVerticalStrut(10));

        JPanel bidRow = new JPanel(new BorderLayout());
        bidRow.setBackground(CARD_BG);
        JLabel curLab = label(closed ? "Final bid" : "Current bid", SANS_SM, MUTED);
        JLabel amtLab = label(money(highest), SANS_BIG_B, TEAL);
        bidRow.add(curLab, BorderLayout.NORTH);
        bidRow.add(amtLab, BorderLayout.WEST);
        bidRow.add(label(bids + (bids == 1 ? " bid" : " bids"), SANS_SM, MUTED), BorderLayout.EAST);
        body.add(bidRow);
        body.add(Box.createVerticalStrut(8));

        final JLabel countdownLab = label("", SANS_B, TEAL);
        body.add(countdownLab);
        body.add(Box.createVerticalStrut(4));
        final JProgressBar bar = new JProgressBar(0, 100);
        bar.setForeground(TEAL);
        bar.setBackground(new Color(0xEFEAE0));
        bar.setBorderPainted(false);
        bar.setPreferredSize(new Dimension(280, 6));
        bar.setMaximumSize(new Dimension(2000, 6));
        body.add(bar);
        body.add(Box.createVerticalStrut(8));
        final JLabel winnerLab = label(closed
                ? (winnerOf(item) == null ? "Unsold — no bids were placed"
                        : "\uD83C\uDFC6 Winner: " + winnerOf(item))
                : "Starting price " + money(item.getPriceValue()), SANS_SM, MUTED);
        body.add(winnerLab);
        body.add(Box.createVerticalStrut(12));

        JButton viewBtn = tealButton(closed ? "View Details" : "View & Bid");
        viewBtn.setAlignmentX(Component.LEFT_ALIGNMENT);
        viewBtn.addActionListener(new ActionListener() {
            public void actionPerformed(ActionEvent e) { showItemDetail(item); }
        });
        body.add(viewBtn);

        card.add(body, BorderLayout.CENTER);

        // Hover lift: warmer border + gold band on hover.
        final Border normal = new RoundedBorder(14, LINE);
        final Border lifted = new RoundedBorder(14, GOLD);
        card.addMouseListener(new MouseAdapter() {
            public void mouseEntered(MouseEvent e) { card.setBorder(lifted); card.setCursor(
                    Cursor.getPredefinedCursor(Cursor.HAND_CURSOR)); }
            public void mouseExited(MouseEvent e) { card.setBorder(normal); }
        });
        cardRefs.add(new CardRef(item, countdownLab, winnerLab, bar));
        cardRefs.get(cardRefs.size() - 1).refresh();
        return card;
    }

    // ============================================================ ITEM DETAIL + BIDDING
    void showItemDetail(final Item item) {
        final JDialog d = new JDialog(this, "Lot #" + item.getId() + " — " + item.getName(), true);
        d.setLayout(new BorderLayout());
        d.setSize(560, 560);
        d.setLocationRelativeTo(this);

        final boolean closed = expired(item);
        final double highest = itemManager.getHighestBid(item);
        final int bids = itemManager.getBidCount(item.getId());

        JPanel p = new JPanel();
        p.setLayout(new BoxLayout(p, BoxLayout.Y_AXIS));
        p.setBackground(CARD_BG);
        p.setBorder(new EmptyBorder(20, 24, 20, 24));

        JPanel top = new JPanel(new BorderLayout());
        top.setBackground(CARD_BG);
        JLabel emoji = new JLabel(emojiFor(item.getName()));
        emoji.setFont(new Font("SansSerif", Font.PLAIN, 48));
        top.add(emoji, BorderLayout.WEST);
        JPanel info = new JPanel();
        info.setLayout(new BoxLayout(info, BoxLayout.Y_AXIS));
        info.setBackground(CARD_BG);
        info.setBorder(new EmptyBorder(0, 14, 0, 0));
        info.add(label(item.getName(), SERIF, INK));
        info.add(label("Lot #" + item.getId() + "  •  Seller: " + item.getSeller()
                + "  •  " + categoryOf(item.getName()), SANS, MUTED));
        info.add(Box.createVerticalStrut(6));
        info.add(label(closed ? "Status: CLOSED" : "Status: LIVE  •  " + remaining(item),
                SANS_B, closed ? SLATE : TERRA));
        if (closed) {
            String w = winnerOf(item);
            info.add(Box.createVerticalStrut(4));
            info.add(label(w == null ? "Result: Unsold — no bids were placed."
                    : "Winner: " + w + "  •  Winning bid " + money(highest),
                    SANS_B, GOLD_DARK));
        }
        top.add(info, BorderLayout.CENTER);
        p.add(top);
        p.add(Box.createVerticalStrut(10));
        p.add(new JSeparator());
        p.add(Box.createVerticalStrut(10));

        JPanel stats = new JPanel(new GridLayout(1, 3, 12, 0));
        stats.setBackground(CARD_BG);
        stats.add(statBox("Starting price", money(item.getPriceValue())));
        stats.add(statBox("Current bid", money(highest)));
        stats.add(statBox("Total bids", String.valueOf(bids)));
        p.add(stats);
        p.add(Box.createVerticalStrut(12));

        p.add(label("Bidding history", SANS_B, INK));
        p.add(Box.createVerticalStrut(6));
        DefaultTableModel histModel = new DefaultTableModel(
                new Object[]{ "Bidder", "Amount" }, 0) {
            public boolean isCellEditable(int r, int c) { return false; }
        };
        // Newest first (presentation only; bids.txt order is untouched).
        List<String[]> rows = new ArrayList<>();
        for (String[] r : loadBidRows()) if (r[0].equals(item.getId())) rows.add(r);
        for (int i = rows.size() - 1; i >= 0; i--) {
            String[] r = rows.get(i);
            double a = 0;
            try { a = Double.parseDouble(r[3]); } catch (NumberFormatException ignored) { }
            histModel.addRow(new Object[]{ r[2], money(a) });
        }
        if (rows.isEmpty()) histModel.addRow(new Object[]{ "No bids have been placed yet.", "" });
        JTable hist = new JTable(histModel);
        hist.setFont(SANS);
        hist.getTableHeader().setFont(SANS_B);
        JScrollPane histScroll = new JScrollPane(hist);
        histScroll.setPreferredSize(new Dimension(500, 130));
        p.add(histScroll);

        final boolean canBid = !closed && currentUser != null
                && currentUser.getRole().equals("BIDDER");
        p.add(Box.createVerticalStrut(14));
        if (!closed && currentUser != null && !currentUser.getRole().equals("BIDDER")) {
            String why = currentUser.getRole().equals("GUEST")
                    ? "Guests can browse only — log in as a Bidder to place a bid."
                    : "Only Bidder accounts can place bids (Sellers list items, Admins manage).";
            JLabel note = label(why, SANS_SM, TERRA);
            note.setOpaque(true);
            note.setBackground(TERRA_TINT);
            note.setBorder(new EmptyBorder(8, 10, 8, 10));
            p.add(note);
        }
        if (canBid) {
            p.add(label("Place your bid — must be higher than " + money(highest), SANS_B, INK));
            p.add(Box.createVerticalStrut(6));
            JPanel bidRow = new JPanel(new FlowLayout(FlowLayout.LEFT, 8, 0));
            bidRow.setBackground(CARD_BG);
            double q5 = Math.max(highest + 1, Math.round(highest * 1.05 * 100.0) / 100.0);
            double q10 = Math.max(highest + 1, Math.round(highest * 1.10 * 100.0) / 100.0);
            JButton quick5 = outlineButton("+5%  (" + money(q5) + ")");
            JButton quick10 = outlineButton("+10%  (" + money(q10) + ")");
            final JTextField customF = field(10);
            customF.setToolTipText("Enter your bid amount ($)");
            JButton bidBtn = goldButton("Place Bid");
            bidRow.add(quick5);
            bidRow.add(quick10);
            bidRow.add(customF);
            bidRow.add(bidBtn);
            p.add(bidRow);
            quick5.addActionListener(new ActionListener() {
                public void actionPerformed(ActionEvent e) {
                    if (placeBidFlow(item, q5)) d.dispose();
                }
            });
            quick10.addActionListener(new ActionListener() {
                public void actionPerformed(ActionEvent e) {
                    if (placeBidFlow(item, q10)) d.dispose();
                }
            });
            bidBtn.addActionListener(new ActionListener() {
                public void actionPerformed(ActionEvent e) {
                    double amount;
                    try { amount = Double.parseDouble(customF.getText().trim()); }
                    catch (NumberFormatException ex) {
                        error("Please enter a valid number.");
                        return;
                    }
                    if (placeBidFlow(item, amount)) d.dispose();
                }
            });
            p.add(Box.createVerticalStrut(10));
            JPanel botRow = new JPanel(new FlowLayout(FlowLayout.LEFT, 8, 0));
            botRow.setBackground(CARD_BG);
            botRow.add(label("Demo bots:", SANS_SM, MUTED));
            final JComboBox<String> botCount = new JComboBox<>(
                    new String[]{ "1", "2", "3", "4", "5" });
            botCount.setFont(SANS);
            JButton botBtn = outlineButton("Run Auction Bots (demo)");
            botBtn.setToolTipText("Demo bidders only — no real money. Each bot bid is +5% (min +$1).");
            botBtn.addActionListener(new ActionListener() {
                public void actionPerformed(ActionEvent e) {
                    runBotsFlow(item, Integer.parseInt((String) botCount.getSelectedItem()));
                    d.dispose();
                }
            });
            botRow.add(botCount);
            botRow.add(botBtn);
            p.add(botRow);
        }

        d.add(new JScrollPane(p), BorderLayout.CENTER);
        d.setVisible(true);
    }

    static JPanel statBox(String title, String value) {
        JPanel b = new JPanel();
        b.setLayout(new BoxLayout(b, BoxLayout.Y_AXIS));
        b.setBackground(CREAM);
        b.setBorder(BorderFactory.createCompoundBorder(
                new RoundedBorder(10, LINE), new EmptyBorder(10, 12, 10, 12)));
        b.add(label(title, SANS_SM, MUTED));
        b.add(Box.createVerticalStrut(4));
        b.add(label(value, SANS_BIG_B, DEEP_TEAL));
        return b;
    }

    /**
     * Bid flow — exactly BidManager.placeBid, step for step:
     * item exists -> not expired -> amount > current highest -> demo payment
     * -> RE-CHECK expiry and highest bid -> append Bid.toFileLine().
     */
    boolean placeBidFlow(Item item, double amount) {
        Item fresh;
        try { fresh = itemManager.findById(item.getId()); }
        catch (Exception e) { error("Error reading items."); return false; }
        if (fresh == null) {
            error("Error: Item with ID '" + item.getId() + "' not found!");
            return false;
        }
        try {
            if (AuctionTimer.isExpired(fresh.getDeadline())) {
                error("This auction has ended. No more bids are accepted.");
                return false;
            }
        } catch (IllegalArgumentException e) {
            error("This item's auction deadline is invalid. Please contact the seller.");
            return false;
        }
        double currentPrice = itemManager.getHighestBid(fresh);
        if (!Double.isFinite(amount)) {
            error("Please enter a valid number.");
            return false;
        }
        if (amount <= currentPrice) {
            error("Failed: Your bid must be higher than the current highest bid ("
                    + money(currentPrice) + ").");
            return false;
        }
        if (!showPaymentDialog(amount)) {
            error("Bid placement failed due to unsuccessful payment.");
            return false;
        }
        if (AuctionTimer.isExpired(fresh.getDeadline())) {
            error("The auction ended while payment was being processed. Your bid was not recorded.\n"
                    + "Please contact the project administrator regarding the simulated payment.");
            return false;
        }
        double latestHighest = itemManager.getHighestBid(fresh);
        if (amount <= latestHighest) {
            error("Another bidder placed a higher bid while payment was processing.\n"
                    + "Your bid was not recorded. Current highest bid: " + money(latestHighest));
            return false;
        }
        Bid bid = new Bid(fresh.getId(), fresh.getName(), currentUser.getUsername(), amount);
        try {
            appendLine(BIDS, bid.toFileLine());
        } catch (IOException e) {
            error("Error saving your bid.");
            return false;
        }
        toast("Your bid of " + money(amount) + " for '" + fresh.getName() + "' has been placed!");
        refreshGrid();
        refreshMyBids();
        return true;
    }

    // ============================================================ DEMO PAYMENT
    /**
     * Demo payment — exactly PaymentProcessor.processPayment: card number,
     * expiry (MM/YY) and CVV fields, then a 4-digit OTP (1000-9999) shown as
     * a DEMO bank message. Only the OTP decides success; one attempt.
     */
    boolean showPaymentDialog(double amount) {
        final JDialog d = new JDialog(this, "Secure Payment Gateway — DEMO", true);
        d.setLayout(new BorderLayout());
        d.setSize(460, 460);
        d.setLocationRelativeTo(this);
        JPanel p = new JPanel();
        p.setLayout(new BoxLayout(p, BoxLayout.Y_AXIS));
        p.setBackground(CARD_BG);
        p.setBorder(new EmptyBorder(22, 26, 22, 26));
        p.add(label("Secure Payment Gateway", SERIF, DEEP_TEAL));
        p.add(Box.createVerticalStrut(4));
        p.add(label("Amount to be authorized:  " + money(amount), SANS_B, INK));
        p.add(Box.createVerticalStrut(14));

        final JTextField cardF = field(22);
        final JTextField expF = field(10);
        final JTextField cvvF = field(6);
        p.add(label("Card number", SANS_B, INK)); p.add(Box.createVerticalStrut(4)); p.add(cardF);
        p.add(Box.createVerticalStrut(10));
        p.add(label("Expiry date (MM/YY)", SANS_B, INK)); p.add(Box.createVerticalStrut(4)); p.add(expF);
        p.add(Box.createVerticalStrut(10));
        p.add(label("CVV", SANS_B, INK)); p.add(Box.createVerticalStrut(4)); p.add(cvvF);
        p.add(Box.createVerticalStrut(16));

        final JLabel bankBox = label("Press “Send OTP” — the bank will text you a demo code.",
                SANS_SM, MUTED);
        bankBox.setOpaque(true);
        bankBox.setBackground(GOLD_TINT);
        bankBox.setBorder(new EmptyBorder(10, 12, 10, 12));
        p.add(bankBox);
        p.add(Box.createVerticalStrut(12));
        final JTextField otpF = field(10);
        otpF.setEnabled(false);
        otpF.setFont(SANS_BIG_B);
        otpF.setHorizontalAlignment(JTextField.CENTER);
        p.add(label("Enter OTP to confirm payment", SANS_B, INK));
        p.add(Box.createVerticalStrut(4));
        p.add(otpF);
        p.add(Box.createVerticalStrut(16));

        JPanel btns = new JPanel(new FlowLayout(FlowLayout.CENTER, 10, 0));
        btns.setBackground(CARD_BG);
        final JButton sendBtn = outlineButton("Send OTP");
        final JButton payBtn = tealButton("Confirm Payment");
        payBtn.setEnabled(false);
        btns.add(sendBtn);
        btns.add(payBtn);
        p.add(btns);

        final int[] otp = { -1 };
        final boolean[] ok = { false };
        sendBtn.addActionListener(new ActionListener() {
            public void actionPerformed(ActionEvent e) {
                if (cardF.getText().trim().isEmpty() || expF.getText().trim().isEmpty()
                        || cvvF.getText().trim().isEmpty()) {
                    error("Please fill in the card number, expiry date and CVV first.");
                    return;
                }
                String cardNo = cardF.getText().trim();
                String expDate = expF.getText().trim();
                String cvvNo = cvvF.getText().trim();
                if (!cardNo.matches("\\d{16}")) {
                    error("Invalid card number! Please enter a 16-digit card number.");
                    return;
                }
                if (!expDate.matches("(0[1-9]|1[0-2])/\\d{2}")) {
                    error("Invalid expiry date! Please use MM/YY format.");
                    return;
                }
                if (!cvvNo.matches("\\d{3}")) {
                    error("Invalid CVV! Please enter a 3-digit CVV.");
                    return;
                }
                otp[0] = 1000 + new Random().nextInt(9000);
                bankBox.setText("DEMO BANK MESSAGE — your OTP is:  " + otp[0]
                        + "   (no real SMS is sent)");
                bankBox.setForeground(GOLD_DARK);
                otpF.setEnabled(true);
                payBtn.setEnabled(true);
                sendBtn.setEnabled(false);
                otpF.requestFocusInWindow();
            }
        });
        payBtn.addActionListener(new ActionListener() {
            public void actionPerformed(ActionEvent e) {
                int entered;
                try { entered = Integer.parseInt(otpF.getText().trim()); }
                catch (NumberFormatException ex) {
                    JOptionPane.showMessageDialog(d, "Invalid OTP format.",
                            "The Gavel House", JOptionPane.ERROR_MESSAGE);
                    return;
                }
                if (entered == otp[0]) {
                    ok[0] = true;
                    d.dispose();
                } else {
                    JOptionPane.showMessageDialog(d, "Invalid OTP! Transaction declined.",
                            "The Gavel House", JOptionPane.ERROR_MESSAGE);
                    d.dispose();
                }
            }
        });
        otpF.addActionListener(new ActionListener() {
            public void actionPerformed(ActionEvent e) { if (payBtn.isEnabled()) payBtn.doClick(); }
        });
        d.add(p);
        d.setVisible(true);
        return ok[0];
    }

    // ============================================================ BOTS
    /** Bot simulation — exactly BotManager.runBots: 1-5 bids, +5% (min +$1). */
    void runBotsFlow(Item item, int rounds) {
        Item fresh;
        try { fresh = itemManager.findById(item.getId()); }
        catch (Exception e) { error("Could not read auction data."); return; }
        if (fresh == null) { error("Item not found."); return; }
        if (expired(fresh)) { error("This auction is already closed."); return; }
        if (rounds < 1 || rounds > 5) { error("Choose between 1 and 5."); return; }

        double current = itemManager.getHighestBid(fresh);
        List<String> placed = new ArrayList<>();
        try {
            for (int i = 1; i <= rounds; i++) {
                if (AuctionTimer.isExpired(fresh.getDeadline())) break;
                current += Math.max(1.0, current * 0.05);
                current = Math.round(current * 100.0) / 100.0;
                String bot = "AuctionBot" + i;
                appendLine(BIDS, fresh.getId() + "," + fresh.getName() + "," + bot + "," + current);
                placed.add(bot + " placed a demo bid: " + money(current));
            }
        } catch (IOException e) {
            error("Could not save bot bids.");
            return;
        }
        StringBuilder sb = new StringBuilder("Bot simulation completed.\n\n");
        for (String s : placed) sb.append(s).append("\n");
        sb.append("\nBots are demo bidders. They do not use real money.");
        info(sb.toString());
        refreshGrid();
    }

    // ============================================================ MY BIDS TAB
    JPanel buildMyBidsTab() {
        JPanel tab = new JPanel(new BorderLayout());
        tab.setBackground(CREAM);
        tab.setBorder(new EmptyBorder(16, 18, 16, 18));
        tab.add(label("My Bids", SERIF, DEEP_TEAL), BorderLayout.NORTH);
        myBidsModel = new DefaultTableModel(
                new Object[]{ "Item ID", "Item", "My Bid", "Highest Bid", "Status" }, 0) {
            public boolean isCellEditable(int r, int c) { return false; }
        };
        JTable t = new JTable(myBidsModel);
        t.setFont(SANS);
        t.getTableHeader().setFont(SANS_B);
        t.setRowHeight(26);
        tab.add(new JScrollPane(t), BorderLayout.CENTER);
        return tab;
    }

    void refreshMyBids() {
        if (myBidsModel == null || currentUser == null) return;
        myBidsModel.setRowCount(0);
        String me = currentUser.getUsername();
        Map<String, Item> byId = new HashMap<>();
        for (Item it : loadItems()) byId.put(it.getId(), it);
        for (String[] r : loadBidRows()) {
            if (!r[2].equals(me)) continue;
            Item it = byId.get(r[0]);
            double mine = 0, highest = 0;
            try { mine = Double.parseDouble(r[3]); } catch (NumberFormatException ignored) { }
            if (it != null) highest = itemManager.getHighestBid(it);
            String status;
            if (it == null) status = "Item removed";
            else if (expired(it)) status = (mine >= highest) ? "Won  \uD83C\uDFC6" : "Lost";
            else status = (mine >= highest) ? "Winning" : "Outbid";
            myBidsModel.addRow(new Object[]{ r[0], r[1], money(mine),
                    it == null ? "—" : money(highest), status });
        }
    }

    // ============================================================ SELL TAB
    JPanel buildSellTab() {
        JPanel tab = new JPanel(new BorderLayout());
        tab.setBackground(CREAM);
        tab.setBorder(new EmptyBorder(16, 18, 16, 18));

        JPanel form = new JPanel();
        form.setLayout(new BoxLayout(form, BoxLayout.Y_AXIS));
        form.setBackground(CARD_BG);
        form.setBorder(BorderFactory.createCompoundBorder(
                new RoundedBorder(14, LINE), new EmptyBorder(20, 24, 20, 24)));
        form.add(label("List a new item for auction", SERIF, DEEP_TEAL));
        form.add(Box.createVerticalStrut(4));
        form.add(label("Choose how long the auction should run, starting from the moment you list it.",
                SANS_SM, MUTED));
        form.add(Box.createVerticalStrut(14));

        sellId = field(12);
        sellName = field(30);
        sellPrice = field(12);
        sellDuration = new JComboBox<>(DURATION_LABELS);
        sellDuration.setSelectedItem("7 days");
        sellDuration.setFont(SANS);
        sellDuration.setMaximumSize(new Dimension(Integer.MAX_VALUE, 34));
        sellDuration.setAlignmentX(Component.LEFT_ALIGNMENT);

        form.add(label("Item ID  (must be unique)", SANS_B, INK));
        form.add(Box.createVerticalStrut(4)); form.add(sellId);
        form.add(Box.createVerticalStrut(10));
        form.add(label("Item name", SANS_B, INK));
        form.add(Box.createVerticalStrut(4)); form.add(sellName);
        form.add(Box.createVerticalStrut(10));
        form.add(label("Starting price ($)", SANS_B, INK));
        form.add(Box.createVerticalStrut(4)); form.add(sellPrice);
        form.add(Box.createVerticalStrut(10));
        form.add(label("Auction duration", SANS_B, INK));
        form.add(Box.createVerticalStrut(4)); form.add(sellDuration);
        form.add(Box.createVerticalStrut(16));
        JButton listBtn = goldButton("List Item for Auction");
        listBtn.setAlignmentX(Component.LEFT_ALIGNMENT);
        listBtn.addActionListener(new ActionListener() {
            public void actionPerformed(ActionEvent e) { doListItem(); }
        });
        form.add(listBtn);

        JPanel top = new JPanel(new BorderLayout());
        top.setBackground(CREAM);
        top.add(form, BorderLayout.NORTH);
        tab.add(top, BorderLayout.NORTH);

        JPanel listWrap = new JPanel(new BorderLayout());
        listWrap.setBackground(CREAM);
        listWrap.setBorder(new EmptyBorder(16, 0, 0, 0));
        listWrap.add(label("My listings", SERIF_SM, DEEP_TEAL), BorderLayout.NORTH);
        myListingsModel = new DefaultTableModel(
                new Object[]{ "ID", "Item", "Price", "Time Left", "Status / Winner" }, 0) {
            public boolean isCellEditable(int r, int c) { return false; }
        };
        JTable t = new JTable(myListingsModel);
        t.setFont(SANS);
        t.getTableHeader().setFont(SANS_B);
        t.setRowHeight(26);
        listWrap.add(new JScrollPane(t), BorderLayout.CENTER);
        tab.add(listWrap, BorderLayout.CENTER);
        return tab;
    }

    /** List item — same checks as ItemManager.addNewItem: unique ID, price > 0
     *  and numeric, deadline in the future. */
    void doListItem() {
        String id = sellId.getText().trim();
        String name = sellName.getText().trim();
        String price = sellPrice.getText().trim();
        String deadline = selectedDeadline();
        if (id.isEmpty() || id.contains(",") || name.isEmpty() || name.contains(",")) {
            error("Item ID and name must not be empty or contain commas.");
            return;
        }
        double priceVal;
        try {
            priceVal = Double.parseDouble(price);
            if (!Double.isFinite(priceVal) || priceVal <= 0) { error("Price must be greater than 0."); return; }
        } catch (NumberFormatException e) {
            error("Please enter a valid price.");
            return;
        }
        try {
            if (!LocalDateTime.now().isBefore(AuctionTimer.parseDeadline(deadline))) {
                error("Auction end time must be in the future.");
                return;
            }
        } catch (IllegalArgumentException e) {
            error(e.getMessage());
            return;
        }
        Item existing = null;
        try { existing = itemManager.findById(id); } catch (Exception ignored) { }
        if (existing != null) {
            error("An item with this ID already exists.");
            return;
        }
        Item item = new Item(id, name, price, deadline, currentUser.getUsername());
        try {
            appendLine(ITEMS, item.toFileLine());
        } catch (IOException e) {
            error("Error saving item.");
            return;
        }
        toast("Item successfully listed for auction!");
        sellId.setText("");
        sellName.setText("");
        sellPrice.setText("");
        sellDuration.setSelectedItem("7 days");
        refreshGrid();
        refreshSellTab();
    }

    void refreshSellTab() {
        if (myListingsModel == null || currentUser == null) return;
        myListingsModel.setRowCount(0);
        for (Item it : loadItems()) {
            if (!it.getSeller().equals(currentUser.getUsername())) continue;
            String status;
            if (expired(it)) {
                String w = winnerOf(it);
                status = "CLOSED — " + (w == null ? "Unsold" : "Winner: " + w);
            } else status = "ACTIVE";
            myListingsModel.addRow(new Object[]{ it.getId(), it.getName(),
                    money(it.getPriceValue()), remaining(it), status });
        }
    }

    // ============================================================ ADMIN TAB
    JPanel buildAdminTab() {
        JPanel tab = new JPanel(new BorderLayout());
        tab.setBackground(CREAM);
        tab.setBorder(new EmptyBorder(16, 18, 16, 18));
        JPanel head = new JPanel(new BorderLayout());
        head.setBackground(CREAM);
        head.add(label("Admin Panel", SERIF, DEEP_TEAL), BorderLayout.WEST);
        JButton refreshBtn = outlineButton("Refresh");
        refreshBtn.addActionListener(new ActionListener() {
            public void actionPerformed(ActionEvent e) { refreshAdmin(); toast("Admin data refreshed."); }
        });
        head.add(refreshBtn, BorderLayout.EAST);
        tab.add(head, BorderLayout.NORTH);

        JTabbedPane inner = new JTabbedPane();
        inner.setFont(SANS_B);

        adminUsersModel = new DefaultTableModel(
                new Object[]{ "Username", "Password", "Role", "Email" }, 0) {
            public boolean isCellEditable(int r, int c) { return false; }
        };
        JTable usersT = new JTable(adminUsersModel);
        usersT.setFont(SANS);
        usersT.getTableHeader().setFont(SANS_B);
        inner.addTab("Users", new JScrollPane(usersT));

        adminItemsModel = new DefaultTableModel(
                new Object[]{ "ID", "Item", "Price", "Deadline", "Seller", "Status" }, 0) {
            public boolean isCellEditable(int r, int c) { return false; }
        };
        JTable itemsT = new JTable(adminItemsModel);
        itemsT.setFont(SANS);
        itemsT.getTableHeader().setFont(SANS_B);
        inner.addTab("All Auctions", new JScrollPane(itemsT));

        adminBidsModel = new DefaultTableModel(
                new Object[]{ "Item ID", "Item", "Bidder", "Amount" }, 0) {
            public boolean isCellEditable(int r, int c) { return false; }
        };
        JTable bidsT = new JTable(adminBidsModel);
        bidsT.setFont(SANS);
        bidsT.getTableHeader().setFont(SANS_B);
        inner.addTab("All Bids", new JScrollPane(bidsT));

        tab.add(inner, BorderLayout.CENTER);
        return tab;
    }

    void refreshAdmin() {
        if (adminUsersModel == null) return;
        adminUsersModel.setRowCount(0);
        for (String line : readLines(USERS)) {
            String[] d = line.split(",", -1);
            if (d.length >= 3)
                adminUsersModel.addRow(new Object[]{ d[0], "••••••••",
                        d[2], d.length >= 4 ? d[3] : "" });
        }
        adminItemsModel.setRowCount(0);
        for (Item it : loadItems())
            adminItemsModel.addRow(new Object[]{ it.getId(), it.getName(),
                    money(it.getPriceValue()), it.getDeadline(), it.getSeller(),
                    expired(it) ? "CLOSED" : "ACTIVE" });
        adminBidsModel.setRowCount(0);
        for (String[] r : loadBidRows()) {
            double a = 0;
            try { a = Double.parseDouble(r[3]); } catch (NumberFormatException ignored) { }
            adminBidsModel.addRow(new Object[]{ r[0], r[1], r[2], money(a) });
        }
    }
}
