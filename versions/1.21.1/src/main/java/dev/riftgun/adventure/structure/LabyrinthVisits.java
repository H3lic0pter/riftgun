package dev.riftgun.adventure.structure;

import it.unimi.dsi.fastutil.longs.LongOpenHashSet;
import net.minecraft.core.HolderLookup;
import net.minecraft.nbt.CompoundTag;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.world.level.saveddata.SavedData;

/** One set per sea dimension. Keys are structure start chunks, never map ids or player ids. */
final class LabyrinthVisits extends SavedData {
    private static final Factory<LabyrinthVisits> FACTORY=new Factory<>(LabyrinthVisits::new,(tag,registries)->{
        var data=new LabyrinthVisits();
        data.chunks.addAll(new LongOpenHashSet(tag.getLongArray("Starts")));
        return data;
    });
    private final LongOpenHashSet chunks=new LongOpenHashSet();

    static LabyrinthVisits get(ServerLevel world) {
        return world.getDataStorage().computeIfAbsent(FACTORY,"riftgun_labyrinth_visits");
    }

    boolean contains(long start) { return chunks.contains(start); }
    void enter(long start) { if (chunks.add(start)) setDirty(); }

    @Override public CompoundTag save(CompoundTag tag, HolderLookup.Provider registries) {
        tag.putLongArray("Starts",chunks.toLongArray());
        return tag;
    }
}
