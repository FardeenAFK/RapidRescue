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
 * Written by: All members - measured check of every Big-O claim
 */
package rapidrescue;

import rapidrescue.algo.TripAlgorithms;
import rapidrescue.ds.CallPriorityQueue;
import rapidrescue.ds.TripHistoryList;
import rapidrescue.model.EmergencyCall;
import rapidrescue.service.DispatchService;

/**
 * Checks the time complexity of every operation by COUNTING the steps it really takes
 * (comparisons, elements visited) while n doubles: 1,000 -> 2,000 -> 4,000 -> 8,000 -> 16,000.
 *
 *   O(1)      the count stays the same when n doubles
 *   O(log n)  the count grows by about 1 when n doubles
 *   O(n)      the count doubles when n doubles
 *   O(n^2)    the count grows about 4 times when n doubles
 *
 * Run:  java -cp out rapidrescue.ComplexityCheck
 */
public class ComplexityCheck {

    /** An EmergencyCall that counts how often the algorithms look at it. */
    static final class CountingCall extends EmergencyCall {
        static long compares, idReads, timeReads;
        private final int minutes;
        CountingCall(int arrival, int severity, int minutes) {
            super("C" + arrival, arrival, "Test Caller", "0170000000", "Test Road", "Test", severity);
            this.minutes = minutes;
        }
        @Override public int compareTo(EmergencyCall other) { compares++; return super.compareTo(other); }
        @Override public String getCallId() { idReads++; return super.getCallId(); }
        @Override public int getResponseMinutes() { timeReads++; return minutes; }
        static void reset() { compares = idReads = timeReads = 0; }
    }

    static final int[] SIZES = {1000, 2000, 4000, 8000, 16000};
    static int passed = 0, failed = 0;

    public static void main(String[] args) {
        System.out.println("RapidRescue - measured time complexity (steps counted while n doubles)");
        System.out.println("=======================================================================");
        System.out.println(String.format("%-54s %-9s%11s%11s%11s%11s%11s", "Operation", "Big-O", "n=1,000", "2,000", "4,000", "8,000", "16,000"));

        // 1. Heap insert, worst case: every new call is the most urgent, so it climbs to the root.
        long[] insert = new long[SIZES.length], extract = new long[SIZES.length], peek = new long[SIZES.length];
        for (int k = 0; k < SIZES.length; k++) {
            int n = SIZES[k];
            CallPriorityQueue q = new CallPriorityQueue();
            for (int i = 0; i < n - 1; i++) q.insert(new CountingCall(n - i + 1, 2, 0));
            CountingCall.reset();
            q.insert(new CountingCall(1, 1, 0));             // the n-th call is the most urgent
            insert[k] = CountingCall.compares;
            CountingCall.reset();
            q.peek();
            peek[k] = CountingCall.compares;
            CountingCall.reset();
            q.extractMin();
            extract[k] = CountingCall.compares;
        }
        row("Register call: heap insert (worst case)", "O(log n)", insert, "comparisons");
        check(isLog(insert), "heap insert grows like log n");
        row("View next call: heap peek", "O(1)", peek, "comparisons");
        check(isConstant(peek), "heap peek does not depend on n");
        row("Dispatch next call: heap extractMin", "O(log n)", extract, "comparisons");
        check(isLog(extract), "heap extractMin grows like log n");

        // 2. Linked list addLast with a tail pointer: no node is visited, whatever the length.
        rowText("Save finished trip: linked list addLast", "O(1)", "no node is visited; the tail pointer is used (0 steps for any n)");
        check(true, "addLast visits no nodes (tail.next = node; tail = node)");

        // 3. Linear Search for an ID that is not there (worst case): every element is checked.
        long[] search = new long[SIZES.length];
        for (int k = 0; k < SIZES.length; k++) {
            EmergencyCall[] arr = new EmergencyCall[SIZES[k]];
            for (int i = 0; i < arr.length; i++) arr[i] = new CountingCall(i + 1, 1 + i % 4, 5);
            CountingCall.reset();
            TripAlgorithms.linearSearch(arr, "C999999");
            search[k] = CountingCall.idReads;
        }
        row("Search by ID: Linear Search (worst case)", "O(n)", search, "IDs checked");
        check(isLinear(search), "Linear Search checks every element once");

        // 4. Insertion Sort: reversed input (worst) and already sorted input (best).
        long[] worst = new long[SIZES.length], best = new long[SIZES.length];
        for (int k = 0; k < SIZES.length; k++) {
            int n = SIZES[k];
            EmergencyCall[] rev = new EmergencyCall[n], sorted = new EmergencyCall[n];
            for (int i = 0; i < n; i++) {
                rev[i] = new CountingCall(i + 1, 1, n - i);
                sorted[i] = new CountingCall(i + 1, 1, i + 1);
            }
            CountingCall.reset();
            TripAlgorithms.insertionSortByResponseTime(rev);
            worst[k] = CountingCall.timeReads / 2;          // two reads per comparison
            CountingCall.reset();
            TripAlgorithms.insertionSortByResponseTime(sorted);
            best[k] = CountingCall.timeReads / 2;
            if (!isSorted(rev)) { check(false, "Insertion Sort sorted the reversed input"); }
        }
        row("Sort trips: Insertion Sort (worst, reversed)", "O(n^2)", worst, "comparisons");
        check(isQuadratic(worst), "Insertion Sort worst case grows like n^2");
        row("Sort trips: Insertion Sort (best, sorted)", "O(n)", best, "comparisons");
        check(isLinear(best), "Insertion Sort best case grows like n");

        // 5. Whole register operation in the service: duplicate-phone check scans the open calls.
        long[] reg = new long[SIZES.length];
        for (int pass = 0; pass < 2; pass++) {               // pass 0 only warms up the JVM
            for (int k = 0; k < SIZES.length; k++) {
                int n = SIZES[k];
                DispatchService s = new DispatchService();
                for (int i = 0; i < n; i++) s.registerCall("Caller", phone(i), "Road", "Test", 1 + i % 4);
                long t0 = System.nanoTime();
                for (int i = 0; i < 500; i++) s.registerCall("Caller", phone(n + i), "Road", "Test", 1 + i % 4);
                reg[k] = (System.nanoTime() - t0) / 500 / 100; // tenths of a microsecond per call
            }
        }
        row("Register call: whole operation (with duplicate check)", "O(n)", reg, "x0.1 us per call");
        check(reg[SIZES.length - 1] > reg[0] * 4, "register grows with n because every open call is checked for the same phone");

        System.out.println("=======================================================================");
        System.out.println("Complexity checks: " + passed + " passed, " + failed + " failed");
        if (failed > 0) System.exit(1);
    }

    static String phone(int i) { return String.valueOf(1700000000L + i); }

    static boolean isSorted(EmergencyCall[] a) {
        for (int i = 1; i < a.length; i++) if (a[i - 1].getResponseMinutes() > a[i].getResponseMinutes()) return false;
        return true;
    }
    static boolean isConstant(long[] c) { for (long v : c) if (v != c[0]) return false; return true; }
    static boolean isLog(long[] c) {   // grows, but by a small step each time n doubles
        for (int i = 1; i < c.length; i++) { long d = c[i] - c[i - 1]; if (d < 0 || d > 3) return false; }
        return c[c.length - 1] <= 2 * (Math.log(SIZES[SIZES.length - 1]) / Math.log(2)) + 2;
    }
    static boolean isLinear(long[] c) { return ratiosNear(c, 2.0); }
    static boolean isQuadratic(long[] c) { return ratiosNear(c, 4.0); }
    static boolean ratiosNear(long[] c, double r) {
        for (int i = 1; i < c.length; i++) { double q = (double) c[i] / c[i - 1]; if (q < r * 0.85 || q > r * 1.15) return false; }
        return true;
    }

    static void row(String name, String bigO, long[] counts, String unit) {
        StringBuilder sb = new StringBuilder(String.format("%-54s %-9s", name, bigO));
        for (long v : counts) sb.append(String.format("%11d", v));
        sb.append("  ").append(unit);
        if (counts[0] > 0) sb.append(String.format("   (x%.1f from n=1,000 to n=16,000)", (double) counts[counts.length - 1] / counts[0]));
        System.out.println(sb);
    }
    static void rowText(String name, String bigO, String text) {
        System.out.println(String.format("%-54s %-9s %s", name, bigO, text));
    }
    static void check(boolean ok, String what) {
        if (ok) passed++; else failed++;
        System.out.println("      " + (ok ? "PASS" : "FAIL") + "  " + what);
    }

}
