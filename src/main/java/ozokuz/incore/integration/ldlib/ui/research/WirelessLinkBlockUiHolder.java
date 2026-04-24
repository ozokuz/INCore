package ozokuz.incore.integration.ldlib.ui.research;

import com.lowdragmc.lowdraglib2.gui.factory.BlockUIMenuType;
import net.minecraft.core.BlockPos;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.level.block.state.BlockState;
import ozokuz.incore.features.research.station.WirelessLinkBlockEntity;

public final class WirelessLinkBlockUiHolder extends AbstractResearchBlockUiHolder<WirelessLinkBlockEntity> {
    public WirelessLinkBlockUiHolder(BlockUIMenuType.BlockUI blockUI, Player player, BlockPos pos, BlockState blockState) {
        super(blockUI, player, pos, blockState, WirelessLinkBlockEntity.class);
    }
}
