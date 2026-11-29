import static org.junit.jupiter.api.Assertions.*;

import java.util.List;
import java.util.Random;

import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;

import itumulator.world.Location;
import itumulator.world.World;

/** Tests for K2-1a (placering fra input-fil), K2-1b (ulve kan dø) og K2-1c (ulve jager andre dyr). */
public class WolfTest {
    World w;

    @BeforeEach
    public void setUp() {
        w = new World(5);
    }

    private static long countWolves(World world) {
        return world.getEntities().keySet().stream().filter(o -> o instanceof Wolf).count();
    }

    // ---------------------------------------------------------------- K2-1a

    @Test
    public void wolfFromFileIsPlacedOnTheMap() {
        SimulationSetup setup = SimulationSetup.parse(List.of("10", "wolf 3"));
        World world = new World(setup.getSize());
        setup.populate(world, new Random(1));

        assertEquals(3, countWolves(world));
    }

    @Test
    public void wolfRangeGivesCountWithinRange() {
        SimulationSetup setup = SimulationSetup.parse(List.of("10", "wolf 2-4"));
        World world = new World(setup.getSize());
        setup.populate(world, new Random(1));

        long wolves = countWolves(world);
        assertTrue(wolves >= 2 && wolves <= 4);
    }

    @Test
    public void wolvesAreBlockingAndDoNotShareTiles() {
        SimulationSetup setup = SimulationSetup.parse(List.of("3", "wolf 9"));
        World world = new World(setup.getSize());
        setup.populate(world, new Random(1));

        assertEquals(9, countWolves(world)); // alle ni felter fyldt, ingen deler felt
    }

    @Test
    public void tooManyWolvesGivesError() {
        SimulationSetup setup = SimulationSetup.parse(List.of("2", "wolf 5"));
        World world = new World(setup.getSize());

        assertThrows(IllegalStateException.class, () -> setup.populate(world, new Random(1)));
    }

    // ---------------------------------------------------------------- K2-1b

    @Test
    public void wolfDiesAtZeroEnergyAndIsRemovedFromWorld() {
        Wolf wolf = new Wolf(0, new Random(1));
        Location l = new Location(2, 2);
        w.setTile(l, wolf);
        w.setCurrentLocation(l);
        wolf.setEnergy(1);

        wolf.act(w);

        assertFalse(w.contains(wolf));
    }

    @Test
    public void wolfDiesOfOldAge() {
        Wolf wolf = new Wolf(Wolf.MAX_AGE, new Random(1));
        Location l = new Location(2, 2);
        w.setTile(l, wolf);
        w.setCurrentLocation(l);

        wolf.act(w); // alder bliver MAX_AGE + 1

        assertFalse(w.contains(wolf));
    }

    @Test
    public void healthyWolfSurvivesAStepAndLosesEnergy() {
        Wolf wolf = new Wolf(0, new Random(1));
        Location l = new Location(2, 2);
        w.setTile(l, wolf);
        w.setCurrentLocation(l);
        int before = wolf.getEnergy();

        wolf.act(w);

        assertTrue(w.contains(wolf));
        assertEquals(before - 1, wolf.getEnergy());
        assertEquals(1, wolf.getAge());
    }

    @Test
    public void wolfDoesNotLiveForever() {
        Wolf wolf = new Wolf(0, new Random(1));
        w.setTile(new Location(2, 2), wolf);

        for (int i = 0; i < 2 * Wolf.MAX_AGE && w.contains(wolf); i++) {
            w.setCurrentLocation(w.getLocation(wolf));
            wolf.act(w);
        }

        assertFalse(w.contains(wolf));
    }

    // ---------------------------------------------------------------- K2-1c

    /** Placerer en ulv med en given energi og gør klar til at kalde act. */
    private Wolf placeWolf(World world, Location l, int energy) {
        Wolf wolf = new Wolf(0, new Random(1));
        world.setTile(l, wolf);
        world.setCurrentLocation(l);
        wolf.setEnergy(energy);
        return wolf;
    }

    @Test
    public void hungryWolfEatsAdjacentRabbitAndGainsEnergy() {
        Wolf wolf = placeWolf(w, new Location(2, 2), 50);
        Rabbit rabbit = new Rabbit(10, new Random(1));
        w.setTile(new Location(2, 3), rabbit);

        wolf.act(w);

        assertFalse(w.contains(rabbit));
        assertEquals(50 - 1 + Wolf.ENERGY_PER_PREY, wolf.getEnergy());
        assertEquals(new Location(2, 3), w.getLocation(wolf)); // rykker ind på byttets felt
    }

    @Test
    public void wolfEnergyDoesNotExceedMaxWhenEating() {
        Wolf wolf = placeWolf(w, new Location(2, 2), 90);
        w.setTile(new Location(2, 3), new Rabbit(10, new Random(1)));

        wolf.act(w);

        assertEquals(Wolf.MAX_ENERGY, wolf.getEnergy());
    }

    @Test
    public void eatenRabbitIsRemovedFromItsBurrow() {
        Wolf wolf = placeWolf(w, new Location(2, 2), 50);
        Rabbit rabbit = new Rabbit(10, new Random(1));
        Burrow burrow = new Burrow();
        rabbit.joinBurrow(burrow);
        w.setTile(new Location(2, 3), rabbit);

        wolf.act(w);

        assertFalse(burrow.getRabbits().contains(rabbit));
    }

    @Test
    public void wolfDoesNotEatOtherWolves() {
        Wolf wolf = placeWolf(w, new Location(2, 2), 50);
        Wolf other = new Wolf(0, new Random(1));
        w.setTile(new Location(2, 3), other);

        wolf.act(w);

        assertTrue(w.contains(other));
        assertEquals(49, wolf.getEnergy());
    }

    @Test
    public void wolfDoesNotEatBears() {
        Wolf wolf = placeWolf(w, new Location(2, 2), 50);
        Bear bear = new Bear(new Random(1), new Location(2, 3));
        w.setTile(new Location(2, 3), bear);

        wolf.act(w);

        assertTrue(w.contains(bear));
    }

    @Test
    public void wolfMovesTowardPreyWithinVision() {
        World world = new World(10);
        Wolf wolf = placeWolf(world, new Location(2, 2), 50);
        Rabbit rabbit = new Rabbit(10, new Random(1));
        world.setTile(new Location(2, 2 + Wolf.VISION), rabbit);

        wolf.act(world);

        Location l = world.getLocation(wolf);
        int distance = Math.max(Math.abs(l.getX() - 2), Math.abs(l.getY() - (2 + Wolf.VISION)));
        assertEquals(Wolf.VISION - 1, distance); // ét skridt tættere på
        assertTrue(world.contains(rabbit)); // ikke spist endnu
    }

    @Test
    public void wolfIgnoresPreyOutsideVision() {
        World world = new World(10);
        Wolf wolf = placeWolf(world, new Location(0, 0), 50);
        Rabbit rabbit = new Rabbit(10, new Random(1));
        world.setTile(new Location(9, 9), rabbit);

        wolf.act(world);

        assertTrue(world.contains(rabbit));
        assertEquals(49, wolf.getEnergy());
    }

    @Test
    public void preyIsEveryAnimalExceptWolvesAndBears() {
        Wolf wolf = new Wolf();

        assertTrue(wolf.isPrey(new Rabbit()));
        assertFalse(wolf.isPrey(new Wolf()));
        assertFalse(wolf.isPrey(new Bear(new Random(1), new Location(0, 0))));
        assertFalse(wolf.isPrey(new Grass()));
        assertFalse(wolf.isPrey(null));
    }
}
