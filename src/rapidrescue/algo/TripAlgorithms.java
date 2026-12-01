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
 * Written by: MD Zahirul Islam (1702600421) - Linear Search
 *             Md Fardeen Islam (1702600414) - Insertion Sort
 */
package rapidrescue.algo;

import rapidrescue.model.EmergencyCall;

/**
 * The two algorithms of the project, written by hand (no Arrays.sort, no Collections).
 *
 * ALGORITHM 1 - Linear Search   O(n)
 * ALGORITHM 2 - Insertion Sort  O(n^2) worst, O(n) best (already sorted), O(1) extra space
 */
public final class TripAlgorithms {

    private TripAlgorithms() { }

    /**
     * Linear Search on an array of calls (used for pending calls and the fleet).
     * The linked-list version is TripHistoryList.searchById.
     *
     * SEARCH(callId)
     *   FOR i = 0 TO n - 1
     *     IF arr[i].callId equals callId RETURN arr[i]
     *   RETURN not found
     */
    public static EmergencyCall linearSearch(EmergencyCall[] arr, String callId) {
        if (arr == null || callId == null) return null;
        String target = callId.trim();
        for (int i = 0; i < arr.length; i++) {
            if (arr[i] != null && arr[i].getCallId().equalsIgnoreCase(target)) {
                return arr[i];
            }
        }
        return null;
    }

    /**
     * Insertion Sort by response time (ascending, fastest first).
     * Sorts the given array in place. Stable: equal times keep their order.
     *
     * FOR i = 1 TO n - 1
     *   key = trips[i]
     *   j = i - 1
     *   WHILE j >= 0 AND trips[j].response > key.response
     *     trips[j + 1] = trips[j]
     *     j = j - 1
     *   trips[j + 1] = key
     */
    public static void insertionSortByResponseTime(EmergencyCall[] trips) {
        if (trips == null) return;
        for (int i = 1; i < trips.length; i++) {
            EmergencyCall key = trips[i];
            int j = i - 1;
            while (j >= 0 && trips[j].getResponseMinutes() > key.getResponseMinutes()) {
                trips[j + 1] = trips[j];
                j--;
            }
            trips[j + 1] = key;
        }
    }
}
