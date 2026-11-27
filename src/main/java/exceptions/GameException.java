package exceptions;

/**
 * Errors from the logic that the UI shows to the user. Checked so the UI has to catch them
 * The different errors are inside this class to keep them in one file
 */
public abstract class GameException extends Exception {

    protected GameException(String message) {
        super(message);
    }

    /** The user asked for a maze, guard, item, set or assignment that does not exist */
    public static class ElementNotFoundException extends GameException {
        public ElementNotFoundException(String message) {
            super(message);
        }
    }

    /** The name is already used (maze, set, assignment) or there is already a player */
    public static class DuplicateElementException extends GameException {
        public DuplicateElementException(String message) {
            super(message);
        }
    }

    /** A typed value is not allowed: empty name, negative seed, number out of range, etc */
    public static class InvalidValueException extends GameException {
        public InvalidValueException(String message) {
            super(message);
        }
    }

    /** The coordinate is outside the maze or the cell is already taken */
    public static class InvalidPositionException extends GameException {
        public InvalidPositionException(String message) {
            super(message);
        }
    }

    /** There is no path between a new element and the player (or between the player and the exit) */
    public static class UnreachablePositionException extends GameException {
        public UnreachablePositionException(String message) {
            super(message);
        }
    }

    /** The player tried to walk through a wall */
    public static class MovementBlockedException extends GameException {
        public MovementBlockedException(String message) {
            super(message);
        }
    }

    /** The action needs something that does not exist yet, e.g. a guard before there is a player */
    public static class MissingPrerequisiteException extends GameException {
        public MissingPrerequisiteException(String message) {
            super(message);
        }
    }

    /** There is no free cell reachable by the player to place a new assignment */
    public static class NoFreeCellException extends GameException {
        public NoFreeCellException(String message) {
            super(message);
        }
    }

    /** The player wants to use a stored power-up type that is not in the backpack */
    public static class PowerUpUnavailableException extends GameException {
        public PowerUpUnavailableException(String message) {
            super(message);
        }
    }
}
