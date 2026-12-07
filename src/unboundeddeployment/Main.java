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
import arc.scene.Element;
import unboundeddeployment.ui.UDBlockInventoryFragment;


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

        //ы


    }
}
