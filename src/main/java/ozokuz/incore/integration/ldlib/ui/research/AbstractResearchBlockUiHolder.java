package ozokuz.incore.integration.ldlib.ui.research;

import com.lowdragmc.lowdraglib2.gui.factory.BlockUIMenuType;
import net.minecraft.core.BlockPos;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.level.block.entity.BlockEntity;
import net.minecraft.world.level.block.state.BlockState;
import org.jetbrains.annotations.Nullable;

abstract class AbstractResearchBlockUiHolder<T extends BlockEntity> extends BlockUIMenuType.BlockUIHolder {
    private final Class<T> blockEntityClass;

    protected AbstractResearchBlockUiHolder(BlockUIMenuType.BlockUI blockUI, Player player, BlockPos pos, BlockState blockState, Class<T> blockEntityClass) {
        super(blockUI, player, pos, blockState);
        this.blockEntityClass = blockEntityClass;
    }

    public final @Nullable T blockEntity() {
        if (player.level().getBlockEntity(pos) instanceof BlockEntity blockEntity && blockEntityClass.isInstance(blockEntity)) {
            return blockEntityClass.cast(blockEntity);
        }
        return null;
    }
}
