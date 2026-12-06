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
            // Запускаем проверку каждый кадр через Events.run(Trigger.update), чтобы она НЕ стиралась при coreItems.rebuild()
            arc.struct.ObjectSet<Liquid> usedLiquids = new arc.struct.ObjectSet<>();

            Events.run(mindustry.game.EventType.Trigger.update, () -> {
                if (!Vars.state.isGame() || Vars.ui.hudfrag == null || Vars.ui.hudfrag.coreItems == null) {
                    usedLiquids.clear();
                    return;
                }

                mindustry.ui.CoreItemsDisplay display = Vars.ui.hudfrag.coreItems;
                CoreBuild core = Vars.player.team().core();

                // Если в ядре появилась новая жидкость — запоминаем её и просим перерисовать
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

                // Если есть жидкости, но в display их еще нет (после родного rebuild()) — дописываем в конец!
                if (usedLiquids.size > 0 && (addedNew || display.find("ud-liquid-mark") == null)) {
                    // Удаляем старые ячейки жидкостей, если они были (на случай addedNew)
                    arc.scene.Element old;
                    while ((old = display.find("ud-liquid-mark")) != null) {
                        old.remove();
                    }

                    display.background(Styles.black6);
                    display.margin(4);

                    // Считаем сколько предметов уже отрисовано (по 2 элемента на предмет: картинка + текст)
                    int i = display.getChildren().size / 2;

                    for (Liquid liquid : Vars.content.liquids()) {
                        if (usedLiquids.contains(liquid)) {
                            if (i > 0 && i % 3 == 0) { // На мобильном экране (как на скриншоте) 3 столбца
                                display.row();
                            }

                            arc.scene.ui.Image img = display.image(liquid.uiIcon).size(Vars.iconSmall).padRight(3)
                                .tooltip(t -> t.background(Styles.black6).margin(4f).add(liquid.localizedName).style(Styles.outlineLabel)).get();
                            img.name = "ud-liquid-mark";

                            arc.scene.ui.Label lbl = display.label(() -> {
                                CoreBuild c = Vars.player.team().core();
                                return (c == null || c.liquids == null) ? "0" : UI.formatAmount((long) c.liquids.get(liquid));
                            }).padRight(3).minWidth(52f).left()
                              .tooltip(t -> t.background(Styles.black6).margin(4f).label(() -> {
                                  CoreBuild c = Vars.player.team().core();
                                  return (c == null || c.liquids == null) ? "0" : (int) c.liquids.get(liquid) + "";
                              }).style(Styles.outlineLabel)).get();
                            lbl.name = "ud-liquid-mark";

                            i++;
                        }
                    }
                }
            });
        });


        //ы


    }
}
