package dev.riftgun.client.screen;

import dev.riftgun.adventure.AdventureNotes;
import dev.riftgun.adventure.AnalyzerMenu;
import dev.riftgun.client.DimensionLabelState;
import java.io.IOException;
import net.minecraft.client.input.MouseButtonEvent;
import net.minecraft.client.input.KeyEvent;
import java.util.ArrayList;
import java.util.HashMap;
import java.util.List;
import java.util.Locale;
import net.minecraft.client.gui.GuiGraphicsExtractor;
import net.minecraft.client.gui.components.EditBox;
import net.minecraft.client.gui.screens.inventory.AbstractContainerScreen;
import net.minecraft.locale.Language;
import net.minecraft.network.chat.Component;
import net.minecraft.resources.Identifier;
import net.minecraft.util.Mth;
import net.minecraft.world.entity.player.Inventory;
import org.lwjgl.glfw.GLFW;

public final class AnalyzerScreen extends AbstractContainerScreen<AnalyzerMenu> {
    private static final int ROW = 26, INSET = (ROW - 16) / 2, VISIBLE = 6;
    private static final int LIST_X = 7, LIST_Y = 36, LIST_WIDTH = 97, LIST_HEIGHT = ROW * VISIBLE;
    private static final int BAR_X = LIST_X + LIST_WIDTH + 2, BAR_WIDTH = 5;
    private static final int RIGHT = AnalyzerMenu.INVENTORY_X;
    private dev.riftgun.adventure.AnalysisRecipe displayed;
    private final net.minecraft.world.item.ItemStack[][] previews = new net.minecraft.world.item.ItemStack[4][];

    private final List<Integer> matches = new ArrayList<>();
    private final List<String> searchNames = new ArrayList<>();
    private EditBox search;
    private int scroll;
    private double dragOffset = -1;

    public AnalyzerScreen(AnalyzerMenu menu, Inventory inventory, Component title) {
        super(menu, inventory, title, 292, 200);
        inventoryLabelX = RIGHT;
        inventoryLabelY = AnalyzerMenu.INVENTORY_Y - 13;
    }

    @Override protected void init() {
        super.init();
        boolean first = search == null;
        String query = first ? "" : search.getValue();
        int previous = scroll;
        dragOffset = -1;
        Component hint = Component.translatable("screen.riftgun.dimensional_navigation.search");
        search = addRenderableWidget(new EditBox(font, leftPos + LIST_X, topPos + 9,
            BAR_X + BAR_WIDTH - LIST_X, 20, hint));
        search.setMaxLength(128);
        search.setHint(hint);
        search.setValue(query);
        search.setResponder(this::filter);
        searchNames.clear();
        filter(query);
        scroll = Mth.clamp(first ? matches.indexOf(menu.selected()) : previous, 0, maxScroll());
    }

    private Identifier dimension(int index) { return menu.recipes.get(index).value().dimension(); }

    // Build the bilingual index once on first search, never in the render loop.
    private void indexNames() {
        var translations = new HashMap<String, String>();
        var resources = minecraft.getResourceManager();
        var namespaces = menu.recipes.stream().map(r -> r.value().dimension().getNamespace()).distinct().toList();
        for (var namespace : namespaces) {
            translations.putAll(ALIASES.computeIfAbsent(namespace, key -> readAliases(resources, key)));
        }
        for (int i = 0; i < menu.recipes.size(); i++) {
            var id = dimension(i);
            String aliases = translations.getOrDefault(id.toLanguageKey("dimension"), "");
            searchNames.add((id + " " + AdventureNotes.label(id).getString() + " " + aliases).toLowerCase(Locale.ROOT));
        }
    }

    private static final java.util.Map<String, java.util.Map<String, String>> ALIASES = new java.util.concurrent.ConcurrentHashMap<>();
    public static void clearAliases() { ALIASES.clear(); }

    private static java.util.Map<String, String> readAliases(net.minecraft.server.packs.resources.ResourceManager resources, String namespace) {
        var translations = new HashMap<String, String>();
        for (String lang : List.of("zh_cn", "en_us")) {
            var path = Identifier.fromNamespaceAndPath(namespace, "lang/" + lang + ".json");
            for (var resource : resources.getResourceStack(path)) {
                try (var stream = resource.open()) {
                    Language.loadFromJson(stream, (key, value) -> {
                        if (key.startsWith("dimension.")) translations.merge(key, value, (a, b) -> a + " " + b);
                    });
                } catch (IOException | com.google.gson.JsonParseException ex) {
                    com.mojang.logging.LogUtils.getLogger().warn("Cannot index {}", path, ex);
                }
            }
        }
        return java.util.Map.copyOf(translations);
    }

    private void filter(String query) {
        String needle = query.strip().toLowerCase(Locale.ROOT);
        if (!needle.isEmpty() && searchNames.isEmpty()) indexNames();
        matches.clear();
        for (int i = 0; i < menu.recipes.size(); i++)
            if (needle.isEmpty() || searchNames.get(i).contains(needle)) matches.add(i);
        scroll = 0;
    }

    @Override public void extractRenderState(GuiGraphicsExtractor g, int mouseX, int mouseY, float partial) {
        super.extractRenderState(g, mouseX, mouseY, partial);
        int row = rowAt(mouseX, mouseY);
        if (row >= 0) g.setComponentTooltipForNextFrame(font, List.of(AdventureNotes.label(dimension(row)),
            Component.literal(dimension(row).toString()).withStyle(net.minecraft.ChatFormatting.GRAY)), mouseX, mouseY);
    }

    @Override protected void extractLabels(GuiGraphicsExtractor g, int x, int y) {
        g.text(font, title, RIGHT, 14, 0xFFF4EFFF, false);
        g.text(font, playerInventoryTitle, inventoryLabelX, inventoryLabelY, 0xFFC0BED0, false);
        if (menu.current() != null) {
            var id = menu.current().dimension();
            g.text(font, font.plainSubstrByWidth(AdventureNotes.label(id).getString(), 162), RIGHT, 35, 0xFFD9BDFF, false);
            g.text(font, font.plainSubstrByWidth(id.toString(), 162), RIGHT, 48, 0xFFA29EB5, false);
        }
    }

    @Override public void extractBackground(GuiGraphicsExtractor g, int mouseX, int mouseY, float partial) {
        super.extractBackground(g, mouseX, mouseY, partial);
        g.pose().pushMatrix();
        g.pose().translate(leftPos, topPos);
        g.fill(0, 0, imageWidth, imageHeight, 0xFF171722);
        g.outline(1, 1, imageWidth - 2, imageHeight - 2, 0xFF767488);
        g.fill(114, 7, 115, imageHeight - 7, 0xFF444153);
        g.fill(RIGHT, 28, imageWidth - 8, 29, 0xFF55496F);
        g.fill(RIGHT, 91, imageWidth - 8, 92, 0xFF444153);
        int hovered = rowAt(mouseX, mouseY);
        int width = maxScroll() > 0 ? LIST_WIDTH : BAR_X + BAR_WIDTH - LIST_X;
        for (int i = scroll; i < Math.min(scroll + VISIBLE, matches.size()); i++) {
            int index = matches.get(i);
            int y = LIST_Y + (i - scroll) * ROW;
            boolean selected = menu.selected() == index;
            g.fill(LIST_X, y, LIST_X + width, y + ROW, selected ? 0xFF463762 : 0xFF292837);
            if (hovered == index || selected) g.outline(LIST_X, y, width, ROW, 0xFFB798FF);
            g.item(menu.icons.get(index), LIST_X + INSET, y + INSET);
            var id = dimension(index);
            boolean explored = DimensionLabelState.adventure(id.toString()).getBooleanOr("Explored", false);
            String name = font.plainSubstrByWidth(AdventureNotes.label(id).getString(), width - ROW - (explored ? 14 : 3));
            g.text(font, name, LIST_X + ROW, y + 9, 0xFFEEE8FF, false);
            if (explored) g.text(font, "✓", LIST_X + width - 12, y + 9, 0xFF89E5AE, false);
        }
        if (matches.isEmpty()) g.centeredText(font, Component.translatable("screen.riftgun.analyzer.no_match"),
            LIST_X + width / 2, LIST_Y + 10, 0xFFA29EB5);
        if (maxScroll() > 0) {
            int top = thumbTop();
            g.fill(BAR_X, LIST_Y, BAR_X + BAR_WIDTH, LIST_Y + LIST_HEIGHT, 0xFF302D40);
            g.fill(BAR_X, top, BAR_X + BAR_WIDTH, top + thumbHeight(), dragOffset >= 0 ? 0xFFE1CAFF : 0xFFAA8BDD);
        }
        var recipe = menu.current();
        if (displayed != recipe) {
            displayed = recipe;
            java.util.Arrays.fill(previews, null);
        }
        for (var slot : menu.slots) {
            int x = slot.x, y = slot.y;
            g.fill(x - 1, y - 1, x + 17, y + 17, 0xFF0D0D17);
            g.fill(x, y, x + 17, y + 17, slot.index == 4 ? 0xFF54416D : 0xFF383847);
            if (recipe == null || slot.index >= 4) continue;
            if (!slot.hasItem()) {
                var examples = previews[slot.index];
                if (examples == null) previews[slot.index] = examples = recipe.examples(slot.index);
                if (examples.length == 0) continue;
                g.item(examples[(int) ((minecraft.level.getGameTime() / 30) % examples.length)], x, y);
                g.fill(x, y, x + 16, y + 16, 0x99383847);
            } else if (slot.getItem().getCount() < recipe.required(slot.index)) {
                g.fill(x, y + 15, x + 16, y + 17, 0xFFFF6169);
            }
        }
        if (recipe != null) {
            int start = AnalyzerMenu.INPUT_X + 4 * AnalyzerMenu.INPUT_STEP;
            int end = AnalyzerMenu.OUTPUT_X - 8;
            int y = AnalyzerMenu.PROCESS_Y + 8;
            int fill = start + (end - start) * menu.progress() / recipe.ticks();
            g.fill(start, y - 2, end, y + 2, 0xFF544965);
            g.fill(start, y - 2, fill, y + 2, 0xFFBB98FF);
            for (int i = 0; i < 6; i++) g.fill(end - 5 + i, y - 6 + i, end - 4 + i, y + 6 - i, 0xFFBB98FF);
        }
        g.pose().popMatrix();
    }

    private int maxScroll() { return Math.max(0, matches.size() - VISIBLE); }
    private int thumbHeight() { return Math.max(12, LIST_HEIGHT * VISIBLE / matches.size()); }
    private int thumbTop() { return LIST_Y + (LIST_HEIGHT - thumbHeight()) * scroll / maxScroll(); }

    private void dragTo(double y) {
        double fraction = (y - topPos - LIST_Y - dragOffset) / (LIST_HEIGHT - thumbHeight());
        scroll = Mth.clamp((int) Math.round(fraction * maxScroll()), 0, maxScroll());
    }

    private boolean inList(double x, double y) {
        return x >= leftPos + LIST_X && x < leftPos + BAR_X + BAR_WIDTH
            && y >= topPos + LIST_Y && y < topPos + LIST_Y + LIST_HEIGHT;
    }

    private int rowAt(double x, double y) {
        if (!inList(x, y) || (maxScroll() > 0 && x >= leftPos + LIST_X + LIST_WIDTH)) return -1;
        int index = scroll + (int) (y - topPos - LIST_Y) / ROW;
        return index < matches.size() ? matches.get(index) : -1;
    }

    @Override public boolean mouseClicked(MouseButtonEvent event, boolean doubleClick) {
        double x = event.x(), y = event.y();
        int button = event.button();
        if (!search.isMouseOver(x, y)) setFocused(null);
        if (button == 0 && inList(x, y)) {
            if (maxScroll() > 0 && x >= leftPos + BAR_X) {
                double offset = y - topPos - thumbTop();
                dragOffset = offset >= 0 && offset < thumbHeight() ? offset : thumbHeight() / 2.0;
                dragTo(y);
            } else {
                int row = rowAt(x, y);
                if (row >= 0) minecraft.gameMode.handleInventoryButtonClick(menu.containerId, row);
            }
            return true;
        }
        return super.mouseClicked(event, doubleClick);
    }

    @Override public boolean mouseDragged(MouseButtonEvent event, double dx, double dy) {
        if (event.button() == 0 && dragOffset >= 0) {
            dragTo(event.y());
            return true;
        }
        return super.mouseDragged(event, dx, dy);
    }

    @Override public boolean mouseReleased(MouseButtonEvent event) {
        if (event.button() == 0 && dragOffset >= 0) {
            dragOffset = -1;
            return true;
        }
        return super.mouseReleased(event);
    }

    @Override public boolean mouseScrolled(double x, double y, double dx, double dy) {
        if (!inList(x, y)) return super.mouseScrolled(x, y, dx, dy);
        scroll = Mth.clamp(scroll - (int) Math.signum(dy), 0, maxScroll());
        return true;
    }

    @Override public boolean keyPressed(KeyEvent event) {
        int key = event.key();
        if (search.isFocused() && key != GLFW.GLFW_KEY_ESCAPE) {
            search.keyPressed(event);
            return true;
        }
        return super.keyPressed(event);
    }
}
