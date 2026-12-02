
import static org.junit.jupiter.api.Assertions.*;

import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;

import itumulator.world.Location;
import itumulator.world.World;

public class RabbitTest {
    World w;

    @BeforeEach
    public void setUp() {
        w = new World(5);
        w.setDay();
    }

    /** Sætter tiden til et bestemt trin i døgnet (0-9 er dag, 10-19 er nat). */
    private void setTime(int t) {
        w.setDay();
        for (int i = 0; i < t; i++) w.step();
    }

    private static final int EVENING = 8;
    private static final int NIGHT = 12;

    private int count(Class<?> type) {
        int n = 0;
        for (Object o : w.getEntities().keySet()) {
            if (type.isInstance(o)) n++;
        }
        return n;
    }

    private static int distance(Location a, Location b) {
        return Math.max(Math.abs(a.getX() - b.getX()), Math.abs(a.getY() - b.getY()));
    }

    // ------------------------------------------------ K1-2a/b: placering og død

    @Test
    public void rabbitCanBePlacedOnTheMap() {
        Rabbit r = new Rabbit();
        Location l = new Location(2, 2);

        w.setTile(l, r);

        assertSame(r, w.getTile(l));
    }

    @Test
    public void rabbitDiesOfOldAgeAndIsRemovedFromTheWorld() {
        Rabbit r = new Rabbit(Rabbit.MAX_AGE, new FixedRandom(0.99));
        Location l = new Location(2, 2);
        w.setTile(l, r);

        r.act(w);

        assertFalse(w.contains(r));
        assertInstanceOf(Carcass.class, w.getTile(l)); // K3-1b: kaninen efterlader et ådsel
    }

    // ------------------------------------------------ K1-2c: mad

    @Test
    public void rabbitEatsTheGrassItStandsOn() {
        Location l = new Location(2, 2);
        Grass g = new Grass();
        Rabbit r = new Rabbit(0, new FixedRandom(0.99));
        w.setTile(l, g);
        w.setTile(l, r);
        r.setEnergy(10);

        r.act(w);

        assertFalse(w.contains(g));
        assertEquals(10 - 1 + Rabbit.ENERGY_PER_GRASS, r.getEnergy());
        assertSame(r, w.getTile(l));
    }

    @Test
    public void energyNeverExceedsTheMaximum() {
        Location l = new Location(2, 2);
        Rabbit r = new Rabbit(0, new FixedRandom(0.99));
        w.setTile(l, new Grass());
        w.setTile(l, r);
        r.setEnergy(r.maxEnergy() - 5);

        r.act(w);

        assertEquals(r.maxEnergy(), r.getEnergy());
    }

    @Test
    public void hungryRabbitWalksToNearbyGrass() {
        Rabbit r = new Rabbit(0, new FixedRandom(0.99));
        w.setTile(new Location(0, 0), r);
        w.setTile(new Location(1, 1), new Grass());
        r.setEnergy(30);

        r.act(w);

        assertEquals(new Location(1, 1), w.getLocation(r));
    }

    @Test
    public void rabbitWithoutFoodDies() {
        Location l = new Location(2, 2);
        Rabbit r = new Rabbit(0, new FixedRandom(0.99));
        w.setTile(l, r);
        r.setEnergy(1);

        r.act(w);

        assertFalse(w.contains(r));
        assertInstanceOf(Carcass.class, w.getTile(l)); // K3-1b: kaninen efterlader et ådsel
    }

    // ------------------------------------------------ K1-2d: alder og energi

    @Test
    public void ageDeterminesMaximumEnergy() {
        Rabbit newborn = new Rabbit(0, new FixedRandom(0));
        Rabbit middle = new Rabbit(100, new FixedRandom(0));
        Rabbit oldest = new Rabbit(Rabbit.MAX_AGE, new FixedRandom(0));

        assertEquals(Rabbit.MAX_ENERGY, newborn.maxEnergy());
        assertTrue(middle.maxEnergy() < newborn.maxEnergy());
        assertTrue(oldest.maxEnergy() < middle.maxEnergy());
        assertEquals(Rabbit.MIN_MAX_ENERGY, oldest.maxEnergy());
    }

    @Test
    public void newRabbitStartsWithMaximumEnergyForItsAge() {
        Rabbit r = new Rabbit(100, new FixedRandom(0));

        assertEquals(r.maxEnergy(), r.getEnergy());
    }

    @Test
    public void energyIsCappedAsTheRabbitAges() {
        Rabbit r = new Rabbit(0, new FixedRandom(0.99));
        w.setTile(new Location(2, 2), r);
        int before = r.getEnergy();

        for (int i = 0; i < 100; i++) {
            r.act(w);
            if (w.contains(r)) {
                assertTrue(r.getEnergy() <= r.maxEnergy());
            }
        }
        assertTrue(r.maxEnergy() < before);
    }

    // ------------------------------------------------ K1-2e: reproduktion

    @Test
    public void adultRabbitCanReproduce() {
        Location l = new Location(2, 2);
        Rabbit parent = new Rabbit(Rabbit.ADULT_AGE, new FixedRandom(0)); // chancen rammer altid
        w.setTile(l, parent);

        parent.act(w);

        assertEquals(2, count(Rabbit.class));
        assertTrue(parent.getEnergy() < parent.maxEnergy() - Rabbit.REPRODUCTION_COST + 1);
        for (Object o : w.getEntities().keySet()) {
            if (o instanceof Rabbit child && child != parent) {
                assertEquals(0, child.getAge());
                assertEquals(Rabbit.REPRODUCTION_COST, child.getEnergy());
                assertEquals(1, distance(l, w.getLocation(child)));
            }
        }
    }

    @Test
    public void youngRabbitDoesNotReproduce() {
        Rabbit r = new Rabbit(5, new FixedRandom(0));
        w.setTile(new Location(2, 2), r);

        r.act(w);

        assertEquals(1, count(Rabbit.class));
    }

    @Test
    public void rabbitDoesNotReproduceWithoutRoom() {
        World small = new World(2);
        Rabbit parent = new Rabbit(Rabbit.ADULT_AGE, new FixedRandom(0));
        small.setTile(new Location(0, 0), parent);
        small.setTile(new Location(0, 1), new Rabbit());
        small.setTile(new Location(1, 0), new Rabbit());
        small.setTile(new Location(1, 1), new Rabbit());
        small.setDay();

        assertDoesNotThrow(() -> parent.act(small));

        assertEquals(4, small.getEntities().size());
    }

    @Test
    public void childInheritsTheParentsBurrow() {
        Location l = new Location(2, 2);
        Burrow b = new Burrow();
        Rabbit parent = new Rabbit(Rabbit.ADULT_AGE, new FixedRandom(0));
        w.setTile(new Location(0, 0), b);
        w.setTile(l, parent);
        parent.joinBurrow(b);

        parent.act(w);

        assertEquals(2, b.getRabbits().size());
    }

    // ------------------------------------------------ K1-2f: grave og dele huller

    @Test
    public void rabbitDigsABurrowInTheEvening() {
        Location l = new Location(2, 2);
        Rabbit r = new Rabbit(0, new FixedRandom(0.99));
        w.setTile(l, r);
        setTime(EVENING);

        r.act(w);

        assertNotNull(r.getBurrow());
        assertSame(r.getBurrow(), w.getNonBlocking(l));
        assertTrue(r.getBurrow().getRabbits().contains(r));
        assertSame(r, w.getTile(l)); // kaninen står på sit nye hul
    }

    @Test
    public void rabbitCannotDigWhereThereIsGrass() {
        Location l = new Location(2, 2);
        Grass g = new Grass();
        Rabbit r = new Rabbit(0, new FixedRandom(0.99));
        w.setTile(l, g);
        w.setTile(l, r);
        setTime(EVENING);

        r.act(w);

        assertNull(r.getBurrow());
        assertEquals(0, count(Burrow.class));
        assertTrue(w.contains(g)); // græsset er urørt
        assertTrue(w.isOnTile(g));
    }

    @Test
    public void rabbitCanShareAnExistingBurrow() {
        Burrow b = new Burrow();
        Rabbit r = new Rabbit(0, new FixedRandom(0)); // 0 < SHARE_BURROW_CHANCE: deler
        w.setTile(new Location(4, 4), b);
        w.setTile(new Location(0, 0), r);
        setTime(EVENING);

        r.act(w);

        assertSame(b, r.getBurrow());
        assertEquals(1, count(Burrow.class));
        assertEquals(3, distance(w.getLocation(r), new Location(4, 4))); // og er gået mod hullet
    }

    // ------------------------------------------------ K1-2g: aften, nat og morgen

    @Test
    public void rabbitWalksTowardsItsBurrowAtNight() {
        Burrow b = new Burrow();
        Rabbit r = new Rabbit(0, new FixedRandom(0.99));
        w.setTile(new Location(4, 4), b);
        w.setTile(new Location(0, 0), r);
        r.joinBurrow(b);
        setTime(NIGHT);

        r.act(w);

        assertEquals(3, distance(w.getLocation(r), new Location(4, 4)));
    }

    @Test
    public void rabbitReachesItsBurrowAndSleeps() {
        Burrow b = new Burrow();
        Rabbit r = new Rabbit(0, new FixedRandom(0.99));
        w.setTile(new Location(4, 4), b);
        w.setTile(new Location(0, 0), r);
        r.joinBurrow(b);
        setTime(NIGHT);

        for (int i = 0; i < 10 && !r.isInBurrow(); i++) {
            r.act(w);
        }

        assertTrue(r.isInBurrow());
        assertTrue(w.contains(r)); // stadig i verdenen ...
        assertFalse(w.isOnTile(r)); // ... men ikke på kortet
        assertTrue(w.isTileEmpty(new Location(4, 4)));
    }

    @Test
    public void sleepingRabbitDoesNotLoseEnergy() {
        Location l = new Location(2, 2);
        Burrow b = new Burrow();
        Rabbit r = new Rabbit(0, new FixedRandom(0.99));
        w.setTile(l, b);
        w.setTile(l, r);
        r.joinBurrow(b);
        setTime(NIGHT);
        r.act(w); // går i seng
        int energy = r.getEnergy();

        for (int i = 0; i < 5; i++) r.act(w);

        assertEquals(energy, r.getEnergy());
    }

    @Test
    public void rabbitAppearsAtItsBurrowInTheMorning() {
        Location l = new Location(2, 2);
        Burrow b = new Burrow();
        Rabbit r = new Rabbit(0, new FixedRandom(0.99));
        w.setTile(l, b);
        w.setTile(l, r);
        r.joinBurrow(b);
        setTime(NIGHT);
        r.act(w);
        assertTrue(r.isInBurrow());

        setTime(0);
        r.act(w);

        assertFalse(r.isInBurrow());
        assertEquals(l, w.getLocation(r));
    }

    @Test
    public void rabbitAppearsNextToTheBurrowIfItIsOccupied() {
        Location l = new Location(2, 2);
        Burrow b = new Burrow();
        Rabbit sleeper = new Rabbit(0, new FixedRandom(0.99));
        w.setTile(l, b);
        w.setTile(l, sleeper);
        sleeper.joinBurrow(b);
        setTime(NIGHT);
        sleeper.act(w);
        w.setTile(l, new Rabbit()); // en anden kanin står nu på hullet

        setTime(0);
        sleeper.act(w);

        assertFalse(sleeper.isInBurrow());
        assertEquals(1, distance(l, w.getLocation(sleeper)));
    }

    @Test
    public void dyingRabbitLeavesItsBurrow() {
        Burrow b = new Burrow();
        Rabbit r = new Rabbit(0, new FixedRandom(0.99));
        w.setTile(new Location(0, 0), b);
        w.setTile(new Location(2, 2), r);
        r.joinBurrow(b);
        r.setEnergy(1);

        r.act(w);

        assertFalse(w.contains(r));
        assertTrue(b.getRabbits().isEmpty());
    }

    @Test
    public void rabbitshide() {
        Burrow burrow = new Burrow();
        Rabbit doomed = new Rabbit(0, new FixedRandom(0.99));
        Rabbit survivor = new Rabbit(0, new FixedRandom(0.99));
        w.setTile(new Location(2, 2), burrow);
        w.setTile(new Location(0, 0), doomed);
        w.setTile(new Location(2, 0), survivor);
        survivor.joinBurrow(burrow);
        doomed.setEnergy(1);

        doomed.act(w);

        for (int i = 0; i < 5 && !survivor.isInBurrow(); i++) {
            w.step();
            survivor.act(w);
        }
        assertTrue(survivor.isInBurrow());
        int energyWhileHiding = survivor.getEnergy();

        for (int i = 0; i < World.getTotalDayDuration() - 1; i++) {
            w.step();
            survivor.act(w);
            assertTrue(survivor.isInBurrow());
            // Kaninen bruger ingen energi i hullet, men den bliver ældre, så energien skæres ned,
            // hvis den overstiger den aldersbestemte maksimale energi (K1-2d).
            assertEquals(Math.min(energyWhileHiding, survivor.maxEnergy()), survivor.getEnergy());
        }
        w.step();
        survivor.act(w);

        assertFalse(survivor.isInBurrow());
    }

    @Test
    public void sleepingRabbitDiesOfOldAge() {
        Location l = new Location(2, 2);
        Burrow b = new Burrow();
        Rabbit r = new Rabbit(Rabbit.MAX_AGE - 1, new FixedRandom(0.99));
        w.setTile(l, b);
        w.setTile(l, r);
        r.joinBurrow(b);
        setTime(NIGHT);
        r.act(w); // sover nu (alder = MAX_AGE)
        assertTrue(r.isInBurrow());

        r.act(w); // alder > MAX_AGE

        assertFalse(w.contains(r)); // delete virker også for objekter uden for kortet
        assertTrue(b.getRabbits().isEmpty());
    }
}
