import static org.junit.jupiter.api.Assertions.*;

import java.util.List;
import java.util.Random;

import org.junit.jupiter.api.Test;

import itumulator.world.Location;
import itumulator.world.World;

/** Tests for K3-2a (svamp i ådsler) og K3-2b (svampens spredning og død). */
public class FungusTest {

    private static final Location HERE = new Location(2, 2);

    private static Carcass carcassAt(World w, Location l, int meat, boolean fungus) {
        Carcass carcass = new Carcass(meat, fungus);
        w.setTile(l, carcass);
        return carcass;
    }

    private static Fungus fungusAt(World w, Location l, int size, double chance) {
        Fungus fungus = new Fungus(size, new FixedRandom(chance));
        w.setTile(l, fungus);
        return fungus;
    }

    private static void act(World w, Object o, int steps) {
        for (int i = 0; i < steps && w.contains(o); i++) {
            w.setCurrentLocation(w.getLocation(o));
            ((itumulator.simulator.Actor) o).act(w);
        }
    }

    // ---------------------------------------------------------------- K3-2a

    @Test
    public void carcassWithFungusLeavesAFungusWhenItDecays() {
        World w = new World(5);
        Carcass carcass = carcassAt(w, HERE, 60, true);

        act(w, carcass, Carcass.DECAY_TIME);

        assertFalse(w.contains(carcass));
        assertInstanceOf(Fungus.class, w.getTile(HERE));
    }

    @Test
    public void carcassWithoutFungusLeavesNothing() {
        World w = new World(5);
        Carcass carcass = carcassAt(w, HERE, 60, false);

        act(w, carcass, Carcass.DECAY_TIME);

        assertFalse(w.contains(carcass));
        assertNull(w.getTile(HERE));
    }

    @Test
    public void fungusAlsoAppearsWhenTheCarcassIsEatenUp() {
        World w = new World(5);
        Carcass carcass = carcassAt(w, HERE, 30, true);

        carcass.eat(w, 100);

        assertFalse(w.contains(carcass));
        assertInstanceOf(Fungus.class, w.getTile(HERE));
    }

    @Test
    public void fungusInsideACarcassCannotBeSeenOnTheMap() {
        assertEquals(new Carcass(60, false).getInformation().getImageKey(),
                new Carcass(60, true).getInformation().getImageKey());
    }

    @Test
    public void fungusFromTheInputFileComesOutOfTheCarcass() {
        SimulationSetup setup = SimulationSetup.parse(List.of("5", "carcass fungi 1 (2,2)"));
        World w = new World(5);
        setup.populate(w, new Random(1));

        act(w, w.getTile(HERE), Carcass.DECAY_TIME);

        assertInstanceOf(Fungus.class, w.getTile(HERE));
    }

    @Test
    public void fungusIsVisibleAndBiggerCarcassGivesBiggerImage() {
        assertEquals("fungi", new Fungus(150).getInformation().getImageKey());
        assertEquals("fungi-small", new Fungus(20).getInformation().getImageKey());
    }

    // ---------------------------------------------------------------- K3-2b

    @Test
    public void fungusSpreadsToACarcassWithinSporeRange() {
        World w = new World(10);
        fungusAt(w, new Location(0, 0), 60, 0.0);
        Carcass target = carcassAt(w, new Location(Fungus.SPORE_RADIUS, Fungus.SPORE_RADIUS), 60, false);

        act(w, w.getTile(new Location(0, 0)), 1);

        assertTrue(target.hasFungus());
    }

    @Test
    public void sporesReachFurtherThanTheNeighbouringTiles() {
        assertTrue(Fungus.SPORE_RADIUS > 1);
    }

    @Test
    public void fungusDoesNotReachACarcassOutsideSporeRange() {
        World w = new World(10);
        Fungus fungus = fungusAt(w, new Location(0, 0), 60, 0.0);
        Carcass far = carcassAt(w, new Location(Fungus.SPORE_RADIUS + 1, 0), 60, false);

        act(w, fungus, 1);

        assertFalse(far.hasFungus());
        assertEquals(Fungus.lifetimeFor(60) - 1, fungus.getRemaining()); // ingen at sprede sig til: tæller ned
    }

    @Test
    public void fungusWithoutCarcassesNearbyDiesAfterItsLifetime() {
        World w = new World(5);
        Fungus fungus = fungusAt(w, HERE, 60, 0.0);

        act(w, fungus, Fungus.lifetimeFor(60) - 1);
        assertTrue(w.contains(fungus));

        act(w, fungus, 1);
        assertFalse(w.contains(fungus));
    }

    // ---------------------------------------------------------------- KF3-1a

    @Test
    public void grassGrowsWhereTheFungusDied() {
        World w = new World(5);
        Fungus fungus = fungusAt(w, HERE, 60, 0.0);

        act(w, fungus, Fungus.lifetimeFor(60));

        assertFalse(w.contains(fungus));
        assertInstanceOf(Grass.class, w.getTile(HERE));
    }

    @Test
    public void noGrassWhileTheFungusIsAlive() {
        World w = new World(5);
        Fungus fungus = fungusAt(w, HERE, 60, 0.0);

        act(w, fungus, Fungus.lifetimeFor(60) - 1);

        assertTrue(w.contains(fungus));
        assertFalse(w.containsNonBlocking(HERE));
    }

    @Test
    public void existingNonBlockingElementIsNotReplacedByGrass() {
        World w = new World(5);
        Burrow burrow = new Burrow();
        w.setTile(HERE, burrow);
        Fungus fungus = fungusAt(w, HERE, 60, 0.0);

        act(w, fungus, Fungus.lifetimeFor(60));

        assertFalse(w.contains(fungus));
        assertSame(burrow, w.getNonBlocking(HERE));
    }

    @Test
    public void wholeCycleFromCarcassToFungusToGrass() {
        World w = new World(5);
        Carcass carcass = carcassAt(w, HERE, 60, true);

        act(w, carcass, Carcass.DECAY_TIME);
        act(w, w.getTile(HERE), Fungus.lifetimeFor(60));

        assertInstanceOf(Grass.class, w.getTile(HERE));
    }

    @Test
    public void biggerCarcassGivesAFungusThatLivesLonger() {
        assertTrue(Fungus.lifetimeFor(150) > Fungus.lifetimeFor(60));
        assertTrue(Fungus.lifetimeFor(60) > Fungus.lifetimeFor(20));
        assertEquals(Fungus.MIN_LIFETIME, Fungus.lifetimeFor(0));
    }

    @Test
    public void fungusSurvivesAsLongAsThereAreCarcassesToSpreadTo() {
        World w = new World(5);
        Fungus fungus = fungusAt(w, HERE, 20, 0.99); // sporerne rammer aldrig, men der er et ådsel i nærheden
        carcassAt(w, new Location(3, 3), 60, false);

        act(w, fungus, 3 * Fungus.lifetimeFor(20));

        assertTrue(w.contains(fungus));
    }

    @Test
    public void carcassAlreadyHavingFungusIsNotATarget() {
        World w = new World(5);
        Fungus fungus = fungusAt(w, HERE, 60, 0.0);
        carcassAt(w, new Location(3, 3), 60, true);

        act(w, fungus, 1);

        assertEquals(Fungus.lifetimeFor(60) - 1, fungus.getRemaining());
    }

    @Test
    public void fungusSpreadsFromCarcassToCarcassAndLeavesNewFungi() {
        World w = new World(10);
        Fungus first = fungusAt(w, new Location(0, 0), 60, 0.0);
        Carcass second = carcassAt(w, new Location(2, 2), 60, false);

        act(w, first, 1); // inficerer det andet ådsel
        act(w, second, Carcass.DECAY_TIME); // og det efterlader selv en svamp

        assertInstanceOf(Fungus.class, w.getTile(new Location(2, 2)));
    }

    @Test
    public void fungusIsBlockingSoItDoesNotShareATileWithAnAnimal() {
        World w = new World(5);
        fungusAt(w, HERE, 60, 0.0);

        assertThrows(Exception.class, () -> w.setTile(HERE, new Rabbit()));
    }
}
