package dev.riftgun.flora;

import java.util.Random;

/** A normalized blend of four Gaussian samples preserves the quantiles at grid boundaries. */
final class GroveDensity {
    private static final double[] CUTS = {-0.25335, 0.38532, 1.28155};
    private static final double[] RATES = {0.15, 1.5, 4, 7};
    private static final double[] SHORT = {50, 40, 30, 20};
    private static final double[] TALL = {10, 20, 30, 40};
    private static final double[] GRASS = {10, 7.5, 5, 2.75};
    private static final double[] FLOWERS = {0.125, 0.09, 0.055, 0.025};
    private static final double[] MUSHROOMS = {1.0/32, 0.15, 0.3, 0.5};
    private static final int[] COMPANIONS = {15, 30, 50, 80};

    private static double sample(long seed, int x, int z) {
        return new Random(seed ^ (x * 0x9E3779B97F4A7C15L + z * 0xD1B54A32D192ED03L)).nextGaussian();
    }

    private static double smooth(double t) { return t*t*(3-2*t); }

    private static double noise(long seed, int x, int z, int spacing) {
        int i = Math.floorDiv(x, spacing), j = Math.floorDiv(z, spacing);
        double u = smooth((double)Math.floorMod(x, spacing)/spacing);
        double v = smooth((double)Math.floorMod(z, spacing)/spacing);
        double a = (1-u)*(1-v), b = u*(1-v), c = (1-u)*v, d = u*v;
        return (a*sample(seed,i,j) + b*sample(seed,i+1,j) + c*sample(seed,i,j+1)
            + d*sample(seed,i+1,j+1)) / Math.sqrt(a*a+b*b+c*c+d*d);
    }

    static double zone(long seed, int x, int z) {
        double value = noise(seed, x, z, 112);
        for (int k=0; k<CUTS.length; k++) {
            double t = (value - CUTS[k])/0.24 + 0.5;
            if (t < 1) return k + smooth(Math.max(0,t));
        }
        return 3;
    }

    private static double blend(double[] values, double zone) {
        int i = (int) zone;
        return values[i] + (zone-i)*(values[Math.min(i+1,3)] - values[i]);
    }

    static double rate(double zone) { return blend(RATES, zone); }

    static boolean companions(int kind, int roll) { return roll < COMPANIONS[kind]; }

    // Expected patch counts per chunk. Negative accents mark mushroom groups,
    // positive accents mark flower meadows. The two cannot stack.
    record Cover(double grass, double flowers, double mushrooms, double accent) {}

    static Cover cover(long seed, int x, int z, double zone, boolean sky) {
        long layer = sky ? seed ^ 0x6B83D41BF19L : seed;
        double value = noise(layer ^ 0xC9B101FEDL, x, z, 44);
        // Standard normal tails: 8% per type on open ground, 15% in the sky.
        double threshold = sky ? 1.03643 : 1.40507;
        double strength = smooth(Math.clamp((Math.abs(value)-threshold)/0.44 + 0.5, 0, 1));
        if (!sky) strength *= 1 - Math.min(1, zone);
        double variation = Math.clamp(noise(layer ^ 0x73F486012L, x, z, 32)*0.28, -1, 0.65);
        double grass = (sky ? 15 : blend(GRASS, zone)) * (1 + variation) * (1 - strength*0.5);
        double flowers = (sky ? 0.85 : blend(FLOWERS, zone)) * (1 - strength);
        double mushrooms = (sky ? 0.85 : blend(MUSHROOMS, zone)) * (1 - strength);
        if (value > 0) flowers += strength * (sky ? 1.8 : 0.7);
        else mushrooms += strength * (sky ? 3.5 : 2.5);
        return new Cover(grass, flowers, mushrooms, Math.copySign(strength, value));
    }

    static int type(double zone, boolean sky, int roll) {
        if (roll < (sky ? 60 : blend(SHORT, zone))) return 0;
        return roll >= 100 - (sky ? 5 : blend(TALL,zone)) ? 2 : 1;
    }
}
