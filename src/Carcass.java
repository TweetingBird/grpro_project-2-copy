import java.awt.Color;

import itumulator.executable.DisplayInformation;
import itumulator.executable.DynamicDisplayInformationProvider;

/**
 * K3-1a: Et ådsel. Placeres på kortet ud fra input-filen ("carcass" eller "carcass fungi").
 * Ådslet er blokerende (fylder et felt, ligesom det dyr det stammer fra), så det kan ligge oven på græs og huller.
 *
 * Et ådsel kan have svamp i sig. Svampen kan ikke ses på kortet (K3-2a).
 * At dyr efterlader og spiser ådsler (K3-1b), nedbrydning (K3-1c) og svampens liv (K3-2) tilføjes senere.
 */
public class Carcass implements DynamicDisplayInformationProvider {
    private final boolean fungus;

    public Carcass(boolean fungus) {
        this.fungus = fungus;
    }

    public boolean hasFungus() {
        return fungus;
    }

    @Override
    public DisplayInformation getInformation() {
        return new DisplayInformation(Color.pink, "carcass"); // samme billede med og uden svamp
    }
}
