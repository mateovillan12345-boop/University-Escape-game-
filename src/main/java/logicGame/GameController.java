package logicGame;

import domain.Actor;
import domain.Assignment;
import domain.AssignmentSet;
import domain.AssignmentStatus;
import domain.CoordinateXY;
import domain.Difficulty;
import domain.Direction;
import domain.GameStatus;
import domain.Guard;
import domain.Maze;
import domain.Player;
import domain.PowerType;
import domain.PowerUp;
import domain.UseMode;
import exceptions.GameException.DuplicateElementException;
import exceptions.GameException.ElementNotFoundException;
import exceptions.GameException.InvalidPositionException;
import exceptions.GameException.InvalidValueException;
import exceptions.GameException.MissingPrerequisiteException;
import exceptions.GameException.MovementBlockedException;
import exceptions.GameException.NoFreeCellException;
import exceptions.GameException.PowerUpUnavailableException;
import exceptions.GameException.UnreachablePositionException;

import java.util.ArrayList;
import java.util.Collections;
import java.util.HashMap;
import java.util.List;
import java.util.Map;
import java.util.Random;

import static com.google.common.base.Preconditions.checkNotNull;
import static com.google.common.base.Preconditions.checkState;

/**
 * Logic of the game. Checks the values that come from the UI and then changes the domain
 * If something is wrong it throws one of our GameExceptions so the UI can show the message
 *
 * The invariant says that the controller parts are never null, that there is a start cell only
 * when there is a player (and it is inside the maze), that the player always has between 1 and
 * movesPerTurn() moves (0 without player) and that resting guards exist and rest at least 1 turn
 * Methods that only check or look something up don't change anything, so they don't call it
 */
public class GameController implements GameInterface {
    private static final int MAX_MAZE_SIZE = 10;
    private static final CoordinateXY MAZE_START = new CoordinateXY(0, 0); // start of a new maze
    private static final int GUARD_CHASE_RANGE = 5;
    private static final int GUARD_REST_TURNS = 2;
    private static final int SET_COMPLETED_BONUS = 50;
    private static final int ESCAPE_BONUS = 100;

    private final GameStatus game;
    private final PathFinder pathFinder;
    private final MazeGenerator mazeGenerator;
    private final Random random; // for guards and where assignments go
    private final Map<Integer, Integer> restingGuards; // guard id -> turns resting
    private CoordinateXY playerStart; // where the player respawns, null if no player
    private int movesLeft; // moves left in this turn

    // Starts an empty game, no mazes and no player
    public GameController() {
        game = new GameStatus();
        pathFinder = new PathFinder();
        mazeGenerator = new MazeGenerator(pathFinder);
        random = new Random();
        restingGuards = new HashMap<>();
        playerStart = null;
        movesLeft = 0;
        checkInvariant();
    }

    // Mazes

    /**
     * First step of Add maze. The name can't be null or empty, the seed
     * can't be negative and there can't be another maze with that name
     */
    @Override
    public void checkNewMazeName(String name, int seed) throws InvalidValueException, DuplicateElementException {
        requireText(name, "name");
        if (seed < 0) {
            throw new InvalidValueException("seed can't be negative, use 0 or more");
        }
        if (game.hasMaze(name)) {
            throw new DuplicateElementException("maze " + name + " already exists, use another name");
        }
    }

    // Height and width go from 1 to MAX_MAZE_SIZE
    @Override
    public void checkMazeSize(int height, int width) throws InvalidValueException {
        requireRange(height, 1, MAX_MAZE_SIZE, "height");
        requireRange(width, 1, MAX_MAZE_SIZE, "width");
    }

    /**
     * Creates the maze for the preview but doesn't add it to the game. It checks the same as the
     * two methods above, and after building we make sure the maze has the size we asked for
     */
    @Override
    public Maze previewMaze(String name, int seed, int height, int width, boolean random)
            throws InvalidValueException, DuplicateElementException {
        checkNewMazeName(name, seed);
        checkMazeSize(height, width);

        Maze result = new MazeBuilder(mazeGenerator)
                .name(name)
                .seed(seed)
                .size(height, width)
                .random(random)
                .build();

        assert result.getHeight() == height && result.getWidth() == width && !game.hasMaze(name);
        return result;
    }

    /**
     * Adds the maze after the user confirms. If there was no maze being played this one
     * becomes the current one, so after this there is always a current maze
     */
    @Override
    public void addMaze(Maze maze) throws DuplicateElementException {
        checkInvariant();
        checkNotNull(maze, "Maze can't be null");
        if (game.hasMaze(maze.getName())) {
            throw new DuplicateElementException("maze " + maze.getName() + " already exists, use another name");
        }

        game.addMaze(maze);
        if (!game.hasCurrentMaze()) {
            game.switchToMaze(maze.getName(), MAZE_START);
        }

        assert game.hasMaze(maze.getName()) && game.hasCurrentMaze() : "Maze was not added";
        checkInvariant();
    }

    @Override
    public Maze findMaze(String name) throws ElementNotFoundException {
        checkNotNull(name, "Maze name can't be null");
        if (!game.hasMaze(name)) {
            throw new ElementNotFoundException("no maze called " + name + ", check the name (type mazes to see them)");
        }
        return game.getMaze(name);
    }

    /**
     * Removes a maze. If it was the current one the player and everything on it are gone too,
     * and the first maze left (if there is one) becomes the current maze
     */
    @Override
    public void removeMaze(String name) throws ElementNotFoundException {
        checkInvariant();
        boolean wasCurrent = isCurrentMaze(findMaze(name).getName());

        game.removeMaze(name);
        if (wasCurrent) {
            playerStart = null;
            movesLeft = 0;
            restingGuards.clear();
            if (!game.getMazes().isEmpty()) {
                game.switchToMaze(game.getMazes().get(0).getName(), MAZE_START);
            }
        }

        assert !game.hasMaze(name) && (game.getMazes().isEmpty() || game.hasCurrentMaze());
        checkInvariant();
    }

    // Player

    // We need a maze, no other player and a name that is not empty
    @Override
    public void checkPlayerName(String name)
            throws MissingPrerequisiteException, DuplicateElementException, InvalidValueException {
        requireMaze();
        if (game.hasPlayer()) {
            throw new DuplicateElementException("there is already a player, remove it first");
        }
        requireText(name, "name");
    }

    // The start cell has to be free, not the exit, and with a path to the exit
    @Override
    public void checkPlayerPosition(int x, int y)
            throws MissingPrerequisiteException, InvalidPositionException, UnreachablePositionException {
        playerPositionFor(x, y);
    }

    /**
     * Creates the player full health, 0 points, empty backpack, after checking the name and the
     * position again. At the end the player is in the game and has a full turn to play
     */
    @Override
    public Player addPlayer(String name, int x, int y) throws MissingPrerequisiteException,
            DuplicateElementException, InvalidValueException, InvalidPositionException, UnreachablePositionException {
        checkInvariant();
        checkPlayerName(name);
        CoordinateXY position = playerPositionFor(x, y);

        Player player = new Player(name, position);
        game.addPlayer(player);
        playerStart = position;
        movesLeft = movesPerTurn();

        assert game.getPlayer() == player && movesLeft == movesPerTurn() : "Player was not added";
        checkInvariant();
        return player;
    }

    // Removes the player, there has to be one
    @Override
    public void removePlayer() throws MissingPrerequisiteException {
        checkInvariant();
        requirePlayer();
        game.removePlayer();
        playerStart = null;
        movesLeft = 0;
        assert !game.hasPlayer();
        checkInvariant();
    }

    /**
     * Moves the player one cell. The direction can't be null and there can't be a wall there
     * After moving the player picks up what is on the cell, if it is on the exit with enough
     * assignments it escapes, and when the moves of the turn run out the guards play
     * In the end the player is on the next cell, or on its start cell if it escaped or was defeated
     */
    @Override
    public void movePlayer(Direction direction) throws MissingPrerequisiteException, MovementBlockedException {
        checkInvariant();
        checkNotNull(direction, "Direction can't be null");
        requirePlayer();
        Player player = game.getPlayer();
        if (!game.canPlayerMove(direction)) {
            throw new MovementBlockedException("wall there, try another direction");
        }
        CoordinateXY expected = game.getCurrentMaze().neighbour(player.getPosition(), direction);

        game.movePlayer(direction);
        pickUpPowerUp();
        pickUpAssignment();

        if (game.isPlayerOnExit() && game.hasEnoughAssignmentsToExit()) {
            escape();
        } else {
            movesLeft--;
            if (movesLeft == 0) {
                endTurn();
            }
        }

        assert player.getPosition().equals(expected) || player.getPosition().equals(playerStart);
        checkInvariant();
    }

    /**
     * Takes a power of that type out of the backpack and activates it, it doesn't cost a move
     * The player must have one stored. After this the power is active and the backpack has one less
     */
    @Override
    public PowerUp useStoredPower(PowerType type) throws MissingPrerequisiteException, PowerUpUnavailableException {
        checkInvariant();
        checkNotNull(type, "Power type can't be null");
        requirePlayer();
        Player player = game.getPlayer();
        if (!player.hasStoredPower(type)) {
            throw new PowerUpUnavailableException("you don't have " + type.name().toLowerCase() + " in the backpack, pick another one");
        }
        int oldCount = player.countStoredPowers(type);
        PowerUp chosen = firstStoredPower(player, type); // the backpack uses the first one of that type

        player.useStoredPower(type);
        if (type == PowerType.SPEED) {
            movesLeft += chosen.getAmount();
        }

        assert chosen.isActive() && player.countStoredPowers(type) == oldCount - 1 : "Power was not used";
        checkInvariant();
        return chosen;
    }

    // Guards

    // Needs a player, a free cell and a path from there to the player
    @Override
    public void checkGuardPosition(int x, int y)
            throws MissingPrerequisiteException, InvalidPositionException, UnreachablePositionException {
        placementFor(x, y);
    }

    @Override
    public void checkGuardDamage(int damage) throws InvalidValueException {
        requireRange(damage, 1, Guard.MAX_DAMAGE, "damage");
    }

    @Override
    public void checkGuardHealth(int health) throws InvalidValueException {
        requireRange(health, 1, Actor.MAX_HEALTH, "health");
    }

    /**
     * Creates the guard with the next id, checking the position, damage and health again
     * After this there is one more guard in the game
     */
    @Override
    public Guard addGuard(int x, int y, int damage, int health) throws MissingPrerequisiteException,
            InvalidPositionException, UnreachablePositionException, InvalidValueException {
        checkInvariant();
        CoordinateXY position = placementFor(x, y);
        checkGuardDamage(damage);
        checkGuardHealth(health);
        int oldCount = game.getGuards().size();

        Guard guard = Guard.builder()
                .id(game.takeNextId())
                .position(position)
                .damage(damage)
                .health(health)
                .build();
        game.addGuard(guard);

        assert game.hasGuard(guard.getId()) && game.getGuards().size() == oldCount + 1 : "Guard was not added";
        checkInvariant();
        return guard;
    }

    // The id has to be positive and belong to a guard
    @Override
    public Guard findGuard(int id) throws InvalidValueException, ElementNotFoundException {
        requirePositiveId(id);
        if (!game.hasGuard(id)) {
            throw new ElementNotFoundException("no guard with id " + id + ", use one from the list");
        }
        return game.getGuard(id);
    }

    @Override
    public void removeGuard(int id) throws InvalidValueException, ElementNotFoundException {
        checkInvariant();
        findGuard(id);
        game.removeGuard(id);
        restingGuards.remove(id);
        assert !game.hasGuard(id);
        checkInvariant();
    }

    @Override
    public void removeAllGuards() throws MissingPrerequisiteException {
        checkInvariant();
        requireMaze();
        game.removeAllGuards();
        restingGuards.clear();
        assert game.getGuards().isEmpty();
        checkInvariant();
    }

    // Items (power-ups)

    @Override
    public void checkItemPosition(int x, int y)
            throws MissingPrerequisiteException, InvalidPositionException, UnreachablePositionException {
        placementFor(x, y);
    }

    /**
     * Puts a power-up on the map with the next id. Type and mode can't be null, the amount
     * and duration depend on the type. At the end the item is on the map in that cell
     */
    @Override
    public PowerUp addItem(int x, int y, PowerType type, UseMode mode)
            throws MissingPrerequisiteException, InvalidPositionException, UnreachablePositionException {
        checkInvariant();
        checkNotNull(type, "Power type can't be null");
        checkNotNull(mode, "Use mode can't be null");
        CoordinateXY position = placementFor(x, y);

        PowerUp powerUp = PowerUp.builder()
                .id(game.takeNextId())
                .position(position)
                .type(type)
                .mode(mode)
                .amount(powerAmount(type))
                .duration(powerDuration(type))
                .build();
        game.addPowerUp(powerUp);

        assert game.hasPowerUp(powerUp.getId()) && powerUp.getPosition().equals(position) : "Item was not added";
        checkInvariant();
        return powerUp;
    }

    @Override
    public PowerUp findItem(int id) throws InvalidValueException, ElementNotFoundException {
        requirePositiveId(id);
        if (!game.hasPowerUp(id)) {
            throw new ElementNotFoundException("no item with id " + id + ", use one from the list");
        }
        return game.getPowerUp(id);
    }

    @Override
    public void removeItem(int id) throws InvalidValueException, ElementNotFoundException {
        checkInvariant();
        findItem(id);
        game.removePowerUp(id);
        assert !game.hasPowerUp(id);
        checkInvariant();
    }

    @Override
    public void removeAllItems() throws MissingPrerequisiteException {
        checkInvariant();
        requireMaze();
        game.removeAllPowerUps();
        assert game.getPowerUps().isEmpty();
        checkInvariant();
    }

    // Assignment sets

    // Needs a maze and a name that is not empty or used
    @Override
    public void checkSetName(String name)
            throws MissingPrerequisiteException, InvalidValueException, DuplicateElementException {
        requireMaze();
        requireText(name, "name");
        if (game.hasAssignmentSet(name)) {
            throw new DuplicateElementException("set " + name + " already exists, use another name");
        }
    }

    @Override
    public AssignmentSet addSet(String name)
            throws MissingPrerequisiteException, InvalidValueException, DuplicateElementException {
        checkInvariant();
        checkSetName(name);
        AssignmentSet set = new AssignmentSet(name);
        game.addAssignmentSet(set);
        assert game.hasAssignmentSet(name) && set.isEmpty();
        checkInvariant();
        return set;
    }

    @Override
    public AssignmentSet findSet(String name) throws ElementNotFoundException {
        checkNotNull(name, "Set name can't be null");
        if (!game.hasAssignmentSet(name)) {
            throw new ElementNotFoundException("no set called " + name + ", check the name or create it with addset");
        }
        return game.getAssignmentSet(name);
    }

    // Removes the set with its assignments
    @Override
    public void removeSet(String name) throws ElementNotFoundException {
        checkInvariant();
        findSet(name);
        game.removeAssignmentSet(name);
        assert !game.hasAssignmentSet(name);
        checkInvariant();
    }

    // Keeps the set but empties it
    @Override
    public void removeAllInSet(String name) throws ElementNotFoundException {
        checkInvariant();
        findSet(name);
        game.removeAllAssignmentsInSet(name);
        assert game.getAssignmentSet(name).isEmpty();
        checkInvariant();
    }

    // Assignments

    // The set has to exist and the name can't be empty or already be in that set
    @Override
    public void checkAssignmentName(String setName, String name)
            throws ElementNotFoundException, InvalidValueException, DuplicateElementException {
        AssignmentSet set = findSet(setName);
        requireText(name, "name");
        if (set.hasAssignment(name)) {
            throw new DuplicateElementException("that assignment is already in " + setName + ", use another name");
        }
    }

    @Override
    public void checkDescription(String description) throws InvalidValueException {
        requireText(description, "description");
    }

    /**
     * Creates the assignment and puts it in a random free cell that the player can reach
     * (the wind blew it there). We need a player for that, and the difficulty can't be null
     * After this the set has the new assignment and the count of assignments went up by one
     */
    @Override
    public Assignment addAssignment(String setName, String name, String description, Difficulty difficulty)
            throws MissingPrerequisiteException, ElementNotFoundException, InvalidValueException,
            DuplicateElementException, NoFreeCellException {
        checkInvariant();
        checkNotNull(difficulty, "Difficulty can't be null");
        requirePlayer();
        checkAssignmentName(setName, name);
        checkDescription(description);
        int oldCount = game.countAllAssignments();

        Assignment assignment = Assignment.builder()
                .name(name)
                .description(description)
                .difficulty(difficulty)
                .position(randomCellReachableByPlayer())
                .build();
        game.addAssignment(setName, assignment);

        assert game.getAssignmentSet(setName).hasAssignment(name) && game.countAllAssignments() == oldCount + 1;
        checkInvariant();
        return assignment;
    }

    @Override
    public Assignment findAssignment(String setName, String name) throws ElementNotFoundException {
        AssignmentSet set = findSet(setName);
        checkNotNull(name, "Assignment name can't be null");
        if (!set.hasAssignment(name)) {
            throw new ElementNotFoundException("no assignment " + name + " in " + setName + ", check the name");
        }
        return set.getAssignment(name);
    }

    @Override
    public void removeAssignment(String setName, String name) throws ElementNotFoundException {
        checkInvariant();
        findAssignment(setName, name);
        game.removeAssignment(setName, name);
        assert !game.getAssignmentSet(setName).hasAssignment(name);
        checkInvariant();
    }

    // Checks the UI uses before starting a flow

    @Override
    public void checkMazeExists() throws MissingPrerequisiteException {
        requireMaze();
    }

    @Override
    public void checkPlayerExists() throws MissingPrerequisiteException {
        requirePlayer();
    }

    // Getters for the UI

    @Override
    public List<Maze> getMazes() {
        return game.getMazes();
    }

    @Override
    public Maze getCurrentMaze() throws MissingPrerequisiteException {
        requireMaze();
        return game.getCurrentMaze();
    }

    @Override
    public boolean isCurrentMaze(String name) {
        checkNotNull(name, "Maze name can't be null");
        return game.hasCurrentMaze() && game.getCurrentMaze().getName().equals(name);
    }

    @Override
    public boolean hasPlayer() {
        return game.hasPlayer();
    }

    @Override
    public Player getPlayer() throws MissingPrerequisiteException {
        requirePlayer();
        return game.getPlayer();
    }

    @Override
    public List<Guard> getGuards() {
        return game.getGuards();
    }

    @Override
    public List<PowerUp> getItems() {
        return game.getPowerUps();
    }

    @Override
    public List<AssignmentSet> getSets() {
        return game.getAssignmentSets();
    }

    @Override
    public int countCollectedAssignments() {
        return game.countCollectedAssignments();
    }

    @Override
    public int countAllAssignments() {
        return game.countAllAssignments();
    }

    @Override
    public int getMovesLeft() {
        return movesLeft;
    }

    // What happens when the player moves

    // an instant SPEED gives the extra move right away
    private void pickUpPowerUp() {
        game.findPowerUpAt(game.getPlayer().getPosition()).ifPresent(powerUp -> {
            game.givePowerUpToPlayer(powerUp.getId());
            if (powerUp.isActive() && powerUp.getType() == PowerType.SPEED) {
                movesLeft += powerUp.getAmount();
            }
        });
    }

    private void pickUpAssignment() {
        game.findAssignmentAt(game.getPlayer().getPosition()).ifPresent(assignment -> {
            Player player = game.getPlayer();
            assignment.markCollected();
            player.addPoints(pointsFor(assignment.getDifficulty()));
            if (game.findSetOf(assignment).isCompleted()) {
                player.addPoints(SET_COMPLETED_BONUS);
                player.heal(Actor.MAX_HEALTH);
            }
        });
    }

    private void escape() {
        for (AssignmentSet set : game.getAssignmentSets()) {
            for (Assignment assignment : set.getAssignments()) {
                if (assignment.getStatus() == AssignmentStatus.COLLECTED) {
                    assignment.markCompleted();
                }
            }
        }
        game.getPlayer().addPoints(ESCAPE_BONUS);

        List<Maze> mazes = game.getMazes();
        int next = (mazes.indexOf(game.getCurrentMaze()) + 1) % mazes.size(); // back to the first one at the end
        game.switchToMaze(mazes.get(next).getName(), MAZE_START);
        restingGuards.clear();
        playerStart = MAZE_START;
        movesLeft = movesPerTurn();
    }

    // called when the player has no moves left
    private void endTurn() {
        List<Guard> awake = new ArrayList<>();
        for (Guard guard : game.getGuards()) {
            if (!restingGuards.containsKey(guard.getId())) {
                awake.add(guard);
            }
        }
        // resting guards rest one turn less
        restingGuards.replaceAll((id, turns) -> turns - 1);
        restingGuards.values().removeIf(turns -> turns == 0);

        for (Guard guard : awake) {
            Direction step = chooseGuardStep(guard);
            if (step != null) {
                game.moveGuard(guard.getId(), step);
            }
        }
        guardsAttack(awake);
        game.getPlayer().endTurn();
        movesLeft = movesPerTurn();
    }

    // null = the guard stays where it is
    private Direction chooseGuardStep(Guard guard) {
        Maze maze = game.getCurrentMaze();
        Player player = game.getPlayer();
        CoordinateXY position = guard.getPosition();

        boolean chasing = !player.hasActivePower(PowerType.INVISIBILITY)
                && position.distanceTo(player.getPosition()) <= GUARD_CHASE_RANGE;
        if (chasing) {
            List<CoordinateXY> path = pathFinder.findPath(maze, position, player.getPosition());
            return path.size() >= 2 ? directionBetween(position, path.get(1)) : null;
        }
        List<Direction> open = new ArrayList<>();
        for (Direction direction : Direction.values()) {
            if (maze.canMove(position, direction)) {
                open.add(direction);
            }
        }
        return open.isEmpty() ? null : open.get(random.nextInt(open.size()));
    }

    private void guardsAttack(List<Guard> guards) {
        Player player = game.getPlayer();
        if (!player.hasActivePower(PowerType.INVISIBILITY)) {
            for (Guard guard : guards) {
                if (!player.isDefeated() && catches(guard, player)) {
                    guard.attack(player);
                    restingGuards.put(guard.getId(), GUARD_REST_TURNS);
                }
            }
        }
        if (player.isDefeated()) {
            game.placePlayer(playerStart);
            player.heal(Actor.MAX_HEALTH);
        }
    }

    private boolean catches(Guard guard, Player player) {
        CoordinateXY guardPosition = guard.getPosition();
        CoordinateXY playerPosition = player.getPosition();
        if (guardPosition.equals(playerPosition)) {
            return true;
        }
        return guardPosition.isNextTo(playerPosition)
                && game.getCurrentMaze().canMove(guardPosition, directionBetween(guardPosition, playerPosition));
    }

    // Helpers

    private int movesPerTurn() {
        int result = 1;
        if (game.hasPlayer()) {
            for (PowerUp power : game.getPlayer().getActivePowers()) {
                if (power.getType() == PowerType.SPEED) {
                    result += power.getAmount();
                }
            }
        }
        return result;
    }

    private static int pointsFor(Difficulty difficulty) {
        return switch (difficulty) {
            case EASY -> 10;
            case MEDIUM -> 20;
            case HARD -> 30;
        };
    }

    private static int powerAmount(PowerType type) {
        return type == PowerType.HEAL ? 30 : 1;
    }

    private static int powerDuration(PowerType type) {
        return type == PowerType.HEAL ? 1 : 3;
    }

    // direction to go from a cell to the one next to it
    private Direction directionBetween(CoordinateXY from, CoordinateXY to) {
        for (Direction direction : Direction.values()) {
            if (from.x() + direction.getDeltaX() == to.x() && from.y() + direction.getDeltaY() == to.y()) {
                return direction;
            }
        }
        throw new IllegalStateException(to + " is not next to " + from);
    }

    private PowerUp firstStoredPower(Player player, PowerType type) {
        for (PowerUp power : player.getStoredPowers()) {
            if (power.getType() == type) {
                return power;
            }
        }
        throw new IllegalStateException("No stored " + type);
    }

    private CoordinateXY playerPositionFor(int x, int y)
            throws MissingPrerequisiteException, InvalidPositionException, UnreachablePositionException {
        requireMaze();
        CoordinateXY position = freeCellAt(x, y);
        Maze maze = game.getCurrentMaze();
        if (maze.isExit(position)) {
            throw new InvalidPositionException("can't start on the exit, pick another cell");
        }
        if (!pathFinder.hasPath(maze, position, maze.getExitPosition())) {
            throw new UnreachablePositionException("no path to the exit from there, pick another cell");
        }
        return position;
    }

    private CoordinateXY placementFor(int x, int y)
            throws MissingPrerequisiteException, InvalidPositionException, UnreachablePositionException {
        requirePlayer();
        CoordinateXY position = freeCellAt(x, y);
        if (!isReachableByPlayer(position)) {
            throw new UnreachablePositionException("the player can't get to that cell, pick another one");
        }
        return position;
    }

    // checks x and y before creating the coordinate (CoordinateXY doesn't accept negatives)
    private CoordinateXY freeCellAt(int x, int y) throws InvalidPositionException {
        Maze maze = game.getCurrentMaze();
        if (x < 0 || y < 0 || x >= maze.getWidth() || y >= maze.getHeight()) {
            throw new InvalidPositionException("outside the maze, x goes 0-" + (maze.getWidth() - 1)
                    + " and y 0-" + (maze.getHeight() - 1));
        }
        CoordinateXY position = new CoordinateXY(x, y);
        if (!game.isCellFree(position)) {
            throw new InvalidPositionException("that cell is taken, pick an empty one");
        }
        return position;
    }

    private boolean isReachableByPlayer(CoordinateXY position) {
        return pathFinder.hasPath(game.getCurrentMaze(), position, game.getPlayer().getPosition());
    }

    private CoordinateXY randomCellReachableByPlayer() throws NoFreeCellException {
        Maze maze = game.getCurrentMaze();
        List<CoordinateXY> candidates = new ArrayList<>();
        for (int y = 0; y < maze.getHeight(); y++) {
            for (int x = 0; x < maze.getWidth(); x++) {
                CoordinateXY cell = new CoordinateXY(x, y);
                if (game.isCellFree(cell) && !maze.isExit(cell)) {
                    candidates.add(cell);
                }
            }
        }
        Collections.shuffle(candidates, random);
        for (CoordinateXY cell : candidates) {
            if (isReachableByPlayer(cell)) {
                return cell;
            }
        }
        throw new NoFreeCellException("no free cell left, remove something first");
    }

    private void requireMaze() throws MissingPrerequisiteException {
        if (!game.hasCurrentMaze()) {
            throw new MissingPrerequisiteException("no maze yet, use addmaze first");
        }
    }

    private void requirePlayer() throws MissingPrerequisiteException {
        requireMaze();
        if (!game.hasPlayer()) {
            throw new MissingPrerequisiteException("no player yet, use addplayer first");
        }
    }

    // null is a programming error (the UI never sends null), empty is the user's mistake
    private void requireText(String value, String what) throws InvalidValueException {
        checkNotNull(value, "%s can't be null", what);
        if (value.isBlank()) {
            throw new InvalidValueException(what + " can't be empty");
        }
    }

    private void requireRange(int value, int min, int max, String what) throws InvalidValueException {
        if (value < min || value > max) {
            throw new InvalidValueException(what + " has to be " + min + "-" + max);
        }
    }

    private void requirePositiveId(int id) throws InvalidValueException {
        if (id < 1) {
            throw new InvalidValueException("id has to be 1 or more");
        }
    }

    private void checkInvariant() {
        checkState(game != null && pathFinder != null && mazeGenerator != null && random != null
                && restingGuards != null, "Invariant: the controller parts can't be null");
        for (Map.Entry<Integer, Integer> entry : restingGuards.entrySet()) {
            checkState(game.hasGuard(entry.getKey()) && entry.getValue() >= 1, "Invariant: wrong resting guard");
        }
        checkState((playerStart != null) == game.hasPlayer(), "Invariant: start cell only when there is a player");
        checkState(playerStart == null || game.getCurrentMaze().isInside(playerStart),
                "Invariant: start cell outside the maze");
        if (game.hasPlayer()) {
            checkState(movesLeft >= 1 && movesLeft <= movesPerTurn(), "Invariant: wrong moves left");
        } else {
            checkState(movesLeft == 0, "Invariant: no player but there are moves left");
        }
    }
}
