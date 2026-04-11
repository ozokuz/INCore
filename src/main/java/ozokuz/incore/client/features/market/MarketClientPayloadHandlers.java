package ozokuz.incore.client.features.market;

import com.lowdragmc.lowdraglib2.gui.holder.ModularUIContainerMenu;
import net.minecraft.client.Minecraft;
import ozokuz.incore.integration.ldlib.ui.player.PlayerStatusRouteUiHolder;

public final class MarketClientPayloadHandlers {
    private MarketClientPayloadHandlers() {
    }

    public static void syncMarketSnapshot(String json) {
        Minecraft minecraft = Minecraft.getInstance();
        if (minecraft.player == null) {
            return;
        }
        if (minecraft.player.containerMenu instanceof ModularUIContainerMenu menu
                && menu.uiHolder instanceof PlayerStatusRouteUiHolder routeHolder) {
            routeHolder.applyMarketSnapshot(json);
        }
    }
}
