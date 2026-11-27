package domain;

import static com.google.common.base.Preconditions.checkArgument;
import static com.google.common.base.Preconditions.checkNotNull;
import static com.google.common.base.Preconditions.checkState;

/**
 * A position (cell) on the maze grid. x is the column and y is the row, (0, 0) is the top-left cell
 * It is an immutable record: to "move" something we create a new coordinate
 * Class invariants:
 *   x >= 0 && y >= 0
 */
public record CoordinateXY(int x, int y) {

    /**Constructor
     *
     * Preconditions: x >= 0 && y >= 0
     * Postconditions: this.x == x && this.y == y
     */
    public CoordinateXY(int x, int y) {
        checkArgument(x >= 0, "The x coordinate can't be negative (received %s)", x);
        checkArgument(y >= 0, "The y coordinate can't be negative (received %s)", y);
        this.x = x;
        this.y = y;
        assert this.x == x && this.y == y : "Coordinates were not stored";
        checkInvariant();
    }

    /**
     * distance (number of horizontal + vertical steps, ignoring walls) to another coordinate
     * Useful for guards that chase the player or to know if the player is close to a guard
     *
     * Precondition: other != null
     * Postcondition: result >= 0 && (result == 0) == this.equals(other)
     */
    public int distanceTo(CoordinateXY other) {
        checkNotNull(other, "Other coordinate can't be null");
        int result = Math.abs(x - other.x) + Math.abs(y - other.y);
        assert result >= 0 : "Distance can't be negative";
        assert (result == 0) == this.equals(other) : "Distance 0 only for the same coordinate";
        return result;
    }

    /**
     * True when the other coordinate is exactly one step away (up, down, left or right), ignoring walls
     *
     * Precondition: other != null
     */
    public boolean isNextTo(CoordinateXY other) {
        checkNotNull(other, "Other coordinate can't be null");
        return distanceTo(other) == 1;
    }

    @Override
    public String toString() {
        return "(" + x + ", " + y + ")";
    }

    // Class invariant: coordinates are never negative
    private void checkInvariant() {
        checkState(x >= 0, "Invariant: x can't be negative");
        checkState(y >= 0, "Invariant: y can't be negative");
    }
}
