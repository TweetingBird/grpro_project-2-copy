
import java.util.Random;

/** Random med faste værdier til tests. */
public class FixedRandom extends Random {
    private final double value;

    public FixedRandom(double value) {
        this.value = value;
    }

    @Override
    public double nextDouble() {
        return value;
    }

    @Override
    public int nextInt(int bound) {
        return 0;
    }
}
