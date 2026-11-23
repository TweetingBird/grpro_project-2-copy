import java.util.ArrayList;
import java.util.List;
import java.util.Random;

import itumulator.executable.DynamicDisplayInformationProvider;
import itumulator.simulator.Actor;
import itumulator.world.Location;
import itumulator.world.World;

public abstract class Animal implements Actor, DynamicDisplayInformationProvider {
    protected final Random r;
    protected int age;
    protected int energy;

    public Animal(int age, Random r) {
        this.age = age;
        this.r = r;
        this.energy = maxEnergy();
    }
  
    public abstract int maxEnergy();

    protected void IncrementAge() {
        age++;
        energy = Math.min(energy, maxEnergy());
    }
        
    protected void consumeEnergy(int amount) {
        energy = energy - amount;
    }
    
    protected void wander(World world, Location here) {
        List<Location> free = new ArrayList<>(world.getEmptySurroundingTiles(here));
        if (!free.isEmpty()) {
            world.move(this, free.get(r.nextInt(free.size())));
        }
    }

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

    protected static int distance(Location a, Location b) {
        return Math.max(Math.abs(a.getX() - b.getX()), Math.abs(a.getY() - b.getY()));
    }
    
    protected void die(World world) {
        world.delete(this);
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

    

  
