package dev.riftgun.scorched.ecology;

import dev.riftgun.scorched.fluid.GlowJuice;
import net.minecraft.core.BlockPos;
import net.minecraft.world.level.Level;
import net.minecraft.world.level.block.CaveVines;

public final class BerryDrips {
    private BerryDrips() {}

    public static boolean aboveJuice(Level level, BlockPos pos) {
        if (!CaveVines.hasGlowBerries(level.getBlockState(pos))) return false;
        var cursor = pos.mutable();
        while (cursor.getY() > level.dimensionType().minY()) {
            cursor.setY(cursor.getY() - 1);
            var state = level.getBlockState(cursor);
            if (!state.isAir()) return state.is(GlowJuice.BLOCK.get());
        }
        return false;
    }
}
