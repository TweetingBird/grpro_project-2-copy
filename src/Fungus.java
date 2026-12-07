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
 * K3-2: En svamp på kortet. Den opstår, når et ådsel med svamp forsvinder, og står på det felt, ådslet lå på.
 *
 * K3-2b: Svampen kan kun overleve, hvis der er ådsler uden svamp i nærheden, den kan sprede sig til. Sporer rækker
 * {@link #SPORE_RADIUS} felter, altså længere end de nærmeste nabofelter. Er der ikke noget at sprede sig til,
 * tæller levetiden ned, og svampen dør. Jo større ådslet var, desto længere er levetiden ({@link #lifetimeFor(int)}).
 *
 * KF3-1a: Når svampen dør, gror der græs på feltet.
 * Svampen er blokerende, så den kan stå på feltet, ådslet efterlod. Dyr kan derfor ikke gå over den.
 */
public class Fungus implements Actor, DynamicDisplayInformationProvider {
    /** Hvor mange felter væk svampens sporer rækker. */
    public static final int SPORE_RADIUS = 3;
    /** Chancen pr. trin for, at sporerne rammer et ådsel uden svamp inden for rækkevidde. */
    public static final double SPREAD_CHANCE = 0.5;
    /** Kortest mulige levetid i trin. */
    public static final int MIN_LIFETIME = 5;
    /** Antal kødenheder i ådslet, der giver ét trins levetid. */
    public static final int MEAT_PER_STEP = 4;

    private final Random r;
    private final int size;
    private int remaining;

    /** @param size størrelsen på det ådsel, svampen kom fra */
    public Fungus(int size) {
        this(size, new Random());
    }

    public Fungus(int size, Random r) {
        this.r = r;
        this.size = size;
        this.remaining = lifetimeFor(size);
    }

    /** Levetiden i trin efter et ådsel af denne størrelse: større ådsel, længere liv. */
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

    /**
     * KF3-1a: Når svampen dør, er jorden ekstra gunstig, så der gror græs på feltet.
     * Ligger der allerede et ikke-blokerende element dér (græs eller hul), får det lov at blive.
     */
    private void die(World world) {
        Location spot = world.getLocation(this);
        world.delete(this);
        if (!world.containsNonBlocking(spot)) {
            world.setTile(spot, new Grass(r));
        }
    }

    /** Ådsler uden svamp inden for sporernes rækkevidde. */
    private List<Carcass> carcassesInRange(World world) {
        List<Carcass> targets = new ArrayList<>();
        for (Location l : world.getSurroundingTiles(world.getLocation(this), SPORE_RADIUS)) {
            if (world.getTile(l) instanceof Carcass carcass && !carcass.hasFungus()) {
                targets.add(carcass);
            }
        }
        return targets;
    }

    /** Antal trin, svampen har tilbage, hvis der ikke er ådsler at sprede sig til. */
    public int getRemaining() {
        return remaining;
    }

    @Override
    public DisplayInformation getInformation() {
        return new DisplayInformation(Color.magenta, size < Carcass.LARGE_MEAT ? "fungi-small" : "fungi");
    }
}
