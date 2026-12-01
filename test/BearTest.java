import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertTrue;

import java.util.Random;

import org.junit.jupiter.api.Test;

import itumulator.world.Location;
import itumulator.world.World;

// Test for Bear (K2-4b og K2-5a).
public class BearTest {
@Test
    public void testIsWithinTerritory() {
        Location center = new Location(5, 5);
        Bear bear = new Bear(new Random(42), center);

        // Radius er 5, så (10, 5) er lige på grænsen (5 skridt væk)
        assertTrue(bear.isWithinTerritory(new Location(10, 5)));
        // (11, 5) er 6 skridt væk og dermed uden for territoriet
        assertFalse(bear.isWithinTerritory(new Location(11, 5)));
    }

    @Test
    public void testBearReturnsToTerritory() {
        World world = new World(15);
        Location center = new Location(5, 5);
        Location outside = new Location(12, 5); // 7 skridt væk (uden for territoriet)
        Bear bear = new Bear(new Random(42), center);
        world.setTile(outside, bear);

        bear.act(world);

        // Afstand tælles diagonalt, så (11,4), (11,5) og (11,6) er alle ét skridt tættere på centrum,
        // og bjørnen vælger tilfældigt mellem dem. Derfor tjekkes afstanden, ikke det præcise felt.
        Location newLoc = world.getLocation(bear);
        int distance = Math.max(Math.abs(newLoc.getX() - center.getX()), Math.abs(newLoc.getY() - center.getY()));
        assertEquals(6, distance);
    }

    @Test
    public void testBearHuntsAdjacentRabbit() {
        World world = new World(10);
        Location center = new Location(5, 5);
        Location rabbitLoc = new Location(5, 6);

        Bear bear = new Bear(new Random(42), center);
        bear.setEnergy(100); // Gør bjørnen sulten (under maxEnergy = 200)
        Rabbit rabbit = new Rabbit(10, new Random(42));

        world.setTile(center, bear);
        world.setTile(rabbitLoc, rabbit);

        bear.act(world);

        // Kaninen skal være død/fjernet fra verdenen
        assertFalse(world.contains(rabbit));
        // Bjørnen har brugt 1 energi på trinnet og fået +60 for kødet (100 - 1 + 60 = 159)
        assertEquals(159, bear.getEnergy());
        // Bjørnen rykker ind på kaninens felt
        assertEquals(rabbitLoc, world.getLocation(bear));
    }

    @Test
    public void testBearMovesTowardPreyInTerritory() {
        World world = new World(15);
        Location center = new Location(5, 5);
        Location rabbitLoc = new Location(5, 8); // 3 skridt væk (stadig inden for territoriet)

        Bear bear = new Bear(new Random(42), center);
        bear.setEnergy(100);
        Rabbit rabbit = new Rabbit(10, new Random(42));

        world.setTile(center, bear);
        world.setTile(rabbitLoc, rabbit);

        bear.act(world);

        // Bjørnen skal have taget ét skridt tættere på kaninen
        assertEquals(new Location(5, 6), world.getLocation(bear));
    }

    @Test
    public void testBearIgnoresPreyOutsideTerritory() {
        World world = new World(20);
        Location center = new Location(5, 5);
        Location farRabbitLoc = new Location(15, 15); // Langt uden for territoriet

        Bear bear = new Bear(new Random(42), center);
        bear.setEnergy(100);
        Rabbit rabbit = new Rabbit(10, new Random(42));

        world.setTile(center, bear);
        world.setTile(farRabbitLoc, rabbit);

        bear.act(world);

        // Bjørnen må ikke jage kaninen uden for sit territorium, så den bliver inden for territoriet
        assertTrue(bear.isWithinTerritory(world.getLocation(bear)));
    }
}
