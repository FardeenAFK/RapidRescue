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
 * Written by: Km TARIFUL ISLAM SHOCCHO (1702500411) - register, validation, duplicates, dispatch
 *             MD Zahirul Islam (1702600421) - complete trip, auto-dispatch, search
 *             Md Fardeen Islam (1702600414) - fleet array, statistics
 */
package rapidrescue.service;

import rapidrescue.algo.TripAlgorithms;
import rapidrescue.ds.CallPriorityQueue;
import rapidrescue.ds.TripHistoryList;
import rapidrescue.model.Ambulance;
import rapidrescue.model.EmergencyCall;

/**
 * All dispatch logic. Uses exactly three data structures:
 *   1. CallPriorityQueue  (min-heap, built by team)  - pending calls
 *   2. TripHistoryList    (singly linked list, built by team) - completed trips
 *   3. Ambulance[]        (Java array, fixed size)   - the fleet
 * and two algorithms: Linear Search and Insertion Sort.
 *
 * Both the console Main and the GUI call this class, so the logic lives in one place.
 */
public class DispatchService {

    public static final int DEFAULT_FLEET_SIZE = 5;
    public static final int MIN_RESPONSE = 1;
    public static final int MAX_RESPONSE = 240;
    private static final int FIRST_CALL_NUMBER = 101;

    private final CallPriorityQueue pending = new CallPriorityQueue();
    private final TripHistoryList history = new TripHistoryList();
    private final Ambulance[] fleet;
    private int nextCallNumber = FIRST_CALL_NUMBER;
    private int totalRegistered = 0;

    /** Result of completing a trip: the finished call and, if one was waiting, the call sent next. */
    public static class CompletionResult {
        public final EmergencyCall completed;
        public final EmergencyCall autoDispatched;   // null when nothing was waiting
        public final String ambulanceId;

        CompletionResult(EmergencyCall completed, EmergencyCall autoDispatched, String ambulanceId) {
            this.completed = completed;
            this.autoDispatched = autoDispatched;
            this.ambulanceId = ambulanceId;
        }
    }

    public DispatchService() {
        this(DEFAULT_FLEET_SIZE);
    }

    public DispatchService(int fleetSize) {
        if (fleetSize < 1) throw new IllegalArgumentException("Fleet needs at least one ambulance");
        fleet = new Ambulance[fleetSize];
        for (int i = 0; i < fleetSize; i++) {
            fleet[i] = new Ambulance(String.format("A-%02d", i + 1));
        }
    }

    // ------------------------------------------------------------------ register

    /**
     * Validates input, generates the next call ID (C101, C102, ...) and inserts the
     * call into the min-heap. O(log n) for the heap insert.
     *
     * @throws IllegalArgumentException with a readable message for any invalid field
     *         or a duplicate (same phone number already has an open call).
     */
    public EmergencyCall registerCall(String callerName, String phone, String location,
                                      String emergencyType, int severity) {
        String name = clean(callerName);
        String ph = clean(phone).replace(" ", "").replace("-", "");
        String loc = clean(location);
        String type = clean(emergencyType);

        if (name.isEmpty()) throw new IllegalArgumentException("Caller name is required.");
        if (name.length() > 40) throw new IllegalArgumentException("Caller name is too long (max 40 characters).");
        if (!name.matches("[\\p{L}\\p{M} .'-]+")) throw new IllegalArgumentException("Caller name can only contain letters, spaces, . ' -");
        if (!ph.matches("\\+?[0-9]{7,15}")) throw new IllegalArgumentException("Phone must be 7 to 15 digits (an optional + in front).");
        if (loc.isEmpty()) throw new IllegalArgumentException("Location is required.");
        if (loc.length() > 60) throw new IllegalArgumentException("Location is too long (max 60 characters).");
        if (type.isEmpty()) throw new IllegalArgumentException("Emergency type is required.");
        if (type.length() > 40) throw new IllegalArgumentException("Emergency type is too long (max 40 characters).");
        if (severity < EmergencyCall.MIN_SEVERITY || severity > EmergencyCall.MAX_SEVERITY) {
            throw new IllegalArgumentException("Severity must be 1 (Critical) to 4 (Minor).");
        }

        EmergencyCall open = findOpenCallByPhone(ph);
        if (open != null) {
            throw new IllegalArgumentException("Duplicate: phone " + ph + " already has an open call ("
                    + open.getCallId() + ", " + open.getStatus() + ").");
        }

        int number = nextCallNumber++;
        EmergencyCall call = new EmergencyCall("C" + number, number, name, ph, loc, type, severity);
        pending.insert(call);
        totalRegistered++;
        return call;
    }

    // ------------------------------------------------------------------ dispatch

    /** The call that will be dispatched next, or null. O(1). */
    public EmergencyCall peekNext() {
        return pending.peek();
    }

    /**
     * Sends the most urgent call to the first free ambulance.
     * If every ambulance is busy, the call STAYS in the queue (slide 9, challenge 3).
     * O(log n) heap extract + O(m) scan of the fleet array.
     *
     * @return the ambulance that was assigned (its current call is the dispatched call)
     * @throws IllegalStateException when there is no pending call or no free ambulance
     */
    public Ambulance dispatchNext() {
        if (pending.isEmpty()) throw new IllegalStateException("No pending calls to dispatch.");
        Ambulance free = findFreeAmbulance();
        if (free == null) {
            throw new IllegalStateException("All " + fleet.length + " ambulances are busy. "
                    + pending.peek().getCallId() + " stays first in the queue.");
        }
        EmergencyCall call = pending.extractMin();
        free.assign(call);
        return free;
    }

    // ------------------------------------------------------------------ complete

    /**
     * Ambulance reports the trip done: the call goes to the history list (O(1) append),
     * the ambulance is freed, and if calls are waiting the most urgent one is sent to
     * this ambulance straight away.
     */
    public CompletionResult completeTrip(String ambulanceId, int responseMinutes) {
        Ambulance amb = findAmbulance(ambulanceId);
        if (amb == null) throw new IllegalArgumentException("No ambulance with ID " + ambulanceId + ".");
        if (amb.isAvailable()) throw new IllegalStateException(amb.getId() + " is not on a trip.");
        if (responseMinutes < MIN_RESPONSE || responseMinutes > MAX_RESPONSE) {
            throw new IllegalArgumentException("Response time must be " + MIN_RESPONSE + " to " + MAX_RESPONSE + " minutes.");
        }

        EmergencyCall done = amb.release();
        done.markCompleted(responseMinutes);
        history.addLast(done);

        EmergencyCall next = null;
        if (!pending.isEmpty()) {
            next = pending.extractMin();
            amb.assign(next);
        }
        return new CompletionResult(done, next, amb.getId());
    }

    // ------------------------------------------------------------------ search & sort

    /**
     * Finds a call anywhere in the system with Linear Search:
     * history (linked list) -> pending (heap array) -> fleet (array). O(n).
     */
    public EmergencyCall searchById(String callId) {
        if (callId == null || callId.trim().isEmpty()) {
            throw new IllegalArgumentException("Enter a call ID, for example C101.");
        }
        EmergencyCall found = history.searchById(callId);
        if (found != null) return found;
        found = TripAlgorithms.linearSearch(pending.toArray(), callId);
        if (found != null) return found;
        return TripAlgorithms.linearSearch(activeCalls(), callId);
    }

    /** Completed trips sorted by response time with Insertion Sort. The list itself is not changed. */
    public EmergencyCall[] historySortedByResponse() {
        EmergencyCall[] trips = history.toArray();
        TripAlgorithms.insertionSortByResponseTime(trips);
        return trips;
    }

    public EmergencyCall[] historyInCompletionOrder() {
        return history.toArray();
    }

    public String historyText() {
        return history.display();
    }

    public EmergencyCall[] pendingInPriorityOrder() {
        return pending.toPriorityOrder();
    }

    /** Copy of the fleet array (callers cannot replace ambulances). */
    public Ambulance[] getFleet() {
        Ambulance[] copy = new Ambulance[fleet.length];
        for (int i = 0; i < fleet.length; i++) copy[i] = fleet[i];
        return copy;
    }

    // ------------------------------------------------------------------ statistics

    public Stats getStats() {
        Stats s = new Stats();
        s.totalRegistered = totalRegistered;
        s.pending = pending.size();
        s.fleetSize = fleet.length;
        for (int i = 0; i < fleet.length; i++) {
            if (!fleet[i].isAvailable()) s.onTrip++;
        }
        s.freeAmbulances = fleet.length - s.onTrip;

        EmergencyCall[] trips = history.toArray();
        s.completed = trips.length;
        long sum = 0;
        for (int i = 0; i < trips.length; i++) {
            int t = trips[i].getResponseMinutes();
            sum += t;
            if (s.fastest == null || t < s.fastest.getResponseMinutes()) s.fastest = trips[i];
            if (s.slowest == null || t > s.slowest.getResponseMinutes()) s.slowest = trips[i];
            s.completedBySeverity[trips[i].getSeverity()]++;
        }
        s.averageResponse = trips.length == 0 ? 0 : (double) sum / trips.length;

        EmergencyCall[] waiting = pending.toArray();
        for (int i = 0; i < waiting.length; i++) s.pendingBySeverity[waiting[i].getSeverity()]++;
        return s;
    }

    /** Plain numbers for the statistics screen. Index 1..4 of the arrays = severity level. */
    public static class Stats {
        public int totalRegistered, pending, onTrip, freeAmbulances, fleetSize, completed;
        public double averageResponse;
        public EmergencyCall fastest, slowest;
        public final int[] pendingBySeverity = new int[EmergencyCall.MAX_SEVERITY + 1];
        public final int[] completedBySeverity = new int[EmergencyCall.MAX_SEVERITY + 1];

        public String toText() {
            StringBuilder sb = new StringBuilder();
            sb.append("Calls registered      : ").append(totalRegistered).append('\n');
            sb.append("Waiting in queue      : ").append(pending).append('\n');
            sb.append("Ambulances on trip    : ").append(onTrip).append(" of ").append(fleetSize).append('\n');
            sb.append("Ambulances free       : ").append(freeAmbulances).append('\n');
            sb.append("Trips completed       : ").append(completed).append('\n');
            sb.append("Average response time : ").append(completed == 0 ? "-" : String.format("%.1f min", averageResponse)).append('\n');
            sb.append("Fastest trip          : ").append(fastest == null ? "-" : fastest.getCallId() + " (" + fastest.getResponseMinutes() + " min)").append('\n');
            sb.append("Slowest trip          : ").append(slowest == null ? "-" : slowest.getCallId() + " (" + slowest.getResponseMinutes() + " min)").append('\n');
            sb.append("Waiting by severity   : ");
            for (int s = 1; s <= EmergencyCall.MAX_SEVERITY; s++) {
                sb.append(EmergencyCall.severityName(s)).append(' ').append(pendingBySeverity[s]).append(s < 4 ? ", " : "\n");
            }
            sb.append("Completed by severity : ");
            for (int s = 1; s <= EmergencyCall.MAX_SEVERITY; s++) {
                sb.append(EmergencyCall.severityName(s)).append(' ').append(completedBySeverity[s]).append(s < 4 ? ", " : "");
            }
            return sb.toString();
        }
    }

    // ------------------------------------------------------------------ demo data

    /**
     * Loads the example from the slides so a live demo starts with something to show.
     * A demo caller who still has an open call is skipped, so pressing it twice never
     * half-loads or crashes. Returns how many calls were added.
     */
    public int loadDemoData() {
        String[][] demo = {
                {"Rahim Uddin", "01711000101", "Mirpur 10", "Fall / fracture", "4"},
                {"Nadia Akter", "01711000102", "Dhanmondi 27", "Cardiac arrest", "1"},
                {"Karim Hasan", "01711000103", "Airport Road", "Road accident", "2"},
                {"Sara Khan", "01711000104", "Gulshan 2", "Breathing difficulty", "3"},
                {"Tanvir Ahmed", "01711000105", "Uttara Sector 7", "Stroke", "1"},
        };
        int added = 0;
        for (int i = 0; i < demo.length; i++) {
            if (findOpenCallByPhone(demo[i][1]) != null) continue;
            registerCall(demo[i][0], demo[i][1], demo[i][2], demo[i][3], Integer.parseInt(demo[i][4]));
            added++;
        }
        return added;
    }

    // ------------------------------------------------------------------ helpers

    private Ambulance findFreeAmbulance() {
        for (int i = 0; i < fleet.length; i++) {
            if (fleet[i].isAvailable()) return fleet[i];
        }
        return null;
    }

    private Ambulance findAmbulance(String id) {
        if (id == null) return null;
        for (int i = 0; i < fleet.length; i++) {
            if (fleet[i].getId().equalsIgnoreCase(id.trim())) return fleet[i];
        }
        return null;
    }

    private EmergencyCall[] activeCalls() {
        EmergencyCall[] active = new EmergencyCall[fleet.length];
        for (int i = 0; i < fleet.length; i++) active[i] = fleet[i].getCurrentCall();
        return active;
    }

    private EmergencyCall findOpenCallByPhone(String phone) {
        EmergencyCall[] waiting = pending.toArray();
        for (int i = 0; i < waiting.length; i++) {
            if (waiting[i].getPhone().equals(phone)) return waiting[i];
        }
        for (int i = 0; i < fleet.length; i++) {
            EmergencyCall c = fleet[i].getCurrentCall();
            if (c != null && c.getPhone().equals(phone)) return c;
        }
        return null;
    }

    private static String clean(String s) {
        return s == null ? "" : s.trim();
    }
}
