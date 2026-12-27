package dev.riftgun.scorched;

import com.google.common.collect.ImmutableSet;
import net.minecraft.core.registries.Registries;
import net.minecraft.resources.ResourceKey;
import net.minecraft.sounds.SoundEvents;
import net.minecraft.world.entity.ai.village.poi.PoiType;
import net.minecraft.world.entity.npc.villager.VillagerProfession;
import net.minecraft.world.entity.npc.villager.VillagerType;
import net.minecraft.world.item.*;
import net.minecraft.world.level.block.*;
import net.minecraft.world.level.block.entity.BlockEntityType;
import net.minecraft.world.level.block.state.BlockBehaviour;
import net.neoforged.bus.api.IEventBus;
import net.neoforged.neoforge.registries.DeferredRegister;
import java.util.function.Function;
import java.util.function.Supplier;

public final class CityContent {
    public static Block cabinet(boolean vault) {
        return CABINET.get();
    }
    private static final DeferredRegister<Block> BLOCKS = DeferredRegister.create(Registries.BLOCK,"riftgun");
    private static final DeferredRegister<Item> ITEMS = DeferredRegister.create(Registries.ITEM,"riftgun");
    private static final DeferredRegister<PoiType> POIS = DeferredRegister.create(Registries.POINT_OF_INTEREST_TYPE,"riftgun");
    private static final DeferredRegister<VillagerType> TYPES = DeferredRegister.create(Registries.VILLAGER_TYPE,"riftgun");
    private static final DeferredRegister<VillagerProfession> JOBS = DeferredRegister.create(Registries.VILLAGER_PROFESSION,"riftgun");

    public static final Supplier<VillagerType> TYPE = TYPES.register("scorched", () -> new VillagerType());
    public static final Supplier<Block> BED = block("stone_bed", p -> new BedBlock(DyeColor.WHITE,p.noOcclusion()) {
        @Override public net.minecraft.world.level.block.entity.BlockEntity newBlockEntity(
                net.minecraft.core.BlockPos pos, net.minecraft.world.level.block.state.BlockState state) { return new StoneBedEntity(pos,state); }
        @Override protected RenderShape getRenderShape(net.minecraft.world.level.block.state.BlockState state) {
            return RenderShape.MODEL;
        }
    });
    private static final DeferredRegister<BlockEntityType<?>> ENTITIES =
        DeferredRegister.create(Registries.BLOCK_ENTITY_TYPE, "riftgun");
    private static final Supplier<BlockEntityType<StoneBedEntity>> BED_ENTITY = ENTITIES.register("stone_bed",
        () -> new BlockEntityType<>(StoneBedEntity::new, BED.get()));

    private static final class StoneBedEntity extends net.minecraft.world.level.block.entity.BlockEntity {
        StoneBedEntity(net.minecraft.core.BlockPos pos, net.minecraft.world.level.block.state.BlockState state) {
            super(BED_ENTITY.get(),pos,state);
        }
    }

    public static final Supplier<Block> CABINET = block("stone_cabinet", BarrelBlock::new);
    public static final Supplier<Block> FARM = block("berry_table", p -> new BerryTable(p.randomTicks()));
    public static final Supplier<Block> PRESS = block("juice_press", Block::new);
    public static final Supplier<Block> SORTER = block("ore_sorter", Block::new);
    public static final Supplier<VillagerProfession> GROWER = job("berry_grower", FARM);
    static {
        job("juicer", PRESS);
        job("miner", SORTER);
    }

    private static Supplier<Block> block(String name, Function<BlockBehaviour.Properties,Block> create) {
        var block = BLOCKS.register(name, id -> create.apply(BlockBehaviour.Properties.ofFullCopy(Blocks.STONE_BRICKS)
            .setId(ResourceKey.create(Registries.BLOCK,id))));
        ITEMS.register(name, id -> {
            var props = new Item.Properties().setId(ResourceKey.create(Registries.ITEM,id)).useBlockDescriptionPrefix();
            return name.equals("stone_bed") ? new BedItem(block.get(),props.stacksTo(1)) : new BlockItem(block.get(),props);
        });
        return block;
    }

    private static Supplier<VillagerProfession> job(String name, Supplier<Block> block) {
        var poi = POIS.register(name, () -> new PoiType(ImmutableSet.copyOf(
            block.get().getStateDefinition().getPossibleStates()),1,1));
        return JOBS.register(name, () -> new VillagerProfession(
            net.minecraft.network.chat.Component.translatable("entity.minecraft.villager.riftgun."+name),
            h -> h.value()==poi.get(), h -> h.value()==poi.get(), ImmutableSet.of(), ImmutableSet.of(),
            SoundEvents.VILLAGER_WORK_MASON, it.unimi.dsi.fastutil.ints.Int2ObjectMaps.emptyMap()));
    }

    public static void register(IEventBus bus) {
        BLOCKS.register(bus);
        ITEMS.register(bus);
        ENTITIES.register(bus);
        TYPES.register(bus);
        POIS.register(bus);
        JOBS.register(bus);
        bus.addListener((net.neoforged.neoforge.event.BlockEntityTypeAddBlocksEvent event) ->
            event.modify(BlockEntityType.BARREL,CABINET.get()));
    }
}
