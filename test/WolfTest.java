import static org.junit.jupiter.api.Assertions.*;

import java.util.HashSet;
import java.util.List;
import java.util.Random;
import java.util.Set;

import org.junit.jupiter.api.Test;

import itumulator.world.Location;
import itumulator.world.World;

/** Tests for K2-1a (placering), K2-1b (død), K2-1c (jagt) og K2-2a (flok). */
public class WolfTest {

    // ---------------------------------------------------------------- hjælpere

    private static World load(String... lines) {
        SimulationSetup setup = SimulationSetup.parse(List.of(lines));
        World world = new World(setup.getSize());
        setup.populate(world, new Random(1));
        return world;
    }

    /** Placerer en ulv med en given energi og gør klar til at kalde act. */
    private static Wolf wolf(World world, int x, int y, int energy) {
        Wolf wolf = new Wolf(0, new Random(1));
        world.setTile(new Location(x, y), wolf);
        world.setCurrentLocation(new Location(x, y));
        wolf.setEnergy(energy);
        return wolf;
    }

    private static Rabbit rabbit(World world, int x, int y) {
        Rabbit rabbit = new Rabbit(10, new Random(1));
        world.setTile(new Location(x, y), rabbit);
        return rabbit;
    }

    private static WolfPack pack(Wolf... wolves) {
        WolfPack pack = new WolfPack();
        for (Wolf wolf : wolves) {
            wolf.joinPack(pack);
        }
        return pack;
    }

    private static Set<WolfPack> packs(World world) {
        Set<WolfPack> packs = new HashSet<>();
        world.getEntities().keySet().forEach(o -> { if (o instanceof Wolf w) packs.add(w.getPack()); });
        return packs;
    }

    private static long countWolves(World world) {
        return world.getEntities().keySet().stream().filter(o -> o instanceof Wolf).count();
    }

    private static int dist(Location a, int x, int y) {
        return Math.max(Math.abs(a.getX() - x), Math.abs(a.getY() - y));
    }

    // ---------------------------------------------------------------- K2-1a

    @Test
    public void wolfFromFileIsPlacedOnTheMap() {
        assertEquals(3, countWolves(load("10", "wolf 3")));
    }

    @Test
    public void wolfRangeGivesCountWithinRange() {
        long wolves = countWolves(load("10", "wolf 2-4"));
        assertTrue(wolves >= 2 && wolves <= 4);
    }

    @Test
    public void wolvesAreBlockingAndDoNotShareTiles() {
        assertEquals(9, countWolves(load("3", "wolf 9"))); // alle ni felter fyldt
    }

    @Test
    public void tooManyWolvesGivesError() {
        assertThrows(IllegalStateException.class, () -> load("2", "wolf 5"));
    }

    // ---------------------------------------------------------------- K2-1b

    @Test
    public void wolfDiesAtZeroEnergyAndIsRemovedFromWorld() {
        World w = new World(5);
        Wolf wolf = wolf(w, 2, 2, 1);
        wolf.act(w);
        assertFalse(w.contains(wolf));
    }

    @Test
    public void wolfDiesOfOldAge() {
        World w = new World(5);
        Wolf wolf = new Wolf(Wolf.MAX_AGE, new Random(1));
        w.setTile(new Location(2, 2), wolf);
        w.setCurrentLocation(new Location(2, 2));
        wolf.act(w); // alder bliver MAX_AGE + 1
        assertFalse(w.contains(wolf));
    }

    @Test
    public void healthyWolfSurvivesAStepAndLosesEnergy() {
        World w = new World(5);
        Wolf wolf = wolf(w, 2, 2, Wolf.MAX_ENERGY);
        wolf.act(w);
        assertTrue(w.contains(wolf));
        assertEquals(Wolf.MAX_ENERGY - 1, wolf.getEnergy());
        assertEquals(1, wolf.getAge());
    }

    @Test
    public void wolfDoesNotLiveForever() {
        World w = new World(5);
        Wolf wolf = wolf(w, 2, 2, Wolf.MAX_ENERGY);
        for (int i = 0; i < 2 * Wolf.MAX_AGE && w.contains(wolf); i++) {
            w.setCurrentLocation(w.getLocation(wolf));
            wolf.act(w);
        }
        assertFalse(w.contains(wolf));
    }

    // ---------------------------------------------------------------- K2-1c

    @Test
    public void hungryWolfEatsAdjacentRabbitAndGainsEnergy() {
        World w = new World(5);
        Wolf wolf = wolf(w, 2, 2, 50);
        Rabbit rabbit = rabbit(w, 2, 3);
        wolf.act(w);
        assertFalse(w.contains(rabbit));
        assertEquals(50 - 1 + Wolf.ENERGY_PER_PREY, wolf.getEnergy());
        assertEquals(new Location(2, 3), w.getLocation(wolf)); // rykker ind på byttets felt
    }

    @Test
    public void wolfEnergyDoesNotExceedMaxWhenEating() {
        World w = new World(5);
        Wolf wolf = wolf(w, 2, 2, 90);
        rabbit(w, 2, 3);
        wolf.act(w);
        assertEquals(Wolf.MAX_ENERGY, wolf.getEnergy());
    }

    @Test
    public void eatenRabbitIsRemovedFromItsBurrow() {
        World w = new World(5);
        Wolf wolf = wolf(w, 2, 2, 50);
        Burrow burrow = new Burrow();
        Rabbit rabbit = rabbit(w, 2, 3);
        rabbit.joinBurrow(burrow);
        wolf.act(w);
        assertFalse(burrow.getRabbits().contains(rabbit));
    }

    @Test
    public void wolfDoesNotEatOtherWolvesOrBears() {
        World w = new World(5);
        Wolf wolf = wolf(w, 2, 2, 50);
        Wolf other = new Wolf();
        Bear bear = new Bear(new Random(1), new Location(1, 1));
        w.setTile(new Location(2, 3), other);
        w.setTile(new Location(1, 1), bear);
        wolf.act(w);
        assertTrue(w.contains(other));
        assertTrue(w.contains(bear));
        assertEquals(49, wolf.getEnergy());
    }

    @Test
    public void wolfMovesTowardPreyWithinVision() {
        World w = new World(10);
        Wolf wolf = wolf(w, 2, 2, 50);
        Rabbit rabbit = rabbit(w, 2, 2 + Wolf.VISION);
        wolf.act(w);
        assertEquals(Wolf.VISION - 1, dist(w.getLocation(wolf), 2, 2 + Wolf.VISION)); // ét skridt tættere på
        assertTrue(w.contains(rabbit));
    }

    @Test
    public void wolfIgnoresPreyOutsideVision() {
        World w = new World(10);
        Wolf wolf = wolf(w, 0, 0, 50);
        Rabbit rabbit = rabbit(w, 9, 9);
        wolf.act(w);
        assertTrue(w.contains(rabbit));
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

    // ---------------------------------------------------------------- K2-2a

    @Test
    public void wolvesOnOneLineAreInTheSamePack() {
        Set<WolfPack> packs = packs(load("10", "wolf 3"));
        assertEquals(1, packs.size());
        assertEquals(3, packs.iterator().next().getWolves().size());
    }

    @Test
    public void wolvesOnTwoLinesAreInTwoDifferentPacks() {
        Set<WolfPack> packs = packs(load("10", "wolf 3", "wolf 3"));
        assertEquals(2, packs.size());
        packs.forEach(p -> assertEquals(3, p.getWolves().size()));
    }

    @Test
    public void joiningANewPackLeavesTheOldPack() {
        Wolf wolf = new Wolf();
        WolfPack first = pack(wolf);
        WolfPack second = pack(wolf);
        assertSame(second, wolf.getPack());
        assertFalse(first.getWolves().contains(wolf));
        assertTrue(second.getWolves().contains(wolf));
    }

    @Test
    public void deadWolfIsRemovedFromItsPack() {
        World w = new World(5);
        Wolf wolf = wolf(w, 2, 2, 1);
        WolfPack pack = pack(wolf);
        wolf.act(w); // energien løber ud
        assertFalse(pack.getWolves().contains(wolf));
    }

    @Test
    public void wolfFarFromItsPackMovesTowardIt() {
        World w = new World(10);
        Wolf wolf = wolf(w, 0, 0, 50);
        Wolf mate = wolf(w, 6, 6, 50);
        pack(wolf, mate);
        w.setCurrentLocation(new Location(0, 0));
        wolf.act(w);
        assertEquals(5, dist(w.getLocation(wolf), 6, 6));
    }

    @Test
    public void wolfSeeksPackBeforeChasingPreyFurtherAway() {
        World w = new World(10);
        Wolf wolf = wolf(w, 0, 0, 50);
        pack(wolf, wolf(w, 8, 8, 50));
        Rabbit rabbit = rabbit(w, 0, 3); // inden for synsvidden, men ikke på et nabofelt
        w.setCurrentLocation(new Location(0, 0));
        wolf.act(w);
        assertEquals(7, dist(w.getLocation(wolf), 8, 8));
        assertTrue(w.contains(rabbit));
    }

    @Test
    public void wolfStillEatsAdjacentPreyWhenFarFromPack() {
        World w = new World(10);
        Wolf wolf = wolf(w, 0, 0, 50);
        pack(wolf, wolf(w, 8, 8, 50));
        Rabbit rabbit = rabbit(w, 0, 1);
        w.setCurrentLocation(new Location(0, 0));
        wolf.act(w);
        assertFalse(w.contains(rabbit));
    }

    @Test
    public void wolfNearItsPackStaysNearIt() {
        World w = new World(10);
        Wolf mate = wolf(w, 5, 5, 50);
        Wolf wolf = wolf(w, 4, 4, 50);
        pack(wolf, mate);
        for (int i = 0; i < 20; i++) {
            w.setCurrentLocation(w.getLocation(wolf));
            wolf.act(w);
            assertTrue(dist(w.getLocation(wolf), 5, 5) <= Wolf.PACK_RADIUS);
        }
    }

    @Test
    public void scatteredPackGathers() {
        World w = new World(15);
        List<Wolf> wolves = List.of(wolf(w, 0, 0, 100), wolf(w, 14, 0, 100), wolf(w, 0, 14, 100), wolf(w, 14, 14, 100));
        pack(wolves.toArray(new Wolf[0]));
        for (int step = 0; step < 40; step++) {
            for (Wolf wolf : wolves) {
                w.setCurrentLocation(w.getLocation(wolf));
                wolf.act(w);
            }
        }
        for (Wolf wolf : wolves) {
            Location center = wolf.packCenter(w);
            assertTrue(dist(w.getLocation(wolf), center.getX(), center.getY()) <= Wolf.PACK_RADIUS + 1);
        }
    }
}
