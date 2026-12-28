package dev.riftgun.adventure.editor;

import dev.riftgun.adventure.structure.BuildError;
import dev.riftgun.adventure.structure.BuildJobs;

import dev.riftgun.network.BuildBoundsPayload;
import net.minecraft.core.BlockPos;
import net.minecraft.core.Direction;
import net.minecraft.nbt.CompoundTag;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.level.levelgen.structure.BoundingBox;
import net.neoforged.neoforge.network.PacketDistributor;

/** Endpoints are inclusive. The anchor does not move when the min corner expands. */
public record BuildSelection(String name, String dimension, BlockPos min, BlockPos max, BlockPos anchor, boolean visible) {
    private static final String KEY = "riftgun:build_selection";

    public BuildSelection {
        BuildJobs.validateSize(max.subtract(min).offset(1,1,1));
        if (!BoundingBox.fromCorners(min,max).isInside(anchor)) throw new BuildError("command.riftgun.editor.anchor");
    }

    public static BuildSelection create(ServerLevel level,String name,BlockPos a,BlockPos b,BlockPos anchor) {
        var box=BoundingBox.fromCorners(a,b);
        BlockPos min=new BlockPos(box.minX(),box.minY(),box.minZ());
        BlockPos max=new BlockPos(box.maxX(),box.maxY(),box.maxZ());
        if (anchor==null) {
            anchor=BuildJobs.PLATFORM.equals(name) ? min.offset(BuildJobs.DECK) :
                min.offset(box.getXSpan()/2,
                    name.equals("scorched/sealed_reservoir") && box.getYSpan()==38 ? 11 : 0,
                    box.getZSpan()/2);
        }
        return new BuildSelection(name,level.dimension().location().toString(),min,max,anchor,true);
    }

    public BlockPos size() { return max.subtract(min).offset(1,1,1); }

    BuildSelection expand(Direction dir,int length) {
        boolean positive=dir.getAxisDirection()==Direction.AxisDirection.POSITIVE;
        return new BuildSelection(name,dimension,positive ? min : min.relative(dir,length),
            positive ? max.relative(dir,length) : max,anchor,true);
    }

    public void check(ServerLevel level) {
        if (!dimension.equals(level.dimension().location().toString())) throw new BuildError("command.riftgun.editor.dimension", dimension);
        if (level.isOutsideBuildHeight(min) || level.isOutsideBuildHeight(max) ||
                !level.getWorldBorder().isWithinBounds(min) || !level.getWorldBorder().isWithinBounds(max))
            throw new BuildError("command.riftgun.editor.bounds");
        if (!level.hasChunksAt(min,max)) throw new BuildError("command.riftgun.editor.unloaded");
    }

    public void remember(ServerPlayer p) {
        CompoundTag data=new CompoundTag();
        data.putString("name",name);
        data.putString("dimension",dimension);
        data.putLong("min",min.asLong());
        data.putLong("max",max.asLong());
        data.putLong("anchor",anchor.asLong());
        data.putBoolean("visible",visible);
        CompoundTag persistent=p.getPersistentData().getCompound(Player.PERSISTED_NBT_TAG);
        persistent.put(KEY,data);
        p.getPersistentData().put(Player.PERSISTED_NBT_TAG,persistent);
        sync(p);
    }

    static BuildSelection previous(ServerPlayer p) {
        var data=p.getPersistentData().getCompound(Player.PERSISTED_NBT_TAG).getCompound(KEY);
        if (data.isEmpty()) return null;
        return new BuildSelection(data.getString("name"),data.getString("dimension"),BlockPos.of(data.getLong("min")),
            BlockPos.of(data.getLong("max")),BlockPos.of(data.getLong("anchor")),data.getBoolean("visible"));
    }

    public static BuildSelection current(ServerPlayer p) {
        BuildSelection region=previous(p);
        if (region==null) throw new BuildError("command.riftgun.editor.no_selection");
        return region;
    }

    void sync(ServerPlayer p) {
        PacketDistributor.sendToPlayer(p,new BuildBoundsPayload(dimension,min,max,visible));
    }
}
