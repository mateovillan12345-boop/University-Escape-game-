package domain;

/**
 * How a power-up is used when the player picks it up
 *   INSTANT: activated right away when the player steps on it
 *   COLLECTIBLE: stored in the backpack, the player decides when to use it
 */
public enum UseMode {
    INSTANT,
    COLLECTIBLE
}
