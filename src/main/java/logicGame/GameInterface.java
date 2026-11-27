package logicGame;

import domain.Assignment;
import domain.AssignmentSet;
import domain.Difficulty;
import domain.Direction;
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

import java.util.List;

/**
 * Methods the UI can use
 */
public interface GameInterface {

    // Add maze / remove maze / show maze
    void checkNewMazeName(String name, int seed) throws InvalidValueException, DuplicateElementException;

    void checkMazeSize(int height, int width) throws InvalidValueException;

    Maze previewMaze(String name, int seed, int height, int width, boolean random)
            throws InvalidValueException, DuplicateElementException;

    void addMaze(Maze maze) throws DuplicateElementException;

    Maze findMaze(String name) throws ElementNotFoundException;

    void removeMaze(String name) throws ElementNotFoundException;

    // Add player / remove player / move player
    void checkPlayerName(String name)
            throws MissingPrerequisiteException, DuplicateElementException, InvalidValueException;

    void checkPlayerPosition(int x, int y)
            throws MissingPrerequisiteException, InvalidPositionException, UnreachablePositionException;

    Player addPlayer(String name, int x, int y) throws MissingPrerequisiteException, DuplicateElementException,
            InvalidValueException, InvalidPositionException, UnreachablePositionException;

    void removePlayer() throws MissingPrerequisiteException;

    void movePlayer(Direction direction) throws MissingPrerequisiteException, MovementBlockedException;

    PowerUp useStoredPower(PowerType type) throws MissingPrerequisiteException, PowerUpUnavailableException;

    // Add guard / remove guard / remove all guards
    void checkGuardPosition(int x, int y)
            throws MissingPrerequisiteException, InvalidPositionException, UnreachablePositionException;

    void checkGuardDamage(int damage) throws InvalidValueException;

    void checkGuardHealth(int health) throws InvalidValueException;

    Guard addGuard(int x, int y, int damage, int health) throws MissingPrerequisiteException,
            InvalidPositionException, UnreachablePositionException, InvalidValueException;

    Guard findGuard(int id) throws InvalidValueException, ElementNotFoundException;

    void removeGuard(int id) throws InvalidValueException, ElementNotFoundException;

    void removeAllGuards() throws MissingPrerequisiteException;

    // Add item / remove item / remove all items
    void checkItemPosition(int x, int y)
            throws MissingPrerequisiteException, InvalidPositionException, UnreachablePositionException;

    PowerUp addItem(int x, int y, PowerType type, UseMode mode)
            throws MissingPrerequisiteException, InvalidPositionException, UnreachablePositionException;

    PowerUp findItem(int id) throws InvalidValueException, ElementNotFoundException;

    void removeItem(int id) throws InvalidValueException, ElementNotFoundException;

    void removeAllItems() throws MissingPrerequisiteException;

    // Add set / remove set / remove all in set
    void checkSetName(String name)
            throws MissingPrerequisiteException, InvalidValueException, DuplicateElementException;

    AssignmentSet addSet(String name)
            throws MissingPrerequisiteException, InvalidValueException, DuplicateElementException;

    AssignmentSet findSet(String name) throws ElementNotFoundException;

    void removeSet(String name) throws ElementNotFoundException;

    void removeAllInSet(String name) throws ElementNotFoundException;

    // Add assignment / remove assignment
    void checkAssignmentName(String setName, String name)
            throws ElementNotFoundException, InvalidValueException, DuplicateElementException;

    void checkDescription(String description) throws InvalidValueException;

    Assignment addAssignment(String setName, String name, String description, Difficulty difficulty)
            throws MissingPrerequisiteException, ElementNotFoundException, InvalidValueException,
            DuplicateElementException, NoFreeCellException;

    Assignment findAssignment(String setName, String name) throws ElementNotFoundException;

    void removeAssignment(String setName, String name) throws ElementNotFoundException;

    // Checks used at the start of flows that need a maze or a player
    void checkMazeExists() throws MissingPrerequisiteException;

    void checkPlayerExists() throws MissingPrerequisiteException;

    // Read-only queries for the UI
    List<Maze> getMazes();

    Maze getCurrentMaze() throws MissingPrerequisiteException;

    boolean isCurrentMaze(String name);

    boolean hasPlayer();

    Player getPlayer() throws MissingPrerequisiteException;

    List<Guard> getGuards();

    List<PowerUp> getItems();

    List<AssignmentSet> getSets();

    int countCollectedAssignments();

    int countAllAssignments();

    int getMovesLeft();
}
