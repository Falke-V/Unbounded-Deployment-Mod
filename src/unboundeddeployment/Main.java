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
                replaceCoreDisplay(Vars.ui.hudGroup);
            });
        });



        //ы


    }
    private void replaceCoreDisplay(arc.scene.Group group) {
        if (group == null) return;
        for (arc.scene.Element child : group.getChildren().toArray()) {
            if (child instanceof mindustry.ui.CoreItemsDisplay && !(child instanceof unboundeddeployment.ui.UDCoreItemsDisplay)) {
                unboundeddeployment.ui.UDCoreItemsDisplay custom = new unboundeddeployment.ui.UDCoreItemsDisplay();
                if (group instanceof Table) {
                    arc.scene.ui.layout.Cell<?> cell = ((Table) group).getCell(child);
                    if (cell != null) {
                        cell.setElement(custom);
                    }
                } else {
                    int idx = group.getChildren().indexOf(child, true);
                    child.remove();
                    group.addChildAt(idx, custom);
                }
                if (Vars.ui.hudfrag != null && Vars.ui.hudfrag.coreItems == child) {
                    Vars.ui.hudfrag.coreItems = custom;
                }
            } else if (child instanceof arc.scene.Group) {
                replaceCoreDisplay((arc.scene.Group) child);
            }
        }
    }

}
