import java.util.ArrayList;
import java.util.List;
import java.util.Random;

import itumulator.world.Location;
import itumulator.world.World;

/**
 * KF3-2a: Cordyceps, en svamp der lever i et levende dyr. Den er ikke en Actor og står ikke på kortet:
 * dyret kalder den hvert trin ({@link #consume()}), og indtil videre styrer den dyret (KF3-3b, se {@link Animal}).
 *
 * Svampen tærer langsomt på dyret ({@link #DRAIN} energi pr. trin), og når dyret er tæret op, dør det uden at efterlade
 * et ådsel. Svampen dør samtidig, men forsøger først at sprede sig til et levende dyr i nærheden (KF3-3a),
 * og kun på dette tidspunkt. Sporerne rækker {@link #SPORE_RADIUS} felter, altså længere end nabofelterne.
 */
public class Cordyceps {
    /** Hvor meget energi svampen tærer på dyret pr. trin, ud over dyrets eget forbrug. */
    public static final int DRAIN = 4;
    /** Hvor mange felter væk sporerne rækker. */
    public static final int SPORE_RADIUS = 3;
    /** Chancen for, at sporerne rammer et levende dyr, når værten dør. */
    public static final double SPREAD_CHANCE = 0.8;

    private int consumed;

    /** Svampen tærer på værten ét trin. */
    public int consume() {
        consumed += DRAIN;
        return DRAIN;
    }

    /** Den samlede energi, svampen har tæret på værten. */
    public int getConsumed() {
        return consumed;
    }

    /**
     * Forsøger at smitte ét levende dyr uden svamp inden for rækkevidde af stedet, hvor værten døde.
     * Har svampen ikke et sted (værten stod ikke på kortet) eller ikke noget at ramme, dør den.
     */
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
