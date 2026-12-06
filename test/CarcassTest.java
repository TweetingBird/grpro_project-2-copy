import static org.junit.jupiter.api.Assertions.*;

import java.util.List;
import java.util.Random;

import org.junit.jupiter.api.Test;

import itumulator.world.Location;
import itumulator.world.World;

/** Tests for K3-1a (ådsler fra input-filen) og K3-1b (døde dyr efterlader ådsler, som kødædere spiser). */
public class CarcassTest {

    private static World load(String... lines) {
        SimulationSetup setup = SimulationSetup.parse(List.of(lines));
        World world = new World(setup.getSize());
        setup.populate(world, new Random(1));
        return world;
    }

    private static long count(World world, boolean fungus) {
        return world.getEntities().keySet().stream()
                .filter(o -> o instanceof Carcass c && c.hasFungus() == fungus).count();
    }

    @Test
    public void carcassesArePlacedFromTheFile() {
        World w = load("5", "carcass 4");
        assertEquals(4, count(w, false));
        assertEquals(0, count(w, true));
    }

    @Test
    public void carcassWithFungusCanBeLoaded() {
        World w = load("5", "carcass fungi 3", "Carcass   Fungi 2", "carcass 1");
        assertEquals(5, count(w, true));
        assertEquals(1, count(w, false));
    }

    @Test
    public void carcassRangeAndCapitalLettersAreAccepted() {
        long carcasses = count(load("5", "Carcass 2-5 "), false);
        assertTrue(carcasses >= 2 && carcasses <= 5);
    }

    @Test
    public void carcassCanBePlacedAtACoordinate() {
        World w = load("5", "carcass fungi 1 (2,3)");
        assertInstanceOf(Carcass.class, w.getTile(new Location(2, 3)));
    }

    @Test
    public void carcassIsBlockingButCanLieOnGrass() {
        World w = load("2", "grass 4", "carcass 4");
        assertEquals(4, count(w, false));
        assertThrows(IllegalStateException.class, () -> load("2", "carcass 4", "rabbit 1"));
    }

    @Test
    public void fungusIsNotVisibleOnTheMap() {
        assertEquals(new Carcass(false).getInformation().getImageKey(),
                new Carcass(true).getInformation().getImageKey());
    }

    @Test
    public void fungiOnlyBelongsToCarcass() {
        assertThrows(IllegalArgumentException.class, () -> SimulationSetup.parse(List.of("5", "rabbit fungi 2")));
        assertThrows(IllegalArgumentException.class, () -> SimulationSetup.parse(List.of("5", "carcass fungi")));
    }

    // ---------------------------------------------------------------- K3-1b

    private static World small() {
        return new World(5);
    }

    private static <T extends Animal> T place(World w, T animal) {
        w.setTile(new Location(2, 2), animal);
        w.setCurrentLocation(new Location(2, 2));
        return animal;
    }

    private static Carcass placeCarcass(World w, Carcass carcass) {
        Location location = new Location(2, 2);
        w.setTile(location, carcass);
        w.setCurrentLocation(location);
        return carcass;
    }

    @Test
    public void everyDeadAnimalLeavesACarcassWithMeatAccordingToItsSize() {
        List<Animal> animals = List.of(new Rabbit(0, new Random(1)), new Rabbit(Rabbit.ADULT_AGE, new Random(1)),
                new Wolf(0, new Random(1)), new Wolf(Wolf.ADULT_AGE, new Random(1)),
                new Bear(new Random(1), new Location(2, 2)));
        for (Animal animal : animals) {
            World w = small();
            place(w, animal).die(w);
            assertFalse(w.contains(animal));
            assertEquals(animal.meatAmount(), ((Carcass) w.getTile(new Location(2, 2))).getMeat());
        }
        assertTrue(animals.get(0).meatAmount() < animals.get(1).meatAmount());
        assertTrue(animals.get(3).meatAmount() < animals.get(4).meatAmount());
    }

    @Test
    public void animalDyingOfHungerLeavesACarcass() {
        World w = small();
        Wolf wolf = place(w, new Wolf());
        wolf.setEnergy(1);
        wolf.act(w);
        assertInstanceOf(Carcass.class, w.getTile(new Location(2, 2)));
    }

    @Test
    public void rabbitDyingInItsBurrowLeavesACarcassAtTheBurrow() {
        World w = small();
        Rabbit rabbit = place(w, new Rabbit(Rabbit.MAX_AGE - 1, new Random(1)));
        Burrow burrow = new Burrow();
        w.setTile(new Location(2, 2), burrow);
        rabbit.joinBurrow(burrow);
        w.setNight();
        rabbit.act(w); // går i hullet
        assertTrue(rabbit.isInBurrow());
        rabbit.act(w); // dør af alderdom i hullet
        assertFalse(w.contains(rabbit));
        assertTrue(burrow.getRabbits().isEmpty());
        assertInstanceOf(Carcass.class, w.getTile(new Location(2, 2)));
    }

    @Test
    public void wolfEatsAdjacentCarcassBiteByBiteUntilItIsGone() {
        World w = small();
        Wolf wolf = place(w, new Wolf());
        wolf.setEnergy(10);
        Carcass carcass = new Carcass(60, false);
        w.setTile(new Location(2, 3), carcass);
        wolf.act(w);
        assertEquals(9 + Wolf.BITE_SIZE, wolf.getEnergy());
        assertEquals(60 - Wolf.BITE_SIZE, carcass.getMeat());
        w.setCurrentLocation(new Location(2, 2));
        wolf.act(w);
        assertFalse(w.contains(carcass));
    }

    @Test
    public void wolfMovesTowardACarcassItCanSee() {
        World w = new World(10);
        Wolf wolf = place(w, new Wolf());
        wolf.setEnergy(50);
        w.setTile(new Location(2, 5), new Carcass(false));
        wolf.act(w);
        Location l = w.getLocation(wolf);
        assertEquals(2, Math.max(Math.abs(l.getX() - 2), Math.abs(l.getY() - 5)));
    }

    @Test
    public void bearEatsAdjacentCarcass() {
        World w = small();
        Bear bear = place(w, new Bear(new Random(1), new Location(2, 2)));
        bear.setEnergy(100);
        Carcass carcass = new Carcass(150, false);
        w.setTile(new Location(2, 3), carcass);
        bear.act(w);
        assertEquals(99 + Bear.BITE_SIZE, bear.getEnergy());
        assertEquals(150 - Bear.BITE_SIZE, carcass.getMeat());
    }

    @Test
    public void smallCarcassHasASmallImage() {
        assertEquals("carcass-small", new Carcass(20, false).getInformation().getImageKey());
        assertEquals("carcass", new Carcass(150, false).getInformation().getImageKey());
    }

    @Test
    public void carcassDecaysOverTime() {
        World w = small();
        Carcass carcass = placeCarcass(w, new Carcass(false));

        for (int i = 0; i < Carcass.DECAY_TIME; i++) {
            carcass.act(w);
        }

        assertFalse(w.contains(carcass));
    }

    @Test
    public void carcassAgeIncreasesWhenItDecays() {
        World w = small();
        Carcass carcass = placeCarcass(w, new Carcass(false));

        carcass.act(w);

        assertEquals(1, carcass.getAge());
    }
}
