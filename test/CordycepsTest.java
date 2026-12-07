import static org.junit.jupiter.api.Assertions.*;

import java.nio.file.Files;
import java.nio.file.Path;
import java.util.List;
import java.util.Random;

import org.junit.jupiter.api.Test;

import itumulator.world.Location;
import itumulator.world.World;

/** Tests for KF3-2a, KF3-3a og KF3-3b: Cordyceps. */
public class CordycepsTest {

    private static Rabbit rabbit(World w, int x, int y, double random) {
        Rabbit rabbit = new Rabbit(Rabbit.ADULT_AGE, new FixedRandom(random));
        w.setTile(new Location(x, y), rabbit);
        return rabbit;
    }

    private static int dist(Location a, int x, int y) {
        return Math.max(Math.abs(a.getX() - x), Math.abs(a.getY() - y));
    }

    private static World load(String... lines) {
        SimulationSetup setup = SimulationSetup.parse(List.of(lines));
        World world = new World(setup.getSize());
        setup.populate(world, new Random(1));
        return world;
    }

    private static long count(World w, Class<?> type, boolean infected) {
        return w.getEntities().keySet().stream()
                .filter(o -> type.isInstance(o) && ((Animal) o).isInfected() == infected).count();
    }

    // ---------------------------------------------------------------- KF3-3b: svampen styrer dyret

    @Test
    public void infectedAnimalSeeksOthersOfTheSameSpecies() {
        World w = new World(10);
        Rabbit infected = rabbit(w, 0, 0, 0.99);
        rabbit(w, 5, 5, 0.99);
        infected.infect();

        infected.act(w);

        assertEquals(4, dist(w.getLocation(infected), 5, 5));
    }

    @Test
    public void infectedAnimalIgnoresOtherSpeciesEvenIfTheyAreCloser() {
        World w = new World(10);
        Rabbit infected = rabbit(w, 0, 0, 0.99);
        w.setTile(new Location(1, 1), new Wolf(0, new FixedRandom(0.99)));
        rabbit(w, 6, 0, 0.99);
        infected.infect();

        infected.act(w);

        assertEquals(5, dist(w.getLocation(infected), 6, 0));
    }

    @Test
    public void infectedAnimalDoesNotEatOrFollowItsNormalBehaviour() {
        World w = new World(5);
        Wolf infected = new Wolf(0, new FixedRandom(0.99));
        w.setTile(new Location(2, 2), infected);
        Rabbit prey = rabbit(w, 2, 3, 0.99);
        infected.infect();
        infected.setEnergy(50);

        infected.act(w);

        assertTrue(w.contains(prey)); // en inficeret ulv jager ikke
    }

    // ---------------------------------------------------------------- KF3-2a: svampen tærer på dyret

    @Test
    public void infectedAnimalLosesMoreEnergyEachStep() {
        World w = new World(5);
        Rabbit infected = rabbit(w, 2, 2, 0.99);
        infected.infect();
        infected.setEnergy(50);

        infected.act(w);

        assertEquals(50 - 1 - Cordyceps.DRAIN, infected.getEnergy());
    }

    @Test
    public void infectedAnimalDiesWhenTheFungusHasConsumedEnough() {
        World w = new World(5);
        Rabbit infected = rabbit(w, 2, 2, 0.99);
        infected.infect();
        infected.setEnergy(2 * (1 + Cordyceps.DRAIN));

        infected.act(w);
        assertTrue(w.contains(infected));
        infected.act(w);
        assertFalse(w.contains(infected));
    }

    @Test
    public void infectedAnimalLeavesNoCarcass() {
        World w = new World(5);
        Rabbit infected = rabbit(w, 2, 2, 0.99);
        infected.infect();
        infected.setEnergy(1);

        infected.act(w);

        assertFalse(w.contains(infected));
        assertNull(w.getTile(new Location(2, 2)));
    }

    @Test
    public void uninfectedAnimalStillLeavesACarcass() {
        World w = new World(5);
        Rabbit healthy = rabbit(w, 2, 2, 0.99);
        healthy.setEnergy(1);
        w.setCurrentLocation(new Location(2, 2));

        healthy.act(w);

        assertInstanceOf(Carcass.class, w.getTile(new Location(2, 2)));
    }

    @Test
    public void biggerAnimalsLiveLongerWithTheFungus() {
        World w = new World(5);
        Rabbit rabbit = rabbit(w, 0, 0, 0.99);
        Bear bear = new Bear(new FixedRandom(0.99), new Location(4, 4));
        w.setTile(new Location(4, 4), bear);
        rabbit.infect();
        bear.infect();

        int rabbitSteps = 0;
        while (w.contains(rabbit) && rabbitSteps < 1000) {
            rabbit.act(w);
            rabbitSteps++;
        }
        int bearSteps = 0;
        while (w.contains(bear) && bearSteps < 1000) {
            bear.act(w);
            bearSteps++;
        }

        assertTrue(bearSteps > rabbitSteps);
    }

    @Test
    public void infectedWolfLeavesItsPackWhenItDies() {
        World w = new World(5);
        Wolf wolf = new Wolf(0, new FixedRandom(0.99));
        w.setTile(new Location(2, 2), wolf);
        WolfPack pack = new WolfPack();
        wolf.joinPack(pack);
        wolf.infect();
        wolf.setEnergy(1);

        wolf.act(w);

        assertFalse(w.contains(wolf));
        assertTrue(pack.getWolves().isEmpty());
    }

    // ---------------------------------------------------------------- KF3-3a: spredning ved værtens død

    @Test
    public void fungusSpreadsToANearbyLivingAnimalWhenTheHostDies() {
        World w = new World(10);
        Rabbit host = rabbit(w, 2, 2, 0.0);
        Rabbit nearby = rabbit(w, 4, 4, 0.99);
        host.infect();
        host.setEnergy(1);

        host.act(w);

        assertTrue(nearby.isInfected());
    }

    @Test
    public void sporesReachFurtherThanTheNeighbouringTiles() {
        assertTrue(Cordyceps.SPORE_RADIUS > 1);
    }

    @Test
    public void fungusDoesNotSpreadBeyondSporeRange() {
        World w = new World(15);
        Rabbit host = rabbit(w, 2, 2, 0.0);
        Rabbit far = rabbit(w, 2 + Cordyceps.SPORE_RADIUS + 1, 2, 0.99);
        host.infect();
        host.setEnergy(1);

        host.act(w);

        assertFalse(far.isInfected());
    }

    @Test
    public void sporesCanMissWhenTheChanceFails() {
        World w = new World(10);
        Rabbit host = rabbit(w, 2, 2, 0.99); // 0.99 er over spredningschancen
        Rabbit nearby = rabbit(w, 3, 3, 0.99);
        host.infect();
        host.setEnergy(1);

        host.act(w);

        assertFalse(nearby.isInfected());
    }

    @Test
    public void fungusOnlySpreadsWhenTheHostDies() {
        World w = new World(10);
        Rabbit host = rabbit(w, 2, 2, 0.0);
        Rabbit neighbour = rabbit(w, 3, 3, 0.99);
        host.infect();

        host.act(w); // værten lever stadig

        assertTrue(w.contains(host));
        assertFalse(neighbour.isInfected());
    }

    @Test
    public void fungusCanSpreadToOtherSpecies() {
        World w = new World(10);
        Rabbit host = rabbit(w, 2, 2, 0.0);
        Wolf wolf = new Wolf(0, new FixedRandom(0.99));
        w.setTile(new Location(3, 3), wolf);
        host.infect();
        host.setEnergy(1);

        host.act(w);

        assertTrue(wolf.isInfected());
    }

    @Test
    public void infectionPassesFromHostToHostUntilNobodyIsLeftNearby() {
        World w = new World(10);
        Rabbit first = rabbit(w, 1, 1, 0.0);
        rabbit(w, 2, 2, 0.0);
        rabbit(w, 3, 3, 0.0);
        first.infect();

        for (int step = 0; step < 100; step++) {
            for (Object o : List.copyOf(w.getEntities().keySet())) {
                if (o instanceof Rabbit r && r.isInfected() && w.contains(r)) {
                    w.setCurrentLocation(w.getLocation(r));
                    r.act(w);
                }
            }
        }

        assertEquals(0, count(w, Rabbit.class, true));
        assertEquals(0, count(w, Carcass.class, false)); // ingen ådsler: alle blev tæret op
    }

    // ---------------------------------------------------------------- udseende

    @Test
    public void infectedAnimalsLookInfected() {
        Rabbit adult = new Rabbit(Rabbit.ADULT_AGE, new Random(1));
        Rabbit young = new Rabbit(0, new Random(1));
        Wolf wolf = new Wolf(Wolf.ADULT_AGE, new Random(1));
        Bear bear = new Bear(new Random(1), new Location(0, 0));
        for (Animal a : List.of(adult, young, wolf, bear)) {
            a.infect();
        }

        assertEquals("rabbit-large-fungi", adult.getInformation().getImageKey());
        assertEquals("rabbit-fungi-small", young.getInformation().getImageKey());
        assertEquals("wolf-fungi", wolf.getInformation().getImageKey());
        assertEquals("bear-fungi", bear.getInformation().getImageKey());
    }

    @Test
    public void healthyAnimalsKeepTheirNormalLook() {
        assertEquals("wolf", new Wolf(Wolf.ADULT_AGE, new Random(1)).getInformation().getImageKey());
        assertEquals("bear", new Bear(new Random(1), new Location(0, 0)).getInformation().getImageKey());
    }

    @Test
    public void allImagesForInfectedAnimalsExist() {
        Path dir = Path.of("resources", "images");
        if (!Files.isDirectory(dir)) {
            return; // testen kan køres fra en anden mappe
        }
        for (String key : List.of("rabbit-large-fungi", "rabbit-fungi-small", "rabbit-fungi-sleeping",
                "rabbit-fungi-small-sleeping", "wolf-fungi", "wolf-fungi-small", "wolf-fungi-sleeping",
                "wolf-fungi-small-sleeping", "bear-fungi")) {
            assertTrue(Files.exists(dir.resolve(key + ".png")), key);
        }
    }

    // ---------------------------------------------------------------- indlæsning

    @Test
    public void infectedAnimalsAreLoadedFromTheFile() {
        World w = load("12", "rabbit 3", "cordyceps rabbit 2", "Cordyceps   Wolf 1-5 ");

        assertEquals(3, count(w, Rabbit.class, false));
        assertEquals(2, count(w, Rabbit.class, true));
        long infectedWolves = count(w, Wolf.class, true);
        assertTrue(infectedWolves >= 1 && infectedWolves <= 5);
        assertEquals(0, count(w, Wolf.class, false));
    }

    @Test
    public void infectedWolvesFromOneLineShareAPack() {
        World w = load("12", "cordyceps wolf 3");

        long packs = w.getEntities().keySet().stream()
                .filter(o -> o instanceof Wolf).map(o -> ((Wolf) o).getPack()).distinct().count();
        assertEquals(1, packs);
    }

    @Test
    public void infectedBearCanHaveATerritoryCentre() {
        World w = load("12", "cordyceps bear 1 (3,5)");

        Bear bear = (Bear) w.getTile(new Location(3, 5));
        assertTrue(bear.isInfected());
        assertEquals(new Location(3, 5), bear.getTerritoryCenter());
    }

    @Test
    public void cordycepsNeedsAKnownAnimal() {
        assertThrows(IllegalArgumentException.class, () -> SimulationSetup.parse(List.of("5", "cordyceps cat 1")));
        assertThrows(IllegalArgumentException.class, () -> SimulationSetup.parse(List.of("5", "cordyceps 1")));
        assertThrows(IllegalArgumentException.class, () -> SimulationSetup.parse(List.of("5", "cordyceps grass 1")));
    }
}
