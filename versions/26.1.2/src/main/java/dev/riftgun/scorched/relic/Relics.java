package dev.riftgun.scorched.relic;

import com.mojang.serialization.Codec;
import java.util.function.Supplier;
import net.minecraft.core.component.DataComponentType;
import net.minecraft.core.registries.Registries;
import net.minecraft.network.codec.ByteBufCodecs;
import net.minecraft.world.item.*;
import net.minecraft.world.level.block.*;
import net.minecraft.world.level.block.entity.BlockEntityType;
import net.minecraft.world.level.block.state.BlockBehaviour;
import net.minecraft.world.level.saveddata.maps.MapDecorationType;
import net.neoforged.bus.api.IEventBus;
import net.neoforged.fml.ModContainer;
import net.neoforged.fml.config.ModConfig;
import net.neoforged.neoforge.common.ModConfigSpec;
import net.neoforged.neoforge.registries.DeferredRegister;

public final class Relics {
    private static final DeferredRegister<Block> BLOCKS=DeferredRegister.create(Registries.BLOCK,"riftgun");
    private static final DeferredRegister<Item> ITEMS=DeferredRegister.create(Registries.ITEM,"riftgun");
    private static final DeferredRegister<BlockEntityType<?>> ENTITIES=DeferredRegister.create(Registries.BLOCK_ENTITY_TYPE,"riftgun");
    private static final DeferredRegister.DataComponents DATA=DeferredRegister.createDataComponents(Registries.DATA_COMPONENT_TYPE,"riftgun");
    public static final Supplier<DataComponentType<Boolean>> EMPTY=DATA.registerComponentType("empty_night",b->
        b.persistent(Codec.BOOL).networkSynchronized(ByteBufCodecs.BOOL));
    public static final Supplier<DataComponentType<Long>> NIGHT_READY_AT=DATA.registerComponentType("night_ready_at",b->
        b.persistent(Codec.LONG).networkSynchronized(ByteBufCodecs.VAR_LONG));
    public static final Supplier<Block> SUN=BLOCKS.register("artificial_sun",id->new SolarBlock(id,false));
    public static final Supplier<Block> LENS=BLOCKS.register("solar_concentrator",id->new SolarBlock(id,true));
    public static final Supplier<Block> LIGHT=BLOCKS.register("solar_light",id->new SolarLight(id));
    public static final Supplier<Block> MIRROR=BLOCKS.register("star_mirror",id->new StarMirror.Projecting(
        BlockBehaviour.Properties.of().setId(net.minecraft.resources.ResourceKey.create(Registries.BLOCK,id)).strength(-1,3600000).pushReaction(net.minecraft.world.level.material.PushReaction.BLOCK).lightLevel(s->7)));
    public static final Supplier<Block> RESTORED=BLOCKS.register("restored_star_mirror",id->new StarMirror.Projecting(
        BlockBehaviour.Properties.of().setId(net.minecraft.resources.ResourceKey.create(Registries.BLOCK,id)).strength(1.5f,6)));
    public static final Supplier<Block> FADED=BLOCKS.register("faded_star_mirror",id->new StarMirror(BlockBehaviour.Properties.of().setId(net.minecraft.resources.ResourceKey.create(Registries.BLOCK,id))
        .strength(1.5f,6)));
    public static final Supplier<Item> NIGHT=ITEMS.register("last_night",id->new LastNight(id));
    public static final Supplier<BlockEntityType<SolarDevice>> DEVICE=ENTITIES.register("solar_device",
        ()->new BlockEntityType<>(SolarDevice::new,SUN.get(),LENS.get(),MIRROR.get(),RESTORED.get()));

    public enum Access { ALL, OPERATORS, SCORCHED_ONLY }
    private static final ModConfigSpec.Builder SETTINGS=new ModConfigSpec.Builder();
    public static final ModConfigSpec.EnumValue<Access> ACCESS=SETTINGS.comment("Who can change Overworld time with The Last Night")
        .defineEnum("overworldTime",Access.ALL);

    public static void register(IEventBus bus,ModContainer mod) {
        ITEMS.register("artificial_sun",id->new BlockItem(SUN.get(),new Item.Properties().rarity(net.minecraft.world.item.Rarity.EPIC).setId(net.minecraft.resources.ResourceKey.create(Registries.ITEM,id)).useBlockDescriptionPrefix().stacksTo(1).fireResistant()));
        ITEMS.register("restored_star_mirror",id->new BlockItem(RESTORED.get(),new Item.Properties().rarity(net.minecraft.world.item.Rarity.RARE).setId(net.minecraft.resources.ResourceKey.create(Registries.ITEM,id)).useBlockDescriptionPrefix()));
        ITEMS.register("faded_star_mirror",id->new BlockItem(FADED.get(),new Item.Properties().rarity(net.minecraft.world.item.Rarity.RARE).setId(net.minecraft.resources.ResourceKey.create(Registries.ITEM,id)).useBlockDescriptionPrefix()));
        var markers=DeferredRegister.<MapDecorationType>create(Registries.MAP_DECORATION_TYPE,"riftgun");
        markers.register("lighthouse",id->new MapDecorationType(id,true,0xff9925,true,false));
        markers.register(bus);
        BLOCKS.register(bus);
        ITEMS.register(bus);
        DATA.register(bus);
        ENTITIES.register(bus);
        mod.registerConfig(ModConfig.Type.SERVER,SETTINGS.build(),"riftgun-relics-server.toml");
    }

    private Relics() {}
}
