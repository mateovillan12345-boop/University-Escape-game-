package domain;

/**
 *
 *   ON_MAP    -> somewhere in the maze, waiting to be picked up
 *   COLLECTED -> the player picked it up
 *   COMPLETED -> the player handed it in
 */
public enum AssignmentStatus {
    ON_MAP,
    COLLECTED,
    COMPLETED
}
