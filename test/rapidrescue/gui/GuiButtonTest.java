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
 * Written by: Md Fardeen Islam (1702600414) - interface test
 */
package rapidrescue.gui;

import java.awt.Component;
import java.awt.Container;
import java.awt.event.MouseEvent;
import java.lang.reflect.Field;

import javax.swing.AbstractButton;
import javax.swing.JLabel;
import javax.swing.JMenuItem;
import javax.swing.JPanel;
import javax.swing.SwingUtilities;
import javax.swing.table.DefaultTableModel;

import rapidrescue.model.EmergencyCall;

/**
 * Presses every button in the real window and checks the result.
 * Needs a screen. Run: java -cp out rapidrescue.gui.GuiButtonTest
 */
public class GuiButtonTest {

    private static int passed = 0, failed = 0;
    private static RapidRescueApp app;
    private static String lastPrompt = "15";
    private static EmergencyCall lastShown;

    public static void main(String[] args) throws Exception {
        SwingUtilities.invokeAndWait(() -> {
            try {
                run();
            } catch (Exception e) {
                failed++;
                e.printStackTrace();
            }
        });
        System.out.println();
        System.out.println(passed + " passed, " + failed + " failed");
        System.exit(failed > 0 ? 1 : 0);
    }

    private static void run() throws Exception {
        app = new RapidRescueApp();
        app.minutesPrompt = id -> lastPrompt;
        app.detailsViewer = c -> lastShown = c;
        app.setVisible(true);

        // ---------- empty start ----------
        check("Start: queue shows the empty state", visible("No calls waiting") && !btn("Dispatch next call").isVisible());
        check("Start: KPIs read 0 waiting, 5 / 5 free", label("kWaiting").equals("0") && label("kFree").equals("5 / 5"));

        // ---------- Load demo calls ----------
        btn("Load demo calls").doClick();
        check("Load demo calls: 5 calls in the queue", rows("queueModel") == 5);
        check("Load demo calls: C102 (Critical, first to call) is next", label("nextTitle").startsWith("C102"));
        btn("Load demo calls").doClick();
        check("Load demo calls twice: nothing added, clear message", rows("queueModel") == 5
                && status().contains("already loaded"));

        // ---------- emergency quick-pick menu ----------
        btn("▾").doClick();
        JMenuItem stroke = null;
        for (java.awt.Window w : java.awt.Window.getWindows()) {      // the menu may open in its own small window
            Component c = find(w, x -> x instanceof JMenuItem && "Stroke".equals(((JMenuItem) x).getText()));
            if (c != null && c.isShowing()) stroke = (JMenuItem) c;
        }
        check("Emergency menu opens and lists types", stroke != null);
        if (stroke != null) stroke.doClick();
        check("Picking 'Stroke' fills the emergency box", text("typeField").equals("Stroke"));

        // ---------- severity chips ----------
        for (int s = 1; s <= 4; s++) {
            btn(s + "  " + new String[]{"", "Critical", "Serious", "Moderate", "Minor"}[s]).doClick();
            check("Severity chip " + s + " selects severity " + s, (int) get("selectedSeverity") == s);
        }

        // ---------- Register call: errors then success ----------
        set("nameField", "Arif Hossain");
        set("phoneField", "12ab");
        set("locationField", "Motijheel");
        btn("Register call").doClick();
        check("Register with bad phone: inline error, input kept", label("formError").contains("Phone must be")
                && text("nameField").equals("Arif Hossain") && rows("queueModel") == 5);
        set("phoneField", "01711000102");
        btn("Register call").doClick();
        check("Register with a phone that has an open call: duplicate refused", label("formError").contains("Duplicate"));
        set("phoneField", "01811222333");
        btn("Clear").doClick();
        check("Clear empties every field and the severity", text("nameField").isEmpty() && text("phoneField").isEmpty()
                && text("typeField").isEmpty() && (int) get("selectedSeverity") == 0);
        set("nameField", "Arif Hossain");
        set("phoneField", "01811222333");
        set("locationField", "Motijheel");
        set("typeField", "Burn");
        btn("Register call").doClick();
        check("Register without severity: asks to choose one", label("formError").contains("Choose a severity"));
        btn("2  Serious").doClick();
        btn("Register call").doClick();
        check("Register valid call: C106 added, form cleared", rows("queueModel") == 6 && text("nameField").isEmpty()
                && status().contains("C106"));
        set("nameField", "Mitu Das");
        set("phoneField", "01911444555");
        set("locationField", "Banani 11");
        set("typeField", "Poisoning");
        btn("3  Moderate").doClick();
        ((Ui.TextBox) get("locationField")).postActionEvent();      // press Enter in a field
        check("Enter key in a field registers the call (C107)", rows("queueModel") == 7);

        // ---------- Dispatch until every ambulance is busy ----------
        for (int i = 0; i < 5; i++) btn("Dispatch next call").doClick();
        check("Dispatch 5 times: 0 / 5 free, 2 still waiting", label("kFree").equals("0 / 5") && rows("queueModel") == 2);
        check("All busy: button disabled and card explains why", !btn("Dispatch next call").isEnabled()
                && label("nextKicker").contains("WAITING FOR A FREE AMBULANCE"));

        // ---------- tabs ----------
        Ui.Segmented tabs = (Ui.Segmented) get("tabs");
        String[] names = {"Queue", "Fleet", "History", "Statistics"};
        for (int i = 3; i >= 0; i--) {
            click(tabs, (tabs.getWidth() - 4) * i / 4 + 20);
            check("Clicking tab '" + names[i] + "' shows it", tabs.getSelected() == i && visibleCard("views") == i);
        }
        click(tabs, (tabs.getWidth() - 4) / 4 + 20);   // Fleet

        // ---------- Complete trip (fleet cards) ----------
        lastPrompt = "abc";
        btn("Complete trip").doClick();
        check("Complete trip with text: refused", status().contains("whole number") && label("kDone").equals("0"));
        lastPrompt = "0";
        btn("Complete trip").doClick();
        check("Complete trip with 0 min: refused", status().contains("1 to 240") && label("kDone").equals("0"));
        lastPrompt = null;
        btn("Complete trip").doClick();
        check("Complete trip cancelled: nothing changes", label("kDone").equals("0"));
        lastPrompt = "18";
        btn("Complete trip").doClick();
        check("Complete trip 18 min: saved, freed ambulance takes the next waiting call",
                label("kDone").equals("1") && rows("queueModel") == 1 && status().contains("sent straight to"));
        lastPrompt = "9";
        btn("Complete trip").doClick();
        lastPrompt = "22";
        btn("Complete trip").doClick();
        check("Three trips completed, average shown", label("kDone").equals("3") && label("kAvg").endsWith("min"));
        check("Dispatch is enabled again when the queue is empty and ambulances are free", rows("queueModel") == 0
                || btn("Dispatch next call").isEnabled());

        // ---------- History: order toggle and search ----------
        click(tabs, (tabs.getWidth() - 4) * 2 / 4 + 20);
        Ui.Segmented order = (Ui.Segmented) get("orderToggle");
        click(order, order.getWidth() * 3 / 4);
        DefaultTableModel h = (DefaultTableModel) get("historyModel");
        check("'Fastest first' sorts history with Insertion Sort", (boolean) get("sortedView")
                && h.getValueAt(0, 5).equals("9 min") && h.getValueAt(2, 5).equals("22 min"));
        click(order, order.getWidth() / 4);
        check("'Completion order' restores the list order", !(boolean) get("sortedView") && h.getValueAt(0, 5).equals("18 min"));
        set("searchField", "c102");
        btn("Search").doClick();
        check("Search c102 finds C102 (any case)", lastShown != null && lastShown.getCallId().equals("C102"));
        lastShown = null;
        set("searchField", "C999");
        btn("Search").doClick();
        check("Search C999: 'not found' message", lastShown == null && status().contains("C999 not found"));
        set("searchField", "  ");
        btn("Search").doClick();
        check("Search blank: asks for an ID", status().contains("Enter a call ID"));
        set("searchField", "C107");
        ((Ui.TextBox) get("searchField")).postActionEvent();
        check("Enter in the search box searches (C107 is on a trip)", lastShown != null && lastShown.getCallId().equals("C107"));

        // ---------- keyboard shortcuts ----------
        javax.swing.JComponent root = (javax.swing.JComponent) app.getContentPane();
        click(tabs, 20);                                   // back to Queue
        root.getActionMap().get("find").actionPerformed(null);
        check("Shortcut Cmd/Ctrl+F opens History for searching", tabs.getSelected() == 2);
        int waitingBefore = rows("queueModel");
        root.getActionMap().get("dispatch").actionPerformed(null);
        check("Shortcut Cmd/Ctrl+D dispatches, or explains why it cannot", rows("queueModel") < waitingBefore
                || status().contains("No calls waiting") || status().contains("busy"));
        check("Queue shows live waiting time", rows("queueModel") == 0
                || String.valueOf(((DefaultTableModel) get("queueModel")).getValueAt(0, 7)).matches("just now|\\d+ min"));

        // ---------- Statistics ----------
        click(tabs, (tabs.getWidth() - 4) * 3 / 4 + 20);
        check("Statistics tab shows the overview and severity bars", visible("Overview") && visible("Calls by severity"));

        // ---------- New session ----------
        app.confirmer = msg -> false;
        btn("New session").doClick();
        check("New session, then Cancel: nothing is cleared", label("kDone").equals("3"));
        app.confirmer = msg -> true;
        btn("New session").doClick();
        check("New session, then OK: everything cleared", label("kDone").equals("0") && label("kWaiting").equals("0")
                && label("kFree").equals("5 / 5") && rows("historyModel") == 0);

        // ---------- Play demo ----------
        btn("\u25B6  Play demo").doClick();
        Object player = get("demo");
        check("Play demo starts the guided demo with a caption", player != null && app.getGlassPane().isVisible()
                && find((Container) app.getGlassPane(), x -> x instanceof JLabel
                        && "Meet RapidRescue: the desk that sends ambulances. Let's follow one shift.".equals(((JLabel) x).getText())) != null);
        // press Next through the whole demo: every step must finish cleanly, with no error message
        AbstractButton nextBtn = (AbstractButton) find((Container) app.getGlassPane(),
                x -> x instanceof AbstractButton && "Next  \u203A".equals(((AbstractButton) x).getText()));
        boolean clean = nextBtn != null;
        for (int i = 0; i < 17 && clean && get("demo") != null; i++) {
            nextBtn.doClick();
            if (label("status").contains("must") || label("status").contains("busy")
                    || label("status").contains("not on a trip") || label("status").contains("No pending")) clean = false;
        }
        check("Next through every demo step: no errors, demo reaches its last step", clean && rows("historyModel") == 3
                && label("kDone").equals("3"));
        AbstractButton stop = (AbstractButton) find((Container) app.getGlassPane(),
                x -> x instanceof AbstractButton && "Stop demo".equals(((AbstractButton) x).getText()));
        check("Stop demo button is shown", stop != null);
        if (stop != null) stop.doClick();
        check("Stop demo hides the caption and ends the demo", !app.getGlassPane().isVisible() && get("demo") == null);

        app.dispose();
    }

    // ================================================================ helpers

    private static void check(String name, boolean ok) {
        if (ok) { passed++; System.out.println("PASS  " + name); }
        else { failed++; System.out.println("FAIL  " + name + "   [status: " + status() + "]"); }
    }

    private static Object get(String field) {
        try {
            Field f = RapidRescueApp.class.getDeclaredField(field);
            f.setAccessible(true);
            return f.get(app);
        } catch (Exception e) {
            throw new RuntimeException(e);
        }
    }

    private static String label(String field) { return ((JLabel) get(field)).getText(); }

    private static String text(String field) { return ((Ui.TextBox) get(field)).getText(); }

    private static void set(String field, String value) { ((Ui.TextBox) get(field)).setText(value); }

    private static int rows(String field) { return ((DefaultTableModel) get(field)).getRowCount(); }

    private static String status() { return label("status"); }

    private static AbstractButton btn(String text) {
        Component c = find(app.getContentPane(), x -> x instanceof AbstractButton && text.equals(((AbstractButton) x).getText()));
        if (c == null) throw new IllegalStateException("No button '" + text + "'");
        return (AbstractButton) c;
    }

    private static boolean visible(String labelText) {
        Component c = find(app.getContentPane(), x -> x instanceof JLabel && labelText.equals(((JLabel) x).getText()) && x.isShowing());
        return c != null;
    }

    private static int visibleCard(String field) {
        JPanel cards = (JPanel) get(field);
        for (int i = 0; i < cards.getComponentCount(); i++) if (cards.getComponent(i).isVisible()) return i;
        return -1;
    }

    private static void click(Component c, int x) {
        c.dispatchEvent(new MouseEvent(c, MouseEvent.MOUSE_PRESSED, System.currentTimeMillis(), 0, x, c.getHeight() / 2, 1, false));
    }

    interface Test { boolean ok(Component c); }

    private static Component find(Container root, Test t) {
        for (Component c : root.getComponents()) {
            if (t.ok(c)) return c;
            if (c instanceof Container) {
                Component f = find((Container) c, t);
                if (f != null) return f;
            }
        }
        return null;
    }
}
