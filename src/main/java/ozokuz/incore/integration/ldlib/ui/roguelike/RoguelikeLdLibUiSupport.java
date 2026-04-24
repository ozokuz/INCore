package ozokuz.incore.integration.ldlib.ui.roguelike;

import com.lowdragmc.lowdraglib2.gui.texture.IGuiTexture;
import com.lowdragmc.lowdraglib2.gui.texture.ItemStackTexture;
import com.lowdragmc.lowdraglib2.gui.ui.UIElement;
import com.lowdragmc.lowdraglib2.gui.ui.data.TextWrap;
import com.lowdragmc.lowdraglib2.gui.ui.elements.Button;
import com.lowdragmc.lowdraglib2.gui.ui.elements.Label;
import dev.vfyjxf.taffy.style.AlignContent;
import dev.vfyjxf.taffy.style.AlignItems;
import dev.vfyjxf.taffy.style.FlexDirection;
import net.minecraft.network.chat.Component;
import net.minecraft.world.item.ItemStack;
import ozokuz.incore.integration.ldlib.ui.INCoreLdLibUiScaffold;
import ozokuz.incore.integration.ldlib.ui.texture.BeveledRectTexture;

final class RoguelikeLdLibUiSupport {
    static final int WINDOW_FILL = 0xFF202833;
    static final int WINDOW_BORDER = 0xFF0F151C;
    static final int PANEL_FILL = 0xFF2A3442;
    static final int PANEL_BORDER = 0xFF121922;
    static final int PANEL_HIGHLIGHT = 0xFF5B7087;
    static final int TEXT_PRIMARY = 0xFFE6EDF5;
    static final int TEXT_SECONDARY = 0xFFB3BECA;
    static final int TEXT_MUTED = 0xFF8B98A6;
    static final int TEXT_SUCCESS = 0xFF79E39C;
    static final int TEXT_DANGER = 0xFFFF8D8D;
    static final int TEXT_ACCENT = 0xFF93D7FF;
    static final int BACKDROP = 0x99091218;

    private RoguelikeLdLibUiSupport() {
    }

    static IGuiTexture framedTexture(int fill, int border) {
        return new BeveledRectTexture(fill, border, PANEL_HIGHLIGHT, border, 1, 0);
    }

    static UIElement backdrop(UIElement content) {
        return new UIElement()
                .layout(layout -> {
                    layout.widthPercent(100);
                    layout.heightPercent(100);
                    layout.justifyContent(AlignContent.CENTER);
                    layout.alignItems(AlignItems.CENTER);
                })
                .style(style -> style.backgroundTexture(flatTexture(BACKDROP)))
                .addChild(content);
    }

    static IGuiTexture flatTexture(int color) {
        return new BeveledRectTexture(color, color, color, color, 0, 0);
    }

    static Label heading(Component text) {
        Label label = INCoreLdLibUiScaffold.sectionTitle(text);
        label.textStyle(style -> style.textColor(TEXT_PRIMARY));
        return label;
    }

    static Label body(Component text) {
        Label label = INCoreLdLibUiScaffold.wrappedLabel(text);
        label.textStyle(style -> style.textColor(TEXT_SECONDARY).textWrap(TextWrap.WRAP));
        return label;
    }

    static Label body(Component text, int color) {
        Label label = body(text);
        label.textStyle(style -> style.textColor(color).textWrap(TextWrap.WRAP));
        return label;
    }

    static Label valueLabel(Component text, int color) {
        Label label = new Label();
        label.setText(text);
        label.getLayout().widthPercent(100);
        label.textStyle(style -> style.textColor(color).textWrap(TextWrap.HIDE).adaptiveWidth(false));
        return label;
    }

    static UIElement surfaceColumn() {
        return new UIElement()
                .layout(layout -> {
                    layout.widthPercent(100);
                    layout.flexDirection(FlexDirection.COLUMN);
                    layout.gapAll(6);
                    layout.paddingAll(8);
                })
                .style(style -> style.backgroundTexture(framedTexture(PANEL_FILL, PANEL_BORDER)));
    }

    static UIElement slotColumn(Component labelText, UIElement slot) {
        UIElement column = new UIElement().layout(layout -> {
            layout.flex(1);
            layout.minWidth(0);
            layout.alignItems(AlignItems.CENTER);
            layout.flexDirection(FlexDirection.COLUMN);
            layout.gapAll(4);
        });
        Label label = valueLabel(labelText, TEXT_SECONDARY);
        label.textStyle(style -> style.textColor(TEXT_SECONDARY).textWrap(TextWrap.HIDE).adaptiveWidth(true));
        column.addChildren(label, slot);
        return column;
    }

    static UIElement icon(ItemStack stack) {
        return new UIElement()
                .layout(layout -> {
                    layout.width(16);
                    layout.height(16);
                })
                .style(style -> style.backgroundTexture(new ItemStackTexture(stack)));
    }

    static Button actionButton(Component text, float width) {
        Button button = INCoreLdLibUiScaffold.actionButton(text);
        button.layout(layout -> layout.width(width));
        return button;
    }
}
