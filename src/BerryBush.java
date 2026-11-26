import java.awt.Color;

import itumulator.executable.DisplayInformation;
import itumulator.executable.DynamicDisplayInformationProvider;
import itumulator.simulator.Actor;
import itumulator.world.NonBlocking;
import itumulator.world.World;

// (K2-6a) Repræsenterer en bærbusk (fx blåbær eller hindbær).
public class BerryBush implements Actor, NonBlocking, DynamicDisplayInformationProvider {
    // antal simulationstrin det tager for nye bær at gro efter blivet spist.
    public static final int REGROW_TIME = 25;
    //  energi bjørn for efter at spise bær
    public static final int ENERGY_PER_HARVEST = 15;

    private boolean hasBerries;
    private int regrowTimer;

    // Ny bærbusk, som fra start er klar til at blive spist.
    public BerryBush() {
        this.hasBerries = true;
        this.regrowTimer = 0;
    }

    // udfører trin for bærbusken
    // Hvis busken ikke har bær tæller den ned, indtil nye bær gror tilbage
    public void act(World world) {
        if (!world.isOnTile(this)) {
            return;
        }
        if (!hasBerries) {
            regrowTimer--;
            if (regrowTimer <= 0) {
                hasBerries = true;
            } 
        }
    }

    // ser om busken i øjeblikket har bær klar.
    // returns true hvis den har, og false hvis ikke. (måske er der en bedre metode for at se det?)
    public boolean hasBerries() {
        return hasBerries;
    }

    // høster bærrene og genstarter timeren.
    // den retunere energi mængden.
    public int harvestBerries() {
        if(!hasBerries) {
            return 0;
        }
        hasBerries = false;
        regrowTimer = REGROW_TIME;
        return ENERGY_PER_HARVEST;
    }
    
    // retunere displayinformation hvis den har bær klar til at blive spist

    @Override
    public DisplayInformation getInformation() {
        if (hasBerries) {
        return new DisplayInformation(Color.red, "bush-berries");
        } else {
        return new DisplayInformation(Color.green.darker(), "bush");
        }
    }
    
}








