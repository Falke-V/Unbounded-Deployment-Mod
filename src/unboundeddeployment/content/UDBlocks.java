package unboundeddeployment.content;

import mindustry.type.Category;
import mindustry.type.ItemStack;
import mindustry.content.Items;
import mindustry.content.Blocks;
import mindustry.content.UnitTypes;
import mindustry.content.TechTree;
import mindustry.content.Planets;
import mindustry.world.Block;
import unboundeddeployment.content.blocks.UDCoreBlock;
import unboundeddeployment.content.UDUnitTypes;
import unboundeddeployment.content.blocks.LiquidUnloader;
import mindustry.world.blocks.payloads.PayloadConveyor;
import mindustry.world.blocks.payloads.PayloadRouter;
import mindustry.world.blocks.distribution.Router;


public class UDBlocks {
    public static Block coreCentrum, coreQuark, liquidUnloader, largePayloadConveyor, largePayloadRouter,peakRouter;

    public static void load() {
        coreCentrum = new UDCoreBlock("core-centrum") {{
            // to be changed, for testing comment
            requirements(Category.effect, ItemStack.with(
                Items.copper, 8000,
                Items.lead, 8000, 
                Items.silicon, 6500, 
                Items.thorium, 6500, 
                Items.phaseFabric, 6500, 
                Items.surgeAlloy, 6500));

            // for testing uncomment
            // requirements(Category.effect, new ItemStack[0]);

            unitType = UDUnitTypes.delta;
            size = 5;
            health = 6000;
            itemCapacity = 15000;
            thrusterLength = 40/4f;

            unitCapModifier = 28;
            shownPlanets.add(Planets.serpulo);

            // main new mechanic parameter
            ((UDCoreBlock)this).schematicLimit = 17; 

            // for testing comment
            // researchCostMultiplier = 4f;
            
            // for testing uncomment
            // alwaysUnlocked = true;
        }};
        
        coreQuark = new UDCoreBlock("core-quark") {{
            // Shadow-neo-neo time
            requirements(Category.effect, ItemStack.with(
                Items.copper, 10000,
                Items.lead, 10000, 
                Items.silicon, 10000, 
                Items.thorium, 10000, 
                Items.plastanium, 10000, 
                Items.phaseFabric, 10000, 
                Items.surgeAlloy, 10000));

            unitType = UDUnitTypes.omega;
            size = 6;
            health = 8000;
            itemCapacity = 18000;
            thrusterLength = 40/4f;

            unitCapModifier = 32;
            shownPlanets.add(Planets.serpulo);

            ((UDCoreBlock)this).schematicLimit = 20; 
            hasLiquids = true;
            outputsLiquid = false;
            liquidCapacity = 37500f;

        }};

         liquidUnloader = new LiquidUnloader("liquid-unloader") {{
             requirements(Category.liquid, ItemStack.with(
                 Items.metaglass, 15,
                 Items.silicon, 30,
                 Items.titanium, 15
             ));
             speed = 10f; // 600 ед./сек (10 ед./тик)
             shownPlanets.add(Planets.serpulo);
         }};

         largePayloadConveyor = new PayloadConveyor("large-payload-conveyor") {{
             requirements(Category.units, ItemStack.with(
                 Items.graphite, 60,
                 Items.copper, 80,
                 Items.silicon, 40,
                 Items.plastanium, 25,
                 Items.surgeAlloy, 15
             ));
             size = 7;
             payloadLimit = 7f;
             moveTime = 45f;
             canOverdrive = false;
             shownPlanets.add(Planets.serpulo);
         }};

         largePayloadRouter = new PayloadRouter("large-payload-router") {{
             requirements(Category.units, ItemStack.with(
                 Items.graphite, 75,
                 Items.copper, 100,
                 Items.silicon, 50,
                 Items.plastanium, 30,
                 Items.surgeAlloy, 20
             ));
             size = 7;
             payloadLimit = 7f;
             moveTime = 45f;
             canOverdrive = false;
             shownPlanets.add(Planets.serpulo);
         }};

        peakRouter = new Router("peak-router") {{
             requirements(Category.distribution, ItemStack.with(
                 Items.copper, 1,
                 Items.lead, 1,
                 Items.metaglass, 1,
                 Items.graphite, 1,
                 Items.sand, 1,
                 Items.coal, 1,
                 Items.titanium, 1,
                 Items.thorium, 1,
                 Items.scrap, 1,
                 Items.silicon, 1,
                 Items.plastanium, 1,
                 Items.phaseFabric, 1,
                 Items.surgeAlloy, 1,
                 Items.sporePod, 1,
                 Items.blastCompound, 1,
                 Items.pyratite, 1
             ));
             size = 5;
             health = 1;
             itemCapacity = 1;
             speed = 1f;
             shownPlanets.add(Planets.serpulo);
         }};




    }

    // for testing comment
    public static void setupTechTree() {
        // mechanicalDrill
        var parentNode = TechTree.all.find(nodes -> nodes.content == mindustry.content.Blocks.coreNucleus);
        
        if(parentNode != null) {
            var centrumNode = TechTree.node(coreCentrum, ItemStack.with(
                mindustry.content.Items.copper, 40000,
                mindustry.content.Items.lead, 40000,
                mindustry.content.Items.silicon, 32500,
                mindustry.content.Items.thorium, 32500,
                mindustry.content.Items.phaseFabric, 32500,
                mindustry.content.Items.surgeAlloy, 32500
            ), () -> {});
            parentNode.children.add(centrumNode);
        }
        parentNode = TechTree.all.find(nodes -> nodes.content == UDBlocks.coreCentrum);
        if(parentNode != null) {
            var quarkNode = TechTree.node(coreQuark, ItemStack.with(
                mindustry.content.Items.copper, 60000,
                mindustry.content.Items.lead, 60000,
                mindustry.content.Items.silicon, 50000,
                mindustry.content.Items.thorium, 50000,
                mindustry.content.Items.plastanium, 50000,
                mindustry.content.Items.phaseFabric, 50000,
                mindustry.content.Items.surgeAlloy, 50000
            ), () -> {});
            parentNode.children.add(quarkNode);
        }
        parentNode = TechTree.all.find(nodes -> nodes.content == mindustry.content.Blocks.liquidContainer);
        if (parentNode != null) {
            var liquidUnloaderNode = TechTree.node(liquidUnloader, ItemStack.with(
                mindustry.content.Items.metaglass, 1500,
                mindustry.content.Items.silicon, 1500,
                mindustry.content.Items.titanium, 1200
            ), () -> {});
            parentNode.children.add(liquidUnloaderNode);
        }
     parentNode = TechTree.all.find(nodes -> nodes.content == mindustry.content.Blocks.payloadConveyor);
     if (parentNode != null) {
         var largeConveyorNode = TechTree.node(largePayloadConveyor, ItemStack.with(
             mindustry.content.Items.graphite, 3000,
             mindustry.content.Items.copper, 4000,
             mindustry.content.Items.silicon, 2000,
             mindustry.content.Items.plastanium, 1500
         ), () -> {});
         parentNode.children.add(largeConveyorNode);
     }
     parentNode = TechTree.all.find(nodes -> nodes.content == UDBlocks.largePayloadConveyor);
          if (parentNode != null) {
             var largeRouterNode = TechTree.node(largePayloadRouter, ItemStack.with(
                 mindustry.content.Items.graphite, 4000,
                 mindustry.content.Items.copper, 5000,
                 mindustry.content.Items.silicon, 2500,
                 mindustry.content.Items.plastanium, 1800,
                 mindustry.content.Items.surgeAlloy, 1000
             ), () -> {});
             parentNode.children.add(largeRouterNode);
         }
     parentNode = TechTree.all.find(nodes -> nodes.content == mindustry.content.Blocks.distributor);
         if (parentNode != null) {
             var peakRouterNode = TechTree.node(peakRouter, ItemStack.with(
                 Items.copper, 1,
                 Items.lead, 1,
                 Items.metaglass, 1,
                 Items.graphite, 1,
                 Items.sand, 1,
                 Items.coal, 1,
                 Items.titanium, 1,
                 Items.thorium, 1,
                 Items.scrap, 1,
                 Items.silicon, 1,
                 Items.plastanium, 1,
                 Items.phaseFabric, 1,
                 Items.surgeAlloy, 1,
                 Items.sporePod, 1,
                 Items.blastCompound, 1,
                 Items.pyratite, 1
             ), () -> {});
             parentNode.children.add(peakRouterNode);
         }


    }
}
