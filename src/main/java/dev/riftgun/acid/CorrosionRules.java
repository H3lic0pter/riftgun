package dev.riftgun.acid;

/** Levels are one-based. Minecraft's amplifier is zero-based. */
public final class CorrosionRules {
    public static final int DURATION = 1200;
    public static final int MAX_LEVEL = 10;
    private static final int[] REMAINING = {100,95,90,80,70,60,50,39,27,14,0};
    private static final double CROSSOVER = 20 * Math.pow(180 / 19.5, 2);

    public static int remaining(int level) {
        return REMAINING[Math.clamp(level, 0, MAX_LEVEL)];
    }

    public static double limit(double health, int level) {
        return Math.max(1, Math.floor(health * remaining(level) / 100));
    }

    public static double boosted(double health, int level) {
        int l = Math.clamp(level, 1, MAX_LEVEL);
        return Math.floor(health + l + Math.floor(health * Math.max(0, l - 5) * 4 / 100));
    }

    public static double surfaceTicks(double initialMax) {
        double total = initialMax <= CROSSOVER ? 19.5 * Math.sqrt(initialMax / 20)
                : 180 + 90 * Math.log(initialMax / CROSSOVER);
        return total * 20 / 6.5;
    }

    public static float restore(float current, float reduced, float normal) {
        return current <= 0 ? 0 : Math.min(1, current / reduced) * normal;
    }

    public static final class Exposure {
        private final double surface;
        private double elapsed;
        private long lastTick = Long.MIN_VALUE;

        public Exposure(double initialMax) {
            surface = surfaceTicks(Math.max(1, initialMax));
        }

        private boolean inverted;

        public int advance(long tick, int level, double speed, int cap) {
            return advance(tick, level, speed, cap, false);
        }

        public int advance(long tick, int level, double speed, int cap, boolean core) {
            if (tick == lastTick) return level;
            // Dry ticks pause progress. Removing the effect discards the whole Exposure.
            if (level >= 5 && inverted != core) elapsed *= core ? 4 : 0.25;
            inverted = core;
            lastTick = tick;
            elapsed += speed;
            while (level < cap) {
                double required = level < 5 ? surface : core ? surface * 2 : surface / 2;
                if (elapsed < required) break;
                elapsed -= required;
                level++;
            }
            if (level >= cap) elapsed = 0;
            return Math.min(level, cap);
        }
    }

    private CorrosionRules() {}
}
