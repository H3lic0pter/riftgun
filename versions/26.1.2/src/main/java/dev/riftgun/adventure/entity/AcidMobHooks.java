package dev.riftgun.adventure.entity;

import dev.riftgun.acid.AcidContent;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.world.entity.EntityType;
import net.minecraft.world.entity.monster.Silverfish;
import net.minecraft.world.entity.monster.zombie.Drowned;
import net.minecraft.world.level.Level;
import net.neoforged.neoforge.event.EventHooks;
import net.neoforged.neoforge.fluids.FluidType;

/** NeoForge fluid and griefing hooks for the shared mob implementations. */
final class AcidMobHooks {
    abstract static class Guard extends Drowned {
        Guard(EntityType<? extends Drowned> type, Level level) { super(type, level); }
        @Override public boolean canDrownInFluidType(FluidType type) {
            return type != AcidContent.TYPE.get() && super.canDrownInFluidType(type);
        }
    }

    abstract static class Fish extends Silverfish {
        Fish(EntityType<? extends Silverfish> type, Level level) { super(type, level); }
        @Override public boolean canDrownInFluidType(FluidType type) {
            return type != AcidContent.TYPE.get() && super.canDrownInFluidType(type);
        }
        final boolean mayGrief(ServerLevel world) { return EventHooks.canEntityGrief(world, this); }
    }
}
