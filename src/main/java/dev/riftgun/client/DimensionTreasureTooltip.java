package dev.riftgun.client;

import dev.riftgun.acid.AcidContent;
import dev.riftgun.acid.AcidSprayerItem;
import dev.riftgun.scorched.relic.LastNight;
import dev.riftgun.scorched.relic.Relics;
import java.util.List;
import net.minecraft.ChatFormatting;
import net.minecraft.network.chat.Component;
import net.minecraft.world.item.ItemStack;

final class DimensionTreasureTooltip {
    private static final int DARK_GOLD = 0xC5932F;

    private DimensionTreasureTooltip() {}

    static boolean append(ItemStack stack, List<Component> lines, boolean expanded) {
        if (stack.is(AcidContent.SPRAYER.get())) {
            AcidSprayerItem.tooltip(stack, lines, ClientModEvents.CYCLE_PLACEMENT.getTranslatedKeyMessage());
            if (expanded) {
                detail(lines, "tooltip.riftgun.sprayer.mist");
                detail(lines, "tooltip.riftgun.sprayer.exposure");
                detail(lines, "tooltip.riftgun.sprayer.refill");
            }
        } else if (stack.is(AcidContent.CORE.get())) {
            lines.add(Component.translatable("tooltip.riftgun.acid_core").withStyle(ChatFormatting.GRAY));
            if (expanded) {
                detail(lines, "tooltip.riftgun.acid_core.health");
                detail(lines, "tooltip.riftgun.acid_core.swimming");
            }
        } else if (stack.is(Relics.SUN.get().asItem()) || stack.is(Relics.NIGHT.get())) {
            boolean sun = stack.is(Relics.SUN.get().asItem());
            boolean empty = !sun && LastNight.empty(stack);
            String key = "tooltip.riftgun." + (sun ? "artificial_sun" : empty ? "empty_night" : "last_night");
            lines.add(Component.translatable(key).withStyle(ChatFormatting.GRAY));
            if (expanded) {
                detail(lines, key + ".use");
                if (sun || empty) detail(lines, key + ".extra");
            }
        } else {
            return false;
        }
        if (!expanded) lines.add(Component.translatable("tooltip.riftgun.treasure.hold_shift").withStyle(ChatFormatting.GRAY));
        lines.add(Component.translatable("tooltip.riftgun.treasure.label").withColor(DARK_GOLD));
        return true;
    }

    private static void detail(List<Component> lines, String key) {
        lines.add(Component.translatable(key).withColor(ClientGameEvents.TOOLTIP_DETAIL_GREEN));
    }
}
