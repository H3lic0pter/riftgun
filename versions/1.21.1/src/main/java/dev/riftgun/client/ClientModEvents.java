package dev.riftgun.client;

import dev.riftgun.core.registry.RiftContent;
import dev.riftgun.scorched.relic.LastNight;
import dev.riftgun.scorched.relic.Relics;
import net.minecraft.client.Minecraft;
import net.minecraft.client.renderer.RenderType;
import net.neoforged.neoforge.client.event.RegisterItemDecorationsEvent;
import com.mojang.blaze3d.vertex.DefaultVertexFormat;
import com.mojang.blaze3d.platform.InputConstants;
import dev.riftgun.RiftGun;
import dev.riftgun.client.render.EntityRelocationPortalRenderer;
import dev.riftgun.client.render.PortalRenderTypes;
import dev.riftgun.client.render.PortalRenderer;
import dev.riftgun.client.render.TintableSplashParticle;
import dev.riftgun.client.screen.PortalModuleScreen;
import dev.riftgun.fuel.PortalFluids;
import dev.riftgun.fuel.PortalFuelProfiles;
import dev.riftgun.module.PortalModuleMenus;
import dev.riftgun.network.PortalNetworking;
import java.io.IOException;
import net.minecraft.client.KeyMapping;
import net.minecraft.client.renderer.ShaderInstance;
import net.minecraft.client.renderer.entity.EntityRenderers;
import net.minecraft.client.resources.model.ModelResourceLocation;
import net.minecraft.resources.ResourceLocation;
import net.neoforged.api.distmarker.Dist;
import net.neoforged.bus.api.SubscribeEvent;
import net.neoforged.fml.common.EventBusSubscriber;
import net.neoforged.fml.event.lifecycle.FMLClientSetupEvent;
import net.neoforged.neoforge.client.event.ModelEvent;
import net.neoforged.neoforge.client.event.RegisterColorHandlersEvent;
import net.neoforged.neoforge.client.event.RegisterKeyMappingsEvent;
import net.neoforged.neoforge.client.event.RegisterMenuScreensEvent;
import net.neoforged.neoforge.client.event.RegisterParticleProvidersEvent;
import net.neoforged.neoforge.client.event.RegisterShadersEvent;
import net.neoforged.neoforge.client.extensions.common.IClientFluidTypeExtensions;
import net.neoforged.neoforge.client.extensions.common.RegisterClientExtensionsEvent;
import net.neoforged.neoforge.client.model.DynamicFluidContainerModel;
import org.lwjgl.glfw.GLFW;

@EventBusSubscriber(modid = RiftGun.MOD_ID, bus = EventBusSubscriber.Bus.MOD, value = Dist.CLIENT)
public final class ClientModEvents {
    @SubscribeEvent
    public static void registerSeaEffects(net.neoforged.neoforge.client.event.RegisterDimensionSpecialEffectsEvent event) {
        event.register(ResourceLocation.parse(dev.riftgun.acid.CorrosiveSea.ID), new CorrosiveSeaEffects());
        event.register(ResourceLocation.parse(dev.riftgun.scorched.ScorchedWorld.ID), new ScorchedEffects());
    }

    private static final ModelResourceLocation PORTAL_GUN_MODEL = ModelResourceLocation.inventory(
        ResourceLocation.fromNamespaceAndPath(RiftGun.MOD_ID, "portal_gun"));
    public static final KeyMapping OPEN_CONFIG = new KeyMapping(
        "key.riftgun.open_config", InputConstants.Type.KEYSYM, GLFW.GLFW_KEY_G, "key.categories.riftgun"
    );
    public static final KeyMapping CYCLE_PLACEMENT = new KeyMapping(
        "key.riftgun.cycle_placement", InputConstants.Type.KEYSYM, GLFW.GLFW_KEY_V, "key.categories.riftgun"
    );
    public static final KeyMapping OPEN_MODE_RADIAL = new KeyMapping(
        "key.riftgun.open_mode_radial", InputConstants.Type.KEYSYM, InputConstants.UNKNOWN.getValue(),
        "key.categories.riftgun"
    );
    public static final KeyMapping OPEN_PRECISION_PLACEMENT = new KeyMapping(
        // Keep the translation/configuration ID so existing B-key remaps survive the rename.
        "key.riftgun.open_surface_face_preview", InputConstants.Type.KEYSYM, GLFW.GLFW_KEY_B,
        "key.categories.riftgun"
    );
    public static final KeyMapping FORCE_FRONT = new KeyMapping(
        "key.riftgun.force_front", InputConstants.Type.KEYSYM, InputConstants.UNKNOWN.getValue(),
        "key.categories.riftgun"
    );
    public static final KeyMapping FORCE_SURFACE = new KeyMapping(
        "key.riftgun.force_surface", InputConstants.Type.KEYSYM, InputConstants.UNKNOWN.getValue(),
        "key.categories.riftgun"
    );
    public static final KeyMapping FORCE_REMOTE = new KeyMapping(
        "key.riftgun.force_remote", InputConstants.Type.KEYSYM, InputConstants.UNKNOWN.getValue(),
        "key.categories.riftgun"
    );
    public static final KeyMapping CLOSE_PORTALS = new KeyMapping(
        "key.riftgun.close_portals", InputConstants.Type.KEYSYM, InputConstants.UNKNOWN.getValue(),
        "key.categories.riftgun"
    );
    public static final KeyMapping ENTITY_RELOCATION = new KeyMapping(
        "key.riftgun.entity_relocation", InputConstants.Type.KEYSYM, InputConstants.UNKNOWN.getValue(),
        "key.categories.riftgun"
    );
    public static final KeyMapping PORTAL_PAIRING_OPERATION = new KeyMapping(
        "key.riftgun.portal_pairing_operation", InputConstants.Type.KEYSYM, InputConstants.UNKNOWN.getValue(),
        "key.categories.riftgun"
    );
    public static final KeyMapping TOGGLE_FUNCTION_MODE = new KeyMapping(
        "key.riftgun.toggle_function_mode", InputConstants.Type.KEYSYM, InputConstants.UNKNOWN.getValue(),
        "key.categories.riftgun"
    );

    @SubscribeEvent
    public static void onClientSetup(FMLClientSetupEvent event) {
        dev.riftgun.acid.AcidContent.setSurfaceEffect(CorrosiveSeaAmbient::sample);
        dev.riftgun.flora.Flora.spores = CorrosiveSeaAmbient::spore;
        EntityRenderers.register(dev.riftgun.acid.AcidContent.MIST.get(),
            net.minecraft.client.renderer.entity.NoopRenderer::new);
        EntityRenderers.register(dev.riftgun.scorched.CityContent.RESIDENT.get(),ScorchedVillagerRenderer::new);
        EntityRenderers.register(RiftContent.PORTAL.get(), PortalRenderer::new);
        EntityRenderers.register(RiftContent.ENTITY_RELOCATION_PORTAL.get(), EntityRelocationPortalRenderer::new);
        PortalNetworking.setClientContextWriter(request -> {
            PortalClientState.writeGunReference(request);
            dev.riftgun.client.appearance.SkinRecommendations.writeRequest(request);
        });
        PortalNetworking.setClientRequestListener((action, request) -> {
            PortalGunHandAnimation.onRequest(action, request);
        });
    }

    @SubscribeEvent
    public static void registerGunExtension(
            net.neoforged.neoforge.client.extensions.common.RegisterClientExtensionsEvent event) {
        event.registerItem(new PortalGunHandAnimation(), RiftContent.PORTAL_GUN.get());
    }

    @SubscribeEvent
    public static void registerShaders(RegisterShadersEvent event) throws IOException {
        event.registerShader(
            new ShaderInstance(
                event.getResourceProvider(),
                ResourceLocation.withDefaultNamespace("rendertype_rift_pairing_marker"),
                DefaultVertexFormat.POSITION_COLOR_NORMAL
            ),
            PortalRenderTypes::setPreviewLinesShader
        );
        event.registerShader(
            new ShaderInstance(
                event.getResourceProvider(),
                ResourceLocation.withDefaultNamespace("rendertype_rift_portal"),
                DefaultVertexFormat.POSITION_COLOR
            ),
            PortalRenderTypes::setPortalShader
        );
        event.registerShader(
            new ShaderInstance(
                event.getResourceProvider(),
                ResourceLocation.withDefaultNamespace("rendertype_rift_portal_swirl"),
                DefaultVertexFormat.POSITION_COLOR_TEX_LIGHTMAP
            ),
            PortalRenderTypes::setSwirlShader
        );
        event.registerShader(
            new ShaderInstance(
                event.getResourceProvider(),
                ResourceLocation.withDefaultNamespace("rendertype_rift_endframe"),
                DefaultVertexFormat.POSITION_COLOR_TEX_LIGHTMAP
            ),
            PortalRenderTypes::setEndframeShader
        );
    }

    @SubscribeEvent
    public static void registerKeys(RegisterKeyMappingsEvent event) {
        event.register(OPEN_CONFIG);
        event.register(CYCLE_PLACEMENT);
        event.register(OPEN_MODE_RADIAL);
        event.register(OPEN_PRECISION_PLACEMENT);
        event.register(FORCE_FRONT);
        event.register(FORCE_SURFACE);
        event.register(FORCE_REMOTE);
        event.register(CLOSE_PORTALS);
        event.register(ENTITY_RELOCATION);
        event.register(PORTAL_PAIRING_OPERATION);
        event.register(TOGGLE_FUNCTION_MODE);
    }

    @SubscribeEvent
    public static void registerParticleProviders(RegisterParticleProvidersEvent event) {
        event.registerSpriteSet(RiftContent.PORTAL_SPLASH.get(), TintableSplashParticle.Provider::new);
        event.registerSpriteSet(dev.riftgun.particle.RiftParticles.DYNAMIC.get(),
            dev.riftgun.client.particle.DynamicParticle.Provider::new);
        event.registerSpriteSet(dev.riftgun.particle.RiftParticles.ACID_DROP.get(),
            dev.riftgun.client.particle.DynamicParticle.Provider::new);
        event.registerSpriteSet(dev.riftgun.particle.RiftParticles.ACID_BUBBLE.get(),
            dev.riftgun.client.particle.DynamicParticle.Provider::new);
    }

    @SubscribeEvent
    public static void registerParticleReloadListener(
            net.neoforged.neoforge.client.event.RegisterClientReloadListenersEvent event) {
        event.registerReloadListener((net.minecraft.server.packs.resources.ResourceManagerReloadListener)
            resources -> {
                dev.riftgun.client.particle.ParticleEffectManager.clear();
                dev.riftgun.client.screen.AnalyzerScreen.clearAliases();
            });
    }

    @SubscribeEvent
    public static void registerFluidExtensions(RegisterClientExtensionsEvent event) {
        event.registerFluidType(new IClientFluidTypeExtensions() {
            @Override
            public ResourceLocation getStillTexture() {
                return ResourceLocation.fromNamespaceAndPath("riftgun", "block/acid_still");
            }

            @Override
            public ResourceLocation getFlowingTexture() {
                return ResourceLocation.fromNamespaceAndPath("riftgun", "block/acid_flow");
            }

            @Override
            public ResourceLocation getOverlayTexture() {
                return getStillTexture();
            }

            @Override
            public org.joml.Vector3f modifyFogColor(net.minecraft.client.Camera camera, float tick,
                    net.minecraft.client.multiplayer.ClientLevel level, int distance, float darkness,
                    org.joml.Vector3f color) {
                return new org.joml.Vector3f(0.085F, 0.32F, 0.10F);
            }

            @Override
            public void modifyFogRender(net.minecraft.client.Camera camera,
                    net.minecraft.client.renderer.FogRenderer.FogMode mode, float distance, float tick,
                    float near, float far, com.mojang.blaze3d.shaders.FogShape shape) {
                com.mojang.blaze3d.systems.RenderSystem.setShaderFogStart(0.25F);
                float range = CoreVision.active(camera.getEntity()) ? 48F : 16F;
                com.mojang.blaze3d.systems.RenderSystem.setShaderFogEnd(Math.min(range, far));
            }
        }, dev.riftgun.acid.AcidContent.TYPE.get());
        event.registerFluidType(GLOW_JUICE_STYLE, dev.riftgun.scorched.fluid.GlowJuice.TYPE.get());
        event.registerFluidType(fluidStyle(PortalFuelProfiles.UNSTABLE_RGB), PortalFluids.UNSTABLE_TYPE.get());
        event.registerFluidType(fluidStyle(PortalFuelProfiles.PORTAL_RGB), PortalFluids.PORTAL_TYPE.get());
        event.registerFluidType(fluidStyle(PortalFuelProfiles.DIMENSIONAL_RGB), PortalFluids.DIMENSIONAL_TYPE.get());
    }

    @SubscribeEvent
    public static void registerBottleCooldown(RegisterItemDecorationsEvent event) {
        event.register(Relics.NIGHT.get(),(gui,font,stack,x,y)-> {
            var client=Minecraft.getInstance();
            if (client.level==null) return false;
            int remaining=LastNight.remaining(stack,client.level);
            if (remaining>0) {
                float ticks=remaining-client.getTimer().getGameTimeDeltaPartialTick(true);
                int height=(int)Math.ceil(16*ticks/LastNight.COOLDOWN_TICKS);
                gui.fill(RenderType.guiOverlay(),x,y+16-height,x+16,y+16,Integer.MAX_VALUE);
            }
            return false;
        });
    }

    private static final IClientFluidTypeExtensions GLOW_JUICE_STYLE = fluidStyle(0xFFB52E);

    @SubscribeEvent
    public static void registerBlockColors(RegisterColorHandlersEvent.Block event) {
        event.register((state, level, pos, tint) -> GLOW_JUICE_STYLE.getTintColor(),
            dev.riftgun.scorched.CityContent.PRESS.get());
    }

    @SubscribeEvent
    public static void registerItemColors(RegisterColorHandlersEvent.Item event) {
        event.register(new DynamicFluidContainerModel.Colors(),
            PortalFluids.UNSTABLE_BUCKET.get(), PortalFluids.PORTAL_BUCKET.get(),
            PortalFluids.DIMENSIONAL_BUCKET.get(), dev.riftgun.acid.AcidContent.BUCKET.get(),
            dev.riftgun.scorched.fluid.GlowJuice.BUCKET.get());
        event.register(new dev.riftgun.client.model.PortalGunItemColors(),
            RiftContent.PORTAL_GUN.get());
    }

    @SubscribeEvent
    public static void registerSkinModels(ModelEvent.RegisterAdditional event) {
        dev.riftgun.client.appearance.PortalGunAppearanceModel.register(event);
    }

    @SubscribeEvent
    public static void modifyBakedModels(ModelEvent.ModifyBakingResult event) {
        event.getModels().computeIfPresent(PORTAL_GUN_MODEL,
            (ignored, model) -> dev.riftgun.client.appearance.PortalGunAppearanceModel.bake(model, event.getModels()));
    }

    @SubscribeEvent
    public static void registerScreens(RegisterMenuScreensEvent event) {
        event.register(PortalModuleMenus.MODULES.get(), PortalModuleScreen::new);
        event.register(dev.riftgun.adventure.Analyzer.MENU.get(), dev.riftgun.client.screen.AnalyzerScreen::new);
    }

    private static IClientFluidTypeExtensions fluidStyle(int rgb) {
        return new IClientFluidTypeExtensions() {
            @Override
            public ResourceLocation getStillTexture() {
                return ResourceLocation.withDefaultNamespace("block/water_still");
            }

            @Override
            public ResourceLocation getFlowingTexture() {
                return ResourceLocation.withDefaultNamespace("block/water_flow");
            }

            @Override
            public ResourceLocation getOverlayTexture() {
                return ResourceLocation.withDefaultNamespace("block/water_overlay");
            }

            @Override
            public int getTintColor() {
                return 0xFF000000 | rgb;
            }
        };
    }

    private ClientModEvents() {}
}
