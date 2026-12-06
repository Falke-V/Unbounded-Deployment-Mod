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
            Vars.ui.hudGroup.fill(t -> {
                t.top().left();
                t.marginTop(4f).marginLeft(4f);
                t.visible(() -> Vars.ui.hudfrag.shown && Vars.state.isGame());

                t.table(Styles.black6, liquidsTable -> {
                    liquidsTable.margin(4f);

                    liquidsTable.update(() -> {
                        CoreBuild core = Vars.player.team().core();
                        liquidsTable.visible = core != null && core.block.hasLiquids && core.liquids != null && core.liquids.currentAmount() > 0.01f;
                    });

                    for (Liquid liquid : Vars.content.liquids()) {
                        Table cell = new Table();
                        cell.image(liquid.uiIcon).size(Vars.iconSmall).padRight(3f);
                        cell.label(() -> {
                            CoreBuild core = Vars.player.team().core();
                            if (core == null || core.liquids == null) return "0";
                            return UI.formatAmount((long) core.liquids.get(liquid));
                        }).minWidth(32f).left();

                        // Добавляем каждую жидкость новой строкой (один вертикальный столбец)
                        liquidsTable.add(cell).visible(() -> {
                            CoreBuild core = Vars.player.team().core();
                            return core != null && core.block.hasLiquids && core.liquids != null && core.liquids.get(liquid) > 0.01f;
                        }).row();
                    }
                }).padLeft(215f); // Сдвиг вправо за 3 столбца предметов (становится 4-м столбцом)
            });
        });

    }
}
