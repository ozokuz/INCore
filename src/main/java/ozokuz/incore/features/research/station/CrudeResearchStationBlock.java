package ozokuz.incore.features.research.station;

import com.lowdragmc.lowdraglib2.gui.factory.BlockUIMenuType;
import com.lowdragmc.lowdraglib2.gui.ui.ModularUI;
import com.lowdragmc.lowdraglib2.gui.ui.UIElement;
import com.lowdragmc.lowdraglib2.gui.ui.elements.ItemSlot;
import com.lowdragmc.lowdraglib2.gui.ui.elements.inventory.InventorySlots;
import com.mojang.serialization.MapCodec;
import ozokuz.incore.Registration;
import ozokuz.incore.features.research.team.ResearchTeamResolver;
import net.minecraft.core.BlockPos;
import net.minecraft.network.chat.Component;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.world.InteractionHand;
import net.minecraft.world.InteractionResult;
import net.minecraft.world.ItemInteractionResult;
import net.minecraft.world.entity.LivingEntity;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.inventory.Slot;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.level.Level;
import net.minecraft.world.level.block.BaseEntityBlock;
import net.minecraft.world.level.block.RenderShape;
import net.minecraft.world.level.block.SoundType;
import net.minecraft.world.level.block.entity.BlockEntity;
import net.minecraft.world.level.block.entity.BlockEntityTicker;
import net.minecraft.world.level.block.entity.BlockEntityType;
import net.minecraft.world.level.block.state.BlockState;
import net.minecraft.world.level.material.MapColor;
import net.minecraft.world.phys.BlockHitResult;
import org.jetbrains.annotations.NotNull;
import org.jetbrains.annotations.Nullable;
import ozokuz.incore.integration.ldlib.ui.INCoreLdLibUiScaffold;
import ozokuz.incore.integration.ldlib.ui.research.CrudeResearchStationBlockUiHolder;
import ozokuz.incore.integration.ldlib.ui.research.ResearchBlockUiWidgets;

public class CrudeResearchStationBlock extends BaseEntityBlock implements BlockUIMenuType.BlockUI {
    public static final MapCodec<CrudeResearchStationBlock> CODEC = simpleCodec(CrudeResearchStationBlock::new);

    public CrudeResearchStationBlock() {
        this(Properties.of().mapColor(MapColor.METAL).strength(3.0F).sound(SoundType.METAL));
    }

    public CrudeResearchStationBlock(Properties properties) {
        super(properties);
    }

    @Override
    protected @NotNull MapCodec<? extends BaseEntityBlock> codec() {
        return CODEC;
    }

    @Override
    public @NotNull RenderShape getRenderShape(@NotNull BlockState state) {
        return RenderShape.MODEL;
    }

    @Override
    public @Nullable BlockEntity newBlockEntity(@NotNull BlockPos pos, @NotNull BlockState state) {
        return new CrudeResearchStationBlockEntity(pos, state);
    }

    @Override
    public void setPlacedBy(Level level, @NotNull BlockPos pos, @NotNull BlockState state, @Nullable LivingEntity placer, @NotNull ItemStack stack) {
        super.setPlacedBy(level, pos, state, placer, stack);
        if (level.isClientSide || !(placer instanceof ServerPlayer serverPlayer)) {
            return;
        }

        BlockEntity blockEntity = level.getBlockEntity(pos);
        if (!(blockEntity instanceof CrudeResearchStationBlockEntity station)) {
            return;
        }

        String teamId = ResearchTeamResolver.resolveTeamId(serverPlayer);
        station.setTeamId(teamId);
    }

    @Override
    protected @NotNull InteractionResult useWithoutItem(
            @NotNull BlockState state,
            @NotNull Level level,
            @NotNull BlockPos pos,
            @NotNull Player player,
            @NotNull BlockHitResult hitResult
    ) {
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
        return new CrudeResearchStationBlockUiHolder(this, player, pos, blockState);
    }

    @Override
    public ModularUI createUI(BlockUIMenuType.BlockUIHolder genericHolder) {
        CrudeResearchStationBlockUiHolder holder = (CrudeResearchStationBlockUiHolder) genericHolder;
        CrudeResearchStationBlockEntity station = holder.blockEntity();

        UIElement root = new UIElement().layout(layout -> {
            layout.widthPercent(100);
            layout.heightPercent(100);
            layout.justifyContent(dev.vfyjxf.taffy.style.AlignContent.CENTER);
            layout.alignItems(dev.vfyjxf.taffy.style.AlignItems.CENTER);
        });

        UIElement window = ResearchBlockUiWidgets.window();
        window.addChildren(
                ResearchBlockUiWidgets.title(Component.translatable("block.incore.crude_research_station")),
                createBody(station)
        );
        root.addChild(window);
        return INCoreLdLibUiScaffold.build(holder.player, root);
    }

    private static UIElement createBody(@Nullable CrudeResearchStationBlockEntity station) {
        UIElement body = new UIElement().layout(layout -> {
            layout.widthPercent(100);
            layout.flexDirection(dev.vfyjxf.taffy.style.FlexDirection.COLUMN);
            layout.gapAll(8);
        });

        UIElement slotsRow = new UIElement().layout(layout -> {
            layout.widthPercent(100);
            layout.flexDirection(dev.vfyjxf.taffy.style.FlexDirection.ROW);
            layout.gapAll(8);
        });
        slotsRow.addChildren(
                boundSlot(station, CrudeResearchStationBlockEntity.FUEL_SLOT, "Fuel"),
                boundSlot(station, CrudeResearchStationBlockEntity.LOGIC_SLOT, "Logic"),
                boundSlot(station, CrudeResearchStationBlockEntity.DRIVE_SLOT, "Drive")
        );
        body.addChild(slotsRow);

        body.addChildren(
                ResearchBlockUiWidgets.line(Component.literal("RP: " + (station == null ? 0 : station.researchPowerBuffer())), ResearchBlockUiWidgets.TEXT_OK),
                ResearchBlockUiWidgets.line(Component.literal("Team: " + (station != null && !station.teamId().isBlank() ? "Linked" : "Missing")), station != null && !station.teamId().isBlank() ? ResearchBlockUiWidgets.TEXT_OK : ResearchBlockUiWidgets.TEXT_WARN),
                ResearchBlockUiWidgets.line(Component.literal("Burn: " + (station == null ? 0 : station.data.get(1)) + "/" + (station == null ? 0 : station.data.get(2)))),
                ResearchBlockUiWidgets.line(Component.literal("Run: " + (station == null ? 0 : station.data.get(4)) + "/" + (station == null ? 1 : station.data.get(5)))),
                ResearchBlockUiWidgets.line(Component.literal("Queue status: " + (station == null ? -1 : station.data.get(8))))
        );

        InventorySlots inventorySlots = ResearchBlockUiWidgets.playerInventory();
        body.addChild(inventorySlots);
        return body;
    }

    private static UIElement boundSlot(@Nullable CrudeResearchStationBlockEntity station, int slotIndex, String label) {
        UIElement column = new UIElement().layout(layout -> {
            layout.flex(1);
            layout.flexDirection(dev.vfyjxf.taffy.style.FlexDirection.COLUMN);
            layout.alignItems(dev.vfyjxf.taffy.style.AlignItems.CENTER);
            layout.gapAll(4);
        });
        ItemSlot slot = ResearchBlockUiWidgets.machineSlot();
        if (station != null) {
            slot.bind(new Slot(station, slotIndex, 0, 0));
        }
        column.addChildren(
                ResearchBlockUiWidgets.line(Component.literal(label)),
                slot
        );
        return column;
    }

    @Override
    protected void onRemove(
            @NotNull BlockState state,
            Level level,
            @NotNull BlockPos pos,
            @NotNull BlockState newState,
            boolean movedByPiston
    ) {
        if (!state.is(newState.getBlock())) {
            BlockEntity blockEntity = level.getBlockEntity(pos);
            if (blockEntity instanceof CrudeResearchStationBlockEntity station) {
                for (int slot = 0; slot < station.getContainerSize(); slot++) {
                    ItemStack stack = station.getItem(slot);
                    if (!stack.isEmpty()) {
                        popResource(level, pos, stack.copy());
                    }
                }
            }
        }
        super.onRemove(state, level, pos, newState, movedByPiston);
    }

    @Override
    public @Nullable <T extends BlockEntity> BlockEntityTicker<T> getTicker(
            Level level,
            @NotNull BlockState state,
            @NotNull BlockEntityType<T> type
    ) {
        return createTickerHelper(type, Registration.CRUDE_RESEARCH_STATION_BE.get(), CrudeResearchStationBlockEntity::tick);
    }
}
