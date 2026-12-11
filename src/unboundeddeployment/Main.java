package unboundeddeployment;

import arc.Core;
import arc.Events;
import arc.scene.Element;
import arc.util.Log;
import mindustry.Vars;
import mindustry.core.GameState.State;
import mindustry.game.EventType.ClientLoadEvent;
import mindustry.game.EventType.SaveWriteEvent;
import mindustry.game.EventType.SectorLaunchLoadoutEvent;
import mindustry.game.EventType.StateChangeEvent;
import mindustry.game.EventType.Trigger;
import mindustry.game.EventType.WorldLoadEvent;
import mindustry.game.Schematics;
import mindustry.mod.Mod;
import mindustry.type.Liquid;
import mindustry.type.Sector;
import mindustry.world.Block;
import mindustry.world.modules.LiquidModule;
import unboundeddeployment.content.UDBlocks;
import unboundeddeployment.content.UDUnitTypes;
import unboundeddeployment.content.blocks.UDCoreBlock;
import unboundeddeployment.content.blocks.UDCoreBlock.UDCoreBuild;
import unboundeddeployment.ui.UDBlockInventoryFragment;

public class Main extends Mod {
    private static final String TRANSIT_KEY = "ud-transit-liquids";
    private static final String TRANSIT_TARGET_KEY = "ud-transit-target";
    private static final String SECTOR_CACHE_PREFIX = "ud-sector-liq-";
    private static final String SECTOR_CLEAR_PREFIX = "ud-sector-clear-";

    private boolean pendingTransitUnload = false;
    private int transitUnloadTicks = 0;

    @Override
    public void loadContent() {
        UDUnitTypes.load();
        UDBlocks.load();
        UDBlocks.setupTechTree();
    }

    @Override
    public void init() {
        try {
            Schematics UDSchematicsManager = new Schematics() {
                @Override
                public int getMaxLaunchSize(Block block) {
                    if (block instanceof UDCoreBlock ud) {
                        return ud.schematicLimit;
                    }
                    return super.getMaxLaunchSize(block);
                }
            };
            UDSchematicsManager.load();
            Vars.schematics = UDSchematicsManager;
        } catch (Exception e) {
            Log.err("UD error replacing schematics: ", e);
        }

        Events.on(ClientLoadEvent.class, e -> {
            if (Vars.control != null && Vars.control.input != null) {
                try {
                    Element oldInv = Vars.ui.hudGroup.find("inventory");
                    if (oldInv != null) oldInv.remove();

                    UDBlockInventoryFragment customInv = new UDBlockInventoryFragment();
                    customInv.build(Vars.ui.hudGroup);

                    java.lang.reflect.Field invField = mindustry.input.InputHandler.class.getDeclaredField("inv");
                    invField.setAccessible(true);
                    invField.set(Vars.control.input, customInv);
                } catch (Exception ex) {
                    Log.err("UD error replacing inv: ", ex);
                }
            }

            if (Vars.ui != null && Vars.ui.planet != null) {
                Vars.ui.planet.shown(this::saveCurrentSectorLiquidCache);
            }
        });

        Events.on(StateChangeEvent.class, e -> {
            saveCurrentSectorLiquidCache();
            if (e.sector == State.menu) {
                UDCoreBlock.clearTeamLiquids();
            }
        });

        Events.on(SaveWriteEvent.class, e -> saveCurrentSectorLiquidCache());

        Events.on(SectorLaunchLoadoutEvent.class, e -> {
            if (e.from == null || e.loadout == null) return;

            Block coreBlock = e.loadout.findCore();
            Log.info("[UD] Launch loadout event: from=@, to=@, core=@",
                e.from.id, e.sector != null ? e.sector.id : -1, coreBlock != null ? coreBlock.name : "null");

            if (!(coreBlock instanceof UDCoreBlock targetCore) || !targetCore.hasLiquids) {
                Core.settings.remove(TRANSIT_KEY);
                Core.settings.remove(TRANSIT_TARGET_KEY);
                Core.settings.forceSave();
                return;
            }

            String serialized = "";

            // Случай 1: запуск из текущего открытого сектора
            if (Vars.state.isCampaign() && Vars.state.getSector() == e.from && Vars.player != null) {
                UDCoreBuild udCore = UDCoreBlock.findMainLiquidCore(Vars.player.team());
                if (udCore != null && udCore.liquids != null) {
                    udCore.syncLiquidsReference();
                    serialized = serializeAndClearModule(udCore.liquids);
                    Core.settings.put(SECTOR_CACHE_PREFIX + e.from.id, "");

                    // Сохраняем текущий сектор на диск, чтобы очищенные жидкости не вернулись при повторном входе
                    if (Vars.control.saves != null && Vars.control.saves.getCurrent() != null) {
                        try {
                            Vars.control.saves.getCurrent().save();
                        } catch (Exception ex) {
                            Log.err("[UD] Failed to save source sector after clearing liquids", ex);
                        }
                    }
                }
            } else {
                // Случай 2: удалённый запуск с карты планеты из другого сектора
                serialized = Core.settings.getString(SECTOR_CACHE_PREFIX + e.from.id, "");
                if (!serialized.isEmpty()) {
                    Core.settings.put(SECTOR_CACHE_PREFIX + e.from.id, "");
                    Core.settings.put(SECTOR_CLEAR_PREFIX + e.from.id, true);
                }
            }

            Log.info("[UD] Serialized transit liquids: '@'", serialized);

            if (!serialized.isEmpty()) {
                Core.settings.put(TRANSIT_KEY, serialized);
                Core.settings.put(TRANSIT_TARGET_KEY, e.sector != null ? e.sector.id : -1);
            } else {
                Core.settings.remove(TRANSIT_KEY);
                Core.settings.remove(TRANSIT_TARGET_KEY);
            }
            Core.settings.forceSave();
        });

        Events.on(WorldLoadEvent.class, e -> {
            UDCoreBlock.clearTeamLiquids();
            pendingTransitUnload = true;
            transitUnloadTicks = 0;
        });

        // Ждём фактического появления ядра игрока после генерации/высадки сектора
        Events.run(Trigger.update, () -> {
            if (!pendingTransitUnload) return;
            if (!Vars.state.isGame() || !Vars.state.isCampaign() || Vars.player == null) return;

            Sector currentSector = Vars.state.getSector();
            if (currentSector == null) return;

            transitUnloadTicks++;
            UDCoreBuild udCore = UDCoreBlock.findMainLiquidCore(Vars.player.team());

            // Ждём до 300 тиков (~5 сек), пока ядро завершит посадку на карту
            if (udCore == null || udCore.liquids == null) {
                if (transitUnloadTicks > 300) {
                    Log.info("[UD] Timed out waiting for UDCoreBuild in sector @", currentSector.id);
                    pendingTransitUnload = false;
                }
                return;
            }

            pendingTransitUnload = false;
            udCore.syncLiquidsReference();

            // 1. Очистка сектора, если из него ранее удалённо забрали жидкости
            if (Core.settings.getBool(SECTOR_CLEAR_PREFIX + currentSector.id, false)) {
                Core.settings.remove(SECTOR_CLEAR_PREFIX + currentSector.id);
                udCore.liquids.clear();
                Core.settings.forceSave();
                Log.info("[UD] Cleared remotely launched liquids from sector @", currentSector.id);
            }

            // 2. Выгрузка транзитных жидкостей в целевой сектор
            String data = Core.settings.getString(TRANSIT_KEY, "");
            int targetId = Core.settings.getInt(TRANSIT_TARGET_KEY, -1);

            if (!data.isEmpty() && (targetId == -1 || targetId == currentSector.id)) {
                Core.settings.remove(TRANSIT_KEY);
                Core.settings.remove(TRANSIT_TARGET_KEY);
                Core.settings.forceSave();

                float maxCap = udCore.getTotalLiquidCapacity();
                deserializeToModule(data, udCore.liquids, maxCap);
                Log.info("[UD] Unloaded transit liquids into sector @: '@'", currentSector.id, data);
            }

            saveCurrentSectorLiquidCache();
        });
    }

    private void saveCurrentSectorLiquidCache() {
        if (!Vars.state.isCampaign() || Vars.player == null) return;
        Sector sector = Vars.state.getSector();
        if (sector == null) return;

        UDCoreBuild udCore = UDCoreBlock.findMainLiquidCore(Vars.player.team());
        if (udCore != null && udCore.liquids != null) {
            udCore.syncLiquidsReference();
            String data = serializeModule(udCore.liquids);
            Core.settings.put(SECTOR_CACHE_PREFIX + sector.id, data);
        }
    }

    private String serializeModule(LiquidModule module) {
        StringBuilder sb = new StringBuilder();
        for (Liquid liquid : Vars.content.liquids()) {
            float amount = module.get(liquid);
            if (amount > 0.001f) {
                sb.append(liquid.name).append(':').append(amount).append(';');
            }
        }
        return sb.toString();
    }

    private String serializeAndClearModule(LiquidModule module) {
        String data = serializeModule(module);
        module.clear();
        return data;
    }

    private void deserializeToModule(String data, LiquidModule module, float maxCap) {
        for (String entry : data.split(";")) {
            if (entry.isEmpty()) continue;
            int sep = entry.indexOf(':');
            if (sep <= 0) continue;

            Liquid liquid = Vars.content.liquid(entry.substring(0, sep));
            if (liquid == null) continue;

            try {
                float amount = Float.parseFloat(entry.substring(sep + 1));
                float current = module.get(liquid);
                float toAdd = Math.min(amount, maxCap - current);
                if (toAdd > 0.001f) {
                    module.add(liquid, toAdd);
                }
            } catch (NumberFormatException ignored) {
            }
        }
    }
}
