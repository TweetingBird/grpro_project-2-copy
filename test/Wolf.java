import java.awt.Color;
import java.util.Random;

import itumulator.executable.DisplayInformation;
import itumulator.world.World;

public class Wolf extends Animal {
    public static final int MAX_ENERGY = 100; // Er 100 energy nok?

    public Wolf() { 
        this(0, new Random());
    }

    public Wolf(int age, Random r) {
        super(age, r);
    }

    @Override
    public int maxEnergy() {
        return MAX_ENERGY;
    }

    @Override
    public void act(World world) {
        // K2-1a: ulven skal kun kunne placeres. Adfærd kommer i senere krav.
    }

    @Override
    public DisplayInformation getInformation() {
        return new DisplayInformation(Color.darkGray, "wolf");
    }
}