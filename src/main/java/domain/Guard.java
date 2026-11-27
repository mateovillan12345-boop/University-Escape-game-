package domain;

import static com.google.common.base.Preconditions.checkArgument;
import static com.google.common.base.Preconditions.checkNotNull;
import static com.google.common.base.Preconditions.checkState;

/**
 * A guard that walks around the maze and hurts the player when it catches them
 * How guards move and what "caught" means is decided by the logic layer
 *
 * Class invariants (plus the ones from Actor):
 *   id >= 1
 *   damage >= 1 && damage <= 100
 */
public final class Guard extends Actor {
    public static final int MAX_DAMAGE = 100;

    private final int id;
    private final int damage;

    /** Constructor: Position coordinates xy, damage, health
     * Preconditions: id >= 1, position != null, 1 <= damage <= MAX_DAMAGE, 1 <= health <= MAX_HEALTH
     * Postconditions: getters return the arguments
     */
    public Guard(int id, CoordinateXY position, int damage, int health) {
        super(position, health);
        checkArgument(id >= 1, "Guard id has to be at least 1 (received %s)", id);
        checkArgument(damage >= 1 && damage <= MAX_DAMAGE,
                "Guard damage has to be between 1 and %s (received %s)", MAX_DAMAGE, damage);
        this.id = id;
        this.damage = damage;
        assert this.id == id && this.damage == damage : "Guard was not built correctly";
        checkInvariant();
    }

    public int getId() {
        return id;
    }

    public int getDamage() {
        return damage;
    }

    /**
     * Hurts the player with this guard's damage
     *
     * Precondition: target != null
     * Postcondition: target.getHealth() == max(0, oldTargetHealth - damage)
     */
    public void attack(Player target) {
        checkInvariant();
        checkNotNull(target, "Target can't be null");
        int oldHealth = target.getHealth();
        target.takeDamage(damage);
        assert target.getHealth() == Math.max(0, oldHealth - damage) : "Wrong target health after attack";
        checkInvariant();
    }

    /** Starts a builder, handy because a guard has several numeric values that are easy to mix up and for future extra implementations*/
    public static Builder builder() {
        return new Builder();
    }

    /**
     * Builder for Guard. id and position are required, damage and health have defaults
     * The guard constructor still checks every value, so the builder can't create an invalid guard
     */
    public static final class Builder {
        public static final int DEFAULT_DAMAGE = 10;

        private Integer id;           // null until id(...) is called
        private CoordinateXY position;
        private int damage = DEFAULT_DAMAGE;
        private int health = MAX_HEALTH;

        private Builder() {
        }

        public Builder id(int id) {
            this.id = id;
            return this;
        }

        public Builder position(CoordinateXY position) {
            this.position = position;
            return this;
        }

        public Builder damage(int damage) {
            this.damage = damage;
            return this;
        }

        public Builder health(int health) {
            this.health = health;
            return this;
        }

        /**
         * Creates the guard
         *
         * Precondition: id and position were set
         * Postcondition: the guard has the values given to the builder
         */
        public Guard build() {
            checkState(id != null, "The guard id has to be set before building");
            checkState(position != null, "The guard position has to be set before building");
            Guard result = new Guard(id, position, damage, health);
            assert result.getId() == id && result.getPosition().equals(position)
                    && result.getDamage() == damage && result.getHealth() == health : "Guard was not built correctly";
            return result;
        }
    }

    @Override
    public String toString() {
        return "Guard #" + id + " at " + getPosition() + ", damage " + damage + ", health " + getHealth();
    }

    @Override
    protected void checkInvariant() {
        super.checkInvariant();
        checkState(id >= 1, "Invariant: guard id has to be at least 1");
        checkState(damage >= 1 && damage <= MAX_DAMAGE, "Invariant: guard damage has to be between 1 and %s", MAX_DAMAGE);
    }
}
