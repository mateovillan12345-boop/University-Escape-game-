package domain;

import java.util.ArrayList;
import java.util.Collections;
import java.util.HashSet;
import java.util.List;
import java.util.Optional;
import java.util.Set;

import static com.google.common.base.Preconditions.checkArgument;
import static com.google.common.base.Preconditions.checkNotNull;
import static com.google.common.base.Preconditions.checkState;

/**
 * This class represents the state of the game in general, so it holds the objects of the game
 * It keeps the state consistent (everything inside the maze, unique ids/names, walls respected
 * when moving). The game rules (turns, guard movement, path finding, being caught...) belong to the
 * logic layer, which uses the methods of this class
 */
public final class GameStatus {
    private final List<Maze> mazes;
    private final List<Guard> guards;
    private final List<PowerUp> powerUps;
    private final List<AssignmentSet> assignmentSets;
    private Maze currentMaze;
    private Player player;
    private int nextId;

    /**
     * Creates an empty game: no mazes, no player, nothing on the map
     *
     * Postconditions: getMazes().isEmpty() && !hasCurrentMaze() && !hasPlayer() && nothing on the map
     */
    public GameStatus() {
        mazes = new ArrayList<>();
        guards = new ArrayList<>();
        powerUps = new ArrayList<>();
        assignmentSets = new ArrayList<>();
        currentMaze = null;
        player = null;
        nextId = 1;
        assert mazes.isEmpty() && guards.isEmpty() && powerUps.isEmpty() && assignmentSets.isEmpty()
                : "New game should be empty";
        checkInvariant();
    }

    // ids

    /**
     * Gives a new unique id for a guard or a power-up starts at 1 and then goes up for every entity
     *
     * Postconditions: result == old nextId && nextId == result + 1
     */
    public int takeNextId() {
        checkInvariant();
        int result = nextId;
        nextId++;
        assert nextId == result + 1 : "Next id was not increased";
        checkInvariant();
        return result;
    }

    //  mazes

    /**
     * Stores a new maze in the game (it does not start playing it, see switchToMaze)
     * Preconditions: maze != null && !hasMaze(maze.getName())
     * Postconditions: hasMaze(maze.getName()) && getMazes().size() == oldSize + 1
     */
    public void addMaze(Maze maze) {
        checkInvariant();
        checkNotNull(maze, "Maze can't be null");
        checkArgument(!hasMaze(maze.getName()), "There is already a maze called %s", maze.getName());
        int oldSize = mazes.size();
        mazes.add(maze);
        assert hasMaze(maze.getName()) && mazes.size() == oldSize + 1 : "Maze was not added";
        checkInvariant();
    }

    public boolean hasMaze(String name) {
        return findMaze(name).isPresent();
    }

    public Maze getMaze(String name) {
        checkArgument(hasMaze(name), "There is no maze called %s", name);
        return findMaze(name).orElseThrow();
    }

    //return read-only list of all the mazes
    public List<Maze> getMazes() {
        return Collections.unmodifiableList(mazes);
    }

    /**
     * Deletes a maze if it is the maze being played, the player and everything on the map are removed too
     *
     * Precondition: hasMaze(name)
     * Postconditions: !hasMaze(name), if it was the current maze: !hasCurrentMaze() && !hasPlayer() && map is empty
     */
    public void removeMaze(String name) {
        checkInvariant();
        checkArgument(hasMaze(name), "There is no maze called %s", name);
        Maze toRemove = getMaze(name);
        if (toRemove == currentMaze) {
            // clearMap already removes guards, power-ups and sets of the maze being deleted
            clearMap();
            player = null;
            currentMaze = null;
        }
        mazes.remove(toRemove);
        assert !hasMaze(name) : "Maze was not removed";
        assert currentMaze != toRemove : "Removed maze is still the current maze";
        checkInvariant();
    }

    public boolean hasCurrentMaze() {
        return currentMaze != null;
    }


    public Maze getCurrentMaze() {
        checkState(hasCurrentMaze(), "There is no maze being played");
        return currentMaze;
    }

    /**
     * Starts playing another maze: guards, power-ups and assignment sets of the old maze are removed
     * (the logic layer fills the new maze) and, if there is a player, it keeps its health, points
     * and backpack but is moved to playerStart
     *
     * Preconditions: hasMaze(name), playerStart != null && getMaze(name).isInside(playerStart)
     * Postconditions: getCurrentMaze().getName().equals(name), map is empty,
     *                 !hasPlayer() || getPlayer().getPosition().equals(playerStart)
     */
    public void switchToMaze(String name, CoordinateXY playerStart) {
        checkInvariant();
        checkArgument(hasMaze(name), "There is no maze called %s", name);
        checkNotNull(playerStart, "Player start position can't be null");
        Maze next = getMaze(name);
        checkArgument(next.isInside(playerStart), "Player start %s is outside maze %s", playerStart, name);

        clearMap();
        currentMaze = next;
        if (player != null) {
            player.moveTo(playerStart);
        }

        assert currentMaze.getName().equals(name) : "Maze was not switched";
        assert guards.isEmpty() && powerUps.isEmpty() && assignmentSets.isEmpty() : "Map was not cleared";
        assert player == null || player.getPosition().equals(playerStart) : "Player was not moved to the start";
        checkInvariant();
    }

    //  player

    public boolean hasPlayer() {
        return player != null;
    }

    public Player getPlayer() {
        checkState(hasPlayer(), "There is no player yet");
        return player;
    }

    /**
     * Puts the only player in the current maze
     *
     * Preconditions: hasCurrentMaze(), !hasPlayer(), newPlayer != null && inside the current maze
     * Postcondition: getPlayer() == newPlayer
     */
    public void addPlayer(Player newPlayer) {
        checkInvariant();
        checkState(hasCurrentMaze(), "A maze is needed before adding a player");
        checkState(!hasPlayer(), "There is already a player");
        checkNotNull(newPlayer, "Player can't be null");
        checkArgument(currentMaze.isInside(newPlayer.getPosition()),
                "Player position %s is outside the maze", newPlayer.getPosition());
        player = newPlayer;
        assert player == newPlayer : "Player was not added";
        checkInvariant();
    }

    /** Removes the player
     * Precondition: hasPlayer()
     * Postcondition: !hasPlayer()
     */
    public void removePlayer() {
        checkInvariant();
        checkState(hasPlayer(), "There is no player to remove");
        player = null;
        assert !hasPlayer() : "Player was not removed";
        checkInvariant();
    }

    /**
     * True if the player can take one step in that direction (no wall)
     * Preconditions: hasPlayer(), direction != null
     */
    public boolean canPlayerMove(Direction direction) {
        checkState(hasPlayer(), "There is no player");
        return currentMaze.canMove(player.getPosition(), direction);
    }

    /**
     * Moves the player one cell in that direction
     *
     * Preconditions: hasPlayer(), direction != null, canPlayerMove(direction) where is checks if there is a wall
     * Postcondition: player position == neighbour(oldPosition, direction)
     */
    public void movePlayer(Direction direction) {
        checkInvariant();
        checkNotNull(direction, "Direction can't be null");
        checkArgument(canPlayerMove(direction), "There is a wall %s of the player", direction);
        CoordinateXY expected = currentMaze.neighbour(player.getPosition(), direction);
        player.moveTo(expected);
        assert player.getPosition().equals(expected) : "Player was not moved";
        checkInvariant();
    }

    /**
     * Puts the player directly on a cell, ignoring walls. Used when the player is defeated
     * and has to go back to its start position
     *
     * Preconditions: hasPlayer(), position != null && inside the current maze
     * Postcondition: getPlayer().getPosition().equals(position)
     */
    public void placePlayer(CoordinateXY position) {
        checkInvariant();
        checkState(hasPlayer(), "There is no player to place");
        checkNotNull(position, "Position can't be null");
        checkArgument(currentMaze.isInside(position), "Position %s is outside the maze", position);
        player.moveTo(position);
        assert player.getPosition().equals(position) : "Player was not placed";
        checkInvariant();
    }

    /**
     * True when the player is standing on the exit of the current maze
     *
     * Precondition: hasPlayer()
     */
    public boolean isPlayerOnExit() {
        checkState(hasPlayer(), "There is no player");
        return currentMaze.isExit(player.getPosition());
    }

    // guards

    /** Adds a guard into the current maze
     * Precondition: guard != null, hasCurrentMaze(), guard inside the current maze,
     *               !hasGuard(guard.getId()), guard.getId() < nextId (id given by takeNextId)
     * Postcondition: hasGuard(guard.getId()) && getGuards().size() == oldSize + 1
     */
    public void addGuard(Guard guard) {
        checkInvariant();
        checkState(hasCurrentMaze(), "A maze is needed before adding guards");
        checkNotNull(guard, "Guard can't be null");
        checkArgument(currentMaze.isInside(guard.getPosition()), "Guard position %s is outside the maze", guard.getPosition());
        checkArgument(!hasGuard(guard.getId()), "There is already a guard with id %s", guard.getId());
        checkArgument(guard.getId() < nextId, "Guard id %s was not generated with takeNextId", guard.getId());
        int oldSize = guards.size();
        guards.add(guard);
        assert hasGuard(guard.getId()) && guards.size() == oldSize + 1 : "Guard was not added";
        checkInvariant();
    }

    public boolean hasGuard(int id) {
        return findGuard(id).isPresent();
    }

    public Guard getGuard(int id) {
        checkArgument(hasGuard(id), "There is no guard with id %s", id);
        return findGuard(id).orElseThrow();
    }

    //return read-only list of the guards in the current maze
    public List<Guard> getGuards() {
        return Collections.unmodifiableList(guards);
    }

    /** Remove guard by id
     * Precondition: hasGuard(id)
     * Postcondition: !hasGuard(id) && getGuards().size() == oldSize - 1
     */
    public void removeGuard(int id) {
        checkInvariant();
        checkArgument(hasGuard(id), "There is no guard with id %s", id);
        int oldSize = guards.size();
        guards.remove(getGuard(id));
        assert !hasGuard(id) && guards.size() == oldSize - 1 : "Guard was not removed";
        checkInvariant();
    }

    public void removeAllGuards() {
        checkInvariant();
        guards.clear();
        assert guards.isEmpty() : "Guards were not removed";
        checkInvariant();
    }

    /**
     * Moves a guard one cell in that direction
     *
     * Preconditions: hasGuard(id), direction != null, the guard has no wall in that direction
     * Postcondition: guard position == neighbour(oldPosition, direction)
     */
    public void moveGuard(int id, Direction direction) {
        checkInvariant();
        checkArgument(hasGuard(id), "There is no guard with id %s", id);
        checkNotNull(direction, "Direction can't be null");
        Guard guard = getGuard(id);
        checkArgument(currentMaze.canMove(guard.getPosition(), direction), "There is a wall %s of guard %s", direction, id);
        CoordinateXY expected = currentMaze.neighbour(guard.getPosition(), direction);
        guard.moveTo(expected);
        assert guard.getPosition().equals(expected) : "Guard was not moved";
        checkInvariant();
    }


    public boolean isGuardAt(CoordinateXY position) {
        checkNotNull(position, "Position can't be null");
        boolean found = false;
        for (Guard guard : guards) {
            found = found || guard.getPosition().equals(position);
        }
        return found;
    }

    // power-ups on the map

    /** Adds the power up to the game
     * Preconditions: powerUp != null && powerUp.isOnMap(), hasCurrentMaze(), inside the current maze,
     *                !hasPowerUp(powerUp.getId()), powerUp.getId() < nextId (id given by takeNextId)
     * Postcondition: hasPowerUp(powerUp.getId()) && getPowerUps().size() == oldSize + 1
     */
    public void addPowerUp(PowerUp powerUp) {
        checkInvariant();
        checkState(hasCurrentMaze(), "A maze is needed before adding power-ups");
        checkNotNull(powerUp, "Power-up can't be null");
        checkArgument(powerUp.isOnMap(), "Only power-ups lying on the map can be added");
        checkArgument(currentMaze.isInside(powerUp.getPosition()), "Power-up position %s is outside the maze", powerUp.getPosition());
        checkArgument(!hasPowerUp(powerUp.getId()), "There is already a power-up with id %s", powerUp.getId());
        checkArgument(powerUp.getId() < nextId, "Power-up id %s was not generated with takeNextId", powerUp.getId());
        int oldSize = powerUps.size();
        powerUps.add(powerUp);
        assert hasPowerUp(powerUp.getId()) && powerUps.size() == oldSize + 1 : "Power-up was not added";
        checkInvariant();
    }

    public boolean hasPowerUp(int id) {
        return findPowerUp(id).isPresent();
    }


    public PowerUp getPowerUp(int id) {
        checkArgument(hasPowerUp(id), "There is no power-up with id %s", id);
        return findPowerUp(id).orElseThrow();
    }

    /** @return read-only list of the power-ups lying on the map */
    public List<PowerUp> getPowerUps() {
        return Collections.unmodifiableList(powerUps);
    }

    /**
     * Returns the power-up lying on that cell, if any
     *
     * Precondition: position != null
     */
    public Optional<PowerUp> findPowerUpAt(CoordinateXY position) {
        checkNotNull(position, "Position can't be null");
        PowerUp result = null;
        for (PowerUp powerUp : powerUps) {
            if (result == null && powerUp.getPosition().equals(position)) {
                result = powerUp;
            }
        }
        return Optional.ofNullable(result);
    }

    /** Removes power up by id
     * Precondition: hasPowerUp(id)
     * Postcondition: !hasPowerUp(id) && getPowerUps().size() == oldSize - 1
     */
    public void removePowerUp(int id) {
        checkInvariant();
        checkArgument(hasPowerUp(id), "There is no power-up with id %s", id);
        int oldSize = powerUps.size();
        powerUps.remove(getPowerUp(id));
        assert !hasPowerUp(id) && powerUps.size() == oldSize - 1 : "Power-up was not removed";
        checkInvariant();
    }


    public void removeAllPowerUps() {
        checkInvariant();
        powerUps.clear();
        assert powerUps.isEmpty() : "Power-ups were not removed";
        checkInvariant();
    }

    /**
     * The player picks up a power-up from the map: it leaves the map and is either activated
     * (instant) or stored in the backpack (collectible)
     *
     * Preconditions: hasPlayer(), hasPowerUp(id)
     * Postconditions: !hasPowerUp(id), the power-up is ACTIVE or STORED
     */
    public void givePowerUpToPlayer(int id) {
        checkInvariant();
        checkState(hasPlayer(), "There is no player to give the power-up to");
        checkArgument(hasPowerUp(id), "There is no power-up with id %s", id);
        PowerUp powerUp = getPowerUp(id);

        // It has to leave the map list first: everything in powerUps must stay ON_MAP
        powerUps.remove(powerUp);
        player.collectPower(powerUp);

        assert !hasPowerUp(id) : "Power-up is still on the map";
        assert powerUp.isActive() || powerUp.isStored() : "Power-up was not collected";
        checkInvariant();
    }

    // assignment sets

    /**
     * Preconditions: hasCurrentMaze(), set != null, !hasAssignmentSet(set.getName()),
     *                every assignment of the set that is on the map is inside the current maze
     * Postcondition: hasAssignmentSet(set.getName())
     */
    public void addAssignmentSet(AssignmentSet set) {
        checkInvariant();
        checkState(hasCurrentMaze(), "A maze is needed before adding assignment sets");
        checkNotNull(set, "Assignment set can't be null");
        checkArgument(!hasAssignmentSet(set.getName()), "There is already a set called %s", set.getName());
        for (Assignment assignment : set.getAssignments()) {
            checkArgument(!assignment.isOnMap() || currentMaze.isInside(assignment.getPosition()),
                    "Assignment %s is outside the maze", assignment.getName());
        }
        int oldSize = assignmentSets.size();
        assignmentSets.add(set);
        assert hasAssignmentSet(set.getName()) && assignmentSets.size() == oldSize + 1 : "Set was not added";
        checkInvariant();
    }

    public boolean hasAssignmentSet(String name) {
        return findAssignmentSet(name).isPresent();
    }


    public AssignmentSet getAssignmentSet(String name) {
        checkArgument(hasAssignmentSet(name), "There is no set called %s", name);
        return findAssignmentSet(name).orElseThrow();
    }

    //return read-only list of the assignment sets of the current maze
    public List<AssignmentSet> getAssignmentSets() {
        return Collections.unmodifiableList(assignmentSets);
    }

    /**
     * Deletes a set and all its assignments
     *
     * Precondition: hasAssignmentSet(name)
     * Postcondition: !hasAssignmentSet(name)
     */
    public void removeAssignmentSet(String name) {
        checkInvariant();
        checkArgument(hasAssignmentSet(name), "There is no set called %s", name);
        int oldSize = assignmentSets.size();
        assignmentSets.remove(getAssignmentSet(name));
        assert !hasAssignmentSet(name) && assignmentSets.size() == oldSize - 1 : "Set was not removed";
        checkInvariant();
    }

    /**
     * Adds an assignment to an existing set. Use this instead of AssignmentSet.addAssignment
     * so the position is checked against the maze
     *
     * Preconditions: hasAssignmentSet(setName), assignment != null && inside the current maze,
     *                the set has no assignment with the same name
     * Postconditions: getAssignmentSet(setName).hasAssignment(assignment.getName()),
     *                 countAllAssignments() == old + 1
     */
    public void addAssignment(String setName, Assignment assignment) {
        checkInvariant();
        checkArgument(hasAssignmentSet(setName), "There is no set called %s", setName);
        checkNotNull(assignment, "Assignment can't be null");
        checkArgument(currentMaze.isInside(assignment.getPosition()),
                "Assignment position %s is outside the maze", assignment.getPosition());
        int oldCount = countAllAssignments();
        getAssignmentSet(setName).addAssignment(assignment);
        assert getAssignmentSet(setName).hasAssignment(assignment.getName()) : "Assignment was not added";
        assert countAllAssignments() == oldCount + 1 : "Assignment count did not increase";
        checkInvariant();
    }

    /**Remove assignments by name and set
     * Preconditions: hasAssignmentSet(setName) && that set hasAssignment(assignmentName)
     * Postcondition: !getAssignmentSet(setName).hasAssignment(assignmentName)
     */
    public void removeAssignment(String setName, String assignmentName) {
        checkInvariant();
        checkArgument(hasAssignmentSet(setName), "There is no set called %s", setName);
        getAssignmentSet(setName).removeAssignment(assignmentName);
        assert !getAssignmentSet(setName).hasAssignment(assignmentName) : "Assignment was not removed";
        checkInvariant();
    }

    /**
     * Empties a set but keeps it
     *
     * Precondition: hasAssignmentSet(setName)
     * Postcondition: getAssignmentSet(setName).isEmpty()
     */
    public void removeAllAssignmentsInSet(String setName) {
        checkInvariant();
        checkArgument(hasAssignmentSet(setName), "There is no set called %s", setName);
        getAssignmentSet(setName).removeAllAssignments();
        assert getAssignmentSet(setName).isEmpty() : "Set was not emptied";
        checkInvariant();
    }

    /**
     * Returns the assignment lying (ON_MAP) on that cell, if any
     *
     * Precondition: position != null
     */
    public Optional<Assignment> findAssignmentAt(CoordinateXY position) {
        checkNotNull(position, "Position can't be null");
        Assignment result = null;
        for (Assignment assignment : allAssignments()) {
            if (result == null && assignment.isOnMap() && assignment.getPosition().equals(position)) {
                result = assignment;
            }
        }
        return Optional.ofNullable(result);
    }

    /**
     * Returns the set the assignment belongs to
     *
     * Precondition: assignment != null && it belongs to one of the sets
     */
    public AssignmentSet findSetOf(Assignment assignment) {
        checkNotNull(assignment, "Assignment can't be null");
        AssignmentSet result = null;
        for (AssignmentSet set : assignmentSets) {
            if (set.contains(assignment)) {
                result = set;
            }
        }
        checkArgument(result != null, "Assignment %s does not belong to any set", assignment.getName());
        return result;
    }

   //return number of assignments in all the sets
    public int countAllAssignments() {
        return allAssignments().size();
    }

    public int countCollectedAssignments() {
        int result = 0;
        for (Assignment assignment : allAssignments()) {
            if (assignment.isCollected()) {
                result++;
            }
        }
        assert result >= 0 && result <= countAllAssignments() : "Wrong collected count";
        return result;
    }

    /**
     * The player needs at least 50% of all the assignments to be allowed to exit
     * If there are no assignments at all, the player can exit
     *
     * Postcondition: result == (2 * countCollectedAssignments() >= countAllAssignments())
     */
    public boolean hasEnoughAssignmentsToExit() {
        return 2 * countCollectedAssignments() >= countAllAssignments();
    }

    // whole map

    /**
     * True if nothing (player, guard, power-up or assignment on the map) is on that cell
     * Useful when placing new things on the map
     *
     * Preconditions: hasCurrentMaze(), position != null && inside the current maze
     */
    public boolean isCellFree(CoordinateXY position) {
        checkState(hasCurrentMaze(), "There is no maze being played");
        checkArgument(currentMaze.isInside(position), "Position %s is outside the maze", position);
        boolean playerThere = player != null && player.getPosition().equals(position);
        return !playerThere && !isGuardAt(position)
                && findPowerUpAt(position).isEmpty() && findAssignmentAt(position).isEmpty();
    }

    // private helpers

    // Removes everything that lives on the current map (not the player and not the mazes)
    private void clearMap() {
        guards.clear();
        powerUps.clear();
        assignmentSets.clear();
    }

    private Optional<Maze> findMaze(String name) {
        checkNotNull(name, "Maze name can't be null");
        Maze result = null;
        for (Maze maze : mazes) {
            if (maze.getName().equals(name)) {
                result = maze;
            }
        }
        return Optional.ofNullable(result);
    }

    private Optional<Guard> findGuard(int id) {
        Guard result = null;
        for (Guard guard : guards) {
            if (guard.getId() == id) {
                result = guard;
            }
        }
        return Optional.ofNullable(result);
    }

    private Optional<PowerUp> findPowerUp(int id) {
        PowerUp result = null;
        for (PowerUp powerUp : powerUps) {
            if (powerUp.getId() == id) {
                result = powerUp;
            }
        }
        return Optional.ofNullable(result);
    }

    private Optional<AssignmentSet> findAssignmentSet(String name) {
        checkNotNull(name, "Set name can't be null");
        AssignmentSet result = null;
        for (AssignmentSet set : assignmentSets) {
            if (set.getName().equals(name)) {
                result = set;
            }
        }
        return Optional.ofNullable(result);
    }

    // Every assignment of every set in one list
    private List<Assignment> allAssignments() {
        List<Assignment> result = new ArrayList<>();
        for (AssignmentSet set : assignmentSets) {
            result.addAll(set.getAssignments());
        }
        return result;
    }

    private void checkInvariant() {
        checkState(mazes != null && guards != null && powerUps != null && assignmentSets != null,
                "Invariant: lists can't be null");
        checkState(nextId >= 1, "Invariant: nextId has to be at least 1");

        Set<String> mazeNames = new HashSet<>();
        for (Maze maze : mazes) {
            checkState(maze != null, "Invariant: null maze in the list");
            checkState(mazeNames.add(maze.getName()), "Invariant: two mazes called %s", maze.getName());
        }
        checkState(currentMaze == null || mazes.contains(currentMaze), "Invariant: current maze is not in the maze list");
        checkState(currentMaze != null || (player == null && guards.isEmpty() && powerUps.isEmpty() && assignmentSets.isEmpty()),
                "Invariant: without a maze there can't be a player or things on the map");

        if (player != null) {
            checkState(currentMaze.isInside(player.getPosition()), "Invariant: player is outside the maze");
        }

        Set<Integer> ids = new HashSet<>();
        for (Guard guard : guards) {
            checkState(guard != null, "Invariant: null guard in the list");
            checkState(currentMaze.isInside(guard.getPosition()), "Invariant: guard %s is outside the maze", guard.getId());
            checkState(ids.add(guard.getId()), "Invariant: two guards with id %s", guard.getId());
            checkState(guard.getId() < nextId, "Invariant: guard id %s is not less than nextId", guard.getId());
        }

        ids.clear();
        for (PowerUp powerUp : powerUps) {
            checkState(powerUp != null, "Invariant: null power-up in the list");
            checkState(powerUp.isOnMap(), "Invariant: power-up %s in the map list is not ON_MAP", powerUp.getId());
            checkState(currentMaze.isInside(powerUp.getPosition()), "Invariant: power-up %s is outside the maze", powerUp.getId());
            checkState(ids.add(powerUp.getId()), "Invariant: two power-ups with id %s", powerUp.getId());
            checkState(powerUp.getId() < nextId, "Invariant: power-up id %s is not less than nextId", powerUp.getId());
        }

        Set<String> setNames = new HashSet<>();
        for (AssignmentSet set : assignmentSets) {
            checkState(set != null, "Invariant: null assignment set in the list");
            checkState(setNames.add(set.getName()), "Invariant: two sets called %s", set.getName());
            for (Assignment assignment : set.getAssignments()) {
                checkState(!assignment.isOnMap() || currentMaze.isInside(assignment.getPosition()),
                        "Invariant: assignment %s is outside the maze", assignment.getName());
            }
        }
    }
}
