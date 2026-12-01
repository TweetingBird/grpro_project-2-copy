
import static org.junit.jupiter.api.Assertions.*;

import java.nio.file.Files;
import java.nio.file.Path;
import java.util.List;
import java.util.Random;

import org.junit.jupiter.api.Test;

import itumulator.world.Location;
import itumulator.world.World;

public class SimulationSetupTest {

    private static int count(World world, Class<?> type) {
        int n = 0;
        for (Object o : world.getEntities().keySet()) {
            if (type.isInstance(o)) n++;
        }
        return n;
    }

    // ------------------------------------------------ parsing

    @Test
    public void parsesSizeAndExactAmounts() {
        SimulationSetup s = SimulationSetup.parse(List.of("10", "rabbit 3", "grass 7"));

        assertEquals(10, s.getSize());
        assertEquals(List.of(new SimulationSetup.Entry("rabbit", 3, 3), new SimulationSetup.Entry("grass", 7, 7)),
                s.getEntries());
    }

    @Test
    public void parsesRanges() {
        SimulationSetup s = SimulationSetup.parse(List.of("8", "grass 10-20"));

        assertEquals(new SimulationSetup.Entry("grass", 10, 20), s.getEntries().get(0));
    }

    @Test
    public void ignoresBlankLinesExtraSpacesAndCase() {
        SimulationSetup s = SimulationSetup.parse(List.of("﻿ 6 ", "", "  Rabbit   2  ", "", "burrow 1-1"));

        assertEquals(6, s.getSize());
        assertEquals(2, s.getEntries().size());
        assertEquals("rabbit", s.getEntries().get(0).type());
    }

    @Test
    public void fileWithOnlySizeIsValid() {
        SimulationSetup s = SimulationSetup.parse(List.of("4"));

        assertEquals(4, s.getSize());
        assertTrue(s.getEntries().isEmpty());
    }

    @Test
    public void rejectsInvalidFiles() {
        assertThrows(IllegalArgumentException.class, () -> SimulationSetup.parse(List.of()));
        assertThrows(IllegalArgumentException.class, () -> SimulationSetup.parse(List.of("", "  ")));
        assertThrows(IllegalArgumentException.class, () -> SimulationSetup.parse(List.of("0")));
        assertThrows(IllegalArgumentException.class, () -> SimulationSetup.parse(List.of("abc")));
        assertThrows(IllegalArgumentException.class, () -> SimulationSetup.parse(List.of("5", "dragon 3")));
        assertThrows(IllegalArgumentException.class, () -> SimulationSetup.parse(List.of("5", "rabbit")));
        assertThrows(IllegalArgumentException.class, () -> SimulationSetup.parse(List.of("5", "rabbit x")));
        assertThrows(IllegalArgumentException.class, () -> SimulationSetup.parse(List.of("5", "rabbit 1-2-3")));
        assertThrows(IllegalArgumentException.class, () -> SimulationSetup.parse(List.of("5", "rabbit 9-2")));
        assertThrows(IllegalArgumentException.class, () -> SimulationSetup.parse(List.of("5", "rabbit -3")));
    }

    @Test
    public void errorMessageContainsTheLineNumber() {
        IllegalArgumentException e = assertThrows(IllegalArgumentException.class,
                () -> SimulationSetup.parse(List.of("5", "rabbit 2", "dragon 1")));

        assertTrue(e.getMessage().contains("3"));
    }

    @Test
    public void loadsAFileFromDisk() throws Exception {
        Path file = Files.createTempFile("setup", ".txt");
        try {
            Files.write(file, List.of("7", "grass 3-4", "burrow 2"));

            SimulationSetup s = SimulationSetup.load(file);

            assertEquals(7, s.getSize());
            assertEquals(2, s.getEntries().size());
        } finally {
            Files.delete(file);
        }
    }

    // ------------------------------------------------ populate

    // K1-1a, K1-2a, K1-3a
    @Test
    public void placesTheExactAmountOfEachType() {
        SimulationSetup s = SimulationSetup.parse(List.of("10", "grass 12", "rabbit 5", "burrow 3"));
        World w = new World(s.getSize());

        s.populate(w, new Random());

        assertEquals(12, count(w, Grass.class));
        assertEquals(5, count(w, Rabbit.class));
        assertEquals(3, count(w, Burrow.class));
    }

    @Test
    public void placesARandomAmountWithinTheRange() {
        SimulationSetup s = SimulationSetup.parse(List.of("10", "rabbit 2-6"));
        boolean sawDifferentAmounts = false;
        int first = -1;

        for (int i = 0; i < 50; i++) {
            World w = new World(s.getSize());
            s.populate(w, new Random());
            int n = count(w, Rabbit.class);
            assertTrue(n >= 2 && n <= 6, "antal uden for intervallet: " + n);
            if (first < 0) first = n;
            if (n != first) sawDifferentAmounts = true;
        }
        assertTrue(sawDifferentAmounts);
    }

    @Test
    public void everythingIsOnTheMapAndNothingOverlaps() {
        SimulationSetup s = SimulationSetup.parse(List.of("5", "grass 20", "burrow 5", "rabbit 25"));
        World w = new World(s.getSize());

        // 25 pladser: 20 græs + 5 huller fylder alle NonBlocking-lag; 25 kaniner fylder alle blokerende lag.
        assertDoesNotThrow(() -> s.populate(w, new Random()));

        for (Object o : w.getEntities().keySet()) {
            assertTrue(w.isOnTile(o));
        }
    }

    @Test
    public void grassAndBurrowsNeverShareATile() {
        SimulationSetup s = SimulationSetup.parse(List.of("4", "grass 8", "burrow 8"));
        World w = new World(4);

        s.populate(w, new Random());

        assertEquals(8, count(w, Grass.class));
        assertEquals(8, count(w, Burrow.class));
    }

    @Test
    public void throwsWhenThereIsNoRoom() {
        SimulationSetup s = SimulationSetup.parse(List.of("2", "rabbit 5"));
        World w = new World(2);

        assertThrows(IllegalStateException.class, () -> s.populate(w, new Random()));
    }

    @Test
    public void throwsWhenWorldSizeDoesNotMatch() {
        SimulationSetup s = SimulationSetup.parse(List.of("5", "rabbit 1"));

        assertThrows(IllegalArgumentException.class, () -> s.populate(new World(6), new Random()));
    }

    // ------------------------------------------------ de udleverede eksempelfiler

    @Test
    public void allSampleFilesInDataCanBeLoadedAndPopulated() throws Exception {
        Path dir = Path.of("data");
        if (!Files.isDirectory(dir)) return; // testen kan køres fra en anden mappe

        List<Path> txtFiles;
        try (var files = Files.list(dir)) {
            txtFiles = files.filter(p -> p.toString().endsWith(".txt")).toList();
        }
        for (Path f : txtFiles) {
            SimulationSetup s = assertDoesNotThrow(() -> SimulationSetup.load(f), f.toString());
            World w = new World(s.getSize());
            assertDoesNotThrow(() -> s.populate(w, new Random()), f.toString());
        }
    }

    // ------------------------------------------------ bjørne, bær og koordinater (K2-4a, K2-5a, K2-6a)

    @Test
    public void parsesOptionalCoordinate() {
        SimulationSetup s = SimulationSetup.parse(List.of("7", "bear 1 (3,5)", "Bear 5", "berry 2-4 ( 1 , 2 )"));

        assertEquals(new SimulationSetup.Entry("bear", 1, 1, new Location(3, 5)), s.getEntries().get(0));
        assertEquals(new SimulationSetup.Entry("bear", 5, 5), s.getEntries().get(1));
        assertEquals(new Location(1, 2), s.getEntries().get(2).position());
    }

    @Test
    public void rejectsBadCoordinates() {
        assertThrows(IllegalArgumentException.class, () -> SimulationSetup.parse(List.of("7", "bear 1 (7,0)")));
        assertThrows(IllegalArgumentException.class, () -> SimulationSetup.parse(List.of("7", "bear 1 (3)")));
        assertThrows(IllegalArgumentException.class, () -> SimulationSetup.parse(List.of("7", "bear 1 3,5")));
    }

    @Test
    public void bearIsPlacedAtItsCoordinateWhichIsTheTerritoryCentre() {
        SimulationSetup s = SimulationSetup.parse(List.of("7", "bear 1 (3,5)"));
        World w = new World(7);
        s.populate(w, new Random(1));

        Bear bear = (Bear) w.getTile(new Location(3, 5));
        assertEquals(new Location(3, 5), bear.getTerritoryCenter());
    }

    @Test
    public void bearWithoutCoordinateGetsItsStartPlacementAsTerritoryCentre() {
        SimulationSetup s = SimulationSetup.parse(List.of("10", "bear 3"));
        World w = new World(10);
        s.populate(w, new Random(1));

        assertEquals(3, count(w, Bear.class));
        for (Object o : w.getEntities().keySet()) {
            if (o instanceof Bear bear) {
                assertEquals(w.getLocation(bear), bear.getTerritoryCenter());
            }
        }
    }

    @Test
    public void severalBearsOnOneCoordinateShareTheTerritoryButNotTheTile() {
        SimulationSetup s = SimulationSetup.parse(List.of("10", "bear 2 (4,4)"));
        World w = new World(10);
        s.populate(w, new Random(1));

        assertEquals(2, count(w, Bear.class));
        for (Object o : w.getEntities().keySet()) {
            if (o instanceof Bear bear) {
                assertEquals(new Location(4, 4), bear.getTerritoryCenter());
            }
        }
    }

    @Test
    public void berryBushesAreNonBlockingAndCanShareTilesWithAnimals() {
        SimulationSetup s = SimulationSetup.parse(List.of("3", "berry 9", "rabbit 9"));
        World w = new World(3);
        s.populate(w, new Random(1));

        assertEquals(9, count(w, BerryBush.class));
        assertEquals(9, count(w, Rabbit.class));
    }
}
