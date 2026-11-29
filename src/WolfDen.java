import java.awt.Color;

import itumulator.executable.DisplayInformation;
import itumulator.executable.DynamicDisplayInformationProvider;
import itumulator.world.NonBlocking;

/**
 * K2-3a: Ulvehule. Bygges af en ulv og tilhører en {@link WolfPack}. Det er her flokken formerer sig.
 * Hulen er NonBlocking, så ulve kan stå på den, og den kan (ligesom et kaninhul) kun ligge på et felt
 * uden andre ikke-blokerende elementer.
 */
public class WolfDen implements NonBlocking, DynamicDisplayInformationProvider {
    @Override
    public DisplayInformation getInformation() {
        return new DisplayInformation(Color.darkGray, "hole"); // det store hul; kaninhullet bruger "hole-small"
    }
}
