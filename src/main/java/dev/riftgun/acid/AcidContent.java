package dev.riftgun.acid;

import dev.riftgun.core.RiftConstants;
import net.minecraft.core.BlockPos;
import net.minecraft.core.Direction;
import net.minecraft.core.registries.Registries;
import net.minecraft.world.level.BlockGetter;
import net.minecraft.world.level.Level;
import net.minecraft.world.level.LevelAccessor;
import net.minecraft.world.level.block.state.BlockState;
import net.minecraft.world.level.block.state.StateDefinition;
import net.minecraft.world.level.material.FluidState;
import net.minecraft.sounds.SoundEvents;
import net.minecraft.world.effect.MobEffect;
import net.minecraft.world.item.BucketItem;
import net.minecraft.world.item.Item;
import net.minecraft.world.item.Items;
import net.minecraft.world.level.block.Block;
import net.minecraft.world.level.block.Blocks;
import net.minecraft.world.level.block.LiquidBlock;
import net.minecraft.world.level.block.state.BlockBehaviour;
import net.minecraft.world.level.material.Fluid;
import net.neoforged.bus.api.IEventBus;
import net.neoforged.neoforge.common.SoundActions;
import net.neoforged.neoforge.fluids.BaseFlowingFluid;
import net.neoforged.neoforge.fluids.FluidType;
import net.neoforged.neoforge.registries.DeferredHolder;
import net.neoforged.neoforge.registries.DeferredRegister;
import net.neoforged.neoforge.registries.NeoForgeRegistries;

public final class AcidContent {
    private static final String MOD = RiftConstants.MOD_ID;
    private static final int LIGHT = 12;
    private static final DeferredRegister<FluidType> TYPES = DeferredRegister.create(NeoForgeRegistries.Keys.FLUID_TYPES, MOD);
    private static final DeferredRegister<Fluid> FLUIDS = DeferredRegister.create(Registries.FLUID, MOD);
    private static final DeferredRegister<Block> BLOCKS = DeferredRegister.create(Registries.BLOCK, MOD);
    private static final DeferredRegister<Item> ITEMS = DeferredRegister.create(Registries.ITEM, MOD);
    private static final DeferredRegister<MobEffect> EFFECTS = DeferredRegister.create(Registries.MOB_EFFECT, MOD);

    private static final DeferredRegister<net.minecraft.world.entity.EntityType<?>> ENTITIES =
        DeferredRegister.create(Registries.ENTITY_TYPE, MOD);
    private static final DeferredRegister<net.minecraft.world.item.crafting.RecipeSerializer<?>> RECIPES =
        DeferredRegister.create(Registries.RECIPE_SERIALIZER, MOD);
    public static final DeferredHolder<net.minecraft.world.item.crafting.RecipeSerializer<?>,
            net.minecraft.world.item.crafting.RecipeSerializer<SprayerRefillRecipe>> REFILL =
        RECIPES.register("sprayer_refill", SprayerRefillRecipe::serializer);
    public static final DeferredHolder<net.minecraft.world.entity.EntityType<?>,
            net.minecraft.world.entity.EntityType<AcidMistEntity>> MIST = ENTITIES.register("acid_mist",
        () -> net.minecraft.world.entity.EntityType.Builder.<AcidMistEntity>of(
            AcidMistEntity::new, net.minecraft.world.entity.MobCategory.MISC)
            .sized(0.1F, 0.1F).noSave().noSummon().clientTrackingRange(5).updateInterval(80)
            //? if >=1.21.11 {
            /*.build(net.minecraft.resources.ResourceKey.create(Registries.ENTITY_TYPE,
                net.minecraft.resources.Identifier.fromNamespaceAndPath(MOD, "acid_mist"))));
            *///?} else {
            .build("riftgun:acid_mist"));
            //?}
    public static final DeferredHolder<Item, Item> CORE = ITEMS.register("eternal_acid_core",
        //? if >=1.21.11 {
        /*id -> new Item(new Item.Properties().rarity(net.minecraft.world.item.Rarity.EPIC).stacksTo(1).setId(net.minecraft.resources.ResourceKey.create(Registries.ITEM, id))));
        *///?} else {
        () -> new Item(new Item.Properties().rarity(net.minecraft.world.item.Rarity.EPIC).stacksTo(1)));
        //?}
    public static final DeferredHolder<Item, AcidSprayerItem> SPRAYER = ITEMS.register("acid_sprayer",
        //? if >=1.21.11 {
        /*id -> new AcidSprayerItem(new Item.Properties().rarity(net.minecraft.world.item.Rarity.EPIC).stacksTo(1).setId(net.minecraft.resources.ResourceKey.create(Registries.ITEM, id))));
        *///?} else {
        () -> new AcidSprayerItem(new Item.Properties().rarity(net.minecraft.world.item.Rarity.EPIC).stacksTo(1)));
        //?}

    public static final DeferredHolder<MobEffect, CorrosionEffect> CORROSION =
        EFFECTS.register("corrosion", CorrosionEffect::new);
    public static final DeferredHolder<FluidType, FluidType> TYPE = TYPES.register("acid",
        () -> new FluidType(FluidType.Properties.create()
            .descriptionId("fluid.riftgun.acid")
            //? if >=1.21.11 {
            /*.isWaterLike(true)
            *///?}
            .canConvertToSource(false).canDrown(true).canSwim(true).canExtinguish(true)
            .supportsBoating(false).fallDistanceModifier(0).lightLevel(LIGHT).viscosity(3000)
            .sound(SoundActions.BUCKET_FILL, SoundEvents.BUCKET_FILL)
            .sound(SoundActions.BUCKET_EMPTY, SoundEvents.BUCKET_EMPTY)));
    public static final DeferredHolder<Fluid, BaseFlowingFluid> SOURCE =
        FLUIDS.register("acid", Source::new);
    public static final DeferredHolder<Fluid, BaseFlowingFluid> FLOWING =
        FLUIDS.register("flowing_acid", Flowing::new);
    public static final DeferredHolder<Block, LiquidBlock> BLOCK = BLOCKS.register("acid",
        //? if >=1.21.11 {
        /*id -> new LiquidBlock(SOURCE.get(), blockProperties().setId(net.minecraft.resources.ResourceKey.create(Registries.BLOCK, id))));
        *///?} else {
        () -> new LiquidBlock(SOURCE.get(), blockProperties()));
        //?}
    public static final DeferredHolder<Item, BucketItem> BUCKET = ITEMS.register("acid_bucket",
        //? if >=1.21.11 {
        /*id -> new BucketItem(SOURCE.get(), bucketProperties().setId(net.minecraft.resources.ResourceKey.create(Registries.ITEM, id))));
        *///?} else {
        () -> new BucketItem(SOURCE.get(), bucketProperties()));
        //?}

    private static BlockBehaviour.Properties blockProperties() {
        // Render the liquid at full brightness without extending its light into nearby blocks.
        return BlockBehaviour.Properties.ofFullCopy(Blocks.WATER).noLootTable()
            .lightLevel(state -> LIGHT).emissiveRendering((state, level, pos) -> true);
    }

    private static Item.Properties bucketProperties() {
        return new Item.Properties().craftRemainder(Items.BUCKET).stacksTo(1);
    }

    private static BaseFlowingFluid.Properties properties() {
        return new BaseFlowingFluid.Properties(TYPE::get, SOURCE::get, FLOWING::get)
            .bucket(BUCKET::get).block(BLOCK::get).slopeFindDistance(5).levelDecreasePerBlock(1).tickRate(15);
    }

    static net.minecraft.world.entity.Entity mistTarget(net.minecraft.world.entity.Entity hit) {
        return hit instanceof net.neoforged.neoforge.entity.PartEntity<?> part ? part.getParent() : hit;
    }

    public static void register(IEventBus bus) {
        var densities = DeferredRegister.create(Registries.DENSITY_FUNCTION_TYPE, MOD);
        densities.register("origin_distance", () -> dev.riftgun.adventure.OriginIsland.INSTANCE.codec().codec());
        densities.register(bus);
        TYPES.register(bus);
        FLUIDS.register(bus);
        BLOCKS.register(bus);
        ITEMS.register(bus);
        EFFECTS.register(bus);
        ENTITIES.register(bus);
        RECIPES.register(bus);
    }

    @FunctionalInterface
    public interface SurfaceEffect {
        void sample(Level level, BlockPos pos, FluidState fluid, net.minecraft.util.RandomSource random);
    }

    private static volatile SurfaceEffect surfaceEffect;

    public static void setSurfaceEffect(SurfaceEffect effect) {
        surfaceEffect = effect;
    }

    private abstract static class Acid extends BaseFlowingFluid {
        Acid() {
            super(properties());
        }

        @Override
        protected void animateTick(Level level, BlockPos pos, FluidState fluid, net.minecraft.util.RandomSource random) {
            var effect = surfaceEffect;
            if (effect != null && level.isClientSide() && level.isEmptyBlock(pos.above())) {
                effect.sample(level, pos, fluid, random);
            }
        }

        @Override
        protected boolean canBeReplacedWith(FluidState state, BlockGetter world, BlockPos pos,
                                            Fluid incoming, Direction direction) {
            return false;
        }

        @Override
        protected void spreadTo(LevelAccessor world, BlockPos pos, BlockState state,
                                Direction direction, FluidState target) {
            if (!state.getFluidState().isEmpty() && !isSame(state.getFluidState().getType())) return;
            super.spreadTo(world, pos, state, direction, target);
        }

        @Override
        //? if >=1.21.11 {
        /*protected FluidState getNewLiquid(net.minecraft.server.level.ServerLevel level, BlockPos pos, BlockState state) {
        *///?} else {
        protected FluidState getNewLiquid(net.minecraft.world.level.Level level, BlockPos pos, BlockState state) {
        //?}
            FluidState next = super.getNewLiquid(level, pos, state);
            if (next.isEmpty() || next.isSource() || next.getValue(FALLING)) return next;
            // Flat terrain: 8 (source) → 6 → 5 → 3 → 2 → 1. Leave falling columns intact.
            int amount = next.getAmount();
            return amount == 7 || amount == 4 ? getFlowing(amount - 1, false) : next;
        }
    }

    private static final class Source extends Acid {
        @Override public int getAmount(FluidState state) { return 8; }
        @Override public boolean isSource(FluidState state) { return true; }
    }

    private static final class Flowing extends Acid {
        Flowing() {
            registerDefaultState(getStateDefinition().any().setValue(LEVEL, 7));
        }

        @Override
        protected void createFluidStateDefinition(StateDefinition.Builder<Fluid, FluidState> builder) {
            super.createFluidStateDefinition(builder);
            builder.add(LEVEL);
        }

        @Override public int getAmount(FluidState state) { return state.getValue(LEVEL); }
        @Override public boolean isSource(FluidState state) { return false; }
    }

    private AcidContent() {}
}
