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
 * Written by: Km TARIFUL ISLAM SHOCCHO (1702500411) - call model and severity ordering (compareTo)
 */
package rapidrescue.model;

import java.time.LocalTime;
import java.time.format.DateTimeFormatter;

/**
 * One emergency call. Calls are ordered by severity first (1 = most urgent),
 * then by arrival number, so two calls with the same severity are served
 * in the order they came in (tie-break from slide 9).
 */
public class EmergencyCall implements Comparable<EmergencyCall> {

    public static final int MIN_SEVERITY = 1;
    public static final int MAX_SEVERITY = 4;
    private static final String[] SEVERITY_NAMES = {"", "Critical", "Serious", "Moderate", "Minor"};
    private static final DateTimeFormatter TIME = DateTimeFormatter.ofPattern("HH:mm:ss");

    private final String callId;
    private final int arrivalNo;
    private final String callerName;
    private final String phone;
    private final String location;
    private final String emergencyType;
    private final int severity;
    private final String registeredAt;
    private final long registeredMillis = System.currentTimeMillis();
    private long dispatchedMillis;

    private CallStatus status = CallStatus.PENDING;
    private String ambulanceId = "-";
    private int responseMinutes = -1;

    public EmergencyCall(String callId, int arrivalNo, String callerName, String phone,
                         String location, String emergencyType, int severity) {
        this.callId = callId;
        this.arrivalNo = arrivalNo;
        this.callerName = callerName;
        this.phone = phone;
        this.location = location;
        this.emergencyType = emergencyType;
        this.severity = severity;
        this.registeredAt = LocalTime.now().format(TIME);
    }

    /** Smaller result = more urgent. Severity first, then arrival order. */
    @Override
    public int compareTo(EmergencyCall other) {
        if (severity != other.severity) {
            return Integer.compare(severity, other.severity);
        }
        return Integer.compare(arrivalNo, other.arrivalNo);
    }

    public static String severityName(int severity) {
        if (severity < MIN_SEVERITY || severity > MAX_SEVERITY) return "Unknown";
        return SEVERITY_NAMES[severity];
    }

    public void markDispatched(String ambulanceId) {
        this.ambulanceId = ambulanceId;
        this.dispatchedMillis = System.currentTimeMillis();
        this.status = CallStatus.DISPATCHED;
    }

    public void markCompleted(int responseMinutes) {
        this.responseMinutes = responseMinutes;
        this.status = CallStatus.COMPLETED;
    }

    public String getCallId() { return callId; }
    public int getArrivalNo() { return arrivalNo; }
    public String getCallerName() { return callerName; }
    public String getPhone() { return phone; }
    public String getLocation() { return location; }
    public String getEmergencyType() { return emergencyType; }
    public int getSeverity() { return severity; }
    public String getSeverityName() { return severityName(severity); }
    public String getRegisteredAt() { return registeredAt; }

    /** Whole minutes since the call came in (used for live waiting times). */
    public int minutesSinceCall() { return (int) ((System.currentTimeMillis() - registeredMillis) / 60000); }

    /** Whole minutes since an ambulance was sent, or 0 if it has not been sent. */
    public int minutesSinceDispatch() {
        return dispatchedMillis == 0 ? 0 : (int) ((System.currentTimeMillis() - dispatchedMillis) / 60000);
    }
    public CallStatus getStatus() { return status; }
    public String getAmbulanceId() { return ambulanceId; }
    public int getResponseMinutes() { return responseMinutes; }

    /** One-line summary, e.g. "C102 | Cardiac arrest | Sev 1 (Critical) | Dhanmondi". */
    @Override
    public String toString() {
        return callId + " | " + emergencyType + " | Sev " + severity + " (" + getSeverityName() + ") | " + location;
    }

    public String details() {
        StringBuilder sb = new StringBuilder();
        sb.append("Call ID     : ").append(callId).append('\n');
        sb.append("Status      : ").append(status).append('\n');
        sb.append("Severity    : ").append(severity).append(" (").append(getSeverityName()).append(")\n");
        sb.append("Emergency   : ").append(emergencyType).append('\n');
        sb.append("Location    : ").append(location).append('\n');
        sb.append("Caller      : ").append(callerName).append(" (").append(phone).append(")\n");
        sb.append("Registered  : ").append(registeredAt).append('\n');
        sb.append("Ambulance   : ").append(ambulanceId).append('\n');
        sb.append("Response    : ").append(responseMinutes < 0 ? "-" : responseMinutes + " min");
        return sb.toString();
    }
}
