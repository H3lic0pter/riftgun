package dev.riftgun.client;

import com.mojang.blaze3d.vertex.PoseStack;
import dev.riftgun.scorched.CityContent;
import net.minecraft.client.model.VillagerModel;
import net.minecraft.client.renderer.MultiBufferSource;
import net.minecraft.client.renderer.entity.EntityRendererProvider;
import net.minecraft.client.renderer.entity.VillagerRenderer;
import net.minecraft.client.renderer.entity.layers.RenderLayer;
import net.minecraft.client.renderer.entity.layers.VillagerProfessionLayer;
import net.minecraft.resources.ResourceLocation;
import net.minecraft.util.Mth;
import net.minecraft.world.entity.npc.Villager;
import net.minecraft.world.entity.npc.VillagerProfession;

import java.util.List;
import java.util.Map;

public final class ScorchedVillagerRenderer extends VillagerRenderer {
    public ScorchedVillagerRenderer(EntityRendererProvider.Context context) {
        super(context);
        layers.removeIf(layer -> layer instanceof VillagerProfessionLayer);
        addLayer(new Clothing(this));
    }

    // Keep the vanilla skin, pose and badge layers compatible with resource packs.
    private static final class Clothing extends RenderLayer<Villager, VillagerModel<Villager>> {
        private static final ResourceLocation LINEN = outfit("none");
        private static final List<ResourceLocation> BADGES = List.of("stone", "iron", "gold", "emerald", "diamond")
            .stream().map(material -> ResourceLocation.withDefaultNamespace(
                "textures/entity/villager/profession_level/" + material + ".png")).toList();
        private final Map<VillagerProfession, ResourceLocation> clothes = Map.of(
            CityContent.GROWER.get(), outfit("berry_grower"),
            CityContent.KEEPER.get(), outfit("water_keeper"),
            CityContent.MINER.get(), outfit("miner"),
            VillagerProfession.MASON, outfit("mason"),
            VillagerProfession.ARMORER, outfit("armorer")
        );

        Clothing(VillagerRenderer parent) {
            super(parent);
        }

        private static ResourceLocation outfit(String name) {
            return ResourceLocation.fromNamespaceAndPath("riftgun", "textures/entity/resident/" + name + ".png");
        }

        @Override
        public void render(PoseStack pose, MultiBufferSource buffers, int light, Villager resident,
                           float swing, float stride, float delta, float age, float yaw, float pitch) {
            if (resident.isInvisible()) return;
            var data = resident.getVillagerData();
            var outfit = resident.isBaby() ? null : clothes.get(data.getProfession());
            renderColoredCutoutModel(getParentModel(), outfit == null ? LINEN : outfit,
                pose, buffers, light, resident, -1);
            if (outfit != null) {
                var badge = BADGES.get(Mth.clamp(data.getLevel(), 1, BADGES.size()) - 1);
                renderColoredCutoutModel(getParentModel(), badge, pose, buffers, light, resident, -1);
            }
        }
    }
}
