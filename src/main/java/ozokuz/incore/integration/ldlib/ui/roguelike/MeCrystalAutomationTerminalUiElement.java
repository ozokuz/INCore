package ozokuz.incore.integration.ldlib.ui.roguelike;

import com.google.gson.Gson;
import com.lowdragmc.lowdraglib2.gui.sync.bindings.IBindable;
import com.lowdragmc.lowdraglib2.gui.ui.UIElement;
import com.lowdragmc.lowdraglib2.gui.ui.elements.ScrollerView;
import dev.vfyjxf.taffy.style.AlignItems;
import dev.vfyjxf.taffy.style.FlexDirection;
import java.util.List;
import net.minecraft.core.registries.BuiltInRegistries;
import net.minecraft.network.chat.Component;
import net.minecraft.resources.ResourceLocation;
import net.minecraft.world.item.Item;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.Items;
import org.jetbrains.annotations.Nullable;

final class MeCrystalAutomationTerminalUiElement extends UIElement implements IBindable<String> {
    private static final Gson GSON = new Gson();

    private String currentJson = "";
    private Snapshot snapshot = new Snapshot(List.of());

    MeCrystalAutomationTerminalUiElement() {
        layout(layout -> {
            layout.widthPercent(100);
            layout.flex(1);
            layout.minHeight(0);
            layout.flexDirection(FlexDirection.COLUMN);
        });
        rebuild();
    }

    @Override
    public String getValue() {
        return currentJson;
    }

    @Override
    public MeCrystalAutomationTerminalUiElement setValue(@Nullable String value) {
        String nextJson = value == null ? "" : value;
        if (nextJson.equals(currentJson) && !getChildren().isEmpty()) {
            return this;
        }
        currentJson = nextJson;
        snapshot = parse(nextJson);
        rebuild();
        return this;
    }

    private void rebuild() {
        clearAllChildren();
        ScrollerView scroller = new ScrollerView();
        scroller.layout(layout -> {
            layout.widthPercent(100);
            layout.flex(1);
            layout.minHeight(0);
        });
        scroller.viewContainer(container -> container.layout(layout -> {
            layout.widthPercent(100);
            layout.flexDirection(FlexDirection.COLUMN);
            layout.gapAll(6);
        }));

        if (snapshot.requests().isEmpty()) {
            scroller.addScrollViewChild(RoguelikeLdLibUiSupport.body(
                    Component.translatable("screen.incore.me_crystal_automation_terminal.requirements.empty"),
                    RoguelikeLdLibUiSupport.TEXT_MUTED
            ));
        } else {
            for (RequestRow request : snapshot.requests()) {
                scroller.addScrollViewChild(requestRow(request));
            }
        }
        addChild(scroller);
    }

    private UIElement requestRow(RequestRow request) {
        UIElement row = RoguelikeLdLibUiSupport.surfaceColumn();
        row.layout(layout -> {
            layout.widthPercent(100);
            layout.alignItems(AlignItems.STRETCH);
        });

        UIElement header = new UIElement().layout(layout -> {
            layout.widthPercent(100);
            layout.flexDirection(FlexDirection.ROW);
            layout.alignItems(AlignItems.CENTER);
            layout.gapAll(8);
        });
        header.addChildren(
                RoguelikeLdLibUiSupport.icon(resolveStack(request.itemId())),
                RoguelikeLdLibUiSupport.valueLabel(Component.literal(request.displayName()), RoguelikeLdLibUiSupport.TEXT_PRIMARY),
                RoguelikeLdLibUiSupport.valueLabel(Component.literal(request.countLine()), RoguelikeLdLibUiSupport.TEXT_SECONDARY)
        );

        row.addChildren(
                header,
                RoguelikeLdLibUiSupport.body(Component.literal(request.detailLine()), RoguelikeLdLibUiSupport.TEXT_MUTED),
                RoguelikeLdLibUiSupport.body(Component.literal(request.stateLine()), request.stateColor())
        );
        return row;
    }

    private static Snapshot parse(String json) {
        if (json == null || json.isBlank()) {
            return new Snapshot(List.of());
        }
        try {
            Snapshot parsed = GSON.fromJson(json, Snapshot.class);
            return parsed == null || parsed.requests() == null ? new Snapshot(List.of()) : parsed;
        } catch (RuntimeException ignored) {
            return new Snapshot(List.of());
        }
    }

    private static ItemStack resolveStack(String itemId) {
        ResourceLocation key = ResourceLocation.tryParse(itemId);
        if (key == null) {
            return ItemStack.EMPTY;
        }
        Item item = BuiltInRegistries.ITEM.get(key);
        return item == Items.AIR ? ItemStack.EMPTY : new ItemStack(item);
    }

    record Snapshot(List<RequestRow> requests) {
    }

    record RequestRow(
            String itemId,
            String displayName,
            int submitted,
            int required,
            int buffered,
            long meAvailable,
            boolean craftable,
            boolean requesting,
            int missing
    ) {
        String countLine() {
            return submitted + "/" + required;
        }

        String detailLine() {
            return "B:" + buffered + "  ME:" + meAvailable;
        }

        String stateLine() {
            if (requesting) {
                return Component.translatable("screen.incore.me_crystal_automation_terminal.entry.pending").getString();
            }
            if (craftable) {
                return Component.translatable("screen.incore.me_crystal_automation_terminal.entry.craftable").getString();
            }
            return Component.translatable("screen.incore.me_crystal_automation_terminal.entry.missing", missing).getString();
        }

        int stateColor() {
            if (requesting) {
                return RoguelikeLdLibUiSupport.TEXT_ACCENT;
            }
            if (craftable) {
                return RoguelikeLdLibUiSupport.TEXT_SUCCESS;
            }
            return RoguelikeLdLibUiSupport.TEXT_MUTED;
        }
    }
}
