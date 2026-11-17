
import static org.junit.jupiter.api.Assertions.*;

import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;

import itumulator.world.Location;
import itumulator.world.World;

public class BurrowTest {
    World w;

    @BeforeEach
    public void setUp() {
        w = new World(3);
    }

    // K1-3b
    @Test
    public void animalsCanStandOnABurrow() {
        Location l = new Location(1, 1);
        Burrow b = new Burrow();
        Rabbit r = new Rabbit();
        w.setTile(l, b);

        w.setTile(l, r);

        assertSame(r, w.getTile(l));
        assertSame(b, w.getNonBlocking(l));
        assertTrue(w.isOnTile(b));
    }

    // K1-2f
    @Test
    public void burrowCanBeSharedByManyRabbits() {
        Burrow b = new Burrow();
        Rabbit r1 = new Rabbit();
        Rabbit r2 = new Rabbit();

        r1.joinBurrow(b);
        r2.joinBurrow(b);

        assertEquals(2, b.getRabbits().size());
        assertSame(b, r1.getBurrow());
        assertSame(b, r2.getBurrow());
    }

    // K1-2f: en kanin er kun knyttet til ét hul
    @Test
    public void rabbitIsOnlyAttachedToOneBurrow() {
        Burrow first = new Burrow();
        Burrow second = new Burrow();
        Rabbit r = new Rabbit();

        r.joinBurrow(first);
        r.joinBurrow(second);

        assertSame(second, r.getBurrow());
        assertTrue(first.getRabbits().isEmpty());
        assertTrue(second.getRabbits().contains(r));
    }
}
