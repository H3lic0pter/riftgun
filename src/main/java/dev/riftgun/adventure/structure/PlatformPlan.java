package dev.riftgun.adventure.structure;

import dev.riftgun.core.nbt.Nbt;

import dev.riftgun.acid.AcidContent;
import dev.riftgun.acid.SprayerFluids;
import java.util.List;
import net.minecraft.core.BlockPos;
import net.minecraft.core.Direction;
import net.minecraft.core.registries.Registries;
import net.minecraft.nbt.CompoundTag;
import net.minecraft.resources.ResourceKey;
//? if <1.21.11 {
import net.minecraft.resources.ResourceLocation;
//?} else {
/*import net.minecraft.resources.Identifier;
*///?}
import net.minecraft.util.Mth;
import net.minecraft.util.RandomSource;
import net.minecraft.world.entity.decoration.GlowItemFrame;
import net.minecraft.world.entity.decoration.ItemFrame;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.Items;
import net.minecraft.world.level.WorldGenLevel;
import net.minecraft.world.level.block.*;
import net.minecraft.world.level.block.entity.BlockEntity;
import net.minecraft.world.level.block.entity.RandomizableContainerBlockEntity;
import net.minecraft.world.level.block.state.BlockState;
import net.minecraft.world.level.block.state.properties.ChestType;
import net.minecraft.world.level.levelgen.structure.BoundingBox;

/** Template-local coordinates are relative to the deck. Editing never runs gameplay processors. */
final class PlatformPlan {
    static final List<String> TABLES = List.of("storage","stores","workshop","maintenance","quarters","lab","control","labyrinth","corridor");
    static final int DECK_Y = 71;
    static final int SEA_SURFACE = 63;
    static final int WATERLINE = SEA_SURFACE - DECK_Y; // Y63 at the standard deck height of Y71
    static final String STORAGE = table("storage");
    static final String LOOT_TAG = "riftgun:editor_loot";
    static final int FLAGS = Block.UPDATE_CLIENTS | Block.UPDATE_KNOWN_SHAPE | Block.UPDATE_SUPPRESS_DROPS;
    private final BlockPos origin;
    private final Rotation rotation;
    private final long seed;
    private final boolean edit;
    private final boolean platform;
    private final int leaking;

    PlatformPlan(BlockPos origin, Rotation rotation, long seed, boolean edit, boolean platform) {
        this.origin = origin;
        this.rotation = rotation;
        this.seed = seed;
        this.edit = edit;
        this.platform = platform;
        int variant = (int)((seed >>> 6)%3);
        leaking = variant==2 ? -1 : 4+variant*6;
    }

    static Rotation rotation(long seed) {
        // The donated station was captured facing north, half a turn from the old generator.
        return Rotation.values()[((int)seed+2)&3];
    }

    BlockPos world(BlockPos offset) { return origin.offset(offset.rotate(rotation)); }

    void place(WorldGenLevel level, BoundingBox clip, List<BuildTemplate.Cell> cells) {
        for (var cell : cells) {
            BlockPos p = world(cell.offset());
            if (clip.isInside(p)) placeCell(level,p,cell);
        }
        finish(level,clip);
    }

    private BlockState weather(BlockPos d, BlockState state) {
        int x=d.getX(), y=d.getY(), z=d.getZ();
        if (leaking>=0 && x==leaking && z==-4 && (y==0 || y==-1)) return Blocks.AIR.defaultBlockState();
        if (leaking>=0 && x==leaking && z==-3 && y==2) return AcidContent.BLOCK.get().defaultBlockState();
        // The sealed master carries two full tanks. Never drain the tank selected to leak.
        if (state.is(AcidContent.BLOCK.get()) && y>=1 && y<=4 && Math.abs(z+1)<=1 &&
            Math.abs(x-10)<=1 && leaking!=10 && (seed&16)==0) return Blocks.AIR.defaultBlockState();
        long hash = Mth.getSeed(d) ^ seed;
        if (state.is(Industry.STEEL.get()) && (y<=WATERLINE ||
                (y<0 || y==0 && Math.max(Math.abs(x),Math.abs(z))>=10) && Math.floorMod(hash,12)==0)) return Industry.RUST.get().defaultBlockState();
        if (state.is(Industry.LAMP.get()) && !(x==-1 && y==3 && z==11)) {
            int roll = Math.floorMod(hash,20);
            int wear = roll<2 ? Fixtures.Lamp.FLICKER : roll==2 && y<0 ? Fixtures.Lamp.BROKEN : 0;
            return state.setValue(Fixtures.Lamp.WEAR,wear);
        }
        return state;
    }

    static String table(String type) {
        if (type.startsWith("scorched/")) {
            String name=type.substring(9);
            if (ScorchedLibrary.TABLES.contains(name)) return ScorchedLibrary.LOOT+name;
            if (ScorchedLibrary.TABLES.contains("household") && dev.riftgun.scorched.worldgen.settlement.ScorchedPieces.CITY.contains(name))
                return ScorchedLibrary.LOOT+"household";
        }
        if (type.equals("corridor")) return "riftgun:chests/acid_labyrinth_corridor";
        if (!TABLES.contains(type)) throw new BuildError("command.riftgun.editor.table", type);
        return type.equals("labyrinth")?"riftgun:chests/acid_labyrinth":"riftgun:chests/acid_platform/"+type;
    }

    private static boolean secondary(BlockState s) {
        return s.hasProperty(ChestBlock.TYPE) && s.getValue(ChestBlock.TYPE)==ChestType.RIGHT;
    }

    // Both chunks can reconstruct the same split from the left half's position, in either order.
    private String storageHalf(BlockPos pos, BlockState state) {
        boolean right=secondary(state);
        BlockPos left=right ? pos.relative(ChestBlock.getConnectedDirection(state)) : pos;
        RandomSource random=RandomSource.create(seed ^ Mth.getSeed(left));
        int total=3+random.nextInt(5);
        int leftRolls=1+random.nextInt(total-1);
        return STORAGE+"_"+(right ? total-leftRolls : leftRolls);
    }

    void placeCell(WorldGenLevel level, BlockPos p, BuildTemplate.Cell cell) {
        BlockState s = cell.state();
        CompoundTag data = cell.data();
        if (!edit && s.is(Blocks.STRUCTURE_BLOCK) && data!=null &&
                s.getValue(StructureBlock.MODE)==net.minecraft.world.level.block.state.properties.StructureMode.DATA) {
            String key = Nbt.getString(data, "metadata");
            if (key.startsWith("loot:") && TABLES.contains(key.substring(5))) {
                s = Blocks.BARREL.defaultBlockState();
                data = new CompoundTag();
                data.putString("LootTable",table(key.substring(5)));
            } else {
                String[] parts = key.split(":");
                if (parts.length>0 && (parts[0].equals("sprayer") || parts[0].equals("tool_frame") || parts[0].equals("core"))) {
                    Direction face = parts.length>1 ? Direction.byName(parts[1]) : Direction.NORTH;
                    if (face==null || face.getAxis().isVertical()) face=Direction.NORTH;
                    boolean core=parts[0].equals("core");
                    level.setBlock(p,core?AcidContent.BLOCK.get().defaultBlockState():Blocks.AIR.defaultBlockState(),FLAGS);
                    hang(level,p,rotation.rotate(face),parts[0]);
                }
                return;
            }
        }
        if (platform && !edit) s=weather(cell.offset(),s);
        s=s.rotate(rotation);
        level.setBlock(p,s,FLAGS);
        if (s.is(AcidContent.BLOCK.get()) && !edit) level.scheduleTick(p,AcidContent.SOURCE.get(),15);
        if (data==null || !s.hasBlockEntity()) return;
        BlockEntity be=level.getBlockEntity(p);
        if (be==null) return;
        CompoundTag copy=data.copy();
        String loot=Nbt.getString(copy, "LootTable");
        if (!loot.isEmpty()) {
            copy.remove("LootTable");
            copy.remove("LootTableSeed");
            copy.remove("Items");
        }
        //? if <1.21.11 {
        be.loadWithComponents(copy,level.registryAccess());
        // WorldGenRegion materializes the device but leaves a DUMMY tag in the protochunk.
        // Keep only the wired entity so mining a freshly generated lens cannot revive the placeholder.
        if (be instanceof dev.riftgun.scorched.relic.SolarDevice
                && level instanceof net.minecraft.server.level.WorldGenRegion
                && level.getChunk(p) instanceof net.minecraft.world.level.chunk.ProtoChunk chunk) {
            var pending=chunk.getBlockEntityNbt(p);
            if (pending!=null && "DUMMY".equals(pending.getString("id"))) {
                chunk.removeBlockEntity(p);
                chunk.setBlockEntity(be);
            }
        }
        //?} else {
        /*be.loadWithComponents(net.minecraft.world.level.storage.TagValueInput.create(
            net.minecraft.util.ProblemReporter.DISCARDING, level.registryAccess(), copy));
        *///?}
        boolean split=!edit && STORAGE.equals(loot) && s.hasProperty(ChestBlock.TYPE)
            && s.getValue(ChestBlock.TYPE)!=ChestType.SINGLE;
        if (split) loot=storageHalf(p,s);
        if (!loot.isEmpty() && be instanceof RandomizableContainerBlockEntity container && (split || !secondary(s))) {
            if (edit) container.getPersistentData().putString(LOOT_TAG,loot);
            //? if <1.21.11 {
            else container.setLootTable(ResourceKey.create(Registries.LOOT_TABLE,ResourceLocation.parse(loot)),seed ^ p.asLong());
            //?} else {
            /*else {
                if (loot.startsWith(ScorchedLibrary.LOOT) && !loot.equals(ScorchedLibrary.LOOT+"outpost"))
                    loot=ScorchedLibrary.cabinetTable(loot.substring(ScorchedLibrary.LOOT.length()));
                container.setLootTable(ResourceKey.create(Registries.LOOT_TABLE,Identifier.parse(loot)),seed ^ p.asLong());
            }
            *///?}
        }
        be.setChanged();
        if (level instanceof net.minecraft.server.level.ServerLevel server)
            server.sendBlockUpdated(p,s,s,Block.UPDATE_CLIENTS);
    }

    void finish(WorldGenLevel level, BoundingBox clip) {
        if (edit || !platform) return;
        for (int x : new int[]{-10,10}) for (int z : new int[]{-10,10})
            for (int i=-1;i<=1;i++) for (int j=-1;j<=1;j++) footing(level,clip,x+i,z+j,false);
        footing(level,clip,-6,-2,true);
    }

    private void footing(WorldGenLevel level, BoundingBox clip, int x, int z, boolean shaft) {
        BlockPos top=world(new BlockPos(x,-12,z));
        if (!clip.isInside(top)) return;
        //? if <1.21.11 {
        for (BlockPos p=top;p.getY()>level.getMinBuildHeight();p=p.below()) {
        //?} else {
        /*for (BlockPos p=top;p.getY()>level.getMinY();p=p.below()) {
        *///?}
            var existing=level.getBlockState(p);
            // Waterlogged blocks (including chests) are solid footing, even below the preview bounds.
            if (!existing.isAir() && !(existing.getBlock() instanceof LiquidBlock)) break;
            // Supports start twelve blocks below the deck, entirely under the waterline.
            var material = shaft || p.getY()%10==0 ? Industry.RUST.get() : Blocks.POLISHED_DEEPSLATE;
            level.setBlock(p,material.defaultBlockState(),FLAGS);
        }
    }

    // Use the air cell's chunk, not the backing block's, to own the frame across chunk seams.
    private void hang(WorldGenLevel level, BlockPos pos, Direction face, String type) {
        boolean reward=!type.equals("tool_frame");
        ItemFrame frame = reward ? new GlowItemFrame(level.getLevel(),pos,face) : new ItemFrame(level.getLevel(),pos,face);
        ItemStack stack = new ItemStack(type.equals("core") ? AcidContent.CORE.get() :
            reward ? AcidContent.SPRAYER.get() : Items.SHEARS);
        if (type.equals("sprayer")) SprayerFluids.fill(stack);
        frame.setItem(stack,false);
        level.addFreshEntity(frame);
    }
}
