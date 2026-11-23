import java.awt.Color;
import java.util.Random;

import itumulator.executable.DisplayInformation;
import itumulator.world.World;

/**
 * K2-1: Ulv. En ulv er blokerende (den fylder et helt felt) og placeres på kortet ud fra input-filen (K2-1a).
 * Fælles dyreadfærd (alder, energi, bevægelse, død) arves fra {@link Animal}.
 *
 * K2-1b: En ulv dør af alderdom efter MAX_AGE trin, eller når energien er opbrugt (1 energi pr. trin).
 * Når den dør, slettes den fra verdenen.
 *
 * Jagt (K2-1c), flok (K2-2a) og hule (K2-3a) tilføjes senere. Indtil da vandrer ulven rundt.
 */
public class Wolf extends Animal {
    public static final int MAX_ENERGY = 100; // Er 100 energy nok?
    /** Alder i simulationstrin, hvor ulven dør af alderdom. */
    public static final int MAX_AGE = 300;

    public Wolf() {
        this(0, new Random());
    }

    public Wolf(int age, Random r) {
        super(age, r);
    }

    @Override
    public int maxEnergy() {
        return MAX_ENERGY;
    }

    @Override
    public void act(World world) {
        if (!world.isOnTile(this)) {
            return;
        }
        IncrementAge();
        if (age > MAX_AGE) {
            die(world);
            return;
        }
        consumeEnergy(1);
        if (energy <= 0) {
            die(world);
            return;
        }
        wander(world, world.getLocation(this));
    }

    @Override
    public DisplayInformation getInformation() {
        return new DisplayInformation(Color.darkGray, "wolf");
    }
}
