import static org.junit.jupiter.api.Assertions.*;

import java.util.List;
import java.util.Random;

import org.junit.jupiter.api.Test;

import itumulator.world.Location;
import itumulator.world.World;

/** Tests for K3-1a: ådsler placeres på kortet ud fra input-filen. */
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
}
