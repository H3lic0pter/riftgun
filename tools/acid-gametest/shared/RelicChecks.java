package dev.riftgun.scorched.relic;

import net.minecraft.core.BlockPos;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.world.entity.LivingEntity;

public final class RelicChecks {
    private RelicChecks() {}

    public static void ignition(ServerLevel level, BlockPos pos, LivingEntity zombie, boolean expected) {
        zombie.setPos(pos.getX()+0.5,pos.getY(),pos.getZ()+0.5);
        zombie.baseTick();
        if (zombie.getFluidTypeHeight(level.getFluidState(pos).getFluidType()) <= 0)
            throw new AssertionError("Fixture must touch " + level.getFluidState(pos));
        BlockPos sun = pos.above(2);
        SolarField.index(level,sun,true);
        try {
            zombie.tickCount = Math.floorMod(-zombie.getId(),10);
            RelicEvents.burn(zombie);
            if ((zombie.getRemainingFireTicks()>0) != expected)
                throw new AssertionError("Artificial sun ignition in " + level.getFluidState(pos));
        } finally {
            SolarField.index(level,sun,false);
        }
    }
}
