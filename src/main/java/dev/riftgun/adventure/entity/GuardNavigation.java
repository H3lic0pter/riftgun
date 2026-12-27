package dev.riftgun.adventure.entity;

import dev.riftgun.acid.AcidContent;
import net.minecraft.util.Mth;
import net.minecraft.core.BlockPos;
import net.minecraft.world.entity.Mob;
import net.minecraft.world.entity.ai.attributes.Attributes;
import net.minecraft.world.entity.ai.control.MoveControl;
import net.minecraft.world.entity.ai.navigation.WaterBoundPathNavigation;
import net.minecraft.world.level.Level;
import net.minecraft.world.level.pathfinder.*;
import net.minecraft.world.phys.Vec3;

// Keep vanilla A* and node caching. Only guards treat acid as navigable water.
final class GuardNavigation extends WaterBoundPathNavigation {
    GuardNavigation(Mob mob,Level level) { super(mob,level); }
    @Override protected boolean canUpdatePath() { return mob.isSwimming(); }
    @Override protected Vec3 getTempMobPos() { return mob.position(); }
    @Override protected PathFinder createPathFinder(int budget) {
        nodeEvaluator=new SwimNodeEvaluator(false) {
            @Override public PathType getPathTypeOfMob(PathfindingContext context,int x,int y,int z,Mob entity) {
                var pos=new BlockPos.MutableBlockPos();
                for (int j=0;j<entityHeight;j++) {
                    var state=context.getBlockState(pos.set(x,y+j,z));
                    if (state.is(AcidContent.BLOCK.get())) continue;
                    if (!state.getFluidState().is(net.minecraft.tags.FluidTags.WATER)
                            || !state.isPathfindable(PathComputationType.WATER)) return PathType.BLOCKED;
                }
                return PathType.WATER;
            }
        };
        return new PathFinder(nodeEvaluator,budget);
    }

    static final class Control extends MoveControl {
        Control(Mob mob) { super(mob); }
        @Override public void tick() {
            if (!mob.isSwimming()) { super.tick(); return; }
            var target=mob.getTarget();
            if (target!=null && target.getY()>mob.getY())
                mob.setDeltaMovement(mob.getDeltaMovement().add(0,0.002,0));
            if (operation!=Operation.MOVE_TO || mob.getNavigation().isDone()) { mob.setSpeed(0); return; }
            var delta=new Vec3(wantedX,wantedY,wantedZ).subtract(mob.position());
            if (delta.horizontalDistanceSqr()>0.001) {
                mob.setYRot(rotlerp(mob.getYRot(),(float)(Mth.atan2(delta.z,delta.x)*180/Math.PI)-90,90));
                mob.yBodyRot=mob.getYRot();
            }
            float speed=(float)(speedModifier*1.1*mob.getAttributeValue(Attributes.MOVEMENT_SPEED));
            mob.setSpeed(Mth.lerp(0.125F,mob.getSpeed(),speed));
            double dy=delta.normalize().y;
            mob.setDeltaMovement(mob.getDeltaMovement().add(delta.x*0.005*mob.getSpeed(),dy*0.1*mob.getSpeed(),delta.z*0.005*mob.getSpeed()));
        }
    }
}
