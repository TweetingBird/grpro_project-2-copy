import java.util.HashSet;
import java.util.Set;
public class WolfPack {
    private final Set<Wolf> wolves = new HashSet<>();

    public void addWolf(Wolf wolf) {
        wolves.add(wolf);
    }

    public void removeWolf(Wolf wolf) {
        wolves.remove(wolf);
    }

    public Set<Wolf> getWolves() {
        return new HashSet<>(wolves);
    }
}