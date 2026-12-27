package dev.riftgun.portal;

import java.util.ArrayDeque;
import java.util.UUID;
import net.minecraft.resources.ResourceKey;
import net.minecraft.world.level.Level;

/** Per-player transient history. A portal pair has the same ID in either direction. */
final class TransitStreak {
    private static final int WINDOW = 30 * 20;
    private final ArrayDeque<Long> recent = new ArrayDeque<>();
    private UUID pair;
    private int falls;
    private ResourceKey<Level> borderDimension;
    private long borderDeadline;

    void watchBorder(ResourceKey<Level> destination, long now) {
        borderDimension = destination;
        borderDeadline = now + WINDOW;
    }

    boolean watchingBorder(ResourceKey<Level> current, long now) {
        if (current != borderDimension || now > borderDeadline) borderDimension = null;
        return borderDimension != null;
    }

    boolean reachedBorder(double distance, int requestedChunks, int serverChunks) {
        int range = Math.max(100, 16 * Math.min(requestedChunks, serverChunks));
        if (borderDimension == null || distance < 0 || distance > range) return false;
        borderDimension = null;
        return true;
    }

    boolean fall(boolean falling) {
        falls = falling ? falls + 1 : 0;
        return falls == 5;
    }

    boolean repeat(UUID id, long now) {
        if (!id.equals(pair)) recent.clear();
        pair = id;
        while (!recent.isEmpty() && now - recent.getFirst() > WINDOW) recent.removeFirst();
        recent.addLast(now);
        if (recent.size() > 10) recent.removeFirst();
        return recent.size() == 10;
    }

    boolean expired(long now) {
        return falls == 0 && (recent.isEmpty() || now - recent.getLast() > WINDOW);
    }
}
