package dev.riftgun.portal;

import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertTrue;

import java.util.UUID;
import org.junit.jupiter.api.Test;

class TransitStreakTest {
    @Test
    void borderRangeUsesLowerViewDistanceWithMinimumAndOnlyAwardsOnce() {
        var state = new TransitStreak();
        var world = net.minecraft.world.level.Level.OVERWORLD;
        state.watchBorder(world, 0);
        assertFalse(state.reachedBorder(-1, 16, 10));
        assertFalse(state.reachedBorder(161, 16, 10));
        assertTrue(state.reachedBorder(160, 16, 10));
        assertFalse(state.reachedBorder(160, 16, 10));
        state.watchBorder(world, 100);
        assertFalse(state.reachedBorder(129, 8, 16));
        assertTrue(state.reachedBorder(128, 8, 16));
        state.watchBorder(world, 200);
        assertFalse(state.reachedBorder(101, 2, 16));
        assertTrue(state.reachedBorder(100, 2, 16));
    }

    @Test
    void borderWindowEndsAfterThirtySecondsOrLeavingDestination() {
        var state = new TransitStreak();
        var world = net.minecraft.world.level.Level.OVERWORLD;
        assertFalse(state.watchingBorder(world, 0));
        state.watchBorder(world, 25);
        assertTrue(state.watchingBorder(world, 625));
        assertFalse(state.watchingBorder(world, 626));
        state.watchBorder(world, 700);
        assertFalse(state.watchingBorder(net.minecraft.world.level.Level.NETHER, 701));
        assertFalse(state.watchingBorder(world, 702));
    }
    @Test
    void fiveUninterruptedFalls() {
        var state = new TransitStreak();
        for (int i = 0; i < 4; i++) assertFalse(state.fall(true));
        state.fall(false);
        for (int i = 0; i < 4; i++) assertFalse(state.fall(true));
        assertTrue(state.fall(true));
    }

    @Test
    void rollsWindowAndRestartsOnDifferentPair() {
        var state = new TransitStreak();
        var pair = UUID.randomUUID();
        assertFalse(state.repeat(pair, 0));
        for (int i = 1; i <= 8; i++) assertFalse(state.repeat(pair, i));
        assertFalse(state.repeat(pair, 601));
        assertTrue(state.repeat(pair, 601));
        assertFalse(state.repeat(UUID.randomUUID(), 602));
        assertFalse(state.repeat(pair, 603));
        assertFalse(state.expired(1203));
        assertTrue(state.expired(1204));
    }
}
