
import java.util.ArrayList;
import java.util.List;
import java.util.Random;

import itumulator.simulator.Actor;
import itumulator.world.Location;
import itumulator.world.NonBlocking;
import itumulator.world.World;

/**
 * K1-1: Græs. Græs er NonBlocking, så dyr kan stå på det uden at græsset påvirkes (K1-1c).
 * Græs spreder sig (K1-1b) til et tilfældigt nabofelt, som ikke allerede har et ikke-blokerende
 * element (græs eller kaninhul) - et felt kan nemlig kun rumme ét NonBlocking objekt.
 */
public class Grass implements Actor, NonBlocking {
    /** Sandsynligheden for at græsset forsøger at sprede sig i et simulationstrin. */
    public static final double SPREAD_CHANCE = 0.05;

    private final Random r;

    public Grass() {
        this(new Random());
    }

    /** Konstruktør med eget Random-objekt, så tests kan styre tilfældigheden. */
    public Grass(Random r) {
        this.r = r;
    }

    @Override
    public void act(World world) {
        if (!world.isOnTile(this)) {
            return;
        }
        if (r.nextDouble() < SPREAD_CHANCE) {
            spread(world);
        }
    }

    /** Planter nyt græs på et tilfældigt nabofelt uden ikke-blokerende element, hvis der er et. */
    void spread(World world) {
        List<Location> candidates = new ArrayList<>();
        for (Location l : world.getSurroundingTiles(world.getLocation(this))) {
            if (!world.containsNonBlocking(l)) {
                candidates.add(l);
            }
        }
        if (candidates.isEmpty()) {
            return;
        }
        world.setTile(candidates.get(r.nextInt(candidates.size())), new Grass(r));
    }
}
