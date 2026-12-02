import java.util.ArrayList;
import java.util.List;
import java.util.Random;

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
    /** K3-1b: Dyret slettes fra verdenen og efterlader et ådsel med kød svarende til dets størrelse. */
    protected void die(World world) {
        Location spot = carcassLocation(world);
        world.delete(this);
        if (spot != null) {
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

