package ozokuz.incore.integration.ldlib.ui.roguelike;

import com.lowdragmc.lowdraglib2.gui.slot.ItemHandlerSlot;
import com.lowdragmc.lowdraglib2.gui.sync.bindings.impl.DataBindingBuilder;
import com.lowdragmc.lowdraglib2.gui.ui.UIElement;
import com.lowdragmc.lowdraglib2.gui.ui.elements.ItemSlot;
import com.lowdragmc.lowdraglib2.gui.ui.elements.Label;
import com.lowdragmc.lowdraglib2.gui.ui.elements.inventory.InventorySlots;
import dev.vfyjxf.taffy.style.AlignContent;
import dev.vfyjxf.taffy.style.AlignItems;
import dev.vfyjxf.taffy.style.FlexDirection;
import net.minecraft.network.chat.Component;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.inventory.Slot;
import net.minecraft.world.item.ItemStack;
import ozokuz.incore.Registration;
import ozokuz.incore.features.roguelike.content.DungeonCrystalModificationStationBlockEntity;
import ozokuz.incore.integration.ldlib.ui.INCoreLdLibUiScaffold;

public final class DungeonCrystalModificationStationUi {
    private DungeonCrystalModificationStationUi() {
    }

    public static UIElement create(Player player, DungeonCrystalModificationStationBlockEntity blockEntity) {
        var window = INCoreLdLibUiScaffold.createPlainWindowShell(360, 248);
        window.window().style(style -> style.backgroundTexture(RoguelikeLdLibUiSupport.framedTexture(
                RoguelikeLdLibUiSupport.WINDOW_FILL,
                RoguelikeLdLibUiSupport.WINDOW_BORDER
        )));
        window.header().layout(layout -> {
            layout.alignItems(AlignItems.CENTER);
            layout.justifyContent(AlignContent.SPACE_BETWEEN);
        });
        window.header().addChild(INCoreLdLibUiScaffold.titleLabel(blockEntity.getBlockState().getBlock().getName()));

        window.body().layout(layout -> {
            layout.widthPercent(100);
            layout.flex(1);
            layout.flexDirection(FlexDirection.COLUMN);
            layout.gapAll(8);
        });
        window.body().addChildren(
                topRow(blockEntity),
                inventorySection()
        );
        return RoguelikeLdLibUiSupport.backdrop(window.root());
    }

    private static UIElement topRow(DungeonCrystalModificationStationBlockEntity blockEntity) {
        UIElement row = new UIElement().layout(layout -> {
            layout.widthPercent(100);
            layout.flex(1);
            layout.minHeight(0);
            layout.flexDirection(FlexDirection.ROW);
            layout.gapAll(8);
        });
        row.addChildren(selectionPanel(blockEntity), previewPanel(blockEntity));
        return row;
    }

    private static UIElement selectionPanel(DungeonCrystalModificationStationBlockEntity blockEntity) {
        UIElement panel = RoguelikeLdLibUiSupport.surfaceColumn();
        panel.layout(layout -> {
            layout.flex(2);
            layout.minWidth(0);
        });
        panel.addChildren(
                RoguelikeLdLibUiSupport.heading(Component.translatable("block.incore.dungeon_crystal_modification_station")),
                crystalRow(blockEntity),
                RoguelikeLdLibUiSupport.valueLabel(
                        Component.translatable("screen.incore.dungeon_crystal_modification_station.modifiers"),
                        RoguelikeLdLibUiSupport.TEXT_SECONDARY
                ),
                modifierRow(blockEntity)
        );
        return panel;
    }

    private static UIElement crystalRow(DungeonCrystalModificationStationBlockEntity blockEntity) {
        UIElement container = new UIElement().layout(layout -> {
            layout.widthPercent(100);
            layout.flexDirection(FlexDirection.COLUMN);
            layout.gapAll(8);
        });

        UIElement primaryRow = new UIElement().layout(layout -> {
            layout.widthPercent(100);
            layout.flexDirection(FlexDirection.ROW);
            layout.gapAll(8);
        });
        primaryRow.addChildren(
                RoguelikeLdLibUiSupport.slotColumn(
                        Component.translatable("screen.incore.dungeon_crystal_modification_station.input"),
                        inputSlot(blockEntity)
                ),
                RoguelikeLdLibUiSupport.slotColumn(
                        Component.translatable("screen.incore.dungeon_crystal_modification_station.theme"),
                        selectorSlot(blockEntity, DungeonCrystalModificationStationBlockEntity.THEME_SLOT)
                ),
                RoguelikeLdLibUiSupport.slotColumn(
                        Component.translatable("screen.incore.dungeon_crystal_modification_station.objective"),
                        selectorSlot(blockEntity, DungeonCrystalModificationStationBlockEntity.OBJECTIVE_SLOT)
                )
        );
        container.addChild(primaryRow);
        return container;
    }

    private static UIElement modifierRow(DungeonCrystalModificationStationBlockEntity blockEntity) {
        UIElement row = new UIElement().layout(layout -> {
            layout.widthPercent(100);
            layout.flexDirection(FlexDirection.ROW);
            layout.flexWrap(dev.vfyjxf.taffy.style.FlexWrap.WRAP);
            layout.gapAll(6);
        });
        for (int i = 0; i < DungeonCrystalModificationStationBlockEntity.MODIFIER_COUNT; i++) {
            row.addChild(selectorSlot(blockEntity, DungeonCrystalModificationStationBlockEntity.MODIFIER_START + i));
        }
        return row;
    }

    private static UIElement previewPanel(DungeonCrystalModificationStationBlockEntity blockEntity) {
        UIElement panel = RoguelikeLdLibUiSupport.surfaceColumn();
        panel.layout(layout -> {
            layout.flex(1);
            layout.minWidth(140);
            layout.alignItems(AlignItems.CENTER);
        });
        Label hint = RoguelikeLdLibUiSupport.body(
                Component.translatable("screen.incore.dungeon_crystal_modification_station.hint"),
                RoguelikeLdLibUiSupport.TEXT_MUTED
        );

        Label previewState = RoguelikeLdLibUiSupport.valueLabel(Component.empty(), RoguelikeLdLibUiSupport.TEXT_DANGER);
        previewState.bind(DataBindingBuilder.componentS2C(() -> Component.translatable(
                blockEntity.validPreview()
                        ? "screen.incore.dungeon_crystal_modification_station.status.ready"
                        : "screen.incore.dungeon_crystal_modification_station.status.invalid"
        )).build());
        previewState.textStyle(style -> style.textColor(
                blockEntity.validPreview()
                        ? RoguelikeLdLibUiSupport.TEXT_SUCCESS
                        : RoguelikeLdLibUiSupport.TEXT_DANGER
        ));

        panel.addChildren(
                RoguelikeLdLibUiSupport.heading(Component.translatable("screen.incore.dungeon_crystal_modification_station.output")),
                outputSlot(blockEntity),
                previewState,
                hint
        );
        return panel;
    }

    private static UIElement inventorySection() {
        UIElement panel = RoguelikeLdLibUiSupport.surfaceColumn();
        panel.layout(layout -> {
            layout.widthPercent(100);
            layout.heightAuto();
        });
        InventorySlots inventorySlots = new InventorySlots();
        inventorySlots.apply(slot -> slot.slotStyle(style -> style
                .isPlayerSlot(true)
                .acceptQuickMove(true)
                .quickMovePriority(0)
        ));
        panel.addChildren(
                RoguelikeLdLibUiSupport.valueLabel(Component.translatable("container.inventory"), RoguelikeLdLibUiSupport.TEXT_SECONDARY),
                inventorySlots
        );
        return panel;
    }

    private static ItemSlot inputSlot(DungeonCrystalModificationStationBlockEntity blockEntity) {
        Slot slot = new ItemHandlerSlot(blockEntity.itemHandler(), DungeonCrystalModificationStationBlockEntity.INPUT_SLOT)
                .setCanPlace(stack -> stack.is(Registration.EMPTY_DUNGEON_CRYSTAL_ITEM.get()));
        return machineSlot(slot, 4);
    }

    private static ItemSlot selectorSlot(DungeonCrystalModificationStationBlockEntity blockEntity, int slotIndex) {
        Slot slot = new ItemHandlerSlot(blockEntity.itemHandler(), slotIndex) {
            @Override
            public int getMaxStackSize() {
                return 1;
            }

            @Override
            public int getMaxStackSize(ItemStack stack) {
                return 1;
            }
        };
        ItemSlot itemSlot = machineSlot(slot, 3);
        itemSlot.slotStyle(style -> style.acceptQuickMove(false));
        return itemSlot;
    }

    private static ItemSlot outputSlot(DungeonCrystalModificationStationBlockEntity blockEntity) {
        Slot slot = new ItemHandlerSlot(blockEntity.itemHandler(), DungeonCrystalModificationStationBlockEntity.OUTPUT_SLOT) {
            @Override
            public boolean mayPlace(ItemStack stack) {
                return false;
            }

            @Override
            public boolean mayPickup(Player player) {
                return blockEntity.validPreview() && hasItem();
            }

            @Override
            public void onTake(Player player, ItemStack stack) {
                super.onTake(player, stack);
                blockEntity.consumeInputAfterOutputTaken();
            }
        };
        ItemSlot itemSlot = machineSlot(slot, 8);
        itemSlot.slotStyle(style -> style.acceptQuickMove(true).quickMovePriority(8));
        return itemSlot;
    }

    private static ItemSlot machineSlot(Slot slot, int quickMovePriority) {
        ItemSlot itemSlot = new ItemSlot(slot);
        itemSlot.layout(layout -> {
            layout.width(18);
            layout.height(18);
        });
        itemSlot.slotStyle(style -> style.acceptQuickMove(true).quickMovePriority(quickMovePriority));
        return itemSlot;
    }
}
