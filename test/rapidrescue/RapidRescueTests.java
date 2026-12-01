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
 * Written by: All members - each tests their own part
 */
package rapidrescue;

import rapidrescue.algo.TripAlgorithms;
import rapidrescue.ds.CallPriorityQueue;
import rapidrescue.ds.TripHistoryList;
import rapidrescue.model.Ambulance;
import rapidrescue.model.EmergencyCall;
import rapidrescue.service.DispatchService;

/**
 * Plain-Java test runner (no JUnit needed). Covers the rubric's test kinds:
 * normal data, empty structure, invalid input, duplicate value, boundary cases.
 * Run: java -cp out rapidrescue.RapidRescueTests
 */
public class RapidRescueTests {

    private static int passed = 0, failed = 0, number = 0;

    public static void main(String[] args) {
        // ---------- normal data ----------
        test("TC1 Priority order: Minor, Cardiac, Accident -> C102, C103, C101 (slide 3)", () -> {
            DispatchService s = new DispatchService();
            s.registerCall("Rahim", "0171000001", "Mirpur", "Minor injury", 4);
            s.registerCall("Nadia", "0171000002", "Dhanmondi", "Cardiac arrest", 1);
            s.registerCall("Karim", "0171000003", "Airport Rd", "Road accident", 2);
            check(s.dispatchNext().getCurrentCall().getCallId().equals("C102"), "first C102");
            check(s.dispatchNext().getCurrentCall().getCallId().equals("C103"), "second C103");
            check(s.dispatchNext().getCurrentCall().getCallId().equals("C101"), "third C101");
        });

        test("TC2 Tie-break: equal severity is first come, first served", () -> {
            DispatchService s = new DispatchService();
            s.registerCall("A", "0171000011", "X", "Stroke", 2);
            s.registerCall("B", "0171000012", "Y", "Stroke", 2);
            s.registerCall("C", "0171000013", "Z", "Stroke", 2);
            check(s.dispatchNext().getCurrentCall().getCallId().equals("C101"), "C101 first");
            check(s.dispatchNext().getCurrentCall().getCallId().equals("C102"), "C102 second");
        });

        test("TC3 Heap stays correct for 100 random calls (grows past start capacity)", () -> {
            CallPriorityQueue pq = new CallPriorityQueue(2);
            java.util.Random r = new java.util.Random(7);
            for (int i = 0; i < 100; i++) {
                pq.insert(new EmergencyCall("C" + i, i, "N", "0170000000", "L", "T", 1 + r.nextInt(4)));
            }
            EmergencyCall prev = pq.extractMin();
            int count = 1;
            while (!pq.isEmpty()) {
                EmergencyCall cur = pq.extractMin();
                check(prev.compareTo(cur) < 0, "out of order at " + cur.getCallId());
                prev = cur;
                count++;
            }
            check(count == 100, "count 100");
        });

        test("TC4 Search finds C101 in history, pending and active calls", () -> {
            DispatchService s = new DispatchService();
            s.registerCall("Rahim", "0171000001", "Mirpur", "Fall", 3);
            s.registerCall("Nadia", "0171000002", "Dhanmondi", "Cardiac", 1);
            check(s.searchById("C101").getStatus().name().equals("PENDING"), "pending found");
            Ambulance a = s.dispatchNext();   // C102
            check(s.searchById("c102").getStatus().name().equals("DISPATCHED"), "active found, case-insensitive");
            s.completeTrip(a.getId(), 12);    // C102 done, C101 auto-sent
            check(s.searchById("C102").getStatus().name().equals("COMPLETED"), "history found");
        });

        test("TC5 Insertion Sort by response time: 25, 8, 15, 8 -> 8, 8, 15, 25 (stable)", () -> {
            EmergencyCall[] t = new EmergencyCall[4];
            int[] mins = {25, 8, 15, 8};
            for (int i = 0; i < 4; i++) {
                t[i] = new EmergencyCall("C" + (101 + i), 101 + i, "N", "0170000000", "L", "T", 1);
                t[i].markCompleted(mins[i]);
            }
            TripAlgorithms.insertionSortByResponseTime(t);
            check(t[0].getCallId().equals("C102") && t[1].getCallId().equals("C104"), "8,8 stable");
            check(t[2].getResponseMinutes() == 15 && t[3].getResponseMinutes() == 25, "15,25");
        });

        test("TC6 Busy fleet: call waits, then is auto-sent when an ambulance is freed", () -> {
            DispatchService s = new DispatchService(1);
            s.registerCall("A", "0171000021", "X", "Burn", 2);
            s.registerCall("B", "0171000022", "Y", "Stroke", 1);
            Ambulance a = s.dispatchNext();                  // C102 (sev 1)
            expectThrows(IllegalStateException.class, s::dispatchNext);
            check(s.peekNext().getCallId().equals("C101"), "C101 still waiting");
            DispatchService.CompletionResult r = s.completeTrip(a.getId(), 9);
            check(r.autoDispatched != null && r.autoDispatched.getCallId().equals("C101"), "C101 auto-sent");
            check(s.getStats().pending == 0, "queue now empty");
        });

        test("TC7 Statistics: count, average, fastest, slowest", () -> {
            DispatchService s = new DispatchService(2);
            s.registerCall("A", "0171000031", "X", "T", 1);
            s.registerCall("B", "0171000032", "Y", "T", 2);
            Ambulance a1 = s.dispatchNext();
            Ambulance a2 = s.dispatchNext();
            s.completeTrip(a1.getId(), 10);
            s.completeTrip(a2.getId(), 20);
            DispatchService.Stats st = s.getStats();
            check(st.completed == 2 && st.averageResponse == 15.0, "avg 15");
            check(st.fastest.getResponseMinutes() == 10 && st.slowest.getResponseMinutes() == 20, "min/max");
        });

        // ---------- empty structures ----------
        test("TC8 Empty queue: peek and extract return null; dispatch gives a clear error", () -> {
            CallPriorityQueue pq = new CallPriorityQueue();
            check(pq.peek() == null && pq.extractMin() == null && pq.isEmpty(), "empty heap");
            expectThrows(IllegalStateException.class, () -> new DispatchService().dispatchNext());
        });

        test("TC9 Empty history: search, sort and display do not crash", () -> {
            TripHistoryList h = new TripHistoryList();
            check(h.searchById("C101") == null, "not found");
            check(h.toArray().length == 0 && h.display().contains("no completed"), "empty display");
            TripAlgorithms.insertionSortByResponseTime(h.toArray());
            check(new DispatchService().getStats().averageResponse == 0, "avg 0");
        });

        test("TC10 Linked list head and tail: single node, then many", () -> {
            TripHistoryList h = new TripHistoryList();
            EmergencyCall a = new EmergencyCall("C101", 101, "N", "0170000000", "L", "T", 1);
            h.addLast(a);
            check(h.getFirst() == a && h.getLast() == a && h.size() == 1, "one node is head and tail");
            EmergencyCall b = new EmergencyCall("C102", 102, "N", "0170000000", "L", "T", 1);
            h.addLast(b);
            check(h.getFirst() == a && h.getLast() == b && h.size() == 2, "tail moved");
            check(h.searchById("C102") == b, "search last node");
        });

        // ---------- invalid input ----------
        test("TC11 Invalid: unknown ID C999 -> not found (null)", () -> {
            check(new DispatchService().searchById("C999") == null, "not found");
        });

        test("TC12 Invalid: blank name, bad phone, blank location, severity 0 and 5", () -> {
            DispatchService s = new DispatchService();
            expectThrows(IllegalArgumentException.class, () -> s.registerCall("  ", "0171000041", "X", "T", 1));
            expectThrows(IllegalArgumentException.class, () -> s.registerCall("Ali", "12ab", "X", "T", 1));
            expectThrows(IllegalArgumentException.class, () -> s.registerCall("Ali", "0171000041", "", "T", 1));
            expectThrows(IllegalArgumentException.class, () -> s.registerCall("Ali", "0171000041", "X", "T", 0));
            expectThrows(IllegalArgumentException.class, () -> s.registerCall("Ali", "0171000041", "X", "T", 5));
            expectThrows(IllegalArgumentException.class, () -> s.searchById(" "));
            check(s.getStats().pending == 0, "nothing was added");
        });

        test("TC13 Invalid: complete a free ambulance / unknown ambulance", () -> {
            DispatchService s = new DispatchService();
            expectThrows(IllegalStateException.class, () -> s.completeTrip("A-01", 10));
            expectThrows(IllegalArgumentException.class, () -> s.completeTrip("A-99", 10));
        });

        // ---------- duplicates ----------
        test("TC14 Duplicate: same phone with an open call is refused; allowed after completion", () -> {
            DispatchService s = new DispatchService();
            s.registerCall("Ali", "0171000051", "X", "T", 2);
            expectThrows(IllegalArgumentException.class, () -> s.registerCall("Ali", "017-1000-051", "X", "T", 2));
            Ambulance a = s.dispatchNext();
            expectThrows(IllegalArgumentException.class, () -> s.registerCall("Ali", "0171000051", "X", "T", 2));
            s.completeTrip(a.getId(), 5);
            check(s.registerCall("Ali", "0171000051", "X", "T", 2).getCallId().equals("C102"), "new call ok");
        });

        // ---------- boundary ----------
        test("TC15 Boundary: severity 1 and 4, response 1 and 240 ok; 0 and 241 refused", () -> {
            DispatchService s = new DispatchService(2);
            s.registerCall("A", "0171000061", "X", "T", 1);
            s.registerCall("B", "0171000062", "Y", "T", 4);
            Ambulance a1 = s.dispatchNext();
            Ambulance a2 = s.dispatchNext();
            expectThrows(IllegalArgumentException.class, () -> s.completeTrip(a1.getId(), 0));
            expectThrows(IllegalArgumentException.class, () -> s.completeTrip(a1.getId(), 241));
            s.completeTrip(a1.getId(), 1);
            s.completeTrip(a2.getId(), 240);
            check(s.getStats().completed == 2, "both completed");
        });

        test("TC16 Boundary: every ambulance busy, then all freed", () -> {
            DispatchService s = new DispatchService(3);
            for (int i = 0; i < 3; i++) s.registerCall("P", "017100007" + i, "X", "T", 2);
            for (int i = 0; i < 3; i++) s.dispatchNext();
            check(s.getStats().freeAmbulances == 0, "0 free");
            Ambulance[] f = s.getFleet();
            for (int i = 0; i < 3; i++) s.completeTrip(f[i].getId(), 10 + i);
            check(s.getStats().freeAmbulances == 3, "3 free");
        });

        test("TC17 Demo data loaded twice: second time adds nothing (no half-load, no crash)", () -> {
            DispatchService s = new DispatchService();
            check(s.loadDemoData() == 5, "5 added");
            check(s.loadDemoData() == 0 && s.getStats().pending == 5, "0 added, still 5");
        });

        test("TC18 Names in any alphabet are accepted (e.g. Bangla), digits are not", () -> {
            DispatchService s = new DispatchService();
            check(s.registerCall("\u09B0\u09B9\u09BF\u09AE", "0171000081", "Mirpur", "Fall", 4) != null, "Bangla name");
            expectThrows(IllegalArgumentException.class, () -> s.registerCall("R2D2", "0171000082", "X", "T", 1));
        });

        System.out.println();
        System.out.println(passed + " passed, " + failed + " failed");
        if (failed > 0) System.exit(1);
    }

    // ---------- tiny test helpers ----------

    interface Body { void run() throws Exception; }

    private static void test(String name, Body body) {
        number++;
        try {
            body.run();
            passed++;
            System.out.println("PASS  " + name);
        } catch (Throwable e) {
            failed++;
            System.out.println("FAIL  " + name + "  ->  " + e.getMessage());
        }
    }

    private static void check(boolean ok, String what) {
        if (!ok) throw new AssertionError(what);
    }

    private static void expectThrows(Class<? extends Throwable> type, Body body) {
        try {
            body.run();
        } catch (Throwable e) {
            if (type.isInstance(e)) return;
            throw new AssertionError("expected " + type.getSimpleName() + " but got " + e);
        }
        throw new AssertionError("expected " + type.getSimpleName() + " but nothing was thrown");
    }
}
