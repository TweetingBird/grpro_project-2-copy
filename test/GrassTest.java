
import static org.junit.jupiter.api.Assertions.*;

import java.util.Random;

import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;

import itumulator.world.Location;
import itumulator.world.World;

public class GrassTest {
    World w;

    @BeforeEach
    public void setUp() {
        w = new World(3);
    }

    private static int count(World world, Class<?> type) {
        int n = 0;
        for (Object o : world.getEntities().keySet()) {
            if (type.isInstance(o)) n++;
        }
        return n;
    }

    // K1-1b
    @Test
    public void grassSpreadsToAnAdjacentTile() {
        Location l = new Location(1, 1);
        Grass g = new Grass(new FixedRandom(0)); // 0 < SPREAD_CHANCE: spreder altid
        w.setTile(l, g);

        g.act(w);

        assertEquals(2, count(w, Grass.class));
        int found = 0;
        for (Location n : w.getSurroundingTiles(l)) {
            if (w.getNonBlocking(n) instanceof Grass) found++;
        }
        assertEquals(1, found);
    }

    @Test
    public void grassDoesNotSpreadWhenChanceMisses() {
        Grass g = new Grass(new FixedRandom(0.99));
        w.setTile(new Location(1, 1), g);

        g.act(w);

        assertEquals(1, count(w, Grass.class));
    }

    @Test
    public void grassDoesNotSpreadOntoGrassOrBurrows() {
        World small = new World(2);
        Grass g = new Grass(new FixedRandom(0));
        small.setTile(new Location(0, 0), g);
        small.setTile(new Location(1, 0), new Grass());
        Burrow b = new Burrow();
        small.setTile(new Location(0, 1), b);

        g.act(small); // eneste frie felt er (1,1)

        assertTrue(small.getNonBlocking(new Location(1, 1)) instanceof Grass);
        assertSame(b, small.getNonBlocking(new Location(0, 1)));
        assertEquals(3, count(small, Grass.class));
    }

    @Test
    public void grassDoesNotSpreadWhenNoRoom() {
        World small = new World(2);
        Grass g = new Grass(new FixedRandom(0));
        small.setTile(new Location(0, 0), g);
        small.setTile(new Location(0, 1), new Grass());
        small.setTile(new Location(1, 0), new Grass());
        small.setTile(new Location(1, 1), new Grass());

        assertDoesNotThrow(() -> g.act(small));

        assertEquals(4, count(small, Grass.class));
    }

    // K1-1c
    @Test
    public void animalsCanStandOnGrassWithoutAffectingIt() {
        Location l = new Location(1, 1);
        Grass g = new Grass();
        Rabbit rabbit = new Rabbit();
        w.setTile(l, g);

        w.setTile(l, rabbit);

        assertSame(rabbit, w.getTile(l));
        assertSame(g, w.getNonBlocking(l));
        assertTrue(w.contains(g));
        assertTrue(w.isOnTile(g));
    }

    @Test
    public void grassSpreadsOverTimeInASimulation() {
        World big = new World(5);
        Random r = new Random(1);
        big.setTile(new Location(2, 2), new Grass(r));

        for (int i = 0; i < 300; i++) {
            TestSimulation.simulate(big);
        }

        assertTrue(count(big, Grass.class) > 1);
        assertTrue(count(big, Grass.class) <= 25);
    }
}
