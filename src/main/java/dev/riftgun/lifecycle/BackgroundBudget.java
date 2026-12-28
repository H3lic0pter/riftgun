package dev.riftgun.lifecycle;

import java.util.function.LongConsumer;

/** One server-thread account per tick. Charge actual elapsed work, never time between callbacks. */
public final class BackgroundBudget {
    private static final long TOTAL=5_000_000;
    private static long remaining=TOTAL;

    public static void begin() { remaining=TOTAL; }

    public static void run(long limit,long reserve,LongConsumer work) {
        long allowance=Math.min(limit,remaining-reserve);
        if (allowance<=0) return;
        long start=System.nanoTime();
        try { work.accept(start+allowance); }
        finally { remaining-=System.nanoTime()-start; }
    }
    private BackgroundBudget() {}
}
