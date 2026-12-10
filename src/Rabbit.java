
import java.awt.Color;
import java.util.ArrayList;
import java.util.List;
import java.util.Map;
import java.util.Random;

import itumulator.executable.DisplayInformation;
import itumulator.world.Location;
import itumulator.world.World;

/**
 * En kanin (K1-2).
 * Den spiser græs, bliver ældre og får unger (K1-2b til K1-2e).
 * Om natten sover den i sit hul (K1-2f, K1-2g).
 * Den gemmer sig, når en kanin i nærheden dør voldsomt.
 */
public class Rabbit extends Animal {
    public static final int MAX_AGE = 200;
    public static final int ADULT_AGE = 40;
    public static final int MAX_ENERGY = 100;
    /** Maksimal energi for en gammel kanin. */
    public static final int MIN_MAX_ENERGY = 40;
    public static final int ENERGY_PER_GRASS = 30;
    public static final int REPRODUCTION_COST = 25;
    public static final double REPRODUCTION_CHANCE = 0.05;
    public static final double SHARE_BURROW_CHANCE = 0.5;
    /** Trin, hvor kaninen søger hjem om aftenen. */
    public static final int EVENING_LENGTH = 3;
    /** Afstand, hvor en død skræmmer kaniner. */
    public static final int FEAR_RADIUS = 5;

    private Burrow burrow; // null indtil kaninen har et hul
    private boolean inBurrow; // true når kaninen sover i sit hul (fjernet fra kortet)
    private boolean fleeing;
    private int hideStepsRemaining;

    public Rabbit() {
        this(0, new Random());
    }

    public Rabbit(int age, Random r) {
        super(age,r);
    }

    // ---------------------------------------------------------------- act

    @Override
    protected void behave(World world) {
        IncrementAge(); // kalder metoden fra superklassen.
        if (age > MAX_AGE) {
            die(world);
            return;
        }
        if (inBurrow) {
            if (fleeing) {
                if (hideStepsRemaining > 0) {
                    hideStepsRemaining--;
                }
                if (hideStepsRemaining == 0) {
                    wakeUp(world);
                    if (!inBurrow) {
                        fleeing = false;
                    }
                }
            } else if (world.isDay()) {
                wakeUp(world);
            }
            return;
        }

        consumeEnergy(1); //kalder metoden fra superklassen.
        if (energy <= 0) {
            die(world);
            return;
        }

        if (fleeing) {
            goHome(world);
            if (inBurrow) {
                hideStepsRemaining = World.getTotalDayDuration();
            }
        } else if (world.isNight() || isEvening(world)) {
            goHome(world);
        } else {
            doDaytime(world);
        }
    }

    private boolean diesOfOldAge() {
        return age > MAX_AGE;
    }

    private boolean isEvening(World world) {
        return world.isDay() && world.getCurrentTime() >= World.getDayDuration() - EVENING_LENGTH;
    }

    // ---------------------------------------------------------------- dag

    private void doDaytime(World world) {
        Location here = world.getLocation(this);

        // Spis græsset kaninen står på.
        if (energy < maxEnergy() && world.getNonBlocking(here) instanceof Grass grass) {
            world.delete(grass);
            energy = Math.min(maxEnergy(), energy + ENERGY_PER_GRASS);
            return;
        }

        if (canReproduce(world, here) && r.nextDouble() < REPRODUCTION_CHANCE) {
            reproduce(world, here);
            return;
        }

        // Er kaninen sulten, så gå mod nærliggende græs.
        if (energy < maxEnergy()) {
            List<Location> grassTiles = new ArrayList<>();
            for (Location l : world.getEmptySurroundingTiles(here)) {
                if (world.getNonBlocking(l) instanceof Grass) {
                    grassTiles.add(l);
                }
            }
            if (!grassTiles.isEmpty()) {
                world.move(this, grassTiles.get(r.nextInt(grassTiles.size())));
                return;
            }
        }

        wander(world, here);
    }

    private boolean canReproduce(World world, Location here) {
        return age >= ADULT_AGE && energy >= REPRODUCTION_COST + 5
                && !world.getEmptySurroundingTiles(here).isEmpty();
    }

    private void reproduce(World world, Location here) {
        List<Location> free = new ArrayList<>(world.getEmptySurroundingTiles(here));
        Rabbit child = new Rabbit(0, r);
        child.setEnergy(REPRODUCTION_COST); // energien overføres fra forælderen, så den ikke opstår af ingenting
        if (burrow != null) {
            child.joinBurrow(burrow);
        }
        world.setTile(free.get(r.nextInt(free.size())), child);
        energy -= REPRODUCTION_COST;
    }

    /** Flytter til et tilfældigt nabofelt. */
    // ---------------------------------------------------------------- aften/nat

    private void goHome(World world) {
        Location here = world.getLocation(this);

        if (burrow == null) {
            boolean dug = chooseBurrow(world, here);
            if (burrow == null) {
                wander(world, here); // kunne hverken dele eller grave - prøv et andet sted
                return;
            }
            if (dug) {
                return; // gravning er dagens handling; kaninen står nu på hullet
            }
        }

        Location home = world.getLocation(burrow);
        if (here.equals(home)) {
            world.remove(this); // sover: væk fra kortet men stadig i verdenen
            inBurrow = true;
            return;
        }
        stepToward(world, here, home);
    }

    /** Deler eller graver et hul. True, hvis der blev gravet. */
    private boolean chooseBurrow(World world, Location here) {
        Burrow nearest = nearestBurrow(world, here);
        boolean canDig = !world.containsNonBlocking(here);
        if (nearest != null && (fleeing || !canDig || r.nextDouble() < SHARE_BURROW_CHANCE)) {
            joinBurrow(nearest);
            return false;
        }
        if (canDig) {
            digBurrow(world);
            return true;
        }
        return false;
    }

    /** Graver et hul og flytter ind. */
    public void digBurrow(World world) {
        Burrow b = new Burrow();
        world.setTile(world.getLocation(this), b);
        joinBurrow(b);
    }

    /** Flytter kaninen til et hul. */
    public void joinBurrow(Burrow b) {
        if (burrow != null) {
            burrow.removeRabbit(this);
        }
        burrow = b;
        b.addRabbit(this);
    }

    private Burrow nearestBurrow(World world, Location here) {
        Burrow best = null;
        int bestDistance = Integer.MAX_VALUE;
        for (Map.Entry<Object, Location> e : world.getEntities().entrySet()) {
            if (e.getKey() instanceof Burrow b && e.getValue() != null) {
                int d = distance(here, e.getValue());
                if (d < bestDistance) {
                    bestDistance = d;
                    best = b;
                }
            }
        }
        return best;
    }

    /** Kaninen kommer op af hullet. */
    private void wakeUp(World world) {
        Location home = world.getLocation(burrow);
        Location target = null;
        if (world.isTileEmpty(home)) {
            target = home;
        } else {
            List<Location> free = new ArrayList<>(world.getEmptySurroundingTiles(home));
            if (!free.isEmpty()) {
                target = free.get(r.nextInt(free.size()));
            }
        }
        if (target == null) {
            return; // ingen plads - bliv i hullet lidt endnu
        }
        world.setTile(target, this);
        inBurrow = false;
    }

    @Override
    protected void die(World world) {
        // Kun en voldsom død (sult, jagt, svamp) skræmmer andre kaniner, og kun dem i nærheden.
        // En død af alderdom er naturlig, og ellers ville kaninerne gemme sig næsten hele tiden.
        Location here = world.getEntities().get(this);
        if (!diesOfOldAge() && here != null) {
            for (Map.Entry<Object, Location> e : world.getEntities().entrySet()) {
                if (e.getKey() instanceof Rabbit rabbit && rabbit != this && e.getValue() != null
                        && distance(here, e.getValue()) <= FEAR_RADIUS) {
                    rabbit.fleeFromRabbitDeath();
                }
            }
        }
        super.die(world); // sletter kaninen og efterlader et ådsel (bruger hullet, så det ryddes bagefter)
        if (burrow != null) {
            burrow.removeRabbit(this);
            burrow = null;
        }
    }

    @Override
    public int meatAmount() {
        return age < ADULT_AGE ? 40 : 80;
    }

    /** Dør kaninen i hullet, lægges ådslet ved siden af. */
    @Override
    protected Location carcassLocation(World world) {
        if (!inBurrow) {
            return super.carcassLocation(world);
        }
        Location home = world.getLocation(burrow);
        if (world.isTileEmpty(home)) {
            return home;
        }
        return world.getEmptySurroundingTiles(home).stream().findFirst().orElse(null);
    }

    private void fleeFromRabbitDeath() {
        fleeing = true;
        if (inBurrow) {
            hideStepsRemaining = World.getTotalDayDuration();
        }
    }

    // ---------------------------------------------------------------- tilstand

    /** Ældre kaniner har mindre energi (K1-2d). */
    @Override
    public int maxEnergy() {
        return MAX_ENERGY - (MAX_ENERGY - MIN_MAX_ENERGY) * Math.min(age, MAX_AGE) / MAX_AGE;
    }

    public Burrow getBurrow() {
        return burrow;
    }

    public boolean isInBurrow() {
        return inBurrow;
    }

    @Override
    public DisplayInformation getInformation() {
        return lookIfInfected(new DisplayInformation(Color.gray, age >= ADULT_AGE ? "rabbit-large" : "rabbit-small"));
    }
}
