package ozokuz.incore.integration.ldlib.ui.research;

import com.lowdragmc.lowdraglib2.gui.factory.BlockUIMenuType;
import net.minecraft.core.BlockPos;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.level.block.state.BlockState;
import ozokuz.incore.features.research.discovery.ResearchSampleFabricatorBlockEntity;

public final class ResearchSampleFabricatorBlockUiHolder extends AbstractResearchBlockUiHolder<ResearchSampleFabricatorBlockEntity> {
    public ResearchSampleFabricatorBlockUiHolder(BlockUIMenuType.BlockUI blockUI, Player player, BlockPos pos, BlockState blockState) {
        super(blockUI, player, pos, blockState, ResearchSampleFabricatorBlockEntity.class);
    }
}
