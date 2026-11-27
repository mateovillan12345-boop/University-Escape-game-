package domain;

import static com.google.common.base.Preconditions.checkNotNull;
import static com.google.common.base.Preconditions.checkState;

/**
 * One square of the maze, it knows which of its 4 sides are closed by a wall
 * The exit is not saved here that is in maze as a coordinate
 *
 * setWall is package-private so only Maze can change walls, that way Maze keeps the wall
 * shared by two neighbour cells the same on both sides
 *
 * Class invariant: the cell has between 0 and 4 closed sides (0 <= countWalls() <= 4)
 */
public final class Cell {
    private boolean wallUp;
    private boolean wallDown;
    private boolean wallLeft;
    private boolean wallRight;

    // a new cell starts with the 4 walls closed
    public Cell() {
        wallUp = true;
        wallDown = true;
        wallLeft = true;
        wallRight = true;
        assert countWalls() == 4 : "New cell should be closed";
        checkInvariant();
    }

    // the direction can't be null
    public boolean hasWall(Direction direction) {
        checkNotNull(direction, "Direction can't be null");
        return switch (direction) {
            case UP -> wallUp;
            case DOWN -> wallDown;
            case LEFT -> wallLeft;
            case RIGHT -> wallRight;
        };
    }

    /**
     * Create the walls for example open (closed == false) or close (closed == true) one side, use Maze.setWall so the
     * neighbour is updated too. The direction can't be null, and after this only that side changed
     *
     */
    void setWall(Direction direction, boolean closed) {
        checkInvariant();
        checkNotNull(direction, "Direction can't be null");
        int otherSidesBefore = countWalls() - (hasWall(direction) ? 1 : 0);
        switch (direction) {
            case UP -> wallUp = closed;
            case DOWN -> wallDown = closed;
            case LEFT -> wallLeft = closed;
            case RIGHT -> wallRight = closed;
        }
        assert hasWall(direction) == closed : "Wall was not updated";
        assert countWalls() - (closed ? 1 : 0) == otherSidesBefore : "Another side changed";
        checkInvariant();
    }

    // number of closed sides
    public int countWalls() {
        int result = 0;
        for (Direction direction : Direction.values()) {
            if (hasWall(direction)) {
                result++;
            }
        }
        return result;
    }

    @Override
    public String toString() {
        return "Cell[up=" + wallUp + ", down=" + wallDown + ", left=" + wallLeft + ", right=" + wallRight + "]";
    }

    private void checkInvariant() {
        int walls = countWalls();
        checkState(walls >= 0 && walls <= 4, "Invariant: a cell has between 0 and 4 walls");
    }
}
