import java.util.ArrayList;
import java.util.List;
import java.util.Random;

import itumulator.world.Location;
import itumulator.world.World;

/**
 * Cordyceps: en svamp i et levende dyr (KF3-2a).
 * Den tærer på dyret og styrer det (KF3-3b).
 * Når dyret dør, kan den sprede sig (KF3-3a).
 */
public class Cordyceps {
    /** Ekstra energitab pr. trin. */
    public static final int DRAIN = 4;
    /** Sporernes rækkevidde. */
    public static final int SPORE_RADIUS = 3;
    /** Chancen for smitte, når værten dør. */
    public static final double SPREAD_CHANCE = 0.8;

    private int consumed;

    /** Tærer på værten ét trin. */
    public int consume() {
        consumed += DRAIN;
        return DRAIN;
    }

    /** Samlet energi taget fra værten. */
    public int getConsumed() {
        return consumed;
    }

    /** Forsøger at smitte et dyr i nærheden. */
    public static void spreadFrom(World world, Location spot, Random r) {
        if (spot == null) {
            return;
        }
        List<Animal> targets = new ArrayList<>();
        for (Location l : world.getSurroundingTiles(spot, SPORE_RADIUS)) {
            if (world.getTile(l) instanceof Animal animal && !animal.isInfected()) {
                targets.add(animal);
            }
        }
        if (!targets.isEmpty() && r.nextDouble() < SPREAD_CHANCE) {
            targets.get(r.nextInt(targets.size())).infect();
        }
    }
}
