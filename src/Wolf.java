import java.awt.Color;
import java.util.ArrayList;
import java.util.Comparator;
import java.util.List;
import java.util.Random;

import itumulator.executable.DisplayInformation;
import itumulator.world.Location;
import itumulator.world.World;

/**
 * En ulv (K2-1, K2-2).
 * Den jager, spiser ådsler og følges med sin flok.
 * Den kæmper mod andre flokke og sover ved sin hule (K2-3a).
 */
public class Wolf extends Animal {
    public static final int MAX_ENERGY = 100;
    public static final int MAX_AGE = 300;
    public static final int ADULT_AGE = 40;
    /** Kød pr. bid. */
    public static final int BITE_SIZE = 40;
    /** Skade i kamp mod en anden ulv. */
    public static final int FIGHT_DAMAGE = 25;
    public static final int FIGHT_COST = 5;
    /** Chancen for en unge pr. trin om natten. */
    public static final double REPRODUCTION_CHANCE = 0.1;
    public static final int REPRODUCTION_COST = 30;
    /** Antal ulve, der skal til for at angribe en bjørn (KF2-4). */
    public static final int PACK_NEEDED_VS_BEAR = 3;
    public static final int BEAR_DAMAGE = 20;
    /** Hvor langt ulven kan se. */
    public static final int VISION = 3;
    /** Største afstand til flokken. */
    public static final int PACK_RADIUS = 2;
    private WolfPack pack;
    private boolean resting; // hviler ved hulen om natten (kun til billedet)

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
    protected void behave(World world) {
        if (!world.isOnTile(this)) {
            return;
        }
        IncrementAge();
        if (age % 2 == 1) {
            consumeEnergy(1); // en ulv bruger 1 energi hvert andet trin, så et lille bytte rækker længere
        }
        if (age > MAX_AGE || energy <= 0) {
            die(world);
            return;
        }

        Location here = world.getLocation(this);
        resting = false;
        Wolf enemy = adjacentEnemy(world, here);
        if (enemy != null) {
            fight(world, enemy);
            return;
        }
        Bear bear = adjacentBear(world, here);
        if (bear != null && packmatesNear(world, here) >= PACK_NEEDED_VS_BEAR - 1) {
            bear.hitByWolf(world, BEAR_DAMAGE); // KF2-4: en stor nok flok kan dræbe en bjørn
            return;
        }
        if (world.isNight() && pack != null) {
            nightAtDen(world, here);
            return;
        }

        boolean hungry = energy < maxEnergy();
        List<Animal> adjacent = preyAround(world, here, 1);
        Location center = packCenter(world);
        Carcass carcass = adjacentCarcass(world, here);
        Location food = nearestFood(world, here);

        if (hungry && carcass != null) {
            eatCarcass(world, carcass, BITE_SIZE);
        } else if (hungry && !adjacent.isEmpty()) {
            adjacent.get(r.nextInt(adjacent.size())).die(world); // byttet bliver til et ådsel, som spises senere
        } else if (center != null && distance(here, center) > PACK_RADIUS) {
            stepToward(world, here, center);
        } else if (hungry && food != null) {
            stepToward(world, here, food);
        } else {
            wanderNearPack(world, here, center);
        }
    }

    // ---------------------------------------------------------------- kamp og hule (K2-3a)

    /** En bjørn på et nabofelt, eller null. */
    private Bear adjacentBear(World world, Location here) {
        return world.getSurroundingTiles(here).stream().map(world::getTile)
                .filter(o -> o instanceof Bear).map(o -> (Bear) o).findFirst().orElse(null);
    }

    /** Antal flokfæller i nærheden. */
    private int packmatesNear(World world, Location here) {
        if (pack == null) {
            return 0;
        }
        return (int) pack.getWolves().stream()
                .filter(m -> m != this && world.contains(m) && world.isOnTile(m)
                        && distance(world.getLocation(m), here) <= PACK_RADIUS).count();
    }

    /** En fjendtlig ulv på et nabofelt, eller null. */
    private Wolf adjacentEnemy(World world, Location here) {
        return world.getSurroundingTiles(here).stream().map(world::getTile)
                .filter(o -> o instanceof Wolf w && w.pack != pack)
                .map(o -> (Wolf) o).findFirst().orElse(null);
    }

    /** Angriber en fjende. Fjenden beholder mindst 1 energi. */
    private void fight(World world, Wolf enemy) {
        enemy.consumeEnergy(Math.min(FIGHT_DAMAGE, Math.max(0, enemy.energy - 1)));
        consumeEnergy(Math.min(FIGHT_COST, Math.max(0, energy - 1)));
        if (enemy.energy <= 0) {
            enemy.die(world);
        }
        if (energy <= 0) {
            die(world);
        }
    }

    /** Bygger eller søger hulen om natten. */
    private void nightAtDen(World world, Location here) {
        WolfDen den = pack.getDen();
        if (den == null || !world.contains(den)) {
            buildDen(world, here);
            return;
        }
        Location home = world.getLocation(den);
        if (distance(here, home) > 1) {
            stepToward(world, here, home);
            return;
        }
        resting = true;
        if (canReproduce(world, home) && r.nextDouble() < REPRODUCTION_CHANCE) {
            reproduce(world, home);
        }
    }

    /** Bygger flokkens hule. */
    private void buildDen(World world, Location here) {
        if (world.getNonBlocking(here) instanceof Grass grass) {
            world.delete(grass);
        }
        if (world.containsNonBlocking(here)) {
            wanderNearPack(world, here, packCenter(world));
            return;
        }
        WolfDen den = new WolfDen();
        world.setTile(here, den);
        pack.setDen(den);
    }

    /** Om ulven kan få en unge. */
    private boolean canReproduce(World world, Location home) {
        return age >= ADULT_AGE && energy >= 2 * REPRODUCTION_COST
                && !world.getEmptySurroundingTiles(home).isEmpty()
                && pack.getWolves().stream().anyMatch(m -> m != this && m.age >= ADULT_AGE
                        && world.contains(m) && world.isOnTile(m) && distance(world.getLocation(m), home) <= 1);
    }

    /** Føder en unge i flokken. */
    private void reproduce(World world, Location home) {
        List<Location> free = new ArrayList<>(world.getEmptySurroundingTiles(home));
        Wolf pup = new Wolf(0, r);
        pup.setEnergy(REPRODUCTION_COST);
        pup.joinPack(pack);
        world.setTile(free.get(r.nextInt(free.size())), pup);
        energy -= REPRODUCTION_COST;
    }

    // ---------------------------------------------------------------- flok (K2-2a)

    /** Flokkens midtpunkt, eller null. */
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

    /** Vandrer rundt nær flokken. */
    private void wanderNearPack(World world, Location here, Location center) {
        List<Location> free = new ArrayList<>(world.getEmptySurroundingTiles(here));
        List<Location> near = center == null ? List.of()
                : free.stream().filter(l -> distance(l, center) <= PACK_RADIUS).toList();
        List<Location> choices = near.isEmpty() ? free : near;
        if (!choices.isEmpty()) {
            world.move(this, choices.get(r.nextInt(choices.size())));
        }
    }

    @Override
    public int meatAmount() {
        return age < ADULT_AGE ? 40 : 80;
    }

    private List<Animal> preyAround(World world, Location here, int radius) {
        return world.getSurroundingTiles(here, radius).stream()
                .map(world::getTile).filter(this::isPrey).map(o -> (Animal) o).toList();
    }

    /** Nærmeste føde, eller null. */
    private Location nearestFood(World world, Location here) {
        return world.getSurroundingTiles(here, VISION).stream()
                .filter(l -> world.getTile(l) instanceof Carcass || isPrey(world.getTile(l)))
                .min(Comparator.comparingInt(l -> distance(here, l))).orElse(null);
    }

    /** Alle dyr undtagen ulve og bjørne er bytte. */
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
        String image = age < ADULT_AGE ? "wolf-small" : "wolf";
        return lookIfInfected(new DisplayInformation(Color.darkGray, resting ? image + "-sleeping" : image));
    }
}
