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
                Table liquidsCol = new Table();
                liquidsCol.top().left();

                for (Liquid liquid : Vars.content.liquids()) {
                    liquidsCol.stack(
                        new Table(o -> {
                            o.left();
                            o.add(new arc.scene.ui.Image(liquid.uiIcon)).size(Vars.iconMed).scaling(arc.util.Scaling.fit);
                        }),
                        new Table(t -> {
                            t.left().bottom();
                            t.add(new arc.scene.ui.Label(() -> {
                                CoreBuild core = Vars.player.team().core();
                                return (core == null || core.liquids == null) ? "0" : UI.formatAmount((long) core.liquids.get(liquid));
                            })).style(Styles.outlineLabel).fontScale(0.85f);
                            t.pack();
                        })
                    ).padRight(3f).padBottom(3f).visible(() -> {
                        CoreBuild core = Vars.player.team().core();
                        return core != null && core.block.hasLiquids && core.liquids != null && core.liquids.get(liquid) > 0.01f;
                    });
                    liquidsCol.row();
                }

                if (coreItems.parent instanceof Table) {
                    Table parent = (Table) coreItems.parent;
                    arc.scene.ui.layout.Cell<?> cell = parent.getCell(coreItems);
                    if (cell != null) {
                        Table wrapper = new Table();
                        wrapper.top().left();
                        wrapper.add(coreItems).top().left();
                        wrapper.add(liquidsCol).top().left().padLeft(4f);
                        cell.setElement(wrapper);
                    }
                }
            });
        });


    }
}
