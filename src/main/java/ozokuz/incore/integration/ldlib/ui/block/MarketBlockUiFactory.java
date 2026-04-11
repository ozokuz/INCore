package ozokuz.incore.integration.ldlib.ui.block;

import com.lowdragmc.lowdraglib2.gui.factory.BlockUIMenuType;
import com.lowdragmc.lowdraglib2.gui.sync.bindings.impl.DataBindingBuilder;
import com.lowdragmc.lowdraglib2.gui.texture.IGuiTexture;
import com.lowdragmc.lowdraglib2.gui.ui.ModularUI;
import com.lowdragmc.lowdraglib2.gui.ui.UI;
import com.lowdragmc.lowdraglib2.gui.ui.UIElement;
import com.lowdragmc.lowdraglib2.gui.ui.data.Horizontal;
import com.lowdragmc.lowdraglib2.gui.ui.data.TextWrap;
import com.lowdragmc.lowdraglib2.gui.ui.elements.Button;
import com.lowdragmc.lowdraglib2.gui.ui.elements.ItemSlot;
import com.lowdragmc.lowdraglib2.gui.ui.elements.Label;
import com.lowdragmc.lowdraglib2.gui.ui.elements.ProgressBar;
import com.lowdragmc.lowdraglib2.gui.ui.elements.inventory.InventorySlots;
import com.lowdragmc.lowdraglib2.gui.ui.rendering.GUIContext;
import com.lowdragmc.lowdraglib2.gui.ui.style.StylesheetManager;
import dev.vfyjxf.taffy.style.AlignContent;
import dev.vfyjxf.taffy.style.AlignItems;
import dev.vfyjxf.taffy.style.FlexDirection;
import net.minecraft.core.registries.BuiltInRegistries;
import net.minecraft.network.chat.Component;
import net.minecraft.resources.ResourceLocation;
import net.minecraft.world.inventory.Slot;
import net.minecraft.world.item.Item;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.Items;
import org.jetbrains.annotations.Nullable;
import ozokuz.incore.client.ui.UIScreenTheme;
import ozokuz.incore.features.market.content.AbstractMarketTerminalBlockEntity;
import ozokuz.incore.features.market.content.MarketAutoTraderBlockEntity;
import ozokuz.incore.features.market.content.MarketTerminalMeBlockEntity;
import ozokuz.incore.features.market.content.ShipmentTerminalBlockEntity;
import ozokuz.incore.features.market.network.MarketNetworking;
import ozokuz.incore.integration.ldlib.ui.INCoreLdLibStyles;
import ozokuz.incore.integration.ldlib.ui.INCoreLdLibUiScaffold;
import ozokuz.incore.integration.ldlib.ui.texture.BeveledRectTexture;

public final class MarketBlockUiFactory {
    private static final IGuiTexture WINDOW_TEXTURE = panelTexture(UIScreenTheme.Machine.SECTION_FILL, UIScreenTheme.Machine.SECTION_BORDER);
    private static final IGuiTexture HEADER_TEXTURE = panelTexture(UIScreenTheme.Machine.HEADER_FILL, UIScreenTheme.Machine.HEADER_BORDER);
    private static final IGuiTexture SECTION_TEXTURE = panelTexture(UIScreenTheme.Machine.SECTION_FILL, UIScreenTheme.Machine.SECTION_BORDER);
    private static final IGuiTexture SLOT_TEXTURE = panelTexture(0xFF1E232B, 0xFF515A6B);

    private MarketBlockUiFactory() {
    }

    public static ModularUI createTerminalCardUi(BlockUIMenuType.BlockUIHolder holder, boolean meTerminal) {
        AbstractMarketTerminalBlockEntity terminal = blockEntity(holder, AbstractMarketTerminalBlockEntity.class);
        if (terminal == null) {
            return build(holder, fallback(Component.translatable("screen.incore.market.card.title")));
        }

        UIElement window = centeredWindow(230, 188);
        window.addChildren(
                headerStrip(Component.translatable("screen.incore.market.card.title")),
                terminalCardSection(terminal, meTerminal).layout(layout -> layout.widthPercent(100)),
                inventorySection().layout(layout -> layout.widthPercent(100))
        );
        return build(holder, overlay(window));
    }

    public static ModularUI createShipmentUi(BlockUIMenuType.BlockUIHolder holder) {
        ShipmentTerminalBlockEntity terminal = blockEntity(holder, ShipmentTerminalBlockEntity.class);
        if (terminal == null) {
            return build(holder, fallback(Component.translatable("block.incore.shipment_terminal")));
        }

        UIElement window = centeredWindow(248, 252);
        window.addChildren(
                headerStrip(Component.translatable("block.incore.shipment_terminal")),
                shipmentStatusSection(terminal),
                shipmentWorkSection(terminal),
                inventorySection()
        );
        return build(holder, overlay(window));
    }

    public static ModularUI createAutoTraderUi(BlockUIMenuType.BlockUIHolder holder) {
        MarketAutoTraderBlockEntity autoTrader = blockEntity(holder, MarketAutoTraderBlockEntity.class);
        if (autoTrader == null) {
            return build(holder, fallback(Component.translatable("block.incore.market_autotrader")));
        }

        UIElement window = centeredWindow(230, 326);
        window.addChildren(
                headerStrip(Component.translatable("block.incore.market_autotrader")),
                autoTraderStatusSection(autoTrader),
                autoTraderTargetSection(holder, autoTrader),
                autoTraderOutputSection(autoTrader),
                inventorySection()
        );
        return build(holder, overlay(window));
    }

    private static UIElement terminalCardSection(AbstractMarketTerminalBlockEntity terminal, boolean meTerminal) {
        UIElement section = machineSection(214, meTerminal ? 74 : 56);
        UIElement body = new UIElement().layout(layout -> {
            layout.widthPercent(100);
            layout.flex(1);
            layout.flexDirection(FlexDirection.COLUMN);
            layout.alignItems(AlignItems.CENTER);
            layout.justifyContent(AlignContent.CENTER);
            layout.gapAll(4);
        });
        body.addChildren(
                centeredLineLabel(Component.translatable("screen.incore.market.card.slot"), UIScreenTheme.Machine.TITLE_TEXT),
                cardSlot(terminal)
        );
        if (meTerminal && terminal instanceof MarketTerminalMeBlockEntity me) {
            body.addChild(centeredBoundLine(() -> Component.translatable(me.ae2Linked()
                    ? (me.ae2Online() ? "screen.incore.market.ae2.online" : "screen.incore.market.ae2.offline")
                    : "screen.incore.market.ae2.unlinked")));
        }
        section.addChildren(body);
        return section;
    }

    private static UIElement shipmentStatusSection(ShipmentTerminalBlockEntity terminal) {
        UIElement section = machineSection(224, 36);
        UIElement row = new UIElement().layout(layout -> {
            layout.widthPercent(100);
            layout.flexDirection(FlexDirection.ROW);
            layout.alignItems(AlignItems.START);
            layout.gapAll(8);
        });

        UIElement text = new UIElement().layout(layout -> {
            layout.flex(1);
            layout.flexDirection(FlexDirection.COLUMN);
            layout.gapAll(3);
        });
        ProgressBar progressBar = INCoreLdLibUiScaffold.slimProgressBar();
        progressBar.bind(DataBindingBuilder.floatValS2C(() -> terminal.progressForDisplay() / (float) Math.max(1, terminal.maxProgressForDisplay())).build());
        text.addChildren(
                lineLabel(Component.translatable("screen.incore.common.status"), UIScreenTheme.Machine.TITLE_TEXT),
                boundLine(() -> shipmentStatus(terminal.statusForDisplay())),
                progressBar
        );

        row.addChildren(text, statusLamp(() -> shipmentStatusColor(terminal.statusForDisplay())));
        section.addChild(row);
        return section;
    }

    private static UIElement shipmentWorkSection(ShipmentTerminalBlockEntity terminal) {
        UIElement section = machineSection(224, 74);
        UIElement row = new UIElement().layout(layout -> {
            layout.widthPercent(100);
            layout.flexDirection(FlexDirection.ROW);
            layout.gapAll(10);
        });
        row.addChildren(
                new UIElement().layout(layout -> {
                    layout.flexDirection(FlexDirection.COLUMN);
                    layout.gapAll(4);
                }).addChildren(
                        lineLabel(Component.translatable("screen.incore.market.shipment.input"), UIScreenTheme.Machine.TITLE_TEXT),
                        slotGrid(terminal, ShipmentTerminalBlockEntity.INPUT_SLOT_COUNT, 9, false)
                ),
                new UIElement().layout(layout -> {
                    layout.width(44);
                    layout.flexDirection(FlexDirection.COLUMN);
                    layout.alignItems(AlignItems.CENTER);
                    layout.gapAll(6);
                }).addChildren(
                        lineLabel(Component.translatable("screen.incore.market.shipment.card"), themeSecondary()),
                        shipmentCardSlot(terminal)
                )
        );
        section.addChild(row);
        return section;
    }

    private static UIElement autoTraderStatusSection(MarketAutoTraderBlockEntity autoTrader) {
        UIElement section = machineSection(214, 34);
        UIElement row = new UIElement().layout(layout -> {
            layout.widthPercent(100);
            layout.flexDirection(FlexDirection.ROW);
            layout.alignItems(AlignItems.START);
            layout.gapAll(8);
        });

        UIElement text = new UIElement().layout(layout -> {
            layout.flex(1);
            layout.flexDirection(FlexDirection.COLUMN);
            layout.gapAll(3);
        });
        ProgressBar progressBar = INCoreLdLibUiScaffold.slimProgressBar();
        progressBar.bind(DataBindingBuilder.floatValS2C(() -> autoTrader.progressForDisplay() / (float) Math.max(1, autoTrader.maxProgressForDisplay())).build());
        text.addChildren(
                lineLabel(Component.literal("Status"), themeSecondary()),
                boundLine(() -> autoTraderStatus(autoTrader.statusForDisplay())),
                progressBar
        );
        row.addChildren(text, statusLamp(() -> autoTraderStatusColor(autoTrader.statusForDisplay())));
        section.addChild(row);
        return section;
    }

    private static UIElement autoTraderTargetSection(BlockUIMenuType.BlockUIHolder holder, MarketAutoTraderBlockEntity autoTrader) {
        UIElement section = machineSection(214, 76);
        UIElement row = new UIElement().layout(layout -> {
            layout.widthPercent(100);
            layout.flexDirection(FlexDirection.ROW);
            layout.gapAll(10);
        });

        UIElement slotColumn = new UIElement().layout(layout -> {
            layout.width(44);
            layout.flexDirection(FlexDirection.COLUMN);
            layout.alignItems(AlignItems.CENTER);
            layout.gapAll(4);
        });
        slotColumn.addChildren(
                targetPicker(holder, autoTrader),
                lineLabel(Component.translatable("screen.incore.market.autotrader.target_hint"), themeMuted()).layout(layout -> layout.width(44))
        );

        UIElement controls = new UIElement().layout(layout -> {
            layout.flex(1);
            layout.flexDirection(FlexDirection.COLUMN);
            layout.gapAll(4);
        });
        controls.addChildren(
                lineLabel(Component.translatable("screen.incore.market.autotrader.target"), UIScreenTheme.Machine.TITLE_TEXT),
                buttonRow(
                        compactButton(Component.literal("Cap -"), () -> autoTrader.setPriceCapSpur(Math.max(1, autoTrader.priceCapSpur() - 1))),
                        compactButton(Component.literal("Cap +"), () -> autoTrader.setPriceCapSpur(autoTrader.priceCapSpur() + 1)),
                        lineLabel(Component.literal("Cap: " + autoTrader.priceCapSpurForDisplay()), themeSecondary()).layout(layout -> layout.flex(1))
                ),
                buttonRow(
                        compactButton(Component.literal("Clear"), () -> autoTrader.setTargetItemId(null)).layout(layout -> layout.width(50)),
                        compactButton(Component.literal("Stk -"), () -> autoTrader.setBatchSize(Math.max(1, autoTrader.batchSize() - 1))),
                        compactButton(Component.literal("Stk +"), () -> autoTrader.setBatchSize(Math.min(64, autoTrader.batchSize() + 1))),
                        lineLabel(Component.literal("Stacks: " + autoTrader.batchSizeForDisplay()), themeSecondary()).layout(layout -> layout.flex(1))
                )
        );

        row.addChildren(slotColumn, controls);
        section.addChild(row);
        return section;
    }

    private static UIElement autoTraderOutputSection(MarketAutoTraderBlockEntity autoTrader) {
        UIElement section = machineSection(214, 74);
        UIElement row = new UIElement().layout(layout -> {
            layout.widthPercent(100);
            layout.flexDirection(FlexDirection.ROW);
            layout.gapAll(10);
        });
        row.addChildren(
                new UIElement().layout(layout -> {
                    layout.width(36);
                    layout.flexDirection(FlexDirection.COLUMN);
                    layout.alignItems(AlignItems.CENTER);
                    layout.gapAll(4);
                }).addChildren(
                        lineLabel(Component.literal("Card"), themeSecondary()),
                        cardSlot(autoTrader)
                ),
                new UIElement().layout(layout -> {
                    layout.flex(1);
                    layout.flexDirection(FlexDirection.COLUMN);
                    layout.gapAll(4);
                }).addChildren(
                        lineLabel(Component.literal("Output"), themeSecondary()),
                        slotGrid(autoTrader, MarketAutoTraderBlockEntity.OUTPUT_COUNT, 9, true)
                )
        );
        section.addChild(row);
        return section;
    }

    private static UIElement inventorySection() {
        UIElement section = machineSection(214, 98);
        UIElement title = lineLabel(Component.translatable("container.inventory"), themeSecondary());
        title.layout(layout -> layout.widthPercent(100));
        InventorySlots slots = new InventorySlots();
        slots.apply(slot -> styleSlot(slot, -10, true));
        UIElement centered = new UIElement().layout(layout -> {
            layout.widthPercent(100);
            layout.flexDirection(FlexDirection.COLUMN);
            layout.alignItems(AlignItems.CENTER);
            layout.gapAll(0);
        });
        centered.addChild(slots);
        section.addChildren(title, centered);
        return section;
    }

    private static Button compactButton(Component text, Runnable onClick) {
        Button button = INCoreLdLibUiScaffold.actionButton(text, 16);
        button.layout(layout -> layout.width(34));
        button.setOnServerClick(event -> onClick.run());
        return button;
    }

    private static UIElement buttonRow(UIElement... children) {
        UIElement row = new UIElement().layout(layout -> {
            layout.widthPercent(100);
            layout.flexDirection(FlexDirection.ROW);
            layout.alignItems(AlignItems.CENTER);
            layout.gapAll(4);
        });
        row.addChildren(children);
        return row;
    }

    private static UIElement statusLamp(java.util.function.IntSupplier colorSupplier) {
        UIElement lamp = new StatusLampElement(colorSupplier);
        lamp.layout(layout -> {
            layout.width(8);
            layout.height(8);
        });
        return lamp;
    }

    private static ItemSlot targetPicker(BlockUIMenuType.BlockUIHolder holder, MarketAutoTraderBlockEntity autoTrader) {
        ItemSlot slot = new ItemSlot().xeiPhantom();
        styleSlot(slot, 0, false);
        slot.slotStyle(style -> style.acceptQuickMove(false));
        slot.bind(DataBindingBuilder.itemStackS2C(() -> targetStack(autoTrader)).build());
        slot.registerValueListener(stack -> {
            ResourceLocation itemId = stack.isEmpty() ? null : BuiltInRegistries.ITEM.getKey(stack.getItem());
            MarketNetworking.sendAutoTraderConfig(
                    holder.pos.asLong(),
                    itemId == null ? "" : itemId.toString(),
                    autoTrader.priceCapSpurForDisplay(),
                    autoTrader.batchSizeForDisplay()
            );
        });
        return slot;
    }

    private static ItemSlot cardSlot(AbstractMarketTerminalBlockEntity terminal) {
        ItemSlot slot = new ItemSlot(new Slot(terminal, AbstractMarketTerminalBlockEntity.CARD_SLOT, 0, 0) {
            @Override
            public boolean mayPlace(ItemStack stack) {
                return terminal.canPlaceItem(AbstractMarketTerminalBlockEntity.CARD_SLOT, stack);
            }
        });
        styleSlot(slot, 20, false);
        return slot;
    }

    private static ItemSlot cardSlot(MarketAutoTraderBlockEntity autoTrader) {
        ItemSlot slot = new ItemSlot(new Slot(autoTrader, MarketAutoTraderBlockEntity.CARD_SLOT, 0, 0) {
            @Override
            public boolean mayPlace(ItemStack stack) {
                return autoTrader.canPlaceItem(MarketAutoTraderBlockEntity.CARD_SLOT, stack);
            }
        });
        styleSlot(slot, 20, false);
        return slot;
    }

    private static ItemSlot shipmentCardSlot(ShipmentTerminalBlockEntity terminal) {
        ItemSlot slot = new ItemSlot(new Slot(terminal, ShipmentTerminalBlockEntity.CARD_SLOT, 0, 0) {
            @Override
            public boolean mayPlace(ItemStack stack) {
                return terminal.canPlaceItem(ShipmentTerminalBlockEntity.CARD_SLOT, stack);
            }
        });
        styleSlot(slot, 20, false);
        return slot;
    }

    private static UIElement slotGrid(net.minecraft.world.Container container, int slotCount, int columns, boolean outputOnly) {
        UIElement grid = new UIElement().layout(layout -> {
            layout.flexDirection(FlexDirection.COLUMN);
            layout.gapAll(2);
        });
        int rows = (int) Math.ceil(slotCount / (double) columns);
        for (int rowIndex = 0; rowIndex < rows; rowIndex++) {
            UIElement row = new UIElement().layout(layout -> {
                layout.flexDirection(FlexDirection.ROW);
                layout.gapAll(0);
            });
            for (int col = 0; col < columns; col++) {
                int slotIndex = rowIndex * columns + col;
                if (slotIndex >= slotCount) {
                    break;
                }
                int actualIndex = outputOnly ? MarketAutoTraderBlockEntity.OUTPUT_START + slotIndex : slotIndex;
                ItemSlot slot = new ItemSlot(new Slot(container, actualIndex, 0, 0) {
                    @Override
                    public boolean mayPlace(ItemStack stack) {
                        return !outputOnly && container.canPlaceItem(actualIndex, stack);
                    }
                });
                styleSlot(slot, outputOnly ? 10 : 15, false);
                row.addChild(slot);
            }
            grid.addChild(row);
        }
        return grid;
    }

    private static Label boundLine(java.util.function.Supplier<Component> textSupplier) {
        Label label = lineLabel(Component.empty(), themeSecondary());
        label.bind(DataBindingBuilder.componentS2C(textSupplier).build());
        return label;
    }

    private static Label centeredBoundLine(java.util.function.Supplier<Component> textSupplier) {
        Label label = centeredLineLabel(Component.empty(), themeSecondary());
        label.bind(DataBindingBuilder.componentS2C(textSupplier).build());
        return label;
    }

    private static Label lineLabel(Component text, int color) {
        Label label = new Label();
        label.setText(text);
        label.getLayout().widthPercent(100);
        label.textStyle(style -> style
                .adaptiveHeight(true)
                .adaptiveWidth(false)
                .textWrap(TextWrap.WRAP)
                .textAlignHorizontal(Horizontal.LEFT)
                .textColor(color));
        return label;
    }

    private static Label centeredLineLabel(Component text, int color) {
        Label label = lineLabel(text, color);
        label.textStyle(style -> style
                .adaptiveHeight(false)
                .adaptiveWidth(false)
                .textWrap(TextWrap.HIDE)
                .textAlignHorizontal(Horizontal.CENTER)
                .textColor(color));
        return label;
    }

    private static UIElement overlay(UIElement window) {
        return new UIElement().layout(layout -> {
            layout.widthPercent(100);
            layout.heightPercent(100);
            layout.justifyContent(AlignContent.CENTER);
            layout.alignItems(AlignItems.CENTER);
        }).addChild(window);
    }

    private static UIElement centeredWindow(int width, int height) {
        UIElement window = new UIElement().layout(layout -> {
            layout.width(width);
            layout.height(height);
            layout.flexDirection(FlexDirection.COLUMN);
            layout.paddingAll(8);
            layout.gapAll(6);
        });
        window.style(style -> style.backgroundTexture(WINDOW_TEXTURE));
        return window;
    }

    private static UIElement headerStrip(Component title) {
        UIElement header = new UIElement().layout(layout -> {
            layout.widthPercent(100);
            layout.height(14);
            layout.paddingHorizontal(6);
            layout.alignItems(AlignItems.CENTER);
        });
        header.style(style -> style.backgroundTexture(HEADER_TEXTURE));
        header.addChild(lineLabel(title, UIScreenTheme.Machine.TITLE_TEXT));
        return header;
    }

    private static UIElement machineSection(int width, int height) {
        UIElement section = new UIElement().layout(layout -> {
            layout.width(width);
            layout.height(height);
            layout.paddingAll(8);
            layout.flexDirection(FlexDirection.COLUMN);
            layout.gapAll(4);
        });
        section.style(style -> style.backgroundTexture(SECTION_TEXTURE));
        return section;
    }

    private static UIElement fallback(Component title) {
        return new UIElement().layout(layout -> {
            layout.widthPercent(100);
            layout.heightPercent(100);
            layout.justifyContent(AlignContent.CENTER);
            layout.alignItems(AlignItems.CENTER);
        }).addChild(lineLabel(title, themeSecondary()));
    }

    private static ModularUI build(BlockUIMenuType.BlockUIHolder holder, UIElement root) {
        return new ModularUI(
                UI.of(
                        root,
                        StylesheetManager.INSTANCE.getStylesheetSafe(StylesheetManager.MC),
                        StylesheetManager.INSTANCE.getStylesheetSafe(INCoreLdLibStyles.BASE)
                ),
                holder.player
        );
    }

    private static void styleSlot(ItemSlot slot, int quickMovePriority, boolean playerSlot) {
        slot.getStyle().backgroundTexture(SLOT_TEXTURE);
        slot.slotStyle(style -> style
                .isPlayerSlot(playerSlot)
                .quickMovePriority(quickMovePriority)
        );
    }

    private static IGuiTexture panelTexture(int fill, int border) {
        return new BeveledRectTexture(fill, border, fill, fill, 1, 0);
    }

    private static int themeSecondary() {
        return 0xFFD2D7E0;
    }

    private static int themeMuted() {
        return 0xFFA8B1BF;
    }

    private static ItemStack targetStack(MarketAutoTraderBlockEntity autoTrader) {
        ResourceLocation id = autoTrader.targetItemIdForDisplay();
        if (id == null) {
            return ItemStack.EMPTY;
        }
        Item item = BuiltInRegistries.ITEM.get(id);
        return item == null || item == Items.AIR ? ItemStack.EMPTY : new ItemStack(item);
    }

    private static Component shipmentStatus(int status) {
        return switch (status) {
            case ShipmentTerminalBlockEntity.STATUS_DISABLED -> Component.translatable("screen.incore.market.shipment.status.disabled");
            case ShipmentTerminalBlockEntity.STATUS_NO_CARD -> Component.translatable("screen.incore.market.shipment.status.no_card");
            case ShipmentTerminalBlockEntity.STATUS_NO_ITEMS -> Component.translatable("screen.incore.market.shipment.status.no_items");
            case ShipmentTerminalBlockEntity.STATUS_INVALID_ITEM -> Component.translatable("screen.incore.market.shipment.status.invalid_item");
            case ShipmentTerminalBlockEntity.STATUS_NEED_FULL_STACK -> Component.translatable("screen.incore.market.shipment.status.need_full_stack");
            case ShipmentTerminalBlockEntity.STATUS_NO_RPM -> Component.translatable("screen.incore.market.shipment.status.no_rpm");
            case ShipmentTerminalBlockEntity.STATUS_NO_STRESS -> Component.translatable("screen.incore.market.shipment.status.no_stress");
            case ShipmentTerminalBlockEntity.STATUS_NO_POWER -> Component.translatable("screen.incore.market.shipment.status.no_power");
            default -> Component.translatable("screen.incore.market.shipment.status.ready");
        };
    }

    private static int shipmentStatusColor(int status) {
        return switch (status) {
            case ShipmentTerminalBlockEntity.STATUS_DISABLED -> UIScreenTheme.Machine.STATUS_DISABLED_TEXT;
            case ShipmentTerminalBlockEntity.STATUS_NO_CARD, ShipmentTerminalBlockEntity.STATUS_INVALID_ITEM,
                 ShipmentTerminalBlockEntity.STATUS_NO_STRESS, ShipmentTerminalBlockEntity.STATUS_NO_POWER -> UIScreenTheme.Machine.STATUS_ERROR_TEXT;
            case ShipmentTerminalBlockEntity.STATUS_NO_ITEMS, ShipmentTerminalBlockEntity.STATUS_NEED_FULL_STACK,
                 ShipmentTerminalBlockEntity.STATUS_NO_RPM -> UIScreenTheme.Machine.STATUS_WARNING_TEXT;
            default -> UIScreenTheme.Machine.STATUS_READY_TEXT;
        };
    }

    private static Component autoTraderStatus(int status) {
        return switch (status) {
            case MarketAutoTraderBlockEntity.STATUS_DISABLED -> Component.translatable("screen.incore.market.autotrader.status.disabled");
            case MarketAutoTraderBlockEntity.STATUS_NO_CARD -> Component.translatable("screen.incore.market.autotrader.status.no_card");
            case MarketAutoTraderBlockEntity.STATUS_NO_TARGET -> Component.translatable("screen.incore.market.autotrader.status.no_target");
            case MarketAutoTraderBlockEntity.STATUS_PRICE_TOO_HIGH -> Component.translatable("screen.incore.market.autotrader.status.price_too_high");
            case MarketAutoTraderBlockEntity.STATUS_NO_FUNDS -> Component.translatable("screen.incore.market.autotrader.status.no_funds");
            case MarketAutoTraderBlockEntity.STATUS_OUTPUT_FULL -> Component.translatable("screen.incore.market.autotrader.status.output_full");
            case MarketAutoTraderBlockEntity.STATUS_NO_RPM -> Component.translatable("screen.incore.market.autotrader.status.no_rpm");
            case MarketAutoTraderBlockEntity.STATUS_NO_STRESS -> Component.translatable("screen.incore.market.autotrader.status.no_stress");
            case MarketAutoTraderBlockEntity.STATUS_NO_POWER -> Component.translatable("screen.incore.market.autotrader.status.no_power");
            default -> Component.translatable("screen.incore.market.autotrader.status.ready");
        };
    }

    private static int autoTraderStatusColor(int status) {
        return switch (status) {
            case MarketAutoTraderBlockEntity.STATUS_READY -> UIScreenTheme.Machine.STATUS_READY_TEXT;
            case MarketAutoTraderBlockEntity.STATUS_DISABLED -> UIScreenTheme.Machine.STATUS_DISABLED_TEXT;
            case MarketAutoTraderBlockEntity.STATUS_PRICE_TOO_HIGH, MarketAutoTraderBlockEntity.STATUS_NO_FUNDS,
                 MarketAutoTraderBlockEntity.STATUS_NO_STRESS, MarketAutoTraderBlockEntity.STATUS_NO_POWER -> UIScreenTheme.Machine.STATUS_ERROR_TEXT;
            default -> UIScreenTheme.Machine.STATUS_WARNING_TEXT;
        };
    }

    private static <T> @Nullable T blockEntity(BlockUIMenuType.BlockUIHolder holder, Class<T> type) {
        if (!(holder.player.level().getBlockEntity(holder.pos) instanceof Object blockEntity) || !type.isInstance(blockEntity)) {
            return null;
        }
        return type.cast(blockEntity);
    }

    private static final class StatusLampElement extends UIElement {
        private final java.util.function.IntSupplier colorSupplier;

        private StatusLampElement(java.util.function.IntSupplier colorSupplier) {
            this.colorSupplier = colorSupplier;
            internalSetup();
        }

        @Override
        public void drawBackgroundAdditional(GUIContext guiContext) {
            int x = Math.round(getPositionX());
            int y = Math.round(getPositionY());
            guiContext.graphics.fill(x, y, x + 8, y + 8, colorSupplier.getAsInt());
        }
    }
}
