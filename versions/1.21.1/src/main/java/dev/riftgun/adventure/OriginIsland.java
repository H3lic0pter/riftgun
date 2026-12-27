package dev.riftgun.adventure;

import com.mojang.serialization.MapCodec;
import net.minecraft.core.registries.Registries;
import net.minecraft.util.KeyDispatchDataCodec;
import net.minecraft.world.level.levelgen.DensityFunction;
import net.neoforged.bus.api.IEventBus;
import net.neoforged.neoforge.registries.DeferredRegister;

/** Shared, column-only distance mask for the shore, relief and high-island exclusion. */
public enum OriginIsland implements DensityFunction.SimpleFunction {
    INSTANCE;

    // Beyond 344 the shore contribution is below the natural minimum, including detail noise.
    private static final int LIMIT = 352;
    private static final KeyDispatchDataCodec<OriginIsland> CODEC = KeyDispatchDataCodec.of(MapCodec.unit(INSTANCE));

    public static void register(IEventBus bus) {
        var types = DeferredRegister.create(Registries.DENSITY_FUNCTION_TYPE, "riftgun");
        types.register("origin_distance", () -> CODEC.codec());
        types.register(bus);
    }

    @Override public double compute(FunctionContext context) {
        int x = context.blockX(), z = context.blockZ();
        if (x <= -LIMIT || x >= LIMIT || z <= -LIMIT || z >= LIMIT) return LIMIT;
        return Math.min(LIMIT, Math.sqrt(x * x + z * z));
    }

    @Override public double minValue() { return 0; }
    @Override public double maxValue() { return LIMIT; }
    @Override public KeyDispatchDataCodec<OriginIsland> codec() { return CODEC; }

    public static boolean excludesStructure(int x, int z, int extent) {
        long dx = Math.max(0, Math.abs((long) x) - extent);
        long dz = Math.max(0, Math.abs((long) z) - extent);
        return dx * dx + dz * dz <= 512L * 512L;
    }
}
