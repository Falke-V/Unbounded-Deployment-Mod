package unboundeddeployment;

import arc.Core;
import arc.Events;
import arc.scene.Element;
import arc.util.Log;
import mindustry.Vars;
import mindustry.game.EventType.ClientLoadEvent;
import mindustry.game.EventType.SectorLaunchLoadoutEvent;
import mindustry.game.EventType.StateChangeEvent;
import mindustry.game.EventType.WorldLoadEvent;
import mindustry.game.Schematics;
import mindustry.game.Sector;
import mindustry.mod.Mod;
import mindustry.type.Liquid;
import mindustry.world.Block;
import mindustry.world.blocks.storage.CoreBlock.CoreBuild;
import mindustry.world.modules.LiquidModule;
import unboundeddeployment.content.UDBlocks;
import unboundeddeployment.content.UDUnitTypes;
import unboundeddeployment.content.blocks.UDCoreBlock;
import unboundeddeployment.content.blocks.UDCoreBlock.UDCoreBuild;
import unboundeddeployment.ui.UDBlockInventoryFragment;

public class Main extends Mod {
    private static final String TRANSIT_KEY = "ud-transit-liquids";
    private static final String SECTOR_CACHE_PREFIX = "ud-sector-liq-";
    private static final String SECTOR_CLEAR_PREFIX = "ud-sector-clear-";

    @Override
    public void loadContent() {
        UDUnitTypes.load();
        UDBlocks.load();

        // for testing comment
        UDBlocks.setupTechTree();
    }

    @Override
    public void init() {
        try {
            Schematics UDSchematicsManager = new Schematics() {
                @Override
                public int getMaxLaunchSize(Block block) {
                    if (block instanceof UDCoreBlock) {
                        return ((UDCoreBlock) block).schematicLimit;
                    }
                    return super.getMaxLaunchSize(block);
                }
            };

            UDSchematicsManager.load();
            Vars.schematics = UDSchematicsManager;
            Log.info("new scheme filter set");
        } catch (Exception e) {
            Log.err("error: ", e);
        }

        // Подмена стандартного HUD-инвентаря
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
                    Log.err("error replacing inv: ", ex);
                }
            }
        });

        // Кэшируем жидкости активного сектора при паузе или выходе в меню/на карту планеты
        Events.on(StateChangeEvent.class, e -> {
            saveCurrentSectorLiquidCache();
        });

        // Перехват запуска в новый сектор (работает и из сектора, и с карты планеты в v160+)
        Events.on(SectorLaunchLoadoutEvent.class, e -> {
            if (e.from == null || e.loadout == null) return;

            // Если целевое ядро высадки не поддерживает жидкости — ничего не переносим
            if (!(e.loadout.core() instanceof UDCoreBlock targetCore) || !targetCore.hasLiquids) {
                Core.settings.remove(TRANSIT_KEY);
                return;
            }

            String serialized = "";

            // Случай 1: запускаем прямо из активного сектора
            if (Vars.state.isCampaign() && Vars.state.getSector() == e.from && Vars.player != null) {
                CoreBuild core = Vars.player.team().core();
                if (core instanceof UDCoreBuild udCore && udCore.liquids != null) {
                    serialized = serializeAndClearModule(udCore.liquids);
                    Core.settings.put(SECTOR_CACHE_PREFIX + e.from.id, "");
                }
            } else {
                // Случай 2: запускаем с карты планеты из другого сектора
                serialized = Core.settings.getString(SECTOR_CACHE_PREFIX + e.from.id, "");
                if (!serialized.isEmpty()) {
                    Core.settings.put(SECTOR_CACHE_PREFIX + e.from.id, "");
                    Core.settings.put(SECTOR_CLEAR_PREFIX + e.from.id, true);
                }
            }

            if (!serialized.isEmpty()) {
                Core.settings.put(TRANSIT_KEY, serialized);
            } else {
                Core.settings.remove(TRANSIT_KEY);
            }
            Core.settings.forceSave();
        });

        // При загрузке сектора: 1) очищаем сектор, если из него ранее удалённо забрали жидкости;
        // 2) загружаем транзитные жидкости в новое ядро
        Events.on(WorldLoadEvent.class, e -> {
            Core.app.post(() -> {
                if (!Vars.state.isCampaign() || Vars.player == null) return;
                Sector currentSector = Vars.state.getSector();
                if (currentSector == null) return;

                CoreBuild core = Vars.player.team().core();
                if (!(core instanceof UDCoreBuild udCore) || !udCore.block.hasLiquids || udCore.liquids == null) {
                    Core.settings.remove(TRANSIT_KEY);
                    return;
                }

                // 1. Если из этого сектора ранее забрали жидкости при удалённом запуске — обнуляем их
                if (Core.settings.getBool(SECTOR_CLEAR_PREFIX + currentSector.id, false)) {
                    Core.settings.remove(SECTOR_CLEAR_PREFIX + currentSector.id);
                    udCore.liquids.clear();
                    Core.settings.forceSave();
                }

                // 2. Заливаем транзитные жидкости из запуска
                String data = Core.settings.getString(TRANSIT_KEY, "");
                if (!data.isEmpty()) {
                    Core.settings.remove(TRANSIT_KEY);
                    Core.settings.forceSave();

                    float maxCap = udCore.getTotalLiquidCapacity();
                    deserializeToModule(data, udCore.liquids, maxCap);
                }

                saveCurrentSectorLiquidCache();
            });
        });
    }

    private void saveCurrentSectorLiquidCache() {
        if (!Vars.state.isCampaign() || Vars.player == null) return;
        Sector sector = Vars.state.getSector();
        if (sector == null) return;

        CoreBuild core = Vars.player.team().core();
        if (core instanceof UDCoreBuild udCore && udCore.block.hasLiquids && udCore.liquids != null) {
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
