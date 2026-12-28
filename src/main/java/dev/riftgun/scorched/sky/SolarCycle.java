package dev.riftgun.scorched.sky;

/** Uses the same eight days as the lunar clock. No client state or wall time. */
public final class SolarCycle {
    public static final int DUSK = 13670;
    public static final int DAWN = 22330;
    private static final int[] LIGHT = {12, 10, 9, 8, 4, 8, 9, 10};
    private static final int[] SKY = {0xffac55, 0xdf7439, 0xa24727, 0x63251b, 0x081028, 0x63251b, 0xa24727, 0xdf7439};

    private static final int[] SKYLIGHT = {0xfff6df, 0xffe6c6, 0xffc09c, 0xfa9982, 0x909fd9, 0xfa9982, 0xffc09c, 0xffe6c6};
    private static final int[] FOG = {0xffc579, 0xe99859, 0xba6540, 0x80392a, 0x132141, 0x80392a, 0xba6540, 0xe99859};

    private SolarCycle() {}

    public static int phase(long ticks) {
        return Math.floorMod(Math.floorDiv(ticks, 24000), 8);
    }

    public static boolean eclipse(long ticks) {
        int t = Math.floorMod(ticks, 24000);
        return phase(ticks) == 4 && t >= DUSK && t < DAWN;
    }

    // Blend through twilight, returning to full daylight before the phase changes.
    private static float night(long ticks) {
        int t = Math.floorMod(ticks, 24000);
        return Math.clamp(Math.min(t - 12000, 24000 - t) / 1670f, 0f, 1f);
    }

    public static int light(long ticks) {
        // Only totality can drop open sky into the dimension's 0..7 monster light range.
        int target = Math.max(8, LIGHT[phase(ticks)]);
        return eclipse(ticks) ? 4 : 15 - Math.round((15 - target) * night(ticks));
    }

    public static float factor(long ticks) {
        return 1f - (15 - LIGHT[phase(ticks)]) * (0.76f / 11) * night(ticks);
    }

    public static int color(long ticks) {
        return blend(ticks, 0xfff3cc, SKY);
    }

    public static int skyLightColor(long ticks) {
        return blend(ticks, 0xffffff, SKYLIGHT);
    }

    public static int fogColor(long ticks) {
        return blend(ticks, 0xffe0a3, FOG);
    }

    private static int blend(long ticks, int daylight, int[] colors) {
        int target = colors[phase(ticks)];
        float weight = night(ticks);
        int rgb = 0xff000000;
        for (int shift = 0; shift <= 16; shift += 8) {
            int day = (daylight >> shift) & 255;
            int dusk = (target >> shift) & 255;
            rgb |= Math.round(day + (dusk - day) * weight) << shift;
        }
        return rgb;
    }
}
