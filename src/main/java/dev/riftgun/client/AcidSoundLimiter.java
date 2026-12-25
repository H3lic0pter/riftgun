package dev.riftgun.client;

/** One pair of local cooldowns shared by all visible acid, including boil sites. */
final class AcidSoundLimiter {
    private long nextPop, nextRumble;

    boolean pop(long tick, int jitter) {
        if (tick < nextPop) return false;
        nextPop = tick + 10 + jitter;
        return true;
    }

    boolean rumble(long tick, int jitter) {
        if (tick < nextRumble) return false;
        nextRumble = tick + 80 + jitter;
        return true;
    }

    void reset() {
        nextPop = nextRumble = 0;
    }
}
