package dev.riftgun.adventure;

import com.mojang.serialization.MapCodec;
import net.minecraft.core.BlockPos;
import net.minecraft.core.Direction;
import net.minecraft.core.registries.Registries;
import net.minecraft.world.Containers;
import net.minecraft.world.InteractionResult;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.inventory.MenuType;
import net.minecraft.world.item.BlockItem;
import net.minecraft.world.item.Item;
import net.minecraft.world.item.context.BlockPlaceContext;
import net.minecraft.world.item.crafting.RecipeSerializer;
import net.minecraft.world.item.crafting.RecipeType;
import net.minecraft.world.level.Level;
import net.minecraft.world.level.block.*;
import net.minecraft.world.level.block.entity.*;
import net.minecraft.world.level.block.state.BlockState;
import net.minecraft.world.level.block.state.StateDefinition;
import net.minecraft.world.level.block.state.properties.BlockStateProperties;
import net.minecraft.world.phys.BlockHitResult;
import net.neoforged.bus.api.IEventBus;
import net.neoforged.neoforge.capabilities.Capabilities;
import net.neoforged.neoforge.capabilities.RegisterCapabilitiesEvent;
import net.neoforged.neoforge.common.extensions.IMenuTypeExtension;
import net.neoforged.neoforge.items.wrapper.SidedInvWrapper;
import net.neoforged.neoforge.registries.DeferredRegister;

public final class Analyzer extends BaseEntityBlock {
    private static final String ID = "coordinate_analyzer";
    private static final DeferredRegister<Block> BLOCKS = DeferredRegister.create(Registries.BLOCK, "riftgun");
    private static final DeferredRegister<Item> ITEMS = DeferredRegister.create(Registries.ITEM, "riftgun");
    private static final DeferredRegister<BlockEntityType<?>> ENTITIES = DeferredRegister.create(Registries.BLOCK_ENTITY_TYPE, "riftgun");
    private static final DeferredRegister<MenuType<?>> MENUS = DeferredRegister.create(Registries.MENU, "riftgun");
    private static final DeferredRegister<RecipeSerializer<?>> SERIALIZERS = DeferredRegister.create(Registries.RECIPE_SERIALIZER, "riftgun");
    private static final DeferredRegister<RecipeType<?>> TYPES = DeferredRegister.create(Registries.RECIPE_TYPE, "riftgun");

    public static final java.util.function.Supplier<Analyzer> BLOCK = BLOCKS.register(ID, () -> new Analyzer(
        Properties.ofFullCopy(Blocks.IRON_BLOCK).strength(3.5f).lightLevel(s -> s.getValue(BlockStateProperties.LIT) ? 5 : 0)));
    public static final java.util.function.Supplier<BlockItem> ITEM = ITEMS.register(ID, () -> new BlockItem(BLOCK.get(), new Item.Properties()));
    static final java.util.function.Supplier<BlockEntityType<AnalyzerEntity>> ENTITY = ENTITIES.register(ID,
        () -> BlockEntityType.Builder.of(AnalyzerEntity::new, BLOCK.get()).build(null));
    public static final java.util.function.Supplier<MenuType<AnalyzerMenu>> MENU = MENUS.register(ID,
        () -> IMenuTypeExtension.create(AnalyzerMenu::new));
    static final java.util.function.Supplier<AnalysisRecipe.Serializer> SERIALIZER = SERIALIZERS.register("analysis", AnalysisRecipe.Serializer::new);
    public static final java.util.function.Supplier<RecipeType<AnalysisRecipe>> TYPE = TYPES.register("analysis",
        () -> new RecipeType<AnalysisRecipe>() { @Override public String toString() { return "riftgun:analysis"; } });

    public static void register(IEventBus bus) {
        BLOCKS.register(bus);
        ITEMS.register(bus);
        ENTITIES.register(bus);
        MENUS.register(bus);
        SERIALIZERS.register(bus);
        TYPES.register(bus);
        bus.addListener(Analyzer::capabilities);
    }

    private static void capabilities(RegisterCapabilitiesEvent event) {
        event.registerBlockEntity(Capabilities.ItemHandler.BLOCK, ENTITY.get(),
            (machine, side) -> side == null ? null : new SidedInvWrapper(machine, side));
    }

    private Analyzer(Properties properties) {
        super(properties);
        registerDefaultState(defaultBlockState().setValue(BlockStateProperties.HORIZONTAL_FACING, Direction.NORTH)
            .setValue(BlockStateProperties.LIT, false));
    }

    @Override public MapCodec<Analyzer> codec() { return simpleCodec(Analyzer::new); }
    @Override protected void createBlockStateDefinition(StateDefinition.Builder<Block, BlockState> builder) {
        builder.add(BlockStateProperties.HORIZONTAL_FACING, BlockStateProperties.LIT);
    }
    @Override public BlockState getStateForPlacement(BlockPlaceContext context) {
        return defaultBlockState().setValue(BlockStateProperties.HORIZONTAL_FACING, context.getHorizontalDirection().getOpposite());
    }
    @Override protected RenderShape getRenderShape(BlockState state) { return RenderShape.MODEL; }
    @Override public BlockEntity newBlockEntity(BlockPos pos, BlockState state) { return new AnalyzerEntity(pos, state); }
    @Override public <T extends BlockEntity> BlockEntityTicker<T> getTicker(Level level, BlockState state, BlockEntityType<T> type) {
        return level.isClientSide ? null : createTickerHelper(type, ENTITY.get(), AnalyzerEntity::tick);
    }
    @Override protected InteractionResult useWithoutItem(BlockState state, Level level, BlockPos pos, Player player, BlockHitResult hit) {
        if (!level.isClientSide && level.getBlockEntity(pos) instanceof AnalyzerEntity machine)
            player.openMenu(machine, machine::writeOptions);
        return InteractionResult.sidedSuccess(level.isClientSide);
    }
    @Override protected void onRemove(BlockState state, Level level, BlockPos pos, BlockState next, boolean moved) {
        Containers.dropContentsOnDestroy(state, next, level, pos);
        super.onRemove(state, level, pos, next, moved);
    }
}
