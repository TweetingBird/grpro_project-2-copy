
import java.util.ArrayList;
import java.util.List;
import java.util.Random;

import itumulator.simulator.Actor;
import itumulator.world.Location;
import itumulator.world.NonBlocking;
import itumulator.world.World;

/** Græs (K1-1). Dyr kan stå på det (K1-1c), og det spreder sig (K1-1b). */
public class Grass implements Actor, NonBlocking {
    /** Chancen for spredning pr. trin. */
    public static final double SPREAD_CHANCE = 0.05;

    private final Random r;

    public Grass() {
        this(new Random());
    }

    /** Bruges af tests til at styre tilfældigheden. */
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

    /** Planter græs på et nabofelt. */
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
