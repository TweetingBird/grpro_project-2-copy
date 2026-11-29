import java.util.HashSet;
import java.util.Set;

/** K2-2a / K2-3a: En ulveflok. Holder styr på medlemmerne og flokkens hule (null indtil den er bygget). */
public class WolfPack {
    private final Set<Wolf> wolves = new HashSet<>();
    private WolfDen den;

    /** Kaldes af Wolf.joinPack - brug den metode for at holde begge sider i sync. */
    public void addWolf(Wolf wolf) {
        wolves.add(wolf);
    }

    public void removeWolf(Wolf wolf) {
        wolves.remove(wolf);
    }

    public Set<Wolf> getWolves() {
        return new HashSet<>(wolves);
    }

    public WolfDen getDen() {
        return den;
    }

    public void setDen(WolfDen den) {
        this.den = den;
    }
}
