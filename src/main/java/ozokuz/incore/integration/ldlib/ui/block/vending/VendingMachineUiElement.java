package ozokuz.incore.integration.ldlib.ui.block.vending;

import com.lowdragmc.lowdraglib2.gui.sync.bindings.IBindable;
import com.lowdragmc.lowdraglib2.gui.texture.RectTexture;
import com.lowdragmc.lowdraglib2.gui.ui.UIElement;
import com.lowdragmc.lowdraglib2.gui.ui.elements.Button;
import dev.vfyjxf.taffy.style.AlignContent;
import dev.vfyjxf.taffy.style.AlignItems;
import dev.vfyjxf.taffy.style.FlexDirection;
import dev.vfyjxf.taffy.style.TaffyPosition;
import java.util.List;
import net.minecraft.core.BlockPos;
import net.minecraft.network.chat.Component;
import net.minecraft.resources.ResourceLocation;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.world.entity.player.Player;
import org.jetbrains.annotations.Nullable;
import ozokuz.incore.client.ui.UIScreenTheme;
import ozokuz.incore.features.vendingmachine.VendingMachineService;

final class VendingMachineUiElement extends UIElement implements IBindable<String> {
    private final BlockPos pos;
    private final VendingMachineUiState state = new VendingMachineUiState();
    private String currentJson = "";
    private VendingMachineService.VendingMachineScreenData data = VendingMachineUiSupport.emptyData();

    VendingMachineUiElement(BlockPos pos) {
        this.pos = pos;
        layout(layout -> {
            layout.widthPercent(100);
            layout.heightPercent(100);
        });
        rebuild();
    }

    @Override
    public String getValue() {
        return currentJson;
    }

    @Override
    public VendingMachineUiElement setValue(@Nullable String value) {
        String nextJson = value == null ? "" : value;
        if (nextJson.equals(currentJson) && !getChildren().isEmpty()) {
            return this;
        }
        currentJson = nextJson;
        data = VendingMachineUiSupport.parse(nextJson);
        state.reconcile(data);
        rebuild();
        return this;
    }

    private void rebuild() {
        clearAllChildren();
        addChild(new UIElement()
                .layout(layout -> {
                    layout.widthPercent(100);
                    layout.heightPercent(100);
                    layout.justifyContent(AlignContent.CENTER);
                    layout.alignItems(AlignItems.CENTER);
                })
                .style(style -> style.backgroundTexture(RectTexture.of(0x70000000)))
                .addChild(createWindow()));
    }

    private UIElement createWindow() {
        UIElement root = VendingMachineUiSupport.windowSurface();
        root.layout(layout -> {
            layout.widthPercent(92);
            layout.heightPercent(92);
            layout.maxWidth(VendingMachineUiSupport.TARGET_WINDOW_WIDTH);
            layout.maxHeight(VendingMachineUiSupport.TARGET_WINDOW_HEIGHT);
            layout.minWidth(VendingMachineUiSupport.MIN_WINDOW_WIDTH);
            layout.minHeight(VendingMachineUiSupport.MIN_WINDOW_HEIGHT);
            layout.flexDirection(FlexDirection.COLUMN);
            layout.gapAll(6);
        });
        root.addChildren(createHeader(), createBody(), createFooter());
        if (state.modalOpen()) {
            root.addChild(createConversionModal());
        }
        return root;
    }

    private UIElement createHeader() {
        UIElement header = new UIElement().layout(layout -> {
            layout.widthPercent(100);
            layout.flexDirection(FlexDirection.COLUMN);
            layout.gapAll(4);
        });
        header.addChildren(createTitleBand(), createStatusBand());
        return header;
    }

    private UIElement createTitleBand() {
        UIElement band = new UIElement().layout(layout -> {
            layout.widthPercent(100);
            layout.justifyContent(AlignContent.CENTER);
            layout.alignItems(AlignItems.CENTER);
            layout.paddingTop(2);
        });
        band.addChild(VendingMachineUiSupport.label(Component.translatable("screen.incore.vending_machine.title"), UIScreenTheme.VendingMachine.TITLE_TEXT));
        return band;
    }

    private UIElement createStatusBand() {
        UIElement band = VendingMachineUiSupport.headerBand();
        band.layout(layout -> {
            layout.widthPercent(100);
            layout.alignItems(AlignItems.CENTER);
        });
        band.addChildren(createHeaderLeft(), createHeaderCenter(), createHeaderRight());
        return band;
    }

    private UIElement createHeaderLeft() {
        UIElement panel = VendingMachineUiSupport.compactBalancePanel();
        for (VendingMachineService.BalanceEntryView balance : data.balances()) {
            panel.addChild(new UIElement().layout(layout -> {
                layout.flexDirection(FlexDirection.ROW);
                layout.alignItems(AlignItems.CENTER);
                layout.gapAll(4);
            }).addChildren(
                    VendingMachineUiSupport.itemIconFromId(balance.iconItemId(), 16),
                    VendingMachineUiSupport.label(Component.literal("x" + Math.max(0, balance.amount())), UIScreenTheme.VendingMachine.STOCK_OK_TEXT)
            ));
        }
        return panel;
    }

    private UIElement createHeaderCenter() {
        UIElement center = new UIElement().layout(layout -> {
            layout.flex(1);
            layout.justifyContent(AlignContent.CENTER);
            layout.alignItems(AlignItems.CENTER);
        });
        center.addChild(VendingMachineUiSupport.chip(VendingMachineUiSupport.modeLabel(data), VendingMachineUiSupport.modeFill(data), VendingMachineUiSupport.modeText(data)));
        return center;
    }

    private UIElement createHeaderRight() {
        UIElement panel = new UIElement().layout(layout -> {
            layout.width(56);
            layout.alignItems(AlignItems.FLEX_END);
        });
        panel.addChild(VendingMachineUiSupport.label(Component.literal(VendingMachineUiSupport.pageLabel(state, data)), UIScreenTheme.VendingMachine.PAGE_TEXT));
        return panel;
    }

    private UIElement createBody() {
        UIElement body = new UIElement().layout(layout -> {
            layout.widthPercent(100);
            layout.flex(1);
            layout.minHeight(0);
            layout.flexDirection(FlexDirection.COLUMN);
            layout.gapAll(8);
        });
        List<VendingMachineService.VendingMachineOfferView> pageOffers = VendingMachineUiSupport.offersForPage(data, state.page());
        if (pageOffers.isEmpty()) {
            body.addChild(emptyState());
            return body;
        }
        for (VendingMachineService.VendingMachineOfferView offer : pageOffers) {
            body.addChild(createOfferRow(offer));
        }
        return body;
    }

    private UIElement createOfferRow(VendingMachineService.VendingMachineOfferView offer) {
        int quantity = state.quantity(offer);
        boolean soldOut = offer.stockRemaining() <= 0;
        boolean purchasable = VendingMachineUiSupport.isPurchasable(offer, quantity);
        int fillColor = soldOut ? UIScreenTheme.VendingMachine.LIST_ROW_FILL_SOLD_OUT
                : (purchasable ? UIScreenTheme.VendingMachine.LIST_ROW_FILL_AVAILABLE : UIScreenTheme.VendingMachine.LIST_ROW_FILL_BLOCKED);
        int headerColor = soldOut ? UIScreenTheme.VendingMachine.LIST_ROW_HEADER_SOLD_OUT
                : (purchasable ? UIScreenTheme.VendingMachine.LIST_ROW_HEADER_AVAILABLE : UIScreenTheme.VendingMachine.LIST_ROW_HEADER_BLOCKED);

        UIElement row = VendingMachineUiSupport.rowSurface(fillColor, headerColor);
        row.layout(layout -> {
            layout.widthPercent(100);
            layout.minHeight(VendingMachineUiSupport.ROW_HEIGHT);
            layout.flexDirection(FlexDirection.ROW);
            layout.alignItems(AlignItems.CENTER);
            layout.gapAll(8);
        });

        UIElement info = new UIElement().layout(layout -> {
            layout.flex(1);
            layout.flexDirection(FlexDirection.ROW);
            layout.alignItems(AlignItems.CENTER);
            layout.gapAll(6);
            layout.minWidth(0);
        });
        UIElement textColumn = new UIElement().layout(layout -> {
            layout.flex(1);
            layout.flexDirection(FlexDirection.COLUMN);
            layout.minWidth(0);
            layout.gapAll(2);
        });
        textColumn.addChildren(
                VendingMachineUiSupport.label(VendingMachineUiSupport.rowTitle(offer), UIScreenTheme.VendingMachine.OFFER_NAME_TEXT),
                VendingMachineUiSupport.label(
                        offer.stockRemaining() > 0
                                ? Component.translatable("screen.incore.vending_machine.stock", offer.stockRemaining())
                                : Component.translatable("screen.incore.vending_machine.sold_out"),
                        offer.stockRemaining() > 0 ? UIScreenTheme.VendingMachine.STOCK_OK_TEXT : UIScreenTheme.VendingMachine.STOCK_EMPTY_TEXT
                )
        );
        info.addChildren(VendingMachineUiSupport.itemIconFromId(offer.previewItemId(), 16), textColumn);

        UIElement costColumn = new UIElement().layout(layout -> {
            layout.width(VendingMachineUiSupport.COST_PANEL_WIDTH);
            layout.flexDirection(FlexDirection.COLUMN);
            layout.alignItems(AlignItems.CENTER);
            layout.gapAll(2);
        });
        if (offer.discountPercent() > 0 && offer.effectiveAmountPerUnit() < offer.baseAmountPerUnit()) {
            costColumn.addChild(VendingMachineUiSupport.chip(
                    Component.translatable("screen.incore.vending_machine.discount.badge", offer.discountPercent()),
                    offer.curioOnlyDiscount() ? UIScreenTheme.VendingMachine.DISCOUNT_CHIP_FILL_CURIO : UIScreenTheme.VendingMachine.DISCOUNT_CHIP_FILL_DEFAULT,
                    offer.curioOnlyDiscount() ? UIScreenTheme.VendingMachine.DISCOUNT_CHIP_TEXT_CURIO : UIScreenTheme.VendingMachine.DISCOUNT_CHIP_TEXT_DEFAULT
            ));
        }
        costColumn.addChild(createCostPanel(offer, quantity));
        String originalCost = VendingMachineUiSupport.originalCostText(offer, quantity);
        if (!originalCost.isEmpty()) {
            costColumn.addChild(VendingMachineUiSupport.label(Component.literal(originalCost), UIScreenTheme.VendingMachine.STRIKE_TEXT));
        }

        UIElement quantityControls = new UIElement().layout(layout -> {
            layout.width(56);
            layout.flexDirection(FlexDirection.ROW);
            layout.alignItems(AlignItems.CENTER);
            layout.justifyContent(AlignContent.CENTER);
            layout.gapAll(3);
        });
        quantityControls.addChildren(
                quantityButton(Component.literal("-"), offer, -1, quantity > 1),
                VendingMachineUiSupport.label(Component.literal("x" + quantity), UIScreenTheme.VendingMachine.QUANTITY_TEXT),
                quantityButton(Component.literal("+"), offer, 1, quantity > 0 && quantity < Math.max(0, offer.stockRemaining()))
        );

        Button buy = VendingMachineUiSupport.button(
                Component.translatable("screen.incore.vending_machine.buy"),
                VendingMachineUiSupport.BUY_BUTTON_WIDTH,
                VendingMachineUiSupport.isPurchasable(offer, quantity)
        );
        buy.setOnClick(event -> onBuyClient(offer));
        buy.setOnServerClick(event -> onBuyServer(offer));

        row.addChildren(info, costColumn, quantityControls, buy);
        return row;
    }

    private UIElement createCostPanel(VendingMachineService.VendingMachineOfferView offer, int quantity) {
        UIElement panel = VendingMachineUiSupport.insetPanel(4);
        panel.layout(layout -> {
            layout.flexDirection(FlexDirection.ROW);
            layout.alignItems(AlignItems.CENTER);
            layout.justifyContent(AlignContent.CENTER);
            layout.gapAll(4);
            layout.minHeight(20);
            layout.widthPercent(100);
        });
        for (VendingMachineUiSupport.CostLine line : VendingMachineUiSupport.buildCostLines(offer, quantity)) {
            panel.addChild(new UIElement().layout(layout -> {
                layout.flexDirection(FlexDirection.ROW);
                layout.alignItems(AlignItems.CENTER);
                layout.gapAll(3);
            }).addChildren(
                    VendingMachineUiSupport.itemIcon(line.stack(), 16),
                    VendingMachineUiSupport.label(Component.literal(line.text()), line.color())
            ));
        }
        return panel;
    }

    private UIElement createFooter() {
        UIElement footer = new UIElement().layout(layout -> {
            layout.widthPercent(100);
            layout.flexDirection(FlexDirection.ROW);
            layout.justifyContent(AlignContent.SPACE_BETWEEN);
            layout.alignItems(AlignItems.CENTER);
            layout.gapAll(6);
            layout.paddingTop(2);
        });
        UIElement leftControls = new UIElement().layout(layout -> {
            layout.width(104);
            layout.flexDirection(FlexDirection.ROW);
            layout.gapAll(4);
        }).addChildren(
                navButton(Component.translatable("screen.incore.vending_machine.prev"), VendingMachineUiSupport.NAV_BUTTON_WIDTH, state.page() > 0, () -> state.previousPage()),
                navButton(Component.translatable("screen.incore.vending_machine.next"), VendingMachineUiSupport.NAV_BUTTON_WIDTH, state.page() < state.maxPages(data) - 1, () -> state.nextPage(state.maxPages(data)))
        );
        Button done = VendingMachineUiSupport.button(Component.translatable("gui.done"), VendingMachineUiSupport.DONE_BUTTON_WIDTH, true);
        done.setOnServerClick(event -> {
            ServerPlayer player = serverPlayer();
            if (player != null) {
                player.closeContainer();
            }
        });
        UIElement centerControls = new UIElement().layout(layout -> {
            layout.flex(1);
            layout.justifyContent(AlignContent.CENTER);
            layout.alignItems(AlignItems.CENTER);
        });
        centerControls.addChild(done);
        footer.addChildren(leftControls, centerControls, new UIElement().layout(layout -> layout.width(104)));
        return footer;
    }

    private UIElement createConversionModal() {
        VendingMachineService.VendingMachineOfferView offer = state.modalOffer(data);
        if (offer == null) {
            return new UIElement();
        }

        int quantity = state.quantity(offer);
        int missingPrimary = VendingMachineUiSupport.primaryShortfall(offer, quantity);
        int requiredConversion = VendingMachineUiSupport.requiredConversion(offer, quantity);

        UIElement overlay = new UIElement().layout(layout -> {
            layout.positionType(TaffyPosition.ABSOLUTE);
            layout.left(0);
            layout.right(0);
            layout.top(0);
            layout.bottom(0);
            layout.justifyContent(AlignContent.CENTER);
            layout.alignItems(AlignItems.CENTER);
            layout.paddingAll(20);
        });
        overlay.style(style -> style.backgroundTexture(RectTexture.of(0xA0000000)));

        UIElement panel = VendingMachineUiSupport.windowSurface();
        panel.layout(layout -> {
            layout.widthPercent(100);
            layout.maxWidth(420);
            layout.minHeight(170);
            layout.flexDirection(FlexDirection.COLUMN);
            layout.gapAll(6);
        });
        panel.addChildren(
                new UIElement().layout(layout -> {
                    layout.widthPercent(100);
                    layout.justifyContent(AlignContent.CENTER);
                }).addChild(VendingMachineUiSupport.label(Component.translatable("screen.incore.vending_machine.conversion.title"), UIScreenTheme.Confirmation.TITLE_TEXT)),
                new UIElement().layout(layout -> {
                    layout.widthPercent(100);
                    layout.justifyContent(AlignContent.CENTER);
                }).addChild(VendingMachineUiSupport.label(
                        Component.translatable("screen.incore.vending_machine.conversion.offer", offer.name() + " x" + quantity),
                        UIScreenTheme.Confirmation.BODY_MUTED_TEXT
                )),
                new UIElement().layout(layout -> {
                    layout.widthPercent(100);
                    layout.justifyContent(AlignContent.CENTER);
                }).addChild(conversionSummary(
                        VendingMachineUiSupport.safeLabel(offer.currency().conversionLabel()),
                        VendingMachineUiSupport.safeLabel(offer.currency().primaryLabel()),
                        requiredConversion,
                        missingPrimary,
                        offer.currency().conversionIconItemId(),
                        offer.currency().primaryIconItemId()
                )),
                new UIElement().layout(layout -> {
                    layout.widthPercent(100);
                    layout.flexDirection(FlexDirection.ROW);
                    layout.justifyContent(AlignContent.SPACE_AROUND);
                    layout.gapAll(8);
                }).addChildren(
                        VendingMachineUiSupport.chip(Component.translatable("screen.incore.vending_machine.conversion.owned", Math.max(0, offer.currency().availableConversion())), UIScreenTheme.Confirmation.CHIP_FILL, UIScreenTheme.Confirmation.CHIP_TEXT),
                        VendingMachineUiSupport.chip(Component.translatable("screen.incore.vending_machine.conversion.receive", missingPrimary), UIScreenTheme.Confirmation.CHIP_FILL, UIScreenTheme.Confirmation.CHIP_TEXT)
                ),
                new UIElement().layout(layout -> {
                    layout.widthPercent(100);
                    layout.justifyContent(AlignContent.CENTER);
                }).addChild(VendingMachineUiSupport.label(Component.translatable("screen.incore.vending_machine.conversion.rate", requiredConversion, missingPrimary), UIScreenTheme.Confirmation.DELTA_MUTED_TEXT)),
                new UIElement().layout(layout -> {
                    layout.flexDirection(FlexDirection.ROW);
                    layout.justifyContent(AlignContent.CENTER);
                    layout.gapAll(8);
                }).addChildren(
                        modalButton(Component.translatable("gui.cancel"), 90, state::closeModal),
                        confirmButton(offer)
                )
        );
        overlay.addChild(panel);
        return overlay;
    }

    private UIElement conversionSummary(String conversionLabel, String primaryLabel, int requiredConversion, int missingPrimary, @Nullable String conversionIcon, @Nullable String primaryIcon) {
        UIElement row = new UIElement().layout(layout -> {
            layout.flexDirection(FlexDirection.ROW);
            layout.alignItems(AlignItems.CENTER);
            layout.justifyContent(AlignContent.CENTER);
            layout.gapAll(18);
        });
        row.addChildren(
                conversionSide(conversionLabel, requiredConversion, conversionIcon),
                VendingMachineUiSupport.label(Component.literal(">>"), UIScreenTheme.Confirmation.ARROW_TEXT),
                conversionSide(primaryLabel, missingPrimary, primaryIcon)
        );
        return row;
    }

    private UIElement conversionSide(String label, int amount, @Nullable String iconId) {
        UIElement side = new UIElement().layout(layout -> {
            layout.width(128);
            layout.flexDirection(FlexDirection.COLUMN);
            layout.alignItems(AlignItems.CENTER);
            layout.gapAll(4);
        });
        side.addChildren(
                VendingMachineUiSupport.label(Component.literal(label), UIScreenTheme.Confirmation.LABEL_TEXT),
                new UIElement().layout(layout -> {
                    layout.flexDirection(FlexDirection.ROW);
                    layout.alignItems(AlignItems.CENTER);
                    layout.justifyContent(AlignContent.CENTER);
                    layout.gapAll(6);
                }).addChildren(
                        VendingMachineUiSupport.label(Component.literal(Integer.toString(amount)), UIScreenTheme.Confirmation.VALUE_TEXT),
                        VendingMachineUiSupport.itemIconFromId(iconId, 16)
                )
        );
        return side;
    }

    private UIElement emptyState() {
        UIElement stateView = VendingMachineUiSupport.surface(0x70101820, 0xFF314250, 0xFF50697C, 0xFF0E141B, 10);
        stateView.layout(layout -> {
            layout.widthPercent(100);
            layout.flex(1);
            layout.justifyContent(AlignContent.CENTER);
            layout.alignItems(AlignItems.CENTER);
        });
        stateView.addChild(VendingMachineUiSupport.label(Component.literal("No offers available."), UIScreenTheme.VendingMachine.PAGE_TEXT));
        return stateView;
    }

    private Button navButton(Component text, int width, boolean active, Runnable action) {
        Button button = VendingMachineUiSupport.miniButton(text, width, active);
        button.setOnClick(event -> {
            action.run();
            rebuild();
        });
        button.setOnServerClick(event -> {
            action.run();
            rebuild();
        });
        return button;
    }

    private Button quantityButton(Component text, VendingMachineService.VendingMachineOfferView offer, int delta, boolean active) {
        Button button = VendingMachineUiSupport.miniButton(text, VendingMachineUiSupport.QUANTITY_BUTTON_WIDTH, active);
        button.setOnClick(event -> {
            state.adjustQuantity(offer, delta);
            rebuild();
        });
        button.setOnServerClick(event -> {
            state.adjustQuantity(offer, delta);
            rebuild();
        });
        return button;
    }

    private Button modalButton(Component text, int width, Runnable action) {
        Button button = VendingMachineUiSupport.button(text, width, true);
        button.setOnClick(event -> {
            action.run();
            rebuild();
        });
        button.setOnServerClick(event -> {
            action.run();
            rebuild();
        });
        return button;
    }

    private Button confirmButton(VendingMachineService.VendingMachineOfferView offer) {
        Button button = VendingMachineUiSupport.button(Component.translatable("screen.incore.vending_machine.conversion.confirm"), 128, VendingMachineUiSupport.canAffordByConversion(offer, state.quantity(offer)));
        button.setOnClick(event -> {
            state.closeModal();
            rebuild();
        });
        button.setOnServerClick(event -> {
            ResourceLocation offerId = ResourceLocation.tryParse(offer.id());
            ServerPlayer player = serverPlayer();
            if (player != null && offerId != null) {
                VendingMachineService.purchase(player, pos, offerId, state.quantity(offer), true);
            }
            state.closeModal();
            rebuild();
        });
        return button;
    }

    private void onBuyClient(VendingMachineService.VendingMachineOfferView offer) {
        int quantity = state.quantity(offer);
        if (quantity > 0 && !VendingMachineUiSupport.canAffordByPrimary(offer, quantity) && VendingMachineUiSupport.canAffordByConversion(offer, quantity)) {
            state.openModal(offer);
            rebuild();
        }
    }

    private void onBuyServer(VendingMachineService.VendingMachineOfferView offer) {
        int quantity = state.quantity(offer);
        if (quantity <= 0) {
            return;
        }
        ResourceLocation offerId = ResourceLocation.tryParse(offer.id());
        ServerPlayer player = serverPlayer();
        if (player == null || offerId == null) {
            return;
        }
        if (VendingMachineUiSupport.canAffordByPrimary(offer, quantity)) {
            VendingMachineService.purchase(player, pos, offerId, quantity, false);
            rebuild();
            return;
        }
        if (VendingMachineUiSupport.canAffordByConversion(offer, quantity)) {
            state.openModal(offer);
            rebuild();
        }
    }

    private @Nullable ServerPlayer serverPlayer() {
        Player player = getModularUI() == null ? null : getModularUI().player;
        return player instanceof ServerPlayer serverPlayer ? serverPlayer : null;
    }
}
