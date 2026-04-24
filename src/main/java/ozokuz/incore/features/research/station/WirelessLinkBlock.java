package ozokuz.incore.features.research.station;

import com.lowdragmc.lowdraglib2.gui.factory.BlockUIMenuType;
import com.lowdragmc.lowdraglib2.gui.sync.bindings.impl.DataBindingBuilder;
import com.lowdragmc.lowdraglib2.gui.ui.ModularUI;
import com.lowdragmc.lowdraglib2.gui.ui.UIElement;
import com.lowdragmc.lowdraglib2.gui.ui.elements.ItemSlot;
import com.lowdragmc.lowdraglib2.gui.ui.elements.Label;
import com.lowdragmc.lowdraglib2.gui.ui.elements.inventory.InventorySlots;
import com.mojang.serialization.MapCodec;
import ozokuz.incore.Registration;
import ozokuz.incore.features.machines.multiblock.AbstractMachinePartBlock;
import net.minecraft.core.BlockPos;
import net.minecraft.network.chat.Component;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.world.InteractionHand;
import net.minecraft.world.InteractionResult;
import net.minecraft.world.ItemInteractionResult;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.level.Level;
import net.minecraft.world.level.block.entity.BlockEntity;
import net.minecraft.world.level.block.entity.BlockEntityTicker;
import net.minecraft.world.level.block.entity.BlockEntityType;
import net.minecraft.world.level.block.state.BlockState;
import net.minecraft.world.phys.BlockHitResult;
import org.jetbrains.annotations.NotNull;
import org.jetbrains.annotations.Nullable;
import ozokuz.incore.integration.ldlib.ui.INCoreLdLibUiScaffold;
import ozokuz.incore.integration.ldlib.ui.research.ResearchBlockUiWidgets;
import ozokuz.incore.integration.ldlib.ui.research.WirelessLinkBlockUiHolder;

public class WirelessLinkBlock extends AbstractMachinePartBlock implements BlockUIMenuType.BlockUI {
    public static final MapCodec<WirelessLinkBlock> CODEC = simpleCodec(WirelessLinkBlock::new);

    public WirelessLinkBlock() {
        this(Properties.of());
    }

    public WirelessLinkBlock(Properties properties) {
        super(properties);
    }

    @Override
    protected @NotNull MapCodec<? extends AbstractMachinePartBlock> codec() {
        return CODEC;
    }

    @Override
    public @Nullable BlockEntity newBlockEntity(@NotNull BlockPos pos, @NotNull BlockState state) {
        return new WirelessLinkBlockEntity(pos, state);
    }

    @Override
    protected @NotNull InteractionResult useWithoutItem(@NotNull BlockState state, Level level, @NotNull BlockPos pos, @NotNull Player player, @NotNull BlockHitResult hitResult) {
        if (level.isClientSide) {
            return InteractionResult.SUCCESS;
        }
        if (player instanceof ServerPlayer serverPlayer) {
            BlockUIMenuType.openUI(serverPlayer, pos);
        }
        return InteractionResult.CONSUME;
    }

    @Override
    protected @NotNull ItemInteractionResult useItemOn(
            @NotNull ItemStack stack,
            @NotNull BlockState state,
            @NotNull Level level,
            @NotNull BlockPos pos,
            @NotNull Player player,
            @NotNull InteractionHand hand,
            @NotNull BlockHitResult hitResult
    ) {
        if (level.isClientSide) {
            return ItemInteractionResult.SUCCESS;
        }
        if (player instanceof ServerPlayer serverPlayer) {
            BlockUIMenuType.openUI(serverPlayer, pos);
        }
        return ItemInteractionResult.CONSUME;
    }

    @Override
    public BlockUIMenuType.BlockUIHolder createUIHolder(Player player, BlockPos pos, BlockState blockState) {
        return new WirelessLinkBlockUiHolder(this, player, pos, blockState);
    }

    @Override
    public ModularUI createUI(BlockUIMenuType.BlockUIHolder genericHolder) {
        WirelessLinkBlockUiHolder holder = (WirelessLinkBlockUiHolder) genericHolder;
        WirelessLinkBlockEntity link = holder.blockEntity();

        UIElement root = new UIElement().layout(layout -> {
            layout.widthPercent(100);
            layout.heightPercent(100);
            layout.justifyContent(dev.vfyjxf.taffy.style.AlignContent.CENTER);
            layout.alignItems(dev.vfyjxf.taffy.style.AlignItems.CENTER);
        });
        UIElement window = ResearchBlockUiWidgets.window();
        window.addChildren(
                ResearchBlockUiWidgets.title(Component.translatable("block.incore.wireless_link")),
                createBody(holder, link)
        );
        root.addChild(window);
        return INCoreLdLibUiScaffold.build(holder.player, root);
    }

    private static UIElement createBody(WirelessLinkBlockUiHolder holder, WirelessLinkBlockEntity link) {
        UIElement body = new UIElement().layout(layout -> {
            layout.widthPercent(100);
            layout.flexDirection(dev.vfyjxf.taffy.style.FlexDirection.COLUMN);
            layout.gapAll(8);
        });

        ItemSlot transmitterSlot = ResearchBlockUiWidgets.machineSlot();
        if (link != null) {
            transmitterSlot.bind(link.rawItemHandler(), 0);
        }
        body.addChild(transmitterSlot);

        Label status = ResearchBlockUiWidgets.line(Component.empty());
        status.bind(DataBindingBuilder.componentS2C(() -> Component.translatable(statusKey(link))).build());
        body.addChildren(
                status,
                ResearchBlockUiWidgets.line(Component.literal("Stored channel: " + (link != null && link.hasStoredChannel() ? "yes" : "no"))),
                ResearchBlockUiWidgets.line(Component.literal("Owner: " + (link == null ? "none" : link.ownerKind().name())))
        );

        var clearButton = ResearchBlockUiWidgets.button(Component.translatable("screen.incore.wireless_link.clear"));
        clearButton.setActive(link != null && link.ownerKind() == ozokuz.incore.features.machines.multiblock.MultiblockOwnerKind.ORCHESTRATOR && link.hasStoredChannel());
        clearButton.setOnServerClick(event -> {
            if (link != null) {
                link.clearStoredBinding();
            }
        });
        body.addChild(clearButton);

        InventorySlots inventorySlots = ResearchBlockUiWidgets.playerInventory();
        body.addChild(inventorySlots);
        return body;
    }

    private static String statusKey(@Nullable WirelessLinkBlockEntity link) {
        int bindingStatus = link == null ? 0 : link.bindingStatus();
        return switch (bindingStatus) {
            case 1 -> "screen.incore.wireless_link.status.bound";
            case 2 -> "screen.incore.wireless_link.status.invalid";
            case 3 -> "screen.incore.wireless_link.status.stored";
            default -> "screen.incore.wireless_link.status.empty";
        };
    }

    @Override
    public @Nullable <T extends BlockEntity> BlockEntityTicker<T> getTicker(Level level, @NotNull BlockState state, @NotNull BlockEntityType<T> type) {
        return createTickerHelper(type, Registration.WIRELESS_LINK_BE.get(), (lvl, pos, blockState, be) -> {});
    }
}
