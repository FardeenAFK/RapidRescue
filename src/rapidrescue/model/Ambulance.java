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
 * Written by: Md Fardeen Islam (1702600414) - ambulance model for the fleet array
 */
package rapidrescue.model;

/** One ambulance in the fixed-size fleet array. Free when it has no current call. */
public class Ambulance {

    private final String id;
    private EmergencyCall currentCall;
    private int tripsCompleted;

    public Ambulance(String id) {
        this.id = id;
    }

    public boolean isAvailable() {
        return currentCall == null;
    }

    public void assign(EmergencyCall call) {
        this.currentCall = call;
        call.markDispatched(id);
    }

    /** Frees the ambulance and returns the call it was serving. */
    public EmergencyCall release() {
        EmergencyCall done = currentCall;
        currentCall = null;
        tripsCompleted++;
        return done;
    }

    public String getId() { return id; }
    public EmergencyCall getCurrentCall() { return currentCall; }
    public int getTripsCompleted() { return tripsCompleted; }

    @Override
    public String toString() {
        return id + " | " + (isAvailable() ? "Available" : "On trip -> " + currentCall.getCallId());
    }
}
