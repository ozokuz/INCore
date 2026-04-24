package ozokuz.incore.integration.ldlib.ui.research;

import com.lowdragmc.lowdraglib2.gui.factory.PlayerUIMenuType;
import com.lowdragmc.lowdraglib2.gui.sync.bindings.impl.DataBindingBuilder;
import com.lowdragmc.lowdraglib2.gui.ui.ModularUI;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.world.entity.player.Player;
import ozokuz.incore.features.research.ResearchManager;
import ozokuz.incore.features.research.team.ResearchTeamResolver;
import ozokuz.incore.integration.ldlib.ui.INCoreLdLibUiScaffold;

public final class ResearchTreeUiHolder implements PlayerUIMenuType.PlayerUIHolder {
    @Override
    public ModularUI createUI(Player player) {
        ResearchTreeUiElement view = new ResearchTreeUiElement();
        view.bind(DataBindingBuilder.stringS2C(() -> screenDataJson(player)).build());
        return INCoreLdLibUiScaffold.build(player, view)
                .shouldCloseOnKeyInventory(false);
    }

    private static String screenDataJson(Player player) {
        if (!(player instanceof ServerPlayer serverPlayer)) {
            return "";
        }
        String teamId = ResearchTeamResolver.resolveTeamId(serverPlayer);
        if (teamId == null || teamId.isBlank()) {
            return "";
        }
        return ResearchManager.snapshotJson(serverPlayer.server, teamId);
    }
}
