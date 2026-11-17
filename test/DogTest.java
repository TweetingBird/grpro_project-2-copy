
import static org.junit.jupiter.api.Assertions.*;

import java.util.ArrayList;
import java.util.List;

import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;

import itumulator.world.Location;
import itumulator.world.World;

public class DogTest {
    World w;

    @BeforeEach
    public void setUp() {
        w = new World(6);
    }

    private static boolean isAdjacent(Location a, Location b) {
        int dx = Math.abs(a.getX() - b.getX());
        int dy = Math.abs(a.getY() - b.getY());
        return dx <= 1 && dy <= 1 && (dx + dy) > 0;
    }

    @Test
    public void newDogIsPlacedNextToOwnerAndBothReferToEachOther() {
        Person p = new Person();
        w.setTile(new Location(2, 2), p);

        assertTrue(p.adoptDog(w));

        Dog d = p.getDog();
        assertNotNull(d);
        assertSame(p, d.getOwner());
        assertTrue(isAdjacent(w.getLocation(p), w.getLocation(d)));
    }

    // Opgave 8a
    @Test
    public void dogIsAlwaysNextToOwnerAfterSimulationStep() {
        // Flere personer med hunde i en lille verden, så de også kommer i vejen for hinanden.
        List<Person> persons = new ArrayList<>();
        Location[] starts = { new Location(0, 0), new Location(5, 5), new Location(0, 5),
                new Location(5, 0), new Location(2, 2), new Location(3, 4) };
        for (Location l : starts) {
            Person p = new Person();
            w.setTile(l, p);
            assertTrue(p.adoptDog(w));
            persons.add(p);
        }

        for (int step = 0; step < 500; step++) {
            w.setDay(); // hold det dag, så ingen forsvinder undervejs
            TestSimulation.simulate(w);

            for (Person p : persons) {
                Location pl = w.getLocation(p);
                Location dl = w.getLocation(p.getDog());
                assertTrue(isAdjacent(pl, dl),
                        "Trin " + step + ": hund på " + dl + " er ikke ved siden af ejer på " + pl);
            }
        }
    }

    // Opgave 7b
    @Test
    public void dogDisappearsWithOwnerAtNight() {
        Person p = new Person();
        w.setTile(new Location(2, 2), p);
        p.adoptDog(w);
        Dog d = p.getDog();

        w.setNight();
        w.setCurrentLocation(w.getLocation(p));
        p.act(w);

        assertFalse(w.contains(p));
        assertFalse(w.contains(d));
    }

    @Test
    public void dogWithoutOwnerDeletesItself() {
        Person p = new Person();
        w.setTile(new Location(2, 2), p);
        p.adoptDog(w);
        Dog d = p.getDog();

        w.delete(p); // ejeren forsvinder uden selv at rydde op
        w.setCurrentLocation(w.getLocation(d));
        d.act(w);

        assertFalse(w.contains(d));
    }
}
