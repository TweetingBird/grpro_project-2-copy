import java.awt.Color;
import java.util.ArrayList;
import java.util.Comparator;
import java.util.List;
import java.util.Random;

import itumulator.executable.DisplayInformation;
import itumulator.world.Location;
import itumulator.world.World;

/**
 * Ulv (K2-1, K2-2). Placeres ud fra input-filen og dør af alderdom eller sult.
 * Hvert trin: spis bytte på et nabofelt; ellers gå mod flokken, hvis den er mere end {@link #PACK_RADIUS} væk;
 * ellers gå mod bytte inden for {@link #VISION}; ellers vandr rundt nær flokken.
 * Ulve fra samme linje i input-filen er i samme {@link WolfPack}.
 */
public class Wolf extends Animal {
    public static final int MAX_ENERGY = 100;
    public static final int MAX_AGE = 300;
    public static final int ENERGY_PER_PREY = 40;
    /** Hvor mange felter væk ulven kan se bytte. */
    public static final int VISION = 3;
    /** Hvor langt en ulv må være fra flokkens midtpunkt, før den søger tilbage. */
    public static final int PACK_RADIUS = 2;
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
        consumeEnergy(1);
        if (age > MAX_AGE || energy <= 0) {
            die(world);
            return;
        }

        Location here = world.getLocation(this);
        boolean hungry = energy < maxEnergy();
        List<Animal> adjacent = preyAround(world, here, 1);
        Location center = packCenter(world);
        Location prey = nearestPrey(world, here);

        if (hungry && !adjacent.isEmpty()) {
            eat(world, adjacent.get(r.nextInt(adjacent.size())));
        } else if (center != null && distance(here, center) > PACK_RADIUS) {
            stepToward(world, here, center);
        } else if (hungry && prey != null) {
            stepToward(world, here, prey);
        } else {
            wanderNearPack(world, here, center);
        }
    }

    /** Gennemsnitlig placering af de andre flokmedlemmer på kortet, eller null. */
    Location packCenter(World world) {
        if (pack == null) {
            return null;
        }
        List<Location> mates = pack.getWolves().stream()
                .filter(m -> m != this && world.contains(m) && world.isOnTile(m))
                .map(world::getLocation).toList();
        if (mates.isEmpty()) {
            return null;
        }
        int x = Math.round((float) mates.stream().mapToInt(Location::getX).sum() / mates.size());
        int y = Math.round((float) mates.stream().mapToInt(Location::getY).sum() / mates.size());
        return new Location(x, y);
    }

    /** Vandrer til et ledigt nabofelt, helst et der er højst {@link #PACK_RADIUS} fra flokken. */
    private void wanderNearPack(World world, Location here, Location center) {
        List<Location> free = new ArrayList<>(world.getEmptySurroundingTiles(here));
        List<Location> near = center == null ? List.of()
                : free.stream().filter(l -> distance(l, center) <= PACK_RADIUS).toList();
        List<Location> choices = near.isEmpty() ? free : near;
        if (!choices.isEmpty()) {
            world.move(this, choices.get(r.nextInt(choices.size())));
        }
    }

    /** Dræber byttet (via die, så fx en kanin også fjernes fra sit hul) og rykker ind på dets felt. */
    private void eat(World world, Animal victim) {
        Location l = world.getLocation(victim);
        victim.die(world);
        energy = Math.min(maxEnergy(), energy + ENERGY_PER_PREY);
        if (world.isTileEmpty(l)) {
            world.move(this, l);
        }
    }

    private List<Animal> preyAround(World world, Location here, int radius) {
        return world.getSurroundingTiles(here, radius).stream()
                .map(world::getTile).filter(this::isPrey).map(o -> (Animal) o).toList();
    }

    private Location nearestPrey(World world, Location here) {
        return preyAround(world, here, VISION).stream().map(world::getLocation)
                .min(Comparator.comparingInt(l -> distance(here, l))).orElse(null);
    }

    /** Alle dyr er bytte undtagen ulve (de kæmper, K2-3a) og bjørne (kræver en hel flok, KF2-4). */
    public boolean isPrey(Object o) {
        return o instanceof Animal && !(o instanceof Wolf) && !(o instanceof Bear);
    }

    public void joinPack(WolfPack newPack) {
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
        joinPack(null);
        super.die(world);
    }

    @Override
    public DisplayInformation getInformation() {
        return new DisplayInformation(Color.darkGray, "wolf");
    }
}
