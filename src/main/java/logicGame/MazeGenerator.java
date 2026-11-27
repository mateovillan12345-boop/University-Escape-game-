package logicGame;

import domain.CoordinateXY;
import domain.Direction;
import domain.LinkedListStack;
import domain.Maze;
import ca.umanitoba.cs.umbrist1.generics.stacks.Stack;

import java.util.ArrayList;
import java.util.List;
import java.util.Random;

import static com.google.common.base.Preconditions.checkArgument;
import static com.google.common.base.Preconditions.checkNotNull;
import static com.google.common.base.Preconditions.checkState;

/**
 * Makes random mazes. Closes all the walls, then digs corridors with the stack
 * (go to a random neighbour not visited, if there is none go back), then opens some
 * extra walls so there is more than one way. Same seed = same maze
 *
 * Invariant: pathFinder != null
 */
public final class MazeGenerator {
    // Out of 100 closed interior walls, how many are opened after carving to create loops
    private static final int EXTRA_OPENINGS_PERCENT = 12;

    private final PathFinder pathFinder;

    // pathFinder can't be null, we use it to check the exit can be reached
    public MazeGenerator(PathFinder pathFinder) {
        this.pathFinder = checkNotNull(pathFinder, "Path finder can't be null");
        checkInvariant();
    }

    /**
     * Creates a random maze. The name can't be empty, the seed can't be negative and the size has
     * to be positive. When it's done we check the maze has that size and the exit is reachable from (0, 0)
     */
    public Maze generate(String name, int seed, int height, int width) {
        checkInvariant();
        checkArgument(name != null && !name.isBlank(), "Maze name can't be empty");
        checkArgument(seed >= 0, "Seed can't be negative");
        checkArgument(height > 0 && width > 0, "Height and width have to be positive");

        Random random = new Random(seed);
        Maze maze = new Maze(name, seed, height, width);
        maze.setAllInteriorWalls(true);
        carvePaths(maze, random);
        openExtraWalls(maze, random);
        maze.moveExit(new CoordinateXY(width - 1, height - 1));

        assert maze.getName().equals(name) && maze.getSeed() == seed
                && maze.getHeight() == height && maze.getWidth() == width : "Maze has the wrong values";
        assert pathFinder.hasPath(maze, new CoordinateXY(0, 0), maze.getExitPosition()) : "Exit is not reachable";
        checkInvariant();
        return maze;
    }

    // Depth-first carving. visited[y][x] tells if the cell is already part of the maze
    private void carvePaths(Maze maze, Random random) {
        boolean[][] visited = new boolean[maze.getHeight()][maze.getWidth()];
        Stack<CoordinateXY> path = new LinkedListStack<>();   // cells of the corridor we are digging
        CoordinateXY start = new CoordinateXY(0, 0);
        visited[0][0] = true;
        path.push(start);

        while (!path.isEmpty()) {
            CoordinateXY current = path.peek();
            List<Direction> options = unvisitedDirections(maze, current, visited);
            if (options.isEmpty()) {
                path.pop();   // dead end: go back
            } else {
                Direction direction = options.get(random.nextInt(options.size()));
                CoordinateXY next = maze.neighbour(current, direction);
                maze.setWall(current, direction, false);
                visited[next.y()][next.x()] = true;
                path.push(next);
            }
        }
    }

    // Directions from position that lead to a cell not carved yet
    private List<Direction> unvisitedDirections(Maze maze, CoordinateXY position, boolean[][] visited) {
        List<Direction> result = new ArrayList<>();
        for (Direction direction : Direction.values()) {
            if (maze.hasNeighbour(position, direction)) {
                CoordinateXY next = maze.neighbour(position, direction);
                if (!visited[next.y()][next.x()]) {
                    result.add(direction);
                }
            }
        }
        return result;
    }

    // Opens some random interior walls (only RIGHT and DOWN so each wall is considered once)
    private void openExtraWalls(Maze maze, Random random) {
        for (int y = 0; y < maze.getHeight(); y++) {
            for (int x = 0; x < maze.getWidth(); x++) {
                CoordinateXY position = new CoordinateXY(x, y);
                for (Direction direction : List.of(Direction.RIGHT, Direction.DOWN)) {
                    boolean closedInterior = maze.hasNeighbour(position, direction)
                            && !maze.canMove(position, direction);
                    if (closedInterior && random.nextInt(100) < EXTRA_OPENINGS_PERCENT) {
                        maze.setWall(position, direction, false);
                    }
                }
            }
        }
    }

    private void checkInvariant() {
        checkState(pathFinder != null, "Invariant: path finder can't be null");
    }
}
