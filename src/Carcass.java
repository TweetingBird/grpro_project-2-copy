import java.awt.Color;

import itumulator.executable.DisplayInformation;
import itumulator.executable.DynamicDisplayInformationProvider;
import itumulator.simulator.Actor;
import itumulator.world.World;

/**
 * Et ådsel. Placeres ud fra input-filen ("carcass" eller "carcass fungi", K3-1a) eller efterlades af et dødt dyr (K3-1b).
 * Mængden af kød afhænger af, hvor stort dyret var. Når alt kødet er spist, forsvinder ådslet.
 * Ådslet er blokerende (fylder et felt, ligesom det dyr det stammer fra), så det kan ligge oven på græs og huller.
 *
 * Et ådsel kan have svamp i sig. Svampen kan ikke ses på kortet (K3-2a).
 * Nedbrydning over tid (K3-1c) og svampens liv (K3-2) tilføjes senere.
 */
public class Carcass implements Actor, DynamicDisplayInformationProvider {
    /** Kødmængden i et ådsel fra input-filen. */
    public static final int DEFAULT_MEAT = 60;
    /** Ådsler med mindre kød end dette vises med det lille billede. */
    public static final int LARGE_MEAT = 60;
    /** Antallet af simulationstrin, før ådslet nedbrydes. */
    public static final int DECAY_TIME = 20;
    /** Antallet af simulationstrin, ådslet har eksisteret. */
    private int age;

    private final boolean fungus;
    private int meat;

    public Carcass(boolean fungus) {
        this(DEFAULT_MEAT, fungus);
    }

    public Carcass(int meat, boolean fungus) {
        this.meat = meat;
        this.fungus = fungus;
        this.age = 0;
    }

    /**
     * Spiser højst {@code wanted} kød. Ådslet slettes, når der ikke er mere kød.
     *
     * @return mængden af kød, der blev spist
     */
    public int eat(World world, int wanted) {
        int eaten = Math.max(0, Math.min(wanted, meat));
        meat -= eaten;
        if (meat == 0) {
            world.delete(this);
        }
        return eaten;
    }

    /**
     * Ældes ét trin for hvert kald. Når ådslet er gammelt nok,
     * fjernes det fra verdenen, også hvis kødet ikke er spist.
     */
    @Override
    public void act(World world) {
        age++;

        if (age >= DECAY_TIME) {
            world.delete(this);
        }
    }

    public int getMeat() {
        return meat;
    }

    public boolean hasFungus() {
        return fungus;
    }

    /** Returnerer ådslets nuværende alder i simulationstrin. */
    public int getAge() {
        return age;
    }

    @Override
    public DisplayInformation getInformation() {
        return new DisplayInformation(Color.pink, meat < LARGE_MEAT ? "carcass-small" : "carcass");
    }
}
