package domain;

import java.util.ArrayList;
import java.util.Collections;
import java.util.List;

import static com.google.common.base.Preconditions.checkArgument;
import static com.google.common.base.Preconditions.checkNotNull;
import static com.google.common.base.Preconditions.checkState;

/**
 * This is the player's backpack and holds the collectible power-ups the player picked up and has not used yet
 * Several power-ups of the same type are allowed
 *
 * Class invariants:
 *   powers != null && noNulls(powers)
 *   allHaveStatus(powers, STORED)
 */
public final class Backpack {
    private final List<PowerUp> powers;

    /**
     * Creates an empty backpack
     *
     * Postcondition: isEmpty()
     */
    public Backpack() {
        powers = new ArrayList<>();
        assert powers.isEmpty() : "New backpack should be empty";
        checkInvariant();
    }

    /**
     * Puts a stored power-up in the backpack
     *
     * Preconditions: power != null && power.isStored() && !contains(power)
     * Postconditions: size() == oldSize + 1 && hasPower(power.getType())
     */
    public void addPower(PowerUp power) {
        checkInvariant();
        checkNotNull(power, "Power-up can't be null");
        checkArgument(power.isStored(), "Only stored power-ups go in the backpack (status was %s)", power.getStatus());
        checkArgument(!powers.contains(power), "Power-up #%s is already in the backpack", power.getId());
        int oldSize = powers.size();
        powers.add(power);
        assert powers.size() == oldSize + 1 : "Power-up was not added";
        assert hasPower(power.getType()) : "Power-up is not in the backpack";
        checkInvariant();
    }

    /**
     * True if there is at least one power-up of that type
     *
     * Precondition: type != null
     */
    public boolean hasPower(PowerType type) {
        return countPowers(type) > 0;
    }

    /**
     * How many power-ups of that type are in the backpack
     *
     * Precondition: type != null
     * Postcondition: 0 <= result <= size()
     */
    public int countPowers(PowerType type) {
        checkNotNull(type, "Power type can't be null");
        int result = 0;
        for (PowerUp power : powers) {
            if (power.getType() == type) {
                result++;
            }
        }
        assert result >= 0 && result <= powers.size() : "Wrong count of power-ups";
        return result;
    }

    /**
     * Takes out the first power-up of that type so the player can activate it
     *
     * Preconditions: type != null && hasPower(type)
     * Postconditions: result != null && result.getType() == type && result.isStored()
     *                 && size() == oldSize - 1
     */
    public PowerUp usePower(PowerType type) {
        checkInvariant();
        checkNotNull(type, "Power type can't be null");
        checkArgument(hasPower(type), "There is no %s power-up in the backpack", type);
        int oldSize = powers.size();

        PowerUp used = null;
        for (int i = 0; i < powers.size() && used == null; i++) {
            if (powers.get(i).getType() == type) {
                used = powers.remove(i);
            }
        }

        assert used != null && used.getType() == type && used.isStored() : "Wrong power-up was taken";
        assert powers.size() == oldSize - 1 : "Power-up was not removed";
        checkInvariant();
        return used;
    }

    /** @return number of power-ups in the backpack */
    public int size() {
        return powers.size();
    }

    public boolean isEmpty() {
        return powers.isEmpty();
    }

    //return inmutable view of the power-ups (to display them in the UI)
    public List<PowerUp> getPowers() {
        return Collections.unmodifiableList(powers);
    }

    @Override
    public String toString() {
        if (powers.isEmpty()) {
            return "Backpack is empty";
        }
        return "Backpack: " + powers;
    }

    private void checkInvariant() {
        checkState(powers != null, "Invariant: power list can't be null");
        for (PowerUp power : powers) {
            checkState(power != null, "Invariant: backpack has a null power-up");
            checkState(power.isStored(), "Invariant: every power-up in the backpack has to be STORED");
        }
    }
}
