
import java.util.ArrayList;
import java.util.List;
import java.util.Random;

import itumulator.simulator.Actor;
import itumulator.world.Location;
import itumulator.world.World;

public class Person implements Actor {
    /** Sandsynligheden for at en person uden hund anskaffer sig en i et simulationstrin. */
    public static final double DOG_CHANCE = 0.1;

    private final Random r = new Random();
    private Dog dog; // null så længe personen ikke har en hund

    @Override
    public void act(World world) {
        // Opgave 1 + 7b: om natten forsvinder personen - og hunden med den.
        if (world.isNight()) {
            if (dog != null && world.contains(dog)) {
                world.delete(dog);
            }
            world.delete(this);
            return; // vi må ikke bruge 'this' i verdenen efter delete
        }

        // Opgave 2 + 3: flyt til et tilfældigt tomt nabofelt (hvis der er et).
        Location here = world.getLocation(this);
        List<Location> free = new ArrayList<>(world.getEmptySurroundingTiles(here));
        boolean moved = false;
        if (!free.isEmpty()) {
            Location target = free.get(r.nextInt(free.size()));
            world.move(this, target);
            world.setCurrentLocation(target); // hold World's 'nuværende' lokation opdateret
            moved = true;
        }

        if (dog != null) {
            // Opgave 7a: hunden flyttes i ejerens act, så den altid ender ved siden af ejeren.
            if (moved) {
                dog.follow(world);
            }
        } else if (r.nextDouble() < DOG_CHANCE) {
            // Opgave 6a: en bestemt chance for at få en hund, hvis man ikke har en.
            adoptDog(world);
        }
    }

    /**
     * Opgave 6b: opretter en hund og placerer den på et tomt felt ved siden af personen.
     *
     * @return true hvis personen fik en hund, false hvis den allerede har en eller
     *         der ikke er et tomt nabofelt.
     */
    public boolean adoptDog(World world) {
        if (dog != null) {
            return false;
        }
        List<Location> free = new ArrayList<>(world.getEmptySurroundingTiles(world.getLocation(this)));
        if (free.isEmpty()) {
            return false;
        }
        Dog newDog = new Dog(this); // konstruktøren sætter referencen begge veje
        world.setTile(free.get(r.nextInt(free.size())), newDog);
        return true;
    }

    /** Kaldes af Dog's konstruktør, så hund og ejer altid refererer til hinanden. */
    void setDog(Dog dog) {
        if (this.dog != null) {
            throw new IllegalStateException("Personen har allerede en hund.");
        }
        this.dog = dog;
    }

    public boolean hasDog() {
        return dog != null;
    }

    public Dog getDog() {
        return dog;
    }
}
