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
        return vault ? COPPER_CABINET.get() : CABINET.get();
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

    private static final DeferredRegister<net.minecraft.world.level.saveddata.maps.MapDecorationType> MARKERS =
        DeferredRegister.create(Registries.MAP_DECORATION_TYPE,"riftgun");
    static {
        MARKERS.register("reservoir",id->new net.minecraft.world.level.saveddata.maps.MapDecorationType(
            id,true,0xeab946,true,false));
    }
    public static final Supplier<Block> COPPER_CABINET = block("copper_cabinet", BarrelBlock::new);
    public static final Supplier<Block> CABINET = block("stone_cabinet", BarrelBlock::new);
    public static final Supplier<Block> FARM = block("berry_table", p -> new BerryTable(p.randomTicks()));
    public static final Supplier<Block> PRESS = block("stone_press", p -> new StonePress(p.noOcclusion()));
    public static final Supplier<Block> WATER_DESK = block("water_desk", Block::new);
    private static Item.Properties props(net.minecraft.resources.Identifier id) {
        return new Item.Properties().setId(ResourceKey.create(Registries.ITEM,id));
    }
    public static final Supplier<Item> CONCENTRATE = ITEMS.register("concentrated_glow_juice", id ->
        new Item(props(id).rarity(net.minecraft.world.item.Rarity.UNCOMMON).stacksTo(16).usingConvertsTo(Items.GLASS_BOTTLE)
            .food(new net.minecraft.world.food.FoodProperties.Builder().nutrition(6).saturationModifier(.6f).alwaysEdible().build(),
                net.minecraft.world.item.component.Consumables.defaultDrink().onConsume(
                    new net.minecraft.world.item.consume_effects.ApplyStatusEffectsConsumeEffect(
                        new net.minecraft.world.effect.MobEffectInstance(net.minecraft.world.effect.MobEffects.HASTE,9600))).build())));
    public static final Supplier<Item> COIN = ITEMS.register("eclipse_coin", id -> new Item(props(id)));
    private static final DeferredRegister<net.minecraft.world.entity.EntityType<?>> MOBS =
        DeferredRegister.create(Registries.ENTITY_TYPE,"riftgun");
    public static final Supplier<net.minecraft.world.entity.EntityType<ScorchedVillager>> RESIDENT =
        MOBS.register("scorched_villager", id -> net.minecraft.world.entity.EntityType.Builder
            .of(ScorchedVillager::new,net.minecraft.world.entity.MobCategory.MISC)
            .sized(.6f,1.95f).eyeHeight(1.62f).clientTrackingRange(10).build(ResourceKey.create(Registries.ENTITY_TYPE,id)));
    public static final Supplier<Item> EGG = ITEMS.register("scorched_villager_spawn_egg", id -> new SpawnEggItem(props(id).spawnEgg(RESIDENT.get())));
    public static final Supplier<BlockEntityType<PressInventory>> INVENTORY = ENTITIES.register("stone_press",
        () -> new BlockEntityType<>(PressInventory::new,PRESS.get()));
    public static final Supplier<Block> SORTER = block("ore_sorter", Block::new);
    public static final Supplier<VillagerProfession> GROWER = job("berry_grower", PRESS);
    public static final Supplier<VillagerProfession> MINER = job("miner", SORTER);
    public static final Supplier<VillagerProfession> KEEPER = job("water_keeper", WATER_DESK);

    private static Supplier<Block> block(String name, Function<BlockBehaviour.Properties,Block> create) {
        var block = BLOCKS.register(name, id -> create.apply((name.equals("stone_bed") ? BlockBehaviour.Properties.of().strength(.8f,6) : BlockBehaviour.Properties.ofFullCopy(Blocks.STONE_BRICKS))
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
        MARKERS.register(bus);
        MOBS.register(bus);
        bus.addListener((net.neoforged.neoforge.event.entity.EntityAttributeCreationEvent event) ->
            event.put(RESIDENT.get(),net.minecraft.world.entity.npc.villager.Villager.createAttributes().build()));
        BLOCKS.register(bus);
        ITEMS.register(bus);
        ENTITIES.register(bus);
        TYPES.register(bus);
        POIS.register(bus);
        JOBS.register(bus);
        bus.addListener((net.neoforged.neoforge.event.BlockEntityTypeAddBlocksEvent event) ->
            event.modify(BlockEntityType.BARREL,CABINET.get(),COPPER_CABINET.get()));
    }
}
