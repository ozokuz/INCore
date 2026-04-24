package ozokuz.incore.integration.ldlib.ui.research;

import com.lowdragmc.lowdraglib2.gui.texture.ColorBorderTexture;
import com.lowdragmc.lowdraglib2.gui.texture.RectTexture;
import com.lowdragmc.lowdraglib2.gui.ui.UIElement;
import com.lowdragmc.lowdraglib2.gui.ui.data.Horizontal;
import com.lowdragmc.lowdraglib2.gui.ui.data.TextWrap;
import com.lowdragmc.lowdraglib2.gui.ui.elements.Button;
import com.lowdragmc.lowdraglib2.gui.ui.elements.ItemSlot;
import com.lowdragmc.lowdraglib2.gui.ui.elements.Label;
import com.lowdragmc.lowdraglib2.gui.ui.elements.inventory.InventorySlots;
import dev.vfyjxf.taffy.style.AlignContent;
import dev.vfyjxf.taffy.style.AlignItems;
import dev.vfyjxf.taffy.style.FlexDirection;
import net.minecraft.network.chat.Component;

public final class ResearchBlockUiWidgets {
    public static final int WINDOW_FILL = 0xE1161C24;
    public static final int WINDOW_BORDER = 0xFF6C7D93;
    public static final int PANEL_FILL = 0xD1202934;
    public static final int PANEL_BORDER = 0x805C7087;
    public static final int TEXT_PRIMARY = 0xFFF1F6FF;
    public static final int TEXT_SECONDARY = 0xFFB5C7DD;
    public static final int TEXT_MUTED = 0xFF8CA0B5;
    public static final int TEXT_OK = 0xFF94D6B3;
    public static final int TEXT_WARN = 0xFFFFB47A;
    public static final int ACCENT = 0xFF5D9FDE;
    public static final int ACCENT_DIM = 0xFF35597A;

    private ResearchBlockUiWidgets() {
    }

    public static UIElement window() {
        return panel(WINDOW_FILL, WINDOW_BORDER, 10)
                .layout(layout -> {
                    layout.width(220);
                    layout.heightAuto();
                    layout.flexDirection(FlexDirection.COLUMN);
                    layout.gapAll(8);
                });
    }

    public static UIElement wideWindow() {
        return panel(WINDOW_FILL, WINDOW_BORDER, 10)
                .layout(layout -> {
                    layout.width(360);
                    layout.heightAuto();
                    layout.flexDirection(FlexDirection.COLUMN);
                    layout.gapAll(8);
                });
    }

    public static UIElement panel(int fill, int border, int padding) {
        return new UIElement()
                .style(style -> {
                    style.backgroundTexture(RectTexture.of(fill));
                    style.overlayTexture(new ColorBorderTexture(1, border));
                })
                .layout(layout -> layout.paddingAll(padding));
    }

    public static Label title(Component text) {
        return label(text, TEXT_PRIMARY, 10);
    }

    public static Label line(Component text) {
        return label(text, TEXT_SECONDARY, 8);
    }

    public static Label line(Component text, int color) {
        return label(text, color, 8);
    }

    public static Label label(Component text, int color, int fontSize) {
        Label label = new Label();
        label.setText(text);
        label.getLayout().widthPercent(100);
        label.textStyle(style -> style
                .textColor(color)
                .fontSize(fontSize)
                .adaptiveWidth(false)
                .textWrap(TextWrap.HIDE)
                .textAlignHorizontal(Horizontal.LEFT)
        );
        return label;
    }

    public static Button button(Component text) {
        Button button = new Button().setText(text);
        button.layout(layout -> {
            layout.widthPercent(100);
            layout.height(18);
            layout.alignItems(AlignItems.CENTER);
            layout.justifyContent(AlignContent.CENTER);
            layout.paddingHorizontal(6);
        });
        button.textStyle(style -> style
                .textColor(TEXT_PRIMARY)
                .adaptiveWidth(false)
                .textWrap(TextWrap.HIDE)
                .textAlignHorizontal(Horizontal.CENTER)
        );
        button.buttonStyle(style -> style
                .baseTexture(RectTexture.of(ACCENT_DIM))
                .hoverTexture(RectTexture.of(ACCENT))
                .pressedTexture(RectTexture.of(0xFF243D55))
        );
        return button;
    }

    public static ItemSlot machineSlot() {
        ItemSlot slot = new ItemSlot();
        slot.slotStyle(style -> style.quickMovePriority(10).acceptQuickMove(true));
        return slot;
    }

    public static InventorySlots playerInventory() {
        InventorySlots slots = new InventorySlots();
        slots.apply(slot -> slot.slotStyle(style -> style.quickMovePriority(1).isPlayerSlot(true)));
        return slots;
    }
}
