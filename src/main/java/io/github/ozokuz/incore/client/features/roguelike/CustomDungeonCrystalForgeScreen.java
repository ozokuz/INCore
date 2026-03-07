package io.github.ozokuz.incore.client.features.roguelike;

import io.github.ozokuz.incore.client.ui.UIScreenTheme;
import io.github.ozokuz.incore.client.ui.render.ThemedUi;
import io.github.ozokuz.incore.features.roguelike.content.CustomDungeonCrystalForgeMenu;
import net.minecraft.client.gui.GuiGraphics;
import net.minecraft.client.gui.screens.inventory.AbstractContainerScreen;
import net.minecraft.network.chat.Component;
import net.minecraft.world.entity.player.Inventory;

public class CustomDungeonCrystalForgeScreen extends AbstractContainerScreen<CustomDungeonCrystalForgeMenu> {
    private static final UIScreenTheme THEME = UIScreenTheme.CRAFTING;

    private static final int TITLE_TEXT = UIScreenTheme.Crafting.TITLE_TEXT;
    private static final int BODY_TEXT = UIScreenTheme.Crafting.BODY_TEXT;
    private static final int ACCENT_TEXT = UIScreenTheme.Crafting.ACCENT_TEXT;
    private static final int MUTED_TEXT = UIScreenTheme.Crafting.MUTED_TEXT;
    private static final int SUCCESS_TEXT = UIScreenTheme.Crafting.SUCCESS_TEXT;
    private static final int DANGER_TEXT = UIScreenTheme.Crafting.DANGER_TEXT;

    // Section layout
    private static final int HEADER_Y = 5;
    private static final int HEADER_H = 14;
    private static final int SLOTS_PANEL_Y = 22;
    private static final int SLOTS_PANEL_H = 72;
    private static final int STATUS_PANEL_Y = 96;
    private static final int STATUS_PANEL_H = 14;
    private static final int INV_PANEL_Y = 108;

    public CustomDungeonCrystalForgeScreen(CustomDungeonCrystalForgeMenu menu, Inventory playerInventory, Component title) {
        super(menu, playerInventory, title);
        this.imageWidth = 260;
        this.imageHeight = 200;
    }

    @Override
    protected void renderBg(GuiGraphics guiGraphics, float partialTick, int mouseX, int mouseY) {
        int x = leftPos;
        int y = topPos;
        ThemedUi ui = themed(guiGraphics);

        // Window
        ui.drawWindow(x, y, imageWidth, imageHeight);

        // Header bar
        drawPanel(guiGraphics, x + 5, y + HEADER_Y, imageWidth - 10, HEADER_H,
                UIScreenTheme.Crafting.HEADER_FILL, UIScreenTheme.Crafting.HEADER_BORDER);

        // Slots panel
        drawPanel(guiGraphics, x + 8, y + SLOTS_PANEL_Y, imageWidth - 16, SLOTS_PANEL_H,
                UIScreenTheme.Crafting.PANEL_FILL, UIScreenTheme.Crafting.PANEL_BORDER);

        // Status panel
        drawPanel(guiGraphics, x + 8, y + STATUS_PANEL_Y, imageWidth - 16, STATUS_PANEL_H,
                UIScreenTheme.Crafting.PANEL_FILL, UIScreenTheme.Crafting.PANEL_BORDER);

        // Inventory panel
        drawPanel(guiGraphics, x + 8, y + INV_PANEL_Y, imageWidth - 16, imageHeight - INV_PANEL_Y - 8,
                UIScreenTheme.Crafting.PANEL_FILL, UIScreenTheme.Crafting.PANEL_BORDER);

        // Slot frames - single input slots
        drawSlot(guiGraphics, x + CustomDungeonCrystalForgeMenu.INPUT_X, y + CustomDungeonCrystalForgeMenu.INPUT_Y);
        drawSlot(guiGraphics, x + CustomDungeonCrystalForgeMenu.THEME_X, y + CustomDungeonCrystalForgeMenu.THEME_Y);
        drawSlot(guiGraphics, x + CustomDungeonCrystalForgeMenu.OBJECTIVE_X, y + CustomDungeonCrystalForgeMenu.OBJECTIVE_Y);

        // Modifier slots (3 stacked vertically)
        for (int i = 0; i < 3; i++) {
            drawSlot(guiGraphics, x + CustomDungeonCrystalForgeMenu.MODIFIER_X,
                    y + CustomDungeonCrystalForgeMenu.MODIFIER_Y + i * CustomDungeonCrystalForgeMenu.MODIFIER_STEP_Y);
        }

        // Output slot
        drawSlot(guiGraphics, x + CustomDungeonCrystalForgeMenu.OUTPUT_X, y + CustomDungeonCrystalForgeMenu.OUTPUT_Y);

        // Arrow between modifiers and output
        int arrowX = x + CustomDungeonCrystalForgeMenu.MODIFIER_X + 22;
        int arrowY = y + CustomDungeonCrystalForgeMenu.OUTPUT_Y + 5;
        guiGraphics.fill(arrowX, arrowY + 2, arrowX + 14, arrowY + 4, UIScreenTheme.Crafting.MUTED_TEXT);
        guiGraphics.fill(arrowX + 10, arrowY, arrowX + 14, arrowY + 6, UIScreenTheme.Crafting.MUTED_TEXT);

        // Player inventory slot frames
        for (int row = 0; row < 3; row++) {
            for (int col = 0; col < 9; col++) {
                drawSlot(guiGraphics,
                        x + CustomDungeonCrystalForgeMenu.PLAYER_INV_X + col * 18,
                        y + CustomDungeonCrystalForgeMenu.PLAYER_INV_Y + row * 18);
            }
        }
        for (int col = 0; col < 9; col++) {
            drawSlot(guiGraphics,
                    x + CustomDungeonCrystalForgeMenu.PLAYER_INV_X + col * 18,
                    y + CustomDungeonCrystalForgeMenu.HOTBAR_Y);
        }
    }

    @Override
    protected void renderLabels(GuiGraphics guiGraphics, int mouseX, int mouseY) {
        // Title in header
        guiGraphics.drawString(font, title, 10, 8, TITLE_TEXT, false);

        // Column labels centered above each slot
        drawCenteredLabel(guiGraphics, Component.translatable("screen.incore.custom_crystal_forge.input"),
                CustomDungeonCrystalForgeMenu.INPUT_X + 8, SLOTS_PANEL_Y + 2, ACCENT_TEXT);
        drawCenteredLabel(guiGraphics, Component.translatable("screen.incore.custom_crystal_forge.theme"),
                CustomDungeonCrystalForgeMenu.THEME_X + 8, SLOTS_PANEL_Y + 2, ACCENT_TEXT);
        drawCenteredLabel(guiGraphics, Component.translatable("screen.incore.custom_crystal_forge.objective"),
                CustomDungeonCrystalForgeMenu.OBJECTIVE_X + 8, SLOTS_PANEL_Y + 2, ACCENT_TEXT);
        drawCenteredLabel(guiGraphics, Component.translatable("screen.incore.custom_crystal_forge.modifiers"),
                CustomDungeonCrystalForgeMenu.MODIFIER_X + 8, SLOTS_PANEL_Y + 2, ACCENT_TEXT);
        drawCenteredLabel(guiGraphics, Component.translatable("screen.incore.custom_crystal_forge.output"),
                CustomDungeonCrystalForgeMenu.OUTPUT_X + 8, SLOTS_PANEL_Y + 2, ACCENT_TEXT);

        // Status text
        int statusColor = menu.validPreview() ? SUCCESS_TEXT : DANGER_TEXT;
        String statusKey = menu.validPreview()
                ? "screen.incore.custom_crystal_forge.status.ready"
                : "screen.incore.custom_crystal_forge.status.invalid";
        guiGraphics.drawString(font, Component.translatable(statusKey), 12, STATUS_PANEL_Y + 3, statusColor, false);

        // Hint text - small muted text in the right side of the status panel
        Component hint = Component.translatable("screen.incore.custom_crystal_forge.hint");
        int hintWidth = font.width(hint);
        guiGraphics.drawString(font, hint, imageWidth - 12 - hintWidth, STATUS_PANEL_Y + 3, MUTED_TEXT, false);

        // Inventory label
        guiGraphics.drawString(font, playerInventoryTitle, CustomDungeonCrystalForgeMenu.PLAYER_INV_X, INV_PANEL_Y + 2, BODY_TEXT, false);
    }

    @Override
    public void render(GuiGraphics guiGraphics, int mouseX, int mouseY, float partialTick) {
        themed(guiGraphics).drawBackdrop(this.width, this.height);
        super.render(guiGraphics, mouseX, mouseY, partialTick);
        renderTooltip(guiGraphics, mouseX, mouseY);
    }

    private void drawCenteredLabel(GuiGraphics guiGraphics, Component text, int centerX, int y, int color) {
        int textWidth = font.width(text);
        guiGraphics.drawString(font, text, centerX - textWidth / 2, y, color, false);
    }

    private static void drawSlot(GuiGraphics guiGraphics, int x, int y) {
        themed(guiGraphics).drawSlotFrame(x, y);
    }

    private static void drawPanel(GuiGraphics guiGraphics, int x, int y, int width, int height, int fillColor, int borderColor) {
        ThemedUi ui = themed(guiGraphics);
        ui.drawRect(x, y, x + width, y + height, fillColor);
        ui.drawBorder(x, y, x + width, y + height, borderColor);
    }

    private static ThemedUi themed(GuiGraphics guiGraphics) {
        return new ThemedUi(guiGraphics, THEME.theme());
    }
}
