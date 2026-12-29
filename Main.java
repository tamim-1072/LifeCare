import java.awt.BasicStroke;
import java.awt.BorderLayout;
import java.awt.CardLayout;
import java.awt.Color;
import java.awt.Component;
import java.awt.Cursor;
import java.awt.Desktop;
import java.awt.Dimension;
import java.awt.FlowLayout;
import java.awt.Font;
import java.awt.Graphics;
import java.awt.Graphics2D;
import java.awt.GraphicsEnvironment;
import java.awt.GridBagConstraints;
import java.awt.GridBagLayout;
import java.awt.GridLayout;
import java.awt.Insets;
import java.awt.LayoutManager;
import java.awt.Rectangle;
import java.awt.RenderingHints;
import java.awt.event.FocusAdapter;
import java.awt.event.FocusEvent;
import java.awt.geom.Arc2D;
import java.io.IOException;
import java.net.URI;
import java.net.URLEncoder;
import java.nio.charset.StandardCharsets;
import java.nio.file.Files;
import java.nio.file.Path;
import java.nio.file.Paths;
import java.nio.file.StandardCopyOption;
import java.time.LocalDate;
import java.time.LocalTime;
import java.time.format.DateTimeFormatter;
import java.util.Arrays;
import java.util.HashSet;
import java.util.List;
import java.util.Locale;
import java.util.Properties;
import java.util.Set;

import javax.swing.BorderFactory;
import javax.swing.Box;
import javax.swing.ButtonGroup;
import javax.swing.Icon;
import javax.swing.JButton;
import javax.swing.JComboBox;
import javax.swing.JComponent;
import javax.swing.JFileChooser;
import javax.swing.JFrame;
import javax.swing.JLabel;
import javax.swing.JOptionPane;
import javax.swing.JPanel;
import javax.swing.JScrollPane;
import javax.swing.JTextArea;
import javax.swing.JTextField;
import javax.swing.JToggleButton;
import javax.swing.ScrollPaneConstants;
import javax.swing.Scrollable;
import javax.swing.SwingConstants;
import javax.swing.SwingUtilities;
import javax.swing.UIManager;
import javax.swing.border.AbstractBorder;
import javax.swing.border.EmptyBorder;
import javax.swing.plaf.basic.BasicArrowButton;
import javax.swing.plaf.basic.BasicButtonUI;
import javax.swing.plaf.basic.BasicComboBoxUI;
import javax.swing.plaf.basic.BasicScrollBarUI;
import javax.swing.plaf.basic.BasicTextFieldUI;
import javax.swing.plaf.basic.BasicToggleButtonUI;

public class Main extends JFrame {
    // ---------- Theme ----------
    private static final Color NAVY = new Color(11, 37, 54);          // sidebar and headings
    private static final Color BLUE = new Color(13, 128, 122);        // primary accent (teal)
    private static final Color BG = new Color(243, 246, 248);
    private static final Color GREEN = new Color(46, 204, 165);
    private static final Color TEXT = new Color(35, 49, 63);
    private static final Color MUTED = new Color(105, 120, 134);
    private static final Color LINE = new Color(214, 223, 230);
    private static final Color SOFT = new Color(230, 244, 242);
    private static final String FONT_NAME = pickFont("Segoe UI", "Helvetica Neue", "SansSerif");
    private static final String MONO_NAME = pickFont("Consolas", "Menlo", "Monospaced");

    private static final Path DATA_DIR = Paths.get(System.getProperty("user.home"), "LifeCare");
    private static final Path DOC_DIR = DATA_DIR.resolve("documents");
    private static final Path PROFILE_FILE = DATA_DIR.resolve("profile.properties");
    private static final Path DAILY_FILE = DATA_DIR.resolve("daily.txt");
    private static final Path ACTIVITY_FILE = DATA_DIR.resolve("activities.txt");
    private static final Path MEDICINE_FILE = DATA_DIR.resolve("medicines.txt");
    private static final Path APPOINTMENT_FILE = DATA_DIR.resolve("appointments.txt");
    private static final Path RECORD_FILE = DATA_DIR.resolve("records.txt");

    private final Properties profile = new Properties();
    private Database database;
    private final Set<String> shownReminders = new HashSet<>();

    private static final String[] DISTRICTS = {
        "Bagerhat","Bandarban","Barguna","Barishal","Bhola","Bogura","Brahmanbaria",
        "Chandpur","Chattogram","Chuadanga","Cox's Bazar","Cumilla","Dhaka","Dinajpur",
        "Faridpur","Feni","Gaibandha","Gazipur","Gopalganj","Habiganj","Jamalpur",
        "Jashore","Jhalokati","Jhenaidah","Joypurhat","Khagrachhari","Khulna",
        "Kishoreganj","Kurigram","Kushtia","Lakshmipur","Lalmonirhat","Madaripur",
        "Magura","Manikganj","Meherpur","Moulvibazar","Munshiganj","Mymensingh",
        "Naogaon","Narail","Narayanganj","Narsingdi","Natore","Nawabganj","Netrokona",
        "Nilphamari","Noakhali","Pabna","Panchagarh","Patuakhali","Pirojpur",
        "Rajbari","Rajshahi","Rangamati","Rangpur","Satkhira","Shariatpur",
        "Sherpur","Sirajganj","Sunamganj","Sylhet","Tangail","Thakurgaon"
    };

    private static final String[] SPECIALTIES = {
        "Medicine Specialist","Cardiologist (Heart)","Neurologist (Brain & Nerve)",
        "Orthopedic Specialist","Pediatrician","Dermatologist (Skin)",
        "Ophthalmologist (Eye)","ENT Specialist","Gynecologist","Dentist",
        "Diabetes Specialist","Psychiatrist","Urologist","Gastroenterologist",
        "Nephrologist (Kidney)","Pulmonologist (Lung)","Oncologist (Cancer)"
    };

    private JTextArea reportArea = new JTextArea();
    private JLabel welcomeLabel = new JLabel("Welcome to Life Care");
    private final ScoreRing scoreRing = new ScoreRing();
    private final ScoreBar[] scoreBars = {
        new ScoreBar("Water"), new ScoreBar("Sleep"), new ScoreBar("Productive work"),
        new ScoreBar("Exercise"), new ScoreBar("Screen time")
    };

    public Main() {
        setTitle("Life Care | Every Step Towards Better Health");
        setDefaultCloseOperation(EXIT_ON_CLOSE);
        setSize(1250, 800);
        setMinimumSize(new Dimension(1050, 680));
        setLocationRelativeTo(null);
        getContentPane().setBackground(BG);

        try {
            Files.createDirectories(DATA_DIR);
            Files.createDirectories(DOC_DIR);
            database = new Database(DATA_DIR.resolve("lifecare.db"));
            profile.putAll(database.loadProfile());
        } catch (Exception ex) {
            showError(ex);
        }

        buildUI();
        startReminderChecker();
    }

    private void buildUI() {
        setLayout(new BorderLayout());

        CardLayout cards = new CardLayout();
        JPanel content = new JPanel(cards);
        content.setBackground(BG);

        JPanel sidebar = new JPanel(new BorderLayout());
        sidebar.setBackground(NAVY);
        sidebar.setPreferredSize(new Dimension(248, 0));

        JLabel brand = new JLabel("<html><div style='font-size:19px'><b>Life Care</b></div>"
            + "<div style='font-size:9px;color:#8FB3C4'>Every step towards better health</div></html>");
        brand.setIcon(new LogoIcon());
        brand.setIconTextGap(12);
        brand.setForeground(Color.WHITE);
        brand.setFont(font(Font.PLAIN, 13));
        brand.setBorder(new EmptyBorder(24, 20, 22, 10));
        sidebar.add(brand, BorderLayout.NORTH);

        String[] names = {"My Profile", "Daily Lifestyle", "Find Doctors", "Prescriptions",
            "Medicines", "Appointments", "Medical History", "Reports & Score"};
        JPanel[] pages = {profilePage(), lifestylePage(), doctorsPage(), prescriptionsPage(),
            medicinesPage(), appointmentsPage(), recordsPage(), reportsPage()};

        JPanel nav = new JPanel(new GridLayout(0, 1, 0, 4));
        nav.setOpaque(false);
        nav.setBorder(new EmptyBorder(0, 12, 0, 12));
        ButtonGroup group = new ButtonGroup();
        for (int i = 0; i < names.length; i++) {
            content.add(pages[i], names[i]);
            NavButton item = new NavButton(names[i], i);
            String key = names[i];
            item.addActionListener(e -> cards.show(content, key));
            group.add(item);
            nav.add(item);
            if (i == 0) item.setSelected(true);
        }
        JPanel navHolder = new JPanel(new BorderLayout());
        navHolder.setOpaque(false);
        navHolder.add(nav, BorderLayout.NORTH);
        sidebar.add(navHolder, BorderLayout.CENTER);

        JLabel hint = new JLabel("<html><div style='width:150px;color:#8FB3C4'>Your health and lifestyle "
            + "information is saved on this computer.</div></html>");
        hint.setFont(font(Font.PLAIN, 12));
        hint.setBorder(new EmptyBorder(12, 24, 20, 12));
        sidebar.add(hint, BorderLayout.SOUTH);
        add(sidebar, BorderLayout.WEST);

        JPanel topBar = new JPanel(new BorderLayout());
        topBar.setBackground(Color.WHITE);
        topBar.setBorder(BorderFactory.createCompoundBorder(
            BorderFactory.createMatteBorder(0, 0, 1, 0, LINE), new EmptyBorder(13, 28, 13, 28)));
        welcomeLabel.setFont(font(Font.BOLD, 14));
        welcomeLabel.setForeground(TEXT);
        JLabel todayLabel = new JLabel(LocalDate.now().format(
            DateTimeFormatter.ofPattern("EEEE, d MMMM yyyy", Locale.ENGLISH)));
        todayLabel.setFont(font(Font.PLAIN, 13));
        todayLabel.setForeground(MUTED);
        topBar.add(welcomeLabel, BorderLayout.WEST);
        topBar.add(todayLabel, BorderLayout.EAST);

        JPanel main = new JPanel(new BorderLayout());
        main.add(topBar, BorderLayout.NORTH);
        main.add(content, BorderLayout.CENTER);
        add(main, BorderLayout.CENTER);
    }

    // ---------- Reusable design components ----------
    private static String pickFont(String... choices) {
        Set<String> installed = new HashSet<>(Arrays.asList(
            GraphicsEnvironment.getLocalGraphicsEnvironment().getAvailableFontFamilyNames()));
        for (String name : choices) if (installed.contains(name)) return name;
        return choices[choices.length - 1];
    }

    private static Font font(int style, int size) {
        return new Font(FONT_NAME, style, size);
    }

    private static Graphics2D smooth(Graphics g) {
        Graphics2D g2 = (Graphics2D) g.create();
        g2.setRenderingHint(RenderingHints.KEY_ANTIALIASING, RenderingHints.VALUE_ANTIALIAS_ON);
        g2.setRenderingHint(RenderingHints.KEY_TEXT_ANTIALIASING, RenderingHints.VALUE_TEXT_ANTIALIAS_ON);
        g2.setRenderingHint(RenderingHints.KEY_STROKE_CONTROL, RenderingHints.VALUE_STROKE_PURE);
        return g2;
    }

    private JPanel page(String title) {
        return page(title, "");
    }

    private JPanel page(String title, String subtitle) {
        JPanel p = new JPanel(new BorderLayout(16, 16));
        p.setBackground(BG);
        p.setBorder(new EmptyBorder(22, 28, 22, 28));
        JLabel h = new JLabel(title);
        h.setFont(font(Font.BOLD, 24));
        h.setForeground(NAVY);
        JLabel s = new JLabel(subtitle);
        s.setFont(font(Font.PLAIN, 13));
        s.setForeground(MUTED);
        JPanel head = new JPanel(new GridLayout(0, 1, 0, 2));
        head.setOpaque(false);
        head.add(h);
        head.add(s);
        p.add(head, BorderLayout.NORTH);
        return p;
    }

    private JPanel card(LayoutManager layout) {
        JPanel p = new JPanel(layout) {
            @Override protected void paintComponent(Graphics g) {
                Graphics2D g2 = smooth(g);
                g2.setColor(new Color(20, 50, 70, 14));
                g2.fillRoundRect(1, 3, getWidth() - 2, getHeight() - 3, 18, 18);
                g2.setColor(Color.WHITE);
                g2.fillRoundRect(0, 0, getWidth() - 1, getHeight() - 3, 18, 18);
                g2.setColor(LINE);
                g2.drawRoundRect(0, 0, getWidth() - 1, getHeight() - 3, 18, 18);
                g2.dispose();
            }
        };
        p.setOpaque(false);
        p.setBorder(new EmptyBorder(18, 20, 21, 20));
        return p;
    }

    private JScrollPane scroll(Component view) {
        JScrollPane s = new JScrollPane(view);
        s.setBorder(null);
        s.setOpaque(false);
        s.getViewport().setBackground(view instanceof JTextArea ? Color.WHITE : BG);
        s.setHorizontalScrollBarPolicy(ScrollPaneConstants.HORIZONTAL_SCROLLBAR_NEVER);
        s.getVerticalScrollBar().setUnitIncrement(18);
        s.getVerticalScrollBar().setUI(new SlimScrollBarUI());
        s.getVerticalScrollBar().setPreferredSize(new Dimension(10, 0));
        return s;
    }

    /** Places a form card at the top of a scrollable area, with the action button below the fields. */
    private JScrollPane formScroll(JPanel form, JButton action) {
        JPanel footer = new JPanel(new FlowLayout(FlowLayout.RIGHT, 0, 0));
        footer.setOpaque(false);
        footer.add(action);
        JPanel outer = card(new BorderLayout(0, 14));
        outer.add(form, BorderLayout.CENTER);
        outer.add(footer, BorderLayout.SOUTH);
        WidthPanel holder = new WidthPanel();
        holder.add(outer, BorderLayout.NORTH);
        return scroll(holder);
    }

    private JPanel formPanel() {
        JPanel p = new JPanel(new GridBagLayout());
        p.setOpaque(false);
        return p;
    }

    private GridBagConstraints constraints() {
        GridBagConstraints g = new GridBagConstraints();
        g.anchor = GridBagConstraints.NORTHWEST;
        g.fill = GridBagConstraints.HORIZONTAL;
        g.weightx = 1;
        return g;
    }

    /** Two-column form: even slots go left, odd slots go right, label above the input. */
    private void field(JPanel p, GridBagConstraints g, int slot, String label, JComponent c) {
        place(p, g, slot % 2, slot / 2, 1, label, c);
    }

    private void place(JPanel p, GridBagConstraints g, int col, int row, int span, String label, JComponent c) {
        if (c instanceof JTextField) style((JTextField) c);
        JLabel l = new JLabel(label);
        l.setFont(font(Font.BOLD, 12));
        l.setForeground(TEXT);
        l.setLabelFor(c);
        JPanel cell = new JPanel(new BorderLayout(0, 5));
        cell.setOpaque(false);
        cell.add(l, BorderLayout.NORTH);
        cell.add(c, BorderLayout.CENTER);
        g.gridx = col; g.gridy = row; g.gridwidth = span; g.weightx = span;
        g.insets = new Insets(0, col == 0 ? 0 : 9, 12, col + span == 2 ? 0 : 9);
        cell.setPreferredSize(new Dimension(100, cell.getPreferredSize().height));
        p.add(cell, g);
    }

    private void style(JTextField t) {
        t.setUI(new BasicTextFieldUI());
        t.setFont(font(Font.PLAIN, 14));
        t.setForeground(TEXT);
        t.setCaretColor(TEXT);
        t.setBackground(Color.WHITE);
        t.setBorder(new FieldBorder());
        repaintOnFocus(t, t);
    }

    private JScrollPane textBox(JTextArea a) {
        a.setFont(font(Font.PLAIN, 14));
        a.setForeground(TEXT);
        a.setLineWrap(true);
        a.setWrapStyleWord(true);
        a.setBorder(new EmptyBorder(2, 4, 2, 4));
        JScrollPane s = scroll(a);
        s.setBorder(new FieldBorder());
        s.setBackground(Color.WHITE);
        s.setOpaque(true);
        repaintOnFocus(a, s);
        return s;
    }

    private void repaintOnFocus(JComponent source, JComponent target) {
        source.addFocusListener(new FocusAdapter() {
            @Override public void focusGained(FocusEvent e) { target.repaint(); }
            @Override public void focusLost(FocusEvent e) { target.repaint(); }
        });
    }

    private void style(JComboBox<String> box) {
        box.setUI(new BasicComboBoxUI() {
            @Override protected JButton createArrowButton() {
                BasicArrowButton b = new BasicArrowButton(SwingConstants.SOUTH, Color.WHITE, Color.WHITE, MUTED, Color.WHITE);
                b.setBorder(BorderFactory.createEmptyBorder());
                return b;
            }
        });
        box.setFont(font(Font.PLAIN, 14));
        box.setForeground(TEXT);
        box.setBackground(Color.WHITE);
        box.setBorder(new FieldBorder());
        box.setMaximumRowCount(10);
    }

    private JButton button(String text) {
        return new RoundButton(text, true);
    }

    private JButton secondaryButton(String text) {
        return new RoundButton(text, false);
    }

    private class RoundButton extends JButton {
        private final boolean primary;

        RoundButton(String text, boolean primary) {
            super(text);
            this.primary = primary;
            setUI(new BasicButtonUI());
            setFont(Main.font(Font.BOLD, 13));
            setForeground(primary ? Color.WHITE : BLUE);
            setContentAreaFilled(false);
            setOpaque(false);
            setFocusPainted(false);
            setRolloverEnabled(true);
            setBorder(new EmptyBorder(11, 20, 11, 20));
            setCursor(Cursor.getPredefinedCursor(Cursor.HAND_CURSOR));
        }

        @Override protected void paintComponent(Graphics g) {
            Graphics2D g2 = smooth(g);
            boolean hover = getModel().isRollover();
            if (primary) g2.setColor(getModel().isPressed() ? NAVY : hover ? BLUE.darker() : BLUE);
            else g2.setColor(hover ? SOFT : Color.WHITE);
            g2.fillRoundRect(0, 0, getWidth() - 1, getHeight() - 1, 12, 12);
            if (!primary || isFocusOwner()) {
                g2.setColor(isFocusOwner() ? GREEN : BLUE);
                g2.setStroke(new BasicStroke(isFocusOwner() ? 2f : 1f));
                g2.drawRoundRect(1, 1, getWidth() - 3, getHeight() - 3, 12, 12);
            }
            g2.dispose();
            super.paintComponent(g);
        }
    }

    private static class FieldBorder extends AbstractBorder {
        @Override public Insets getBorderInsets(Component c) { return new Insets(9, 11, 9, 11); }

        @Override public Insets getBorderInsets(Component c, Insets i) {
            i.set(9, 11, 9, 11);
            return i;
        }

        @Override public void paintBorder(Component c, Graphics g, int x, int y, int w, int h) {
            Graphics2D g2 = smooth(g);
            boolean focus = c.isFocusOwner() || (c instanceof JScrollPane
                && ((JScrollPane) c).getViewport().getView().isFocusOwner());
            g2.setColor(focus ? BLUE : LINE);
            g2.setStroke(new BasicStroke(focus ? 2f : 1f));
            g2.drawRoundRect(x + 1, y + 1, w - 3, h - 3, 10, 10);
            g2.dispose();
        }
    }

    /** Panel that always matches the scroll area's width, so forms never scroll sideways. */
    private static class WidthPanel extends JPanel implements Scrollable {
        WidthPanel() {
            super(new BorderLayout());
            setOpaque(false);
        }
        public Dimension getPreferredScrollableViewportSize() { return getPreferredSize(); }
        public int getScrollableUnitIncrement(Rectangle r, int o, int d) { return 18; }
        public int getScrollableBlockIncrement(Rectangle r, int o, int d) { return r.height; }
        public boolean getScrollableTracksViewportWidth() { return true; }
        public boolean getScrollableTracksViewportHeight() { return false; }
    }

    private static class SlimScrollBarUI extends BasicScrollBarUI {
        @Override protected JButton createDecreaseButton(int o) { return none(); }
        @Override protected JButton createIncreaseButton(int o) { return none(); }
        private JButton none() {
            JButton b = new JButton();
            b.setPreferredSize(new Dimension(0, 0));
            return b;
        }
        @Override protected void paintTrack(Graphics g, JComponent c, Rectangle r) { }
        @Override protected void paintThumb(Graphics g, JComponent c, Rectangle r) {
            Graphics2D g2 = smooth(g);
            g2.setColor(new Color(176, 190, 200));
            g2.fillRoundRect(r.x + 2, r.y + 2, r.width - 4, r.height - 4, 6, 6);
            g2.dispose();
        }
    }

    private static class LogoIcon implements Icon {
        public int getIconWidth() { return 42; }
        public int getIconHeight() { return 42; }
        public void paintIcon(Component c, Graphics g, int x, int y) {
            Graphics2D g2 = smooth(g);
            g2.translate(x, y);
            g2.setColor(BLUE);
            g2.fillRoundRect(0, 0, 42, 42, 13, 13);
            g2.setColor(Color.WHITE);
            g2.setStroke(new BasicStroke(2.6f, BasicStroke.CAP_ROUND, BasicStroke.JOIN_ROUND));
            g2.drawPolyline(new int[]{7, 13, 18, 24, 29, 35}, new int[]{22, 22, 11, 31, 22, 22}, 6);
            g2.dispose();
        }
    }

    /** Sidebar menu item with a small drawn icon (no image files needed). */
    private static class NavButton extends JToggleButton {
        private final int icon;

        NavButton(String text, int icon) {
            super(text);
            this.icon = icon;
            setUI(new BasicToggleButtonUI());
            setHorizontalAlignment(SwingConstants.LEFT);
            setFont(Main.font(Font.BOLD, 13));
            setContentAreaFilled(false);
            setOpaque(false);
            setFocusPainted(false);
            setRolloverEnabled(true);
            setBorder(new EmptyBorder(12, 48, 12, 8));
            setCursor(Cursor.getPredefinedCursor(Cursor.HAND_CURSOR));
        }

        @Override protected void paintComponent(Graphics g) {
            Graphics2D g2 = smooth(g);
            boolean on = isSelected();
            if (on || getModel().isRollover() || isFocusOwner()) {
                g2.setColor(new Color(255, 255, 255, on ? 28 : 14));
                g2.fillRoundRect(0, 0, getWidth(), getHeight(), 12, 12);
            }
            if (on) {
                g2.setColor(GREEN);
                g2.fillRoundRect(0, 9, 4, getHeight() - 18, 4, 4);
            }
            setForeground(on ? Color.WHITE : new Color(176, 200, 212));
            g2.setColor(on ? GREEN : new Color(143, 179, 196));
            g2.setStroke(new BasicStroke(1.7f, BasicStroke.CAP_ROUND, BasicStroke.JOIN_ROUND));
            g2.translate(18, getHeight() / 2 - 9);
            drawIcon(g2);
            g2.dispose();
            super.paintComponent(g);
        }

        private void drawIcon(Graphics2D g) {
            switch (icon) {
                case 0: // person
                    g.drawOval(5, 1, 8, 8);
                    g.drawArc(2, 11, 14, 13, 0, 180);
                    break;
                case 1: // pulse
                    g.drawPolyline(new int[]{0, 4, 7, 11, 14, 18}, new int[]{9, 9, 2, 16, 9, 9}, 6);
                    break;
                case 2: // search
                    g.drawOval(1, 1, 11, 11);
                    g.drawLine(11, 11, 17, 17);
                    break;
                case 3: // document
                    g.drawRoundRect(3, 1, 12, 16, 3, 3);
                    g.drawLine(6, 6, 12, 6);
                    g.drawLine(6, 10, 12, 10);
                    break;
                case 4: // capsule
                    g.rotate(-Math.PI / 4, 9, 9);
                    g.drawRoundRect(0, 5, 18, 8, 8, 8);
                    g.drawLine(9, 5, 9, 13);
                    break;
                case 5: // calendar
                    g.drawRoundRect(1, 3, 16, 14, 3, 3);
                    g.drawLine(1, 8, 17, 8);
                    g.drawLine(5, 1, 5, 4);
                    g.drawLine(13, 1, 13, 4);
                    break;
                case 6: // history clock
                    g.drawOval(1, 1, 16, 16);
                    g.drawPolyline(new int[]{9, 9, 13}, new int[]{5, 9, 11}, 3);
                    break;
                default: // bar chart
                    g.drawLine(2, 16, 2, 10);
                    g.drawLine(9, 16, 9, 2);
                    g.drawLine(16, 16, 16, 7);
            }
        }
    }

    private static Color scoreColor(double fraction) {
        return fraction >= 0.8 ? new Color(27, 150, 110)
            : fraction >= 0.6 ? new Color(214, 143, 24) : new Color(205, 82, 72);
    }

    /** Circular gauge for the total score. A negative value means "no report yet". */
    private static class ScoreRing extends JComponent {
        private int score = -1;

        ScoreRing() { setPreferredSize(new Dimension(170, 170)); }

        void setScore(int value) {
            score = value;
            repaint();
        }

        @Override protected void paintComponent(Graphics g) {
            Graphics2D g2 = smooth(g);
            int size = Math.min(getWidth(), getHeight()) - 20;
            int x = (getWidth() - size) / 2, y = (getHeight() - size) / 2;
            g2.setStroke(new BasicStroke(14, BasicStroke.CAP_ROUND, BasicStroke.JOIN_ROUND));
            g2.setColor(new Color(232, 238, 242));
            g2.drawOval(x, y, size, size);
            if (score > 0) {
                g2.setColor(scoreColor(score / 100.0));
                g2.draw(new Arc2D.Double(x, y, size, size, 90, -3.6 * score, Arc2D.OPEN));
            }
            String big = score < 0 ? "--" : String.valueOf(score);
            g2.setColor(NAVY);
            g2.setFont(Main.font(Font.BOLD, 40));
            g2.drawString(big, (getWidth() - g2.getFontMetrics().stringWidth(big)) / 2, getHeight() / 2 + 8);
            g2.setColor(MUTED);
            g2.setFont(Main.font(Font.PLAIN, 12));
            String small = "out of 100";
            g2.drawString(small, (getWidth() - g2.getFontMetrics().stringWidth(small)) / 2, getHeight() / 2 + 30);
            g2.dispose();
        }
    }

    /** One habit's score out of 20. */
    private static class ScoreBar extends JComponent {
        private final String name;
        private int score = -1;

        ScoreBar(String name) {
            this.name = name;
            setPreferredSize(new Dimension(300, 32));
        }

        void setScore(int value) {
            score = value;
            repaint();
        }

        @Override protected void paintComponent(Graphics g) {
            Graphics2D g2 = smooth(g);
            int w = getWidth();
            g2.setFont(Main.font(Font.BOLD, 12));
            g2.setColor(TEXT);
            g2.drawString(name, 0, 14);
            String value = score < 0 ? "-- / 20" : score + " / 20";
            g2.setColor(MUTED);
            g2.drawString(value, w - g2.getFontMetrics().stringWidth(value), 14);
            g2.setColor(new Color(232, 238, 242));
            g2.fillRoundRect(0, 20, w, 8, 8, 8);
            if (score > 0) {
                g2.setColor(scoreColor(score / 20.0));
                g2.fillRoundRect(0, 20, w * score / 20, 8, 8, 8);
            }
            g2.dispose();
        }
    }

    private void showScores(int total, int... parts) {
        scoreRing.setScore(total);
        for (int i = 0; i < scoreBars.length; i++)
            scoreBars[i].setScore(i < parts.length ? parts[i] : -1);
    }

    // ---------- Pages ----------
    private JPanel profilePage() {
        JPanel p = page("Personal Health Profile", "Tell us about yourself. Suitable for every age and occupation.");
        JPanel f = formPanel();
        GridBagConstraints g = constraints();

        JTextField name = new JTextField(profile.getProperty("name", ""), 25);
        JTextField age = new JTextField(profile.getProperty("age", ""), 25);
        JTextField gender = new JTextField(profile.getProperty("gender", ""), 25);
        JTextField occupation = new JTextField(profile.getProperty("occupation", ""), 25);
        JTextField height = new JTextField(profile.getProperty("height", ""), 25);
        JTextField weight = new JTextField(profile.getProperty("weight", ""), 25);
        JTextField blood = new JTextField(profile.getProperty("blood", ""), 25);
        JTextField phone = new JTextField(profile.getProperty("phone", ""), 25);
        JTextArea conditions = new JTextArea(profile.getProperty("conditions", ""), 3, 25);

        int r = 0;
        field(f,g,r++,"Full name",name);
        field(f,g,r++,"Age",age);
        field(f,g,r++,"Gender",gender);
        field(f,g,r++,"Occupation",occupation);
        field(f,g,r++,"Height (cm)",height);
        field(f,g,r++,"Weight (kg)",weight);
        field(f,g,r++,"Blood group",blood);
        field(f,g,r++,"Phone",phone);
        place(f, g, 0, (r + 1) / 2, 2, "Diseases / allergies", textBox(conditions));

        JButton save = button("Save My Profile");
        save.addActionListener(e -> {
            try {
                if (name.getText().trim().isEmpty()) throw new Exception("Please enter your name.");
                if (!age.getText().trim().isEmpty() && Integer.parseInt(age.getText().trim()) < 0)
                    throw new Exception("Please enter a valid age.");
                profile.setProperty("name", name.getText().trim());
                profile.setProperty("age", age.getText().trim());
                profile.setProperty("gender", gender.getText().trim());
                profile.setProperty("occupation", occupation.getText().trim());
                profile.setProperty("height", height.getText().trim());
                profile.setProperty("weight", weight.getText().trim());
                profile.setProperty("blood", blood.getText().trim());
                profile.setProperty("phone", phone.getText().trim());
                profile.setProperty("conditions", conditions.getText().trim());
                saveProfile();
                JOptionPane.showMessageDialog(this, "Your profile has been saved permanently.");
            } catch (Exception ex) { showError(ex); }
        });

        p.add(formScroll(f, save), BorderLayout.CENTER);
        return p;
    }

    private JPanel lifestylePage() {
        JPanel p = page("Daily Lifestyle & 24-Hour Activity Tracker", "Record today's habits to build your lifestyle score.");
        JPanel f = formPanel();
        GridBagConstraints g = constraints();

        JTextField water = new JTextField("8");
        JTextField sleep = new JTextField("8");
        JTextField studyWork = new JTextField("6");
        JTextField exercise = new JTextField("30");
        JTextField screen = new JTextField("3");
        JTextField food = new JTextField("3");
        JTextField activity = new JTextField();
        JTextField hours = new JTextField();

        int r = 0;
        field(f,g,r++,"Water consumed (glasses)",water);
        field(f,g,r++,"Sleep (hours)",sleep);
        field(f,g,r++,"Study / productive work (hours)",studyWork);
        field(f,g,r++,"Exercise (minutes)",exercise);
        field(f,g,r++,"Screen time (hours)",screen);
        field(f,g,r++,"Meals today",food);
        field(f,g,r++,"Other activity name",activity);
        field(f,g,r++,"Other activity hours",hours);

        JButton save = button("Save Today's Lifestyle");
        save.addActionListener(e -> {
            try {
                double w = Double.parseDouble(water.getText());
                double s = Double.parseDouble(sleep.getText());
                double productive = Double.parseDouble(studyWork.getText());
                int ex = Integer.parseInt(exercise.getText());
                double sc = Double.parseDouble(screen.getText());
                int meals = Integer.parseInt(food.getText());
                if (w < 0 || s < 0 || productive < 0 || ex < 0 || sc < 0 || meals < 0)
                    throw new Exception("Values cannot be negative.");
                String line = LocalDate.now() + "|" + w + "|" + s + "|" + productive + "|" + ex + "|" + sc + "|" + meals;
                append(DAILY_FILE, line);
                if (!activity.getText().trim().isEmpty()) {
                    double h = Double.parseDouble(hours.getText());
                    append(ACTIVITY_FILE, LocalDate.now() + "|" + activity.getText().trim() + "|" + h);
                }
                JOptionPane.showMessageDialog(this, "Today's lifestyle information saved.");
            } catch (Exception ex) { showError(ex); }
        });

        p.add(formScroll(f, save), BorderLayout.CENTER);
        return p;
    }

    private JPanel doctorsPage() {
        JPanel p = page("Find Specialist Doctors — Bangladesh", "Search by district, specialty and disease.");
        JComboBox<String> district = new JComboBox<>(DISTRICTS);
        JComboBox<String> specialty = new JComboBox<>(SPECIALTIES);
        JTextField keyword = new JTextField();
        style(district);
        style(specialty);

        JPanel top = formPanel();
        GridBagConstraints g = constraints();
        field(top, g, 0, "District / City", district);
        field(top, g, 1, "Specialty", specialty);
        place(top, g, 0, 1, 2, "Disease / Keyword", keyword);
        JButton search = button("Search Current Doctors Online");

        JTextArea info = new JTextArea();
        info.setEditable(false);
        info.setLineWrap(true);
        info.setWrapStyleWord(true);
        info.setFont(font(Font.PLAIN, 14));
        info.setForeground(MUTED);
        info.setOpaque(false);
        info.setText("Select a district and specialist, then click Search.\n\n"
            + "Life Care will open current online search results for doctors in Bangladesh. "
            + "Doctor names, chamber details and visiting hours can change. Please confirm details "
            + "with the hospital or chamber before visiting.\n\n"
            + "This version does not contain a fabricated doctor list. It needs an online directory "
            + "or official API to show verified live results directly inside the application.");
        search.addActionListener(e -> {
            try {
                String query = specialty.getSelectedItem() + " " + keyword.getText().trim()
                    + " doctor " + district.getSelectedItem() + " Bangladesh";
                String url = "https://www.google.com/search?q=" +
                    URLEncoder.encode(query, StandardCharsets.UTF_8);
                Desktop.getDesktop().browse(URI.create(url));
            } catch (Exception ex) { showError(ex); }
        });

        JPanel infoCard = card(new BorderLayout());
        infoCard.add(info, BorderLayout.CENTER);

        JPanel footer = new JPanel(new FlowLayout(FlowLayout.RIGHT, 0, 0));
        footer.setOpaque(false);
        footer.add(search);
        JPanel searchCard = card(new BorderLayout(0, 8));
        searchCard.add(top, BorderLayout.CENTER);
        searchCard.add(footer, BorderLayout.SOUTH);

        JPanel column = new JPanel(new BorderLayout(0, 16));
        column.setOpaque(false);
        column.add(searchCard, BorderLayout.NORTH);
        column.add(infoCard, BorderLayout.CENTER);
        WidthPanel holder = new WidthPanel();
        holder.add(column, BorderLayout.NORTH);
        p.add(scroll(holder), BorderLayout.CENTER);
        return p;
    }

    private JPanel prescriptionsPage() {
        JPanel p = page("Digital Prescription Storage", "Keep your prescription photos and PDFs in one place.");
        JPanel f = formPanel();
        GridBagConstraints g = constraints();

        JTextField doctor = new JTextField();
        JTextField hospital = new JTextField();
        JTextField date = new JTextField(LocalDate.now().toString());
        JTextField reason = new JTextField();
        JTextField selectedFile = new JTextField();
        selectedFile.setEditable(false);
        JTextArea notes = new JTextArea(4, 25);
        final Path[] selected = {null};

        int r = 0;
        field(f,g,r++,"Doctor name",doctor);
        field(f,g,r++,"Hospital / Chamber",hospital);
        field(f,g,r++,"Visit date (YYYY-MM-DD)",date);
        field(f,g,r++,"Disease / reason",reason);

        JButton browse = secondaryButton("Choose Prescription Image / PDF");
        browse.addActionListener(e -> {
            JFileChooser chooser = new JFileChooser();
            chooser.setFileFilter(new javax.swing.filechooser.FileNameExtensionFilter(
                "Prescription files (Images/PDF)", "png", "jpg", "jpeg", "pdf", "bmp"));
            if (chooser.showOpenDialog(this) == JFileChooser.APPROVE_OPTION) {
                selected[0] = chooser.getSelectedFile().toPath();
                selectedFile.setText(selected[0].toString());
            }
        });
        JPanel chooserRow = new JPanel(new BorderLayout(10, 0));
        chooserRow.setOpaque(false);
        style(selectedFile);
        chooserRow.add(selectedFile, BorderLayout.CENTER);
        chooserRow.add(browse, BorderLayout.EAST);
        place(f, g, 0, 2, 2, "Prescription file", chooserRow);
        place(f, g, 0, 3, 2, "Notes", textBox(notes));

        JButton save = button("Save Prescription");
        save.addActionListener(e -> {
            try {
                if (selected[0] == null) throw new Exception("Please choose a prescription file.");
                LocalDate.parse(date.getText().trim());
                String safeName = System.currentTimeMillis() + "_" + selected[0].getFileName().toString().replaceAll("[^a-zA-Z0-9._-]", "_");
                Path destination = DOC_DIR.resolve(safeName);
                Files.copy(selected[0], destination, StandardCopyOption.REPLACE_EXISTING);
                append(RECORD_FILE, "PRESCRIPTION|" + LocalDate.now() + "|" + doctor.getText() + "|" +
                    hospital.getText() + "|" + reason.getText() + "|" + destination);
                append(RECORD_FILE, "NOTE|" + LocalDate.now() + "|" + notes.getText().replace("\n", " "));
                JOptionPane.showMessageDialog(this, "Prescription saved in your LifeCare folder.");
            } catch (Exception ex) { showError(ex); }
        });

        p.add(formScroll(f, save), BorderLayout.CENTER);

        JTextArea note = new JTextArea("Upload a photo, scan or PDF of your prescription. This version stores the file; it does not read handwritten prescriptions automatically. Enter medicine instructions exactly as prescribed and confirm unclear details with your doctor or pharmacist.");
        note.setLineWrap(true);
        note.setWrapStyleWord(true);
        note.setEditable(false);
        note.setBackground(SOFT);
        note.setForeground(TEXT);
        note.setFont(font(Font.PLAIN, 12));
        note.setBorder(BorderFactory.createCompoundBorder(
            BorderFactory.createMatteBorder(0, 4, 0, 0, BLUE), new EmptyBorder(10, 14, 10, 14)));
        p.add(note, BorderLayout.SOUTH);
        return p;
    }

    private JPanel medicinesPage() {
        JPanel p = page("Medicine Schedule & Reminders", "Add each medicine once. Reminders appear while Life Care is open.");
        JPanel f = formPanel();
        GridBagConstraints g = constraints();

        JTextField medicine = new JTextField();
        JTextField dosage = new JTextField();
        JTextField instruction = new JTextField();
        JTextField times = new JTextField("08:00,14:00,20:00");
        JTextField start = new JTextField(LocalDate.now().toString());
        JTextField end = new JTextField();

        int r = 0;
        field(f,g,r++,"Medicine name",medicine);
        field(f,g,r++,"Dosage",dosage);
        field(f,g,r++,"Instructions",instruction);
        field(f,g,r++,"Times (HH:mm, comma separated)",times);
        field(f,g,r++,"Start date (YYYY-MM-DD)",start);
        field(f,g,r++,"End date (optional)",end);

        JButton save = button("Save Medicine & Activate Reminder");
        save.addActionListener(e -> {
            try {
                if (medicine.getText().trim().isEmpty()) throw new Exception("Enter the medicine name.");
                for (String t : times.getText().split(",")) LocalTime.parse(t.trim());
                LocalDate.parse(start.getText().trim());
                if (!end.getText().trim().isEmpty()) LocalDate.parse(end.getText().trim());
                append(MEDICINE_FILE, medicine.getText().trim() + "|" + dosage.getText().trim() + "|" +
                    instruction.getText().trim() + "|" + times.getText().trim() + "|" +
                    start.getText().trim() + "|" + end.getText().trim());
                JOptionPane.showMessageDialog(this, "Medicine schedule saved. Keep Life Care open for reminders.");
            } catch (Exception ex) { showError(ex); }
        });

        p.add(formScroll(f, save), BorderLayout.CENTER);
        return p;
    }

    private JPanel appointmentsPage() {
        JPanel p = page("Doctor Appointment & Follow-up Reminders", "Never miss a visit or a follow-up.");
        JPanel f = formPanel();
        GridBagConstraints g = constraints();

        JTextField doctor = new JTextField();
        JTextField hospital = new JTextField();
        JTextField date = new JTextField(LocalDate.now().plusDays(7).toString());
        JTextField time = new JTextField("10:00");
        JTextField follow = new JTextField();
        JTextField notes = new JTextField();

        int r = 0;
        field(f,g,r++,"Doctor name",doctor);
        field(f,g,r++,"Hospital / Chamber",hospital);
        field(f,g,r++,"Appointment date (YYYY-MM-DD)",date);
        field(f,g,r++,"Appointment time (HH:mm)",time);
        field(f,g,r++,"Follow-up date (optional)",follow);
        field(f,g,r++,"Notes",notes);

        JButton save = button("Save Appointment");
        save.addActionListener(e -> {
            try {
                LocalDate.parse(date.getText().trim());
                LocalTime.parse(time.getText().trim());
                if (!follow.getText().trim().isEmpty()) LocalDate.parse(follow.getText().trim());
                append(APPOINTMENT_FILE, doctor.getText().trim() + "|" + hospital.getText().trim() + "|" +
                    date.getText().trim() + "|" + time.getText().trim() + "|" +
                    follow.getText().trim() + "|" + notes.getText().trim());
                JOptionPane.showMessageDialog(this, "Appointment and follow-up saved.");
            } catch (Exception ex) { showError(ex); }
        });

        p.add(formScroll(f, save), BorderLayout.CENTER);
        return p;
    }

    private JPanel recordsPage() {
        JPanel p = page("My Medical History", "Your saved prescriptions and notes.");
        JTextArea history = new JTextArea();
        history.setEditable(false);
        history.setFont(font(Font.PLAIN, 14));
        history.setForeground(TEXT);
        history.setLineWrap(true);
        history.setWrapStyleWord(true);
        JButton refresh = button("Refresh Medical History");
        refresh.addActionListener(e -> history.setText(readFile(RECORD_FILE)));
        JPanel actions = new JPanel(new FlowLayout(FlowLayout.RIGHT, 0, 0));
        actions.setOpaque(false);
        actions.add(refresh);
        JScrollPane pane = scroll(history);
        pane.setHorizontalScrollBarPolicy(ScrollPaneConstants.HORIZONTAL_SCROLLBAR_NEVER);
        JPanel box = card(new BorderLayout(0, 12));
        box.add(pane, BorderLayout.CENTER);
        box.add(actions, BorderLayout.SOUTH);
        p.add(box, BorderLayout.CENTER);
        refresh.doClick(0);
        return p;
    }

    private JPanel reportsPage() {
        JPanel p = page("Daily / Weekly / Monthly Lifestyle Score", "Choose a period to see how your habits are going.");
        reportArea.setEditable(false);
        reportArea.setFont(new Font(MONO_NAME, Font.PLAIN, 13));
        reportArea.setForeground(TEXT);
        reportArea.setLineWrap(true);
        reportArea.setWrapStyleWord(true);
        JButton daily = button("Today's Report");
        JButton weekly = secondaryButton("Weekly Report");
        JButton monthly = secondaryButton("Monthly Report");

        daily.addActionListener(e -> generateReport(1));
        weekly.addActionListener(e -> generateReport(7));
        monthly.addActionListener(e -> generateReport(30));

        JPanel actions = new JPanel(new FlowLayout(FlowLayout.LEFT, 0, 0));
        actions.setOpaque(false);
        actions.add(daily);
        actions.add(Box.createHorizontalStrut(10));
        actions.add(weekly);
        actions.add(Box.createHorizontalStrut(10));
        actions.add(monthly);

        JPanel bars = new JPanel(new GridLayout(0, 1, 0, 8));
        bars.setOpaque(false);
        for (ScoreBar bar : scoreBars) bars.add(bar);
        JPanel summary = card(new BorderLayout(28, 0));
        summary.add(scoreRing, BorderLayout.WEST);
        summary.add(bars, BorderLayout.CENTER);

        JPanel details = card(new BorderLayout());
        details.add(reportArea, BorderLayout.CENTER);

        JPanel column = new JPanel(new BorderLayout(0, 16));
        column.setOpaque(false);
        column.add(actions, BorderLayout.NORTH);
        column.add(summary, BorderLayout.CENTER);
        column.add(details, BorderLayout.SOUTH);
        WidthPanel holder = new WidthPanel();
        holder.add(column, BorderLayout.NORTH);
        p.add(scroll(holder), BorderLayout.CENTER);
        return p;
    }

    private void generateReport(int days) {
        try {
            LocalDate from = LocalDate.now().minusDays(days - 1);
            List<String> lines = Arrays.asList(readFile(DAILY_FILE).split("\\R"));
            double water = 0, sleep = 0, productive = 0, exercise = 0, screen = 0;
            int count = 0;
            for (String line : lines) {
                String[] a = line.split("\\|", -1);
                if (a.length < 7) continue;
                LocalDate date = LocalDate.parse(a[0]);
                if (date.isBefore(from) || date.isAfter(LocalDate.now())) continue;
                water += Double.parseDouble(a[1]);
                sleep += Double.parseDouble(a[2]);
                productive += Double.parseDouble(a[3]);
                exercise += Double.parseDouble(a[4]);
                screen += Double.parseDouble(a[5]);
                count++;
            }
            if (count == 0) {
                showScores(-1);
                reportArea.setText("No lifestyle records found for this period.\nPlease save your daily lifestyle information first.");
                return;
            }

            double avgWater = water / count;
            double avgSleep = sleep / count;
            double avgProductive = productive / count;
            double avgExercise = exercise / count;
            double avgScreen = screen / count;

            int waterScore = (int)Math.round(Math.min(1, avgWater / 8.0) * 20);
            int sleepScore = (int)Math.round(Math.max(0, 1 - Math.abs(avgSleep - 8) / 8) * 20);
            int productiveScore = (int)Math.round(Math.min(1, avgProductive / 6.0) * 20);
            int exerciseScore = (int)Math.round(Math.min(1, avgExercise / 30.0) * 20);
            int screenScore = (int)Math.round(Math.max(0, 1 - avgScreen / 12.0) * 20);
            int total = waterScore + sleepScore + productiveScore + exerciseScore + screenScore;

            showScores(total, waterScore, sleepScore, productiveScore, exerciseScore, screenScore);

            String ageText = profile.getProperty("age", "");
            String ageGroup = "Not provided";
            if (!ageText.isEmpty()) {
                int age = Integer.parseInt(ageText);
                ageGroup = age < 13 ? "Child" : age < 20 ? "Teenager" :
                    age < 40 ? "Adult" : age < 60 ? "Middle-aged adult" : "Older adult";
            }

            reportArea.setText("LIFE CARE - " + (days == 1 ? "DAILY" : days == 7 ? "WEEKLY" : "MONTHLY") + " REPORT\n" +
                "Name: " + profile.getProperty("name", "Not saved") + "\n" +
                "Age group: " + ageGroup + "\n" +
                "Period: " + from + " to " + LocalDate.now() + "\n" +
                "Days recorded: " + count + "\n\n" +
                String.format(Locale.US, "Average water: %.1f glasses       Score: %d/20%n", avgWater, waterScore) +
                String.format(Locale.US, "Average sleep: %.1f hours         Score: %d/20%n", avgSleep, sleepScore) +
                String.format(Locale.US, "Productive work: %.1f hours      Score: %d/20%n", avgProductive, productiveScore) +
                String.format(Locale.US, "Exercise: %.1f minutes            Score: %d/20%n", avgExercise, exerciseScore) +
                String.format(Locale.US, "Screen time: %.1f hours           Score: %d/20%n", avgScreen, screenScore) +
                "\nTOTAL LIFESTYLE SCORE: " + total + "/100\n\n" +
                (total >= 90 ? "Excellent habit-tracking progress." :
                 total >= 80 ? "Very good progress. Keep building consistency." :
                 total >= 60 ? "Good start. Choose one habit to improve." :
                 "Consider small, realistic changes to your daily routine.") +
                "\n\nThis is a general habit score, not a medical diagnosis or health rating. " +
                "Water, sleep and activity needs vary by age, health, climate and personal circumstances. " +
                "Use advice from a qualified health professional for medical decisions.");
            reportArea.setCaretPosition(0);
        } catch (Exception ex) { showError(ex); }
    }

    private void startReminderChecker() {
        javax.swing.Timer timer = new javax.swing.Timer(30000, e -> checkReminders());
        timer.start();
        checkReminders();
    }

    private void checkReminders() {
        LocalDate today = LocalDate.now();
        LocalTime now = LocalTime.now();
        String currentMinute = now.format(DateTimeFormatter.ofPattern("HH:mm"));

        for (String line : readFile(MEDICINE_FILE).split("\\R")) {
            String[] a = line.split("\\|", -1);
            if (a.length < 6) continue;
            try {
                LocalDate start = LocalDate.parse(a[4]);
                LocalDate end = a[5].isEmpty() ? LocalDate.MAX : LocalDate.parse(a[5]);
                if (today.isBefore(start) || today.isAfter(end)) continue;
                for (String time : a[3].split(",")) {
                    String t = time.trim();
                    if (t.equals(currentMinute)) {
                        String key = "MED|" + today + "|" + t + "|" + a[0];
                        if (shownReminders.add(key)) {
                            JOptionPane.showMessageDialog(this, "Medicine reminder\n" + a[0] +
                                "\n" + a[1] + "\n" + a[2] + "\n\nFollow your clinician's instructions.",
                                "Life Care Reminder", JOptionPane.INFORMATION_MESSAGE);
                        }
                    }
                }
            } catch (Exception ignored) { }
        }

        for (String line : readFile(APPOINTMENT_FILE).split("\\R")) {
            String[] a = line.split("\\|", -1);
            if (a.length < 6) continue;
            try {
                LocalDate appointmentDate = LocalDate.parse(a[2]);
                LocalTime appointmentTime = LocalTime.parse(a[3]);
                LocalDate followDate = a[4].isEmpty() ? null : LocalDate.parse(a[4]);
                if (appointmentDate.equals(today) && !now.isBefore(appointmentTime.minusMinutes(30))) {
                    String key = "APPT|" + today + "|" + a[0] + "|" + a[3];
                    if (shownReminders.add(key)) {
                        JOptionPane.showMessageDialog(this, "Doctor appointment reminder\n" +
                            a[0] + "\n" + a[1] + "\nToday at " + a[3],
                            "Life Care Reminder", JOptionPane.INFORMATION_MESSAGE);
                    }
                }
                if (followDate != null && followDate.equals(today)) {
                    String key = "FOLLOW|" + today + "|" + a[0];
                    if (shownReminders.add(key)) {
                        JOptionPane.showMessageDialog(this, "Doctor follow-up is due today:\n" +
                            a[0] + "\n" + a[1], "Life Care Reminder", JOptionPane.INFORMATION_MESSAGE);
                    }
                }
            } catch (Exception ignored) { }
        }
    }

    private void saveProfile() throws IOException {
        database.saveProfile(profile);
    }

    private void append(Path file, String line) throws IOException {
        database.append(file.getFileName().toString(), line.replace("\n", " ").replace("\r", " "));
    }

    private String readFile(Path file) {
        try {
            return database.readAll(file.getFileName().toString());
        } catch (Exception ex) {
            return "";
        }
    }

    private void showError(Exception ex) {
        String message = ex.getMessage() == null ? "Please check your information." : ex.getMessage();
        JOptionPane.showMessageDialog(this, message, "Life Care", JOptionPane.ERROR_MESSAGE);
    }

    public static void main(String[] args) {
        SwingUtilities.invokeLater(() -> {
            try {
                UIManager.setLookAndFeel(UIManager.getSystemLookAndFeelClassName());
            } catch (Exception ignored) { }
            new Main().setVisible(true);
        });
    }
}