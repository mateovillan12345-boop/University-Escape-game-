package domain;

/**
 * The four directions an actor: player or guard can move inside a maze
 *
 * Coordinate system used by the whole game:
 * x grows to the RIGHT (columns) and y grows DOWN (rows), so (0, 0) is the top-left cell
 * That is why UP means y - 1 and DOWN means y + 1
 */
public enum Direction {
    UP(0, -1),
    DOWN(0, 1),
    LEFT(-1, 0),
    RIGHT(1, 0);

    // How much x and y change when we take one step in this direction
    private final int deltaX;
    private final int deltaY;

    Direction(int deltaX, int deltaY) {
        this.deltaX = deltaX;
        this.deltaY = deltaY;
    }

    //return how much the x coordinate changes when moving one step in this direction (-1, 0 or 1)
    public int getDeltaX() {
        return deltaX;
    }

    //return how much the y coordinate changes when moving one step in this direction (-1, 0 or 1)
    public int getDeltaY() {
        return deltaY;
    }

    /**
     * The opposite direction, used by the maze to keep the walls shared by two cells consistent
     * (the RIGHT wall of a cell is the LEFT wall of its right neighbour)
     *
     * Postcondition: result != this && result.opposite() == this
     */
    public Direction opposite() {
        Direction result = switch (this) {
            case UP -> DOWN;
            case DOWN -> UP;
            case LEFT -> RIGHT;
            case RIGHT -> LEFT;
        };
        assert result != this : "Opposite direction can't be the same direction";
        return result;
    }
}
