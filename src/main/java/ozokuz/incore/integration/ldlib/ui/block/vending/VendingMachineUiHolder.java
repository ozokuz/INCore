package ozokuz.incore.integration.ldlib.ui.block.vending;

import com.lowdragmc.lowdraglib2.gui.sync.bindings.impl.DataBindingBuilder;
import com.lowdragmc.lowdraglib2.gui.ui.ModularUI;
import net.minecraft.core.BlockPos;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.world.entity.player.Player;
import ozokuz.incore.features.vendingmachine.VendingMachineService;
import ozokuz.incore.integration.ldlib.ui.INCoreLdLibUiScaffold;

public final class VendingMachineUiHolder {
    private VendingMachineUiHolder() {
    }

    public static ModularUI createUi(Player player, BlockPos pos) {
        VendingMachineUiElement view = new VendingMachineUiElement(pos);
        view.bind(DataBindingBuilder.stringS2C(() -> player instanceof ServerPlayer serverPlayer
                ? VendingMachineService.buildScreenJson(serverPlayer, pos)
                : "").build());
        return INCoreLdLibUiScaffold.build(player, view);
    }
}
