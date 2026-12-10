package unboundeddeployment;

import arc.Core;
import arc.Events;
import arc.scene.Element;
import arc.util.Log;
import mindustry.Vars;
import mindustry.game.EventType.ClientLoadEvent;
import mindustry.game.EventType.SectorLaunchEvent;
import mindustry.game.EventType.WorldLoadEvent;
import mindustry.game.Schematics;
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
    private static final String TRANSIT_LIQUIDS_KEY = "ud-transit-liquids";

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
            // custom schematic manager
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
            // change global schematic manager to custom
            Vars.schematics = UDSchematicsManager;

            Log.info("new scheme filter set");
        } catch (Exception e) {
            Log.err("error: ", e);
        }

        // Подмена стандартного HUD-инвентаря на кастомный с 4-м столбцом жидкостей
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

        // БАГ №2 (Шаг 1): Сохранение жидкостей в транзитный буфер при запуске в сектор
        Events.on(SectorLaunchEvent.class, e -> {
            if (Vars.player == null) return;
            LiquidModule teamLiquids = UDCoreBlock.getTeamLiquids(Vars.player.team());
            if (teamLiquids == null) return;

            StringBuilder sb = new StringBuilder();
            for (Liquid liquid : Vars.content.liquids()) {
                float amount = teamLiquids.get(liquid);
                if (amount > 0.001f) {
                    sb.append(liquid.name).append(':').append(amount).append(';');
                    // Обнуляем в секторе-отправителе, чтобы исключить дюп при возврате
                    teamLiquids.remove(liquid, amount);
                }
            }

            if (sb.length() > 0) {
                Core.settings.put(TRANSIT_LIQUIDS_KEY, sb.toString());
                Core.settings.forceSave();
            } else {
                Core.settings.remove(TRANSIT_LIQUIDS_KEY);
            }
        });

        // БАГ №2 (Шаг 2): Выгрузка жидкостей из транзитного буфера в новое ядро сектора
        Events.on(WorldLoadEvent.class, e -> {
            Core.app.post(() -> {
                String data = Core.settings.getString(TRANSIT_LIQUIDS_KEY, "");
                if (data.isEmpty()) return;

                // Очищаем буфер сразу, чтобы жидкости не начислялись повторно при перезагрузке сейва
                Core.settings.remove(TRANSIT_LIQUIDS_KEY);
                Core.settings.forceSave();

                if (!Vars.state.isCampaign() || Vars.player == null) return;

                CoreBuild core = Vars.player.team().core();
                if (core instanceof UDCoreBuild udCore && udCore.block.hasLiquids && udCore.liquids != null) {
                    float maxCap = udCore.getTotalLiquidCapacity();
                    String[] entries = data.split(";");

                    for (String entry : entries) {
                        if (entry.isEmpty()) continue;
                        int sep = entry.indexOf(':');
                        if (sep <= 0) continue;

                        String liquidName = entry.substring(0, sep);
                        Liquid liquid = Vars.content.liquid(liquidName);
                        if (liquid == null) continue;

                        try {
                            float amount = Float.parseFloat(entry.substring(sep + 1));
                            float current = udCore.liquids.get(liquid);
                            float toAdd = Math.min(amount, maxCap - current);
                            if (toAdd > 0.001f) {
                                udCore.liquids.add(liquid, toAdd);
                            }
                        } catch (NumberFormatException ignored) {
                        }
                    }
                }
            });
        });
    }
}
