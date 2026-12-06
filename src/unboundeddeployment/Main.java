package unboundeddeployment;

import arc.Core;
import arc.util.Log;
import mindustry.Vars;
import mindustry.game.Schematics;
import mindustry.mod.Mod;
import mindustry.world.Block;
import unboundeddeployment.content.*;
import unboundeddeployment.content.blocks.*;
import arc.Events;
import arc.scene.ui.layout.Table;
import mindustry.core.UI;
import mindustry.game.EventType.ClientLoadEvent;
import mindustry.type.Liquid;
import mindustry.ui.Styles;
import mindustry.world.blocks.storage.CoreBlock.CoreBuild;


public class Main extends Mod {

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


        //ы
        
                    
                Events.on(ClientLoadEvent.class, e -> {
            arc.struct.ObjectSet<Liquid> usedLiquids = new arc.struct.ObjectSet<>();

            Events.run(mindustry.game.EventType.Trigger.update, () -> {
                if (!Vars.state.isGame() || Vars.ui.hudGroup == null) {
                    usedLiquids.clear();
                    return;
                }

                CoreBuild core = Vars.player.team().core();
                boolean addedNew = false;

                if (core != null && core.block.hasLiquids && core.liquids != null) {
                    for (Liquid liquid : Vars.content.liquids()) {
                        if (core.liquids.get(liquid) > 0.01f && usedLiquids.add(liquid)) {
                            addedNew = true;
                        }
                    }
                } else if (usedLiquids.size > 0) {
                    usedLiquids.clear();
                }

                // Ищем на экране реальную таблицу ресурсов (работает и на мобильном PlacementFragment, и на ПК)
                Table targetTable = findCoreResourcesTable(Vars.ui.hudGroup);
                if (targetTable == null) return;

                if (usedLiquids.size > 0 && (addedNew || targetTable.find("ud-liquid-mark") == null)) {
                    arc.scene.Element old;
                    while ((old = targetTable.find("ud-liquid-mark")) != null) {
                        old.remove();
                    }

                    // На мобильном экране в сетке 3 столбца (6 элементов на строку), на ПК — 4 столбца (8 элементов)
                    int cols = Vars.mobile ? 3 : 4;
                    int i = targetTable.getCells().size / 2;

                    for (Liquid liquid : Vars.content.liquids()) {
                        if (usedLiquids.contains(liquid)) {
                            if (i > 0 && i % cols == 0) {
                                targetTable.row();
                            }

                            arc.scene.ui.Image img = targetTable.image(liquid.uiIcon).size(Vars.iconSmall).padRight(3).get();
                            img.name = "ud-liquid-mark";

                            arc.scene.ui.Label lbl = targetTable.label(() -> {
                                CoreBuild c = Vars.player.team().core();
                                return (c == null || c.liquids == null) ? "0" : UI.formatAmount((long) c.liquids.get(liquid));
                            }).padRight(3).minWidth(52f).left().get();
                            lbl.name = "ud-liquid-mark";

                            i++;
                        }
                    }
                    targetTable.invalidateHierarchy();
                } else if (usedLiquids.size == 0 && targetTable.find("ud-liquid-mark") != null) {
                    arc.scene.Element old;
                    while ((old = targetTable.find("ud-liquid-mark")) != null) {
                        old.remove();
                    }
                    targetTable.invalidateHierarchy();
                }
            });
        });




        //ы


    }

    
        private Table findCoreResourcesTable(arc.scene.Group group) {
        if (group == null) return null;
        if (group instanceof Table) {
            Table t = (Table) group;
            // Проверяем, содержит ли эта таблица напрямую иконку меди (так мы безошибочно найдем сетку ресурсов ядра)
            for (arc.scene.Element child : t.getChildren()) {
                if (child instanceof arc.scene.ui.Image) {
                    arc.scene.style.Drawable d = ((arc.scene.ui.Image) child).getDrawable();
                    if (d instanceof arc.scene.style.TextureRegionDrawable &&
                        ((arc.scene.style.TextureRegionDrawable) d).getRegion() == mindustry.content.Items.copper.uiIcon) {
                        return t;
                    }
                }
            }
        }
        for (arc.scene.Element child : group.getChildren()) {
            if (child instanceof arc.scene.Group) {
                Table found = findCoreResourcesTable((arc.scene.Group) child);
                if (found != null) return found;
            }
        }
        return null;
    }

    

}
