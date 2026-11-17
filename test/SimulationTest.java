
import static org.junit.jupiter.api.Assertions.*;

import java.util.HashSet;
import java.util.List;
import java.util.Random;
import java.util.Set;

import org.junit.jupiter.api.Test;

import itumulator.world.Location;
import itumulator.world.World;

/** Integrationstest: kører hele simulationen over mange døgn og tjekker invarianter i hvert trin. */
public class SimulationTest {

    private void checkInvariants(World w) {
        Set<Location> occupied = new HashSet<>();
        for (Object o : w.getEntities().keySet()) {
            if (o instanceof Rabbit r) {
                // en kanin er enten på kortet eller sover i sit hul - aldrig begge dele
                assertEquals(r.isInBurrow(), !w.isOnTile(r), "kanin: på kort/i hul passer ikke sammen");
                if (r.isInBurrow()) assertNotNull(r.getBurrow());
                if (r.getBurrow() != null) {
                    assertTrue(r.getBurrow().getRabbits().contains(r));
                    assertTrue(w.contains(r.getBurrow()), "hullet findes ikke i verdenen");
                }
                assertTrue(r.getEnergy() <= r.maxEnergy());
                assertTrue(r.getEnergy() > 0);
                assertTrue(r.getAge() <= Rabbit.MAX_AGE);
                if (w.isOnTile(r)) {
                    assertTrue(occupied.add(w.getLocation(r)), "to kaniner på samme felt");
                }
            }
            if (o instanceof Burrow b) {
                for (Rabbit r : b.getRabbits()) {
                    assertTrue(w.contains(r), "hullet kender en død kanin");
                    assertSame(b, r.getBurrow());
                }
            }
        }
    }

    @Test
    public void simulationRunsForManyDaysWithoutBreakingInvariants() {
        Random r = new Random(42);
        SimulationSetup setup = SimulationSetup.parse(List.of("12", "grass 30", "rabbit 8", "burrow 1"));
        World w = new World(setup.getSize());
        setup.populate(w, r);

        for (int step = 0; step < 1000; step++) {
            assertDoesNotThrow(() -> TestSimulation.simulate(w));
            checkInvariants(w);
        }
    }

    @Test
    public void rabbitsDigBurrowsAndSleepAtNight() {
        Random r = new Random(7);
        SimulationSetup setup = SimulationSetup.parse(List.of("10", "grass 25", "rabbit 4"));
        World w = new World(setup.getSize());
        setup.populate(w, r);

        // Kør til midt på natten i første døgn (tid 15). Efter aftenen har kaninerne haft tid til at grave og gå hjem.
        for (int step = 0; step < 15; step++) {
            TestSimulation.simulate(w);
        }

        boolean burrowExists = false;
        for (Object o : w.getEntities().keySet()) {
            if (o instanceof Burrow) burrowExists = true;
        }
        assertTrue(burrowExists, "ingen kaniner har gravet et hul");
        checkInvariants(w);
    }

    @Test
    public void noRabbitLivesForever() {
        // Uden mad dør kaninerne af sult eller (hvis de sover meget) senest af alderdom.
        World w = new World(6);
        Random r = new Random(3);
        for (int i = 0; i < 4; i++) {
            w.setTile(new Location(i, i), new Rabbit(0, r));
        }

        // Unger får kun den energi forælderen afgiver, så uden mad uddør populationen.
        for (int step = 0; step < 2 * Rabbit.MAX_AGE; step++) {
            TestSimulation.simulate(w);
        }

        assertEquals(0, w.getEntities().keySet().stream().filter(o -> o instanceof Rabbit).count());
    }
}
