package ozokuz.incore.integration.ldlib.ui.player;

import com.google.gson.Gson;
import com.lowdragmc.lowdraglib2.gui.sync.bindings.IBindable;
import com.lowdragmc.lowdraglib2.gui.texture.IGuiTexture;
import com.lowdragmc.lowdraglib2.gui.texture.ItemStackTexture;
import com.lowdragmc.lowdraglib2.gui.texture.RectTexture;
import com.lowdragmc.lowdraglib2.gui.ui.UIElement;
import com.lowdragmc.lowdraglib2.gui.ui.data.Horizontal;
import com.lowdragmc.lowdraglib2.gui.ui.data.ScrollDisplay;
import com.lowdragmc.lowdraglib2.gui.ui.data.ScrollerMode;
import com.lowdragmc.lowdraglib2.gui.ui.data.TextWrap;
import com.lowdragmc.lowdraglib2.gui.ui.elements.Button;
import com.lowdragmc.lowdraglib2.gui.ui.elements.Label;
import com.lowdragmc.lowdraglib2.gui.ui.elements.ScrollerView;
import com.lowdragmc.lowdraglib2.gui.ui.elements.TextField;
import com.lowdragmc.lowdraglib2.gui.ui.rendering.GUIContext;
import dev.vfyjxf.taffy.style.AlignContent;
import dev.vfyjxf.taffy.style.AlignItems;
import dev.vfyjxf.taffy.style.FlexDirection;
import dev.vfyjxf.taffy.style.TaffyPosition;
import java.util.ArrayList;
import java.util.Comparator;
import java.util.List;
import net.minecraft.client.Minecraft;
import net.minecraft.client.gui.Font;
import net.minecraft.core.registries.BuiltInRegistries;
import net.minecraft.network.chat.Component;
import net.minecraft.resources.ResourceLocation;
import net.minecraft.world.item.Item;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.Items;
import net.neoforged.neoforge.network.PacketDistributor;
import org.jetbrains.annotations.Nullable;
import ozokuz.incore.client.ui.UIScreenTheme;
import ozokuz.incore.features.market.MarketService;
import ozokuz.incore.features.market.network.MarketNetworking;
import ozokuz.incore.integration.ldlib.ui.RequestBackIncoreUiPayload;
import ozokuz.incore.integration.ldlib.ui.texture.BeveledRectTexture;

final class MarketAppUiElement extends UIElement implements IBindable<String>, PlayerStatusRouteEscapeHandler {
    private static final Gson GSON = new Gson();
    private static final IGuiTexture SCREEN_OVERLAY = RectTexture.of(0x78000000);
    private static final IGuiTexture OUTER_PANEL = panelTexture(
            UIScreenTheme.MarketShop.OUTER_PANEL_FILL,
            UIScreenTheme.MarketShop.OUTER_PANEL_BORDER
    );
    private static final IGuiTexture SECTION_PANEL = panelTexture(
            UIScreenTheme.MarketShop.SECTION_PANEL_FILL,
            UIScreenTheme.MarketShop.SECTION_PANEL_BORDER
    );
    private static final IGuiTexture MODAL_PANEL = panelTexture(0xEE161A21, UIScreenTheme.MarketShop.OUTER_PANEL_BORDER);
    private static final IGuiTexture TILE_IDLE = panelTexture(
            UIScreenTheme.MarketShop.ITEM_TILE_FILL,
            UIScreenTheme.MarketShop.ITEM_TILE_BORDER
    );
    private static final IGuiTexture TILE_HOVER = panelTexture(
            UIScreenTheme.MarketShop.ITEM_TILE_FILL_HOVER,
            UIScreenTheme.MarketShop.ITEM_TILE_BORDER_HOVER
    );
    private static final IGuiTexture TILE_SELECTED = panelTexture(
            UIScreenTheme.MarketShop.ITEM_TILE_FILL_SELECTED,
            UIScreenTheme.MarketShop.ITEM_TILE_BORDER_SELECTED
    );
    private static final IGuiTexture BUTTON_IDLE = panelTexture(0xFF8C8C8C, 0xFFCFCFCF);
    private static final IGuiTexture BUTTON_HOVER = panelTexture(0xFFA4A4A4, 0xFFF0F0F0);
    private static final IGuiTexture BUTTON_PRESSED = panelTexture(0xFF737373, 0xFFD0D0D0);
    private static final IGuiTexture SCROLL_TRACK_TEXTURE = panelTexture(0xAA10161D, 0xFF1F2731);
    private static final IGuiTexture SCROLL_THUMB_IDLE_TEXTURE = panelTexture(
            UIScreenTheme.MarketShop.SCROLLBAR_THUMB_FILL,
            UIScreenTheme.MarketShop.SCROLLBAR_THUMB_BORDER
    );
    private static final IGuiTexture SCROLL_THUMB_HOVER_TEXTURE = panelTexture(
            UIScreenTheme.MarketShop.SCROLLBAR_THUMB_FILL_ACTIVE,
            UIScreenTheme.MarketShop.SCROLLBAR_THUMB_BORDER
    );
    private static final int TILE_WIDTH = 136;
    private static final int TILE_HEIGHT = 42;
    private static final int TILE_GAP = 6;
    private static final int LIST_COLUMNS = 5;
    private static final ResourceLocation SPUR_ITEM_ID = ResourceLocation.parse("numismatics:spur");

    private String currentJson = "";
    private MarketService.ScreenData data = emptyData();
    private @Nullable String selectedItemId;
    private ModalMode modalMode = ModalMode.NONE;
    private ViewMode viewMode = ViewMode.LIST;
    private int quantity = 1;
    private @Nullable Long subscribedTerminalPos;
    private @Nullable String subscribedItemId;

    MarketAppUiElement() {
        layout(layout -> {
            layout.widthPercent(100);
            layout.heightPercent(100);
        });
        internalSetup();
        rebuild();
    }

    @Override
    public String getValue() {
        return currentJson;
    }

    @Override
    public MarketAppUiElement setValue(@Nullable String value) {
        String nextJson = value == null ? "" : value;
        if (nextJson.isBlank()) {
            currentJson = "";
            data = emptyData();
            selectedItemId = null;
            modalMode = ModalMode.NONE;
            viewMode = ViewMode.LIST;
            quantity = 1;
            unsubscribeViewer();
            rebuild();
            return this;
        }
        if (nextJson.equals(currentJson) && !getChildren().isEmpty()) {
            return this;
        }

        boolean firstLoad = currentJson.isBlank();
        currentJson = nextJson;
        data = parse(nextJson);
        syncSelection();
        if (firstLoad) {
            viewMode = ViewMode.LIST;
        }
        clampQuantity();
        rebuild();
        syncViewerSubscription();
        return this;
    }

    public void applySnapshot(String json) {
        if (json == null || json.isBlank()) {
            return;
        }
        currentJson = json;
        data = parse(json);
        syncSelection();
        clampQuantity();
        rebuild();
        syncViewerSubscription();
    }

    @Override
    public boolean consumeEscape() {
        if (modalMode != ModalMode.NONE) {
            modalMode = ModalMode.NONE;
            clampQuantity();
            rebuild();
            return true;
        }
        if (viewMode == ViewMode.DETAIL) {
            viewMode = ViewMode.LIST;
            rebuild();
            return true;
        }
        return false;
    }

    private void rebuild() {
        clearAllChildren();
        addChild(rootView());
    }

    private UIElement rootView() {
        return new UIElement()
                .layout(layout -> {
                    layout.widthPercent(100);
                    layout.heightPercent(100);
                    layout.paddingHorizontal(10);
                    layout.paddingVertical(12);
                    layout.justifyContent(AlignContent.CENTER);
                    layout.alignItems(AlignItems.CENTER);
                })
                .style(style -> style.backgroundTexture(SCREEN_OVERLAY))
                .addChildren(
                        screenShell().layout(layout -> {
                            layout.flex(1);
                            layout.maxWidth(1010);
                            layout.maxHeight(620);
                            layout.widthPercent(100);
                            layout.heightPercent(100);
                        }),
                        modalMode == ModalMode.NONE
                                ? new UIElement().setDisplay(false)
                                : createModalOverlay().layout(layout -> {
                                    layout.positionType(TaffyPosition.ABSOLUTE);
                                    layout.left(0);
                                    layout.top(0);
                                    layout.right(0);
                                    layout.bottom(0);
                                })
                );
    }

    private UIElement screenShell() {
        UIElement shell = panel(OUTER_PANEL);
        shell.layout(layout -> {
            layout.widthPercent(100);
            layout.heightPercent(100);
            layout.flexDirection(FlexDirection.COLUMN);
            layout.paddingAll(10);
            layout.gapAll(10);
        });
        shell.addChildren(headerBand(), contentArea(), footerArea());
        return shell;
    }

    private UIElement headerBand() {
        UIElement header = new UIElement().layout(layout -> {
            layout.widthPercent(100);
            layout.height(24);
            layout.flexDirection(FlexDirection.ROW);
            layout.alignItems(AlignItems.CENTER);
        });
        header.addChildren(headerLeft(), headerTitle(), balancePanel());
        return header;
    }

    private UIElement headerLeft() {
        UIElement left = new UIElement().layout(layout -> {
            layout.width(310);
            layout.flexDirection(FlexDirection.ROW);
            layout.alignItems(AlignItems.CENTER);
            layout.gapAll(10);
        });
        left.addChildren(
                textLine(
                        data.canTrade()
                                ? Component.translatable("screen.incore.market.mode.terminal")
                                : Component.translatable("screen.incore.market.mode.read_only"),
                        data.canTrade() ? UIScreenTheme.MarketShop.MODE_ACTIVE_TEXT : UIScreenTheme.MarketShop.MODE_WARNING_TEXT
                )
        );
        if (data.ae2Linked()) {
            left.addChild(textLine(
                    Component.translatable(data.ae2Online() ? "screen.incore.market.ae2.online" : "screen.incore.market.ae2.offline"),
                    data.ae2Online() ? UIScreenTheme.MarketShop.TEXT_POSITIVE : UIScreenTheme.MarketShop.TEXT_NEGATIVE
            ));
        }
        return left;
    }

    private UIElement headerTitle() {
        Component title = viewMode == ViewMode.DETAIL
                ? Component.translatable("screen.incore.market.details.title")
                : Component.translatable("screen.incore.market.title");
        return textLine(title, UIScreenTheme.MarketShop.TITLE_TEXT).layout(layout -> {
            layout.flex(1);
        });
    }

    private UIElement contentArea() {
        return viewMode == ViewMode.DETAIL ? detailView() : listView();
    }

    private UIElement footerArea() {
        UIElement footer = new UIElement().layout(layout -> {
            layout.widthPercent(100);
            layout.height(24);
            layout.flexDirection(FlexDirection.ROW);
            layout.alignItems(AlignItems.CENTER);
        });
        if (viewMode == ViewMode.DETAIL) {
            Button back = classicButton(Component.translatable("screen.incore.market.back"), 60, 20);
            back.setOnClick(event -> {
                viewMode = ViewMode.LIST;
                rebuild();
            });
            footer.addChild(back);
            footer.addChild(new UIElement().layout(layout -> layout.flex(1)));
            MarketService.ItemView selected = selectedItem();
            if (selected != null && data.canTrade() && data.terminalPos() != null) {
                footer.addChildren(tradeActionButton(selected, ModalMode.BUY), tradeActionButton(selected, ModalMode.SELL));
            }
            return footer;
        }

        footer.addChild(new UIElement().layout(layout -> layout.flex(1)));
        Button done = classicButton(Component.translatable("gui.done"), 80, 20);
        done.setOnClick(event -> PacketDistributor.sendToServer(RequestBackIncoreUiPayload.INSTANCE));
        footer.addChild(done);
        return footer;
    }

    private UIElement listView() {
        return panel(SECTION_PANEL).layout(layout -> {
            layout.widthPercent(100);
            layout.flex(1);
            layout.minHeight(0);
            layout.justifyContent(AlignContent.START);
            layout.alignItems(AlignItems.START);
            layout.paddingAll(10);
        }).addChild(itemGridScroller());
    }

    private UIElement detailView() {
        UIElement view = new UIElement().layout(layout -> {
            layout.widthPercent(100);
            layout.flex(1);
            layout.minHeight(0);
            layout.flexDirection(FlexDirection.COLUMN);
            layout.gapAll(10);
        });

        MarketService.ItemView selected = selectedItem();
        if (selected == null) {
            view.addChild(panel(SECTION_PANEL).layout(layout -> {
                layout.widthPercent(100);
                layout.flex(1);
                layout.paddingAll(12);
            }).addChild(textLine(Component.translatable("screen.incore.market.no_selection"), UIScreenTheme.MarketShop.TEXT_MUTED)));
            return view;
        }

        view.addChildren(
                summaryPanel(selected),
                chartPanel(Component.translatable("screen.incore.market.chart.intraday"), selected.candles(), 24, 108),
                chartPanel(Component.translatable("screen.incore.market.chart.month"), selected.candles(), 24 * 30, 0).layout(layout -> {
                    layout.flex(1);
                    layout.minHeight(96);
                })
        );
        return view;
    }

    private UIElement summaryPanel(MarketService.ItemView selected) {
        UIElement panel = panel(SECTION_PANEL);
        panel.layout(layout -> {
            layout.widthPercent(100);
            layout.height(92);
            layout.flexDirection(FlexDirection.ROW);
            layout.alignItems(AlignItems.START);
            layout.paddingAll(10);
            layout.gapAll(12);
        });

        UIElement meta = new UIElement().layout(layout -> {
            layout.width(260);
            layout.flexDirection(FlexDirection.COLUMN);
            layout.gapAll(2);
        });
        UIElement currentRow = new UIElement().layout(layout -> {
            layout.flexDirection(FlexDirection.ROW);
            layout.alignItems(AlignItems.CENTER);
            layout.justifyContent(AlignContent.START);
            layout.gapAll(2);
        });
        currentRow.addChildren(
                compactLabeledSpurLine(Component.literal("Current:"), selected.currentPriceSpur(), UIScreenTheme.MarketShop.TEXT_PRIMARY),
                inlineText(dayChangeLabel(selected), dayChangeColor(selected.dayChangePercent()))
        );
        meta.addChildren(
                textLine(Component.literal(selected.displayName()), UIScreenTheme.MarketShop.ITEM_NAME_TEXT),
                currentRow,
                labeledSpurLine(Component.literal("Base:"), selected.basePriceSpur(), UIScreenTheme.MarketShop.TEXT_NEUTRAL),
                textLine(Component.translatable("screen.incore.market.demand", formatDemand(selected.demandIndex())), UIScreenTheme.MarketShop.TEXT_NEUTRAL),
                textLine(ownershipLabel(selected), UIScreenTheme.MarketShop.TEXT_MUTED)
        );

        panel.addChildren(iconBox(selected.itemId(), 16), meta, new UIElement().layout(layout -> layout.flex(1)));
        return panel;
    }

    private UIElement chartPanel(Component title, List<MarketService.CandleView> candles, int sampleCount, int height) {
        UIElement panel = panel(panelTexture(
                UIScreenTheme.MarketShop.CHART_PANEL_FILL,
                UIScreenTheme.MarketShop.CHART_PANEL_BORDER
        ));
        panel.layout(layout -> {
            layout.widthPercent(100);
            if (height > 0) {
                layout.height(height);
            }
            layout.flexDirection(FlexDirection.COLUMN);
            layout.paddingAll(6);
            layout.gapAll(4);
        });
        panel.addChildren(
                textLine(title, UIScreenTheme.MarketShop.CHART_TITLE_TEXT),
                new MarketChartElement(candles, sampleCount).layout(layout -> {
                    layout.flex(1);
                    layout.minHeight(0);
                    layout.widthPercent(100);
                })
        );
        return panel;
    }

    private UIElement createModalOverlay() {
        MarketService.ItemView selected = selectedItem();
        if (selected == null) {
            modalMode = ModalMode.NONE;
            return new UIElement().setDisplay(false);
        }

        UIElement overlay = new UIElement().layout(layout -> {
            layout.widthPercent(100);
            layout.heightPercent(100);
            layout.justifyContent(AlignContent.CENTER);
            layout.alignItems(AlignItems.CENTER);
        }).style(style -> style.backgroundTexture(RectTexture.of(0x98000000)));

        UIElement modal = panel(MODAL_PANEL);
        modal.layout(layout -> {
            layout.width(500);
            layout.flexDirection(FlexDirection.COLUMN);
            layout.paddingAll(0);
            layout.gapAll(0);
        });
        modal.addChildren(
                modalHeaderBar(),
                modalDivider(),
                modalBodyPanel(selected),
                modalDivider(),
                modalFooterBar(selected)
        );
        overlay.addChild(modal);
        return overlay;
    }

    private UIElement modalTopSection(MarketService.ItemView selected) {
        int stackUnitSize = stackUnitSize(selected.itemId());
        int totalItems = quantity * stackUnitSize;
        int totalSpur = (int) Math.min(Integer.MAX_VALUE, (long) selected.currentPriceSpur() * quantity);

        UIElement section = new UIElement()
                .layout(layout -> {
                    layout.widthPercent(100);
                    layout.flexDirection(FlexDirection.COLUMN);
                    layout.paddingHorizontal(18);
                    layout.paddingVertical(12);
                    layout.gapAll(10);
                })
                .style(style -> style.backgroundTexture(RectTexture.of(0xFF373A41)));

        section.addChildren(
                centeredTextLine(Component.translatable(
                        modalMode == ModalMode.BUY
                                ? "screen.incore.market.confirm_buy.title"
                                : "screen.incore.market.confirm_sell.title"
                ), UIScreenTheme.MarketShop.TITLE_TEXT),
                centeredTextLine(Component.literal(selected.displayName()), UIScreenTheme.MarketShop.ITEM_NAME_TEXT),
                modalExchangeRow(selected, totalSpur, totalItems),
                modalExchangeBadges(selected, totalItems)
        );
        return section;
    }

    private UIElement modalExchangeRow(MarketService.ItemView selected, int totalSpur, int totalItems) {
        UIElement row = new UIElement().layout(layout -> {
            layout.widthPercent(100);
            layout.flexDirection(FlexDirection.ROW);
            layout.alignItems(AlignItems.CENTER);
            layout.justifyContent(AlignContent.CENTER);
            layout.gapAll(16);
        });

        UIElement leftColumn = modalMode == ModalMode.BUY
                ? modalValueColumn(Component.literal("Spur"), inlineSpurValue(totalSpur, UIScreenTheme.MarketShop.TEXT_PRIMARY, 18))
                : modalValueColumn(Component.literal("Items"), inlineItemValue(selected.itemId(), totalItems, UIScreenTheme.MarketShop.TEXT_PRIMARY, 18));
        UIElement rightColumn = modalMode == ModalMode.BUY
                ? modalValueColumn(Component.literal("Items"), inlineItemValue(selected.itemId(), totalItems, UIScreenTheme.MarketShop.TEXT_PRIMARY, 18))
                : modalValueColumn(Component.literal("Spur"), inlineSpurValue(totalSpur, UIScreenTheme.MarketShop.TEXT_PRIMARY, 18));

        row.addChildren(
                leftColumn,
                centeredInlineText(Component.literal(">>"), UIScreenTheme.MarketShop.TEXT_PRIMARY),
                rightColumn
        );
        return row;
    }

    private UIElement modalValueColumn(Component title, UIElement value) {
        UIElement column = new UIElement().layout(layout -> {
            layout.width(108);
            layout.flexDirection(FlexDirection.COLUMN);
            layout.alignItems(AlignItems.CENTER);
            layout.justifyContent(AlignContent.CENTER);
            layout.gapAll(4);
        });
        column.addChildren(centeredTextLine(title, UIScreenTheme.MarketShop.TEXT_MUTED), value);
        return column;
    }

    private UIElement modalExchangeBadges(MarketService.ItemView selected, int totalItems) {
        MarketService.SaleQuote saleQuote = MarketService.quoteSale(selected.currentPriceSpur(), quantity);
        UIElement row = new UIElement().layout(layout -> {
            layout.widthPercent(100);
            layout.flexDirection(FlexDirection.ROW);
            layout.alignItems(AlignItems.START);
            layout.justifyContent(AlignContent.SPACE_BETWEEN);
            layout.gapAll(10);
        });

        if (modalMode == ModalMode.BUY) {
            UIElement leftColumn = modalChipColumn();
            leftColumn.addChildren(
                    modalSpurChip(Component.literal("Balance"), data.balanceSpur()),
                    modalSpurChip(Component.literal("After"), data.balanceSpur() - quantity * selected.currentPriceSpur())
            );
            UIElement rightColumn = modalChipColumn();
            rightColumn.addChild(modalTextChip(Component.literal("Receive"), Component.literal("x" + totalItems)));
            row.addChildren(
                    leftColumn,
                    rightColumn
            );
        } else {
            int ownedItems = data.ae2Linked() ? selected.availableCount() : selected.inventoryCount();
            int remainingItems = Math.max(0, ownedItems - totalItems);
            UIElement leftColumn = modalChipColumn();
            leftColumn.addChildren(
                    modalTextChip(Component.literal(data.ae2Linked() ? "Available" : "Owned"), Component.literal(Integer.toString(ownedItems))),
                    modalTextChip(Component.literal("After"), Component.literal("x" + remainingItems))
            );
            UIElement rightColumn = modalChipColumn();
            rightColumn.addChildren(
                    modalSpurChip(Component.literal("Receive"), saleQuote.netPayoutSpur()),
                    modalSpurChip(Component.literal("Tax"), saleQuote.taxSpur())
            );
            row.addChildren(
                    leftColumn,
                    rightColumn
            );
        }
        return row;
    }

    private UIElement modalBottomSection(MarketService.ItemView selected) {
        UIElement section = new UIElement()
                .layout(layout -> {
                    layout.widthPercent(100);
                    layout.flexDirection(FlexDirection.COLUMN);
                    layout.paddingHorizontal(18);
                    layout.paddingVertical(12);
                    layout.gapAll(10);
                })
                .style(style -> style.backgroundTexture(RectTexture.of(0xCC171C23)));

        section.addChildren(
                centeredRow(quantityControls(selected)),
                modalButtons(selected)
        );
        return section;
    }

    private UIElement quantityControls(MarketService.ItemView selected) {
        UIElement row = new UIElement().layout(layout -> {
            layout.widthPercent(100);
            layout.flexDirection(FlexDirection.ROW);
            layout.alignItems(AlignItems.CENTER);
            layout.gapAll(6);
        });

        Button minus = modalGhostButton(Component.literal("-"), 26, 34);
        minus.setActive(quantity > 1);
        minus.setOnClick(event -> {
            quantity = Math.max(1, quantity - 1);
            rebuild();
        });

        Button plus = modalGhostButton(Component.literal("+"), 26, 34);
        plus.setActive(quantity < maxQuantity(selected, modalMode));
        plus.setOnClick(event -> {
            quantity = Math.min(maxQuantity(selected, modalMode), quantity + 1);
            rebuild();
        });

        Button max = modalGhostButton(Component.translatable("screen.incore.market.confirm.max"), 52, 34);
        max.setActive(quantity < maxQuantity(selected, modalMode));
        max.setOnClick(event -> {
            quantity = Math.max(1, maxQuantity(selected, modalMode));
            rebuild();
        });

        TextField quantityField = new TextField()
                .setNumbersOnlyInt(1, Integer.MAX_VALUE)
                .setText(Integer.toString(quantity))
                .setTextResponder(text -> {
                    if (text.isBlank()) {
                        return;
                    }
                    try {
                        quantity = Math.max(1, Math.min(Integer.parseInt(text), maxQuantity(selected, modalMode)));
                    } catch (NumberFormatException ignored) {
                    }
                });
        quantityField.layout(layout -> {
            layout.flex(1);
            layout.height(34);
        });
        quantityField.style(style -> style.backgroundTexture(RectTexture.of(0xFFE8E8E8)));
        quantityField.textFieldStyle(style -> style
                .textColor(0xFF2A2A2A)
                .cursorColor(0xFF2A2A2A)
                .textShadow(false)
                .placeholder(Component.literal("1"))
        );

        row.addChildren(
                minus,
                quantityField,
                plus,
                max
        );
        return row;
    }

    private UIElement modalButtons(MarketService.ItemView selected) {
        UIElement row = new UIElement().layout(layout -> {
            layout.widthPercent(100);
            layout.flexDirection(FlexDirection.ROW);
            layout.alignItems(AlignItems.CENTER);
            layout.justifyContent(AlignContent.END);
            layout.gapAll(14);
        });

        Button cancel = modalFooterButton(Component.translatable("gui.cancel"), false);
        cancel.setOnClick(event -> {
            modalMode = ModalMode.NONE;
            rebuild();
        });

        Button confirm = modalFooterButton(Component.translatable(
                modalMode == ModalMode.BUY ? "screen.incore.market.confirm.buy" : "screen.incore.market.confirm.sell"
        ), true);
        confirm.setActive(canConfirmTrade(selected));
        confirm.setOnClick(event -> {
            ResourceLocation itemId = parseItemId(selected.itemId());
            Long terminalPos = data.terminalPos();
            if (itemId == null || terminalPos == null) {
                return;
            }
            if (modalMode == ModalMode.BUY) {
                MarketNetworking.sendBuy(terminalPos, itemId, quantity);
            } else if (modalMode == ModalMode.SELL) {
                MarketNetworking.sendSell(terminalPos, itemId, quantity);
            }
            modalMode = ModalMode.NONE;
            rebuild();
            MarketNetworking.subscribeMarketView(true, terminalPos, itemId);
        });

        row.addChildren(cancel, confirm);
        return row;
    }

    private UIElement modalHeaderBar() {
        UIElement header = new UIElement()
                .layout(layout -> {
                    layout.widthPercent(100);
                    layout.height(42);
                    layout.flexDirection(FlexDirection.ROW);
                    layout.alignItems(AlignItems.CENTER);
                    layout.justifyContent(AlignContent.SPACE_BETWEEN);
                    layout.paddingHorizontal(12);
                })
                .style(style -> style.backgroundTexture(RectTexture.of(0xFF353535)));

        Button close = modalGhostButton(Component.literal("X"), 22, 22);
        close.setOnClick(event -> {
            modalMode = ModalMode.NONE;
            rebuild();
        });

        header.addChildren(
                new UIElement().layout(layout -> {
                    layout.flexDirection(FlexDirection.ROW);
                    layout.alignItems(AlignItems.CENTER);
                    layout.gapAll(10);
                }).addChildren(
                        iconTextureBox(spurStack(), 14),
                        inlineText(
                                Component.literal(modalMode == ModalMode.BUY ? "CONFIRM PURCHASE?" : "CONFIRM SALE?"),
                                UIScreenTheme.MarketShop.TITLE_TEXT
                        )
                ),
                close
        );
        return header;
    }

    private UIElement modalBodyPanel(MarketService.ItemView selected) {
        int stackUnitSize = stackUnitSize(selected.itemId());
        int totalItems = quantity * stackUnitSize;
        int totalSpur = (int) Math.min(Integer.MAX_VALUE, (long) selected.currentPriceSpur() * quantity);

        UIElement body = new UIElement()
                .layout(layout -> {
                    layout.widthPercent(100);
                    layout.flexDirection(FlexDirection.ROW);
                    layout.alignItems(AlignItems.START);
                    layout.paddingHorizontal(12);
                    layout.paddingVertical(0);
                })
                .style(style -> style.backgroundTexture(RectTexture.of(0xFF1D1D1D)));

        UIElement left = new UIElement().layout(layout -> {
            layout.flex(1);
            layout.flexDirection(FlexDirection.COLUMN);
            layout.paddingVertical(12);
            layout.paddingRight(12);
            layout.gapAll(12);
        });
        left.addChildren(
                modalAssetBlock(selected),
                panel(panelTexture(0xFF2F2F2F, 0xFF505050)).layout(layout -> {
                    layout.widthPercent(100);
                    layout.flexDirection(FlexDirection.COLUMN);
                    layout.paddingAll(12);
                    layout.gapAll(8);
                }).addChildren(
                        textLine(Component.literal("EXCHANGE PARAMS"), UIScreenTheme.MarketShop.TEXT_MUTED),
                        modalExchangeRow(selected, totalSpur, totalItems)
                )
        );

        UIElement divider = new UIElement()
                .layout(layout -> {
                    layout.width(1);
                    layout.height(182);
                })
                .style(style -> style.backgroundTexture(RectTexture.of(UIScreenTheme.MarketShop.OUTER_PANEL_BORDER)));

        UIElement right = new UIElement().layout(layout -> {
            layout.width(168);
            layout.flexDirection(FlexDirection.COLUMN);
            layout.paddingVertical(12);
            layout.paddingLeft(12);
            layout.gapAll(12);
        });
        right.addChildren(
                new UIElement().layout(layout -> {
                    layout.widthPercent(100);
                    layout.flexDirection(FlexDirection.COLUMN);
                    layout.gapAll(8);
                }).addChildren(
                        textLine(Component.literal("ACCOUNT STATUS"), UIScreenTheme.MarketShop.TEXT_MUTED),
                        modalExchangeBadges(selected, totalItems)
                ),
                new UIElement().layout(layout -> {
                    layout.widthPercent(100);
                    layout.flexDirection(FlexDirection.COLUMN);
                    layout.gapAll(8);
                }).addChildren(
                        textLine(Component.literal("QUANTITY OVERRIDE"), UIScreenTheme.MarketShop.TEXT_MUTED),
                        quantityControls(selected)
                )
        );

        body.addChildren(left, divider, right);
        return body;
    }

    private UIElement modalAssetBlock(MarketService.ItemView selected) {
        UIElement row = new UIElement().layout(layout -> {
            layout.widthPercent(100);
            layout.flexDirection(FlexDirection.ROW);
            layout.alignItems(AlignItems.CENTER);
            layout.gapAll(14);
        });

        UIElement iconPanel = panel(panelTexture(0xFF26302E, 0xFF505050));
        iconPanel.layout(layout -> {
            layout.width(44);
            layout.height(44);
            layout.justifyContent(AlignContent.CENTER);
            layout.alignItems(AlignItems.CENTER);
        });
        iconPanel.addChild(iconBox(selected.itemId(), 26));

        row.addChildren(
                iconPanel,
                textLine(Component.literal(selected.displayName()), UIScreenTheme.MarketShop.TITLE_TEXT)
        );
        return row;
    }

    private UIElement modalFooterBar(MarketService.ItemView selected) {
        return new UIElement()
                .layout(layout -> {
                    layout.widthPercent(100);
                    layout.height(58);
                    layout.paddingHorizontal(12);
                    layout.alignItems(AlignItems.CENTER);
                })
                .style(style -> style.backgroundTexture(RectTexture.of(0xFF1B1B1B)))
                .addChild(modalButtons(selected));
    }

    private UIElement modalDivider() {
        return new UIElement()
                .layout(layout -> {
                    layout.widthPercent(100);
                    layout.height(1);
                })
                .style(style -> style.backgroundTexture(RectTexture.of(UIScreenTheme.MarketShop.OUTER_PANEL_BORDER)));
    }

    private Button modalGhostButton(Component text, float width, float height) {
        Button button = new Button().setText(text);
        button.layout(layout -> {
            layout.width(width);
            layout.height(height);
            layout.alignItems(AlignItems.CENTER);
            layout.justifyContent(AlignContent.CENTER);
        });
        button.text.getLayout().flex(1);
        button.textStyle(style -> style
                .adaptiveWidth(false)
                .textWrap(TextWrap.HIDE)
                .textColor(0xFFFFFFFF)
                .textShadow(false)
        );
        button.buttonStyle(style -> style
                .baseTexture(panelTexture(0xFF303030, 0xFF575757))
                .hoverTexture(panelTexture(0xFF393939, 0xFF6D6D6D))
                .pressedTexture(panelTexture(0xFF262626, 0xFF575757))
        );
        return button;
    }

    private Button modalFooterButton(Component text, boolean primary) {
        Button button = new Button().setText(text);
        button.layout(layout -> {
            layout.width(126);
            layout.height(36);
            layout.alignItems(AlignItems.CENTER);
            layout.justifyContent(AlignContent.CENTER);
        });
        button.text.getLayout().flex(1);
        button.textStyle(style -> style
                .adaptiveWidth(false)
                .textWrap(TextWrap.HIDE)
                .textColor(primary ? 0xFF2A2A2A : 0xFFFFFFFF)
                .textShadow(false)
        );
        button.buttonStyle(style -> style
                .baseTexture(primary ? RectTexture.of(0xFFD1D1D1) : panelTexture(0xFF1F1F1F, 0xFFEAEAEA))
                .hoverTexture(primary ? RectTexture.of(0xFFDDDDDD) : panelTexture(0xFF2A2A2A, 0xFFFFFFFF))
                .pressedTexture(primary ? RectTexture.of(0xFFC3C3C3) : panelTexture(0xFF191919, 0xFFEAEAEA))
        );
        return button;
    }

    private UIElement modalTextChip(Component label, Component value) {
        UIElement chip = panel(panelTexture(0xFF2F2F2F, 0xFF666666));
        chip.layout(layout -> {
            layout.width(86);
            layout.height(54);
            layout.flexDirection(FlexDirection.COLUMN);
            layout.justifyContent(AlignContent.CENTER);
            layout.paddingHorizontal(8);
            layout.gapAll(3);
        });
        chip.addChildren(
                inlineText(label, UIScreenTheme.MarketShop.TEXT_MUTED),
                inlineText(value, UIScreenTheme.MarketShop.TEXT_PRIMARY)
        );
        return chip;
    }

    private UIElement modalSpurChip(Component label, int amount) {
        UIElement chip = panel(panelTexture(0xFF2F2F2F, 0xFF666666));
        chip.layout(layout -> {
            layout.width(86);
            layout.height(54);
            layout.flexDirection(FlexDirection.COLUMN);
            layout.justifyContent(AlignContent.CENTER);
            layout.paddingHorizontal(8);
            layout.gapAll(3);
        });
        UIElement valueRow = new UIElement().layout(layout -> {
            layout.flexDirection(FlexDirection.ROW);
            layout.alignItems(AlignItems.CENTER);
            layout.gapAll(4);
        });
        valueRow.addChildren(
                iconTextureBox(spurStack(), 12),
                inlineText(Component.literal(Integer.toString(amount)), UIScreenTheme.MarketShop.TEXT_PRIMARY)
        );
        chip.addChildren(
                inlineText(label, UIScreenTheme.MarketShop.TEXT_MUTED),
                valueRow
        );
        return chip;
    }

    private UIElement itemGridScroller() {
        ScrollerView scrollerView = createScroller();
        List<MarketService.ItemView> items = orderedItems();
        if (items.isEmpty()) {
            scrollerView.addScrollViewChild(textLine(Component.translatable("screen.incore.market.no_data"), UIScreenTheme.MarketShop.NO_DATA_TEXT));
            return scrollerView;
        }

        for (int index = 0; index < items.size(); index += LIST_COLUMNS) {
            UIElement row = new UIElement().layout(layout -> {
                layout.widthPercent(100);
                layout.flexDirection(FlexDirection.ROW);
                layout.justifyContent(AlignContent.START);
                layout.alignItems(AlignItems.START);
                layout.gapAll(TILE_GAP);
            });
            for (int column = 0; column < LIST_COLUMNS; column++) {
                int itemIndex = index + column;
                if (itemIndex >= items.size()) {
                    break;
                }
                row.addChild(itemTile(items.get(itemIndex)));
            }
            scrollerView.addScrollViewChild(row);
        }
        return scrollerView;
    }

    private Button itemTile(MarketService.ItemView item) {
        boolean selected = item.itemId().equals(selectedItemId);
        Button tile = new Button().noText();
        tile.layout(layout -> {
            layout.width(TILE_WIDTH);
            layout.height(TILE_HEIGHT);
            layout.paddingAll(6);
            layout.flexDirection(FlexDirection.ROW);
            layout.alignItems(AlignItems.START);
            layout.justifyContent(AlignContent.START);
            layout.gapAll(8);
        });
        tile.buttonStyle(style -> style
                .baseTexture(selected ? TILE_SELECTED : TILE_IDLE)
                .hoverTexture(selected ? TILE_SELECTED : TILE_HOVER)
                .pressedTexture(TILE_SELECTED)
        );
        tile.setOnClick(event -> {
            selectedItemId = item.itemId();
            viewMode = ViewMode.DETAIL;
            modalMode = ModalMode.NONE;
            quantity = 1;
            rebuild();
            syncViewerSubscription();
        });

        UIElement text = new UIElement().layout(layout -> {
            layout.flex(1);
            layout.minWidth(0);
            layout.flexDirection(FlexDirection.COLUMN);
            layout.alignItems(AlignItems.START);
            layout.justifyContent(AlignContent.START);
            layout.gapAll(1);
        });
        text.addChildren(
                textLine(Component.literal(trim(item.displayName(), TILE_WIDTH - 30)), UIScreenTheme.MarketShop.TEXT_PRIMARY),
                spurValueLine(item.currentPriceSpur(), UIScreenTheme.MarketShop.TEXT_PRIMARY),
                textLine(dayChangeInline(item), dayChangeColor(item.dayChangePercent()))
        );

        tile.addChildren(iconBox(item.itemId(), 16), text);
        return tile;
    }

    private UIElement balancePanel() {
        UIElement panel = panel(OUTER_PANEL);
        panel.layout(layout -> {
            layout.width(230);
            layout.height(20);
            layout.flexDirection(FlexDirection.ROW);
            layout.alignItems(AlignItems.CENTER);
            layout.justifyContent(AlignContent.END);
            layout.paddingHorizontal(10);
            layout.gapAll(4);
        });
        panel.addChildren(
                iconTextureBox(spurStack(), 12),
                inlineText(Component.literal(Integer.toString(data.balanceSpur())), UIScreenTheme.MarketShop.TEXT_POSITIVE)
        );
        return panel;
    }

    private Button tradeActionButton(MarketService.ItemView selected, ModalMode mode) {
        Component text = Component.translatable(mode == ModalMode.BUY ? "screen.incore.market.buy" : "screen.incore.market.sell");
        Button button = classicButton(text, 82, 20);
        button.setActive(canOpenTradeModal(selected, mode));
        button.setOnClick(event -> {
            modalMode = mode;
            quantity = 1;
            clampQuantity();
            rebuild();
        });
        return button;
    }

    private static Button classicButton(Component text, float width, float height) {
        Button button = new Button().setText(text);
        button.layout(layout -> {
            layout.width(width);
            layout.height(height);
            layout.alignItems(AlignItems.CENTER);
            layout.justifyContent(AlignContent.CENTER);
        });
        button.text.getLayout().flex(1);
        button.textStyle(style -> style
                .adaptiveWidth(false)
                .textWrap(TextWrap.HIDE)
                .textColor(0xFFFFFFFF)
        );
        button.buttonStyle(style -> style
                .baseTexture(BUTTON_IDLE)
                .hoverTexture(BUTTON_HOVER)
                .pressedTexture(BUTTON_PRESSED)
        );
        return button;
    }

    private static UIElement panel(IGuiTexture texture) {
        return new UIElement().style(style -> style.backgroundTexture(texture));
    }

    private static Label textLine(Component text, int color) {
        Label label = new Label();
        label.setText(text);
        label.getLayout().widthPercent(100);
        label.textStyle(style -> style
                .adaptiveHeight(true)
                .adaptiveWidth(false)
                .textWrap(TextWrap.HIDE)
                .textAlignHorizontal(Horizontal.LEFT)
                .textColor(color)
        );
        return label;
    }

    private static Label inlineText(Component text, int color) {
        Label label = new Label();
        label.setText(text);
        label.textStyle(style -> style
                .adaptiveHeight(true)
                .adaptiveWidth(true)
                .textWrap(TextWrap.HIDE)
                .textAlignHorizontal(Horizontal.LEFT)
                .textColor(color)
        );
        return label;
    }

    private static Label centeredTextLine(Component text, int color) {
        Label label = new Label();
        label.setText(text);
        label.getLayout().widthPercent(100);
        label.textStyle(style -> style
                .adaptiveHeight(true)
                .adaptiveWidth(false)
                .textWrap(TextWrap.HIDE)
                .textAlignHorizontal(Horizontal.CENTER)
                .textColor(color)
        );
        return label;
    }

    private static Label centeredInlineText(Component text, int color) {
        Label label = new Label();
        label.setText(text);
        label.textStyle(style -> style
                .adaptiveHeight(true)
                .adaptiveWidth(true)
                .textWrap(TextWrap.HIDE)
                .textAlignHorizontal(Horizontal.CENTER)
                .textColor(color)
        );
        return label;
    }

    private static UIElement labeledSpurLine(Component label, int amount, int color) {
        UIElement row = new UIElement().layout(layout -> {
            layout.widthPercent(100);
            layout.flexDirection(FlexDirection.ROW);
            layout.alignItems(AlignItems.CENTER);
            layout.gapAll(4);
        });
        row.addChildren(
                inlineText(label, color),
                iconTextureBox(spurStack(), 12),
                inlineText(Component.literal(Integer.toString(amount)), color)
        );
        return row;
    }

    private static UIElement compactLabeledSpurLine(Component label, int amount, int color) {
        UIElement row = new UIElement().layout(layout -> {
            layout.flexDirection(FlexDirection.ROW);
            layout.alignItems(AlignItems.CENTER);
            layout.justifyContent(AlignContent.START);
            layout.gapAll(4);
        });
        row.addChildren(
                inlineText(label, color),
                iconTextureBox(spurStack(), 12),
                inlineText(Component.literal(Integer.toString(amount)), color)
        );
        return row;
    }

    private static UIElement spurValueLine(int amount, int color) {
        UIElement row = new UIElement().layout(layout -> {
            layout.flexDirection(FlexDirection.ROW);
            layout.alignItems(AlignItems.CENTER);
            layout.gapAll(4);
        });
        row.addChildren(
                iconTextureBox(spurStack(), 12),
                inlineText(Component.literal(Integer.toString(amount)), color)
        );
        return row;
    }

    private static UIElement inlineSpurValue(int amount, int color, int iconSize) {
        UIElement row = new UIElement().layout(layout -> {
            layout.flexDirection(FlexDirection.ROW);
            layout.alignItems(AlignItems.CENTER);
            layout.justifyContent(AlignContent.CENTER);
            layout.gapAll(6);
        });
        row.addChildren(
                centeredInlineText(Component.literal(Integer.toString(amount)), color),
                iconTextureBox(spurStack(), iconSize)
        );
        return row;
    }

    private static UIElement inlineItemValue(String itemId, int amount, int color, int iconSize) {
        UIElement row = new UIElement().layout(layout -> {
            layout.flexDirection(FlexDirection.ROW);
            layout.alignItems(AlignItems.CENTER);
            layout.justifyContent(AlignContent.CENTER);
            layout.gapAll(6);
        });
        row.addChildren(
                centeredInlineText(Component.literal("x" + amount), color),
                iconBox(itemId, iconSize)
        );
        return row;
    }

    private static UIElement modalStatChip(Component text) {
        UIElement chip = panel(RectTexture.of(0xFF20242C));
        chip.layout(layout -> {
            layout.paddingHorizontal(10);
            layout.paddingVertical(4);
            layout.justifyContent(AlignContent.CENTER);
            layout.alignItems(AlignItems.CENTER);
            layout.minWidth(100);
        });
        chip.addChild(centeredInlineText(text, UIScreenTheme.MarketShop.TEXT_PRIMARY));
        return chip;
    }

    private static UIElement modalChipColumn() {
        return new UIElement().layout(layout -> {
            layout.flexDirection(FlexDirection.COLUMN);
            layout.alignItems(AlignItems.CENTER);
            layout.justifyContent(AlignContent.START);
            layout.gapAll(0);
        });
    }

    private static UIElement centeredRow(UIElement child) {
        return new UIElement().layout(layout -> {
            layout.widthPercent(100);
            layout.flexDirection(FlexDirection.ROW);
            layout.alignItems(AlignItems.CENTER);
            layout.justifyContent(AlignContent.CENTER);
        }).addChild(child);
    }

    private static UIElement iconBox(String itemId, int size) {
        ItemStack stack = iconStack(itemId);
        return iconTextureBox(stack, size);
    }

    private static UIElement iconTextureBox(ItemStack stack, int size) {
        return new UIElement().layout(layout -> {
            layout.width(size);
            layout.height(size);
        }).style(style -> style.backgroundTexture(stack.isEmpty() ? IGuiTexture.EMPTY : new ItemStackTexture(stack)));
    }

    private static ItemStack iconStack(String itemId) {
        ResourceLocation id = parseItemId(itemId);
        if (id == null) {
            return ItemStack.EMPTY;
        }
        Item item = BuiltInRegistries.ITEM.get(id);
        return item == null || item == Items.AIR ? ItemStack.EMPTY : new ItemStack(item);
    }

    private static ItemStack spurStack() {
        Item item = BuiltInRegistries.ITEM.get(SPUR_ITEM_ID);
        if (item == null || item == Items.AIR) {
            return Items.GOLD_NUGGET.getDefaultInstance();
        }
        return item.getDefaultInstance();
    }

    private static ResourceLocation parseItemId(@Nullable String raw) {
        if (raw == null || raw.isBlank()) {
            return null;
        }
        return ResourceLocation.tryParse(raw);
    }

    private static MarketService.ScreenData parse(String json) {
        MarketService.ScreenData parsed = GSON.fromJson(json, MarketService.ScreenData.class);
        if (parsed == null || parsed.items() == null) {
            return emptyData();
        }
        return new MarketService.ScreenData(
                parsed.canTrade(),
                parsed.terminalPos(),
                parsed.items(),
                parsed.balanceSpur(),
                parsed.ae2Linked(),
                parsed.ae2Online()
        );
    }

    private static MarketService.ScreenData emptyData() {
        return new MarketService.ScreenData(false, null, List.of(), 0, false, false);
    }

    private List<MarketService.ItemView> orderedItems() {
        if (data.items() == null || data.items().isEmpty()) {
            return List.of();
        }
        List<MarketService.ItemView> copy = new ArrayList<>(data.items());
        copy.sort(Comparator
                .comparingInt(MarketService.ItemView::availableCount).reversed()
                .thenComparing(MarketService.ItemView::displayName, String.CASE_INSENSITIVE_ORDER));
        return copy;
    }

    private void syncSelection() {
        List<MarketService.ItemView> ordered = orderedItems();
        if (ordered.isEmpty()) {
            selectedItemId = null;
            viewMode = ViewMode.LIST;
            return;
        }
        if (selectedItemId == null || selectedItem() == null) {
            selectedItemId = ordered.getFirst().itemId();
        }
    }

    private @Nullable MarketService.ItemView selectedItem() {
        if (selectedItemId == null) {
            return null;
        }
        for (MarketService.ItemView item : orderedItems()) {
            if (selectedItemId.equals(item.itemId())) {
                return item;
            }
        }
        return null;
    }

    private void clampQuantity() {
        MarketService.ItemView selected = selectedItem();
        quantity = Math.max(1, Math.min(quantity, Math.max(1, maxQuantity(selected, modalMode))));
    }

    private int maxQuantity(@Nullable MarketService.ItemView item, ModalMode mode) {
        if (item == null) {
            return 1;
        }
        int stackUnitSize = stackUnitSize(item.itemId());
        if (mode == ModalMode.BUY) {
            int unitPrice = Math.max(1, item.currentPriceSpur());
            return Math.max(1, data.balanceSpur() / unitPrice);
        }
        if (mode == ModalMode.SELL) {
            int availableItems = data.ae2Linked() ? item.availableCount() : item.inventoryCount();
            return Math.max(1, availableItems / Math.max(1, stackUnitSize));
        }
        return 1;
    }

    private boolean canOpenTradeModal(MarketService.ItemView item, ModalMode mode) {
        return data.canTrade() && data.terminalPos() != null && maxQuantity(item, mode) > 0;
    }

    private boolean canConfirmTrade(MarketService.ItemView item) {
        if (!data.canTrade() || data.terminalPos() == null) {
            return false;
        }
        if (modalMode == ModalMode.BUY) {
            int total = (int) Math.min(Integer.MAX_VALUE, (long) item.currentPriceSpur() * quantity);
            return total <= data.balanceSpur();
        }
        int stackUnitSize = stackUnitSize(item.itemId());
        int availableItems = data.ae2Linked() ? item.availableCount() : item.inventoryCount();
        return quantity * stackUnitSize <= availableItems;
    }

    private void syncViewerSubscription() {
        MarketService.ItemView selected = selectedItem();
        Long terminalPos = data.terminalPos();
        String requestedItemId = selected == null ? null : selected.itemId();
        if (requestedItemId == null) {
            unsubscribeViewer();
            return;
        }
        if (equalsNullable(subscribedTerminalPos, terminalPos) && equalsNullable(subscribedItemId, requestedItemId)) {
            return;
        }
        ResourceLocation itemId = parseItemId(requestedItemId);
        if (itemId == null) {
            return;
        }
        MarketNetworking.subscribeMarketView(true, terminalPos, itemId);
        subscribedTerminalPos = terminalPos;
        subscribedItemId = requestedItemId;
    }

    private void unsubscribeViewer() {
        if (subscribedTerminalPos == null && subscribedItemId == null) {
            return;
        }
        MarketNetworking.subscribeMarketView(false, null, null);
        subscribedTerminalPos = null;
        subscribedItemId = null;
    }

    private static boolean equalsNullable(@Nullable Object left, @Nullable Object right) {
        return left == null ? right == null : left.equals(right);
    }

    private static Component dayChangeLabel(MarketService.ItemView item) {
        double change = item.dayChangePercent();
        String arrow = change > 0D ? "\u25B2 " : change < 0D ? "\u25BC " : "";
        return Component.translatable("screen.incore.market.day_change", arrow + String.format("%.2f%%", Math.abs(change)));
    }

    private static Component dayChangeInline(MarketService.ItemView item) {
        double change = item.dayChangePercent();
        if (change > 0D) {
            return Component.literal("\u25B2 %.2f%%".formatted(Math.abs(change)));
        }
        if (change < 0D) {
            return Component.literal("\u25BC %.2f%%".formatted(Math.abs(change)));
        }
        return Component.literal("0.00%");
    }

    private static int dayChangeColor(double change) {
        return change > 0D
                ? UIScreenTheme.MarketShop.TEXT_POSITIVE
                : change < 0D ? UIScreenTheme.MarketShop.TEXT_NEGATIVE : UIScreenTheme.MarketShop.TEXT_NEUTRAL;
    }

    private Component ownershipLabel(MarketService.ItemView item) {
        return Component.translatable(
                data.ae2Linked() ? "screen.incore.market.available" : "screen.incore.market.owned",
                data.ae2Linked() ? item.availableCount() : item.inventoryCount()
        );
    }

    private static String formatDemand(double demand) {
        return String.format("%.3f", demand);
    }

    private static int stackUnitSize(String itemId) {
        ResourceLocation id = parseItemId(itemId);
        if (id == null) {
            return 1;
        }
        Item item = BuiltInRegistries.ITEM.get(id);
        return item == null || item == Items.AIR ? 1 : Math.max(1, item.getDefaultMaxStackSize());
    }

    private static String trim(String text, int width) {
        Font font = Minecraft.getInstance().font;
        return font.plainSubstrByWidth(text, Math.max(4, width));
    }

    private static ScrollerView createScroller() {
        ScrollerView scrollerView = new ScrollerView().scrollerStyle(style -> style
                .mode(ScrollerMode.VERTICAL)
                .horizontalScrollDisplay(ScrollDisplay.NEVER)
                .verticalScrollDisplay(ScrollDisplay.ALWAYS)
                .minScrollPixel(0.0F)
                .maxScrollPixel(18.0F)
        );
        scrollerView.layout(layout -> {
            layout.flex(1);
            layout.widthPercent(100);
        });
        scrollerView.viewPort.style(style -> style.backgroundTexture(IGuiTexture.EMPTY)).layout(layout -> layout.flex(1));
        scrollerView.viewContainer.layout(layout -> {
            layout.widthPercent(100);
            layout.flexDirection(FlexDirection.COLUMN);
            layout.justifyContent(AlignContent.START);
            layout.alignItems(AlignItems.START);
            layout.gapAll(TILE_GAP);
        });
        scrollerView.verticalContainer.layout(layout -> layout.gapColumn(6));
        scrollerView.verticalScroller.layout(layout -> layout.width(6));
        scrollerView.verticalScroller.headButton.setDisplay(false);
        scrollerView.verticalScroller.tailButton.setDisplay(false);
        scrollerView.horizontalScroller.headButton.setDisplay(false);
        scrollerView.horizontalScroller.tailButton.setDisplay(false);
        scrollerView.verticalScroller.scrollContainer.style(style -> style.backgroundTexture(SCROLL_TRACK_TEXTURE));
        scrollerView.verticalScroller.scrollBar.buttonStyle(style -> style
                .baseTexture(SCROLL_THUMB_IDLE_TEXTURE)
                .hoverTexture(SCROLL_THUMB_HOVER_TEXTURE)
                .pressedTexture(SCROLL_THUMB_HOVER_TEXTURE)
        );
        return scrollerView;
    }

    private static IGuiTexture panelTexture(int fill, int border) {
        return new BeveledRectTexture(fill, border, fill, fill, 1, 0);
    }

    private enum ModalMode {
        NONE,
        BUY,
        SELL
    }

    private enum ViewMode {
        LIST,
        DETAIL
    }

    private static final class MarketChartElement extends UIElement {
        private final List<MarketService.CandleView> candles;
        private final int sampleCount;

        private MarketChartElement(List<MarketService.CandleView> candles, int sampleCount) {
            this.candles = candles == null ? List.of() : candles;
            this.sampleCount = sampleCount;
            internalSetup();
        }

        @Override
        public void drawBackgroundAdditional(GUIContext guiContext) {
            int x = Math.round(getPositionX());
            int y = Math.round(getPositionY());
            int width = Math.round(getSizeWidth());
            int height = Math.round(getSizeHeight());
            if (width <= 2 || height <= 2) {
                return;
            }

            guiContext.graphics.fill(x, y, x + width, y + height, 0x22101010);
            List<MarketService.CandleView> visible = visibleCandles();
            if (visible.isEmpty()) {
                guiContext.graphics.drawString(
                        Minecraft.getInstance().font,
                        Component.translatable("screen.incore.market.chart.empty"),
                        x + 4,
                        y + 4,
                        UIScreenTheme.MarketShop.CHART_EMPTY_TEXT,
                        false
                );
                return;
            }

            int min = Integer.MAX_VALUE;
            int max = Integer.MIN_VALUE;
            for (MarketService.CandleView candle : visible) {
                min = Math.min(min, candle.low());
                max = Math.max(max, candle.high());
            }
            if (min == Integer.MAX_VALUE || max == Integer.MIN_VALUE) {
                return;
            }
            if (max <= min) {
                max = min + 1;
            }

            int chartLeft = x + 6;
            int chartRight = x + width - 6;
            int chartTop = y + 8;
            int chartBottom = y + height - 12;
            int chartHeight = Math.max(1, chartBottom - chartTop);
            int step = Math.max(1, (chartRight - chartLeft) / Math.max(1, visible.size() - 1));

            for (int guide = 0; guide < 3; guide++) {
                int guideY = chartTop + Math.round((chartHeight * guide) / 2.0F);
                guiContext.graphics.fill(chartLeft, guideY, chartRight, guideY + 1, 0x33424D5F);
            }

            int previousX = chartLeft;
            int previousCloseY = valueToY(visible.getFirst().close(), min, max, chartTop, chartHeight);
            for (int i = 0; i < visible.size(); i++) {
                MarketService.CandleView candle = visible.get(i);
                int cx = chartLeft + i * step;
                int closeY = valueToY(candle.close(), min, max, chartTop, chartHeight);
                if (i > 0) {
                    int startX = Math.min(previousX, cx);
                    int endX = Math.max(previousX, cx);
                    guiContext.graphics.fill(startX, previousCloseY, endX + 1, previousCloseY + 1, UIScreenTheme.MarketShop.CHART_LINE);
                    int verticalTop = Math.min(previousCloseY, closeY);
                    int verticalBottom = Math.max(previousCloseY, closeY);
                    guiContext.graphics.fill(cx, verticalTop, cx + 1, verticalBottom + 1, UIScreenTheme.MarketShop.CHART_LINE);
                }
                guiContext.graphics.fill(Math.max(chartLeft, cx - 1), closeY, Math.min(chartRight, cx + 2), closeY + 1, UIScreenTheme.MarketShop.TEXT_ACCENT);
                previousX = cx;
                previousCloseY = closeY;
            }

            Font font = Minecraft.getInstance().font;
            guiContext.graphics.drawString(font, Integer.toString(max), chartRight - font.width(Integer.toString(max)), y + 1, UIScreenTheme.MarketShop.CHART_MAX_TEXT, false);
            guiContext.graphics.drawString(font, Integer.toString(min), chartRight - font.width(Integer.toString(min)), chartBottom - font.lineHeight + 1, UIScreenTheme.MarketShop.CHART_MIN_TEXT, false);
        }

        private List<MarketService.CandleView> visibleCandles() {
            if (candles.isEmpty()) {
                return List.of();
            }
            int from = Math.max(0, candles.size() - Math.max(1, sampleCount));
            return candles.subList(from, candles.size());
        }

        private static int valueToY(int value, int min, int max, int top, int height) {
            float ratio = (value - min) / (float) (max - min);
            return top + Math.round((1.0F - ratio) * height);
        }
    }
}
