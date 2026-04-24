package ozokuz.incore.integration.ldlib.ui;

public sealed interface INCoreUiRouteContext permits INCoreUiRouteContext.Empty, MeCrystalAutomationTerminalRouteContext, ShopUiRouteContext {
    enum Empty implements INCoreUiRouteContext {
        INSTANCE
    }
}
