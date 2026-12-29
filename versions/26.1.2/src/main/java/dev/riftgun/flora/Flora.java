package dev.riftgun.flora;

import com.mojang.serialization.MapCodec;
import dev.riftgun.RiftGun;
import java.util.List;
import java.util.function.BiConsumer;
import java.util.function.Supplier;
import net.minecraft.core.BlockPos;
import net.minecraft.core.Direction;
import net.minecraft.core.registries.Registries;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.util.RandomSource;
import net.minecraft.world.item.BlockItem;
import net.minecraft.world.item.Item;
import net.minecraft.world.item.Items;
import net.minecraft.world.food.FoodProperties;
import net.minecraft.world.item.context.BlockPlaceContext;
import net.minecraft.world.level.*;
import net.minecraft.world.level.block.*;
import net.minecraft.world.level.block.state.BlockBehaviour.OffsetType;
import net.minecraft.world.level.block.state.BlockBehaviour.Properties;
import net.minecraft.world.level.block.state.BlockState;
import net.minecraft.world.level.block.state.StateDefinition;
import net.minecraft.world.level.block.state.properties.BlockStateProperties;
import net.minecraft.world.level.levelgen.feature.Feature;
import net.minecraft.world.level.levelgen.structure.StructureType;
import net.minecraft.world.level.levelgen.structure.pieces.StructurePieceType;
import net.minecraft.world.phys.shapes.CollisionContext;
import net.minecraft.world.phys.shapes.VoxelShape;
import net.neoforged.bus.api.IEventBus;
import net.neoforged.neoforge.registries.DeferredRegister;

public final class Flora {
    private static final DeferredRegister<Block> BLOCKS = DeferredRegister.create(Registries.BLOCK, RiftGun.MOD_ID);
    private static final DeferredRegister<Item> ITEMS = DeferredRegister.create(Registries.ITEM, RiftGun.MOD_ID);
    private static final DeferredRegister<Feature<?>> FEATURES = DeferredRegister.create(Registries.FEATURE, RiftGun.MOD_ID);
    private static final DeferredRegister<StructureType<?>> TYPES = DeferredRegister.create(Registries.STRUCTURE_TYPE, RiftGun.MOD_ID);
    private static final DeferredRegister<StructurePieceType> PIECES = DeferredRegister.create(Registries.STRUCTURE_PIECE, RiftGun.MOD_ID);

    public static final Supplier<Block> SOIL = block("mycelium", key -> new Soil(Properties.ofFullCopy(Blocks.DIRT).setId(key).sound(SoundType.GRASS)));
    public static final Supplier<Block> STEM = block("mushroom_stem", key -> new Block(Properties.ofFullCopy(Blocks.MUSHROOM_STEM).setId(key)));
    public static final Supplier<Block> CAP = block("mushroom_cap", key -> new Cap(Properties.ofFullCopy(Blocks.RED_MUSHROOM_BLOCK).setId(key)
        .lightLevel(s -> s.getValue(HugeMushroomBlock.DOWN) ? 12 : 7)));
    public static final Supplier<Block> MUSHROOM = block("mushroom", key -> new Mushroom(plant(9).setId(key).offsetType(OffsetType.XZ)));
    public static final Supplier<Block> FLOWER = block("flower", key -> new Herb(plant(10).setId(key).offsetType(OffsetType.XZ)));
    public static final Supplier<Block> SPROUT = block("sprout", key -> new Herb(plant(0).setId(key).offsetType(OffsetType.XYZ)));
    public static final Supplier<Block> VINE = block("vines", key -> new Vine(plant(0).setId(key)
        .lightLevel(s -> s.getValue(Vine.TIP) ? 6 : 0)));
    public static final Supplier<Item> SPORE_DUST = ITEMS.register("fluorescent_spore_dust", id ->
        new Item(new Item.Properties().setId(net.minecraft.resources.ResourceKey.create(Registries.ITEM, id))));
    public static final Supplier<Item> STEW = ITEMS.register("fluorescent_mushroom_stew", id ->
        new Item(new Item.Properties().setId(net.minecraft.resources.ResourceKey.create(Registries.ITEM, id))
            .stacksTo(16).usingConvertsTo(Items.BOWL).food(new FoodProperties.Builder()
                .nutrition(8).saturationModifier(0.6f).alwaysEdible().build())));
    static final Supplier<StructureType<Landmark>> LANDMARK = TYPES.register("giant_mushroom", () -> () -> Landmark.CODEC);
    static final Supplier<StructurePieceType> PIECE = PIECES.register("giant_mushroom", () -> Landmark.Piece::new);
    public static BiConsumer<Level, BlockPos> spores = (level, pos) -> {};

    private static Properties plant(int light) {
        return Properties.of().noCollision().instabreak().sound(SoundType.GRASS).lightLevel(s -> light);
    }

    private static Supplier<Block> block(String name, java.util.function.Function<net.minecraft.resources.ResourceKey<Block>, Block> factory) {
        String id = "fluorescent_" + name;
        var block = BLOCKS.register(id, idKey -> factory.apply(net.minecraft.resources.ResourceKey.create(Registries.BLOCK, idKey)));
        ITEMS.register(id, key -> new BlockItem(block.get(), new Item.Properties()
            .setId(net.minecraft.resources.ResourceKey.create(Registries.ITEM, key)).useBlockDescriptionPrefix()));
        return block;
    }

    public static List<Item> items() {
        return ITEMS.getEntries().stream().<Item>map(holder -> holder.get()).toList();
    }

    public static void register(IEventBus bus) {
        FEATURES.register("fungal_grove", GroveFeature::new);
        BLOCKS.register(bus);
        ITEMS.register(bus);
        FEATURES.register(bus);
        TYPES.register(bus);
        PIECES.register(bus);
    }

    static final class Soil extends Block implements BonemealableBlock {
        Soil(Properties p) { super(p); }
        public boolean isValidBonemealTarget(LevelReader w, BlockPos p, BlockState s) {
            return w.getBlockState(p.above()).isAir();
        }
        public boolean isBonemealSuccess(Level w, RandomSource r, BlockPos p, BlockState s) { return true; }
        public void performBonemeal(ServerLevel w, RandomSource r, BlockPos p, BlockState s) {
            GroveFeature.patch(w, p.above(), r, MUSHROOM.get(), 6);
            GroveFeature.patch(w, p.above(), r, FLOWER.get(), 4);
            GroveFeature.patch(w, p.above(), r, SPROUT.get(), 18);
        }
    }

    static class Herb extends VegetationBlock {
        private static final MapCodec<Herb> CODEC = simpleCodec(Herb::new);
        private static final VoxelShape SHAPE = box(3, 0, 3, 13, 11, 13);
        Herb(Properties p) { super(p); }
        @Override protected MapCodec<? extends VegetationBlock> codec() { return CODEC; }
        @Override protected boolean mayPlaceOn(BlockState s, BlockGetter w, BlockPos p) {
            return s.is(SOIL.get()) || super.mayPlaceOn(s, w, p);
        }
        @Override protected float getMaxVerticalOffset() { return 2.0F / 16; }
        @Override protected VoxelShape getShape(BlockState s, BlockGetter w, BlockPos p, CollisionContext c) {
            var offset = s.getOffset(p);
            return SHAPE.move(offset.x, offset.y, offset.z);
        }
    }

    static final class Mushroom extends Herb implements BonemealableBlock {
        private static final MapCodec<Mushroom> CODEC = simpleCodec(Mushroom::new);
        Mushroom(Properties p) { super(p); }
        @Override protected MapCodec<Mushroom> codec() { return CODEC; }
        @Override protected float getMaxHorizontalOffset() { return 3.0F / 16; }
        public boolean isValidBonemealTarget(LevelReader w, BlockPos p, BlockState s) {
            return w.getBlockState(p.below()).is(SOIL.get());
        }
        public boolean isBonemealSuccess(Level w, RandomSource r, BlockPos p, BlockState s) {
            return r.nextFloat() < 0.4F;
        }
        public void performBonemeal(ServerLevel w, RandomSource r, BlockPos p, BlockState s) {
            int roll = r.nextInt(100);
            MushroomPlan.grow(w, p, r, roll < 50 ? 0 : roll < 85 ? 1 : 2, true);
        }
    }

    static final class Vine extends Block {
        static final net.minecraft.world.level.block.state.properties.BooleanProperty TIP =
            net.minecraft.world.level.block.state.properties.BooleanProperty.create("tip");
        Vine(Properties p) {
            super(p);
            registerDefaultState(defaultBlockState().setValue(TIP, true));
        }
        @Override protected void createBlockStateDefinition(StateDefinition.Builder<Block, BlockState> b) {
            b.add(TIP);
        }
        @Override protected boolean canSurvive(BlockState s, LevelReader w, BlockPos p) {
            var above = w.getBlockState(p.above());
            return above.is(CAP.get()) || above.is(this);
        }
        @Override public BlockState getStateForPlacement(BlockPlaceContext c) {
            return defaultBlockState().setValue(TIP,
                !c.getLevel().getBlockState(c.getClickedPos().below()).is(this));
        }
        @Override protected BlockState updateShape(BlockState s, LevelReader w, net.minecraft.world.level.ScheduledTickAccess ticks,
                BlockPos p, Direction d, BlockPos q, BlockState n, RandomSource random) {
            if (d == Direction.UP && !canSurvive(s, w, p)) return Blocks.AIR.defaultBlockState();
            return d == Direction.DOWN ? s.setValue(TIP, !n.is(this)) : s;
        }
    }

    static final class Cap extends HugeMushroomBlock {
        Cap(Properties p) { super(p); }
        @Override protected void createBlockStateDefinition(StateDefinition.Builder<Block, BlockState> b) {
            super.createBlockStateDefinition(b);
            b.add(BlockStateProperties.HORIZONTAL_FACING);
        }
        static boolean exposed(BlockState below) {
            return !below.is(CAP.get()) && !below.canOcclude();
        }
        @Override public BlockState getStateForPlacement(BlockPlaceContext c) {
            return super.getStateForPlacement(c).setValue(DOWN, exposed(c.getLevel().getBlockState(c.getClickedPos().below())))
                .setValue(BlockStateProperties.HORIZONTAL_FACING, c.getHorizontalDirection());
        }
        @Override protected BlockState updateShape(BlockState s, LevelReader w, net.minecraft.world.level.ScheduledTickAccess ticks,
                BlockPos p, Direction d, BlockPos q, BlockState n, RandomSource random) {
            return d == Direction.DOWN ? s.setValue(DOWN, exposed(n)) : super.updateShape(s, w, ticks, p, d, q, n, random);
        }
        @Override public void animateTick(BlockState state, Level level, BlockPos pos, RandomSource random) {
            if (state.getValue(DOWN) && random.nextInt(12) == 0) spores.accept(level, pos);
        }
    }

    private Flora() {}
}
