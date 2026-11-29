
import java.awt.Color;
import java.io.IOException;
import java.nio.file.Path;
import java.util.Random;

import itumulator.executable.DisplayInformation;
import itumulator.executable.Program;
import itumulator.world.World;

public class Main {
    private static final String DEFAULT_FILE = "data/t2-2a.txt";

    /**
     * Brug: Main [inputfil] - fx "data/t2-3a.txt". Uden argument bruges {@value #DEFAULT_FILE}.
     * Kør programmet fra projektmappen, så filer og billeder (resources) kan findes.
     */
    public static void main(String[] args) throws IOException {
        String file = args.length > 0 ? args[0] : DEFAULT_FILE;
        int delay = 300; // ms mellem hvert simulationstrin
        int displaySize = 800; // px

        SimulationSetup setup = SimulationSetup.load(Path.of(file));

        Program p = new Program(setup.getSize(), displaySize, delay);
        World world = p.getWorld();
        setup.populate(world, new Random());

        // Rabbit bestemmer selv sit billede (DynamicDisplayInformationProvider).
        p.setDisplayInformation(Grass.class, new DisplayInformation(Color.green, "grass"));
        p.setDisplayInformation(Burrow.class, new DisplayInformation(Color.orange, "hole-small")); // ulvehulen bruger det store "hole"

        p.show(); // tryk på Run/Step i vinduet
    }
}
