package dev.riftgun.config;

import dev.riftgun.core.config.ClientVisualConfig;
import dev.riftgun.core.config.GunRecoilConfig;
import dev.riftgun.core.config.GunShotAnimation;
import dev.riftgun.core.config.RiftConfigs;
import java.util.List;
import java.util.Locale;
import net.neoforged.neoforge.common.ModConfigSpec;

public final class ClientConfig {
    public static final ModConfigSpec SPEC;
    public static final Values VALUES;
    private static volatile long revision;
    public static long revision() { return revision; }

    static {
        var configured = new ModConfigSpec.Builder().configure(Values::new);
        VALUES = configured.getLeft();
        SPEC = configured.getRight();
    }

    /** Rebuilds and atomically publishes a complete loader-neutral snapshot. */
    public static void publishSnapshot() {
        revision++;
        RiftConfigs.publishClient(new ClientVisualConfig(
            VALUES.portalVisualType.get(), VALUES.swirlAnimationEnabled.get(),
            VALUES.swirlOuterPeriod.get(), VALUES.swirlInnerPeriod.get(),
            VALUES.swirlInwardPeriod.get(), VALUES.swirlInwardDirection.get(),
            VALUES.endframeRotationEnabled.get(), VALUES.endframeRotationPeriod.get(),
            VALUES.endframeRotationReverse.get(),
            VALUES.magicOuterPeriod.get(), VALUES.magicInnerPeriod.get(),
            VALUES.magicOuterCounterclockwise.get(), VALUES.magicInnerCounterclockwise.get(),
            VALUES.portalDynamicLightLevel.get(),
            List.copyOf(VALUES.surfaceFaceRadialOrder.get()),
            VALUES.surfaceFaceRadialOffsetX.get(), VALUES.surfaceFaceRadialOffsetY.get(),
            VALUES.gunAnimation.get(),
            new GunRecoilConfig(VALUES.gunKickMillis.get(), VALUES.gunRecoveryMillis.get(),
                VALUES.gunShotStrength.get(), VALUES.gunMaxBackwardOffset.get(),
                VALUES.gunMaxPitchDegrees.get(), VALUES.gunUseEquipRecoveryMillis.get())));
    }

    public static final class Values {
        public final SkinRecommendationConfig skinRecommendations;
        public final ModConfigSpec.BooleanValue acidAmbientParticles;
        public final ModConfigSpec.ConfigValue<String> portalVisualType;
        public final ModConfigSpec.BooleanValue swirlAnimationEnabled;
        public final ModConfigSpec.DoubleValue swirlOuterPeriod;
        public final ModConfigSpec.DoubleValue swirlInnerPeriod;
        public final ModConfigSpec.DoubleValue swirlInwardPeriod;
        public final ModConfigSpec.BooleanValue swirlInwardDirection;
        public final ModConfigSpec.BooleanValue endframeRotationEnabled;
        public final ModConfigSpec.DoubleValue endframeRotationPeriod;
        public final ModConfigSpec.BooleanValue endframeRotationReverse;
        public final ModConfigSpec.DoubleValue magicOuterPeriod;
        public final ModConfigSpec.DoubleValue magicInnerPeriod;
        public final ModConfigSpec.BooleanValue magicOuterCounterclockwise;
        public final ModConfigSpec.BooleanValue magicInnerCounterclockwise;
        public final ModConfigSpec.IntValue portalDynamicLightLevel;
        public final ModConfigSpec.BooleanValue rememberGuiScrollPosition;
        public final ModConfigSpec.EnumValue<GunShotAnimation> gunAnimation;
        public final ModConfigSpec.IntValue gunKickMillis;
        public final ModConfigSpec.IntValue gunRecoveryMillis;
        public final ModConfigSpec.DoubleValue gunShotStrength;
        public final ModConfigSpec.DoubleValue gunMaxBackwardOffset;
        public final ModConfigSpec.DoubleValue gunMaxPitchDegrees;
        public final ModConfigSpec.IntValue gunUseEquipRecoveryMillis;
        public final ModConfigSpec.ConfigValue<List<? extends String>> surfaceFaceRadialOrder;
        public final ModConfigSpec.IntValue surfaceFaceRadialOffsetX;
        public final ModConfigSpec.IntValue surfaceFaceRadialOffsetY;
        public final ModConfigSpec.BooleanValue journeyMapWaypointsEnabled;
        public final ModConfigSpec.BooleanValue xaeroWaypointsEnabled;
        public final ModConfigSpec.IntValue maximumMapWaypoints;

        private Values(ModConfigSpec.Builder builder) {
            skinRecommendations = new SkinRecommendationConfig(builder);
            acidAmbientParticles = builder.comment("Decorative acid particles. Does not affect sounds or sprayer warnings.")
                .define("acidAmbientParticles", true);
            builder.push("visuals").push("gun");
            gunAnimation = builder.comment(
                    "First-person shot animation: OFF, RECOIL, SWING, or LOWER (vanilla lowering and recovery without swinging). Third-person always uses the vanilla swing")
                .defineEnum("animation", GunShotAnimation.RECOIL);
            var recoil = GunRecoilConfig.defaults();
            gunKickMillis = builder.comment("Time to reach the recoil peak, in milliseconds")
                .defineInRange("kickMillis", recoil.kickMillis(), 1, 1000);
            gunRecoveryMillis = builder.comment(
                    "Time to return from the recoil peak to rest, in milliseconds. Total duration = kickMillis + recoveryMillis")
                .defineInRange("recoveryMillis", recoil.recoveryMillis(), 1, 5000);
            gunShotStrength = builder.comment(
                    "Strength added by each shot; accumulated strength is capped at 1.0. A single shot scales both displacement and pitch by this value")
                .defineInRange("shotStrength", recoil.shotStrength(), 0.0, 1.0);
            gunMaxBackwardOffset = builder.comment(
                    "Maximum backward displacement at strength 1.0, in hand-render units (not pixels)")
                .defineInRange("maxBackwardOffset", recoil.maxBackwardOffset(), 0.0, 1.0);
            gunMaxPitchDegrees = builder.comment("Maximum upward muzzle tilt at strength 1.0, in degrees")
                .defineInRange("maxPitchDegrees", recoil.maxPitchDegrees(), 0.0, 45.0);
            gunUseEquipRecoveryMillis = builder.comment(
                    "RECOIL mode only: milliseconds to suppress vanilla post-use lowering; 0 disables suppression. OFF always suppresses the full use recovery; SWING uses vanilla motion")
                .defineInRange("useEquipRecoveryMillis", recoil.useEquipRecoveryMillis(), 0, 2000);
            builder.pop(2);

            portalVisualType = builder.comment("Client-local portal visual type ID")
                .define("portalVisualType", "riftgun:swirl");

            builder.push("visuals").push("swirl");
            swirlAnimationEnabled = builder.comment("Animate the swirl portal texture")
                .define("animationEnabled", true);
            swirlOuterPeriod = builder.comment("Outer rotation period in seconds")
                .defineInRange("outerPeriod", 20.0, 1.5, 40.0);
            swirlInnerPeriod = builder.comment("Inner rotation period in seconds")
                .defineInRange("innerPeriod", 20.0, 2.0, 45.0);
            swirlInwardPeriod = builder.comment("Inward highlight period in seconds")
                .defineInRange("inwardPeriod", 2.5, 0.8, 10.0);
            swirlInwardDirection = builder.comment("Inward flow direction of the swirl animation; true flows toward the center")
                .define("inwardDirection", true);
            builder.pop(2);

            builder.push("visuals").push("endframe");
            endframeRotationEnabled = builder.comment("Rotate the endframe portal frame texture like a vortex")
                .define("rotationEnabled", true);
            endframeRotationPeriod = builder.comment("Endframe frame rotation period in seconds per full turn")
                .defineInRange("rotationPeriod", 20.0, 2.0, 60.0);
            endframeRotationReverse = builder.comment("Reverse the endframe frame rotation direction")
                .define("rotationReverse", false);
            builder.pop(2);

            builder.push("visuals").push("magicCircle");
            magicOuterPeriod = builder.comment("Outer and triangle rotation period in seconds per turn")
                .defineInRange("outerPeriod", 20.0, 2.0, 60.0);
            magicInnerPeriod = builder.comment("Both inner circles' rotation period in seconds per turn")
                .defineInRange("innerPeriod", 15.0, 2.0, 60.0);
            magicOuterCounterclockwise = builder.comment("Rotate the outer circle counterclockwise")
                .define("outerCounterclockwise", false);
            magicInnerCounterclockwise = builder.comment("Rotate the inner circles counterclockwise")
                .define("innerCounterclockwise", true);
            builder.pop(2);

            builder.push("visuals").push("dynamicLighting");
            portalDynamicLightLevel = builder.comment(
                    "Maximum portal luminance used by optional dynamic-light integrations")
                .defineInRange("level", 9, 0, 15);
            builder.pop(2);

            builder.push("gui");
            rememberGuiScrollPosition = builder.comment(
                    "Remember the main portal GUI list and detail scroll positions for this client session")
                .define("rememberScrollPosition", true);
            builder.push("surfaceFaceRadial");
            surfaceFaceRadialOrder = builder.comment(
                    "Six radial slots, clockwise from the top. Each of top, front, right, bottom, back, and left must appear once.")
                .defineListAllowEmpty("clockwiseOrder",
                    List.of("top", "front", "right", "bottom", "back", "left"),
                    () -> "front", ClientConfig::validSurfaceFaceChoice);
            surfaceFaceRadialOffsetX = builder.comment(
                    "Horizontal GUI-pixel offset from the crosshair; positive values move right")
                .defineInRange("offsetX", 110, -1000, 1000);
            surfaceFaceRadialOffsetY = builder.comment(
                    "Vertical GUI-pixel offset from the crosshair; positive values move down")
                .defineInRange("offsetY", 0, -1000, 1000);
            builder.pop(2);

            builder.push("mapIntegration");
            journeyMapWaypointsEnabled = builder.comment("Show read-only JourneyMap waypoints")
                .define("journeyMapEnabled", true);
            xaeroWaypointsEnabled = builder.comment("Show experimental read-only Xaero's Minimap waypoints")
                .define("xaeroMinimapEnabled", true);
            maximumMapWaypoints = builder.comment("Maximum displayed waypoints per installed map mod")
                .defineInRange("maximumWaypointsPerSource", 100, 1, 1000);
            builder.pop();
        }
    }

    private static boolean validSurfaceFaceChoice(Object value) {
        if (!(value instanceof String token)) return false;
        return switch (token.trim().toLowerCase(Locale.ROOT)) {
            case "top", "up", "front", "right", "bottom", "down", "back", "left" -> true;
            default -> false;
        };
    }

    private ClientConfig() {}
}
