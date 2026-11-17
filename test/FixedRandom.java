
import java.util.Random;

/**
 * Deterministisk Random til tests: nextDouble() giver en fast værdi (fx 0 = "chancen rammer altid",
 * 0.99 = "chancen rammer aldrig"), og nextInt(bound) vælger altid det første element.
 */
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
