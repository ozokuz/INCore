package ozokuz.incore.features.research.station;

import com.lowdragmc.lowdraglib2.gui.factory.BlockUIMenuType;
import com.lowdragmc.lowdraglib2.gui.ui.ModularUI;
import com.lowdragmc.lowdraglib2.gui.ui.UIElement;
import com.lowdragmc.lowdraglib2.gui.ui.elements.ItemSlot;
import com.lowdragmc.lowdraglib2.gui.ui.elements.inventory.InventorySlots;
import com.mojang.serialization.MapCodec;
import java.util.List;
import ozokuz.incore.features.machines.multiblock.AbstractMachinePartBlock;
import ozokuz.incore.integration.ldlib.ui.INCoreLdLibUiScaffold;
import ozokuz.incore.integration.ldlib.ui.research.ResearchBlockUiWidgets;
import ozokuz.incore.integration.ldlib.ui.research.ResearchDriveBlockUiHolder;
import net.minecraft.core.BlockPos;
import net.minecraft.network.chat.Component;
import net.minecraft.resources.ResourceLocation;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.world.InteractionHand;
import net.minecraft.world.InteractionResult;
import net.minecraft.world.ItemInteractionResult;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.level.Level;
import net.minecraft.world.level.block.entity.BlockEntity;
import net.minecraft.world.level.block.state.BlockState;
import net.minecraft.world.phys.BlockHitResult;
import org.jetbrains.annotations.NotNull;
import org.jetbrains.annotations.Nullable;

public class ResearchDriveBlock extends AbstractMachinePartBlock implements BlockUIMenuType.BlockUI {
    public static final MapCodec<ResearchDriveBlock> CODEC = simpleCodec(ResearchDriveBlock::new);

    public ResearchDriveBlock() {
        this(Properties.of());
    }

    public ResearchDriveBlock(Properties properties) {
        super(properties);
    }

    @Override
    protected @NotNull MapCodec<? extends AbstractMachinePartBlock> codec() {
        return CODEC;
    }

    @Override
    public @Nullable BlockEntity newBlockEntity(@NotNull BlockPos pos, @NotNull BlockState state) {
        return new ResearchDriveBlockEntity(pos, state);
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
        return new ResearchDriveBlockUiHolder(this, player, pos, blockState);
    }

    @Override
    public ModularUI createUI(BlockUIMenuType.BlockUIHolder genericHolder) {
        ResearchDriveBlockUiHolder holder = (ResearchDriveBlockUiHolder) genericHolder;
        ResearchDriveBlockEntity drive = holder.blockEntity();

        UIElement root = new UIElement().layout(layout -> {
            layout.widthPercent(100);
            layout.heightPercent(100);
            layout.justifyContent(dev.vfyjxf.taffy.style.AlignContent.CENTER);
            layout.alignItems(dev.vfyjxf.taffy.style.AlignItems.CENTER);
        });

        UIElement window = ResearchBlockUiWidgets.window();
        window.addChildren(
                ResearchBlockUiWidgets.title(Component.translatable("block.incore.research_drive")),
                createDriveBody(holder, drive)
        );
        root.addChild(window);
        return INCoreLdLibUiScaffold.build(holder.player, root);
    }

    private static UIElement createDriveBody(ResearchDriveBlockUiHolder holder, ResearchDriveBlockEntity drive) {
        UIElement body = new UIElement().layout(layout -> {
            layout.widthPercent(100);
            layout.flexDirection(dev.vfyjxf.taffy.style.FlexDirection.COLUMN);
            layout.gapAll(8);
        });

        UIElement slotRow = new UIElement().layout(layout -> {
            layout.widthPercent(100);
            layout.flexDirection(dev.vfyjxf.taffy.style.FlexDirection.ROW);
            layout.alignItems(dev.vfyjxf.taffy.style.AlignItems.CENTER);
            layout.gapAll(8);
        });
        ItemSlot diskSlot = ResearchBlockUiWidgets.machineSlot();
        if (drive != null) {
            diskSlot.bind(drive.rawItemHandler(), 0);
        }
        slotRow.addChildren(
                ResearchBlockUiWidgets.line(Component.translatable("screen.incore.research_drive.disk")),
                diskSlot
        );
        body.addChild(slotRow);

        if (drive == null || drive.mountedDisk().isEmpty()) {
            body.addChild(ResearchBlockUiWidgets.line(Component.translatable("screen.incore.common.missing"), ResearchBlockUiWidgets.TEXT_MUTED));
        } else {
            List<ResearchDiskData.Snapshot> snapshots = ResearchDiskData.readSnapshots(drive.mountedDisk());
            int corrupted = snapshots.stream().mapToInt(snapshot -> snapshot.corruptedSegments().size()).sum();
            body.addChildren(
                    ResearchBlockUiWidgets.line(Component.literal("Snapshots: " + snapshots.size())),
                    ResearchBlockUiWidgets.line(Component.literal("Corrupted segments: " + corrupted), corrupted > 0 ? ResearchBlockUiWidgets.TEXT_WARN : ResearchBlockUiWidgets.TEXT_OK)
            );
            for (ResearchDiskData.Snapshot snapshot : snapshots) {
                for (int segment : snapshot.corruptedSegments()) {
                    ResourceLocation nodeId = snapshot.nodeId();
                    int segmentIndex = segment;
                    var repairButton = ResearchBlockUiWidgets.button(Component.literal("Repair " + nodeId + " [" + segment + "]"));
                    repairButton.setOnServerClick(event -> {
                        if (holder.player instanceof ServerPlayer serverPlayer) {
                            if (drive != null) {
                                ResearchStationRuntime.clearDiskCorruptedSegment(drive, nodeId, segmentIndex);
                            }
                            serverPlayer.closeContainer();
                            BlockUIMenuType.openUI(serverPlayer, holder.pos);
                        }
                    });
                    body.addChild(repairButton);
                }
            }
        }

        InventorySlots inventorySlots = ResearchBlockUiWidgets.playerInventory();
        body.addChild(inventorySlots);
        return body;
    }
}
