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

    protected void consumeEnergy(int amount) {
        energy = energy - amount;
    }
    
    protected void wander(World world, Location here) {
        List<Location> free = new ArrayList<>(world.getEmptySurroundingTiles(here));
        if (!free.isEmpty()) {
            world.move(this, free.get(r.nextInt(free.size())));
        }
    }

    

  
