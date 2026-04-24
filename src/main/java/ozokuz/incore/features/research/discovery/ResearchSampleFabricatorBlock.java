package ozokuz.incore.features.research.discovery;

import com.lowdragmc.lowdraglib2.gui.factory.BlockUIMenuType;
import com.lowdragmc.lowdraglib2.gui.ui.ModularUI;
import com.lowdragmc.lowdraglib2.gui.ui.UIElement;
import com.lowdragmc.lowdraglib2.gui.ui.elements.ItemSlot;
import com.lowdragmc.lowdraglib2.gui.ui.elements.inventory.InventorySlots;
import com.mojang.serialization.MapCodec;
import ozokuz.incore.Registration;
import ozokuz.incore.features.research.ResearchManager;
import ozokuz.incore.features.research.registry.ResearchRegistry;
import ozokuz.incore.features.research.team.ResearchTeamResolver;
import ozokuz.incore.integration.ldlib.ui.INCoreLdLibUiScaffold;
import ozokuz.incore.integration.ldlib.ui.research.ResearchBlockUiWidgets;
import ozokuz.incore.integration.ldlib.ui.research.ResearchSampleFabricatorBlockUiHolder;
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
import net.minecraft.world.level.block.BaseEntityBlock;
import net.minecraft.world.level.block.RenderShape;
import net.minecraft.world.level.block.SoundType;
import net.minecraft.world.level.block.entity.BlockEntity;
import net.minecraft.world.level.block.entity.BlockEntityTicker;
import net.minecraft.world.level.block.entity.BlockEntityType;
import net.minecraft.world.level.block.state.BlockBehaviour;
import net.minecraft.world.level.block.state.BlockState;
import net.minecraft.world.level.material.MapColor;
import net.minecraft.world.phys.BlockHitResult;
import org.jetbrains.annotations.NotNull;
import org.jetbrains.annotations.Nullable;

public class ResearchSampleFabricatorBlock extends BaseEntityBlock implements BlockUIMenuType.BlockUI {
    public static final MapCodec<ResearchSampleFabricatorBlock> CODEC = simpleCodec(ResearchSampleFabricatorBlock::new);

    public ResearchSampleFabricatorBlock() {
        this(BlockBehaviour.Properties.of().mapColor(MapColor.METAL).strength(3.2F).sound(SoundType.METAL));
    }

    public ResearchSampleFabricatorBlock(Properties properties) {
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
        return new ResearchSampleFabricatorBlockEntity(pos, state);
    }

    @Override
    protected @NotNull InteractionResult useWithoutItem(@NotNull BlockState state, @NotNull Level level, @NotNull BlockPos pos, @NotNull Player player, @NotNull BlockHitResult hitResult) {
        if (level.isClientSide) {
            return InteractionResult.SUCCESS;
        }
        if (player instanceof ServerPlayer serverPlayer) {
            BlockUIMenuType.openUI(serverPlayer, pos);
        }
        return InteractionResult.CONSUME;
    }

    @Override
    protected @NotNull ItemInteractionResult useItemOn(@NotNull ItemStack stack, @NotNull BlockState state, @NotNull Level level, @NotNull BlockPos pos, @NotNull Player player, @NotNull InteractionHand hand, @NotNull BlockHitResult hitResult) {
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
        return new ResearchSampleFabricatorBlockUiHolder(this, player, pos, blockState);
    }

    @Override
    public ModularUI createUI(BlockUIMenuType.BlockUIHolder genericHolder) {
        ResearchSampleFabricatorBlockUiHolder holder = (ResearchSampleFabricatorBlockUiHolder) genericHolder;
        ResearchSampleFabricatorBlockEntity fabricator = holder.blockEntity();

        UIElement root = new UIElement().layout(layout -> {
            layout.widthPercent(100);
            layout.heightPercent(100);
            layout.justifyContent(dev.vfyjxf.taffy.style.AlignContent.CENTER);
            layout.alignItems(dev.vfyjxf.taffy.style.AlignItems.CENTER);
        });
        UIElement window = ResearchBlockUiWidgets.wideWindow();
        window.addChildren(
                ResearchBlockUiWidgets.title(Component.translatable("block.incore.research_sample_fabricator")),
                createBody(holder, fabricator)
        );
        root.addChild(window);
        return INCoreLdLibUiScaffold.build(holder.player, root);
    }

    private static UIElement createBody(ResearchSampleFabricatorBlockUiHolder holder, @Nullable ResearchSampleFabricatorBlockEntity fabricator) {
        UIElement body = new UIElement().layout(layout -> {
            layout.widthPercent(100);
            layout.flexDirection(dev.vfyjxf.taffy.style.FlexDirection.COLUMN);
            layout.gapAll(8);
        });

        UIElement slots = new UIElement().layout(layout -> {
            layout.widthPercent(100);
            layout.flexDirection(dev.vfyjxf.taffy.style.FlexDirection.ROW);
            layout.gapAll(12);
            layout.alignItems(dev.vfyjxf.taffy.style.AlignItems.CENTER);
        });
        slots.addChildren(
                boundSlot(fabricator, 0, "Blank Sample"),
                boundSlot(fabricator, 1, "Output")
        );
        body.addChildren(
                slots,
                ResearchBlockUiWidgets.line(Component.literal("Progress: " + (fabricator == null ? 0 : fabricator.progressTicks()) + "/" + (fabricator == null ? 100 : fabricator.maxProgressTicks()))),
                ResearchBlockUiWidgets.line(Component.literal(fabricator != null && fabricator.isProcessing() ? "Processing" : "Idle"), fabricator != null && fabricator.isProcessing() ? ResearchBlockUiWidgets.TEXT_OK : ResearchBlockUiWidgets.TEXT_MUTED)
        );

        if (holder.player instanceof ServerPlayer serverPlayer) {
            String teamId = ResearchTeamResolver.resolveTeamId(serverPlayer);
            if (teamId != null && !teamId.isBlank()) {
                for (ResourceLocation nodeId : ResearchRegistry.nodes().keySet().stream().sorted().toList()) {
                    if (!ResearchManager.isResearched(serverPlayer.server, teamId, nodeId)) {
                        continue;
                    }
                    var fabricate = ResearchBlockUiWidgets.button(Component.literal("Fabricate " + nodeId));
                    fabricate.setOnServerClick(event -> {
                        if (fabricator != null) {
                            fabricator.fabricate(teamId, nodeId);
                        }
                    });
                    body.addChild(fabricate);
                }
            }
        }

        InventorySlots inventorySlots = ResearchBlockUiWidgets.playerInventory();
        body.addChild(inventorySlots);
        return body;
    }

    private static UIElement boundSlot(@Nullable ResearchSampleFabricatorBlockEntity fabricator, int slotIndex, String label) {
        UIElement column = new UIElement().layout(layout -> {
            layout.flex(1);
            layout.flexDirection(dev.vfyjxf.taffy.style.FlexDirection.COLUMN);
            layout.alignItems(dev.vfyjxf.taffy.style.AlignItems.CENTER);
            layout.gapAll(4);
        });
        ItemSlot slot = ResearchBlockUiWidgets.machineSlot();
        if (fabricator != null) {
            slot.bind(fabricator.itemHandler(), slotIndex);
        }
        column.addChildren(
                ResearchBlockUiWidgets.line(Component.literal(label)),
                slot
        );
        return column;
    }

    @Override
    protected void onRemove(@NotNull BlockState state, @NotNull Level level, @NotNull BlockPos pos, @NotNull BlockState newState, boolean movedByPiston) {
        if (!state.is(newState.getBlock()) && level.getBlockEntity(pos) instanceof ResearchSampleFabricatorBlockEntity fabricator) {
            fabricator.dropContents();
        }
        super.onRemove(state, level, pos, newState, movedByPiston);
    }

    @Override
    public @Nullable <T extends BlockEntity> BlockEntityTicker<T> getTicker(Level level, @NotNull BlockState state, @NotNull BlockEntityType<T> type) {
        return createTickerHelper(type, Registration.RESEARCH_SAMPLE_FABRICATOR_BE.get(), ResearchSampleFabricatorBlockEntity::tick);
    }
}
