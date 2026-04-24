package ozokuz.incore.features.research.station;

import com.lowdragmc.lowdraglib2.gui.factory.BlockUIMenuType;
import com.lowdragmc.lowdraglib2.gui.sync.bindings.impl.DataBindingBuilder;
import com.lowdragmc.lowdraglib2.gui.ui.ModularUI;
import com.lowdragmc.lowdraglib2.gui.ui.UIElement;
import com.lowdragmc.lowdraglib2.gui.ui.elements.Label;
import ozokuz.incore.Registration;
import ozokuz.incore.features.research.station.network.StationNetworkService;
import ozokuz.incore.features.research.team.ResearchTeamResolver;
import net.minecraft.core.BlockPos;
import net.minecraft.core.Direction;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.world.InteractionHand;
import net.minecraft.world.InteractionResult;
import net.minecraft.world.ItemInteractionResult;
import net.minecraft.world.entity.LivingEntity;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.context.BlockPlaceContext;
import net.minecraft.world.level.Level;
import net.minecraft.world.level.block.BaseEntityBlock;
import net.minecraft.world.level.block.Mirror;
import net.minecraft.world.level.block.RenderShape;
import net.minecraft.world.level.block.Rotation;
import net.minecraft.world.level.block.SoundType;
import net.minecraft.world.level.block.entity.BlockEntity;
import net.minecraft.world.level.block.entity.BlockEntityTicker;
import net.minecraft.world.level.block.entity.BlockEntityType;
import net.minecraft.world.level.block.state.BlockState;
import net.minecraft.world.level.block.state.StateDefinition;
import net.minecraft.world.level.block.state.properties.BlockStateProperties;
import net.minecraft.world.level.material.MapColor;
import net.minecraft.world.phys.BlockHitResult;
import org.jetbrains.annotations.NotNull;
import org.jetbrains.annotations.Nullable;
import ozokuz.incore.integration.ldlib.ui.INCoreLdLibUiScaffold;
import ozokuz.incore.integration.ldlib.ui.research.ResearchBlockUiWidgets;
import ozokuz.incore.integration.ldlib.ui.research.ResearchControllerBlockUiHolder;

public abstract class AbstractResearchControllerBlock extends BaseEntityBlock implements BlockUIMenuType.BlockUI {
    private final int tier;

    protected AbstractResearchControllerBlock(int tier) {
        this(tier, Properties.of().mapColor(MapColor.METAL).strength(3.5F).sound(SoundType.NETHERITE_BLOCK));
    }

    protected AbstractResearchControllerBlock(int tier, Properties properties) {
        super(properties);
        this.tier = Math.max(1, tier);
        registerDefaultState(defaultBlockState().setValue(BlockStateProperties.HORIZONTAL_FACING, Direction.NORTH));
    }

    public int tier() {
        return tier;
    }

    @Override
    public @NotNull RenderShape getRenderShape(@NotNull BlockState state) {
        return RenderShape.MODEL;
    }

    @Override
    public @Nullable BlockEntity newBlockEntity(@NotNull BlockPos pos, @NotNull BlockState state) {
        return new ResearchControllerBlockEntity(pos, state);
    }

    @Override
    public @Nullable BlockState getStateForPlacement(BlockPlaceContext context) {
        return defaultBlockState().setValue(BlockStateProperties.HORIZONTAL_FACING, context.getHorizontalDirection().getOpposite());
    }

    @Override
    protected @NotNull BlockState rotate(@NotNull BlockState state, Rotation rotation) {
        return state.setValue(BlockStateProperties.HORIZONTAL_FACING, rotation.rotate(state.getValue(BlockStateProperties.HORIZONTAL_FACING)));
    }

    @Override
    protected @NotNull BlockState mirror(@NotNull BlockState state, Mirror mirror) {
        return state.rotate(mirror.getRotation(state.getValue(BlockStateProperties.HORIZONTAL_FACING)));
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
        return new ResearchControllerBlockUiHolder(this, player, pos, blockState);
    }

    @Override
    public ModularUI createUI(BlockUIMenuType.BlockUIHolder genericHolder) {
        ResearchControllerBlockUiHolder holder = (ResearchControllerBlockUiHolder) genericHolder;
        ResearchControllerBlockEntity controller = holder.blockEntity();

        UIElement root = new UIElement().layout(layout -> {
            layout.widthPercent(100);
            layout.heightPercent(100);
            layout.justifyContent(dev.vfyjxf.taffy.style.AlignContent.CENTER);
            layout.alignItems(dev.vfyjxf.taffy.style.AlignItems.CENTER);
        });

        UIElement window = ResearchBlockUiWidgets.wideWindow();
        window.addChildren(
                ResearchBlockUiWidgets.title(net.minecraft.network.chat.Component.translatable("block.incore.research_controller")),
                statusLine(() -> net.minecraft.network.chat.Component.translatable("screen.incore.research_controller.structure"), () -> net.minecraft.network.chat.Component.translatable(controller != null && controller.isFormed() ? "screen.incore.research_controller.structure.formed" : "screen.incore.research_controller.structure.incomplete")),
                statusLine(() -> net.minecraft.network.chat.Component.translatable("screen.incore.research_controller.team"), () -> net.minecraft.network.chat.Component.literal(controller == null || controller.teamId().isBlank() ? "Missing" : "Linked")),
                statusLine(() -> net.minecraft.network.chat.Component.translatable("screen.incore.research_controller.tier"), () -> net.minecraft.network.chat.Component.literal(Integer.toString(controller == null ? 0 : controller.stationTier()))),
                statusLine(() -> net.minecraft.network.chat.Component.translatable("screen.incore.research_controller.available_power"), () -> net.minecraft.network.chat.Component.literal(Integer.toString(controller == null ? 0 : controller.availableResearchPower(Integer.MAX_VALUE)))),
                statusLine(() -> net.minecraft.network.chat.Component.translatable("screen.incore.research_controller.inputs"), () -> net.minecraft.network.chat.Component.literal(Integer.toString(controller == null ? 0 : controller.powerInputPositions().size()))),
                statusLine(() -> net.minecraft.network.chat.Component.translatable("screen.incore.research_controller.outputs"), () -> net.minecraft.network.chat.Component.literal(Integer.toString(controller == null ? 0 : controller.outputPortPositions().size()))),
                statusLine(() -> net.minecraft.network.chat.Component.translatable("screen.incore.research_controller.drive"), () -> net.minecraft.network.chat.Component.literal(controller != null && controller.researchDrivePos() != null ? "Present" : "Missing")),
                statusLine(() -> net.minecraft.network.chat.Component.translatable("screen.incore.research_controller.storage"), () -> net.minecraft.network.chat.Component.literal(controller != null && controller.materialStoragePos() != null ? "Present" : "Missing")),
                statusLine(() -> net.minecraft.network.chat.Component.translatable("screen.incore.research_controller.augmenter"), () -> net.minecraft.network.chat.Component.literal(controller != null && controller.augmenterPos() != null ? "Present" : "Missing"))
        );
        root.addChild(window);
        return INCoreLdLibUiScaffold.build(holder.player, root);
    }

    private static UIElement statusLine(java.util.function.Supplier<net.minecraft.network.chat.Component> key, java.util.function.Supplier<net.minecraft.network.chat.Component> value) {
        UIElement row = new UIElement().layout(layout -> {
            layout.widthPercent(100);
            layout.flexDirection(dev.vfyjxf.taffy.style.FlexDirection.ROW);
            layout.justifyContent(dev.vfyjxf.taffy.style.AlignContent.SPACE_BETWEEN);
            layout.gapAll(8);
        });
        Label keyLabel = ResearchBlockUiWidgets.line(key.get());
        keyLabel.getLayout().flex(1);
        Label valueLabel = ResearchBlockUiWidgets.line(value.get(), ResearchBlockUiWidgets.TEXT_PRIMARY);
        valueLabel.bind(DataBindingBuilder.componentS2C(value).build());
        row.addChildren(keyLabel, valueLabel);
        return row;
    }

    @Override
    public void setPlacedBy(Level level, @NotNull BlockPos pos, @NotNull BlockState state, @Nullable LivingEntity placer, @NotNull ItemStack stack) {
        super.setPlacedBy(level, pos, state, placer, stack);
        if (level.isClientSide || !(placer instanceof ServerPlayer serverPlayer)) {
            return;
        }

        BlockEntity blockEntity = level.getBlockEntity(pos);
        if (blockEntity instanceof ResearchControllerBlockEntity controller) {
            controller.setTeamId(ResearchTeamResolver.resolveTeamId(serverPlayer));
            controller.revalidateStructure();
            StationNetworkService.onTopologyChanged(level);
        }
    }

    @Override
    protected void onPlace(@NotNull BlockState state, Level level, @NotNull BlockPos pos, @NotNull BlockState oldState, boolean movedByPiston) {
        super.onPlace(state, level, pos, oldState, movedByPiston);
        if (!level.isClientSide && !state.is(oldState.getBlock())) {
            ResearchStationMultiblockOrchestrator.onBlockChanged(level, pos);
            StationNetworkService.onTopologyChanged(level);
        }
    }

    @Override
    protected void onRemove(@NotNull BlockState state, Level level, @NotNull BlockPos pos, @NotNull BlockState newState, boolean movedByPiston) {
        if (!level.isClientSide && !state.is(newState.getBlock())) {
            ResearchStationMultiblockOrchestrator.onBlockChanged(level, pos);
            StationNetworkService.onTopologyChanged(level);
        }
        super.onRemove(state, level, pos, newState, movedByPiston);
    }

    @Override
    public @Nullable <T extends BlockEntity> BlockEntityTicker<T> getTicker(Level level, @NotNull BlockState state, @NotNull BlockEntityType<T> type) {
        return createTickerHelper(type, Registration.RESEARCH_CONTROLLER_BE.get(), ResearchControllerBlockEntity::tick);
    }

    @Override
    protected void createBlockStateDefinition(StateDefinition.Builder<net.minecraft.world.level.block.Block, BlockState> builder) {
        builder.add(BlockStateProperties.HORIZONTAL_FACING);
    }
}
