package logicGame;

import domain.Maze;

import static com.google.common.base.Preconditions.checkNotNull;
import static com.google.common.base.Preconditions.checkState;

/**
 * Builder for the maze (name, seed, size, random or empty)
 * It doesn't add the maze to the game, only creates it for the preview
 *
 * Invariant: generator != null
 */
public final class MazeBuilder {
    private final MazeGenerator generator;
    private String name;
    private int seed;
    private int height;
    private int width;
    private boolean random = true;   // true: corridors from the seed, false: one empty room

    // the generator is needed for random mazes so it can't be null
    public MazeBuilder(MazeGenerator generator) {
        this.generator = checkNotNull(generator, "Maze generator can't be null");
        checkInvariant();
    }

    public MazeBuilder name(String name) {
        this.name = name;
        return this;
    }

    public MazeBuilder seed(int seed) {
        this.seed = seed;
        return this;
    }

    public MazeBuilder size(int height, int width) {
        this.height = height;
        this.width = width;
        return this;
    }

    public MazeBuilder random(boolean random) {
        this.random = random;
        return this;
    }

    /**
     * Creates the maze, the name has to be set before. The values are already checked by the
     * controller (and Maze checks them again), and we make sure the result has what we asked
     */
    public Maze build() {
        checkInvariant();
        checkState(name != null, "The maze name has to be set before building");

        Maze result = random
                ? generator.generate(name, seed, height, width)
                : new Maze(name, seed, height, width);

        assert result.getName().equals(name) && result.getSeed() == seed
                && result.getHeight() == height && result.getWidth() == width : "Maze was not built correctly";
        checkInvariant();
        return result;
    }

    private void checkInvariant() {
        checkState(generator != null, "Invariant: generator can't be null");
    }
}
