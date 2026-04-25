package ozokuz.incore;

import appeng.api.AECapabilities;
import ozokuz.incore.data.ICBlockStateProvider;
import ozokuz.incore.data.ICItemModelProvider;
import ozokuz.incore.features.arena.data.ArenaCatalogManager;
import ozokuz.incore.features.arena.network.ArenaNetworking;
import ozokuz.incore.features.encounter_spawner.EncounterManager;
import ozokuz.incore.features.battlepass.BattlePassLaneManager;
import ozokuz.incore.features.battlepass.BattlePassManager;
import ozokuz.incore.features.battlepass.command.BattlePassCommands;
import ozokuz.incore.features.battlepass.network.BattlePassNetworking;
import ozokuz.incore.features.cards.CardBoosterBoxManager;
import ozokuz.incore.features.cards.CardBoosterManager;
import ozokuz.incore.features.cards.CardDeckBoxManager;
import ozokuz.incore.features.cards.CardDeckCoreManager;
import ozokuz.incore.features.cards.CardModuleManager;
import ozokuz.incore.features.cards.CardSetManager;
import ozokuz.incore.features.cards.CardSynergyManager;
import ozokuz.incore.features.cards.CardVendingMachineIntegration;
import ozokuz.incore.features.cards.command.CardCommands;
import ozokuz.incore.features.cards.network.CardNetworking;
import ozokuz.incore.features.gacha.GachaBannerManager;
import ozokuz.incore.features.gacha.GachaEventCategoryManager;
import ozokuz.incore.features.gacha.command.GachaCommands;
import ozokuz.incore.features.gacha.network.GachaNetworking;
import ozokuz.incore.features.market.MarketItemManager;
import ozokuz.incore.features.market.MarketEvents;
import ozokuz.incore.features.market.command.MarketCommands;
import ozokuz.incore.features.market.content.MarketMachineCapabilities;
import ozokuz.incore.features.market.network.MarketNetworking;
import ozokuz.incore.features.playerlevel.PlayerFeatureUnlockManager;
import ozokuz.incore.features.playerlevel.PlayerLevelRewardManager;
import ozokuz.incore.features.playerlevel.network.PlayerLevelNetworking;
import ozokuz.incore.features.numismatics.network.NumismaticsNetworking;
import ozokuz.incore.features.party.command.PartyCommands;
import ozokuz.incore.features.party.network.PartyNetworking;
import ozokuz.incore.features.research.discovery.ContinuumLootHookRegistry;
import ozokuz.incore.features.research.discovery.ContinuumReportRegistry;
import ozokuz.incore.features.research.discovery.EnvironmentReportRegistry;
import ozokuz.incore.features.research.discovery.FieldResearchRegistry;
import ozokuz.incore.features.research.command.ResearchCommands;
import ozokuz.incore.features.research.material.ResearchMaterialManager;
import ozokuz.incore.features.research.provider.ResearchProviderManager;
import ozokuz.incore.features.research.registry.ResearchRegistry;
import ozokuz.incore.features.machines.multiblock.ElectricPowerInputBlockEntity;
import ozokuz.incore.features.machines.multiblock.MultiblockIntegrationHooks;
import ozokuz.incore.features.machines.multiblock.OutputPortMode;
import ozokuz.incore.features.research.station.HybridResearchStationResourceProvider;
import ozokuz.incore.features.research.station.ResearchControllerBlockEntity;
import ozokuz.incore.features.research.station.ResearchStationMultiblockOrchestrator;
import ozokuz.incore.features.research.station.ResearchStationRuntime;
import ozokuz.incore.features.machines.multiblock.OutputPortBlockEntity;
import ozokuz.incore.features.research.station.network.StationNetworkService;
import ozokuz.incore.features.roguelike.command.RoguelikeCommands;
import ozokuz.incore.features.roguelike.data.DungeonModifierManager;
import ozokuz.incore.features.roguelike.data.AltarOfferingManager;
import ozokuz.incore.features.roguelike.data.DungeonObjectiveManager;
import ozokuz.incore.features.roguelike.data.DungeonSocketManager;
import ozokuz.incore.features.roguelike.data.DungeonThemeManager;
import ozokuz.incore.features.roguelike.network.RoguelikeNetworking;
import ozokuz.incore.features.entropy.command.EntropyCommands;
import ozokuz.incore.features.entropy.network.EntropyNetworking;
import ozokuz.incore.features.shop.ShopCategoryManager;
import ozokuz.incore.features.shop.ShopBootstrap;
import ozokuz.incore.features.shop.ShopOfferManager;
import ozokuz.incore.features.shop.ShopTabManager;
import ozokuz.incore.features.shop.command.ShopCommands;
import ozokuz.incore.features.shop.network.ShopNetworking;
import ozokuz.incore.features.status.network.PlayerStatusNetworking;
import ozokuz.incore.features.surfaceore.network.SurfaceOreNetworking;
import ozokuz.incore.features.tasks.TaskDataManager;
import ozokuz.incore.features.tasks.command.TaskCommands;
import ozokuz.incore.features.tasks.network.TaskNetworking;
import com.simibubi.create.api.stress.BlockStressValues;
import ozokuz.incore.features.vendingmachine.VendingMachineBootstrap;
import ozokuz.incore.features.vendingmachine.VendingMachineOfferManager;
import ozokuz.incore.features.vendingmachine.network.VendingMachineNetworking;
import ozokuz.incore.integration.ldlib.ui.INCorePlayerUiRegistry;
import ozokuz.incore.integration.ldlib.ui.RequestOpenIncoreUiPayload;
import ozokuz.incore.integration.ldlib.ui.RequestBackIncoreUiPayload;
import ozokuz.incore.integration.ldlib.ui.RequestPushIncoreUiPayload;
import ozokuz.incore.integration.ldlib.ui.research.ResearchTreeCancelPayload;
import ozokuz.incore.integration.ldlib.ui.research.ResearchTreeReorderQueuePayload;
import ozokuz.incore.integration.ldlib.ui.research.ResearchTreeQueuePayload;
import net.minecraft.data.DataGenerator;
import net.minecraft.data.PackOutput;
import net.neoforged.neoforge.network.event.RegisterPayloadHandlersEvent;
import net.neoforged.fml.event.lifecycle.FMLCommonSetupEvent;
import net.neoforged.neoforge.capabilities.Capabilities;
import net.neoforged.neoforge.capabilities.RegisterCapabilitiesEvent;
import net.neoforged.neoforge.common.data.ExistingFileHelper;
import net.neoforged.neoforge.data.event.GatherDataEvent;
import net.neoforged.neoforge.event.AddReloadListenerEvent;
import org.slf4j.Logger;

import com.mojang.logging.LogUtils;

import net.neoforged.bus.api.IEventBus;
import net.neoforged.bus.api.SubscribeEvent;
import net.neoforged.fml.common.Mod;
import net.neoforged.fml.config.ModConfig;
import net.neoforged.fml.ModContainer;
import net.neoforged.neoforge.common.NeoForge;

@Mod(INCore.MODID)
public class INCore {
    public static final String MODID = "incore";
    public static final Logger LOGGER = LogUtils.getLogger();
    private static final HybridResearchStationResourceProvider HYBRID_RESEARCH_PROVIDER = new HybridResearchStationResourceProvider();

    public INCore(IEventBus modEventBus, ModContainer modContainer) {
        Registration.register(modEventBus);
        INCorePlayerUiRegistry.registerAll();
        modEventBus.register(this);
        modEventBus.addListener(EntropyNetworking::registerPayloads);
        modEventBus.addListener(GachaNetworking::registerPayloads);
        modEventBus.addListener(PlayerLevelNetworking::registerPayloads);
        modEventBus.addListener(TaskNetworking::registerPayloads);
        modEventBus.addListener(BattlePassNetworking::registerPayloads);
        modEventBus.addListener(ArenaNetworking::registerPayloads);
        modEventBus.addListener(this::registerCapabilities);
        modEventBus.addListener(CardNetworking::registerPayloads);
        modEventBus.addListener(VendingMachineNetworking::registerPayloads);
        modEventBus.addListener(PlayerStatusNetworking::registerPayloads);
        modEventBus.addListener(SurfaceOreNetworking::registerPayloads);
        modEventBus.addListener(INCore::registerLdLibUiPayloads);

        VendingMachineBootstrap.initialize();
        CardVendingMachineIntegration.initialize();
        ShopBootstrap.initialize();
        modEventBus.addListener(NumismaticsNetworking::registerPayloads);
        modEventBus.addListener(MarketNetworking::registerPayloads);
        modEventBus.addListener(ShopNetworking::registerPayloads);
        modEventBus.addListener(PartyNetworking::registerPayloads);
        modEventBus.addListener(RoguelikeNetworking::registerPayloads);
        modEventBus.addListener(MarketMachineCapabilities::registerCapabilities);

        NeoForge.EVENT_BUS.addListener(this::onReloadListener);
        NeoForge.EVENT_BUS.addListener(EntropyCommands::register);
        NeoForge.EVENT_BUS.addListener(GachaCommands::register);
        NeoForge.EVENT_BUS.addListener(TaskCommands::register);
        NeoForge.EVENT_BUS.addListener(BattlePassCommands::register);
        NeoForge.EVENT_BUS.addListener(ResearchCommands::register);
        NeoForge.EVENT_BUS.addListener(RoguelikeCommands::register);
        NeoForge.EVENT_BUS.addListener(CardCommands::register);
        NeoForge.EVENT_BUS.addListener(MarketCommands::register);
        NeoForge.EVENT_BUS.addListener(ShopCommands::register);
        NeoForge.EVENT_BUS.addListener(PartyCommands::register);
        NeoForge.EVENT_BUS.addListener(MarketEvents::onServerTick);

        modContainer.registerConfig(ModConfig.Type.COMMON, Config.SPEC);
    }

    private static void registerLdLibUiPayloads(RegisterPayloadHandlersEvent event) {
        event.registrar("1")
                .playToServer(
                RequestOpenIncoreUiPayload.TYPE,
                RequestOpenIncoreUiPayload.STREAM_CODEC,
                RequestOpenIncoreUiPayload::handle
                )
                .playToServer(
                        RequestPushIncoreUiPayload.TYPE,
                        RequestPushIncoreUiPayload.STREAM_CODEC,
                        RequestPushIncoreUiPayload::handle
                )
                .playToServer(
                        RequestBackIncoreUiPayload.TYPE,
                        RequestBackIncoreUiPayload.STREAM_CODEC,
                        RequestBackIncoreUiPayload::handle
                )
                .playToServer(
                        ResearchTreeCancelPayload.TYPE,
                        ResearchTreeCancelPayload.STREAM_CODEC,
                        ResearchTreeCancelPayload::handle
                )
                .playToServer(
                        ResearchTreeQueuePayload.TYPE,
                        ResearchTreeQueuePayload.STREAM_CODEC,
                        ResearchTreeQueuePayload::handle
                )
                .playToServer(
                        ResearchTreeReorderQueuePayload.TYPE,
                        ResearchTreeReorderQueuePayload.STREAM_CODEC,
                        ResearchTreeReorderQueuePayload::handle
                );
    }

    @SubscribeEvent
    private void commonSetup(FMLCommonSetupEvent event) {
        event.enqueueWork(() -> {
            ResearchProviderManager.setResearchPowerProvider(HYBRID_RESEARCH_PROVIDER);
            ResearchProviderManager.setLogicModuleProvider(HYBRID_RESEARCH_PROVIDER);
            ResearchProviderManager.setResearchMaterialProvider(HYBRID_RESEARCH_PROVIDER);
            MultiblockIntegrationHooks.setTopologyChangedHook((level, pos) -> {
                ResearchStationMultiblockOrchestrator.onBlockChanged(level, pos);
                StationNetworkService.onTopologyChanged(level);
            });
            MultiblockIntegrationHooks.setOutputModeChangedHook((port, mode) -> {
                if (mode != OutputPortMode.DRIVE) {
                    return;
                }
                if (port.controllerPos() == null || port.getLevel() == null) {
                    return;
                }
                if (port.getLevel().getBlockEntity(port.controllerPos()) instanceof ResearchControllerBlockEntity controller) {
                    ResearchStationRuntime.flushDriveOutput(controller);
                }
            });
            MultiblockIntegrationHooks.setStationTierResolver((level, controllerPos) -> {
                if (level.getBlockEntity(controllerPos) instanceof ResearchControllerBlockEntity controller) {
                    return controller.stationTier();
                }
                return 1;
            });
        });
        event.enqueueWork(() -> {
            BlockStressValues.IMPACTS.register(Registration.SHIPMENT_TERMINAL_BLOCK.get(), () -> 1024.0D);
            BlockStressValues.IMPACTS.register(Registration.MARKET_AUTOTRADER_BLOCK.get(), () -> 1024.0D);
            BlockStressValues.IMPACTS.register(Registration.MECHANICAL_POWER_INPUT_BLOCK.get(), () -> Config.MECHANICAL_INPUT_STRESS_IMPACT.get().doubleValue());
        });
    }

    @SubscribeEvent
    private void registerCapabilities(RegisterCapabilitiesEvent event) {
        event.registerBlockEntity(
                Capabilities.EnergyStorage.BLOCK,
                Registration.ELECTRIC_POWER_INPUT_BE.get(),
                ElectricPowerInputBlockEntity::getEnergyStorage
        );
        event.registerBlockEntity(
                Capabilities.ItemHandler.BLOCK,
                Registration.LOGIC_HOUSING_BE.get(),
                (blockEntity, side) -> blockEntity.automationView(side)
        );
        event.registerBlockEntity(
                Capabilities.ItemHandler.BLOCK,
                Registration.RESEARCH_DRIVE_BE.get(),
                (blockEntity, side) -> blockEntity.automationView(side)
        );
        event.registerBlockEntity(
                Capabilities.ItemHandler.BLOCK,
                Registration.ORCHESTRATION_DRIVE_BE.get(),
                (blockEntity, side) -> blockEntity.automationView(side)
        );
        event.registerBlockEntity(
                Capabilities.ItemHandler.BLOCK,
                Registration.MATERIAL_STORAGE_BE.get(),
                (blockEntity, side) -> blockEntity.automationView(side)
        );
        event.registerBlockEntity(
                Capabilities.ItemHandler.BLOCK,
                Registration.AUGMENTER_BE.get(),
                (blockEntity, side) -> blockEntity.automationView(side)
        );
        event.registerBlockEntity(
                Capabilities.ItemHandler.BLOCK,
                Registration.WIRELESS_LINK_BE.get(),
                (blockEntity, side) -> blockEntity.automationView(side)
        );
        event.registerBlockEntity(
                Capabilities.ItemHandler.BLOCK,
                Registration.OUTPUT_PORT_BE.get(),
                OutputPortBlockEntity::frontExtractView
        );
        event.registerBlockEntity(
                Capabilities.ItemHandler.BLOCK,
                Registration.DUNGEON_ALTAR_AUTOMATOR_BE.get(),
                (be, side) -> be.itemHandler()
        );
        event.registerBlockEntity(
                AECapabilities.IN_WORLD_GRID_NODE_HOST,
                Registration.MARKET_TERMINAL_ME_BE.get(),
                (be, context) -> be
        );
        event.registerBlockEntity(
                AECapabilities.IN_WORLD_GRID_NODE_HOST,
                Registration.DUNGEON_ALTAR_AUTOMATOR_BE.get(),
                (be, context) -> be
        );
    }

    @SubscribeEvent
    public void data(GatherDataEvent e) {
        DataGenerator generator = e.getGenerator();
        PackOutput output = generator.getPackOutput();
        ExistingFileHelper existingFileHelper = e.getExistingFileHelper();

        generator.addProvider(e.includeClient(), new ICBlockStateProvider(output, existingFileHelper));
        generator.addProvider(e.includeClient(), new ICItemModelProvider(output, existingFileHelper));
    }

    public void onReloadListener(AddReloadListenerEvent event) {
        event.addListener(new EncounterManager());
        event.addListener(new GachaBannerManager());
        event.addListener(new GachaEventCategoryManager());
        event.addListener(new PlayerFeatureUnlockManager());
        event.addListener(new PlayerLevelRewardManager());
        event.addListener(new TaskDataManager());
        event.addListener(new BattlePassLaneManager());
        event.addListener(new BattlePassManager());
        event.addListener(new ResearchRegistry());
        event.addListener(new ResearchMaterialManager());
        event.addListener(new FieldResearchRegistry());
        event.addListener(new EnvironmentReportRegistry());
        event.addListener(new ContinuumReportRegistry());
        event.addListener(new ContinuumLootHookRegistry());
        event.addListener(new AltarOfferingManager());
        event.addListener(new DungeonThemeManager());
        event.addListener(new DungeonSocketManager());
        event.addListener(new DungeonObjectiveManager());
        event.addListener(new DungeonModifierManager());
        event.addListener(new ArenaCatalogManager());
        event.addListener(new CardSetManager());
        event.addListener(new CardModuleManager());
        event.addListener(new CardBoosterManager());
        event.addListener(new CardBoosterBoxManager());
        event.addListener(new CardDeckCoreManager());
        event.addListener(new CardDeckBoxManager());
        event.addListener(new CardSynergyManager());
        event.addListener(new VendingMachineOfferManager());
        event.addListener(new MarketItemManager());
        event.addListener(new ShopCategoryManager());
        event.addListener(new ShopTabManager());
        event.addListener(new ShopOfferManager());
    }
}
