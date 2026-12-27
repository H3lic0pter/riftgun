package dev.riftgun.client;

import net.minecraft.client.renderer.entity.*;
import net.minecraft.client.renderer.entity.layers.VillagerProfessionLayer;
import net.minecraft.core.registries.BuiltInRegistries;
import net.minecraft.resources.ResourceLocation;
import net.minecraft.world.entity.npc.Villager;

public final class ScorchedVillagerRenderer extends VillagerRenderer {
    public ScorchedVillagerRenderer(EntityRendererProvider.Context context) {
        super(context);
        layers.removeIf(layer->layer instanceof VillagerProfessionLayer);
    }
    @Override public ResourceLocation getTextureLocation(Villager villager) {
        String id=BuiltInRegistries.VILLAGER_PROFESSION.getKey(villager.getVillagerData().getProfession()).getPath();
        return ResourceLocation.fromNamespaceAndPath("riftgun","textures/entity/resident/"+switch(id) {
            case "berry_grower","water_keeper","miner","mason","armorer" -> id;
            default -> "none";
        }+".png");
    }
}
