package tja.items;

import gregtech.common.covers.CoverBehaviors;
import net.minecraft.util.ResourceLocation;
import tja.TJA;
import tja.items.covers.*;

public final class TJACoverBehaviors {

    public static void init() {
        CoverBehaviors.registerBehavior(resource("supra_solar_panel"), TJAMetaItems.SUPRA_SOLAR_PANEL, SupraSolarPanelCover::new);
        CoverBehaviors.registerBehavior(resource("creative_energy_cover"), TJAMetaItems.CREATIVE_ENERGY_COVER, CreativeEnergyCover::new);
        CoverBehaviors.registerBehavior(resource("creative_item_cover"), TJAMetaItems.CREATIVE_ITEM_COVER, CreativeItemCover::new);
        CoverBehaviors.registerBehavior(resource("creative_fluid_cover"), TJAMetaItems.CREATIVE_FLUID_COVER, CreativeFluidCover::new);
        CoverBehaviors.registerBehavior(resource("void_item_cover"), TJAMetaItems.VOID_ITEM_COVER, VoidItemCover::new);
        CoverBehaviors.registerBehavior(resource("void_fluid_cover"), TJAMetaItems.VOID_FLUID_COVER, VoidFluidCover::new);
        CoverBehaviors.registerBehavior(resource("void_energy_cover"), TJAMetaItems.VOID_ENERGY_COVER, VoidEnergyCover::new);
        CoverBehaviors.registerBehavior(resource("advanced_void_item_cover"), TJAMetaItems.VOID_ADVANCED_ITEM_COVER, VoidAdvancedItemCover::new);
        CoverBehaviors.registerBehavior(resource("advanced_void_fluid_cover"), TJAMetaItems.VOID_ADVANCED_FLUID_COVER, VoidAdvancedFluidCover::new);
        CoverBehaviors.registerBehavior(resource("advanced_void_energy_cover"), TJAMetaItems.VOID_ADVANCED_ENERGY_COVER, VoidAdvancedEnergyCover::new);
    }

    private static ResourceLocation resource(String path) {
        return new ResourceLocation(TJA.MOD_ID, path);
    }
}
