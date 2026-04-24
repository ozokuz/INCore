package ozokuz.incore.integration.ldlib.ui;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertInstanceOf;

import net.minecraft.core.BlockPos;
import net.minecraft.core.Direction;
import org.junit.jupiter.api.Test;

class MeCrystalAutomationTerminalRouteContextTest {
    @Test
    void navigationStateRetainsMeTerminalContext() {
        INCoreUiNavigationState state = new INCoreUiNavigationState();
        MeCrystalAutomationTerminalRouteContext context =
                new MeCrystalAutomationTerminalRouteContext(new BlockPos(4, 5, 6), Direction.NORTH);

        state.openRoot(INCoreUiIds.ME_CRYSTAL_AUTOMATION_TERMINAL, context);

        INCoreUiRouteContext stored = state.current().orElseThrow().context();
        MeCrystalAutomationTerminalRouteContext terminalContext =
                assertInstanceOf(MeCrystalAutomationTerminalRouteContext.class, stored);
        assertEquals(context.hostPos(), terminalContext.hostPos());
        assertEquals(context.side(), terminalContext.side());
    }
}
