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
 * Written by: MD Zahirul Islam (1702600421) - singly linked list with tail
 */
package rapidrescue.ds;

import rapidrescue.model.EmergencyCall;

/**
 * DATA STRUCTURE 2 (built by the team): Singly Linked List with a tail reference.
 *
 *   head
 *    |
 *  [C102] -> [C103] -> [C101] -> null
 *                         |
 *                        tail
 *
 * addLast     O(1)  - the tail reference means no walk to the end
 * searchById  O(n)  - Linear Search from head to null
 * display     O(n)  - traversal
 * toArray     O(n)  - copy for sorting (so the list itself keeps completion order)
 */
public class TripHistoryList {

    /** One box of the list: the data plus the link to the next box. */
    private static class Node {
        EmergencyCall data;
        Node next;

        Node(EmergencyCall data) {
            this.data = data;
            this.next = null;
        }
    }

    private Node head;
    private Node tail;
    private int size;

    /** Appends a completed trip at the end. O(1). */
    public void addLast(EmergencyCall call) {
        if (call == null) throw new IllegalArgumentException("Call cannot be null");
        Node node = new Node(call);
        if (head == null) {          // empty list: new node is both head and tail
            head = node;
            tail = node;
        } else {
            tail.next = node;        // (1) old tail points to the new node
            tail = node;             // (2) tail moves to the new node
        }
        size++;
    }

    /**
     * ALGORITHM 1 - Linear Search on the linked list.
     * Walks from head to null and compares each call ID. O(n) worst case.
     */
    public EmergencyCall searchById(String callId) {
        if (callId == null) return null;
        Node current = head;
        while (current != null) {
            if (current.data.getCallId().equalsIgnoreCase(callId.trim())) {
                return current.data;
            }
            current = current.next;
        }
        return null;
    }

    /** Traversal: one line per trip, in completion order. O(n). */
    public String display() {
        if (head == null) return "(no completed trips yet)";
        StringBuilder sb = new StringBuilder();
        Node temp = head;
        while (temp != null) {
            sb.append(temp.data.getCallId())
              .append(" | ").append(temp.data.getEmergencyType())
              .append(" | Sev ").append(temp.data.getSeverity())
              .append(" | ").append(temp.data.getAmbulanceId())
              .append(" | ").append(temp.data.getResponseMinutes()).append(" min\n");
            temp = temp.next;
        }
        return sb.toString();
    }

    /** Copies the list into an array (completion order). O(n). */
    public EmergencyCall[] toArray() {
        EmergencyCall[] arr = new EmergencyCall[size];
        Node temp = head;
        int i = 0;
        while (temp != null) {
            arr[i++] = temp.data;
            temp = temp.next;
        }
        return arr;
    }

    public int size() { return size; }

    public boolean isEmpty() { return size == 0; }

    public EmergencyCall getFirst() { return head == null ? null : head.data; }

    public EmergencyCall getLast() { return tail == null ? null : tail.data; }
}
