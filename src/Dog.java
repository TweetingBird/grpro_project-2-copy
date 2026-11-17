
import java.util.ArrayList;
import java.util.List;
import java.util.Random;

import itumulator.simulator.Actor;
import itumulator.world.Location;
import itumulator.world.World;

public class Dog implements Actor {
    private final Random r = new Random();
    private final Person owner;

    /** Opretter en hund til ejeren og registrerer den hos ejeren (dobbeltreference). */
    public Dog(Person owner) {
        if (owner == null) {
            throw new IllegalArgumentException("En hund skal have en ejer.");
        }
        this.owner = owner;
        owner.setDog(this); // kaster en undtagelse, hvis ejeren allerede har en hund
    }

    /**
     * Selve flytningen sker i ejerens act (se follow), så rækkefølgen af act-kald
     * er ligegyldig. Her sørger vi kun for, at en hund uden ejer forsvinder.
     */
    @Override
    public void act(World world) {
        if (!world.contains(owner)) {
            world.delete(this);
        }
    }

    /**
     * Flytter hunden til et tilfældigt tomt felt ved siden af ejeren. Kaldes af
     * ejeren lige efter den har flyttet sig; feltet ejeren kom fra er da altid
     * tomt, så der findes altid mindst ét felt at flytte til.
     */
    void follow(World world) {
        Location ownerLocation = world.getLocation(owner);
        List<Location> free = new ArrayList<>(world.getEmptySurroundingTiles(ownerLocation));
        if (free.isEmpty()) {
            return;
        }
        world.move(this, free.get(r.nextInt(free.size())));
    }

    public Person getOwner() {
        return owner;
    }
}
