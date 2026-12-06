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


                    Events.on(ClientLoadEvent.class, e -> {
            Core.app.post(() -> {
                if (Vars.ui.hudfrag == null || Vars.ui.hudfrag.coreItems == null) return;

                Table coreItems = Vars.ui.hudfrag.coreItems;
                // Отдельная таблица под жидкости в стиле стандартного списка (3 столбца)
                Table liquidsTable = new Table();
                liquidsTable.left();

                // Храним ссылку, чтобы добавлять жидкости в конец coreItems каждый раз после его перестройки (rebuild)
                coreItems.update(() -> {
                    CoreBuild core = Vars.player.team().core();
                    boolean hasAny = core != null && core.block.hasLiquids && core.liquids != null && core.liquids.currentAmount() > 0.01f;

                    // Если жидкости есть, но наша таблица еще не в конце coreItems (после родного rebuild) — добавляем её
                    if (hasAny && liquidsTable.parent != coreItems) {
                        liquidsTable.clearChildren();
                        int i = 0;
                        for (Liquid liquid : Vars.content.liquids()) {
                            if (core.liquids.get(liquid) > 0.01f) {
                                liquidsTable.stack(
                                    new Table(o -> {
                                        o.left();
                                        o.add(new arc.scene.ui.Image(liquid.uiIcon)).size(Vars.iconMed).scaling(arc.util.Scaling.fit);
                                    }),
                                    new Table(t -> {
                                        t.left().bottom();
                                        t.add(new arc.scene.ui.Label(() -> {
                                            CoreBuild c = Vars.player.team().core();
                                            return (c == null || c.liquids == null) ? "0" : UI.formatAmount((long) c.liquids.get(liquid));
                                        })).style(Styles.outlineLabel).fontScale(0.85f);
                                        t.pack();
                                    })
                                ).padRight(3f).padBottom(3f);

                                if (++i % 3 == 0) liquidsTable.row();
                            }
                        }
                        coreItems.row();
                        coreItems.add(liquidsTable).colspan(3).left();
                    } else if (!hasAny && liquidsTable.parent == coreItems) {
                        // Если жидкостей больше нет — убираем таблицу
                        liquidsTable.remove();
                    }
                });
            });
        });



    }
}
