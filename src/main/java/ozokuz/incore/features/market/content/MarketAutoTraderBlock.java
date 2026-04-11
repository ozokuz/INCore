package ozokuz.incore.features.market.content;

import com.lowdragmc.lowdraglib2.gui.factory.BlockUIMenuType;
import com.lowdragmc.lowdraglib2.gui.ui.ModularUI;
import com.mojang.serialization.MapCodec;
import com.simibubi.create.content.kinetics.base.HorizontalKineticBlock;
import com.simibubi.create.content.equipment.wrench.WrenchItem;
import ozokuz.incore.Registration;
import ozokuz.incore.features.playerlevel.PlayerFeatureUnlockIds;
import ozokuz.incore.features.playerlevel.PlayerFeatureUnlockService;
import ozokuz.incore.integration.ldlib.ui.block.MarketBlockUiFactory;
import net.minecraft.core.BlockPos;
import net.minecraft.core.Direction;
import net.minecraft.network.chat.Component;
import net.minecraft.world.InteractionHand;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.world.InteractionResult;
import net.minecraft.world.ItemInteractionResult;
import net.minecraft.world.entity.LivingEntity;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.level.Level;
import net.minecraft.world.level.LevelReader;
import net.minecraft.world.level.block.EntityBlock;
import net.minecraft.world.level.block.RenderShape;
import net.minecraft.world.level.block.SoundType;
import net.minecraft.world.level.block.entity.BlockEntity;
import net.minecraft.world.level.block.entity.BlockEntityTicker;
import net.minecraft.world.level.block.entity.BlockEntityType;
import net.minecraft.world.level.block.state.BlockState;
import net.minecraft.world.level.material.MapColor;
import org.jetbrains.annotations.NotNull;
import org.jetbrains.annotations.Nullable;

public class MarketAutoTraderBlock extends HorizontalKineticBlock implements EntityBlock, BlockUIMenuType.BlockUI {
    public static final MapCodec<MarketAutoTraderBlock> CODEC = simpleCodec(MarketAutoTraderBlock::new);

    public MarketAutoTraderBlock() {
        this(Properties.of().mapColor(MapColor.METAL).strength(3.2F).sound(SoundType.METAL));
    }

    public MarketAutoTraderBlock(Properties properties) {
        super(properties);
        registerDefaultState(defaultBlockState().setValue(HORIZONTAL_FACING, Direction.NORTH));
    }

    @Override
    protected @NotNull MapCodec<? extends HorizontalKineticBlock> codec() {
        return CODEC;
    }

    @Override
    public RenderShape getRenderShape(@NotNull BlockState state) {
        return RenderShape.MODEL;
    }

    @Override
    public @Nullable BlockEntity newBlockEntity(@NotNull BlockPos pos, @NotNull BlockState state) {
        return new MarketAutoTraderBlockEntity(pos, state);
    }

    @Override
    @SuppressWarnings("unchecked")
    public @Nullable <T extends BlockEntity> BlockEntityTicker<T> getTicker(Level level, @NotNull BlockState state, @NotNull BlockEntityType<T> blockEntityType) {
        if (blockEntityType != Registration.MARKET_AUTOTRADER_BE.get()) {
            return null;
        }
        return (lvl, pos, blockState, blockEntity) -> MarketAutoTraderBlockEntity.tick(lvl, pos, blockState, (MarketAutoTraderBlockEntity) blockEntity);
    }

    @Override
    public boolean hasShaftTowards(LevelReader world, BlockPos pos, BlockState state, Direction face) {
        return face == state.getValue(HORIZONTAL_FACING).getOpposite();
    }

    @Override
    public Direction.Axis getRotationAxis(BlockState state) {
        return state.getValue(HORIZONTAL_FACING).getAxis();
    }

    @Override
    public void setPlacedBy(Level level, @NotNull BlockPos pos, @NotNull BlockState state, @Nullable LivingEntity placer, @NotNull ItemStack stack) {
        super.setPlacedBy(level, pos, state, placer, stack);
        if (level.isClientSide || !(placer instanceof Player player)) {
            return;
        }

        BlockEntity blockEntity = level.getBlockEntity(pos);
        if (blockEntity instanceof MarketAutoTraderBlockEntity autoTrader) {
            autoTrader.setOwner(player.getUUID());
        }
    }

    @Override
    protected @NotNull InteractionResult useWithoutItem(@NotNull BlockState state, @NotNull Level level, @NotNull BlockPos pos, @NotNull Player player, @NotNull net.minecraft.world.phys.BlockHitResult hitResult) {
        if (level.isClientSide) {
            return InteractionResult.SUCCESS;
        }

        if (!(player instanceof ServerPlayer serverPlayer)) {
            return InteractionResult.CONSUME;
        }
        if (!PlayerFeatureUnlockService.hasUnlocked(serverPlayer, requiredUnlock())) {
            player.sendSystemMessage(PlayerFeatureUnlockService.lockedMessage(requiredUnlock()));
            return InteractionResult.FAIL;
        }

        BlockEntity blockEntity = level.getBlockEntity(pos);
        if (blockEntity instanceof MarketAutoTraderBlockEntity autoTrader) {
            if (!autoTrader.canAccess(player)) {
                player.sendSystemMessage(Component.translatable("incore.market.not_allowed"));
                return InteractionResult.FAIL;
            }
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
            @NotNull net.minecraft.world.phys.BlockHitResult hitResult
    ) {
        if (stack.getItem() instanceof WrenchItem) {
            return super.useItemOn(stack, state, level, pos, player, hand, hitResult);
        }

        if (level.isClientSide) {
            return ItemInteractionResult.SUCCESS;
        }

        BlockEntity blockEntity = level.getBlockEntity(pos);
        if (!(blockEntity instanceof MarketAutoTraderBlockEntity autoTrader)) {
            return ItemInteractionResult.CONSUME;
        }
        if (player instanceof ServerPlayer serverPlayer && !PlayerFeatureUnlockService.hasUnlocked(serverPlayer, requiredUnlock())) {
            player.sendSystemMessage(PlayerFeatureUnlockService.lockedMessage(requiredUnlock()));
            return ItemInteractionResult.FAIL;
        }

        if (player instanceof ServerPlayer serverPlayer) {
            if (!autoTrader.canAccess(player)) {
                player.sendSystemMessage(Component.translatable("incore.market.not_allowed"));
                return ItemInteractionResult.FAIL;
            }
            BlockUIMenuType.openUI(serverPlayer, pos);
        }
        return ItemInteractionResult.CONSUME;
    }

    protected net.minecraft.resources.ResourceLocation requiredUnlock() {
        return PlayerFeatureUnlockIds.MARKET_AUTOTRADER;
    }

    @Override
    public ModularUI createUI(BlockUIMenuType.BlockUIHolder holder) {
        return MarketBlockUiFactory.createAutoTraderUi(holder);
    }
}
