import java.awt.Color;

import itumulator.executable.DisplayInformation;
import itumulator.executable.DynamicDisplayInformationProvider;
import itumulator.simulator.Actor;
import itumulator.world.Location;
import itumulator.world.World;


/** Et ådsel, som kan spises, nedbrydes og have svamp (K3-1, K3-2a). */
public class Carcass implements Actor, DynamicDisplayInformationProvider {
    /** Kød i et ådsel fra input-filen. */
    public static final int DEFAULT_MEAT = 60;
    /** Mindre ådsler vises med lille billede. */
    public static final int LARGE_MEAT = 60;
    /** Trin før ådslet nedbrydes. */
    public static final int DECAY_TIME = 20;
    /** Ådslets alder i trin. */
    private int age;

    private boolean fungus;
    private int meat;
    /** Ådslets oprindelige størrelse. */
    private final int size;

    public Carcass(boolean fungus) {
        this(DEFAULT_MEAT, fungus);
    }

    public Carcass(int meat, boolean fungus) {
        this.meat = meat;
        this.size = meat;
        this.fungus = fungus;
        this.age = 0;
    }

    /**
     * Spiser af ådslet.
     * @return den spiste mængde kød
     */
    public int eat(World world, int wanted) {
        int eaten = Math.max(0, Math.min(wanted, meat));
        meat -= eaten;
        if (meat == 0) {
            disappear(world);
        }
        return eaten;
    }

    /** Ældes og forsvinder til sidst. */
    @Override
    public void act(World world) {
        if (!world.isOnTile(this)) {
            return;
        }
        age++;

        if (age >= DECAY_TIME) {
            disappear(world);
        }
    }

    /** Fjerner ådslet. Eventuel svamp kommer frem (K3-2a). */
    private void disappear(World world) {
        Location spot = world.getLocation(this);
        world.delete(this);
        if (fungus) {
            world.setTile(spot, new Fungus(size));
        }
    }

    /** Smitter ådslet med svamp (K3-2b). */
    public void infect() {
        fungus = true;
    }

    public int getMeat() {
        return meat;
    }

    /** Ådslets oprindelige størrelse. */
    public int getSize() {
        return size;
    }

    public boolean hasFungus() {
        return fungus;
    }

    /** Ådslets alder i trin. */
    public int getAge() {
        return age;
    }

    @Override
    public DisplayInformation getInformation() {
        return new DisplayInformation(Color.pink, meat < LARGE_MEAT ? "carcass-small" : "carcass");
    }
}
