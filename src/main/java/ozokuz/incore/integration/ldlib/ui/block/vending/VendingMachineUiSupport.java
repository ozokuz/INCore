package ozokuz.incore.integration.ldlib.ui.block.vending;

import com.google.gson.Gson;
import com.lowdragmc.lowdraglib2.gui.texture.IGuiTexture;
import com.lowdragmc.lowdraglib2.gui.texture.ItemStackTexture;
import com.lowdragmc.lowdraglib2.gui.texture.RectTexture;
import com.lowdragmc.lowdraglib2.gui.ui.UIElement;
import com.lowdragmc.lowdraglib2.gui.ui.data.Horizontal;
import com.lowdragmc.lowdraglib2.gui.ui.data.TextWrap;
import com.lowdragmc.lowdraglib2.gui.ui.elements.Button;
import com.lowdragmc.lowdraglib2.gui.ui.elements.Label;
import dev.vfyjxf.taffy.style.AlignContent;
import dev.vfyjxf.taffy.style.AlignItems;
import java.util.ArrayList;
import java.util.List;
import java.util.Locale;
import net.minecraft.core.registries.BuiltInRegistries;
import net.minecraft.network.chat.Component;
import net.minecraft.resources.ResourceLocation;
import net.minecraft.world.item.Item;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.Items;
import org.jetbrains.annotations.Nullable;
import ozokuz.incore.client.ui.UIScreenTheme;
import ozokuz.incore.features.vendingmachine.VendingMachineCurrencyView;
import ozokuz.incore.features.vendingmachine.VendingMachineService;
import ozokuz.incore.integration.ldlib.ui.texture.BeveledRectTexture;

final class VendingMachineUiSupport {
    private static final Gson GSON = new Gson();
    private static final IGuiTexture LEGACY_BUTTON_IDLE = new BeveledRectTexture(0xFF8D8D8D, 0xFF000000, 0xFFE1E1E1, 0xFF4D4D4D, 0, 1);
    private static final IGuiTexture LEGACY_BUTTON_HOVER = new BeveledRectTexture(0xFFA2A2A2, 0xFF000000, 0xFFF2F2F2, 0xFF585858, 0, 1);
    private static final IGuiTexture LEGACY_BUTTON_PRESSED = new BeveledRectTexture(0xFF727272, 0xFF000000, 0xFF4D4D4D, 0xFFD3D3D3, 0, 1);
    private static final IGuiTexture LEGACY_BUTTON_DISABLED = new BeveledRectTexture(0xFF414141, 0xFF111111, 0xFF5B5B5B, 0xFF222222, 0, 1);

    static final int ROWS_PER_PAGE = 5;
    static final int TARGET_WINDOW_WIDTH = 384;
    static final int TARGET_WINDOW_HEIGHT = 470;
    static final int MIN_WINDOW_WIDTH = 352;
    static final int MIN_WINDOW_HEIGHT = 410;
    static final int ROW_HEIGHT = 52;
    static final int BUY_BUTTON_WIDTH = 68;
    static final int NAV_BUTTON_WIDTH = 50;
    static final int DONE_BUTTON_WIDTH = 84;
    static final int QUANTITY_BUTTON_WIDTH = 16;
    static final int MINI_BUTTON_HEIGHT = 20;
    static final int ACTION_BUTTON_HEIGHT = 20;
    static final int COST_PANEL_WIDTH = 114;

    private VendingMachineUiSupport() {
    }

    static VendingMachineService.VendingMachineScreenData emptyData() {
        return new VendingMachineService.VendingMachineScreenData(List.of(), List.of(), 0L, false, null);
    }

    static VendingMachineService.VendingMachineScreenData parse(String json) {
        VendingMachineService.VendingMachineScreenData parsed = GSON.fromJson(json, VendingMachineService.VendingMachineScreenData.class);
        if (parsed == null || parsed.offers() == null || parsed.balances() == null) {
            return emptyData();
        }
        return parsed;
    }

    static List<VendingMachineService.VendingMachineOfferView> offersForPage(VendingMachineService.VendingMachineScreenData data, int page) {
        int start = Math.max(0, page) * ROWS_PER_PAGE;
        int end = Math.min(data.offers().size(), start + ROWS_PER_PAGE);
        return start >= end ? List.of() : data.offers().subList(start, end);
    }

    static String pageLabel(VendingMachineUiState state, VendingMachineService.VendingMachineScreenData data) {
        return Component.translatable("screen.incore.vending_machine.page", state.page() + 1, state.maxPages(data)).getString();
    }

    static Component modeLabel(VendingMachineService.VendingMachineScreenData data) {
        if (data.darkMarket()) {
            return Component.translatable("screen.incore.vending_machine.mode.dark_market");
        }
        String category = data.categoryId() == null ? "general" : displayCategoryLabel(data.categoryId());
        return Component.translatable("screen.incore.vending_machine.mode.category", category);
    }

    static int modeFill(VendingMachineService.VendingMachineScreenData data) {
        return data.darkMarket() ? UIScreenTheme.VendingMachine.STRESS_CHIP_FILL_BAD : UIScreenTheme.VendingMachine.STRESS_CHIP_FILL_OK;
    }

    static int modeText(VendingMachineService.VendingMachineScreenData data) {
        return data.darkMarket() ? UIScreenTheme.VendingMachine.STRESS_CHIP_TEXT_BAD : UIScreenTheme.VendingMachine.STRESS_CHIP_TEXT_OK;
    }

    static UIElement windowSurface() {
        UIElement element = new UIElement();
        element.layout(layout -> {
            layout.paddingAll(6);
            layout.gapAll(6);
        });
        element.style(style -> style.backgroundTexture(new BeveledRectTexture(0xE6120E18, 0xFF6CE0FF, 0xFF6CE0FF, 0xFF6CE0FF, 0, 1)));
        return element;
    }

    static UIElement headerBand() {
        UIElement element = new UIElement();
        element.layout(layout -> {
            layout.widthPercent(100);
            layout.flexDirection(dev.vfyjxf.taffy.style.FlexDirection.ROW);
            layout.alignItems(AlignItems.CENTER);
            layout.gapAll(6);
        });
        return element;
    }

    static UIElement insetPanel(int padding) {
        UIElement element = new UIElement();
        element.layout(layout -> {
            layout.paddingAll(padding);
            layout.gapAll(4);
        });
        element.style(style -> style.backgroundTexture(RectTexture.of(UIScreenTheme.VendingMachine.OVERLAY_FILL)));
        return element;
    }

    static UIElement surface(int fillColor, int borderColor, int highlightColor, int shadowColor, int padding) {
        UIElement element = new UIElement();
        element.layout(layout -> {
            layout.paddingAll(padding);
            layout.gapAll(4);
        });
        element.style(style -> style.backgroundTexture(new BeveledRectTexture(fillColor, borderColor, highlightColor, shadowColor, 1, 1)));
        return element;
    }

    static UIElement rowSurface(int fillColor, int accentColor) {
        UIElement element = new UIElement();
        element.layout(layout -> {
            layout.paddingHorizontal(6);
            layout.paddingVertical(4);
            layout.gapAll(8);
        });
        element.style(style -> style.backgroundTexture(new BeveledRectTexture(fillColor, accentColor, accentColor, fillColor, 0, 1)));
        return element;
    }

    static Button button(Component text, int width, boolean active) {
        Button button = new Button().setText(text);
        button.layout(layout -> {
            layout.width(width);
            layout.minWidth(width);
            layout.height(ACTION_BUTTON_HEIGHT);
            layout.alignItems(AlignItems.CENTER);
            layout.justifyContent(AlignContent.CENTER);
        });
        button.text.getLayout().flex(1);
        button.text.getLayout().heightPercent(100);
        button.textStyle(style -> {
            style.textWrap(TextWrap.HIDE);
            style.adaptiveWidth(false);
        });
        button.buttonStyle(style -> style
                .baseTexture(active ? LEGACY_BUTTON_IDLE : LEGACY_BUTTON_DISABLED)
                .hoverTexture(active ? LEGACY_BUTTON_HOVER : LEGACY_BUTTON_DISABLED)
                .pressedTexture(active ? LEGACY_BUTTON_PRESSED : LEGACY_BUTTON_DISABLED)
        );
        button.setActive(active);
        return button;
    }

    static Button miniButton(Component text, int width, boolean active) {
        Button button = button(text, width, active);
        button.layout(layout -> {
            layout.width(width);
            layout.minWidth(width);
            layout.height(MINI_BUTTON_HEIGHT);
        });
        button.setActive(active);
        return button;
    }

    static Label label(Component text, int color) {
        Label label = new Label();
        label.setText(text);
        label.textStyle(style -> {
            style.textColor(color);
            style.textWrap(TextWrap.HIDE);
            style.adaptiveWidth(true);
            style.textAlignHorizontal(Horizontal.LEFT);
        });
        return label;
    }

    static UIElement chip(Component text, int fillColor, int textColor) {
        UIElement chip = new UIElement().layout(layout -> {
            layout.widthAuto();
            layout.paddingHorizontal(6);
            layout.paddingVertical(2);
            layout.justifyContent(AlignContent.CENTER);
            layout.alignItems(AlignItems.CENTER);
        });
        chip.style(style -> style.backgroundTexture(RectTexture.of(fillColor)));
        chip.addChild(label(text, textColor));
        return chip;
    }

    static UIElement compactBalancePanel() {
        UIElement panel = insetPanel(3);
        panel.layout(layout -> {
            layout.minWidth(154);
            layout.flexDirection(dev.vfyjxf.taffy.style.FlexDirection.ROW);
            layout.alignItems(AlignItems.CENTER);
            layout.justifyContent(AlignContent.CENTER);
            layout.gapAll(4);
        });
        return panel;
    }

    static Component rowTitle(VendingMachineService.VendingMachineOfferView offer) {
        return Component.literal("x" + offer.count() + " " + offer.name());
    }

    static ItemStack iconFromId(@Nullable String itemIdString) {
        if (itemIdString == null || itemIdString.isBlank()) {
            return ItemStack.EMPTY;
        }
        ResourceLocation itemId = ResourceLocation.tryParse(itemIdString);
        if (itemId == null) {
            return ItemStack.EMPTY;
        }
        Item item = BuiltInRegistries.ITEM.get(itemId);
        return item == Items.AIR ? ItemStack.EMPTY : item.getDefaultInstance();
    }

    static UIElement itemIcon(ItemStack stack, int size) {
        UIElement icon = new UIElement().layout(layout -> {
            layout.width(size);
            layout.height(size);
        });
        if (!stack.isEmpty()) {
            icon.style(style -> style.backgroundTexture(new ItemStackTexture(stack)));
        }
        return icon;
    }

    static UIElement itemIconFromId(@Nullable String itemIdString, int size) {
        return itemIcon(iconFromId(itemIdString), size);
    }

    static boolean hasConversion(VendingMachineService.VendingMachineOfferView offer) {
        VendingMachineCurrencyView currency = offer.currency();
        return currency.conversionRatio() > 0
                && currency.conversionTypeId() != null
                && !currency.conversionTypeId().isBlank()
                && !currency.conversionTypeId().equals(currency.typeId())
                && currency.conversionIconItemId() != null
                && !currency.conversionIconItemId().isBlank();
    }

    static int requiredPrimary(VendingMachineService.VendingMachineOfferView offer, int quantity) {
        long required = (long) offer.currency().amountPerUnit() * quantity;
        return required > Integer.MAX_VALUE ? Integer.MAX_VALUE : Math.max(0, (int) required);
    }

    static int primaryShortfall(VendingMachineService.VendingMachineOfferView offer, int quantity) {
        long shortfall = (long) requiredPrimary(offer, quantity) - Math.max(0, offer.currency().availablePrimary());
        return shortfall > Integer.MAX_VALUE ? Integer.MAX_VALUE : Math.max(0, (int) shortfall);
    }

    static int requiredConversion(VendingMachineService.VendingMachineOfferView offer, int quantity) {
        long required = (long) primaryShortfall(offer, quantity) * Math.max(0, offer.currency().conversionRatio());
        return required > Integer.MAX_VALUE ? Integer.MAX_VALUE : Math.max(0, (int) required);
    }

    static boolean canAffordByPrimary(VendingMachineService.VendingMachineOfferView offer, int quantity) {
        return primaryShortfall(offer, quantity) <= 0;
    }

    static boolean canAffordByConversion(VendingMachineService.VendingMachineOfferView offer, int quantity) {
        int shortfall = primaryShortfall(offer, quantity);
        if (shortfall <= 0 || !hasConversion(offer)) {
            return false;
        }
        return requiredConversion(offer, quantity) <= Math.max(0, offer.currency().availableConversion());
    }

    static boolean isPurchasable(VendingMachineService.VendingMachineOfferView offer, int quantity) {
        return quantity > 0 && (canAffordByPrimary(offer, quantity) || canAffordByConversion(offer, quantity));
    }

    static List<CostLine> buildCostLines(VendingMachineService.VendingMachineOfferView offer, int quantity) {
        List<CostLine> lines = new ArrayList<>();
        if (quantity <= 0) {
            return lines;
        }

        VendingMachineCurrencyView currency = offer.currency();
        int requiredPrimary = requiredPrimary(offer, quantity);
        int availablePrimary = Math.max(0, currency.availablePrimary());
        int primaryCovered = Math.min(requiredPrimary, availablePrimary);
        int missingPrimary = Math.max(0, requiredPrimary - primaryCovered);
        boolean conversionAffordable = missingPrimary > 0 && canAffordByConversion(offer, quantity);

        if (primaryCovered > 0) {
            lines.add(new CostLine(iconFromId(currency.primaryIconItemId()), "x" + primaryCovered, UIScreenTheme.VendingMachine.STOCK_OK_TEXT));
        }
        if (missingPrimary > 0) {
            if (!hasConversion(offer) || !conversionAffordable) {
                lines.add(new CostLine(iconFromId(currency.primaryIconItemId()), "x" + missingPrimary, UIScreenTheme.VendingMachine.COST_MISSING_TEXT));
            }
            if (hasConversion(offer)) {
                lines.add(new CostLine(
                        iconFromId(currency.conversionIconItemId()),
                        "x" + requiredConversion(offer, quantity),
                        conversionAffordable ? UIScreenTheme.VendingMachine.STOCK_OK_TEXT : UIScreenTheme.VendingMachine.COST_MISSING_TEXT
                ));
            }
        }
        if (requiredPrimary <= 0) {
            lines.add(new CostLine(ItemStack.EMPTY, Component.translatable("screen.incore.vending_machine.free").getString(), UIScreenTheme.VendingMachine.STOCK_OK_TEXT));
        }
        return lines;
    }

    static String originalCostText(VendingMachineService.VendingMachineOfferView offer, int quantity) {
        if (offer.discountPercent() <= 0 || quantity <= 0 || offer.effectiveAmountPerUnit() >= offer.baseAmountPerUnit()) {
            return "";
        }
        long baseTotal = (long) offer.baseAmountPerUnit() * quantity;
        return baseTotal <= 0L ? "" : "x" + Math.min(Integer.MAX_VALUE, baseTotal);
    }

    static String safeLabel(@Nullable String label) {
        return label == null || label.isBlank() ? "Currency" : label;
    }

    private static String displayCategoryLabel(String categoryId) {
        ResourceLocation id = ResourceLocation.tryParse(categoryId);
        return id == null ? categoryId : formatCategoryText(id.getPath());
    }

    private static String formatCategoryText(String rawPath) {
        String cleaned = rawPath.replace('/', ' ').replace('_', ' ').replace('-', ' ').trim();
        if (cleaned.isEmpty()) {
            return "general";
        }
        String[] parts = cleaned.split("\\s+");
        StringBuilder builder = new StringBuilder();
        for (int i = 0; i < parts.length; i++) {
            if (parts[i].isEmpty()) {
                continue;
            }
            if (i > 0) {
                builder.append(' ');
            }
            builder.append(Character.toUpperCase(parts[i].charAt(0)));
            if (parts[i].length() > 1) {
                builder.append(parts[i].substring(1).toLowerCase(Locale.ROOT));
            }
        }
        return builder.toString();
    }

    record CostLine(ItemStack stack, String text, int color) {
    }
}
