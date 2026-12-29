package dev.riftgun.client;

import com.mojang.blaze3d.vertex.PoseStack;
import dev.riftgun.scorched.CityContent;
import net.minecraft.client.model.npc.VillagerModel;
import net.minecraft.client.renderer.SubmitNodeCollector;
import net.minecraft.client.renderer.entity.EntityRendererProvider;
import net.minecraft.client.renderer.entity.VillagerRenderer;
import net.minecraft.client.renderer.entity.layers.RenderLayer;
import net.minecraft.client.renderer.entity.layers.VillagerProfessionLayer;
import net.minecraft.resources.Identifier;
import net.minecraft.util.Mth;
import net.minecraft.client.renderer.entity.state.VillagerRenderState;
import net.minecraft.world.entity.npc.villager.VillagerProfession;

import java.util.List;
import java.util.Map;

public final class ScorchedVillagerRenderer extends VillagerRenderer {
    public ScorchedVillagerRenderer(EntityRendererProvider.Context context) {
        super(context);
        layers.removeIf(layer -> layer instanceof VillagerProfessionLayer);
        addLayer(new Clothing(this));
    }

    // Keep the vanilla skin, pose and badge layers compatible with resource packs.
    private static final class Clothing extends RenderLayer<VillagerRenderState, VillagerModel> {
        private static final Identifier LINEN = outfit("none");
        private static final Identifier BABY = Identifier.fromNamespaceAndPath("riftgun",
            "textures/entity/villager/baby/scorched.png");
        private static final List<Identifier> BADGES = List.of("stone", "iron", "gold", "emerald", "diamond")
            .stream().map(material -> Identifier.withDefaultNamespace(
                "textures/entity/villager/profession_level/" + material + ".png")).toList();
        private final Map<net.minecraft.resources.ResourceKey<VillagerProfession>, Identifier> clothes = Map.of(
            net.minecraft.core.registries.BuiltInRegistries.VILLAGER_PROFESSION.getResourceKey(CityContent.GROWER.get()).orElseThrow(), outfit("berry_grower"),
            net.minecraft.core.registries.BuiltInRegistries.VILLAGER_PROFESSION.getResourceKey(CityContent.KEEPER.get()).orElseThrow(), outfit("water_keeper"),
            net.minecraft.core.registries.BuiltInRegistries.VILLAGER_PROFESSION.getResourceKey(CityContent.MINER.get()).orElseThrow(), outfit("miner"),
            VillagerProfession.MASON, outfit("mason"),
            VillagerProfession.ARMORER, outfit("armorer")
        );

        Clothing(VillagerRenderer parent) {
            super(parent);
        }

        private static Identifier outfit(String name) {
            return Identifier.fromNamespaceAndPath("riftgun", "textures/entity/resident/" + name + ".png");
        }

        @Override
        public void submit(PoseStack pose, SubmitNodeCollector buffers, int light, VillagerRenderState resident, float yaw, float pitch) {
            if (resident.isInvisible || resident.getVillagerData()==null) return;
            var data = resident.getVillagerData();
            var outfit = resident.isBaby ? null : clothes.get(data.profession().unwrapKey().orElseThrow());
            renderColoredCutoutModel(getParentModel(), resident.isBaby ? BABY : outfit == null ? LINEN : outfit,
                pose, buffers, light, resident, -1, 1);
            if (outfit != null) {
                var badge = BADGES.get(Mth.clamp(data.level(), 1, BADGES.size()) - 1);
                renderColoredCutoutModel(getParentModel(), badge, pose, buffers, light, resident, -1, 3);
            }
        }
    }
}
