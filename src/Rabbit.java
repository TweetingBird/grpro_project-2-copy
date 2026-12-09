
import java.awt.Color;
import java.util.ArrayList;
import java.util.List;
import java.util.Map;
import java.util.Random;

import itumulator.executable.DisplayInformation;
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
 * - Når en kanin dør, søger de andre mod et hul og gemmer sig dér en hel simulationsdag.
 * - Kun én handling pr. act-kald, så bevægelserne kan ses i brugerfladen.
 */
public class Rabbit extends Animal {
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
    /** Kaniner inden for så mange felter fra en voldsom død går i skjul. */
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

    /** Flytter til et tilfældigt tomt nabofelt, hvis der er et. */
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

    /** En kanin, der dør i sit hul, efterlader ådslet ved hullet (eller et tomt nabofelt). */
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

    /** K1-2d: jo ældre kaninen er, jo mindre energi kan den have. */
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
