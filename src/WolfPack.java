import java.util.HashSet;
import java.util.Set;

/** En ulveflok med medlemmer og hule (K2-2a, K2-3a). */
public class WolfPack {
    private final Set<Wolf> wolves = new HashSet<>();
    private WolfDen den;

    /** Kaldes kun fra Wolf.joinPack. */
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
