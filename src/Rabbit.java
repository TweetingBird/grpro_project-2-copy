
import java.awt.Color;
import java.util.ArrayList;
import java.util.List;
import java.util.Map;
import java.util.Random;

import itumulator.executable.DisplayInformation;
import itumulator.executable.DynamicDisplayInformationProvider;
import itumulator.simulator.Actor;
import itumulator.world.Location;
import itumulator.world.World;

/**
 * K1-2: Kanin.
 *
 * Designvalg (tolkning af kravene):
 * - Alder måles i simulationstrin. En kanin dør af alderdom efter MAX_AGE trin (K1-2b).
 * - K1-2d: Alderen bestemmer energien: jo ældre, jo lavere maksimal energi (maxEnergy()).
 * - K1-2c: En kanin bruger 1 energi pr. trin den er vågen, og dør ved 0 energi. Den spiser det græs,
 *   den står PÅ (græs er NonBlocking), og går mod nærliggende græs, når den er sulten.
 * - K1-2e: Voksne kaniner med nok energi og et frit nabofelt kan få unger (koster energi).
 *   Ungen får den energi, forælderen bruger (så energi ikke opstår af ingenting), og arver forælderens hul.
 * - K1-2f: Om aftenen (de sidste EVENING_LENGTH dagtrin) skal en kanin uden hul enten dele det
 *   nærmeste eksisterende hul (SHARE_BURROW_CHANCE) eller grave et nyt på sit eget felt. Der kan kun
 *   graves på et felt uden græs/hul, da et felt kun rummer ét NonBlocking objekt.
 * - K1-2g: Om aftenen og natten går kaninen mod sit hul. Når den står på hullet, fjernes den fra
 *   kortet (remove, ikke delete), så den sover usynligt. Næste morgen dukker den op ved hullet.
 * - Kun én handling pr. act-kald, så bevægelserne kan ses i brugerfladen.
 */
public class Rabbit implements Actor, DynamicDisplayInformationProvider {
    public static final int MAX_AGE = 200;
    public static final int ADULT_AGE = 40;
    public static final int MAX_ENERGY = 100;
    /** Maksimal energi for en kanin af maksimal alder. */
    public static final int MIN_MAX_ENERGY = 40;
    public static final int ENERGY_PER_GRASS = 30;
    public static final int REPRODUCTION_COST = 25;
    public static final double REPRODUCTION_CHANCE = 0.05;
    public static final double SHARE_BURROW_CHANCE = 0.5;
    /** Antal dagtrin til sidst på dagen, hvor kaninerne søger mod deres hul. */
    public static final int EVENING_LENGTH = 3;

    private final Random r;
    private int age;
    private int energy;
    private Burrow burrow; // null indtil kaninen har et hul
    private boolean inBurrow; // true når kaninen sover i sit hul (fjernet fra kortet)

    public Rabbit() {
        this(0, new Random());
    }

    public Rabbit(int age, Random r) {
        this.age = age;
        this.r = r;
        this.energy = maxEnergy();
    }

    // ---------------------------------------------------------------- act

    @Override
    public void act(World world) {
        age++;
        if (age > MAX_AGE) {
            die(world);
            return;
        }
        energy = Math.min(energy, maxEnergy());

        if (inBurrow) {
            if (world.isDay()) {
                wakeUp(world);
            }
            return;
        }

        energy--;
        if (energy <= 0) {
            die(world);
            return;
        }

        if (world.isNight() || isEvening(world)) {
            goHome(world);
        } else {
            doDaytime(world);
        }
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
        return age >= ADULT_AGE && energy >= 2 * REPRODUCTION_COST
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

    /** Flytter til et tilfældigt tomt nabofelt, hvis der er et. */
    private void wander(World world, Location here) {
        List<Location> free = new ArrayList<>(world.getEmptySurroundingTiles(here));
        if (!free.isEmpty()) {
            world.move(this, free.get(r.nextInt(free.size())));
        }
    }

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

    /** Vælger hul: del det nærmeste eller grav. Returnerer true hvis der blev gravet. */
    private boolean chooseBurrow(World world, Location here) {
        Burrow nearest = nearestBurrow(world, here);
        boolean canDig = !world.containsNonBlocking(here);
        if (nearest != null && (!canDig || r.nextDouble() < SHARE_BURROW_CHANCE)) {
            joinBurrow(nearest);
            return false;
        }
        if (canDig) {
            digBurrow(world);
            return true;
        }
        return false;
    }

    /** Graver et nyt hul på kaninens felt og flytter ind. Feltet må ikke have et NonBlocking objekt. */
    public void digBurrow(World world) {
        Burrow b = new Burrow();
        world.setTile(world.getLocation(this), b);
        joinBurrow(b);
    }

    /** Knytter kaninen til et hul (og løser den fra et eventuelt tidligere hul). */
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

    /** Går ét skridt mod målet; er der intet tomt felt tættere på, flyttes tilfældigt (undgår deadlock). */
    private void stepToward(World world, Location here, Location target) {
        List<Location> free = new ArrayList<>(world.getEmptySurroundingTiles(here));
        if (free.isEmpty()) {
            return;
        }
        int best = distance(here, target);
        List<Location> closer = new ArrayList<>();
        for (Location l : free) {
            int d = distance(l, target);
            if (d < best) {
                best = d;
                closer.clear();
            }
            if (d == best && d < distance(here, target)) {
                closer.add(l);
            }
        }
        List<Location> options = closer.isEmpty() ? free : closer;
        world.move(this, options.get(r.nextInt(options.size())));
    }

    /** Afstand målt i skridt (kaniner kan gå diagonalt). */
    private static int distance(Location a, Location b) {
        return Math.max(Math.abs(a.getX() - b.getX()), Math.abs(a.getY() - b.getY()));
    }

    /** Om morgenen dukker kaninen op ved hullet - eller et tomt nabofelt, hvis hullet er optaget. */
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

    private void die(World world) {
        if (burrow != null) {
            burrow.removeRabbit(this);
            burrow = null;
        }
        world.delete(this); // virker både på og af kortet
    }

    // ---------------------------------------------------------------- tilstand

    /** K1-2d: jo ældre kaninen er, jo mindre energi kan den have. */
    public int maxEnergy() {
        return MAX_ENERGY - (MAX_ENERGY - MIN_MAX_ENERGY) * Math.min(age, MAX_AGE) / MAX_AGE;
    }

    public int getAge() {
        return age;
    }

    public int getEnergy() {
        return energy;
    }

    public void setEnergy(int energy) {
        this.energy = Math.min(energy, maxEnergy());
    }

    public Burrow getBurrow() {
        return burrow;
    }

    public boolean isInBurrow() {
        return inBurrow;
    }

    @Override
    public DisplayInformation getInformation() {
        return new DisplayInformation(Color.gray, age >= ADULT_AGE ? "rabbit-large" : "rabbit-small");
    }
}
