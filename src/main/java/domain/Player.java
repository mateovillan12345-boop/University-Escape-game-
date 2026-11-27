package domain;

import java.util.ArrayList;
import java.util.Collections;
import java.util.List;

import static com.google.common.base.Preconditions.checkArgument;
import static com.google.common.base.Preconditions.checkNotNull;
import static com.google.common.base.Preconditions.checkState;

/**
 * the player has a name, points, a backpack with stored power-ups and a list of power-ups that are
 * currently active
 *
 * Class invariants (plus the ones from Actor):
 *   name != null && !name.isBlank()
 *   backpack != null
 *   points >= 0
 *   activePowers != null && noNulls(activePowers)
 *   allHaveStatus(activePowers, ACTIVE)
 */
public final class Player extends Actor {
    private final String name;
    private final Backpack backpack;
    private final List<PowerUp> activePowers;
    private int points;

    /**
     * Creates a player with full health, 0 points, an empty backpack and no active power-ups
     *
     * Preconditions: name != null && !name.isBlank(), startPosition != null
     * Postconditions: getName().equals(name), getHealth() == MAX_HEALTH, getPoints() == 0,
     *                 getStoredPowers().isEmpty(), getActivePowers().isEmpty()
     */
    public Player(String name, CoordinateXY startPosition) {
        super(startPosition, MAX_HEALTH);
        checkArgument(name != null && !name.isBlank(), "Player name can't be null or empty");
        this.name = name;
        this.backpack = new Backpack();
        this.activePowers = new ArrayList<>();
        this.points = 0;
        assert this.name.equals(name) && getHealth() == MAX_HEALTH && points == 0 : "Player was not built correctly";
        assert backpack.isEmpty() && activePowers.isEmpty() : "New player should have no power-ups";
        checkInvariant();
    }

    // getters

    public String getName() {
        return name;
    }

    public int getPoints() {
        return points;
    }

    //return read-only list of the power-ups stored in the backpack
    public List<PowerUp> getStoredPowers() {
        return backpack.getPowers();
    }

    //return read-only list of the power-ups whose effect is running right now
    public List<PowerUp> getActivePowers() {
        return Collections.unmodifiableList(activePowers);
    }

    public boolean hasStoredPower(PowerType type) {
        return backpack.hasPower(type);
    }

    public int countStoredPowers(PowerType type) {
        return backpack.countPowers(type);
    }

    /**
     * True if a power-up of that type is running (e.g. INVISIBILITY then guards can't catch the player)
     *
     * Precondition: type != null
     */
    public boolean hasActivePower(PowerType type) {
        checkNotNull(type, "Power type can't be null");
        boolean found = false;
        for (PowerUp power : activePowers) {
            found = found || power.getType() == type;
        }
        return found;
    }

    // points

    /**
     * Gives points to the player (e.g. when an assignment set is completed)
     *
     * Precondition: amount >= 1
     * Postcondition: getPoints() == oldPoints + amount
     */
    public void addPoints(int amount) {
        checkInvariant();
        checkArgument(amount >= 1, "Points to add have to be at least 1 (received %s)", amount);
        int oldPoints = points;
        points += amount;
        assert points == oldPoints + amount : "Points were not added";
        checkInvariant();
    }

    // power-ups

    /**
     * The player stepped on a power-up: INSTANT ones are activated right away,
     * COLLECTIBLE ones go to the backpack
     *
     * Preconditions: power != null && power.isOnMap()
     * Postconditions: INSTANT -> power.isActive() && getActivePowers().contains(power)
     *                 COLLECTIBLE -> power.isStored() && hasStoredPower(power.getType())
     */
    public void collectPower(PowerUp power) {
        checkInvariant();
        checkNotNull(power, "Power-up can't be null");
        checkArgument(power.isOnMap(), "Power-up #%s is not on the map", power.getId());

        if (power.getMode() == UseMode.INSTANT) {
            applyPower(power);
        } else {
            storePower(power);
        }

        assert power.isActive() || power.isStored() : "Power-up was not collected";
        checkInvariant();
    }

    /**
     * Puts a collectible power-up from the map into the backpack
     *
     * Preconditions: power != null && power.isOnMap() && power.getMode() == COLLECTIBLE
     * Postconditions: power.isStored() && countStoredPowers(type) == old + 1
     */
    public void storePower(PowerUp power) {
        checkInvariant();
        checkNotNull(power, "Power-up can't be null");
        checkArgument(power.isOnMap(), "Power-up #%s is not on the map", power.getId());
        checkArgument(power.getMode() == UseMode.COLLECTIBLE, "Power-up #%s is instant, it can't be stored", power.getId());
        int oldCount = backpack.countPowers(power.getType());

        power.store();
        backpack.addPower(power);

        assert power.isStored() && backpack.countPowers(power.getType()) == oldCount + 1 : "Power-up was not stored";
        checkInvariant();
    }

    /**
     * Takes a power-up of that type out of the backpack and activates it
     *
     * Preconditions: type != null && hasStoredPower(type)
     * Postconditions: countStoredPowers(type) == old - 1 && hasActivePower(type)
     */
    public void useStoredPower(PowerType type) {
        checkInvariant();
        checkNotNull(type, "Power type can't be null");
        checkArgument(hasStoredPower(type), "There is no %s power-up in the backpack", type);
        int oldCount = backpack.countPowers(type);

        applyPower(backpack.usePower(type));

        assert backpack.countPowers(type) == oldCount - 1 : "Power-up was not taken from the backpack";
        assert hasActivePower(type) : "Power-up was not activated";
        checkInvariant();
    }

    /**
     * Activates a power-up on the player. heal recovers `amount` health immediately,
     * speed and invisibility effects are read by the logic layer with hasActivePower
     *
     * Preconditions: power != null && power.canBeActivated() && !getActivePowers().contains(power)
     * Postconditions: power.isActive() && getActivePowers().contains(power),
     *                 HEAL -> getHealth() == min(MAX_HEALTH, oldHealth + amount)
     */
    public void applyPower(PowerUp power) {
        checkInvariant();
        checkNotNull(power, "Power-up can't be null");
        checkArgument(power.canBeActivated(), "Power-up #%s can't be activated now", power.getId());
        checkArgument(!activePowers.contains(power), "Power-up #%s is already active", power.getId());
        int oldHealth = getHealth();

        power.activate();
        activePowers.add(power);
        if (power.getType() == PowerType.HEAL) {
            heal(power.getAmount());
        }

        assert power.isActive() && activePowers.contains(power) : "Power-up was not applied";
        assert power.getType() != PowerType.HEAL
                || getHealth() == Math.min(MAX_HEALTH, oldHealth + power.getAmount()) : "Heal was not applied";
        checkInvariant();
    }

    /**
     * Called once at the end of every player turn: every active power-up loses one turn
     * and the ones that ran out are removed
     *
     * Postconditions: no expired power-up in getActivePowers(),
     *                 every remaining active power-up has one turn less than before
     */
    public void endTurn() {
        checkInvariant();
        for (PowerUp power : activePowers) {
            power.consumeTurn();
        }
        activePowers.removeIf(PowerUp::isExpired);
        for (PowerUp power : activePowers) {
            assert !power.isExpired() : "Expired power-ups should be removed";
        }
        checkInvariant();
    }

    @Override
    public String toString() {
        return "Player " + name + " at " + getPosition() + ", health " + getHealth() + ", points " + points;
    }

    @Override
    protected void checkInvariant() {
        super.checkInvariant();
        checkState(name != null && !name.isBlank(), "Invariant: player name can't be null or empty");
        checkState(backpack != null, "Invariant: backpack can't be null");
        checkState(points >= 0, "Invariant: points can't be negative");
        checkState(activePowers != null, "Invariant: active power list can't be null");
        for (PowerUp power : activePowers) {
            checkState(power != null, "Invariant: null active power-up");
            checkState(power.isActive(), "Invariant: every power-up in activePowers has to be ACTIVE");
        }
    }
}
