import java.awt.Color;
import java.util.ArrayList;
import java.util.List;
import java.util.Random;

import itumulator.executable.DisplayInformation;
import itumulator.executable.DynamicDisplayInformationProvider;
import itumulator.simulator.Actor;
import itumulator.world.Location;
import itumulator.world.World;

/**
 * En svamp fra et ådsel (K3-2).
 * Den spreder sig til andre ådsler, ellers dør den (K3-2b).
 * Hvor den dør, gror der græs (KF3-1a).
 */
public class Fungus implements Actor, DynamicDisplayInformationProvider {
    /** Sporernes rækkevidde. */
    public static final int SPORE_RADIUS = 3;
    /** Chancen for spredning pr. trin. */
    public static final double SPREAD_CHANCE = 0.5;
    /** Korteste levetid. */
    public static final int MIN_LIFETIME = 5;
    /** Kød pr. trins levetid. */
    public static final int MEAT_PER_STEP = 4;

    private final Random r;
    private final int size;
    private int remaining;

    /** @param size ådslets størrelse */
    public Fungus(int size) {
        this(size, new Random());
    }

    public Fungus(int size, Random r) {
        this.r = r;
        this.size = size;
        this.remaining = lifetimeFor(size);
    }

    /** Større ådsel giver længere levetid. */
    public static int lifetimeFor(int carcassSize) {
        return Math.max(MIN_LIFETIME, carcassSize / MEAT_PER_STEP);
    }

    @Override
    public void act(World world) {
        if (!world.isOnTile(this)) {
            return;
        }
        List<Carcass> targets = carcassesInRange(world);
        if (targets.isEmpty()) {
            remaining--;
            if (remaining <= 0) {
                die(world);
            }
        } else if (r.nextDouble() < SPREAD_CHANCE) {
            targets.get(r.nextInt(targets.size())).infect();
        }
    }

    /** Svampen dør, og der gror græs (KF3-1a). */
    private void die(World world) {
        Location spot = world.getLocation(this);
        world.delete(this);
        if (!world.containsNonBlocking(spot)) {
            world.setTile(spot, new Grass(r));
        }
    }

    /** Ådsler uden svamp inden for rækkevidde. */
    private List<Carcass> carcassesInRange(World world) {
        List<Carcass> targets = new ArrayList<>();
        for (Location l : world.getSurroundingTiles(world.getLocation(this), SPORE_RADIUS)) {
            if (world.getTile(l) instanceof Carcass carcass && !carcass.hasFungus()) {
                targets.add(carcass);
            }
        }
        return targets;
    }

    /** Resterende levetid. */
    public int getRemaining() {
        return remaining;
    }

    @Override
    public DisplayInformation getInformation() {
        return new DisplayInformation(Color.magenta, size < Carcass.LARGE_MEAT ? "fungi-small" : "fungi");
    }
}
