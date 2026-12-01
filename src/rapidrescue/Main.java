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
 * Written by: All members - start-up and console menu
 */
package rapidrescue;

import java.util.Scanner;

import rapidrescue.gui.RapidRescueApp;
import rapidrescue.model.Ambulance;
import rapidrescue.model.EmergencyCall;
import rapidrescue.service.DispatchService;

/**
 * RapidRescue - Ambulance Dispatch & Emergency Response Management System.
 *
 * Run with no arguments to open the window (GUI).
 * Run with --console for the text menu shown on slide 4.
 * Run with --demo to open the window and start the guided demo.
 */
public class Main {

    private final DispatchService service = new DispatchService();
    private final Scanner in = new Scanner(System.in);

    public static void main(String[] args) {
        boolean console = args.length > 0 && args[0].equalsIgnoreCase("--console");
        boolean demo = args.length > 0 && args[0].equalsIgnoreCase("--demo");
        if (console || java.awt.GraphicsEnvironment.isHeadless()) {
            if (!console) {
                System.out.println("No screen found, so the text menu is shown instead of the window.");
                System.out.println("In GitHub Codespaces: open the Ports tab, open port 6080 (password: vscode),");
                System.out.println("then run  java -jar RapidRescue.jar  again. See README, \"Run in GitHub Codespaces\".");
                System.out.println();
            }
            new Main().run();
        } else {
            RapidRescueApp.launch(demo);
        }
    }

    private void run() {
        System.out.println("==============================================");
        System.out.println(" RapidRescue - Ambulance Dispatch (console)");
        System.out.println("==============================================");
        while (true) {
            printMenu();
            int choice = readInt("Choose: ");
            try {
                switch (choice) {
                    case 1: registerCall(); break;
                    case 2: viewNext(); break;
                    case 3: dispatchNext(); break;
                    case 4: completeTrip(); break;
                    case 5: showPending(); break;
                    case 6: showFleet(); break;
                    case 7: System.out.print(service.historyText()); break;
                    case 8: search(); break;
                    case 9: sortHistory(); break;
                    case 10: System.out.println(service.getStats().toText()); break;
                    case 11: { int n = service.loadDemoData(); System.out.println(n == 0 ? "Demo calls are already loaded and still open." : n + " demo calls loaded."); break; }
                    case 0: System.out.println("Goodbye."); return;
                    default: System.out.println("Please choose a number from the menu.");
                }
            } catch (IllegalArgumentException | IllegalStateException e) {
                System.out.println("! " + e.getMessage());
            }
            System.out.println();
        }
    }

    private void printMenu() {
        System.out.println(" 1. Register call        7. Show trip history");
        System.out.println(" 2. View next call       8. Search call by ID");
        System.out.println(" 3. Dispatch next call   9. Sort trips by response time");
        System.out.println(" 4. Complete trip       10. Statistics");
        System.out.println(" 5. Show pending calls  11. Load demo data");
        System.out.println(" 6. Show fleet           0. Exit");
    }

    private void registerCall() {
        String name = readLine("Caller name   : ");
        String phone = readLine("Phone         : ");
        String location = readLine("Location      : ");
        String type = readLine("Emergency type: ");
        int sev = readInt("Severity 1-4 (1 Critical, 2 Serious, 3 Moderate, 4 Minor): ");
        EmergencyCall c = service.registerCall(name, phone, location, type, sev);
        System.out.println("Registered: " + c);
        System.out.println("Pending calls: " + service.getStats().pending);
    }

    private void viewNext() {
        EmergencyCall next = service.peekNext();
        System.out.println(next == null ? "No pending calls." : "Next: " + next);
    }

    private void dispatchNext() {
        Ambulance a = service.dispatchNext();
        System.out.println(a.getCurrentCall());
        System.out.println("Ambulance " + a.getId() + " assigned");
        System.out.println("Pending calls: " + service.getStats().pending);
    }

    private void completeTrip() {
        showFleet();
        String id = readLine("Ambulance ID (e.g. A-01): ");
        int minutes = readInt("Response time in minutes: ");
        DispatchService.CompletionResult r = service.completeTrip(id, minutes);
        System.out.println("Completed: " + r.completed.getCallId() + " in " + minutes + " min. Added to history.");
        if (r.autoDispatched != null) {
            System.out.println(r.ambulanceId + " sent straight to waiting call " + r.autoDispatched);
        }
    }

    private void showPending() {
        EmergencyCall[] calls = service.pendingInPriorityOrder();
        if (calls.length == 0) { System.out.println("No pending calls."); return; }
        for (int i = 0; i < calls.length; i++) System.out.println((i + 1) + ". " + calls[i]);
    }

    private void showFleet() {
        Ambulance[] fleet = service.getFleet();
        for (int i = 0; i < fleet.length; i++) System.out.println(fleet[i]);
    }

    private void search() {
        String id = readLine("Call ID: ");
        EmergencyCall c = service.searchById(id);
        System.out.println(c == null ? "Call " + id.trim() + " not found." : c.details());
    }

    private void sortHistory() {
        EmergencyCall[] sorted = service.historySortedByResponse();
        if (sorted.length == 0) { System.out.println("(no completed trips yet)"); return; }
        System.out.println("Trips by response time (Insertion Sort):");
        for (int i = 0; i < sorted.length; i++) {
            System.out.println(sorted[i].getCallId() + " | " + sorted[i].getEmergencyType()
                    + " | " + sorted[i].getResponseMinutes() + " min");
        }
    }

    private String readLine(String prompt) {
        System.out.print(prompt);
        if (!in.hasNextLine()) {          // input closed (Ctrl+D or end of a piped file)
            System.out.println();
            System.exit(0);
        }
        return in.nextLine();
    }

    private int readInt(String prompt) {
        while (true) {
            String s = readLine(prompt).trim();
            try {
                return Integer.parseInt(s);
            } catch (NumberFormatException e) {
                System.out.println("Please type a whole number.");
            }
        }
    }
}
