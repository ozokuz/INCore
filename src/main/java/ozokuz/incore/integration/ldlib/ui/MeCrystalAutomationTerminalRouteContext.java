package ozokuz.incore.integration.ldlib.ui;

import net.minecraft.core.BlockPos;
import net.minecraft.core.Direction;

public record MeCrystalAutomationTerminalRouteContext(
        BlockPos hostPos,
        Direction side
) implements INCoreUiRouteContext {
}
