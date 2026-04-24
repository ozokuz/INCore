package ozokuz.incore.integration.ldlib.ui.research;

import com.lowdragmc.lowdraglib2.gui.factory.BlockUIMenuType;
import net.minecraft.core.BlockPos;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.level.block.state.BlockState;
import ozokuz.incore.features.research.station.ResearchControllerBlockEntity;

public final class ResearchControllerBlockUiHolder extends AbstractResearchBlockUiHolder<ResearchControllerBlockEntity> {
    public ResearchControllerBlockUiHolder(BlockUIMenuType.BlockUI blockUI, Player player, BlockPos pos, BlockState blockState) {
        super(blockUI, player, pos, blockState, ResearchControllerBlockEntity.class);
    }
}
