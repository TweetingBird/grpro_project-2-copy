import java.awt.Color;

import itumulator.executable.DisplayInformation;
import itumulator.executable.DynamicDisplayInformationProvider;
import itumulator.simulator.Actor;
import itumulator.world.Location;
import itumulator.world.World;

/**
 * Et ådsel. Placeres ud fra input-filen ("carcass" eller "carcass fungi", K3-1a) eller efterlades af et dødt dyr (K3-1b).
 * Mængden af kød afhænger af, hvor stort dyret var. Ådslet nedbrydes over tid (K3-1c) og forsvinder, også selvom det
 * ikke er spist; det forsvinder naturligvis også, når alt kødet er spist.
 * Ådslet er blokerende (fylder et felt, ligesom det dyr det stammer fra), så det kan ligge oven på græs og huller.
 *
 * Et ådsel kan have svamp i sig. Svampen kan ikke ses på kortet (K3-2a). Når ådslet forsvinder, lader det en
 * {@link Fungus} stå tilbage på feltet, og svampens levetid afhænger af ådslets oprindelige størrelse (K3-2b).
 * En svamp kan sprede sig til ådsler uden svamp via {@link #infect()}.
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

    private boolean fungus;
    private int meat;
    /** Kødmængden, da ådslet blev til: ådslets størrelse. */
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
     * Spiser højst {@code wanted} kød. Ådslet forsvinder, når der ikke er mere kød.
     *
     * @return mængden af kød, der blev spist
     */
    public int eat(World world, int wanted) {
        int eaten = Math.max(0, Math.min(wanted, meat));
        meat -= eaten;
        if (meat == 0) {
            disappear(world);
        }
        return eaten;
    }

    /**
     * Ældes ét trin for hvert kald. Når ådslet er gammelt nok,
     * fjernes det fra verdenen, også hvis kødet ikke er spist.
     */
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

    /** Fjerner ådslet; har det svamp i sig, kommer svampen frem på kortet, hvor ådslet lå (K3-2a). */
    private void disappear(World world) {
        Location spot = world.getLocation(this);
        world.delete(this);
        if (fungus) {
            world.setTile(spot, new Fungus(size));
        }
    }

    /** Svamp spreder sig til ådslet (K3-2b). */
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

    /** Returnerer ådslets nuværende alder i simulationstrin. */
    public int getAge() {
        return age;
    }

    @Override
    public DisplayInformation getInformation() {
        return new DisplayInformation(Color.pink, meat < LARGE_MEAT ? "carcass-small" : "carcass");
    }
}
