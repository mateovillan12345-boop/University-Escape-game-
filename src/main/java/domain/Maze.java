package domain;

import java.util.ArrayList;
import java.util.List;

import static com.google.common.base.Preconditions.checkArgument;
import static com.google.common.base.Preconditions.checkNotNull;
import static com.google.common.base.Preconditions.checkState;

/**
 * The map of the game is a grid of height x width cells each cell has walls on its sides and
 * exactly one cell is the exit
 * A new maze is "empty": the border is closed, every interior wall is open like a big room
 * and the exit is in the bottom-right corner. The MazeGenerator  can then
 * close/open walls with setWall or setAllInteriorWalls and relocate the exit with moveExit
 *
 * Cells are stored as cells[y][x] with row first, column second
 *
 * Class invariants:
 *   name != null && !name.isBlank()
 *   seed >= 0 && height > 0 && width > 0
 *   cells is a full height x width grid with no null cells
 *   exit != null && isInside(exit)
 *   borderIsClosed()       (nobody can walk outside the grid)
 *   sharedWallsMatch()     (if A has a wall on its right, its right neighbour has a wall on its left)
 */
public final class Maze {
    private final String name;
    private final int seed;
    private final int height;
    private final int width;
    private final Cell[][] cells;
    private CoordinateXY exit;

    /**
     * Creates an empty maze: closed border, open interior, exit in the bottom-right corner
     *
     * Preconditions: name != null && !name.isBlank(), seed >= 0, height > 0, width > 0
     * Postconditions: getName() == name, getHeight() == height, getWidth() == width,
     *                 getExitPosition() == (width - 1, height - 1), class invariant holds
     */
    public Maze(String name, int seed, int height, int width) {
        checkArgument(name != null && !name.isBlank(), "Maze name can't be null or empty");
        checkArgument(seed >= 0, "Seed can't be negative (received %s)", seed);
        checkArgument(height > 0, "Height has to be more than 0 (received %s)", height);
        checkArgument(width > 0, "Width has to be more than 0 (received %s)", width);

        this.name = name;
        this.seed = seed;
        this.height = height;
        this.width = width;
        this.cells = new Cell[height][width];
        for (int y = 0; y < height; y++) {
            for (int x = 0; x < width; x++) {
                cells[y][x] = new Cell();   // a new Cell starts with its 4 walls closed
            }
        }
        setInteriorWallsUnchecked(false);   // one big room, border stays closed
        this.exit = new CoordinateXY(width - 1, height - 1);

        checkInvariant();
    }

    //getters

    public String getName() {
        return name;
    }

    public int getSeed() {
        return seed;
    }

    public int getHeight() {
        return height;
    }

    public int getWidth() {
        return width;
    }

    /** @return total number of cells (height * width) */
    public int countCells() {
        return height * width;
    }

    // queries

    public boolean isInside(CoordinateXY position) {
        checkNotNull(position, "Position can't be null");
        return position.x() >= 0 && position.y() >= 0
                && position.x() < width && position.y() < height;
    }


    public Cell getCell(CoordinateXY position) {
        checkArgument(isInside(position), "Position %s is outside the maze (%s x %s)", position, width, height);
        Cell result = cells[position.y()][position.x()];
        assert result != null : "Cells can't be null";
        return result;
    }


    public CoordinateXY getExitPosition() {
        return exit;
    }

    public boolean isExit(CoordinateXY position) {
        checkArgument(isInside(position), "Position %s is outside the maze", position);
        return exit.equals(position);
    }
    /**
     * True if there is a cell next to position in that direction (we would not leave the grid)
     * It does NOT look at walls, use canMove for that
     *
     * Preconditions: position != null && isInside(position), direction != null
     */

    public boolean hasNeighbour(CoordinateXY position, Direction direction) {
        checkArgument(isInside(position), "Position %s is outside the maze", position);
        checkNotNull(direction, "Direction can't be null");
        int newX = position.x() + direction.getDeltaX();
        int newY = position.y() + direction.getDeltaY();
        return newX >= 0 && newY >= 0 && newX < width && newY < height;
    }

    /**
     * The coordinate of the cell next to position in that direction
     *
     * Preconditions: position inside the maze, direction != null, hasNeighbour(position, direction)
     * Postconditions: isInside(result) && result.isNextTo(position)
     */

    public CoordinateXY neighbour(CoordinateXY position, Direction direction) {
        checkArgument(hasNeighbour(position, direction),
                "There is no cell %s of %s, it would be outside the maze", direction, position);
        CoordinateXY result = new CoordinateXY(position.x() + direction.getDeltaX(),
                position.y() + direction.getDeltaY());
        assert isInside(result) && result.isNextTo(position) : "Neighbour was not calculated correctly";
        return result;
    }

    /**
     * True if someone standing on position can take one step in that direction
     * (there is no wall on that side). Because the border is always closed, a true result
     * also means the neighbour cell exists
     *
     * Preconditions: position != null && isInside(position), direction != null
     * Postcondition: !result || hasNeighbour(position, direction)
     */
    public boolean canMove(CoordinateXY position, Direction direction) {
        checkNotNull(direction, "Direction can't be null");
        boolean result = !getCell(position).hasWall(direction);
        assert !result || hasNeighbour(position, direction) : "Open side that leads outside the maze";
        return result;
    }

    /**
     * All the neighbour cells that can be reached in one step from position
     * This is what the path-finding algorithm uses to know which cells are "visitable"
     *
     * Precondition: position != null && isInside(position)
     * Postconditions: result != null, every element is inside the maze and next to position
     */
    public List<CoordinateXY> reachableNeighbours(CoordinateXY position) {
        checkArgument(isInside(position), "Position %s is outside the maze", position);
        List<CoordinateXY> result = new ArrayList<>();
        for (Direction direction : Direction.values()) {
            if (canMove(position, direction)) {
                result.add(neighbour(position, direction));
            }
        }
        assert result.size() <= Direction.values().length : "A cell has at most 4 neighbours";
        return result;
    }

    // modifiers

    /**
     * Opens or closes the wall between position and its neighbour in that direction
     * Both cells are updated so the shared wall always matches
     * Border walls can only be closed (opening one would let actors walk outside the grid)
     *
     * Preconditions: position inside the maze, direction != null,
     *                closed || hasNeighbour(position, direction)
     * Postconditions: canMove(position, direction) == !closed,
     *                 and if the neighbour exists: canMove(neighbour, direction.opposite()) == !closed
     */
    public void setWall(CoordinateXY position, Direction direction, boolean closed) {
        checkInvariant();
        checkArgument(isInside(position), "Position %s is outside the maze", position);
        checkNotNull(direction, "Direction can't be null");
        checkArgument(closed || hasNeighbour(position, direction),
                "The border of the maze can't be opened (%s side of %s)", direction, position);

        applyWall(position, direction, closed);

        assert canMove(position, direction) == !closed : "Wall was not updated";
        checkInvariant();
    }

    /**
     * Closes (closed == true) or opens (closed == false) every wall that is not on the border
     * Handy for a maze generator: close everything, then carve paths with setWall(..., false)
     *
     * Postcondition: border still closed, every interior wall == closed
     */
    public void setAllInteriorWalls(boolean closed) {
        checkInvariant();
        setInteriorWallsUnchecked(closed);
        checkInvariant();
    }

    /**
     * Moves the exit to a new cell
     *
     * Precondition: newExit != null && isInside(newExit)
     * Postcondition: getExitPosition().equals(newExit)
     */
    public void moveExit(CoordinateXY newExit) {
        checkInvariant();
        checkArgument(isInside(newExit), "New exit %s has to be inside the maze", newExit);
        exit = newExit;
        assert getExitPosition().equals(newExit) : "Exit was not moved";
        checkInvariant();
    }

    @Override
    public String toString() {
        return "Maze " + name + " (" + width + " x " + height + ", seed " + seed + ", exit " + exit + ")";
    }

    //  private helpers

    // Updates the wall on both sides (this cell and its neighbour). No contract checks:
    // callers are responsible for them
    private void applyWall(CoordinateXY position, Direction direction, boolean closed) {
        cells[position.y()][position.x()].setWall(direction, closed);
        int nx = position.x() + direction.getDeltaX();
        int ny = position.y() + direction.getDeltaY();
        if (nx >= 0 && ny >= 0 && nx < width && ny < height) {
            cells[ny][nx].setWall(direction.opposite(), closed);
        }
    }

    // Opens or closes every interior wall. Only RIGHT and DOWN are visited, the neighbour's
    // LEFT/UP are updated together by applyWall. It does not check the invariant on every wall
    private void setInteriorWallsUnchecked(boolean closed) {
        for (int y = 0; y < height; y++) {
            for (int x = 0; x < width; x++) {
                CoordinateXY position = new CoordinateXY(x, y);
                if (x + 1 < width) {
                    applyWall(position, Direction.RIGHT, closed);
                }
                if (y + 1 < height) {
                    applyWall(position, Direction.DOWN, closed);
                }
            }
        }
    }

    // True if no cell of the edge has an open side towards the outside
    private boolean borderIsClosed() {
        boolean closed = true;
        for (int x = 0; x < width; x++) {
            closed = closed && cells[0][x].hasWall(Direction.UP) && cells[height - 1][x].hasWall(Direction.DOWN);
        }
        for (int y = 0; y < height; y++) {
            closed = closed && cells[y][0].hasWall(Direction.LEFT) && cells[y][width - 1].hasWall(Direction.RIGHT);
        }
        return closed;
    }

    // True if every pair of neighbours agrees on the wall between them
    private boolean sharedWallsMatch() {
        boolean match = true;
        for (int y = 0; y < height; y++) {
            for (int x = 0; x < width; x++) {
                if (x + 1 < width) {
                    match = match && cells[y][x].hasWall(Direction.RIGHT) == cells[y][x + 1].hasWall(Direction.LEFT);
                }
                if (y + 1 < height) {
                    match = match && cells[y][x].hasWall(Direction.DOWN) == cells[y + 1][x].hasWall(Direction.UP);
                }
            }
        }
        return match;
    }

    // True if cells has exactly height rows of width cells and none of them is null
    private boolean isRectangular() {
        boolean rectangular = cells.length == height;
        for (int y = 0; y < cells.length && rectangular; y++) {
            rectangular = cells[y] != null && cells[y].length == width;
            for (int x = 0; rectangular && x < width; x++) {
                rectangular = cells[y][x] != null;
            }
        }
        return rectangular;
    }

    private void checkInvariant() {
        checkState(name != null && !name.isBlank(), "Invariant: maze name can't be null or empty");
        checkState(seed >= 0, "Invariant: seed can't be negative");
        checkState(height > 0 && width > 0, "Invariant: height and width have to be more than 0");
        checkState(cells != null && isRectangular(), "Invariant: cells must be a full %s x %s grid", width, height);
        checkState(exit != null && isInside(exit), "Invariant: maze must have exactly one exit inside the grid");
        checkState(borderIsClosed(), "Invariant: border of the maze must be closed");
        checkState(sharedWallsMatch(), "Invariant: neighbour cells must agree on their shared wall");
    }
}
