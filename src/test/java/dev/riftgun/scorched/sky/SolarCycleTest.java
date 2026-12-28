package dev.riftgun.scorched.sky;

import org.junit.jupiter.api.Test;
import static org.junit.jupiter.api.Assertions.*;

class SolarCycleTest {
    @Test void secondarySunUsesWarmLightAndFogOutsideTotality() {
        for (int phase = 0; phase < 8; phase++) {
            long start = phase * 24000L;
            assertEquals(0xffffffff, SolarCycle.skyLightColor(start + 6000));
            assertEquals(0xffffe0a3, SolarCycle.fogColor(start + 6000));
            long midnight = start + 18000;
            for (int color : new int[]{SolarCycle.skyLightColor(midnight), SolarCycle.fogColor(midnight)}) {
                assertEquals(255, color >>> 24);
                int red = (color >>> 16) & 255, blue = color & 255;
                assertTrue(phase == 4 ? blue > red : red > blue);
            }
        }
    }

    @Test void eightNights() {
        int[] light = {12, 10, 9, 8, 4, 8, 9, 10};
        for (int day = 0; day < 16; day++) {
            long start = day * 24000L;
            assertEquals(light[day % 8], SolarCycle.light(start + 18000));
            assertEquals(15, SolarCycle.light(start + 6000));
            for (int t = 0; t < 24000; t++) {
                assertEquals(SolarCycle.eclipse(start + t), SolarCycle.light(start + t) <= 7);
                assertEquals(day % 8 == 4 && t >= 13670 && t < 22330, SolarCycle.eclipse(start + t));
            }
        }
    }
}
