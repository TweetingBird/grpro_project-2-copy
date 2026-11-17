
import static org.junit.jupiter.api.Assertions.*;

import org.junit.jupiter.api.AfterEach;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;

import itumulator.world.Location;
import itumulator.world.World;

public class PersonTest {
    World w;

    @BeforeEach
    public void setUp() {
        w = new World(2);
    }

    @AfterEach
    public void tearDown() {
        w = null;
    }

    @Test
    public void personMovesDuringDay() {
        Person p = new Person();
        Location l = new Location(0, 0);
        w.setDay();
        w.setCurrentLocation(l);
        w.setTile(l, p);

        p.act(w);

        Location n = w.getLocation(p);
        assertNotNull(n);
        assertNotEquals(l, n);
        // Det gamle felt er enten tomt eller optaget af personens nye hund.
        Object old = w.getTile(l);
        assertTrue(old == null || old == p.getDog());
    }

    // Opgave 1
    @Test
    public void personIsDeletedAtNight() {
        Person p = new Person();
        Location l = new Location(0, 0);
        w.setNight();
        w.setCurrentLocation(l);
        w.setTile(l, p);

        p.act(w);

        assertFalse(w.contains(p));
        assertNull(w.getTile(l));
    }

    // Opgave 3
    @Test
    public void personStaysWhenNoEmptyTiles() {
        Person p = new Person();
        Location l = new Location(0, 0);
        w.setDay();
        w.setTile(l, p);
        w.setTile(new Location(0, 1), new Person());
        w.setTile(new Location(1, 0), new Person());
        w.setTile(new Location(1, 1), new Person());
        w.setCurrentLocation(l);

        assertDoesNotThrow(() -> p.act(w));

        assertEquals(l, w.getLocation(p));
        assertFalse(p.hasDog()); // der er heller ikke plads til en hund
    }

    @Test
    public void personCannotGetTwoDogs() {
        Person p = new Person();
        w.setTile(new Location(0, 0), p);

        assertTrue(p.adoptDog(w));
        assertFalse(p.adoptDog(w));
        assertThrows(IllegalStateException.class, () -> new Dog(p));
    }

    // Opgave 8c
    @Test
    public void dogsAreCreatedWithCorrectProbability() {
        int trials = 10000;
        int dogs = 0;

        for (int i = 0; i < trials; i++) {
            World world = new World(2);
            Person p = new Person();
            Location l = new Location(0, 0);
            world.setDay();
            world.setTile(l, p);
            world.setCurrentLocation(l);

            p.act(world); // ét trin: personen har præcis én chance for at få en hund

            if (p.hasDog()) dogs++;
        }

        // Forventet antal er trials * DOG_CHANCE = 1000 med en standardafvigelse på 30.
        // Vi accepterer +/- 150 (5 standardafvigelser), så testen i praksis aldrig fejler tilfældigt.
        double expected = trials * Person.DOG_CHANCE;
        assertEquals(expected, dogs, 150);
    }
}
