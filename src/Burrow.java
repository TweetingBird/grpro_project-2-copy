
import java.util.HashSet;
import java.util.Set;

import itumulator.world.NonBlocking;

/**
 * Et kaninhul (K1-3).
 * Dyr kan stå på det (K1-3b), og flere kaniner kan dele det (K1-2f).
 */
public class Burrow implements NonBlocking {
    private final Set<Rabbit> rabbits = new HashSet<>();

    /** Kaldes kun fra Rabbit.joinBurrow. */
    void addRabbit(Rabbit rabbit) {
        rabbits.add(rabbit);
    }

    void removeRabbit(Rabbit rabbit) {
        rabbits.remove(rabbit);
    }

    /** En kopi af hullets kaniner. */
    public Set<Rabbit> getRabbits() {
        return new HashSet<>(rabbits);
    }
}
