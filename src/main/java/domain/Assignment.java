package domain;

import static com.google.common.base.Preconditions.checkArgument;
import static com.google.common.base.Preconditions.checkNotNull;
import static com.google.common.base.Preconditions.checkState;

/**
 * This class represents the taks the player has to do, includes: name, description, difficulty: EASY, MEDIUM, HARD
 * position in terms of coordinates xy, and status ON_MAP, COLLECTED, COMPLETED
 * The position is where it was placed on the map (kept after collecting it, for history)
 *
 * Class invariants:
 *   name != null && !name.isBlank()
 *   description != null && !description.isBlank()
 *   difficulty != null && status != null && position != null
 */
public final class Assignment {
    private final String name;
    private final String description;
    private final Difficulty difficulty;
    private final CoordinateXY position;
    private AssignmentStatus status;

    /**
     * Creates an assignment lying on the map
     *
     * Preconditions: name and description not null/blank, difficulty != null, position != null
     * Postconditions: getStatus() == ON_MAP, getters return the arguments
     */
    private Assignment(String name, String description, Difficulty difficulty, CoordinateXY position) {
        checkArgument(name != null && !name.isBlank(), "Assignment name can't be null or empty");
        checkArgument(description != null && !description.isBlank(), "Assignment description can't be null or empty");
        checkNotNull(difficulty, "Difficulty can't be null");
        checkNotNull(position, "Position can't be null");
        this.name = name;
        this.description = description;
        this.difficulty = difficulty;
        this.position = position;
        this.status = AssignmentStatus.ON_MAP;
        assert this.name.equals(name) && this.description.equals(description) && this.difficulty == difficulty && this.position.equals(position) : "Assignment was not built correctly";
        assert isOnMap() : "New assignment should be on the map";
        checkInvariant();
    }

    // getters

    public String getName() {
        return name;
    }

    public Difficulty getDifficulty() {
        return difficulty;
    }

    public CoordinateXY getPosition() {
        return position;
    }

    public AssignmentStatus getStatus() {
        return status;
    }

    public boolean isOnMap() {
        return status == AssignmentStatus.ON_MAP;
    }

    //return true if the player already picked it up (COLLECTED or COMPLETED) */
    public boolean isCollected() {
        return status != AssignmentStatus.ON_MAP;
    }

    public boolean isCompleted() {
        return status == AssignmentStatus.COMPLETED;
    }

    // state changes

    /**
     * The player picked up the assignment we change the status of assignment
     *
     * Precondition: isOnMap()
     * Postcondition: getStatus() == COLLECTED
     */
    public void markCollected() {
        checkInvariant();
        checkState(isOnMap(), "Assignment %s was already collected", name);
        status = AssignmentStatus.COLLECTED;
        assert status == AssignmentStatus.COLLECTED : "Assignment was not collected";
        checkInvariant();
    }

    /**
     * The player handed in the assignment
     *
     * Precondition: getStatus() == COLLECTED
     * Postcondition: getStatus() == COMPLETED
     */
    public void markCompleted() {
        checkInvariant();
        checkState(status == AssignmentStatus.COLLECTED, "Assignment %s has to be collected before completing it", name);
        status = AssignmentStatus.COMPLETED;
        assert status == AssignmentStatus.COMPLETED : "Assignment was not completed";
        checkInvariant();
    }

    //Starts a builder for future changes in assigment
    public static Builder builder() {
        return new Builder();
    }

    /**
     * Builder for Assignment. name, description and position are required,
     * difficulty defaults to MEDIUM. The constructor checks every value again
     */
    public static final class Builder {
        private String name;
        private String description;
        private Difficulty difficulty = Difficulty.MEDIUM;
        private CoordinateXY position;

        private Builder() {
        }

        public Builder name(String name) {
            this.name = name;
            return this;
        }

        public Builder description(String description) {
            this.description = description;
            return this;
        }

        public Builder difficulty(Difficulty difficulty) {
            this.difficulty = difficulty;
            return this;
        }

        public Builder position(CoordinateXY position) {
            this.position = position;
            return this;
        }

        /**
         * Creates the assignment
         *
         * Precondition: name, description and position were set
         * Postcondition: result.isOnMap() and it has the values given to the builder
         */
        public Assignment build() {
            checkState(name != null, "The assignment name has to be set before building");
            checkState(description != null, "The assignment description has to be set before building");
            checkState(position != null, "The assignment position has to be set before building");
            Assignment result = new Assignment(name, description, difficulty, position);
            assert result.isOnMap() && result.getName().equals(name) : "Assignment was not built correctly";
            return result;
        }
    }

    @Override
    public String toString() {
        return "Assignment " + name + " (" + difficulty + ", " + status + ") at " + position + ": " + description;
    }
/**
* Checks all the properties of this class, name, description, difficulty, status, position !=null
*
* **/
    private void checkInvariant() {
        checkState(name != null && !name.isBlank(), "Invariant: assignment name can't be null or empty");
        checkState(description != null && !description.isBlank(), "Invariant: description can't be null or empty");
        checkState(difficulty != null, "Invariant: difficulty can't be null");
        checkState(status != null, "Invariant: status can't be null");
        checkState(position != null, "Invariant: position can't be null");
    }
}
