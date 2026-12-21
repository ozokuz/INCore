package ozokuz.incore.integration.ldlib.ui.research;

import com.lowdragmc.lowdraglib2.gui.sync.bindings.IBindable;
import com.lowdragmc.lowdraglib2.gui.sync.bindings.impl.DataBindingBuilder;
import com.lowdragmc.lowdraglib2.gui.texture.ColorBorderTexture;
import com.lowdragmc.lowdraglib2.gui.texture.ItemStackTexture;
import com.lowdragmc.lowdraglib2.gui.texture.RectTexture;
import com.lowdragmc.lowdraglib2.gui.ui.UIElement;
import com.lowdragmc.lowdraglib2.gui.ui.data.Horizontal;
import com.lowdragmc.lowdraglib2.gui.ui.data.ScrollDisplay;
import com.lowdragmc.lowdraglib2.gui.ui.data.ScrollerMode;
import com.lowdragmc.lowdraglib2.gui.ui.data.TextWrap;
import com.lowdragmc.lowdraglib2.gui.ui.elements.Button;
import com.lowdragmc.lowdraglib2.gui.ui.elements.GraphView;
import com.lowdragmc.lowdraglib2.gui.ui.elements.Label;
import com.lowdragmc.lowdraglib2.gui.ui.elements.ProgressBar;
import com.lowdragmc.lowdraglib2.gui.ui.elements.ScrollerView;
import com.lowdragmc.lowdraglib2.gui.ui.elements.Selector;
import com.lowdragmc.lowdraglib2.gui.ui.elements.TextField;
import com.lowdragmc.lowdraglib2.gui.ui.event.UIEvents;
import dev.vfyjxf.taffy.style.AlignContent;
import dev.vfyjxf.taffy.style.AlignItems;
import dev.vfyjxf.taffy.style.FlexDirection;
import dev.vfyjxf.taffy.style.TaffyPosition;
import java.util.ArrayList;
import java.util.Comparator;
import java.util.HashMap;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Locale;
import java.util.Map;
import net.minecraft.core.registries.BuiltInRegistries;
import net.minecraft.network.chat.Component;
import net.minecraft.resources.ResourceLocation;
import net.minecraft.world.item.Item;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.Items;
import net.neoforged.neoforge.network.PacketDistributor;
import org.jetbrains.annotations.Nullable;
import ozokuz.incore.integration.ldlib.ui.RequestBackIncoreUiPayload;

final class ResearchTreeUiElement extends UIElement implements IBindable<String> {
    private static final int WINDOW_FILL = 0xE218202B;
    private static final int WINDOW_BORDER = 0xFF778CA6;
    private static final int PANEL_FILL = 0xD01E2834;
    private static final int PANEL_BORDER = 0x805E7390;
    private static final int PANEL_FILL_ALT = 0xD0263342;
    private static final int ACCENT = 0xFF63A8E6;
    private static final int ACCENT_DIM = 0xFF355A78;
    private static final int TEXT_PRIMARY = 0xFFF0F5FF;
    private static final int TEXT_SECONDARY = 0xFFB3C5DA;
    private static final int TEXT_MUTED = 0xFF8CA0B6;
    private static final int TEXT_WARN = 0xFFFFB47A;
    private static final int TEXT_OK = 0xFF97D8B6;
    private static final int TEXT_DISABLED = 0xFF7D8A99;
    private static final int STATE_COMPLETED = 0xFF3A8F63;
    private static final int STATE_COMPLETED_HOVER = 0xFF49A875;
    private static final int STATE_COMPLETED_PRESSED = 0xFF2F7451;
    private static final int STATE_AVAILABLE = 0xFF4B7FBE;
    private static final int STATE_AVAILABLE_HOVER = 0xFF5F98DB;
    private static final int STATE_AVAILABLE_PRESSED = 0xFF3D6697;
    private static final int STATE_QUEUED = 0xFFB08D2D;
    private static final int STATE_QUEUED_HOVER = 0xFFC4A241;
    private static final int STATE_QUEUED_PRESSED = 0xFF8E7121;
    private static final int STATE_BLOCKED = 0xFF9D4B4B;
    private static final int STATE_BLOCKED_HOVER = 0xFFB55A5A;
    private static final int STATE_BLOCKED_PRESSED = 0xFF7E3C3C;
    private static final int STATE_UNDISCOVERED = 0xFF6E4FA7;
    private static final int STATE_UNDISCOVERED_HOVER = 0xFF8464C2;
    private static final int STATE_UNDISCOVERED_PRESSED = 0xFF573E84;
    private static final int SELECTED_BORDER = 0xFFDCEBFF;
    private static final int QUEUE_FILL = 0xCC5F4B17;
    private static final int QUEUE_FILL_ACTIVE = 0xCC88701E;
    private static final int QUEUE_FILL_DRAG = 0xCCB6942B;
    private static final int QUEUE_BORDER = 0xFF8E7524;
    private static final int QUEUE_BORDER_ACTIVE = 0xFFE7D18B;
    private static final int QUEUE_PROGRESS_BG = 0xFF211B10;
    private static final int QUEUE_PROGRESS_FILL = 0xFFD2AF43;
    private static final int QUEUE_BUTTON = 0xFF746022;
    private static final int QUEUE_BUTTON_HOVER = 0xFF8B7328;
    private static final int QUEUE_BUTTON_PRESSED = 0xFF5C4A18;
    private static final int BUTTON_DISABLED = 0xFF2C3642;
    private static final int BUTTON_DISABLED_BORDER = 0xFF465363;
    private static final int NODE_W = 110;
    private static final int NODE_H = 40;
    private static final int NODE_X_STEP = 148;
    private static final int NODE_Y_STEP = 78;
    private static final String FOUNDATIONS_CATEGORY_ID = "incore:foundations";

    private enum FilterMode {
        ALL,
        DISCOVERED,
        AVAILABLE
    }

    private String currentJson = "";
    private ResearchSnapshotSupport.Snapshot snapshot = ResearchSnapshotSupport.Snapshot.empty();
    private String selectedTreeId = "";
    private String selectedNodeId = "";
    private String searchQuery = "";
    private FilterMode filterMode = FilterMode.ALL;

    private final TextField selectedNodeSync = new TextField();
    private @Nullable UIElement statusPanelContent;
    private @Nullable UIElement selectedResearchContent;
    private @Nullable ScrollerView listScroller;
    private @Nullable GraphView graphView;
    private boolean pendingGraphFocus;

    ResearchTreeUiElement() {
        layout(layout -> {
            layout.widthPercent(100);
            layout.heightPercent(100);
        });
        selectedNodeSync.setDisplay(false);
        selectedNodeSync.bind(DataBindingBuilder.string(() -> selectedNodeId, value -> selectedNodeId = value == null ? "" : value).build());
        internalSetup();
        rebuild();
    }

    @Override
    public String getValue() {
        return currentJson;
    }

    @Override
    public ResearchTreeUiElement setValue(@Nullable String value) {
        String nextJson = value == null ? "" : value;
        if (nextJson.equals(currentJson) && !getChildren().isEmpty()) {
            return this;
        }
        currentJson = nextJson;
        snapshot = ResearchSnapshotSupport.parse(nextJson);
        reconcileSelection();
        rebuild();
        return this;
    }

    private void rebuild() {
        clearAllChildren();
        addChildren(
                selectedNodeSync,
                overlay().addChild(createWindow())
        );
    }

    private UIElement overlay() {
        return new UIElement()
                .layout(layout -> {
                    layout.widthPercent(100);
                    layout.heightPercent(100);
                    layout.justifyContent(AlignContent.CENTER);
                    layout.alignItems(AlignItems.CENTER);
                })
                .style(style -> style.backgroundTexture(RectTexture.of(0x76000000)));
    }

    private UIElement createWindow() {
        UIElement window = surface(WINDOW_FILL, WINDOW_BORDER, 10)
                .layout(layout -> {
                    layout.widthPercent(96);
                    layout.heightPercent(94);
                    layout.maxWidth(900);
                    layout.maxHeight(620);
                    layout.minWidth(420);
                    layout.minHeight(320);
                    layout.flexDirection(FlexDirection.COLUMN);
                    layout.gapAll(8);
                    layout.paddingAll(10);
                });

        window.addChildren(
                content(),
                footer()
        );
        return window;
    }

    private UIElement footer() {
        UIElement row = new UIElement().layout(layout -> {
            layout.widthPercent(100);
            layout.flexDirection(FlexDirection.ROW);
            layout.justifyContent(AlignContent.FLEX_START);
            layout.alignItems(AlignItems.CENTER);
        });

        Button close = actionButton(Component.translatable("gui.close"), 72);
        close.setOnClick(event -> PacketDistributor.sendToServer(RequestBackIncoreUiPayload.INSTANCE));
        row.addChild(close);
        return row;
    }

    private UIElement content() {
        UIElement row = new UIElement().layout(layout -> {
            layout.flex(1);
            layout.widthPercent(100);
            layout.minHeight(0);
            layout.flexDirection(FlexDirection.ROW);
            layout.gapAll(8);
        });

        UIElement left = new UIElement().layout(layout -> {
            layout.flexBasisPercent(34);
            layout.minWidth(230);
            layout.maxWidth(320);
            layout.heightPercent(100);
            layout.minHeight(0);
            layout.flexDirection(FlexDirection.COLUMN);
            layout.gapAll(8);
        });
        left.addChildren(controlsPanel(), statusPanel(), queuePanel());

        UIElement right = surface(PANEL_FILL_ALT, PANEL_BORDER, 8)
                .layout(layout -> {
                    layout.flex(1);
                    layout.heightPercent(100);
                    layout.minWidth(0);
                    layout.minHeight(0);
                    layout.flexDirection(FlexDirection.COLUMN);
                    layout.gapAll(8);
                    layout.paddingAll(8);
                });
        right.addChildren(
                sectionTitle(Component.translatable("screen.incore.research.graph")),
                graphPanel(),
                researchInfoListArea()
        );

        row.addChildren(left, right);
        return row;
    }

    private UIElement controlsPanel() {
        UIElement panel = surface(PANEL_FILL, PANEL_BORDER, 8)
                .layout(layout -> {
                    layout.widthPercent(100);
                    layout.flexDirection(FlexDirection.COLUMN);
                    layout.gapAll(6);
                    layout.paddingAll(8);
                });
        panel.addChildren(
                sectionTitle(Component.translatable("screen.incore.research.tree_selector")),
                treeSelector(),
                searchField(),
                filterRow()
        );
        return panel;
    }

    private UIElement treeSelector() {
        Selector<String> selector = new Selector<>();
        List<String> treeIds = snapshot.trees().stream().map(ResearchSnapshotSupport.TreeEntry::id).toList();
        selector.setCandidates(treeIds);
        selector.setSelected(selectedTreeId);
        selector.style(style -> {
            style.backgroundTexture(RectTexture.of(0x00000000));
            style.overlayTexture(new ColorBorderTexture(0, 0x00000000));
        });
        selector.selectorStyle(style -> {
            style.focusOverlay(RectTexture.of(0x204B7397));
            style.scrollerViewHeight(104f);
        });
        selector.display.style(style -> {
            style.backgroundTexture(RectTexture.of(PANEL_FILL_ALT));
            style.overlayTexture(new ColorBorderTexture(1, WINDOW_BORDER));
        });
        selector.buttonIcon.style(style -> style.overlayTexture(new ColorBorderTexture(0, 0x00000000)));
        selector.dialog.style(style -> {
            style.backgroundTexture(RectTexture.of(PANEL_FILL));
            style.overlayTexture(new ColorBorderTexture(1, PANEL_BORDER));
        });
        selector.listView.style(style -> style.backgroundTexture(RectTexture.of(PANEL_FILL)));
        selector.scrollerView.viewPort.style(style -> style.backgroundTexture(RectTexture.of(PANEL_FILL)));
        selector.scrollerView.viewContainer.style(style -> style.backgroundTexture(RectTexture.of(PANEL_FILL)));
        selector.setCandidateUIProvider(value -> selectorCandidate(treeLabel(value)));
        selector.setOnValueChanged(value -> {
            selectedTreeId = value == null ? "" : value;
            if (!nodesInSelectedTree().stream().map(ResearchSnapshotSupport.NodeEntry::id).toList().contains(selectedNodeId)) {
                selectedNodeId = "";
                selectedNodeSync.setText("");
            }
            reconcileSelection();
            rebuild();
        });
        selector.layout(layout -> {
            layout.widthPercent(100);
            layout.height(22);
        });
        return selector;
    }

    private UIElement searchField() {
        TextField search = new TextField().setAnyString().setText(searchQuery);
        search.layout(layout -> {
            layout.widthPercent(100);
            layout.height(18);
        });
        search.textFieldStyle(style -> style
                .placeholder(Component.translatable("screen.incore.research.search"))
                .textColor(TEXT_PRIMARY)
                .errorColor(TEXT_WARN)
        );
        search.setTextResponder(value -> {
            searchQuery = value == null ? "" : value;
            refreshListPanel();
        });
        return search;
    }

    private UIElement filterRow() {
        UIElement row = new UIElement().layout(layout -> {
            layout.widthPercent(100);
            layout.flexDirection(FlexDirection.ROW);
            layout.gapAll(4);
        });
        row.addChildren(
                filterButton(FilterMode.ALL, Component.translatable("screen.incore.research.filter.all")),
                filterButton(FilterMode.DISCOVERED, Component.translatable("screen.incore.research.filter.discovered")),
                filterButton(FilterMode.AVAILABLE, Component.translatable("screen.incore.research.filter.available"))
        );
        return row;
    }

    private Button filterButton(FilterMode mode, Component label) {
        Button button = actionButton(label, 0);
        button.layout(layout -> {
            layout.flex(1);
            layout.height(18);
        });
        if (mode == filterMode) {
            button.buttonStyle(style -> style
                    .baseTexture(RectTexture.of(ACCENT))
                    .hoverTexture(RectTexture.of(ACCENT))
                    .pressedTexture(RectTexture.of(ACCENT_DIM))
            );
        }
        button.setOnClick(event -> {
            filterMode = mode;
            rebuild();
        });
        return button;
    }

    private UIElement statusPanel() {
        UIElement panel = surface(PANEL_FILL, PANEL_BORDER, 8)
                .layout(layout -> {
                    layout.widthPercent(100);
                    layout.flexBasis(92);
                    layout.flexDirection(FlexDirection.COLUMN);
                    layout.gapAll(6);
                    layout.paddingAll(8);
                });
        panel.addChild(sectionTitle(Component.translatable("screen.incore.research.status")));
        statusPanelContent = new UIElement().layout(layout -> {
            layout.widthPercent(100);
            layout.flexDirection(FlexDirection.COLUMN);
            layout.gapAll(6);
        });
        panel.addChild(statusPanelContent);
        populateStatusPanel();
        return panel;
    }

    private UIElement researchInfoListArea() {
        UIElement row = new UIElement().layout(layout -> {
            layout.widthPercent(100);
            layout.minHeight(160);
            layout.flexBasis(170);
            layout.flexDirection(FlexDirection.ROW);
            layout.gapAll(8);
        });
        row.addChildren(
                selectedResearchPanel(),
                researchListPanel()
        );
        return row;
    }

    private UIElement selectedResearchPanel() {
        UIElement panel = surface(PANEL_FILL, PANEL_BORDER, 8)
                .layout(layout -> {
                    layout.flex(0.9f);
                    layout.heightPercent(100);
                    layout.minWidth(0);
                    layout.minHeight(0);
                    layout.flexDirection(FlexDirection.COLUMN);
                    layout.gapAll(6);
                    layout.paddingAll(8);
                });
        panel.addChild(sectionTitle(Component.translatable("screen.incore.research.selected_research")));
        selectedResearchContent = new UIElement().layout(layout -> {
            layout.widthPercent(100);
            layout.flexDirection(FlexDirection.COLUMN);
            layout.gapAll(6);
        });
        panel.addChild(selectedResearchContent);
        populateSelectedResearchPanel();
        return panel;
    }

    private UIElement researchListPanel() {
        UIElement panel = surface(PANEL_FILL, PANEL_BORDER, 8)
                .layout(layout -> {
                    layout.flex(1.1f);
                    layout.heightPercent(100);
                    layout.minWidth(0);
                    layout.minHeight(0);
                    layout.flexDirection(FlexDirection.COLUMN);
                    layout.gapAll(6);
                    layout.paddingAll(8);
                });
        panel.addChild(sectionTitle(Component.translatable("screen.incore.research.list")));
        panel.addChild(listPanel());
        return panel;
    }

    private UIElement selectedActionRow(ResearchSnapshotSupport.NodeEntry selected) {
        UIElement row = new UIElement().layout(layout -> {
            layout.widthPercent(100);
            layout.flexDirection(FlexDirection.COLUMN);
            layout.gapAll(5);
        });

        UIElement buttons = new UIElement().layout(layout -> {
            layout.widthPercent(100);
            layout.flexDirection(FlexDirection.ROW);
            layout.gapAll(4);
        });

        boolean queueEnabled = canQueue(selected);
        Button queue = actionButton(Component.translatable("screen.incore.research.queue_research"), 0);
        queue.layout(layout -> {
            layout.flex(1);
            layout.height(18);
        });
        setButtonEnabled(queue, queueEnabled);
        queue.setOnClick(event -> PacketDistributor.sendToServer(new ResearchTreeQueuePayload(selected.id())));

        boolean cancelEnabled = isQueued(selected.id());
        Button cancel = actionButton(Component.translatable("gui.cancel"), 0);
        cancel.layout(layout -> {
            layout.flex(1);
            layout.height(18);
        });
        setButtonEnabled(cancel, cancelEnabled);
        if (cancelEnabled) {
            applyQueueButtonStyle(cancel);
        }
        cancel.setOnClick(event -> PacketDistributor.sendToServer(new ResearchTreeCancelPayload(selected.id())));

        buttons.addChildren(queue, cancel);
        row.addChild(buttons);
        Component queueHint = queueActionHint(selected);
        if (!queueHint.getString().isBlank()) {
            row.addChild(smallLabel(queueHint, queueEnabled ? TEXT_MUTED : TEXT_WARN));
        }
        return row;
    }

    private UIElement queuePanel() {
        UIElement panel = surface(PANEL_FILL, PANEL_BORDER, 8)
                .layout(layout -> {
                    layout.flex(1.35f);
                    layout.widthPercent(100);
                    layout.minHeight(0);
                    layout.flexDirection(FlexDirection.COLUMN);
                    layout.gapAll(6);
                    layout.paddingAll(8);
                });
        if (snapshot.researchQueue().isEmpty()) {
            panel.addChild(smallLabel(Component.translatable("screen.incore.research.queue_empty"), TEXT_MUTED));
            return panel;
        }

        panel.addChild(sectionTitle(Component.translatable("screen.incore.research.queue_current")));
        panel.addChild(queueRow(snapshot.researchQueue().getFirst()));

        Label queuedTitle = inlineLabel(Component.translatable("screen.incore.research.queue_upcoming"), TEXT_PRIMARY, false);
        UIElement queuedHeader = new UIElement().layout(layout -> {
            layout.widthPercent(100);
            layout.flexDirection(FlexDirection.ROW);
            layout.alignItems(AlignItems.CENTER);
            layout.gapAll(10);
        });
        queuedHeader.addChild(queuedTitle);
        if (snapshot.researchQueue().size() > 1) {
            queuedHeader.addChild(inlineLabel(Component.translatable("screen.incore.research.queue_reorder_hint"), TEXT_MUTED, false));
        }
        panel.addChild(queuedHeader);

        UIElement queueList = new UIElement().layout(layout -> {
            layout.flex(1);
            layout.widthPercent(100);
            layout.minHeight(88);
            layout.flexDirection(FlexDirection.ROW);
            layout.gapAll(6);
        });
        if (!snapshot.researchQueue().isEmpty()) {
            for (int i = 0; i < snapshot.researchQueue().size(); i++) {
                queueList.addChild(queueSquare(snapshot.researchQueue().get(i), i, i == 0, true));
            }
        } else {
            queueList.addChild(smallLabel(Component.translatable("screen.incore.research.queue_tail_empty"), TEXT_MUTED));
        }
        panel.addChild(queueList);
        return panel;
    }

    private UIElement queueRow(ResearchSnapshotSupport.QueueEntry entry) {
        ResearchSnapshotSupport.NodeEntry node = snapshot.nodeById().get(entry.nodeId());
        UIElement row = surface(QUEUE_FILL_ACTIVE, QUEUE_BORDER, 6)
                .layout(layout -> {
                    layout.widthPercent(100);
                    layout.flexDirection(FlexDirection.COLUMN);
                    layout.gapAll(4);
                    layout.paddingAll(6);
                });

        UIElement top = new UIElement().layout(layout -> {
            layout.widthPercent(100);
            layout.flexDirection(FlexDirection.ROW);
            layout.alignItems(AlignItems.CENTER);
            layout.gapAll(4);
        });
        top.addChildren(
                iconFor(node).layout(layout -> {
                    layout.width(18);
                    layout.height(18);
                }),
                smallLabel(Component.literal(node == null ? entry.nodeId() : node.name()), TEXT_PRIMARY).layout(layout -> layout.flex(1))
        );
        Button cancel = actionButton(Component.literal("x"), 18);
        cancel.layout(layout -> {
            layout.width(20);
            layout.height(18);
        });
        applyQueueButtonStyle(cancel);
        cancel.setOnClick(event -> PacketDistributor.sendToServer(new ResearchTreeCancelPayload(entry.nodeId())));
        top.addChild(cancel);

        row.addChildren(
                top,
                smallLabel(queueStatusLabel(entry), TEXT_SECONDARY),
                queueProgressBar(entry),
                smallLabel(Component.literal(overallProgress(entry) + "/" + overallRequired(entry)), TEXT_MUTED)
        );
        row.addEventListener(UIEvents.MOUSE_DOWN, event -> selectQueueNode(entry.nodeId()));
        return row;
    }

    private UIElement queueSquare(ResearchSnapshotSupport.QueueEntry entry, int queueIndex, boolean current, boolean draggable) {
        ResearchSnapshotSupport.NodeEntry node = snapshot.nodeById().get(entry.nodeId());
        UIElement square = surface(current ? QUEUE_FILL_ACTIVE : QUEUE_FILL, QUEUE_BORDER, 5)
                .layout(layout -> {
                    layout.width(56);
                    layout.height(58);
                    layout.flexDirection(FlexDirection.COLUMN);
                    layout.alignItems(AlignItems.STRETCH);
                    layout.justifyContent(AlignContent.CENTER);
                    layout.gapAll(2);
                })
                .style(style -> style.tooltips(
                        Component.literal(node == null ? entry.nodeId() : node.name()),
                        queueStatusLabel(entry),
                        Component.translatable("screen.incore.research.queue_progress", overallProgress(entry), overallRequired(entry)),
                        Component.translatable("screen.incore.research.queue_runs", entry.completedRuns(), entry.requiredRuns())
                ));
        applyQueueItemStyle(square, current, false, false);
        Button remove = actionButton(Component.literal("×"), 0);
        remove.layout(layout -> {
            layout.widthPercent(100);
            layout.height(8);
        });
        applyQueueButtonStyle(remove);
        remove.addEventListener(UIEvents.MOUSE_DOWN, event -> event.stopPropagation());
        remove.setOnClick(event -> PacketDistributor.sendToServer(new ResearchTreeCancelPayload(entry.nodeId())));
        square.addChildren(
                iconFor(node).layout(layout -> {
                    layout.width(14);
                    layout.height(14);
                    layout.alignSelf(AlignItems.CENTER);
                }),
                compactProgressBar(entry),
                remove
        );
        square.addEventListener(UIEvents.MOUSE_DOWN, event -> {
            selectQueueNode(entry.nodeId());
            if (draggable) {
                applyQueueItemStyle(square, current, true, false);
                square.startDrag(new QueueDrag(entry.nodeId(), queueIndex), null);
            }
        });
        if (draggable) {
            square.addEventListener(UIEvents.DRAG_ENTER, event -> applyQueueItemStyle(square, current, false, true));
            square.addEventListener(UIEvents.DRAG_LEAVE, event -> applyQueueItemStyle(square, current, false, false));
            square.addEventListener(UIEvents.DRAG_END, event -> applyQueueItemStyle(square, current, false, false));
            square.addEventListener(UIEvents.DRAG_PERFORM, event -> {
                if (event.dragHandler.draggingObject instanceof QueueDrag drag && drag.index() != queueIndex) {
                    PacketDistributor.sendToServer(new ResearchTreeReorderQueuePayload(drag.nodeId(), queueIndex));
                }
                applyQueueItemStyle(square, current, false, false);
            });
            square.style(style -> style.tooltips(
                    Component.literal(node == null ? entry.nodeId() : node.name()),
                    queueStatusLabel(entry),
                    Component.translatable("screen.incore.research.queue_progress", overallProgress(entry), overallRequired(entry)),
                    Component.translatable("screen.incore.research.queue_runs", entry.completedRuns(), entry.requiredRuns()),
                    Component.translatable("screen.incore.research.queue_reorder_hint")
            ));
        }
        return square;
    }

    private UIElement graphPanel() {
        graphView = new GraphView();
        graphView.layout(layout -> {
            layout.widthPercent(100);
            layout.minHeight(180);
            layout.flex(1);
        });
        graphView.addEventListener(UIEvents.TICK, event -> {
            if (pendingGraphFocus) {
                focusGraphOnSelection(layoutNodes());
                pendingGraphFocus = false;
            }
        });
        graphView.graphViewStyle(style -> style
                .minScale(0.35f)
                .maxScale(2.5f)
                .allowPan(true)
                .allowZoom(true)
                .gridTexture(RectTexture.of(0xFF11161D))
                .gridSize(48f)
        );
        pendingGraphFocus = true;
        populateGraphPanel(true);
        return graphView;
    }

    private UIElement listPanel() {
        listScroller = scroller();
        populateListPanel(listScroller);
        return listScroller;
    }

    private void selectNode(String nodeId) {
        selectNode(nodeId, false);
    }

    private void selectQueueNode(String nodeId) {
        ResearchSnapshotSupport.NodeEntry node = snapshot.nodeById().get(nodeId);
        if (node != null && !node.treeId().isBlank() && !node.treeId().equals(selectedTreeId)) {
            selectedTreeId = node.treeId();
            selectedNodeId = node.id();
            selectedNodeSync.setText(selectedNodeId);
            pendingGraphFocus = true;
            rebuild();
            return;
        }
        selectNode(nodeId, true);
    }

    private void selectNode(String nodeId, boolean centerGraph) {
        selectedNodeId = nodeId == null ? "" : nodeId;
        selectedNodeSync.setText(selectedNodeId);
        refreshSelectionViews(centerGraph);
    }

    private void reconcileSelection() {
        if (!snapshot.treeById().containsKey(selectedTreeId)) {
            selectedTreeId = snapshot.trees().isEmpty() ? "" : snapshot.trees().get(0).id();
        }
        if (!selectedNodeId.isBlank() && snapshot.nodeById().containsKey(selectedNodeId)) {
            return;
        }
        List<ResearchSnapshotSupport.NodeEntry> nodes = filteredNodes();
        selectedNodeId = nodes.isEmpty() ? "" : nodes.get(0).id();
        selectedNodeSync.setText(selectedNodeId);
    }

    private ResearchSnapshotSupport.NodeEntry selectedNode() {
        return snapshot.nodeById().get(selectedNodeId);
    }

    private List<ResearchSnapshotSupport.NodeEntry> nodesInSelectedTree() {
        return snapshot.nodes().stream()
                .filter(node -> selectedTreeId.isBlank() || selectedTreeId.equals(node.treeId()))
                .sorted(Comparator.comparing(ResearchSnapshotSupport.NodeEntry::name).thenComparing(ResearchSnapshotSupport.NodeEntry::id))
                .toList();
    }

    private List<ResearchSnapshotSupport.NodeEntry> filteredNodes() {
        String query = searchQuery.toLowerCase(Locale.ROOT);
        return nodesInSelectedTree().stream()
                .filter(node -> query.isBlank() || node.name().toLowerCase(Locale.ROOT).contains(query) || node.id().toLowerCase(Locale.ROOT).contains(query))
                .filter(node -> switch (filterMode) {
                    case ALL -> true;
                    case DISCOVERED -> snapshot.discoveredNodeIds().contains(node.id()) || snapshot.completedNodeIds().contains(node.id());
                    case AVAILABLE -> canQueue(node);
                })
                .toList();
    }

    private Map<String, int[]> layoutNodes() {
        List<ResearchSnapshotSupport.NodeEntry> nodes = nodesInSelectedTree();
        Map<String, ResearchSnapshotSupport.NodeEntry> nodeById = new HashMap<>();
        for (ResearchSnapshotSupport.NodeEntry node : nodes) {
            nodeById.put(node.id(), node);
        }
        Map<String, Integer> depthById = new LinkedHashMap<>();
        for (ResearchSnapshotSupport.NodeEntry node : nodes) {
            computeDepth(node.id(), nodeById, depthById);
        }
        Map<Integer, List<ResearchSnapshotSupport.NodeEntry>> byDepth = new LinkedHashMap<>();
        for (ResearchSnapshotSupport.NodeEntry node : nodes) {
            byDepth.computeIfAbsent(depthById.getOrDefault(node.id(), 0), ignored -> new ArrayList<>()).add(node);
        }
        Map<String, int[]> positions = new HashMap<>();
        for (Map.Entry<Integer, List<ResearchSnapshotSupport.NodeEntry>> entry : byDepth.entrySet()) {
            List<ResearchSnapshotSupport.NodeEntry> depthNodes = entry.getValue();
            depthNodes.sort(Comparator.comparing(ResearchSnapshotSupport.NodeEntry::name).thenComparing(ResearchSnapshotSupport.NodeEntry::id));
            for (int i = 0; i < depthNodes.size(); i++) {
                positions.put(depthNodes.get(i).id(), new int[]{entry.getKey() * NODE_X_STEP, i * NODE_Y_STEP});
            }
        }
        return positions;
    }

    private void refreshListPanel() {
        if (listScroller != null) {
            populateListPanel(listScroller);
        }
    }

    private void refreshSelectionViews(boolean centerGraph) {
        populateSelectedResearchPanel();
        refreshListPanel();
        pendingGraphFocus = centerGraph;
        populateGraphPanel(false);
    }

    private void populateStatusPanel() {
        if (statusPanelContent == null) {
            return;
        }
        statusPanelContent.clearAllChildren();
        statusPanelContent.addChildren(
                smallLabel(Component.translatable("screen.incore.research.controller_tier", snapshot.controllerTier()), TEXT_SECONDARY),
                smallLabel(Component.translatable("screen.incore.research.station_networks", snapshot.stationNetworkCount(), snapshot.activeStationCount(), snapshot.linkedStationCount()), snapshot.stationNetworkValid() ? TEXT_SECONDARY : TEXT_WARN),
                smallLabel(Component.translatable(snapshot.stationNetworkValid() ? "screen.incore.research.network_status.ok" : "screen.incore.research.network_status.conflict"), snapshot.stationNetworkValid() ? TEXT_OK : TEXT_WARN)
        );
        if (!snapshot.stationNetworkWarning().isBlank()) {
            statusPanelContent.addChild(smallLabel(Component.translatable(snapshot.stationNetworkWarning()), TEXT_WARN));
        }
    }

    private void populateSelectedResearchPanel() {
        if (selectedResearchContent == null) {
            return;
        }
        selectedResearchContent.clearAllChildren();
        ResearchSnapshotSupport.NodeEntry selected = selectedNode();
        if (selected == null) {
            selectedResearchContent.addChild(smallLabel(Component.translatable("screen.incore.research.no_selection"), TEXT_MUTED));
            return;
        }
        selectedResearchContent.addChildren(
                label(Component.literal(selected.name()), TEXT_PRIMARY, false),
                smallLabel(nodeStatusLabel(selected), statusColor(selected)),
                smallLabel(Component.translatable("screen.incore.research.requirement_time", selected.researchTime()), TEXT_SECONDARY),
                smallLabel(Component.translatable("screen.incore.research.requirement_runs", selected.requiredRuns()), TEXT_SECONDARY),
                smallLabel(Component.translatable("screen.incore.research.requirement_modules", trim(formatModuleRequirements(selected), 42)), TEXT_MUTED),
                smallLabel(Component.translatable("screen.incore.research.requirement_materials", trim(formatMaterialRequirements(selected), 42)), TEXT_MUTED),
                selectedActionRow(selected)
        );
    }

    private void populateListPanel(ScrollerView scroller) {
        scroller.viewContainer.clearAllChildren();
        List<ResearchSnapshotSupport.NodeEntry> filtered = filteredNodes();
        for (ResearchSnapshotSupport.NodeEntry node : filtered) {
            Button row = actionButton(Component.literal(trim(node.name(), 34)), 18);
            row.layout(layout -> {
                layout.widthPercent(100);
                layout.height(18);
            });
            applyResearchStateStyle(row, node, node.id().equals(selectedNodeId));
            row.setOnClick(event -> selectNode(node.id(), true));
            row.setOnServerClick(event -> selectedNodeId = node.id());
            scroller.addScrollViewChild(row);
        }
        if (filtered.isEmpty()) {
            scroller.addScrollViewChild(smallLabel(Component.translatable("screen.incore.research.no_trees"), TEXT_MUTED));
        }
    }

    private void populateGraphPanel(boolean fitToChildren) {
        if (graphView == null) {
            return;
        }
        graphView.clearAllContentChildren();
        Map<String, int[]> positions = layoutNodes();
        for (ResearchSnapshotSupport.NodeEntry node : nodesInSelectedTree()) {
            int[] targetPos = positions.get(node.id());
            if (targetPos == null) {
                continue;
            }
            for (String prerequisiteId : node.prerequisites()) {
                int[] sourcePos = positions.get(prerequisiteId);
                if (sourcePos == null) {
                    continue;
                }
                addConnection(graphView, sourcePos, targetPos);
            }
        }
        for (ResearchSnapshotSupport.NodeEntry node : nodesInSelectedTree()) {
            int[] pos = positions.get(node.id());
            if (pos == null) {
                continue;
            }
            Button nodeButton = actionButton(Component.literal(trim(node.name(), 18)), 0);
            nodeButton.layout(layout -> {
                layout.positionType(TaffyPosition.ABSOLUTE);
                layout.left(pos[0]);
                layout.top(pos[1]);
                layout.width(NODE_W);
                layout.height(NODE_H);
            });
            applyResearchStateStyle(nodeButton, node, node.id().equals(selectedNodeId));
            nodeButton.setOnClick(event -> selectNode(node.id(), false));
            nodeButton.setOnServerClick(event -> selectedNodeId = node.id());
            graphView.addContentChild(nodeButton);
        }
        if (fitToChildren) {
            pendingGraphFocus = true;
        }
    }

    private void focusGraphOnSelection(Map<String, int[]> positions) {
        if (graphView == null) {
            return;
        }
        int[] pos = positions.get(selectedNodeId);
        if (pos == null) {
            graphView.fitToChildren(24f, 0.6f);
            return;
        }
        float centerX = pos[0] + (NODE_W / 2f);
        float centerY = pos[1] + (NODE_H / 2f);
        graphView.fit(
                centerX - 280f,
                centerY - 170f,
                centerX + 280f,
                centerY + 170f,
                1.05f
        );
    }

    private int computeDepth(String nodeId, Map<String, ResearchSnapshotSupport.NodeEntry> nodeById, Map<String, Integer> depthById) {
        Integer cached = depthById.get(nodeId);
        if (cached != null) {
            return cached;
        }
        ResearchSnapshotSupport.NodeEntry node = nodeById.get(nodeId);
        if (node == null || node.prerequisites().isEmpty()) {
            depthById.put(nodeId, 0);
            return 0;
        }
        int depth = 0;
        for (String prerequisiteId : node.prerequisites()) {
            depth = Math.max(depth, computeDepth(prerequisiteId, nodeById, depthById) + 1);
        }
        depthById.put(nodeId, depth);
        return depth;
    }

    private boolean canQueue(ResearchSnapshotSupport.NodeEntry node) {
        return node != null
                && snapshot.discoveredNodeIds().contains(node.id())
                && !snapshot.completedNodeIds().contains(node.id())
                && isAllowedByControllerTier(node)
                && queuedOrCompletedNodeIds().containsAll(node.prerequisites())
                && !isQueued(node.id())
                && snapshot.stationNetworkValid()
                && snapshot.stationNetworkCount() <= 1;
    }

    private boolean isQueued(String nodeId) {
        return snapshot.researchQueue().stream().anyMatch(entry -> nodeId.equals(entry.nodeId()));
    }

    private List<String> queuedOrCompletedNodeIds() {
        List<String> satisfied = new ArrayList<>(snapshot.completedNodeIds());
        snapshot.researchQueue().stream().map(ResearchSnapshotSupport.QueueEntry::nodeId).forEach(satisfied::add);
        return satisfied;
    }

    private boolean isAllowedByControllerTier(ResearchSnapshotSupport.NodeEntry node) {
        if (node == null) {
            return false;
        }
        return switch (snapshot.controllerTier()) {
            case 0 -> false;
            case 1 -> FOUNDATIONS_CATEGORY_ID.equals(node.categoryId());
            default -> true;
        };
    }

    private Component queueActionHint(ResearchSnapshotSupport.NodeEntry node) {
        if (node == null) {
            return Component.translatable("screen.incore.research.queue_hint.none");
        }
        if (!snapshot.stationNetworkValid() || snapshot.stationNetworkCount() > 1) {
            return Component.translatable("screen.incore.research.queue_hint.network");
        }
        if (!snapshot.discoveredNodeIds().contains(node.id())) {
            return Component.translatable("screen.incore.research.queue_hint.discovery");
        }
        if (snapshot.completedNodeIds().contains(node.id())) {
            return Component.translatable("screen.incore.research.queue_hint.completed");
        }
        if (!isAllowedByControllerTier(node)) {
            return Component.translatable("screen.incore.research.queue_hint.controller_tier");
        }
        if (!queuedOrCompletedNodeIds().containsAll(node.prerequisites())) {
            return Component.translatable("screen.incore.research.queue_hint.prerequisites");
        }
        return isQueued(node.id()) ? Component.empty() : Component.translatable("screen.incore.research.queue_hint.ready");
    }

    private void applyResearchStateStyle(Button button, ResearchSnapshotSupport.NodeEntry node, boolean selected) {
        StatePalette palette = statePalette(node);
        button.buttonStyle(style -> style
                .baseTexture(RectTexture.of(palette.base()))
                .hoverTexture(RectTexture.of(palette.hover()))
                .pressedTexture(RectTexture.of(palette.pressed()))
        );
        if (selected) {
            button.style(style -> style.overlayTexture(new ColorBorderTexture(1, SELECTED_BORDER)));
        }
    }

    private StatePalette statePalette(ResearchSnapshotSupport.NodeEntry node) {
        if (node != null && snapshot.completedNodeIds().contains(node.id())) {
            return new StatePalette(STATE_COMPLETED, STATE_COMPLETED_HOVER, STATE_COMPLETED_PRESSED);
        }
        if (node != null && isQueued(node.id())) {
            return new StatePalette(STATE_QUEUED, STATE_QUEUED_HOVER, STATE_QUEUED_PRESSED);
        }
        if (canQueue(node)) {
            return new StatePalette(STATE_AVAILABLE, STATE_AVAILABLE_HOVER, STATE_AVAILABLE_PRESSED);
        }
        if (node != null && !snapshot.discoveredNodeIds().contains(node.id())) {
            return new StatePalette(STATE_UNDISCOVERED, STATE_UNDISCOVERED_HOVER, STATE_UNDISCOVERED_PRESSED);
        }
        return new StatePalette(STATE_BLOCKED, STATE_BLOCKED_HOVER, STATE_BLOCKED_PRESSED);
    }

    private Component nodeStatusLabel(ResearchSnapshotSupport.NodeEntry node) {
        if (snapshot.completedNodeIds().contains(node.id())) {
            return Component.translatable("screen.incore.research.status.completed");
        }
        if (isQueued(node.id())) {
            return Component.translatable("screen.incore.research.status.queued");
        }
        if (canQueue(node)) {
            return Component.translatable("screen.incore.research.status.ready");
        }
        if (snapshot.discoveredNodeIds().contains(node.id())) {
            return Component.translatable("screen.incore.research.status.discovered");
        }
        return Component.translatable("screen.incore.research.status.locked");
    }

    private int statusColor(ResearchSnapshotSupport.NodeEntry node) {
        if (snapshot.completedNodeIds().contains(node.id())) {
            return TEXT_OK;
        }
        if (isQueued(node.id())) {
            return ACCENT;
        }
        if (canQueue(node)) {
            return TEXT_PRIMARY;
        }
        if (snapshot.discoveredNodeIds().contains(node.id())) {
            return TEXT_SECONDARY;
        }
        return TEXT_MUTED;
    }

    private String formatModuleRequirements(ResearchSnapshotSupport.NodeEntry node) {
        if (node.requiredLogicModules().isEmpty()) {
            return "-";
        }
        return node.requiredLogicModules().stream()
                .map(req -> req.moduleTier() + " x" + req.durabilityCost())
                .reduce((left, right) -> left + ", " + right)
                .orElse("-");
    }

    private String formatMaterialRequirements(ResearchSnapshotSupport.NodeEntry node) {
        if (node.requiredResearchMaterials().isEmpty()) {
            return "-";
        }
        return node.requiredResearchMaterials().stream()
                .map(req -> req.materialId() + " x" + req.count())
                .reduce((left, right) -> left + ", " + right)
                .orElse("-");
    }

    private String treeLabel(String treeId) {
        ResearchSnapshotSupport.TreeEntry tree = snapshot.treeById().get(treeId);
        return tree == null ? treeId : tree.name();
    }

    private UIElement iconFor(@Nullable ResearchSnapshotSupport.NodeEntry node) {
        ItemStack icon = queueIcon(node);
        return new UIElement().style(style -> style.backgroundTexture(new ItemStackTexture(icon.isEmpty() ? new ItemStack(Items.BOOK) : icon)));
    }

    private ItemStack queueIcon(@Nullable ResearchSnapshotSupport.NodeEntry node) {
        if (node == null) {
            return new ItemStack(Items.BOOK);
        }
        ResearchSnapshotSupport.CategoryEntry category = snapshot.categoriesById().get(node.categoryId());
        if (category == null || category.iconId().isBlank()) {
            return new ItemStack(Items.BOOK);
        }
        ResourceLocation itemId = ResourceLocation.tryParse(category.iconId());
        if (itemId == null) {
            return new ItemStack(Items.BOOK);
        }
        Item item = BuiltInRegistries.ITEM.get(itemId);
        return item == Items.AIR ? new ItemStack(Items.BOOK) : new ItemStack(item);
    }

    private static int overallRequired(ResearchSnapshotSupport.QueueEntry entry) {
        return Math.max(1, entry.requiredRuns() * Math.max(1, entry.runTickRequired()));
    }

    private static int overallProgress(ResearchSnapshotSupport.QueueEntry entry) {
        return (entry.completedRuns() * Math.max(1, entry.runTickRequired())) + Math.max(0, entry.runTickProgress());
    }

    private static float progressRatio(ResearchSnapshotSupport.QueueEntry entry) {
        return Math.min(1f, Math.max(0f, overallProgress(entry) / (float) overallRequired(entry)));
    }

    private static Component queueStatusLabel(ResearchSnapshotSupport.QueueEntry entry) {
        String raw = entry.status();
        if (raw == null || raw.isBlank()) {
            return Component.literal("-");
        }
        String normalized = raw.replace('_', ' ').toLowerCase(Locale.ROOT);
        StringBuilder builder = new StringBuilder(normalized.length());
        boolean capitalize = true;
        for (int i = 0; i < normalized.length(); i++) {
            char c = normalized.charAt(i);
            if (capitalize && Character.isLetter(c)) {
                builder.append(Character.toUpperCase(c));
                capitalize = false;
            } else {
                builder.append(c);
            }
            if (c == ' ') {
                capitalize = true;
            }
        }
        return Component.literal(builder.toString());
    }

    private static UIElement selectorCandidate(String name) {
        return new UIElement()
                .layout(layout -> {
                    layout.widthPercent(100);
                    layout.minHeight(22);
                    layout.alignItems(AlignItems.CENTER);
                    layout.paddingHorizontal(6);
                    layout.paddingVertical(4);
                })
                .addChild(label(Component.literal(name), TEXT_PRIMARY, false));
    }

    private static UIElement surface(int fill, int border, int padding) {
        return new UIElement()
                .style(style -> {
                    style.backgroundTexture(RectTexture.of(fill));
                    style.overlayTexture(new ColorBorderTexture(1, border));
                })
                .layout(layout -> layout.paddingAll(padding));
    }

    private static UIElement queueProgressBar(ResearchSnapshotSupport.QueueEntry entry) {
        ProgressBar bar = new ProgressBar().setRange(0f, 1f);
        bar.setProgress(progressRatio(entry));
        bar.getLayout().widthPercent(100);
        bar.getLayout().height(5);
        bar.label.setDisplay(false);
        bar.barContainer.style(style -> style.backgroundTexture(RectTexture.of(QUEUE_PROGRESS_BG)));
        bar.bar.style(style -> style.backgroundTexture(RectTexture.of(QUEUE_PROGRESS_FILL)));
        return bar;
    }

    private static UIElement compactProgressBar(ResearchSnapshotSupport.QueueEntry entry) {
        UIElement root = new UIElement()
                .layout(layout -> {
                    layout.widthPercent(100);
                    layout.height(4);
                })
                .style(style -> style.backgroundTexture(RectTexture.of(QUEUE_PROGRESS_BG)));
        root.addChild(new UIElement()
                .layout(layout -> {
                    layout.widthPercent(progressRatio(entry) * 100f);
                    layout.heightPercent(100);
                })
                .style(style -> style.backgroundTexture(RectTexture.of(QUEUE_PROGRESS_FILL))));
        return root;
    }

    private static void addConnection(GraphView graph, int[] sourcePos, int[] targetPos) {
        int sourceX = sourcePos[0] + NODE_W;
        int sourceY = sourcePos[1] + NODE_H / 2;
        int targetX = targetPos[0];
        int targetY = targetPos[1] + NODE_H / 2;
        int midX = sourceX + Math.max(18, (targetX - sourceX) / 2);
        int thickness = 2;
        int color = 0xFF41586F;

        graph.addContentChild(lineSegment(
                sourceX,
                sourceY - thickness / 2,
                Math.max(1, midX - sourceX),
                thickness,
                color
        ));
        graph.addContentChild(lineSegment(
                midX - thickness / 2,
                Math.min(sourceY, targetY),
                thickness,
                Math.max(1, Math.abs(targetY - sourceY)),
                color
        ));
        graph.addContentChild(lineSegment(
                Math.min(midX, targetX),
                targetY - thickness / 2,
                Math.max(1, targetX - midX),
                thickness,
                color
        ));
    }

    private static UIElement lineSegment(int left, int top, int width, int height, int color) {
        return new UIElement()
                .layout(layout -> {
                    layout.positionType(TaffyPosition.ABSOLUTE);
                    layout.left(left);
                    layout.top(top);
                    layout.width(width);
                    layout.height(height);
                })
                .style(style -> style.backgroundTexture(RectTexture.of(color)));
    }

    private static void applyQueueItemStyle(UIElement element, boolean current, boolean dragging, boolean dropTarget) {
        int fill = dragging ? QUEUE_FILL_DRAG : (current ? QUEUE_FILL_ACTIVE : QUEUE_FILL);
        int border = dropTarget ? QUEUE_BORDER_ACTIVE : QUEUE_BORDER;
        element.style(style -> {
            style.backgroundTexture(RectTexture.of(fill));
            style.overlayTexture(new ColorBorderTexture(1, border));
        });
    }

    private static Label label(Component text, int color, boolean large) {
        Label label = new Label();
        label.setText(text);
        label.textStyle(style -> style
                .textColor(color)
                .adaptiveWidth(false)
                .textWrap(TextWrap.HIDE)
                .fontSize(large ? 10 : 8)
                .textAlignHorizontal(Horizontal.LEFT)
        );
        label.getLayout().widthPercent(100);
        return label;
    }

    private static Label sectionTitle(Component text) {
        return label(text, TEXT_PRIMARY, false);
    }

    private static Label smallLabel(Component text, int color) {
        return label(text, color, false);
    }

    private static Label inlineLabel(Component text, int color, boolean large) {
        Label label = new Label();
        label.setText(text);
        label.textStyle(style -> style
                .textColor(color)
                .adaptiveWidth(true)
                .textWrap(TextWrap.HIDE)
                .fontSize(large ? 10 : 8)
                .textAlignHorizontal(Horizontal.LEFT)
        );
        label.layout(layout -> {
            layout.widthAuto();
            layout.minWidth(0);
        });
        return label;
    }

    private static Button actionButton(Component text, float width) {
        Button button = new Button().setText(text);
        button.layout(layout -> {
            if (width > 0) {
                layout.width(width);
            } else {
                layout.widthPercent(100);
            }
            layout.alignItems(AlignItems.CENTER);
            layout.justifyContent(AlignContent.CENTER);
            layout.paddingHorizontal(6);
        });
        button.text.getLayout().widthPercent(100);
        button.text.getLayout().heightPercent(100);
        button.text.getLayout().minWidth(0);
        applyButtonStyle(button, true);
        return button;
    }

    private static void setButtonEnabled(Button button, boolean enabled) {
        button.setActive(enabled);
        applyButtonStyle(button, enabled);
    }

    private static void applyQueueButtonStyle(Button button) {
        button.textStyle(style -> style
                .textColor(TEXT_PRIMARY)
                .adaptiveWidth(false)
                .textWrap(TextWrap.HIDE)
                .textAlignHorizontal(Horizontal.CENTER)
        );
        button.buttonStyle(style -> style
                .baseTexture(RectTexture.of(QUEUE_BUTTON))
                .hoverTexture(RectTexture.of(QUEUE_BUTTON_HOVER))
                .pressedTexture(RectTexture.of(QUEUE_BUTTON_PRESSED))
        );
    }

    private static void applyButtonStyle(Button button, boolean enabled) {
        button.textStyle(style -> style
                .textColor(enabled ? TEXT_PRIMARY : TEXT_DISABLED)
                .adaptiveWidth(false)
                .textWrap(TextWrap.HIDE)
                .textAlignHorizontal(Horizontal.CENTER)
        );
        if (enabled) {
            button.buttonStyle(style -> style
                    .baseTexture(RectTexture.of(ACCENT_DIM))
                    .hoverTexture(RectTexture.of(ACCENT))
                    .pressedTexture(RectTexture.of(0xFF264156))
            );
        } else {
            button.buttonStyle(style -> style
                    .baseTexture(RectTexture.of(BUTTON_DISABLED))
                    .hoverTexture(RectTexture.of(BUTTON_DISABLED))
                    .pressedTexture(RectTexture.of(BUTTON_DISABLED_BORDER))
            );
        }
    }

    private static ScrollerView scroller() {
        ScrollerView scroller = new ScrollerView()
                .scrollerStyle(style -> style.mode(ScrollerMode.VERTICAL).horizontalScrollDisplay(ScrollDisplay.NEVER).verticalScrollDisplay(ScrollDisplay.AUTO));
        scroller.layout(layout -> {
            layout.flex(1);
            layout.widthPercent(100);
            layout.minHeight(0);
        });
        scroller.viewPort.style(style -> style.backgroundTexture(RectTexture.of(0x00000000)));
        scroller.viewContainer.layout(layout -> {
            layout.widthPercent(100);
            layout.flexDirection(FlexDirection.COLUMN);
            layout.gapAll(4);
        });
        scroller.verticalScroller.headButton.setDisplay(false);
        scroller.verticalScroller.tailButton.setDisplay(false);
        scroller.horizontalScroller.headButton.setDisplay(false);
        scroller.horizontalScroller.tailButton.setDisplay(false);
        return scroller;
    }

    private static String trim(String value, int max) {
        if (value == null || value.length() <= max) {
            return value == null ? "" : value;
        }
        return value.substring(0, Math.max(0, max - 1)) + "…";
    }

    private record QueueDrag(String nodeId, int index) {
    }

    private record StatePalette(int base, int hover, int pressed) {
    }
}
