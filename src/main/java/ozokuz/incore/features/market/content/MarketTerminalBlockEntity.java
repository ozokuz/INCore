package ozokuz.incore.features.market.content;

import ozokuz.incore.Registration;
import net.minecraft.core.BlockPos;
import net.minecraft.world.level.block.state.BlockState;

public class MarketTerminalBlockEntity extends AbstractMarketTerminalBlockEntity {

    public MarketTerminalBlockEntity(BlockPos pos, BlockState state) {
        super(Registration.MARKET_TERMINAL_BE.get(), pos, state);
    }
}
