
import java.util.Map;

import itumulator.simulator.Actor;
import itumulator.world.Location;
import itumulator.world.World;

/** Udfører ét simulationstrin uden vindue. */
public class TestSimulation {

    public static void simulate(World world) {
        world.step();
        Map<Object, Location> entities = world.getEntities();
        for (Object o : entities.keySet()) {
            if (o instanceof Actor) {
                if (!world.contains(o)) continue; // slettet tidligere i samme trin
                Location l = null;
                if (world.isOnTile(o)) l = world.getLocation(o);
                world.setCurrentLocation(l);
                ((Actor) o).act(world);
            }
        }
    }
}
