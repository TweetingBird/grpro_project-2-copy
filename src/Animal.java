import java.util.ArrayList;
import java.util.List;
import java.util.Map;
import java.util.Random;

import itumulator.executable.DisplayInformation;
import itumulator.executable.DynamicDisplayInformationProvider;
import itumulator.simulator.Actor;
import itumulator.world.Location;
import itumulator.world.World;

// abtrakt supperklasse for alle dyr i simulationen (fx kanin, ult og bjørn).
// Samler alle fælles felter såsom energy, alder, bevægelse og død.

public abstract class Animal implements Actor, DynamicDisplayInformationProvider {
    protected final Random r;
    protected int age;
    protected int energy;
    /** KF3-2a: Cordyceps-svampen, der lever i dyret, eller null hvis dyret ikke er inficeret. */
    private Cordyceps infection;

    /**
     * Fælles indgang for alle dyr. Hver art beskriver sin adfærd i {@link #behave(World)}, men er dyret
     * inficeret med Cordyceps, overtager svampen dyrets handlinger (KF3-3b).
     */
    @Override
    public final void act(World world) {
        if (infection != null && world.isOnTile(this)) {
            actUnderInfluence(world);
        } else {
            behave(world);
        }
    }

    /** Dyrets egen adfærd i ét simulationstrin. */
    protected abstract void behave(World world);

    /**
     * KF3-2a: Svampen tærer på dyret ({@link Cordyceps#DRAIN} ekstra energi pr. trin), og er der ikke mere tilbage,
     * dør dyret. KF3-3b: Svampen styrer dyret mod det nærmeste andet dyr af samme art.
     */
    private void actUnderInfluence(World world) {
        IncrementAge();
        consumeEnergy(1 + infection.consume());
        if (energy <= 0) {
            die(world);
            return;
        }
        Location here = world.getLocation(this);
        Location mate = nearestOfSameSpecies(world, here);
        if (mate == null) {
            wander(world, here);
        } else if (distance(here, mate) > 1) {
            stepToward(world, here, mate);
        }
    }

    private Location nearestOfSameSpecies(World world, Location here) {
        Location best = null;
        int bestDistance = Integer.MAX_VALUE;
        for (Map.Entry<Object, Location> e : world.getEntities().entrySet()) {
            Location l = e.getValue();
            if (e.getKey() != this && l != null && e.getKey().getClass() == getClass()) {
                int d = distance(here, l);
                if (d < bestDistance) {
                    bestDistance = d;
                    best = l;
                }
            }
        }
        return best;
    }

    /** Smitter dyret med Cordyceps, hvis det ikke allerede er smittet. */
    public void infect() {
        if (infection == null) {
            infection = new Cordyceps();
        }
    }

    public boolean isInfected() {
        return infection != null;
    }

    /** Er dyret inficeret, vises det med svampe (fx wolf-small bliver til wolf-fungi-small). */
    protected DisplayInformation lookIfInfected(DisplayInformation normal) {
        if (infection == null) {
            return normal;
        }
        String key = normal.getImageKey();
        String fungi = key.equals("rabbit-large") ? "rabbit-large-fungi"
                : key.replaceFirst("^(rabbit|wolf|bear)", "$1-fungi");
        return new DisplayInformation(normal.getColor(), fungi);
    }

// opretter et nyt dyr med en given startalder og random number generator.
// dyrets startsenergy sættes automatisk til det maksimale energiniveau.

    public Animal(int age, Random r) {
        this.age = age;
        this.r = r;
        this.energy = maxEnergy();
    }
  
  // retunere dyrets maksimale energiniveau.
  // implementeres af de enkelte dyrearter, da maxEnergy, kan variere med art og alder.

    public abstract int maxEnergy();

// øger dyrets alder med et, og sikrer at energien ikke overstiger dyrets "Max Energy".

    protected void IncrementAge (){
        age++;
        energy = Math.min(energy, maxEnergy());
    }
        
// trækker en given mængde energi fra dyrets nuværende energiniveau.
    protected void consumeEnergy(int amount) {
        energy = energy - amount;
    }
// Flytter dyret til et tilfældigt tomt nabofelt, hvis der findes et ledigt felt omkring det.
    protected void wander(World world, Location here) {
        List<Location> free = new ArrayList<>(world.getEmptySurroundingTiles(here));
        if (!free.isEmpty()) {
            world.move(this, free.get(r.nextInt(free.size())));
        }
    }
// Går ét skridt mod målet; er der intet tomt felt tættere på, flyttes tilfældigt (undgår deadlock).
    protected void stepToward(World world, Location here, Location target) {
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
// Afstand målt i skridt (da dyr kan gå diagonalt).
    protected static int distance(Location a, Location b) {
        return Math.max(Math.abs(a.getX() - b.getX()), Math.abs(a.getY() - b.getY()));
    }
    /**
     * K3-1b: Dyret slettes fra verdenen og efterlader et ådsel med kød svarende til dets størrelse.
     * KF3-3a: Et dyr, der er inficeret med Cordyceps, er tæret op og efterlader intet ådsel. I stedet forsøger
     * svampen at sprede sig til levende dyr i nærheden, og kun nu.
     */
    protected void die(World world) {
        Location spot = carcassLocation(world);
        world.delete(this);
        if (infection != null) {
            infection = null;
            Cordyceps.spreadFrom(world, spot, r);
        } else if (spot != null) {
            world.setTile(spot, new Carcass(meatAmount(), false));
        }
    }

    /** Mængden af kød i dyrets ådsel; afhænger af art og alder (størrelse). */
    public abstract int meatAmount();

    /** Feltet, ådslet skal ligge på, eller null hvis dyret ikke er på kortet. */
    protected Location carcassLocation(World world) {
        return world.isOnTile(this) ? world.getLocation(this) : null;
    }

    /** Et ådsel på et nabofelt, eller null. */
    protected Carcass adjacentCarcass(World world, Location here) {
        for (Location l : world.getSurroundingTiles(here)) {
            if (world.getTile(l) instanceof Carcass carcass) {
                return carcass;
            }
        }
        return null;
    }

    /** Spiser en bid af ådslet, dog ikke mere end dyret har plads til. */
    protected void eatCarcass(World world, Carcass carcass, int bite) {
        energy += carcass.eat(world, Math.min(bite, maxEnergy() - energy));
    }
// returnere dyrets alder.
    public int getAge() {
        return age;
    }
// retunere dyrets energi.
    public int getEnergy() {
        return energy;
    }
// opdatere dyrets energiniveau.
    public void setEnergy(int energy) {
        this.energy = Math.min(energy, maxEnergy());
    }
}

