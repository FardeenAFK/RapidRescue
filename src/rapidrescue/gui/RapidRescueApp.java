/*
 * RapidRescue - Ambulance Dispatch & Emergency Response Management System
 * BIC2214 Data Structures & Algorithms - Java Group Project
 * Course Lecturer: Prof. Dr. Syed Akhter Hossain
 *
 * Team:
 *   Md Fardeen Islam - 1702600414
 *   MD Zahirul Islam - 1702600421
 *   Km TARIFUL ISLAM SHOCCHO - 1702500411
 *
 * Written by: Md Fardeen Islam (1702600414) - window, Queue and Fleet views, guided demo
 *             MD Zahirul Islam (1702600421) - History and search view
 *             Km TARIFUL ISLAM SHOCCHO (1702500411) - call form and Statistics view
 */
package rapidrescue.gui;

import java.awt.BasicStroke;
import java.awt.BorderLayout;
import java.awt.CardLayout;
import java.awt.Color;
import java.awt.Component;
import java.awt.Container;
import java.awt.Dimension;
import java.awt.FlowLayout;
import java.awt.Font;
import java.awt.Graphics;
import java.awt.Graphics2D;
import java.awt.GridBagConstraints;
import java.awt.GridBagLayout;
import java.awt.GridLayout;
import java.awt.Insets;

import javax.swing.BorderFactory;
import javax.swing.Box;
import javax.swing.BoxLayout;
import javax.swing.JComponent;
import javax.swing.JFrame;
import javax.swing.JLabel;
import javax.swing.JMenuItem;
import javax.swing.JOptionPane;
import javax.swing.JPanel;
import javax.swing.JPopupMenu;
import javax.swing.JScrollPane;
import javax.swing.JTable;
import javax.swing.JTextArea;
import javax.swing.SwingConstants;
import javax.swing.SwingUtilities;
import javax.swing.Timer;
import javax.swing.UIManager;
import javax.swing.border.EmptyBorder;
import javax.swing.table.DefaultTableCellRenderer;
import javax.swing.table.DefaultTableModel;
import javax.swing.table.JTableHeader;

import rapidrescue.gui.Ui.Btn;
import rapidrescue.gui.Ui.Card;
import rapidrescue.gui.Ui.Pill;
import rapidrescue.gui.Ui.Segmented;
import rapidrescue.gui.Ui.TextBox;
import rapidrescue.model.Ambulance;
import rapidrescue.model.EmergencyCall;
import rapidrescue.service.DispatchService;

/**
 * RapidRescue window (Java Swing, no extra libraries).
 * Left: new-call form. Right: Queue, Fleet, History and Statistics views.
 * All logic is in DispatchService; this class only shows it.
 */
public class RapidRescueApp extends JFrame {

    private static final String[] TYPES = {"Cardiac arrest", "Stroke", "Road accident", "Breathing difficulty",
            "Burn", "Fall / fracture", "Pregnancy / labour", "Poisoning", "Other"};
    private static final String[] SEV_NAMES = {"", "Critical", "Serious", "Moderate", "Minor"};

    private DispatchService service = new DispatchService();

    /** Asks for the response time. Replaced in the automatic UI test so no dialog blocks it. */
    java.util.function.Function<String, String> minutesPrompt = id -> {
        int measured = Math.max(DispatchService.MIN_RESPONSE, measuredMinutes(id));
        Object answer = JOptionPane.showInputDialog(this,
                "<html><b>" + id + " has arrived.</b><br>Response time in minutes, from the call to arrival.<br>"
                        + "Measured by the system: " + measured + " min. Change it if the crew reports a different time.</html>",
                "Complete trip", JOptionPane.PLAIN_MESSAGE, null, null, String.valueOf(measured));
        return answer == null ? null : answer.toString();
    };

    /** Asks a yes/no question. Replaced in the automatic UI test. */
    java.util.function.Predicate<String> confirmer = msg -> JOptionPane.showConfirmDialog(this, msg,
            "RapidRescue", JOptionPane.OK_CANCEL_OPTION, JOptionPane.WARNING_MESSAGE) == JOptionPane.OK_OPTION;

    /** Shows a found call. Replaced in the automatic UI test. */
    java.util.function.Consumer<EmergencyCall> detailsViewer = c -> {
        JTextArea details = new JTextArea(c.details());
        details.setFont(new Font(Font.MONOSPACED, Font.PLAIN, 13));
        details.setEditable(false);
        details.setOpaque(false);
        JOptionPane.showMessageDialog(this, details, "Call " + c.getCallId(), JOptionPane.PLAIN_MESSAGE);
    };

    // form
    private final TextBox nameField = new TextBox("Full name");
    private final TextBox phoneField = new TextBox("e.g. 01711000000");
    private final TextBox locationField = new TextBox("Area, road or landmark");
    private final TextBox typeField = new TextBox("Pick or type");
    private final Btn[] sevChips = new Btn[5];
    private int selectedSeverity = 0;
    private final JLabel formError = Ui.label(" ", Font.PLAIN, 12.5f, Ui.RED_TEXT);

    // header numbers
    private final JLabel kWaiting = kpiValue(), kFree = kpiValue(), kDone = kpiValue(), kAvg = kpiValue();
    private final JLabel kWaitingSub = kpiSub(), kFreeSub = kpiSub(), kDoneSub = kpiSub(), kAvgSub = kpiSub();

    // views
    private final JPanel views = new JPanel(new CardLayout());
    private Segmented tabs;

    // queue view
    private final Card nextCard = new Card(new BorderLayout(16, 0), Ui.FILL, null, 14, false);
    private final JLabel nextKicker = Ui.label("NEXT TO DISPATCH", Font.BOLD, 11f, Ui.MUTED);
    private final JLabel nextTitle = Ui.label(" ", Font.BOLD, 19f, Ui.TEXT);
    private final JLabel nextSub = Ui.label(" ", Font.PLAIN, 13f, Ui.MUTED);
    private final Pill nextPill = new Pill("Critical", Color.WHITE, Ui.SEV[1][2], Ui.SEV[1][0]);
    private final Btn dispatchBtn = new Btn("Dispatch next call", Btn.Kind.DANGER);
    private final Btn registerBtn = new Btn("Register call", Btn.Kind.FILLED);
    private DemoPlayer demo;
    private JComponent formCard, kpiRow;
    private final DefaultTableModel queueModel = model("#", "Call", "Severity", "Emergency", "Location", "Caller", "Phone", "Waiting");
    private final JPanel queueCards = new JPanel(new CardLayout());

    // fleet view
    private final JPanel fleetGrid = new JPanel(new GridLayout(0, 3, 14, 14));

    // history view
    private final DefaultTableModel historyModel = model("Call", "Severity", "Emergency", "Location", "Ambulance", "Response");
    private final JPanel historyCards = new JPanel(new CardLayout());
    private final TextBox searchField = new TextBox("Call ID, e.g. C103");
    private final JLabel historyNote = Ui.label(" ", Font.PLAIN, 12f, Ui.FAINT);
    private boolean sortedView = false;
    private Segmented orderToggle;

    // statistics view
    private final JPanel statsPanel = new JPanel(new GridLayout(1, 2, 16, 0));

    // footer
    private final Ui.Dot statusDot = new Ui.Dot(Ui.FAINT);
    private final JLabel status = Ui.label("Ready.", Font.PLAIN, 13f, Ui.MUTED);
    private Timer statusTimer;

    public static void launch() { launch(false); }

    /** Opens the window; with demo = true the guided demo starts by itself. */
    public static void launch(boolean demo) {
        System.setProperty("awt.useSystemAAFontSettings", "on");
        SwingUtilities.invokeLater(() -> {
            try {
                UIManager.setLookAndFeel(UIManager.getSystemLookAndFeelClassName());
            } catch (Exception ignored) {
                // default look is fine
            }
            RapidRescueApp app = new RapidRescueApp();
            app.setVisible(true);
            if (demo) app.startDemo();
        });
    }

    public RapidRescueApp() {
        super("RapidRescue - Ambulance Dispatch");
        // nothing is saved to disk, so ask before closing while calls are still open
        setDefaultCloseOperation(DO_NOTHING_ON_CLOSE);
        addWindowListener(new java.awt.event.WindowAdapter() {
            @Override
            public void windowClosing(java.awt.event.WindowEvent e) {
                DispatchService.Stats st = service.getStats();
                int open = st.pending + st.onTrip;
                if (open == 0 || JOptionPane.showConfirmDialog(RapidRescueApp.this,
                        open + " call" + (open == 1 ? " is" : "s are") + " still open. Data is not saved when you close.\nClose RapidRescue anyway?",
                        "Close RapidRescue", JOptionPane.OK_CANCEL_OPTION, JOptionPane.WARNING_MESSAGE) == JOptionPane.OK_OPTION) {
                    dispose();
                    System.exit(0);
                }
            }
        });
        setMinimumSize(new Dimension(1120, 720));
        setIconImage(icon(256));
        setSize(1280, 800);
        setLocationRelativeTo(null);

        JPanel root = new JPanel(new BorderLayout());
        root.setBackground(Ui.BG);
        root.add(buildHeader(), BorderLayout.NORTH);

        JPanel body = new JPanel(new BorderLayout(0, 16));
        body.setOpaque(false);
        body.setBorder(new EmptyBorder(18, 24, 14, 24));
        body.add(buildKpis(), BorderLayout.NORTH);
        JPanel main = new JPanel(new BorderLayout(16, 0));
        main.setOpaque(false);
        main.add(buildForm(), BorderLayout.WEST);
        main.add(buildContent(), BorderLayout.CENTER);
        body.add(main, BorderLayout.CENTER);
        root.add(body, BorderLayout.CENTER);
        root.add(buildFooter(), BorderLayout.SOUTH);
        setContentPane(root);
        installShortcuts(root);
        refresh();

        // live waiting times: refresh the clock-based numbers every 20 seconds
        Timer clock = new Timer(20000, e -> { refreshQueue(); refreshFleet(); });
        clock.start();
    }

    // ================================================================ header + KPIs

    private JComponent buildHeader() {
        JPanel h = new JPanel(new BorderLayout());
        h.setBackground(Color.WHITE);
        h.setBorder(BorderFactory.createCompoundBorder(
                BorderFactory.createMatteBorder(0, 0, 1, 0, Ui.LINE), new EmptyBorder(12, 24, 12, 24)));

        JPanel left = new JPanel(new FlowLayout(FlowLayout.LEFT, 12, 0));
        left.setOpaque(false);
        left.add(new Ui.Logo(34));
        JPanel titles = new JPanel();
        titles.setOpaque(false);
        titles.setLayout(new BoxLayout(titles, BoxLayout.Y_AXIS));
        titles.add(Ui.label("RapidRescue", Font.BOLD, 17f, Ui.TEXT));
        titles.add(Ui.label("Ambulance dispatch & emergency response", Font.PLAIN, 12f, Ui.MUTED));
        left.add(titles);
        h.add(left, BorderLayout.WEST);

        JPanel right = new JPanel(new FlowLayout(FlowLayout.RIGHT, 8, 8));
        right.setOpaque(false);
        Btn demoBtn = new Btn("\u25B6  Play demo", Btn.Kind.GRAY);
        demoBtn.setBorder(new EmptyBorder(6, 14, 6, 14));
        demoBtn.setToolTipText("Walks through a whole shift by itself, with captions");
        demoBtn.addActionListener(e -> startDemo());
        Btn newSession = new Btn("New session", Btn.Kind.GRAY);
        newSession.setBorder(new EmptyBorder(6, 14, 6, 14));
        newSession.setToolTipText("Clear everything and start a new shift");
        newSession.addActionListener(e -> onNewSession());
        right.add(demoBtn);
        right.add(newSession);
        right.add(Box.createHorizontalStrut(10));
        right.add(new Ui.Dot(Ui.GREEN));
        right.add(Ui.label("Dispatch desk online  \u00b7  " + DispatchService.DEFAULT_FLEET_SIZE + " ambulances",
                Font.PLAIN, 13f, Ui.MUTED));
        h.add(right, BorderLayout.EAST);
        return h;
    }

    private JComponent buildKpis() {
        JPanel row = new JPanel(new GridLayout(1, 4, 16, 0));
        kpiRow = row;
        row.setOpaque(false);
        row.add(kpi("Waiting calls", kWaiting, kWaitingSub, Ui.RED_TEXT));
        row.add(kpi("Ambulances free", kFree, kFreeSub, Ui.GREEN_TEXT));
        row.add(kpi("Trips completed", kDone, kDoneSub, Ui.BLUE_TEXT));
        row.add(kpi("Average response", kAvg, kAvgSub, Ui.INDIGO_TEXT));
        return row;
    }

    /** KPI card in the style of Apple Health: coloured title, large number, grey note. */
    private static JComponent kpi(String title, JLabel value, JLabel sub, Color accent) {
        Card c = new Card(new BorderLayout());
        c.setBorder(new EmptyBorder(12, 18, 14, 16));
        JPanel col = new JPanel();
        col.setOpaque(false);
        col.setLayout(new BoxLayout(col, BoxLayout.Y_AXIS));
        JPanel titleRow = new JPanel(new FlowLayout(FlowLayout.LEFT, 6, 0));
        titleRow.setOpaque(false);
        titleRow.setAlignmentX(Component.LEFT_ALIGNMENT);
        titleRow.add(new Ui.Dot(accent));
        titleRow.add(Ui.label(title, Font.BOLD, 13f, accent));
        titleRow.setBorder(new EmptyBorder(0, -6, 0, 0));
        value.setAlignmentX(Component.LEFT_ALIGNMENT);
        sub.setAlignmentX(Component.LEFT_ALIGNMENT);
        col.add(titleRow);
        col.add(Box.createVerticalStrut(4));
        col.add(value);
        col.add(sub);
        c.add(col, BorderLayout.CENTER);
        return c;
    }

    private static JLabel kpiValue() { return Ui.label("0", Font.BOLD, 26f, Ui.TEXT); }

    private static JLabel kpiSub() { return Ui.label(" ", Font.PLAIN, 12f, Ui.FAINT); }

    // ================================================================ form

    private JComponent buildForm() {
        Card form = new Card(new GridBagLayout());
        formCard = form;
        form.setBorder(new EmptyBorder(18, 20, 18, 20));

        GridBagConstraints g = new GridBagConstraints();
        g.gridx = 0;
        g.gridwidth = 2;
        g.fill = GridBagConstraints.HORIZONTAL;
        g.weightx = 1;
        g.anchor = GridBagConstraints.NORTHWEST;

        g.insets = new Insets(0, 0, 2, 0);
        form.add(Ui.label("New emergency call", Font.BOLD, 17f, Ui.TEXT), g);
        g.insets = new Insets(0, 0, 14, 0);
        form.add(Ui.label("Most severe calls are served first.", Font.PLAIN, 12f, Ui.MUTED), g);

        addField(form, g, "Caller name", nameField);
        addField(form, g, "Phone", phoneField);
        addField(form, g, "Location", locationField);

        // emergency type: text box + quick-pick menu
        JPanel typeRow = new JPanel(new BorderLayout(6, 0));
        typeRow.setOpaque(false);
        typeRow.add(typeField, BorderLayout.CENTER);
        Btn pick = new Btn("▾", Btn.Kind.GRAY);
        pick.setBorder(new EmptyBorder(6, 12, 6, 12));
        pick.setFont(Ui.font(Font.PLAIN, 18f));
        pick.setToolTipText("Choose a common emergency");
        JPopupMenu menu = new JPopupMenu();
        for (String t : TYPES) {
            JMenuItem item = new JMenuItem(t);
            item.setFont(Ui.font(Font.PLAIN, 13f));
            item.addActionListener(e -> { typeField.setText(t); typeField.requestFocusInWindow(); });
            menu.add(item);
        }
        pick.addActionListener(e -> menu.show(pick, 0, pick.getHeight() + 4));
        typeRow.add(pick, BorderLayout.EAST);
        addField(form, g, "Emergency", typeRow);

        // severity: four triage chips
        g.insets = new Insets(0, 0, 4, 0);
        form.add(Ui.label("Severity", Font.BOLD, 12.5f, Ui.TEXT), g);
        JPanel chips = new JPanel(new GridLayout(2, 2, 8, 8));
        chips.setOpaque(false);
        for (int s = 1; s <= 4; s++) {
            final int sev = s;
            Btn chip = new Btn(s + "  " + SEV_NAMES[s], Btn.Kind.GRAY);
            chip.setFont(Ui.font(Font.BOLD, 13f));
            chip.setBorder(new EmptyBorder(7, 10, 7, 10));
            chip.addActionListener(e -> selectSeverity(sev));
            sevChips[s] = chip;
            chips.add(chip);
        }
        g.insets = new Insets(0, 0, 10, 0);
        form.add(chips, g);

        g.insets = new Insets(0, 0, 8, 0);
        form.add(formError, g);

        Btn register = registerBtn;
        register.addActionListener(e -> onRegister());
        Btn clear = new Btn("Clear", Btn.Kind.GRAY);
        clear.addActionListener(e -> clearForm());
        JPanel actions = new JPanel(new BorderLayout(8, 0));
        actions.setOpaque(false);
        actions.add(register, BorderLayout.CENTER);
        actions.add(clear, BorderLayout.EAST);
        g.insets = new Insets(0, 0, 0, 0);
        form.add(actions, g);

        nameField.addActionListener(e -> onRegister());
        phoneField.addActionListener(e -> onRegister());
        locationField.addActionListener(e -> onRegister());
        typeField.addActionListener(e -> onRegister());

        g.weighty = 1;
        form.add(Box.createVerticalGlue(), g);

        JScrollPane sp = new JScrollPane(new FitPanel(form));   // scrolls only on small screens
        sp.setBorder(BorderFactory.createEmptyBorder());
        sp.setOpaque(false);
        sp.getViewport().setOpaque(false);
        sp.setHorizontalScrollBarPolicy(JScrollPane.HORIZONTAL_SCROLLBAR_NEVER);
        sp.getVerticalScrollBar().setUnitIncrement(16);
        sp.setPreferredSize(new Dimension(330, 10));
        return sp;
    }

    private void selectSeverity(int sev) {
        selectedSeverity = sev;
        for (int s = 1; s <= 4; s++) {
            if (s == sev) sevChips[s].setColors(Ui.SEV[s][1], Ui.SEV[s][1], Ui.SEV[s][0], Ui.SEV[s][2]);
            else sevChips[s].setColors(Ui.FILL, Ui.FILL_HOVER, null, Ui.TEXT);
        }
    }

    private static void addField(JPanel form, GridBagConstraints g, String label, JComponent field) {
        g.insets = new Insets(0, 0, 4, 0);
        form.add(Ui.label(label, Font.BOLD, 12.5f, Ui.TEXT), g);
        g.insets = new Insets(0, 0, 10, 0);
        form.add(field, g);
    }

    // ================================================================ content

    private JComponent buildContent() {
        Card card = new Card(new BorderLayout());
        card.setBorder(new EmptyBorder(16, 18, 16, 18));

        JPanel top = new JPanel(new BorderLayout());
        top.setOpaque(false);
        top.setBorder(new EmptyBorder(0, 0, 14, 0));
        tabs = new Segmented(new String[]{"Queue", "Fleet", "History", "Statistics"}, 0, this::showTab);
        JPanel tabWrap = new JPanel(new FlowLayout(FlowLayout.LEFT, 0, 0));
        tabWrap.setOpaque(false);
        tabWrap.add(tabs);
        top.add(tabWrap, BorderLayout.WEST);
        card.add(top, BorderLayout.NORTH);

        views.setOpaque(false);
        views.add(buildQueueView(), "0");
        views.add(buildFleetView(), "1");
        views.add(buildHistoryView(), "2");
        views.add(buildStatsView(), "3");
        card.add(views, BorderLayout.CENTER);
        return card;
    }

    /** Switches the right-hand view (0 Queue, 1 Fleet, 2 History, 3 Statistics). */
    public void showTab(int i) {
        if (tabs.getSelected() != i) tabs.select(i);
        ((CardLayout) views.getLayout()).show(views, String.valueOf(i));
        refresh();
    }

    private JComponent buildQueueView() {
        JPanel p = clearPanel(new BorderLayout(0, 14));

        nextCard.setBorder(new EmptyBorder(14, 18, 14, 16));
        JPanel text = clearPanel(null);
        text.setLayout(new BoxLayout(text, BoxLayout.Y_AXIS));
        JPanel kickerRow = clearPanel(new FlowLayout(FlowLayout.LEFT, 0, 0));
        kickerRow.add(nextKicker);
        kickerRow.add(Box.createHorizontalStrut(10));
        kickerRow.add(nextPill);
        kickerRow.setAlignmentX(Component.LEFT_ALIGNMENT);
        nextTitle.setAlignmentX(Component.LEFT_ALIGNMENT);
        nextSub.setAlignmentX(Component.LEFT_ALIGNMENT);
        text.add(kickerRow);
        text.add(Box.createVerticalStrut(4));
        text.add(nextTitle);
        text.add(nextSub);
        nextCard.add(text, BorderLayout.CENTER);
        dispatchBtn.setFont(Ui.font(Font.BOLD, 14f));
        dispatchBtn.setBorder(new EmptyBorder(11, 20, 11, 20));
        dispatchBtn.addActionListener(e -> onDispatch());
        JPanel btnWrap = clearPanel(new GridBagLayout());
        btnWrap.add(dispatchBtn);
        nextCard.add(btnWrap, BorderLayout.EAST);
        p.add(nextCard, BorderLayout.NORTH);

        JTable t = table(queueModel, 1, 2);
        int[] widths = {40, 70, 120, 160, 140, 130, 120, 90};
        for (int i = 0; i < widths.length; i++) t.getColumnModel().getColumn(i).setPreferredWidth(widths[i]);
        t.getColumnModel().getColumn(0).setMaxWidth(44);
        queueCards.setOpaque(false);
        queueCards.add(scroll(t), "table");
        Btn demo = new Btn("Load demo calls", Btn.Kind.GRAY);
        demo.addActionListener(e -> onLoadDemo());
        queueCards.add(emptyState("No calls waiting",
                "New calls appear here with the most urgent at the top.", demo), "empty");
        p.add(queueCards, BorderLayout.CENTER);
        return p;
    }

    private JComponent buildFleetView() {
        JPanel p = clearPanel(new BorderLayout(0, 12));
        p.add(Ui.label("Mark a trip complete when the crew reports back. The ambulance then takes the next waiting call.",
                Font.PLAIN, 13f, Ui.MUTED), BorderLayout.NORTH);
        fleetGrid.setOpaque(false);
        JPanel holder = clearPanel(new BorderLayout());
        holder.add(fleetGrid, BorderLayout.NORTH);
        JScrollPane sp = new JScrollPane(holder);
        sp.setBorder(BorderFactory.createEmptyBorder());
        sp.setOpaque(false);
        sp.getViewport().setOpaque(false);
        p.add(sp, BorderLayout.CENTER);
        return p;
    }

    private JComponent buildHistoryView() {
        JPanel p = clearPanel(new BorderLayout(0, 12));
        JPanel bar = clearPanel(new BorderLayout(10, 0));
        JPanel searchRow = clearPanel(new FlowLayout(FlowLayout.LEFT, 8, 0));
        searchField.setColumns(14);
        searchField.addActionListener(e -> onSearch());
        searchRow.add(searchField);
        Btn find = new Btn("Search", Btn.Kind.GRAY);
        find.addActionListener(e -> onSearch());
        searchRow.add(find);
        bar.add(searchRow, BorderLayout.WEST);
        orderToggle = new Segmented(new String[]{"Completion order", "Fastest first"}, 0, i -> {
            sortedView = i == 1;
            refresh();
            if (sortedView) toast("Sorted with Insertion Sort, fastest response first.", false);
        });
        JPanel toggleWrap = clearPanel(new FlowLayout(FlowLayout.RIGHT, 0, 0));
        toggleWrap.add(orderToggle);
        bar.add(toggleWrap, BorderLayout.EAST);
        p.add(bar, BorderLayout.NORTH);

        JTable t = table(historyModel, 0, 1);
        DefaultTableCellRenderer right = new DefaultTableCellRenderer() {
            @Override
            public Component getTableCellRendererComponent(JTable tb, Object v, boolean s, boolean f, int r, int c) {
                JLabel l = (JLabel) super.getTableCellRendererComponent(tb, v, s, false, r, c);
                l.setBorder(new EmptyBorder(0, 12, 0, 16));
                l.setFont(Ui.font(Font.BOLD, 14f));
                l.setForeground(Ui.TEXT);
                l.setHorizontalAlignment(SwingConstants.RIGHT);
                return l;
            }
        };
        t.getColumnModel().getColumn(5).setCellRenderer(right);
        historyCards.setOpaque(false);
        historyCards.add(scroll(t), "table");
        historyCards.add(emptyState("No completed trips yet",
                "Finished trips are saved here. You can then search them and sort by response time.", null), "empty");
        p.add(historyCards, BorderLayout.CENTER);
        p.add(historyNote, BorderLayout.SOUTH);
        return p;
    }

    private JComponent buildStatsView() {
        statsPanel.setOpaque(false);
        JPanel p = clearPanel(new BorderLayout());
        p.add(statsPanel, BorderLayout.NORTH);
        return p;
    }

    private JComponent buildFooter() {
        JPanel f = new JPanel(new BorderLayout());
        f.setBackground(Color.WHITE);
        f.setBorder(BorderFactory.createCompoundBorder(
                BorderFactory.createMatteBorder(1, 0, 0, 0, Ui.LINE), new EmptyBorder(9, 24, 9, 24)));
        JPanel left = clearPanel(new FlowLayout(FlowLayout.LEFT, 8, 0));
        left.add(statusDot);
        left.add(status);
        f.add(left, BorderLayout.WEST);
        String key = System.getProperty("os.name", "").toLowerCase().contains("mac") ? "\u2318" : "Ctrl+";
        f.add(Ui.label(key + "N  new call     " + key + "D  dispatch next     " + key + "F  find a call",
                Font.PLAIN, 12f, Ui.FAINT), BorderLayout.EAST);
        return f;
    }

    // ================================================================ actions

    private void onRegister() {
        try {
            EmergencyCall c = service.registerCall(nameField.getText(), phoneField.getText(),
                    locationField.getText(), typeField.getText(), selectedSeverity);
            clearForm();
            nameField.requestFocusInWindow();
            showTab(0);
            toast("Registered " + c.getCallId() + " (" + c.getSeverityName() + "). "
                    + service.getStats().pending + " waiting.", false);
        } catch (IllegalArgumentException ex) {
            String msg = ex.getMessage().startsWith("Severity") ? "Choose a severity level." : ex.getMessage();
            formError.setText("<html>" + msg + "</html>");   // inline, the typed input is kept
            focusFirstProblem(msg);
        }
    }

    private void onDispatch() {
        try {
            Ambulance a = service.dispatchNext();
            refresh();
            EmergencyCall c = a.getCurrentCall();
            toast(a.getId() + " dispatched to " + c.getCallId() + " (" + c.getEmergencyType() + ", "
                    + c.getLocation() + ").", false);
        } catch (IllegalStateException ex) {
            toast(ex.getMessage(), true);
        }
    }

    private void onComplete(String ambulanceId) {
        String input = minutesPrompt.apply(ambulanceId);
        if (input == null) return;   // cancelled
        int minutes;
        try {
            minutes = Integer.parseInt(input.trim());
        } catch (NumberFormatException ex) {
            toast("Response time must be a whole number of minutes.", true);
            return;
        }
        try {
            DispatchService.CompletionResult r = service.completeTrip(ambulanceId, minutes);
            refresh();
            String msg = r.completed.getCallId() + " completed in " + minutes + " min.";
            if (r.autoDispatched != null) {
                msg += " " + r.ambulanceId + " sent straight to waiting call " + r.autoDispatched.getCallId() + ".";
            }
            toast(msg, false);
        } catch (IllegalArgumentException | IllegalStateException ex) {
            toast(ex.getMessage(), true);
        }
    }

    private void onSearch() {
        try {
            String id = searchField.getText();
            EmergencyCall c = service.searchById(id);
            if (c == null) {
                toast("Call " + id.trim().toUpperCase() + " not found.", true);
                return;
            }
            toast("Found " + c.getCallId() + " (" + c.getStatus().toString().toLowerCase() + ").", false);
            detailsViewer.accept(c);
        } catch (IllegalArgumentException ex) {
            toast(ex.getMessage(), true);
        }
    }

    /** Clears every call and trip so a new shift can start. Asks first if calls are still open. */
    void onNewSession() {
        DispatchService.Stats st = service.getStats();
        int open = st.pending + st.onTrip;
        if (st.totalRegistered > 0 && !confirmer.test(
                (open > 0 ? open + " call" + (open == 1 ? " is" : "s are") + " still open. " : "")
                        + "Start a new session? All calls and trips will be cleared.")) {
            return;
        }
        if (demo != null) demo.stop();
        resetSession();
        toast("New session started.", false);
    }

    private void resetSession() {
        service = new DispatchService();
        sortedView = false;
        if (orderToggle != null) orderToggle.select(0);
        clearForm();
        searchField.setText("");
        showTab(0);
    }

    /** Starts the guided demo (also used by the --demo launch option). */
    void startDemo() {
        if (demo != null) demo.stop();
        demo = new DemoPlayer();
        demo.start();
    }

    private void onLoadDemo() {
        int n = service.loadDemoData();
        showTab(0);
        if (n == 0) toast("The demo calls are already loaded and still open.", true);
        else toast("Loaded " + n + " demo call" + (n == 1 ? "" : "s") + ".", false);
    }

    // ================================================================ refresh

    private void refresh() {
        DispatchService.Stats s = service.getStats();
        kWaiting.setText(String.valueOf(s.pending));
        kWaitingSub.setText(s.pendingBySeverity[1] > 0 ? s.pendingBySeverity[1] + " critical" : "in the queue");
        kWaitingSub.setForeground(s.pendingBySeverity[1] > 0 ? Ui.RED_TEXT : Ui.FAINT);
        kFree.setText(s.freeAmbulances + " / " + s.fleetSize);
        kFreeSub.setText(s.onTrip + " on a trip");
        kDone.setText(String.valueOf(s.completed));
        kDoneSub.setText("saved in history");
        kAvg.setText(s.completed == 0 ? "–" : String.format("%.1f min", s.averageResponse));
        kAvgSub.setText(s.fastest == null ? "no trips yet" : "fastest " + s.fastest.getResponseMinutes() + " min");

        refreshQueue();
        refreshFleet();
        refreshHistory();
        refreshStats(s);
    }

    private void refreshQueue() {
        EmergencyCall next = service.peekNext();
        if (next == null) {
            nextCard.setColors(Ui.GREEN_TINT, null);
            nextKicker.setText("QUEUE IS CLEAR");
            nextKicker.setForeground(Ui.GREEN_TEXT);
            nextPill.setVisible(false);
            nextTitle.setText("No calls waiting");
            nextSub.setText("Register a call on the left, or load the demo calls.");
            dispatchBtn.setVisible(false);
        } else {
            int sv = next.getSeverity();
            boolean allBusy = service.getStats().freeAmbulances == 0;
            nextCard.setColors(Ui.SEV[sv][1], null);
            nextKicker.setText(allBusy ? "WAITING FOR A FREE AMBULANCE" : "NEXT TO DISPATCH");
            nextKicker.setForeground(Ui.SEV[sv][2]);
            nextPill.setVisible(true);
            nextPill.set(next.getSeverityName(), Color.WHITE, Ui.SEV[sv][2], Ui.SEV[sv][0]);
            nextTitle.setText(next.getCallId() + "  ·  " + next.getEmergencyType());
            nextSub.setText(allBusy ? "All ambulances are on a trip. This call is sent as soon as one is free."
                    : next.getLocation() + "  ·  " + next.getCallerName() + "  ·  " + next.getPhone());
            dispatchBtn.setVisible(true);
            dispatchBtn.setEnabled(!allBusy);
        }

        queueModel.setRowCount(0);
        EmergencyCall[] calls = service.pendingInPriorityOrder();
        for (int i = 0; i < calls.length; i++) {
            EmergencyCall c = calls[i];
            queueModel.addRow(new Object[]{i + 1, c.getCallId(), sevText(c), c.getEmergencyType(),
                    c.getLocation(), c.getCallerName(), c.getPhone(), waitText(c.minutesSinceCall())});
        }
        show(queueCards, calls.length == 0 ? "empty" : "table");
    }

    private void refreshFleet() {
        fleetGrid.removeAll();
        Ambulance[] fleet = service.getFleet();
        for (int i = 0; i < fleet.length; i++) fleetGrid.add(ambulanceCard(fleet[i]));
        fleetGrid.revalidate();
        fleetGrid.repaint();
    }

    private JComponent ambulanceCard(Ambulance a) {
        boolean busy = !a.isAvailable();
        Card c = new Card(new BorderLayout(0, 10), busy ? new Color(0xF7FAFF) : Ui.INSET, busy ? new Color(0xCFE0FA) : Ui.LINE, 14, false);
        c.setBorder(new EmptyBorder(14, 16, 14, 16));

        JPanel top = clearPanel(new BorderLayout());
        top.add(Ui.label(a.getId(), Font.BOLD, 17f, Ui.TEXT), BorderLayout.WEST);
        top.add(busy ? new Pill("On trip", Ui.BLUE_TINT, Ui.BLUE_TEXT, Ui.BLUE) : new Pill("Available", Ui.GREEN_TINT, Ui.GREEN_TEXT, Ui.GREEN), BorderLayout.EAST);
        c.add(top, BorderLayout.NORTH);

        JPanel mid = clearPanel(null);
        mid.setLayout(new BoxLayout(mid, BoxLayout.Y_AXIS));
        if (busy) {
            EmergencyCall call = a.getCurrentCall();
            JLabel title = Ui.label(call.getCallId() + "  ·  " + call.getEmergencyType(), Font.BOLD, 14f, Ui.TEXT);
            title.setAlignmentX(Component.LEFT_ALIGNMENT);
            mid.add(title);
            mid.add(Box.createVerticalStrut(6));
            JPanel line = clearPanel(new FlowLayout(FlowLayout.LEFT, 0, 0));
            line.add(new Pill(call.getSeverityName(), Ui.SEV[call.getSeverity()][1], Ui.SEV[call.getSeverity()][2], Ui.SEV[call.getSeverity()][0]));
            line.add(Ui.label("   " + call.getLocation(), Font.PLAIN, 13f, Ui.MUTED));
            line.setAlignmentX(Component.LEFT_ALIGNMENT);
            mid.add(line);
        } else {
            JLabel l1 = Ui.label("Ready at station", Font.BOLD, 14f, Ui.TEXT);
            JLabel l2 = Ui.label("Takes the next dispatched call", Font.PLAIN, 13f, Ui.MUTED);
            l1.setAlignmentX(Component.LEFT_ALIGNMENT);
            l2.setAlignmentX(Component.LEFT_ALIGNMENT);
            mid.add(l1);
            mid.add(Box.createVerticalStrut(4));
            mid.add(l2);
        }
        c.add(mid, BorderLayout.CENTER);

        JPanel bottom = clearPanel(new BorderLayout());
        String tripsDone = a.getTripsCompleted() + (a.getTripsCompleted() == 1 ? " trip" : " trips") + " done";
        String info = busy ? "Out " + waitText(a.getCurrentCall().minutesSinceDispatch()).replace("just now", "< 1 min")
                + "  ·  " + tripsDone : tripsDone;
        JLabel infoLabel = Ui.label(info, Font.PLAIN, 12.5f, Ui.FAINT);
        infoLabel.setAlignmentX(Component.LEFT_ALIGNMENT);
        mid.add(Box.createVerticalStrut(8));
        mid.add(infoLabel);
        if (busy) {
            Btn done = new Btn("Complete trip", Btn.Kind.GRAY);
            done.setBorder(new EmptyBorder(7, 14, 7, 14));
            done.addActionListener(e -> onComplete(a.getId()));
            bottom.add(done, BorderLayout.CENTER);
        } else {
            bottom.add(Box.createVerticalStrut(34), BorderLayout.EAST);
        }
        c.add(bottom, BorderLayout.SOUTH);
        c.setPreferredSize(new Dimension(220, 196));
        return c;
    }

    private void refreshHistory() {
        EmergencyCall[] trips = sortedView ? service.historySortedByResponse() : service.historyInCompletionOrder();
        historyModel.setRowCount(0);
        for (int i = 0; i < trips.length; i++) {
            EmergencyCall c = trips[i];
            historyModel.addRow(new Object[]{c.getCallId(), sevText(c), c.getEmergencyType(), c.getLocation(),
                    c.getAmbulanceId(), c.getResponseMinutes() + " min"});
        }
        show(historyCards, trips.length == 0 ? "empty" : "table");
        if (orderToggle != null && orderToggle.getSelected() != (sortedView ? 1 : 0)) orderToggle.select(sortedView ? 1 : 0);
        historyNote.setText(sortedView ? "Sorted by response time with Insertion Sort (fastest first)."
                : "Shown in the order trips were completed (linked list traversal).");
    }

    private void refreshStats(DispatchService.Stats s) {
        statsPanel.removeAll();

        Card overview = new Card(null, Ui.INSET, Ui.LINE, 14, false);
        overview.setLayout(new BoxLayout(overview, BoxLayout.Y_AXIS));
        overview.setBorder(new EmptyBorder(16, 18, 16, 18));
        overview.add(left(Ui.label("Overview", Font.BOLD, 15f, Ui.TEXT)));
        overview.add(Box.createVerticalStrut(10));
        statRow(overview, "Calls registered", String.valueOf(s.totalRegistered));
        statRow(overview, "Waiting in queue", String.valueOf(s.pending));
        statRow(overview, "Ambulances on a trip", s.onTrip + " of " + s.fleetSize);
        statRow(overview, "Trips completed", String.valueOf(s.completed));
        statRow(overview, "Average response", s.completed == 0 ? "–" : String.format("%.1f min", s.averageResponse));
        statRow(overview, "Fastest trip", s.fastest == null ? "–" : s.fastest.getCallId() + "  ·  " + s.fastest.getResponseMinutes() + " min");
        statRow(overview, "Slowest trip", s.slowest == null ? "–" : s.slowest.getCallId() + "  ·  " + s.slowest.getResponseMinutes() + " min");
        statsPanel.add(overview);

        Card bySev = new Card(null, Ui.INSET, Ui.LINE, 14, false);
        bySev.setLayout(new BoxLayout(bySev, BoxLayout.Y_AXIS));
        bySev.setBorder(new EmptyBorder(16, 18, 16, 18));
        bySev.add(left(Ui.label("Calls by severity", Font.BOLD, 15f, Ui.TEXT)));
        int max = 1;
        for (int i = 1; i <= 4; i++) max = Math.max(max, Math.max(s.pendingBySeverity[i], s.completedBySeverity[i]));
        bySev.add(Box.createVerticalStrut(10));
        bySev.add(left(Ui.label("WAITING", Font.BOLD, 11f, Ui.MUTED)));
        for (int i = 1; i <= 4; i++) bySev.add(left(new Ui.Bar(SEV_NAMES[i], s.pendingBySeverity[i], max, Ui.SEV[i][0])));
        bySev.add(Box.createVerticalStrut(12));
        bySev.add(left(Ui.label("COMPLETED", Font.BOLD, 11f, Ui.MUTED)));
        for (int i = 1; i <= 4; i++) bySev.add(left(new Ui.Bar(SEV_NAMES[i], s.completedBySeverity[i], max, Ui.SEV[i][0])));
        statsPanel.add(bySev);

        statsPanel.revalidate();
        statsPanel.repaint();
    }

    private static void statRow(JPanel parent, String key, String value) {
        JPanel row = clearPanel(new BorderLayout());
        row.setBorder(BorderFactory.createCompoundBorder(
                BorderFactory.createMatteBorder(0, 0, 1, 0, Ui.LINE), new EmptyBorder(9, 0, 9, 0)));
        row.add(Ui.label(key, Font.PLAIN, 14f, Ui.MUTED), BorderLayout.WEST);
        row.add(Ui.label(value, Font.BOLD, 14f, Ui.TEXT), BorderLayout.EAST);
        row.setMaximumSize(new Dimension(Integer.MAX_VALUE, 40));
        parent.add(left(row));
    }

    // ================================================================ helpers

    /** The app icon, drawn in code so no image file is needed. */
    static java.awt.image.BufferedImage icon(int size) {
        java.awt.image.BufferedImage img = new java.awt.image.BufferedImage(size, size, java.awt.image.BufferedImage.TYPE_INT_ARGB);
        Ui.Logo logo = new Ui.Logo(size);
        logo.setSize(size, size);
        Graphics2D g = img.createGraphics();
        logo.paint(g);
        g.dispose();
        return img;
    }

    private void installShortcuts(JComponent root) {
        int mod = java.awt.Toolkit.getDefaultToolkit().getMenuShortcutKeyMaskEx();
        bind(root, javax.swing.KeyStroke.getKeyStroke(java.awt.event.KeyEvent.VK_N, mod), "newCall", () -> {
            nameField.requestFocusInWindow();
        });
        bind(root, javax.swing.KeyStroke.getKeyStroke(java.awt.event.KeyEvent.VK_D, mod), "dispatch", () -> {
            if (dispatchBtn.isVisible() && dispatchBtn.isEnabled()) onDispatch();
            else toast(service.peekNext() == null ? "No calls waiting." : "All ambulances are busy.", true);
        });
        bind(root, javax.swing.KeyStroke.getKeyStroke(java.awt.event.KeyEvent.VK_F, mod), "find", () -> {
            showTab(2);
            searchField.requestFocusInWindow();
            searchField.selectAll();
        });
    }

    private static void bind(JComponent root, javax.swing.KeyStroke key, String name, Runnable action) {
        root.getInputMap(JComponent.WHEN_IN_FOCUSED_WINDOW).put(key, name);
        root.getActionMap().put(name, new javax.swing.AbstractAction() {
            @Override
            public void actionPerformed(java.awt.event.ActionEvent e) { action.run(); }
        });
    }

    /** Minutes since the call on this ambulance came in, for the "Complete trip" suggestion. */
    private int measuredMinutes(String ambulanceId) {
        Ambulance[] fleet = service.getFleet();
        for (int i = 0; i < fleet.length; i++) {
            if (fleet[i].getId().equals(ambulanceId) && fleet[i].getCurrentCall() != null) {
                return fleet[i].getCurrentCall().minutesSinceCall();
            }
        }
        return 0;
    }

    private static String waitText(int minutes) {
        return minutes < 1 ? "just now" : minutes + " min";
    }

    private void toast(String msg, boolean error) {
        statusDot.setColour(error ? Ui.RED : Ui.GREEN);
        status.setForeground(error ? Ui.RED_TEXT : Ui.GREEN_TEXT);
        status.setText(msg);
        if (statusTimer != null) statusTimer.stop();
        statusTimer = new Timer(6000, e -> {
            status.setText("Ready.");
            status.setForeground(Ui.MUTED);
            statusDot.setColour(Ui.FAINT);
        });
        statusTimer.setRepeats(false);
        statusTimer.start();
    }

    private void focusFirstProblem(String msg) {
        String m = msg.toLowerCase();
        if (m.contains("name")) nameField.requestFocusInWindow();
        else if (m.contains("phone") || m.contains("duplicate")) phoneField.requestFocusInWindow();
        else if (m.contains("location")) locationField.requestFocusInWindow();
        else if (m.contains("emergency")) typeField.requestFocusInWindow();
    }

    private void clearForm() {
        nameField.setText("");
        phoneField.setText("");
        locationField.setText("");
        typeField.setText("");
        selectSeverity(0);
        formError.setText(" ");
    }

    private static String sevText(EmergencyCall c) {
        return c.getSeverity() + " " + c.getSeverityName();
    }

    private static JComponent left(JComponent c) {
        c.setAlignmentX(Component.LEFT_ALIGNMENT);
        return c;
    }

    private static JPanel clearPanel(java.awt.LayoutManager layout) {
        JPanel p = layout == null ? new JPanel() : new JPanel(layout);
        p.setOpaque(false);
        return p;
    }

    private static DefaultTableModel model(String... cols) {
        return new DefaultTableModel(cols, 0) {
            @Override
            public boolean isCellEditable(int r, int c) { return false; }
        };
    }

    /** Clean table: tall rows, no vertical lines, quiet header, severity shown as a coloured pill with its name. */
    private static JTable table(DefaultTableModel m, int boldCol, int sevCol) {
        JTable t = new JTable(m);
        t.setFont(Ui.font(Font.PLAIN, 14f));
        t.setRowHeight(44);
        t.setShowVerticalLines(false);
        t.setShowHorizontalLines(true);
        t.setGridColor(new Color(0xF0F0F3));
        t.setIntercellSpacing(new Dimension(0, 1));
        t.setFillsViewportHeight(true);
        t.setBackground(Color.WHITE);
        t.setSelectionBackground(Ui.BLUE_TINT);
        t.setSelectionForeground(Ui.TEXT);
        t.setFocusable(false);

        JTableHeader header = t.getTableHeader();
        header.setReorderingAllowed(false);
        header.setPreferredSize(new Dimension(10, 36));
        header.setDefaultRenderer(new DefaultTableCellRenderer() {
            @Override
            public Component getTableCellRendererComponent(JTable tb, Object v, boolean s, boolean f, int r, int c) {
                JLabel l = new JLabel(v == null ? "" : v.toString());
                l.setOpaque(true);
                l.setBackground(Color.WHITE);
                l.setForeground(Ui.MUTED);
                l.setFont(Ui.font(Font.BOLD, 12f));
                l.setHorizontalAlignment("Response".equals(m.getColumnName(c)) ? SwingConstants.RIGHT : SwingConstants.LEFT);
                l.setBorder(BorderFactory.createCompoundBorder(
                        BorderFactory.createMatteBorder(0, 0, 1, 0, Ui.LINE), new EmptyBorder(0, 12, 0, 16)));
                return l;
            }
        });

        t.setDefaultRenderer(Object.class, new DefaultTableCellRenderer() {
            @Override
            public Component getTableCellRendererComponent(JTable tb, Object v, boolean sel, boolean focus, int r, int c) {
                JLabel l = (JLabel) super.getTableCellRendererComponent(tb, v, sel, false, r, c);
                l.setBorder(new EmptyBorder(0, 12, 0, 12));
                l.setFont(Ui.font(c == boldCol ? Font.BOLD : Font.PLAIN, 14f));
                l.setForeground(c == 0 && boldCol != 0 ? Ui.FAINT : Ui.TEXT);
                return l;
            }
        });
        t.setDefaultRenderer(Integer.class, t.getDefaultRenderer(Object.class));
        t.getColumnModel().getColumn(sevCol).setCellRenderer(new Ui.SeverityCell());
        return t;
    }

    private static JScrollPane scroll(JComponent c) {
        JScrollPane sp = new JScrollPane(c);
        sp.setBorder(BorderFactory.createLineBorder(Ui.LINE));
        sp.getViewport().setBackground(Color.WHITE);
        return sp;
    }

    private static JComponent emptyState(String title, String body, JComponent action) {
        JPanel p = new JPanel(new GridBagLayout());
        p.setBackground(Ui.INSET);
        p.setBorder(BorderFactory.createLineBorder(Ui.LINE));
        JPanel inner = clearPanel(null);
        inner.setLayout(new BoxLayout(inner, BoxLayout.Y_AXIS));
        JComponent logo = new Ui.Logo(44, new Color(0xFFECEB), Ui.RED);
        logo.setAlignmentX(Component.CENTER_ALIGNMENT);
        logo.setMaximumSize(new Dimension(44, 44));
        JLabel t = Ui.label(title, Font.BOLD, 17f, Ui.TEXT);
        t.setAlignmentX(Component.CENTER_ALIGNMENT);
        JLabel b = Ui.label(body, Font.PLAIN, 14f, Ui.MUTED);
        b.setAlignmentX(Component.CENTER_ALIGNMENT);
        inner.add(logo);
        inner.add(Box.createVerticalStrut(14));
        inner.add(t);
        inner.add(Box.createVerticalStrut(6));
        inner.add(b);
        if (action != null) {
            action.setAlignmentX(Component.CENTER_ALIGNMENT);
            inner.add(Box.createVerticalStrut(16));
            inner.add(action);
        }
        p.add(inner);
        return p;
    }

    /** Fills the viewport height when there is room, scrolls when there is not. */
    private static class FitPanel extends JPanel implements javax.swing.Scrollable {
        FitPanel(Component content) {
            super(new BorderLayout());
            setOpaque(false);
            add(content);
        }

        @Override public Dimension getPreferredScrollableViewportSize() { return getPreferredSize(); }
        @Override public int getScrollableUnitIncrement(java.awt.Rectangle r, int o, int d) { return 16; }
        @Override public int getScrollableBlockIncrement(java.awt.Rectangle r, int o, int d) { return 64; }
        @Override public boolean getScrollableTracksViewportWidth() { return true; }

        @Override
        public boolean getScrollableTracksViewportHeight() {
            return getParent() instanceof javax.swing.JViewport && getParent().getHeight() > getPreferredSize().height;
        }
    }

    private static void show(JPanel cards, String name) {
        ((CardLayout) cards.getLayout()).show(cards, name);
    }

    // ================================================================ guided demo

    /**
     * Plays one shift by itself, like a guided tour. A cursor glides to each button and clicks it,
     * a spotlight dims everything except the part being explained, and a caption bar tells the
     * story in five chapters. Pause, Next and Stop let a presenter go at their own pace.
     * Everything runs on Swing timers, so the window stays responsive.
     */
    private final class DemoPlayer {

        private final String[] chapters = {"Take the call", "Prioritise", "Dispatch", "Complete", "Review"};

        private final class Step {
            final int chapter;
            final String caption;
            final int millis;
            final java.util.function.Supplier<JComponent> target;   // what to spotlight (null = whole window)
            final boolean click;                                      // cursor clicks the target before the action
            final Runnable action;

            Step(int chapter, String caption, int millis, java.util.function.Supplier<JComponent> target,
                 boolean click, Runnable action) {
                this.chapter = chapter; this.caption = caption; this.millis = millis;
                this.target = target; this.click = click; this.action = action;
            }
        }

        private final Step[] steps;
        private int index = -1;
        private boolean paused;
        private Timer stepTimer, anim;
        private Runnable pending;                 // unfinished typing / chained work of the current step
        private final Overlay overlay = new Overlay();
        private final Card pill = new Card(new BorderLayout(16, 0), new Color(28, 28, 30, 242), null, 22, false);
        private final JLabel[] chapterLabels = new JLabel[5];
        private final JLabel caption = Ui.label(" ", Font.BOLD, 17f, Color.WHITE);
        private final Btn pauseBtn = new Btn("Pause", Btn.Kind.GRAY);
        private final GridBagConstraints pillPlace = new GridBagConstraints();
        private Btn lit;

        // spotlight + cursor animation state (window coordinates of the overlay)
        private java.awt.Rectangle holeFrom, holeTo, hole;
        private long holeStart;
        private float dim, dimTarget;
        private double curX = -60, curY = -60, curFromX, curFromY, curToX, curToY;
        private long curStart;
        private long rippleStart = -1;
        private double rippleX, rippleY;

        DemoPlayer() {
            String[][] calls = {
                    {"Rahim Uddin", "01711000101", "Mirpur 10", "Fall / fracture", "4"},
                    {"Karim Hasan", "01711000103", "Airport Road", "Road accident", "2"},
                    {"Sara Khan", "01711000104", "Gulshan 2", "Breathing difficulty", "3"},
                    {"Tanvir Ahmed", "01711000105", "Uttara Sector 7", "Stroke", "1"},
                    {"Mitu Das", "01811222333", "Banani 11", "Burn", "2"},
            };
            steps = new Step[]{
                new Step(0, "Meet RapidRescue: the desk that sends ambulances. Let's follow one shift.", 4200,
                    null, false, () -> resetSession()),
                new Step(0, "9:41 pm. Nadia calls: her father has collapsed at home. The dispatcher types her details.", 6800,
                    () -> formCard, false, () ->
                    type(nameField, "Nadia Akter", () -> type(phoneField, "01711000102", () ->
                        type(locationField, "Dhanmondi 27", () -> type(typeField, "Cardiac arrest", null))))),
                new Step(0, "A cardiac arrest is life-threatening, so it is marked Critical, the highest level.", 4200,
                    () -> sevChips[1], true, () -> { light(sevChips[1]); selectSeverity(1); }),
                new Step(0, "Register call adds it to the waiting queue.", 3800,
                    () -> registerBtn, true, () -> { light(registerBtn); onRegister(); }),
                new Step(1, "More calls come in. Watch the list: the most serious call always jumps to the top.", 6200,
                    () -> queueCards, false, () -> { light(null); chain(calls.length, 750, i -> {
                        String[] c = calls[i];
                        service.registerCall(c[0], c[1], c[2], c[3], Integer.parseInt(c[4]));
                        refresh();
                        toast("New call: " + c[3] + ", " + c[2] + ".", false);
                    }); }),
                new Step(1, "That is the priority queue: most severe first; if two are equal, whoever called first.", 5200,
                    () -> queueCards, false, () -> { }),
                new Step(2, "Dispatch next call sends the top call to the first free ambulance.", 4400,
                    () -> dispatchBtn, true, () -> { light(dispatchBtn); onDispatch(); }),
                new Step(2, "Each press sends the next most urgent call.", 5200,
                    () -> dispatchBtn, false, () -> chain(4, 950, i -> { ripple(dispatchBtn); onDispatch(); })),
                new Step(2, "All five ambulances are out. The fall in Mirpur waits safely; it goes next.", 5200,
                    () -> nextCard, false, () -> light(null)),
                new Step(3, "The Fleet tab shows every ambulance and the call it is on.", 4200,
                    () -> tabs, true, () -> showTab(1)),
                new Step(3, "A-01's crew has arrived. Complete trip saves the response time: 14 minutes.", 4600,
                    () -> completeButton("A-01"), true, () -> complete("A-01", 14)),
                new Step(3, "A-01 is sent straight to the waiting fall in Mirpur. No call is forgotten.", 4800,
                    () -> fleetCard("A-01"), false, () -> { }),
                new Step(3, "Two more crews report back.", 4200,
                    () -> fleetGrid, false, () -> chain(2, 1100, i -> {
                        String id = i == 0 ? "A-02" : "A-03";
                        ripple(completeButton(id));
                        complete(id, i == 0 ? 9 : 21);
                    })),
                new Step(4, "History keeps every finished trip, in the order they finished.", 4600,
                    () -> tabs, true, () -> { showTab(2); if (orderToggle.getSelected() != 0) orderToggle.select(0); }),
                new Step(4, "Fastest first sorts the trips by response time.", 4400,
                    () -> orderToggle, true, () -> orderToggle.select(1)),
                new Step(4, "Need one call? Type its ID and search.", 5200,
                    () -> searchField, true, () -> type(searchField, "C103", () -> {
                        EmergencyCall c = service.searchById("C103");
                        toast("Found " + c.getCallId() + ": " + c.getEmergencyType() + ", " + c.getLocation()
                                + ", " + c.getStatus().toString().toLowerCase() + ".", false);
                    })),
                new Step(4, "Statistics sum up the shift: calls, average response, fastest and slowest.", 5200,
                    () -> tabs, true, () -> showTab(3)),
                new Step(4, "That's RapidRescue. Press New session to start a real shift.", 5600,
                    () -> kpiRow, false, () -> { }),
            };

            // caption bar: chapters on top, the sentence below, controls on the right
            pill.setBorder(new EmptyBorder(12, 20, 12, 12));
            JPanel text = clearPanel(null);
            text.setLayout(new BoxLayout(text, BoxLayout.Y_AXIS));
            JPanel chapRow = clearPanel(new FlowLayout(FlowLayout.LEFT, 0, 0));
            chapRow.setAlignmentX(Component.LEFT_ALIGNMENT);
            for (int i = 0; i < chapters.length; i++) {
                chapterLabels[i] = Ui.label((i + 1) + "  " + chapters[i], Font.BOLD, 11.5f, new Color(0x8E8E93));
                chapRow.add(chapterLabels[i]);
                if (i < chapters.length - 1) chapRow.add(Ui.label("   ›   ", Font.PLAIN, 11.5f, new Color(0x636366)));
            }
            caption.setAlignmentX(Component.LEFT_ALIGNMENT);
            text.add(chapRow);
            text.add(Box.createVerticalStrut(5));
            text.add(caption);
            pill.add(text, BorderLayout.CENTER);

            JPanel controls = clearPanel(new FlowLayout(FlowLayout.RIGHT, 6, 0));
            Btn nextBtn = new Btn("Next  ›", Btn.Kind.GRAY);
            Btn stopBtn = new Btn("Stop demo", Btn.Kind.GRAY);
            for (Btn b : new Btn[]{pauseBtn, nextBtn, stopBtn}) {
                b.setColors(new Color(0x3A3A3C), new Color(0x4A4A4E), null, Color.WHITE);
                b.setBorder(new EmptyBorder(7, 12, 7, 12));
                controls.add(b);
            }
            pauseBtn.addActionListener(e -> togglePause());
            nextBtn.addActionListener(e -> skip());
            stopBtn.addActionListener(e -> stop());
            JPanel controlsWrap = clearPanel(new GridBagLayout());
            controlsWrap.add(controls);
            pill.add(controlsWrap, BorderLayout.EAST);

            pillPlace.weightx = 1;
            pillPlace.weighty = 1;
            pillPlace.anchor = GridBagConstraints.SOUTH;
            pillPlace.insets = new Insets(0, 24, 54, 24);
            // the promo-video recorder turns the caption bar off (-Drapidrescue.demo.nocaptions=true)
            if (!Boolean.getBoolean("rapidrescue.demo.nocaptions")) overlay.add(pill, pillPlace);
        }

        void start() {
            setGlassPane(overlay);
            overlay.setVisible(true);
            anim = new Timer(15, e -> animate());
            anim.start();
            next();
        }

        private void next() {
            finishPending();
            index++;
            if (index >= steps.length) {
                stop();
                return;
            }
            Step s = steps[index];
            for (int i = 0; i < chapterLabels.length; i++) {
                chapterLabels[i].setForeground(i == s.chapter ? Color.WHITE : i < s.chapter ? new Color(0xAEAEB2) : new Color(0x636366));
            }
            caption.setText(s.caption);
            JComponent t = s.target == null ? null : s.target.get();
            aimAt(t);
            if (s.click && t != null) {
                // the cursor travels first, then clicks, then the action happens
                Timer press = new Timer(700, e -> {
                    if (demo != DemoPlayer.this) return;
                    pending = null;                 // the click happened: nothing left to finish
                    ripple(t);
                    s.action.run();
                });
                press.setRepeats(false);
                press.start();
                pending = () -> { press.stop(); s.action.run(); };
            } else {
                s.action.run();
            }
            scheduleNext(s.millis);
        }

        private void scheduleNext(int millis) {
            if (stepTimer != null) stepTimer.stop();
            stepTimer = new Timer(millis, e -> { if (!paused) next(); });
            stepTimer.setRepeats(false);
            stepTimer.start();
        }

        private void togglePause() {
            paused = !paused;
            pauseBtn.setText(paused ? "Resume" : "Pause");
            if (paused) {
                if (stepTimer != null) stepTimer.stop();
            } else {
                scheduleNext(1500);
            }
        }

        private void skip() {
            if (paused) togglePause();
            next();
        }

        void stop() {
            if (stepTimer != null) stepTimer.stop();
            if (anim != null) anim.stop();
            finishPending();
            light(null);
            overlay.setVisible(false);
            if (demo == this) demo = null;
        }

        /** Completes any typing or chained work of the current step at once (used by Next and Stop). */
        private void finishPending() {
            // finishing one piece may start the next (typing chains field after field), so loop
            int guard = 0;
            while (pending != null && guard++ < 20) {
                Runnable r = pending;
                pending = null;
                r.run();
            }
        }

        private void light(Btn b) {
            if (lit != null) lit.setSpotlight(false);
            lit = b;
            if (b != null) b.setSpotlight(true);
        }

        /** Types text into a field one letter at a time, then runs 'then'. */
        private void type(TextBox field, String text, Runnable then) {
            field.setText("");
            field.requestFocusInWindow();
            aimCursor(field);
            final int[] i = {0};
            Timer t = new Timer(60, null);
            Runnable finish = () -> {
                t.stop();
                field.setText(text);
                if (then != null) then.run();
            };
            t.addActionListener(e -> {
                if (demo != DemoPlayer.this) { t.stop(); return; }
                if (i[0] < text.length()) {
                    field.setText(text.substring(0, ++i[0]));
                } else {
                    pending = null;
                    finish.run();
                }
            });
            pending = finish;
            t.start();
        }

        /** Runs an action n times, a short pause apart. */
        private void chain(int n, int gap, java.util.function.IntConsumer action) {
            final int[] i = {0};
            Timer t = new Timer(gap, null);
            t.addActionListener(e -> {
                if (demo != DemoPlayer.this || i[0] >= n) { t.stop(); return; }
                action.accept(i[0]++);
                if (i[0] >= n) { t.stop(); pending = null; }
            });
            t.setInitialDelay(250);
            pending = () -> { t.stop(); while (i[0] < n) action.accept(i[0]++); };
            t.start();
        }

        private void complete(String ambulanceId, int minutes) {
            try {
                DispatchService.CompletionResult r = service.completeTrip(ambulanceId, minutes);
                refresh();
                String msg = r.completed.getCallId() + " completed in " + minutes + " min.";
                if (r.autoDispatched != null) {
                    msg += " " + r.ambulanceId + " sent straight to waiting call " + r.autoDispatched.getCallId() + ".";
                }
                toast(msg, false);
            } catch (IllegalArgumentException | IllegalStateException ex) {
                toast(ex.getMessage(), true);
            }
        }

        // ---------- finding things on screen ----------

        private JComponent fleetCard(String ambulanceId) {
            for (Component c : fleetGrid.getComponents()) {
                if (c instanceof JComponent && hasLabel((Container) c, ambulanceId)) return (JComponent) c;
            }
            return fleetGrid;
        }

        private JComponent completeButton(String ambulanceId) {
            JComponent card = fleetCard(ambulanceId);
            Component b = findButton(card, "Complete trip");
            return b instanceof JComponent ? (JComponent) b : card;
        }

        private boolean hasLabel(Container root, String text) {
            for (Component c : root.getComponents()) {
                if (c instanceof JLabel && text.equals(((JLabel) c).getText())) return true;
                if (c instanceof Container && hasLabel((Container) c, text)) return true;
            }
            return false;
        }

        private Component findButton(Container root, String text) {
            for (Component c : root.getComponents()) {
                if (c instanceof javax.swing.AbstractButton && text.equals(((javax.swing.AbstractButton) c).getText())) return c;
                if (c instanceof Container) {
                    Component f = findButton((Container) c, text);
                    if (f != null) return f;
                }
            }
            return null;
        }

        // ---------- spotlight + cursor ----------

        private java.awt.Rectangle boundsOf(JComponent c) {
            if (c == null || !c.isShowing()) return null;
            java.awt.Rectangle r = SwingUtilities.convertRectangle(c.getParent(), c.getBounds(), overlay);
            r.grow(8, 8);
            return r;
        }

        private void aimAt(JComponent t) {
            java.awt.Rectangle r = boundsOf(t);
            holeFrom = hole;
            holeTo = r;
            holeStart = System.currentTimeMillis();
            dimTarget = r == null ? 0f : 0.42f;
            // keep the caption bar away from the spotlight
            boolean low = r != null && r.getCenterY() > overlay.getHeight() * 0.62;
            boolean leftSide = r != null && r.getCenterX() < overlay.getWidth() * 0.42;
            pillPlace.anchor = low ? (leftSide ? GridBagConstraints.SOUTHEAST : GridBagConstraints.NORTH) : GridBagConstraints.SOUTH;
            pillPlace.insets = low && !leftSide ? new Insets(86, 24, 0, 24) : new Insets(0, 24, 54, 24);
            ((GridBagLayout) overlay.getLayout()).setConstraints(pill, pillPlace);
            overlay.revalidate();
            aimCursor(t);
        }

        private void aimCursor(JComponent t) {
            java.awt.Rectangle r = boundsOf(t);
            if (r == null) return;
            curFromX = curX < 0 ? r.getCenterX() + 260 : curX;
            curFromY = curY < 0 ? r.getCenterY() + 180 : curY;
            curToX = r.getCenterX();
            curToY = r.getCenterY();
            curStart = System.currentTimeMillis();
        }

        private void ripple(JComponent t) {
            java.awt.Rectangle r = boundsOf(t);
            if (r == null) return;
            rippleX = r.getCenterX();
            rippleY = r.getCenterY();
            rippleStart = System.currentTimeMillis();
            curToX = rippleX;
            curToY = rippleY;
        }

        private double ease(double t) {            // smooth in-out
            t = Math.max(0, Math.min(1, t));
            return t < 0.5 ? 4 * t * t * t : 1 - Math.pow(-2 * t + 2, 3) / 2;
        }

        private void animate() {
            long now = System.currentTimeMillis();
            // the spotlight follows its target (cards are rebuilt on refresh, so re-measure live)
            Step s = index >= 0 && index < steps.length ? steps[index] : null;
            java.awt.Rectangle live = s == null || s.target == null ? null : boundsOf(s.target.get());
            if (live != null) holeTo = live;
            double p = ease((now - holeStart) / 380.0);
            if (holeTo == null) hole = null;
            else if (holeFrom == null || p >= 1) hole = holeTo;
            else hole = new java.awt.Rectangle(
                    (int) (holeFrom.x + (holeTo.x - holeFrom.x) * p), (int) (holeFrom.y + (holeTo.y - holeFrom.y) * p),
                    (int) (holeFrom.width + (holeTo.width - holeFrom.width) * p),
                    (int) (holeFrom.height + (holeTo.height - holeFrom.height) * p));
            dim += (dimTarget - dim) * 0.12f;
            double c = ease((now - curStart) / 650.0);
            curX = curFromX + (curToX - curFromX) * c;
            curY = curFromY + (curToY - curFromY) * c;
            overlay.repaint();
        }

        /** Glass layer: dims the window except the spotlight, then draws the cursor and click ripple. */
        private final class Overlay extends JPanel {
            Overlay() {
                super(new GridBagLayout());
                setOpaque(false);
            }

            @Override
            protected void paintComponent(Graphics g) {
                Graphics2D g2 = Ui.smooth(g);
                if (dim > 0.01f) {
                    java.awt.geom.Area shade = new java.awt.geom.Area(new java.awt.Rectangle(0, 0, getWidth(), getHeight()));
                    if (hole != null) {
                        shade.subtract(new java.awt.geom.Area(new java.awt.geom.RoundRectangle2D.Double(
                                hole.x, hole.y, hole.width, hole.height, 18, 18)));
                    }
                    g2.setColor(new Color(0f, 0f, 0f, dim));
                    g2.fill(shade);
                    if (hole != null) {
                        g2.setColor(new Color(255, 255, 255, (int) (200 * Math.min(1, dim / 0.42f))));
                        g2.setStroke(new BasicStroke(2f));
                        g2.drawRoundRect(hole.x, hole.y, hole.width, hole.height, 18, 18);
                    }
                }
                long age = System.currentTimeMillis() - rippleStart;
                if (rippleStart > 0 && age < 600) {
                    double t = age / 600.0;
                    int rad = (int) (10 + 34 * t);
                    g2.setColor(new Color(0, 113, 227, (int) (170 * (1 - t))));
                    g2.setStroke(new BasicStroke(3f));
                    g2.drawOval((int) rippleX - rad, (int) rippleY - rad, rad * 2, rad * 2);
                }
                if (curX > 0) drawCursor(g2, (int) curX, (int) curY, age < 160);
                g2.dispose();
            }

            private void drawCursor(Graphics2D g2, int x, int y, boolean pressed) {
                double sc = pressed ? 1.05 : 1.25;
                int[] xs = {0, 0, 4, 7, 10, 7, 12};
                int[] ys = {0, 17, 13, 20, 19, 12, 12};
                java.awt.Polygon arrow = new java.awt.Polygon();
                for (int i = 0; i < xs.length; i++) arrow.addPoint((int) (x + xs[i] * sc), (int) (y + ys[i] * sc));
                g2.setColor(new Color(0, 0, 0, 60));
                g2.translate(1, 2);
                g2.fill(arrow);
                g2.translate(-1, -2);
                g2.setColor(Color.WHITE);
                g2.fill(arrow);
                g2.setColor(new Color(0x1D1D1F));
                g2.setStroke(new BasicStroke(1.3f));
                g2.draw(arrow);
            }
        }
    }
}
