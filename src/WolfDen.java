import java.awt.Color;

import itumulator.executable.DisplayInformation;
import itumulator.executable.DynamicDisplayInformationProvider;
import itumulator.world.NonBlocking;

/** En ulvehule, hvor flokken formerer sig (K2-3a). */
public class WolfDen implements NonBlocking, DynamicDisplayInformationProvider {
    @Override
    public DisplayInformation getInformation() {
        return new DisplayInformation(Color.darkGray, "hole"); // det store hul; kaninhullet bruger "hole-small"
    }
}
