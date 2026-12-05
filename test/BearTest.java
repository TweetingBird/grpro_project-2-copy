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

        // Kaninen dræbes og efterlader et ådsel, som bjørnen spiser i næste trin (K3-1b)
        assertFalse(world.contains(rabbit));
        Carcass carcass = (Carcass) world.getTile(rabbitLoc);
        assertEquals(99, bear.getEnergy());

        bear.act(world);

        assertEquals(99 - 1 + 20, bear.getEnergy()); // en kaninunge giver 20 kød
        assertFalse(world.contains(carcass)); // alt kødet er spist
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

    @Test
    public void testBearEatsRipeBerries() {
        World world = new World(10);
        Location location = new Location(5, 5);
        BerryBush bush = new BerryBush();
        Bear bear = new Bear(new Random(42), location);
        bear.setEnergy(100);

        // Busken og bjørnen kan være på samme felt.
        world.setTile(location, bush);
        world.setTile(location, bear);

        bear.act(world);

        // Bjørnen bruger 1 energi på trinnet og får 15 fra bærrene.
        assertEquals(114, bear.getEnergy());
        assertFalse(bush.hasBerries());
    }

    @Test
    public void testBearMovesTowardRipeBerryBush() {
        World world = new World(15);
        Location bearLocation = new Location(5, 5);
        Location bushLocation = new Location(5, 8);
        Bear bear = new Bear(new Random(42), bearLocation);
        bear.setEnergy(100);

        world.setTile(bearLocation, bear);
        world.setTile(bushLocation, new BerryBush());

        bear.act(world);

        Location newLocation = world.getLocation(bear);
        int distance = Math.max(
                Math.abs(newLocation.getX() - bushLocation.getX()),
                Math.abs(newLocation.getY() - bushLocation.getY()));

        // Bjørnen tager ét skridt nærmere bærbusken.
        assertEquals(2, distance);
    }

    @Test
    public void testBerryBushRegrowsAfterBeingHarvested() {
        World world = new World(5);
        BerryBush bush = new BerryBush();
        world.setTile(new Location(2, 2), bush);

        assertEquals(BerryBush.ENERGY_PER_HARVEST, bush.harvestBerries());
        assertFalse(bush.hasBerries());

        // Busken får et act-kald pr. simulationstrin, indtil bærrene gror igen.
        for (int i = 0; i < BerryBush.REGROW_TIME; i++) {
            bush.act(world);
        }

        assertTrue(bush.hasBerries());
    }
}
