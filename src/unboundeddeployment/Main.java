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
            Core.app.post(() -> {
                if (Vars.ui.hudfrag == null || Vars.ui.hudfrag.coreItems == null) return;

                Table coreItems = Vars.ui.hudfrag.coreItems;

                coreItems.update(() -> {
                    CoreBuild core = Vars.player.team().core();
                    if (core == null || !core.block.hasLiquids || core.liquids == null || core.liquids.currentAmount() <= 0.01f) return;

                    // Находим внутреннюю таблицу с предметами внутри CoreItemsDisplay
                    Table inner = coreItems;
                    if (coreItems.getChildren().size > 0 && coreItems.getChildren().first() instanceof Table) {
                        inner = (Table) coreItems.getChildren().first();
                    }

                    // Проверяем, не добавили ли мы уже метку "ud-liquids-added" в текущую сборку таблицы
                    if (inner.find("ud-liquids-added") != null) return;

                    // Считаем сколько ячеек предметов уже есть, чтобы продолжить сетку ровно по 3 в ряд
                    int count = inner.getCells().size;

                    for (Liquid liquid : Vars.content.liquids()) {
                        if (core.liquids.get(liquid) > 0.01f) {
                            if (count > 0 && count % 3 == 0) {
                                inner.row();
                            }

                            arc.scene.ui.layout.Stack stack = inner.stack(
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
                            ).padRight(3f).padBottom(3f).get();

                            stack.name = "ud-liquids-added";
                            count++;
                        }
                    }
                });
            });
        });

        //ы


    }
}
