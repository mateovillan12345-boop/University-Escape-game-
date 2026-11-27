package domain;

import static com.google.common.base.Preconditions.checkArgument;
import static com.google.common.base.Preconditions.checkNotNull;
import static com.google.common.base.Preconditions.checkState;

/**
 * Parent class of player and guard they share behaviour like (moving, taking damage, healing)
 * @MAX_HEALTH represents the maximum health every actor can have
 * @position is the current coordinates XY of any actor
 * @health is the current health
 * Subclasses override checkInvariant() and must call super.checkInvariant() first
 *
 * Class invariants:
 *   position != null
 *   health >= 0 && health <= MAX_HEALTH
 */
public abstract class Actor {
    public static final int MAX_HEALTH = 100;

    private CoordinateXY position;
    private int health;

    /**Constructor
     *
     * Preconditions: position != null, 1 <= health <= MAX_HEALTH
     * Postconditions: getPosition().equals(position) && getHealth() == health
     */
    protected Actor(CoordinateXY position, int health) {
        checkNotNull(position, "Position can't be null");
        checkArgument(health >= 1 && health <= MAX_HEALTH,
                "Health has to be between 1 and %s (received %s)", MAX_HEALTH, health);
        this.position = position;
        this.health = health;
        assert this.position.equals(position) && this.health == health : "Actor was not built correctly";
        checkActorInvariant();
    }

    //getters
    public CoordinateXY getPosition() {
        return position;
    }

    public int getHealth() {
        return health;
    }

    //return true when health reached 0
    public boolean isDefeated() {
        return health == 0;
    }

    /**
     * Places the actor in a new cell. Walls and borders are checked by GameStatus
     * this method only changes the position
     *
     * Precondition: newPosition != null
     * Postcondition: getPosition().equals(newPosition)
     */
    public void moveTo(CoordinateXY newPosition) {
        checkInvariant();
        checkNotNull(newPosition, "New position can't be null");
        position = newPosition;
        assert position.equals(newPosition) : "Actor did not move";
        checkInvariant();
    }

    /**
     * Reduces health by amount never below 0
     * Precondition: amount >= 0
     * Postcondition: getHealth() == max(0, oldHealth - amount)
     */
    public void takeDamage(int amount) {
        checkInvariant();
        checkArgument(amount >= 0, "Damage can't be negative (received %s)", amount);
        int oldHealth = health;
        health = Math.max(0, health - amount);
        assert health == Math.max(0, oldHealth - amount) : "Wrong health after damage";
        checkInvariant();
    }

    /**
     * Increases health by amount but never above MAX_HEALTH
     * Precondition: amount >= 0
     * Postcondition: getHealth() == min(MAX_HEALTH, oldHealth + amount)
     */
    public void heal(int amount) {
        checkInvariant();
        checkArgument(amount >= 0, "Heal amount can't be negative (received %s)", amount);
        int oldHealth = health;
        health = Math.min(MAX_HEALTH, health + amount);
        assert health == Math.min(MAX_HEALTH, oldHealth + amount) : "Wrong health after healing";
        checkInvariant();
    }

    /**
     * Class invariant of the actor. Subclasses override it to add their own rules
     * and must call super.checkInvariant()
     */
    protected void checkInvariant() {
        checkActorInvariant();
    }

    private void checkActorInvariant() {
        checkState(position != null, "Invariant: position can't be null");
        checkState(health >= 0 && health <= MAX_HEALTH, "Invariant: health has to be between 0 and %s", MAX_HEALTH);
    }
}
