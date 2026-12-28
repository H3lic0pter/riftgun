package dev.riftgun.adventure.structure;

import dev.riftgun.adventure.editor.BuildSelection;
import dev.riftgun.core.nbt.Nbt;
import dev.riftgun.scorched.worldgen.settlement.ScorchedPieces;
import java.util.*;
import net.minecraft.core.BlockPos;
import net.minecraft.nbt.CompoundTag;
import net.minecraft.network.chat.Component;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.level.block.Blocks;
import net.minecraft.world.level.block.entity.SignBlockEntity;
import net.minecraft.world.level.levelgen.structure.BoundingBox;

import static dev.riftgun.scorched.worldgen.settlement.ScorchedPieces.*;

final class Showcase {
    private static final String KEY="riftgun:showcase";
    static final BlockPos SIZE=new BlockPos(45,9,35);
    private static final BlockPos ANCHOR=new BlockPos(22,0,17);
    private static BlockPos offset(int index) {
        return new BlockPos(index%4*12-18,0,index/4*12-1-12);
    }

    static BuildTemplate create(boolean original,long seed) {
        var cells=new ArrayList<BuildTemplate.Cell>();
        for (int i=0;i<CITY.size();i++) {
            var center=offset(i);
            var part=ScorchedLibrary.sample(PREFIX+CITY.get(i),original,seed);
            for (var cell:part.cells())
                cells.add(new BuildTemplate.Cell(center.offset(cell.offset()),cell.state(),cell.data()));
            var label=center.offset(0,0,5);
            cells.add(new BuildTemplate.Cell(label,Blocks.SMOOTH_STONE.defaultBlockState(),null));
            cells.add(new BuildTemplate.Cell(label.above(),Blocks.OAK_SIGN.defaultBlockState(),null));
        }
        return new BuildTemplate(SIZE,ANCHOR,cells);
    }

    static void remember(ServerPlayer p,ServerLevel level,BuildSelection area) {
        CompoundTag data=new CompoundTag();
        data.putString("dimension",area.dimension());
        data.putLong("origin",area.anchor().asLong());
        for(int i=0;i<CITY.size();i++) {
            var center=area.anchor().offset(offset(i));
            if(level.getBlockEntity(center.offset(0,1,5)) instanceof SignBlockEntity sign) {
                sign.setText(sign.getFrontText().setMessage(1,Component.literal(CITY.get(i)))
                    .setMessage(2,Component.literal("/export here")),true);
                sign.setChanged();
                level.sendBlockUpdated(sign.getBlockPos(),sign.getBlockState(),sign.getBlockState(),2);
            }
            data.putLong(CITY.get(i),fingerprint(level,selection(level,center,CITY.get(i))));
        }
        var saved=Nbt.getCompound(p.getPersistentData(),Player.PERSISTED_NBT_TAG);
        saved.put(KEY,data);
        p.getPersistentData().put(Player.PERSISTED_NBT_TAG,saved);
    }

    static long fingerprint(ServerLevel level,BuildSelection a) {
        long hash=1;
        for(var pos:BlockPos.betweenClosed(a.min(),a.max())) {
            var state=level.getBlockState(pos);
            hash=31*hash+state.toString().hashCode();
            if (state.hasBlockEntity() && level.getBlockEntity(pos)!=null)
                hash=31*hash+BuildJobs.capture(level.getBlockEntity(pos),level).hashCode();
        }
        return hash;
    }

    private static BuildSelection selection(ServerLevel level,BlockPos center,String id) {
        var s=ScorchedPieces.size(id);
        var min=center.offset(-s.getX()/2,0,-s.getZ()/2);
        return BuildSelection.create(level,PREFIX+id,min,min.offset(s).offset(-1,-1,-1),center);
    }

    static void saved(ServerPlayer p,BuildSelection area,long hash) {
        var saved=Nbt.getCompound(p.getPersistentData(),Player.PERSISTED_NBT_TAG);
        var data=Nbt.getCompound(saved,KEY);
        String id=ScorchedLibrary.type(area.name());
        int index=CITY.indexOf(id);
        if(index<0 || !area.dimension().equals(Nbt.getString(data,"dimension"))
                || !area.anchor().equals(BlockPos.of(Nbt.getLong(data,"origin")).offset(offset(index)))) return;
        data.putLong(id,hash);
        saved.put(KEY,data);
        p.getPersistentData().put(Player.PERSISTED_NBT_TAG,saved);
    }

    static List<BuildSelection> parts(ServerPlayer p,ServerLevel level,boolean here) {
        var data=Nbt.getCompound(Nbt.getCompound(p.getPersistentData(),Player.PERSISTED_NBT_TAG),KEY);
        var result=new ArrayList<BuildSelection>();
        var origin=BlockPos.of(Nbt.getLong(data,"origin"));
        if (!data.isEmpty()) for(int i=0;i<CITY.size();i++) {
            var id=CITY.get(i);
            var part=selection(level,origin.offset(offset(i)),id);
            if (!part.dimension().equals(Nbt.getString(data,"dimension"))) break;
            if (here && !BoundingBox.fromCorners(part.min(),part.max()).isInside(p.blockPosition())) continue;
            part.check(level);
            if (here || fingerprint(level,part)!=Nbt.getLong(data,id)) result.add(part);
        }
        if (result.isEmpty()) throw new BuildError(here ? "command.riftgun.editor.stand" : "command.riftgun.editor.unchanged");
        return result;
    }

    private Showcase() {}
}
