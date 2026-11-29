import java.awt.Color;
import java.util.ArrayList;
import java.util.List;
import java.util.Random;

import itumulator.executable.DisplayInformation;
import itumulator.world.Location;
import itumulator.world.World;

/**
 * K2-1: Ulv. En ulv er blokerende (den fylder et helt felt) og placeres på kortet ud fra input-filen (K2-1a).
 * Fælles dyreadfærd (alder, energi, bevægelse, død) arves fra {@link Animal}.
 *
 * K2-1b: En ulv dør af alderdom efter MAX_AGE trin, eller når energien er opbrugt (1 energi pr. trin).
 * Når den dør, slettes den fra verdenen.
 *
 * K2-1c: En sulten ulv jager andre dyr. Står et byttedyr på et nabofelt, dræber og spiser ulven det
 * og får energi. Ellers går den mod det nærmeste byttedyr inden for {@link #VISION} felter.
 * Hvilke dyr der er bytte, bestemmes af {@link #isPrey(Object)}: ikke andre ulve (de kæmper i stedet, K2-3a)
 * og ikke bjørne (en enkelt ulv kan ikke dræbe en bjørn, jf. KF2-4).
 *
 * Flok (K2-2a) og hule (K2-3a) tilføjes senere. Uden bytte i nærheden vandrer ulven rundt.
 */
public class Wolf extends Animal {
    public static final int MAX_ENERGY = 100; // Er 100 energy nok?
    /** Alder i simulationstrin, hvor ulven dør af alderdom. */
    public static final int MAX_AGE = 300;
    /** Energi ulven får ved at spise et byttedyr. */
    public static final int ENERGY_PER_PREY = 40;
    /** Hvor mange felter væk ulven kan se bytte. */
    public static final int VISION = 3;
    private WolfPack pack;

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

        Location here = world.getLocation(this);
        if (energy < maxEnergy() && hunt(world, here)) {
            return;
        }

        wander(world, here);
    }

    /**
     * K2-1c: Spiser et byttedyr på et nabofelt, eller tager ét skridt mod det nærmeste bytte inden for synsvidden.
     *
     * @return true hvis ulven brugte sin handling på jagten (spiste eller flyttede sig mod bytte)
     */
    private boolean hunt(World world, Location here) {
        List<Animal> adjacent = preyAround(world, here, 1);
        if (!adjacent.isEmpty()) {
            eat(world, adjacent.get(r.nextInt(adjacent.size())));
            return true;
        }

        Location target = nearestPrey(world, here);
        if (target == null) {
            return false;
        }
        stepToward(world, here, target);
        return true;
    }

    /** Dræber og spiser byttet, og rykker ind på dets felt, hvis det er ledigt. */
    private void eat(World world, Animal victim) {
        Location victimLocation = world.getLocation(victim);
        victim.die(world); // die (ikke world.delete), så fx en kanin også fjernes fra sit hul
        energy = Math.min(maxEnergy(), energy + ENERGY_PER_PREY);

        if (world.isTileEmpty(victimLocation)) {
            world.move(this, victimLocation);
        }
    }

    /** Alle byttedyr inden for radius felter. */
    private List<Animal> preyAround(World world, Location here, int radius) {
        List<Animal> prey = new ArrayList<>();
        for (Location location : world.getSurroundingTiles(here, radius)) {
            if (isPrey(world.getTile(location))) {
                prey.add((Animal) world.getTile(location));
            }
        }
        return prey;
    }

    /** Placeringen af det nærmeste byttedyr inden for {@link #VISION}, eller null. */
    private Location nearestPrey(World world, Location here) {
        Location best = null;
        int bestDistance = Integer.MAX_VALUE;
        for (Animal prey : preyAround(world, here, VISION)) {
            Location l = world.getLocation(prey);
            int d = distance(here, l);
            if (d < bestDistance) {
                bestDistance = d;
                best = l;
            }
        }
        return best;
    }

    /**
     * Om et objekt er et dyr, ulven jager. Alle dyr undtagen ulve og bjørne.
     * Nye dyrearter bliver automatisk bytte, når de arver fra {@link Animal}.
     */
    public boolean isPrey(Object o) {
        return o instanceof Animal && !(o instanceof Wolf) && !(o instanceof Bear);
    }

    public void joinPack(WolfPack newPack) {
        if (pack == newPack) {
            return;
        }
        
        if (pack != null) {
            pack.removeWolf(this);
        }
        pack = newPack;

        if (pack != null) {
            pack.addWolf(this);
        }
    }

    public WolfPack getPack() {
        return pack;
    }

    @Override
    protected void die(World world) {
        if (pack != null) {
            pack.removeWolf(this);
            pack = null;
        }

        super.die(world);
    }

    @Override
    public DisplayInformation getInformation() {
        return new DisplayInformation(Color.darkGray, "wolf");
    }
}