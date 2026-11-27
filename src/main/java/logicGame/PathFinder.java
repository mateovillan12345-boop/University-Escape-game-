package logicGame;

import domain.CoordinateXY;
import domain.LinkedListStack;
import domain.Maze;
import ca.umanitoba.cs.umbrist1.generics.stacks.Stack;

import java.util.ArrayList;
import java.util.Collections;
import java.util.Comparator;
import java.util.HashMap;
import java.util.HashSet;
import java.util.List;
import java.util.Map;
import java.util.Set;

import static com.google.common.base.Preconditions.checkArgument;
import static com.google.common.base.Preconditions.checkNotNull;

/**
 * Path finding with backtracking using our LinkedListStack
 * Mark current as visited, push the neighbours we didn't visit, pop the next one, repeat
 * until we get to the target or the stack is empty
 * We also save where we came from so we can return the path (guards use it)
 *
 * It has no fields so there is no class invariant, instead findPath checks a loop invariant
 * every time it visits a cell (visited cells are inside the maze and never more than the maze has)
 */
public final class PathFinder {

    // One entry of the stack: a cell to explore and the cell we were on when we found it
    private record Step(CoordinateXY position, CoordinateXY cameFrom) {
    }

    // True if you can walk from `from` to `to` without going through walls. It just uses findPath
    public boolean hasPath(Maze maze, CoordinateXY from, CoordinateXY to) {
        return !findPath(maze, from, to).isEmpty();
    }

    /**
     * Finds a path from `from` to `to`, not always the shortest  but every
     * step is valid. The maze and both cells can't be null and the cells have to be inside the maze
     * We return an empty list if there is no path, if not the list starts in `from`, ends in `to`
     * and we check at the end that every step goes through an open side
     */
    public List<CoordinateXY> findPath(Maze maze, CoordinateXY from, CoordinateXY to) {
        checkNotNull(maze, "Maze can't be null");
        checkNotNull(from, "Start position can't be null");
        checkNotNull(to, "Target position can't be null");
        checkArgument(maze.isInside(from), "Start %s is outside the maze", from);
        checkArgument(maze.isInside(to), "Target %s is outside the maze", to);

        Stack<Step> pending = new LinkedListStack<>();     // cells waiting to be explored
        Set<CoordinateXY> visited = new HashSet<>();        // cells already explored
        Map<CoordinateXY, CoordinateXY> cameFrom = new HashMap<>(); // how we reached each visited cell

        CoordinateXY current = from;
        boolean stuck = false;
        while (!current.equals(to) && !stuck) {
            visited.add(current);
            assert loopInvariant(maze, visited, current) : "Path finding left the maze";

            // Farthest neighbours are pushed first, so the one closest to the target is popped next
            // It is still the same backtracking, it just tries the most promising cell first
            List<CoordinateXY> neighbours = new ArrayList<>(maze.reachableNeighbours(current));
            neighbours.sort(Comparator.comparingInt((CoordinateXY cell) -> cell.distanceTo(to)).reversed());
            for (CoordinateXY next : neighbours) {
                if (!visited.contains(next)) {
                    pending.push(new Step(next, current));
                }
            }

            // A cell can be pushed twice (found from two sides), skip the copies we already explored
            Step step = popUnvisited(pending, visited);
            if (step == null) {
                stuck = true;
            } else {
                current = step.position();
                cameFrom.put(current, step.cameFrom());
            }
        }

        List<CoordinateXY> result = stuck ? new ArrayList<>() : rebuildPath(cameFrom, from, to);
        assert isValidPath(maze, result, from, to) : "Path finding returned an invalid path";
        return result;
    }

    // Pops until it finds a cell that was not explored yet, or returns null when the stack is empty
    private Step popUnvisited(Stack<Step> pending, Set<CoordinateXY> visited) {
        Step result = null;
        while (result == null && !pending.isEmpty()) {
            Step candidate = pending.pop();
            if (!visited.contains(candidate.position())) {
                result = candidate;
            }
        }
        return result;
    }

    // Walks the cameFrom links backwards from `to` until `from`, then flips the list
    private List<CoordinateXY> rebuildPath(Map<CoordinateXY, CoordinateXY> cameFrom,
                                           CoordinateXY from, CoordinateXY to) {
        List<CoordinateXY> path = new ArrayList<>();
        CoordinateXY current = to;
        path.add(current);
        while (!current.equals(from)) {
            current = cameFrom.get(current);
            path.add(current);
        }
        Collections.reverse(path);
        return path;
    }

    // Loop invariant: we never explore more cells than the maze has, and every explored cell is inside it
    private boolean loopInvariant(Maze maze, Set<CoordinateXY> visited, CoordinateXY current) {
        boolean allInside = true;
        for (CoordinateXY cell : visited) {
            allInside = allInside && maze.isInside(cell);
        }
        return allInside && visited.contains(current) && visited.size() <= maze.countCells();
    }

    // used for the check at the end of findPath
    private boolean isValidPath(Maze maze, List<CoordinateXY> path, CoordinateXY from, CoordinateXY to) {
        if (path.isEmpty()) {
            return true;
        }
        boolean valid = path.get(0).equals(from) && path.get(path.size() - 1).equals(to);
        for (int i = 0; i + 1 < path.size() && valid; i++) {
            valid = maze.reachableNeighbours(path.get(i)).contains(path.get(i + 1));
        }
        return valid;
    }
}
