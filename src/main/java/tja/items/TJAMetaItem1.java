package tja.items;

import gregtech.api.items.metaitem.MetaItem;
import gregtech.api.items.metaitem.StandardMetaItem;
import net.minecraft.util.ResourceLocation;
import tja.TJA;
import tja.items.behaviors.*;

public class TJAMetaItem1 extends StandardMetaItem {

    @Override
    public void registerSubItems() {
        TJAMetaItems.SUPRA_SOLAR_PANEL = this.addItem(0, "supra_solar_panel").addComponents(new SupraSolarPanelBehavior());
        TJAMetaItems.CREATIVE_ENERGY_COVER = this.addItem(1, "creative_energy_cover").addComponents(new CreativeEnergyCoverBehavior());
        TJAMetaItems.CREATIVE_ITEM_COVER = this.addItem(2, "creative_item_cover").addComponents(new CreativeItemCoverBehavior());
        TJAMetaItems.CREATIVE_FLUID_COVER = this.addItem(3, "creative_fluid_cover").addComponents(new CreativeFluidCoverBehavior());
        TJAMetaItems.VOID_ITEM_COVER = this.addItem(4, "void_item_cover").addComponents(new VoidItemCoverBehavior());
        TJAMetaItems.VOID_FLUID_COVER = this.addItem(5, "void_fluid_cover").addComponents(new VoidFluidCoverBehavior());
        TJAMetaItems.VOID_ENERGY_COVER = this.addItem(6, "void_energy_cover").addComponents(new VoidEnergyCoverBehavior());
        TJAMetaItems.VOID_ADVANCED_ITEM_COVER = this.addItem(7, "void_advanced_item_cover").addComponents(new VoidAdvancedItemCoverBehavior());
        TJAMetaItems.VOID_ADVANCED_FLUID_COVER = this.addItem(8, "void_advanced_fluid_cover").addComponents(new VoidAdvancedFluidCoverBehavior());
        TJAMetaItems.VOID_ADVANCED_ENERGY_COVER = this.addItem(9, "void_advanced_energy_cover").addComponents(new VoidAdvancedEnergyCoverBehavior());
        TJAMetaItems.GAUGE_DROPPER = this.addItem(10, "gauge_dropper").addComponents(new GaugeDropperBehavior());
        TJAMetaItems.NBT_READER = this.addItem(11, "nbt_reader").addComponents(new NBTReaderBehavior());
        TJAMetaItems.VOID_PLUNGER = this.addItem(12, "void_plunger").addComponents(new VoidPlungerBehavior());
        TJAMetaItems.TOOLBOX = this.addItem(13, "toolbox").addComponents(new ToolboxBehavior());
    }

    @Override
    public ResourceLocation createItemModelPath(MetaItem<?>.MetaValueItem metaValueItem, String postfix) {
        return new ResourceLocation(TJA.MOD_ID, this.formatModelPath(metaValueItem) + postfix);
    }
}
