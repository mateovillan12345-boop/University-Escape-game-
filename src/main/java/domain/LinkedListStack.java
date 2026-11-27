package domain;

import ca.umanitoba.cs.umbrist1.generics.stacks.Stack;

import static com.google.common.base.Preconditions.checkNotNull;
import static com.google.common.base.Preconditions.checkState;


public final class LinkedListStack<T> implements Stack<T> {

    /**
     * One link of the list. Private static inner class: nobody outside LinkedListStack can
     * create or use nodes
     *
     * Class invariant: item != null
     */
    private static class Node<T> {
        private final T item;
        private Node<T> next;

        /**
         * Preconditions: item != null
         * Postconditions: this.item == item && this.next == next
         */
        private Node(T item, Node<T> next) {
            this.item = checkNotNull(item, "Stack items can't be null");
            this.next = next;
            assert this.item == item && this.next == next : "Node was not built correctly";
        }
    }

    private Node<T> top;
    private int size;

    /**
     * Creates an empty stack
     *
     * Postcondition: isEmpty() && size() == 0
     */
    public LinkedListStack() {
        top = null;
        size = 0;
        assert isEmpty() : "New stack should be empty";
        checkInvariant();
    }

    /**
     * Precondition: item != null
     * Postconditions: size() == oldSize + 1 && peek() == item
     */
    @Override
    public void push(T item) {
        checkInvariant();
        checkNotNull(item, "Can't push a null item on the stack");
        int oldSize = size;

        top = new Node<>(item, top);
        size++;

        assert size == oldSize + 1 : "Size did not increase after push";
        assert top.item == item : "Pushed item is not on top";
        checkInvariant();
    }

    /**
     * Precondition: !isEmpty(), if not it throws EmptyStackException (as the interface says)
     * Postconditions: result != null && result was the old top && size() == oldSize - 1
     */
    @Override
    public T pop() throws EmptyStackException {
        checkInvariant();
        if (isEmpty()) {
            throw new EmptyStackException("Can't pop from an empty stack");
        }
        int oldSize = size;
        Node<T> oldTop = top;

        T result = top.item;
        top = top.next;
        size--;

        assert result != null && result == oldTop.item : "Wrong element popped";
        assert size == oldSize - 1 : "Size did not decrease after pop";
        checkInvariant();
        return result;
    }

    /**
     * Precondition: !isEmpty(), if not it throws EmptyStackException
     * Postconditions: result != null && size() unchanged
     */
    @Override
    public T peek() throws EmptyStackException {
        checkInvariant();
        if (isEmpty()) {
            throw new EmptyStackException("Can't peek an empty stack");
        }
        int oldSize = size;
        T result = top.item;
        assert result != null && size == oldSize : "Peek changed the stack";
        checkInvariant();
        return result;
    }

    /** Postcondition: result >= 0 */
    @Override
    public int size() {
        return size;
    }

    /** Postcondition: result == (size() == 0) */
    @Override
    public boolean isEmpty() {
        return size == 0;
    }

    // Counts the nodes from top, stopping after size + 1 nodes so a cycle can't loop forever
    private int countNodesUpTo(int limit) {
        int count = 0;
        Node<T> current = top;
        while (current != null && count <= limit) {
            count++;
            current = current.next;
        }
        return count;
    }

    private void checkInvariant() {
        checkState(size >= 0, "Invariant: size can't be negative");
        checkState((top == null) == (size == 0), "Invariant: top is null if and only if the stack is empty");
        // If there was a cycle, we would count more than `size` nodes (the walk stops at size + 1)
        checkState(countNodesUpTo(size) == size, "Invariant: size must match the number of nodes (and no cycles)");
        Node<T> current = top;
        while (current != null) {
            checkState(current.item != null, "Invariant: stack items can't be null");
            current = current.next;
        }
    }
}
