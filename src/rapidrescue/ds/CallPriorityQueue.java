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
 * Written by: Km TARIFUL ISLAM SHOCCHO (1702500411) - min-heap priority queue
 */
package rapidrescue.ds;

import rapidrescue.model.EmergencyCall;

/**
 * DATA STRUCTURE 1 (built by the team): Priority Queue as an array-based MIN-HEAP.
 *
 * The most urgent call (lowest severity number, then earliest arrival) is always at heap[0].
 *
 * Index rules for node i:
 *   parent = (i - 1) / 2
 *   left   = 2 * i + 1
 *   right  = 2 * i + 2
 *
 * insert      O(log n)  - add at the end, bubble up
 * extractMin  O(log n)  - move last to the root, bubble down
 * peek        O(1)      - read heap[0]
 */
public class CallPriorityQueue {

    private static final int DEFAULT_CAPACITY = 8;

    private EmergencyCall[] heap;
    private int size;

    public CallPriorityQueue() {
        this(DEFAULT_CAPACITY);
    }

    public CallPriorityQueue(int capacity) {
        if (capacity < 1) capacity = DEFAULT_CAPACITY;
        heap = new EmergencyCall[capacity];
        size = 0;
    }

    /** Adds a call and restores the heap order. O(log n) (amortised, array doubles when full). */
    public void insert(EmergencyCall call) {
        if (call == null) throw new IllegalArgumentException("Call cannot be null");
        if (size == heap.length) grow();
        heap[size] = call;
        upHeap(size);
        size++;
    }

    /** Removes and returns the most urgent call, or null when the queue is empty. O(log n). */
    public EmergencyCall extractMin() {
        if (isEmpty()) return null;
        EmergencyCall min = heap[0];
        size--;
        heap[0] = heap[size];
        heap[size] = null;
        if (size > 0) downHeap(0);
        return min;
    }

    /** Returns the most urgent call without removing it, or null when empty. O(1). */
    public EmergencyCall peek() {
        return isEmpty() ? null : heap[0];
    }

    public int size() { return size; }

    public boolean isEmpty() { return size == 0; }

    /** Copy of the heap array in heap order (not fully sorted). O(n). */
    public EmergencyCall[] toArray() {
        EmergencyCall[] copy = new EmergencyCall[size];
        for (int i = 0; i < size; i++) copy[i] = heap[i];
        return copy;
    }

    /**
     * All calls in dispatch order, without changing this queue:
     * copy into a second heap and extract every element. O(n log n).
     */
    public EmergencyCall[] toPriorityOrder() {
        CallPriorityQueue temp = new CallPriorityQueue(Math.max(size, 1));
        for (int i = 0; i < size; i++) temp.insert(heap[i]);
        EmergencyCall[] ordered = new EmergencyCall[size];
        for (int i = 0; i < ordered.length; i++) ordered[i] = temp.extractMin();
        return ordered;
    }

    // ---------- heap helpers ----------

    private void upHeap(int i) {
        while (i > 0) {
            int parent = (i - 1) / 2;
            if (heap[i].compareTo(heap[parent]) < 0) {
                swap(i, parent);
                i = parent;
            } else {
                break;
            }
        }
    }

    private void downHeap(int i) {
        while (true) {
            int left = 2 * i + 1;
            int right = 2 * i + 2;
            int smallest = i;
            if (left < size && heap[left].compareTo(heap[smallest]) < 0) smallest = left;
            if (right < size && heap[right].compareTo(heap[smallest]) < 0) smallest = right;
            if (smallest == i) break;
            swap(i, smallest);
            i = smallest;
        }
    }

    private void swap(int a, int b) {
        EmergencyCall t = heap[a];
        heap[a] = heap[b];
        heap[b] = t;
    }

    private void grow() {
        EmergencyCall[] bigger = new EmergencyCall[heap.length * 2];
        for (int i = 0; i < size; i++) bigger[i] = heap[i];
        heap = bigger;
    }
}
