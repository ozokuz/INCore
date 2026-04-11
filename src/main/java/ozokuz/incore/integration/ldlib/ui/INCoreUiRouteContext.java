package ozokuz.incore.integration.ldlib.ui;

public sealed interface INCoreUiRouteContext permits INCoreUiRouteContext.Empty, MarketUiRouteContext, ShopUiRouteContext {
    enum Empty implements INCoreUiRouteContext {
        INSTANCE
    }
}
