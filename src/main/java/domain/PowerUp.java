package domain;

import static com.google.common.base.Preconditions.checkArgument;
import static com.google.common.base.Preconditions.checkNotNull;
import static com.google.common.base.Preconditions.checkState;

/**
 * A power-up item. It starts ON_MAP (with a position), then it is either stored in the backpack
 * (COLLECTIBLE) or activated right away (INSTANT). While ACTIVE it lasts `duration` turns
 *
 *   amount   -> strength of the effect (e.g. health recovered by HEAL, extra moves for SPEED)
 *   duration -> number of turns the effect lasts once it is ACTIVE (goes down every turn)
 *
 * Class invariants:
 *   id >= 1
 *   type != null && mode != null && status != null
 *   amount >= 1
 *   duration >= 0
 *   status == ACTIVE || duration >= 1          (only an active power-up can run out of turns)
 *   (status == ON_MAP) == (position != null)   (only power-ups lying on the map have a position)
 *   mode != INSTANT || status != STORED        (instant power-ups never go into the backpack)
 */
public final class PowerUp {
    private final int id;
    private final PowerType type;
    private final UseMode mode;
    private final int amount;
    private CoordinateXY position;
    private PowerStatus status;
    private int duration;

    /**
     * Creates a power-up lying on the map
     *
     * Preconditions: id >= 1, position != null, type != null, mode != null, amount >= 1, duration >= 1
     * Postconditions: getStatus() == ON_MAP, getPosition().equals(position), the rest of getters return the arguments
     */
    public PowerUp(int id, CoordinateXY position, PowerType type, UseMode mode, int amount, int duration) {
        checkArgument(id >= 1, "Power-up id has to be at least 1 (received %s)", id);
        checkNotNull(position, "Position can't be null");
        checkNotNull(type, "Power type can't be null");
        checkNotNull(mode, "Use mode can't be null");
        checkArgument(amount >= 1, "Amount has to be at least 1 (received %s)", amount);
        checkArgument(duration >= 1, "Duration has to be at least 1 turn (received %s)", duration);

        this.id = id;
        this.position = position;
        this.type = type;
        this.mode = mode;
        this.amount = amount;
        this.duration = duration;
        this.status = PowerStatus.ON_MAP;

        assert this.id == id && this.position.equals(position) && this.type == type && this.mode == mode
                && this.amount == amount && this.duration == duration : "Power-up was not built correctly";
        assert isOnMap() : "New power-up should be on the map";
        checkInvariant();
    }

    // getters

    public int getId() {
        return id;
    }

    //return the position on the map, or null if the power-up was already picked up
    public CoordinateXY getPosition() {
        return position;
    }

    public PowerType getType() {
        return type;
    }

    public UseMode getMode() {
        return mode;
    }

    public PowerStatus getStatus() {
        return status;
    }

    public int getAmount() {
        return amount;
    }


    public int getDuration() {
        return duration;
    }

    public boolean isOnMap() {
        return status == PowerStatus.ON_MAP;
    }

    public boolean isStored() {
        return status == PowerStatus.STORED;
    }

    public boolean isActive() {
        return status == PowerStatus.ACTIVE;
    }

    //return true if it is an active power-up with no turns left (it should be removed from the player)
    public boolean isExpired() {
        return isActive() && duration == 0;
    }

    /**
     * True if activate() can be called right now:
     * an INSTANT power-up on the map, or any power-up stored in the backpack
     */
    public boolean canBeActivated() {
        return (isOnMap() && mode == UseMode.INSTANT) || isStored();
    }

    //  state changes

    /**
     * Picks the power-up from the map and puts it in "stored" state (it is no longer on the map)
     *
     * Preconditions: mode == COLLECTIBLE && status == ON_MAP
     * Postconditions: status == STORED && getPosition() == null
     */
    public void store() {
        checkInvariant();
        checkState(mode == UseMode.COLLECTIBLE, "Power-up #%s is instant, it can't be stored", id);
        checkState(isOnMap(), "Power-up #%s is not on the map, it can't be stored", id);
        status = PowerStatus.STORED;
        position = null;
        assert isStored() && position == null : "Power-up was not stored";
        checkInvariant();
    }

    /**
     * Starts the effect of the power-up. From now on it lasts getDuration() turns
     *
     * Precondition: canBeActivated()
     * Postconditions: status == ACTIVE && getPosition() == null && duration unchanged
     */
    public void activate() {
        checkInvariant();
        checkState(canBeActivated(),
                "Power-up #%s can't be activated (status %s, mode %s)", id, status, mode);
        int oldDuration = duration;
        status = PowerStatus.ACTIVE;
        position = null;
        assert isActive() && position == null && duration == oldDuration : "Power-up was not activated";
        checkInvariant();
    }

    /**
     * One turn has passed while the power-up is active, it loses one turn of duration
     *
     * Preconditions: isActive() && !isExpired()
     * Postcondition: getDuration() == oldDuration - 1
     */
    public void consumeTurn() {
        checkInvariant();
        checkState(isActive(), "Power-up #%s is not active", id);
        checkState(!isExpired(), "Power-up #%s already expired", id);
        int oldDuration = duration;
        duration--;
        assert duration == oldDuration - 1 : "Duration was not reduced";
        checkInvariant();
    }

    /** Starts a builder: a power-up has six values, so naming each one makes the code easier to read */
    public static Builder builder() {
        return new Builder();
    }

    /**
     * Builder for PowerUp. id, position, type and mode are required; amount and duration
     * default to 1. The constructor checks every value again
     */
    public static final class Builder {
        private Integer id;           // null until id(...) is called
        private CoordinateXY position;
        private PowerType type;
        private UseMode mode;
        private int amount = 1;
        private int duration = 1;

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

        public Builder type(PowerType type) {
            this.type = type;
            return this;
        }

        public Builder mode(UseMode mode) {
            this.mode = mode;
            return this;
        }

        public Builder amount(int amount) {
            this.amount = amount;
            return this;
        }

        public Builder duration(int duration) {
            this.duration = duration;
            return this;
        }

        /**
         * Creates the power-up lying on the map
         *
         * Precondition: id, position, type and mode were set
         * Postcondition: result.isOnMap() and it has the values given to the builder
         */
        public PowerUp build() {
            checkState(id != null, "The power-up id has to be set before building");
            checkState(position != null, "The power-up position has to be set before building");
            checkState(type != null, "The power-up type has to be set before building");
            checkState(mode != null, "The power-up use mode has to be set before building");
            PowerUp result = new PowerUp(id, position, type, mode, amount, duration);
            assert result.isOnMap() && result.getId() == id && result.getType() == type
                    && result.getMode() == mode : "Power-up was not built correctly";
            return result;
        }
    }

    @Override
    public String toString() {
        String where = isOnMap() ? " at " + position : "";
        return "Power-up #" + id + " " + type + " (" + mode + ", " + status + ")" + where
                + " amount " + amount + ", " + duration + " turn(s)";
    }

    private void checkInvariant() {
        checkState(id >= 1, "Invariant: id has to be at least 1");
        checkState(type != null && mode != null && status != null, "Invariant: type, mode and status can't be null");
        checkState(amount >= 1, "Invariant: amount has to be at least 1");
        checkState(duration >= 0, "Invariant: duration can't be negative");
        checkState(status == PowerStatus.ACTIVE || duration >= 1, "Invariant: only active power-ups can have 0 turns left");
        checkState((status == PowerStatus.ON_MAP) == (position != null), "Invariant: only power-ups on the map have a position");
        checkState(mode != UseMode.INSTANT || status != PowerStatus.STORED, "Invariant: instant power-ups can't be stored");
    }
}
