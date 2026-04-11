package ozokuz.incore.integration.ldlib.ui.player;

import com.lowdragmc.lowdraglib2.gui.factory.PlayerUIMenuType;
import com.lowdragmc.lowdraglib2.gui.sync.bindings.impl.DataBindingBuilder;
import com.lowdragmc.lowdraglib2.gui.ui.ModularUI;
import com.lowdragmc.lowdraglib2.gui.ui.UIElement;
import java.util.HashMap;
import java.util.Map;
import java.util.Set;
import net.minecraft.resources.ResourceLocation;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.world.entity.player.Player;
import ozokuz.incore.features.market.MarketService;
import ozokuz.incore.features.shop.ShopService;
import ozokuz.incore.integration.ldlib.ui.INCoreLdLibUiScaffold;
import ozokuz.incore.integration.ldlib.ui.INCorePlayerUiNavigator;
import ozokuz.incore.integration.ldlib.ui.INCoreUiIds;

public final class PlayerStatusRouteUiHolder implements PlayerUIMenuType.PlayerUIHolder {
    private static final Set<ResourceLocation> ROUTES = Set.of(
            INCoreUiIds.PLAYER_STATUS,
            INCoreUiIds.PLAYER_LEVEL_REWARDS,
            INCoreUiIds.DUNGEON_DIFFICULTY,
            INCoreUiIds.TASK_OVERVIEW,
            INCoreUiIds.BATTLE_PASS,
            INCoreUiIds.PARTY_MANAGEMENT,
            INCoreUiIds.COMBAT_CATALOG,
            INCoreUiIds.MARKET_APP,
            INCoreUiIds.SHOP_APP,
            INCoreUiIds.GACHA_APP,
            INCoreUiIds.GACHA_INFO,
            INCoreUiIds.GACHA_GUARANTEED_SELECTION
    );
    private volatile ResourceLocation currentRouteId = INCoreUiIds.PLAYER_STATUS;
    private final Map<ResourceLocation, PlayerStatusRouteEscapeHandler> escapeHandlers = new HashMap<>();
    private final MarketAppUiElement marketView = new MarketAppUiElement();
    private final ShopAppUiElement shopView = new ShopAppUiElement();

    @Override
    public ModularUI createUI(Player player) {
        UIElement root = new UIElement().layout(layout -> {
            layout.widthPercent(100);
            layout.heightPercent(100);
        });

        root.addChildren(
                routeView(player, INCoreUiIds.PLAYER_STATUS, PlayerStatusUiHolder.createView(player)),
                routeView(player, INCoreUiIds.PLAYER_LEVEL_REWARDS, PlayerLevelRewardsUiHolder.createView(player)),
                routeView(player, INCoreUiIds.DUNGEON_DIFFICULTY, DungeonDifficultyUiHolder.createView(player)),
                routeView(player, INCoreUiIds.TASK_OVERVIEW, TaskOverviewUiHolder.createView(player)),
                routeView(player, INCoreUiIds.BATTLE_PASS, BattlePassUiHolder.createView(player)),
                routeView(player, INCoreUiIds.PARTY_MANAGEMENT, PartyManagementUiHolder.createView(player)),
                routeView(player, INCoreUiIds.COMBAT_CATALOG, CombatCatalogUiHolder.createView(player)),
                routeView(player, INCoreUiIds.MARKET_APP, bindMarketView(player)),
                routeView(player, INCoreUiIds.SHOP_APP, bindShopView(player)),
                routeView(player, INCoreUiIds.GACHA_APP, GachaAppUiHolder.createView(player)),
                routeView(player, INCoreUiIds.GACHA_INFO, GachaInfoUiHolder.createView(player)),
                routeView(player, INCoreUiIds.GACHA_GUARANTEED_SELECTION, GachaGuaranteedSelectionUiHolder.createView(player))
        );
        return INCoreLdLibUiScaffold.build(player, root);
    }

    public static boolean supportsRoute(ResourceLocation routeId) {
        return ROUTES.contains(routeId);
    }

    public boolean canGoBackOnEscape() {
        return !INCoreUiIds.PLAYER_STATUS.equals(currentRouteId);
    }

    public boolean consumeCurrentRouteEscape() {
        PlayerStatusRouteEscapeHandler escapeHandler = escapeHandlers.get(currentRouteId);
        return escapeHandler != null && escapeHandler.consumeEscape();
    }

    void updateCurrentRoute(String routeKey) {
        ResourceLocation routeId = ResourceLocation.tryParse(routeKey);
        currentRouteId = routeId == null ? INCoreUiIds.PLAYER_STATUS : routeId;
    }

    public MarketAppUiElement marketView() {
        return marketView;
    }

    public void applyMarketSnapshot(String json) {
        marketView.applySnapshot(json);
    }

    private UIElement routeView(Player player, ResourceLocation routeId, UIElement view) {
        if (view instanceof PlayerStatusRouteEscapeHandler escapeHandler) {
            escapeHandlers.put(routeId, escapeHandler);
        }
        PlayerStatusRouteVisibilityElement wrapper = new PlayerStatusRouteVisibilityElement(this, routeId, view);
        wrapper.bind(DataBindingBuilder.stringS2C(() -> currentRouteKey(player)).build());
        return wrapper;
    }

    private MarketAppUiElement bindMarketView(Player player) {
        marketView.bind(DataBindingBuilder.stringS2C(() -> {
            if (!(player instanceof ServerPlayer serverPlayer)) {
                return "";
            }
            ResourceLocation current = INCorePlayerUiNavigator.current(player)
                    .map(entry -> entry.routeId())
                    .orElse(INCoreUiIds.PLAYER_STATUS);
            return INCoreUiIds.MARKET_APP.equals(current) ? MarketService.buildScreenJson(serverPlayer) : "";
        }).build());
        return marketView;
    }

    private ShopAppUiElement bindShopView(Player player) {
        shopView.bind(DataBindingBuilder.stringS2C(() -> {
            if (!(player instanceof ServerPlayer serverPlayer)) {
                return "";
            }
            ResourceLocation current = INCorePlayerUiNavigator.current(player)
                    .map(entry -> entry.routeId())
                    .orElse(INCoreUiIds.PLAYER_STATUS);
            return INCoreUiIds.SHOP_APP.equals(current) ? ShopService.buildScreenJson(serverPlayer) : "";
        }).build());
        return shopView;
    }

    private static String currentRouteKey(Player player) {
        return INCorePlayerUiNavigator.current(player)
                .map(entry -> entry.routeId().toString())
                .orElse(INCoreUiIds.PLAYER_STATUS.toString());
    }
}
