package dev.riftgun.adventure.structure;

import it.unimi.dsi.fastutil.longs.LongOpenHashSet;
import net.minecraft.core.HolderLookup;
import net.minecraft.nbt.CompoundTag;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.world.level.saveddata.SavedData;

/** One set per sea dimension. Keys are structure start chunks, never map ids or player ids. */
final class LabyrinthVisits extends SavedData {
    private static final net.minecraft.world.level.saveddata.SavedDataType<LabyrinthVisits> TYPE =
        new net.minecraft.world.level.saveddata.SavedDataType<>(net.minecraft.resources.Identifier.parse("riftgun:labyrinth_visits"),
            LabyrinthVisits::new, CompoundTag.CODEC.xmap(tag -> {
                var data = new LabyrinthVisits();
                tag.getLongArray("Starts").ifPresent(starts -> data.chunks.addAll(new LongOpenHashSet(starts)));
                return data;
            }, LabyrinthVisits::save), null);
    private final LongOpenHashSet chunks=new LongOpenHashSet();

    static LabyrinthVisits get(ServerLevel world) {
        return world.getDataStorage().computeIfAbsent(TYPE);
    }

    boolean contains(long start) { return chunks.contains(start); }
    void enter(long start) { if (chunks.add(start)) setDirty(); }

    private CompoundTag save() {
        CompoundTag tag = new CompoundTag();
        tag.putLongArray("Starts",chunks.toLongArray());
        return tag;
    }
}
