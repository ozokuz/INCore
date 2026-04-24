package ozokuz.incore.integration.ldlib.ui.roguelike;

import com.google.gson.Gson;
import com.lowdragmc.lowdraglib2.gui.factory.PlayerUIMenuType;
import com.lowdragmc.lowdraglib2.gui.sync.bindings.impl.DataBindingBuilder;
import com.lowdragmc.lowdraglib2.gui.ui.ModularUI;
import com.lowdragmc.lowdraglib2.gui.ui.UIElement;
import com.lowdragmc.lowdraglib2.gui.ui.elements.Button;
import dev.vfyjxf.taffy.style.AlignContent;
import dev.vfyjxf.taffy.style.AlignItems;
import dev.vfyjxf.taffy.style.FlexDirection;
import java.util.List;
import net.minecraft.core.BlockPos;
import net.minecraft.network.chat.Component;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.world.entity.player.Player;
import ozokuz.incore.features.roguelike.content.DungeonAltarAutomatorBlockEntity;
import ozokuz.incore.features.roguelike.content.MeCrystalAutomationTerminalPart;
import ozokuz.incore.integration.ldlib.ui.INCoreLdLibUiScaffold;
import ozokuz.incore.integration.ldlib.ui.INCorePlayerUiNavigator;
import ozokuz.incore.integration.ldlib.ui.INCoreUiRouteContext;
import ozokuz.incore.integration.ldlib.ui.MeCrystalAutomationTerminalRouteContext;

public final class MeCrystalAutomationTerminalUiHolder implements PlayerUIMenuType.PlayerUIHolder {
    private static final Gson GSON = new Gson();

    @Override
    public ModularUI createUI(Player player) {
        return INCoreLdLibUiScaffold.build(player, createView(player));
    }

    private static UIElement createView(Player player) {
        var window = INCoreLdLibUiScaffold.createPlainWindowShell(420, 278);
        window.window().style(style -> style.backgroundTexture(RoguelikeLdLibUiSupport.framedTexture(
                RoguelikeLdLibUiSupport.WINDOW_FILL,
                RoguelikeLdLibUiSupport.WINDOW_BORDER
        )));
        window.header().layout(layout -> {
            layout.alignItems(AlignItems.CENTER);
            layout.justifyContent(AlignContent.SPACE_BETWEEN);
        });
        window.header().addChildren(
                INCoreLdLibUiScaffold.titleLabel(Component.translatable("item.incore.me_crystal_automation_terminal")),
                closeButton(player)
        );

        UIElement summary = RoguelikeLdLibUiSupport.surfaceColumn();
        summary.layout(layout -> {
            layout.widthPercent(100);
            layout.heightAuto();
        });
        summary.addChildren(
                boundLine(player,
                        Component.translatable("screen.incore.me_crystal_automation_terminal.status"),
                        () -> resolveTerminal(player) == null
                                ? Component.translatable("screen.incore.me_crystal_automation_terminal.unavailable")
                                : MeCrystalAutomationTerminalPart.statusText(resolveTerminal(player).statusForDisplay()),
                        () -> statusColor(resolveTerminal(player))
                ),
                boundLine(player,
                        Component.translatable("screen.incore.me_crystal_automation_terminal.binding"),
                        () -> formatPos(resolveTerminal(player) == null ? null : resolveTerminal(player).boundAutomatorPos()),
                        () -> RoguelikeLdLibUiSupport.TEXT_SECONDARY
                ),
                boundLine(player,
                        Component.translatable("screen.incore.me_crystal_automation_terminal.altar"),
                        () -> formatPos(resolveTerminal(player) == null ? null : resolveTerminal(player).boundAltarPos()),
                        () -> RoguelikeLdLibUiSupport.TEXT_SECONDARY
                )
        );

        MeCrystalAutomationTerminalUiElement requests = new MeCrystalAutomationTerminalUiElement();
        requests.bind(DataBindingBuilder.stringS2C(() -> requestSnapshotJson(player)).build());

        UIElement requestPanel = RoguelikeLdLibUiSupport.surfaceColumn();
        requestPanel.layout(layout -> {
            layout.widthPercent(100);
            layout.flex(1);
            layout.minHeight(0);
        });
        requestPanel.addChildren(
                RoguelikeLdLibUiSupport.heading(Component.translatable("screen.incore.me_crystal_automation_terminal.requirements")),
                requests
        );

        UIElement actions = new UIElement().layout(layout -> {
            layout.widthPercent(100);
            layout.flexDirection(FlexDirection.ROW);
            layout.justifyContent(AlignContent.SPACE_BETWEEN);
            layout.alignItems(AlignItems.CENTER);
            layout.gapAll(8);
        });
        Button requestButton = RoguelikeLdLibUiSupport.actionButton(
                Component.translatable("screen.incore.me_crystal_automation_terminal.request"),
                190
        );
        requestButton.setOnServerClick(event -> {
            MeCrystalAutomationTerminalPart terminal = resolveTerminal(player);
            if (terminal != null) {
                terminal.requestMissingItems();
            }
        });
        Button refreshButton = RoguelikeLdLibUiSupport.actionButton(
                Component.translatable("screen.incore.me_crystal_automation_terminal.refresh"),
                110
        );
        refreshButton.setOnServerClick(event -> {
            MeCrystalAutomationTerminalPart terminal = resolveTerminal(player);
            if (terminal != null) {
                terminal.refreshSnapshot();
            }
        });
        actions.addChildren(requestButton, INCoreLdLibUiScaffold.spacer(), refreshButton);

        window.body().layout(layout -> {
            layout.widthPercent(100);
            layout.flex(1);
            layout.minHeight(0);
            layout.flexDirection(FlexDirection.COLUMN);
            layout.gapAll(8);
        });
        window.body().addChildren(summary, requestPanel, actions);
        return RoguelikeLdLibUiSupport.backdrop(window.root());
    }

    private static UIElement boundLine(Player player, Component title, java.util.function.Supplier<Component> valueSupplier, java.util.function.IntSupplier colorSupplier) {
        UIElement row = new UIElement().layout(layout -> {
            layout.widthPercent(100);
            layout.flexDirection(FlexDirection.ROW);
            layout.alignItems(AlignItems.CENTER);
            layout.gapAll(8);
        });
        var titleLabel = RoguelikeLdLibUiSupport.valueLabel(title, RoguelikeLdLibUiSupport.TEXT_SECONDARY);
        titleLabel.layout(layout -> layout.width(68));
        var valueLabel = RoguelikeLdLibUiSupport.valueLabel(Component.empty(), RoguelikeLdLibUiSupport.TEXT_PRIMARY);
        valueLabel.bind(DataBindingBuilder.componentS2C(valueSupplier::get).build());
        valueLabel.textStyle(style -> style.textColor(colorSupplier.getAsInt()));
        row.addChildren(titleLabel, valueLabel);
        return row;
    }

    private static Button closeButton(Player player) {
        Button button = RoguelikeLdLibUiSupport.actionButton(Component.translatable("gui.done"), 74);
        button.setOnServerClick(event -> {
            if (player instanceof ServerPlayer serverPlayer) {
                serverPlayer.closeContainer();
            }
        });
        return button;
    }

    private static int statusColor(MeCrystalAutomationTerminalPart terminal) {
        if (terminal == null) {
            return RoguelikeLdLibUiSupport.TEXT_DANGER;
        }
        return switch (terminal.statusForDisplay()) {
            case MeCrystalAutomationTerminalPart.STATUS_READY, MeCrystalAutomationTerminalPart.STATUS_REQUESTING -> RoguelikeLdLibUiSupport.TEXT_ACCENT;
            default -> RoguelikeLdLibUiSupport.TEXT_DANGER;
        };
    }

    private static Component formatPos(BlockPos pos) {
        return pos == null
                ? Component.translatable("screen.incore.me_crystal_automation_terminal.binding.none")
                : Component.literal(pos.getX() + ", " + pos.getY() + ", " + pos.getZ());
    }

    private static String requestSnapshotJson(Player player) {
        MeCrystalAutomationTerminalPart terminal = resolveTerminal(player);
        if (terminal == null) {
            return GSON.toJson(new MeCrystalAutomationTerminalUiElement.Snapshot(List.of()));
        }
        List<MeCrystalAutomationTerminalUiElement.RequestRow> rows = terminal.requestViews().stream()
                .map(MeCrystalAutomationTerminalUiHolder::toRow)
                .toList();
        return GSON.toJson(new MeCrystalAutomationTerminalUiElement.Snapshot(rows));
    }

    private static MeCrystalAutomationTerminalUiElement.RequestRow toRow(DungeonAltarAutomatorBlockEntity.RequestView request) {
        int missing = Math.max(0, request.required() - request.submitted() - request.buffered());
        return new MeCrystalAutomationTerminalUiElement.RequestRow(
                request.itemId().toString(),
                requestItemName(request.itemId()),
                request.submitted(),
                request.required(),
                request.buffered(),
                request.meAvailable(),
                request.craftable(),
                request.requesting(),
                missing
        );
    }

    private static String requestItemName(net.minecraft.resources.ResourceLocation itemId) {
        var item = net.minecraft.core.registries.BuiltInRegistries.ITEM.get(itemId);
        return item == net.minecraft.world.item.Items.AIR ? itemId.toString() : item.getDescription().getString();
    }

    private static MeCrystalAutomationTerminalPart resolveTerminal(Player player) {
        if (!(player instanceof ServerPlayer serverPlayer)) {
            return null;
        }
        INCoreUiRouteContext context = INCorePlayerUiNavigator.current(serverPlayer)
                .map(entry -> entry.context())
                .orElse(INCoreUiRouteContext.Empty.INSTANCE);
        if (!(context instanceof MeCrystalAutomationTerminalRouteContext terminalContext)) {
            return null;
        }
        return MeCrystalAutomationTerminalPart.resolve(serverPlayer.level(), terminalContext.hostPos(), terminalContext.side());
    }
}
