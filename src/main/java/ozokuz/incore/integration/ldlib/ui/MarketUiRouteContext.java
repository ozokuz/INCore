package ozokuz.incore.integration.ldlib.ui;

import net.minecraft.resources.ResourceLocation;
import org.jetbrains.annotations.Nullable;

public record MarketUiRouteContext(
        @Nullable Long terminalPos,
        @Nullable ResourceLocation selectedItemId
) implements INCoreUiRouteContext {
}
