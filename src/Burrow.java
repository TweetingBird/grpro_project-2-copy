
import java.util.HashSet;
import java.util.Set;

import itumulator.world.NonBlocking;

/**
 * K1-3: Kaninhul. Et hul er NonBlocking, så dyr kan stå på det uden at der sker noget (K1-3b).
 * Et hul kan deles af flere kaniner (K1-2f), men en kanin er kun knyttet til ét hul.
 * Hullet holder styr på hvilke kaniner der bor i det.
 */
public class Burrow implements NonBlocking {
    private final Set<Rabbit> rabbits = new HashSet<>();

    /** Kaldes af Rabbit.joinBurrow - brug den metode for at holde begge sider i sync. */
    void addRabbit(Rabbit rabbit) {
        rabbits.add(rabbit);
    }

    void removeRabbit(Rabbit rabbit) {
        rabbits.remove(rabbit);
    }

    /** En kopi af mængden af kaniner, der bor i hullet. */
    public Set<Rabbit> getRabbits() {
        return new HashSet<>(rabbits);
    }
}
