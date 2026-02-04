/**
 * A generic FIFO (First-In-First-Out) queue implementation.
 * <p>
 * This class wraps a DoublyLinkedList to provide standard queue operations with
 * O(1) time complexity for enqueue, dequeue, and peek operations.
 * 
 * @param <Payload> the type of elements stored in the queue
 */
public class Queue<Payload> {
    final private DoublyLinkedList<Payload> queue;
    private int size;

    /**
     * Creates an empty queue.
     */
    public Queue() {
        this.queue = new DoublyLinkedList<>();
        this.size = 0;
    }

    /**
     * Adds an element to the rear of the queue.
     * <p>
     * Time Complexity: O(1)
     * 
     * @param payload the element to be added to the queue
     */
    public void enqueue(Payload payload) {
        this.queue.addLast(payload);
        this.size++;
    }

    /**
     * Removes and returns the element at the front of the queue.
     * <p>
     * Time Complexity: O(1)
     * 
     * @return the element at the front of the queue, or null if the queue is empty
     */
    public Payload dequeue() {
        Payload payload = this.queue.removeFirst();
        this.size--;
        return payload;
    }

    /**
     * Returns the element at the front of the queue without removing it.
     * <p>
     * Time Complexity: O(1)
     * 
     * @return the element at the front of the queue, or null if the queue is empty
     */
    public Payload peek() {
        return this.queue.getFirst();
    }

    /**
     * Returns the number of elements currently in the queue.
     * <p>
     * Time Complexity: O(1)
     * 
     * @return the current size of the queue
     */
    public int getSize() {
        return this.size;
    }

    /**
     * Returns true if the queue is empty.
     * <p>
     * Time Complexity: O(1)
     * 
     * @return true if the queue is empty, false otherwise
     */
    public boolean isEmpty() {
        return this.size == 0;
    }
}