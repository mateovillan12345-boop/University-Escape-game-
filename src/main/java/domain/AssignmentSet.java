package domain;

import java.util.*;

import static com.google.common.base.Preconditions.checkArgument;
import static com.google.common.base.Preconditions.checkNotNull;
import static com.google.common.base.Preconditions.checkState;

/**
 * A group of assignments (e.g. "COMP 2450" or "Calculus"). Assignment names are unique inside a set
 * a set is completed when it has assignments and all of them were collected
 * Class invariants:
 *   name != null && !name.isBlank()
 *   assignments != null && noNulls(assignments)
 *   allDistinct(assignments.names)
 */
public final class AssignmentSet {
    private final String name;
    private final List<Assignment> assignments;

    /**
     * Creates an empty set
     *
     * Precondition: name != null && !name.isBlank()
     * Postconditions: getName().equals(name) && size() == 0
     */
    public AssignmentSet(String name) {
        checkArgument(name != null && !name.isBlank(), "Assignment set name can't be null or empty");
        this.name = name;
        this.assignments = new ArrayList<>();
        assert this.name.equals(name) && assignments.isEmpty() : "Set was not built correctly";
        checkInvariant();
    }

    //  getters

    public String getName() {
        return name;
    }

    //return a inmutable list of the assignments of the set
    public List<Assignment> getAssignments() {
        return Collections.unmodifiableList(assignments);
    }

    public int size() {
        return assignments.size();
    }

    public boolean isEmpty() {
        return assignments.isEmpty();
    }


    public boolean hasAssignment(String assignmentName) {
        return findAssignment(assignmentName) != null;
    }

    public Assignment getAssignment(String assignmentName) {
        checkArgument(hasAssignment(assignmentName),
                "There is no assignment called %s in set %s", assignmentName, name);
        Assignment result = findAssignment(assignmentName);
        assert result != null && result.getName().equals(assignmentName) : "Wrong assignment found";
        return result;
    }

    /**
     * True if the given assignment object belongs to this set
     *
     * Precondition: assignment != null
     */
    public boolean contains(Assignment assignment) {
        checkNotNull(assignment, "Assignment can't be null");
        return assignments.contains(assignment);
    }

    /** Counts
     *
     * Postcondition: 0 <= result <= size()
     */
    public int countCollected() {
        int result = 0;
        for (Assignment assignment : assignments) {
            if (assignment.isCollected()) {
                result++;
            }
        }
        assert result >= 0 && result <= assignments.size() : "Wrong collected count";
        return result;
    }

    /**
     * A set is completed when it is not empty and every assignment was collected
     *
     * Postcondition: result == (size() > 0 && countCollected() == size())
     */
    public boolean isCompleted() {
        boolean result = !assignments.isEmpty() && countCollected() == assignments.size();
        assert result == (size() > 0 && countCollected() == size()) : "Wrong completed result";
        return result;
    }

    //  modifiers

    /**
     * Adds an assignment to the set
     *
     * Preconditions: assignment != null && !hasAssignment(assignment.getName())
     * Postconditions: size() == oldSize + 1 && hasAssignment(assignment.getName())
     */
    public void addAssignment(Assignment assignment) {
        checkInvariant();
        checkNotNull(assignment, "Assignment can't be null");
        checkArgument(!hasAssignment(assignment.getName()),
                "Set %s already has an assignment called %s", name, assignment.getName());
        int oldSize = assignments.size();
        assignments.add(assignment);
        assert assignments.size() == oldSize + 1 && hasAssignment(assignment.getName()) : "Assignment was not added";
        checkInvariant();
    }

    /**
     * Removes the assignment with that name
     *
     * Precondition: hasAssignment(assignmentName)
     * Postconditions: size() == oldSize - 1 && !hasAssignment(assignmentName)
     */
    public void removeAssignment(String assignmentName) {
        checkInvariant();
        checkArgument(hasAssignment(assignmentName),
                "There is no assignment called %s in set %s", assignmentName, name);
        int oldSize = assignments.size();
        assignments.remove(getAssignment(assignmentName));
        assert assignments.size() == oldSize - 1 && !hasAssignment(assignmentName) : "Assignment was not removed";
        checkInvariant();
    }

    /**
     * Removes every assignment of the set (the set itself stays)
     *
     * Postcondition: isEmpty()
     */
    public void removeAllAssignments() {
        checkInvariant();
        assignments.clear();
        assert assignments.isEmpty() : "Assignments were not removed";
        checkInvariant();
    }

    @Override
    public String toString() {
        return "Set " + name + ": " + countCollected() + "/" + assignments.size() + " assignments collected";
    }
    /**
     * A private method to iterate through the list, return null if nothing found
     * **/
    private Assignment findAssignment(String assignmentName) {
        checkNotNull(assignmentName, "Assignment name can't be null");
        Iterator<Assignment> it = assignments.iterator();
        Assignment result = null;
        while (it.hasNext() && result == null) {
            Assignment current = it.next();
            if (current.getName().equals(assignmentName)) {
                result = current;
            }
        }
        return result;
    }

    private void checkInvariant() {
        checkState(name != null && !name.isBlank(), "Invariant: set name can't be null or empty");
        checkState(assignments != null, "Invariant: assignment list can't be null");
        Set<String> names = new HashSet<>();
        for (Assignment assignment : assignments) {
            checkState(assignment != null, "Invariant: the set has a null assignment");
            checkState(names.add(assignment.getName()), "Invariant: two assignments called %s", assignment.getName());
        }
    }
}
