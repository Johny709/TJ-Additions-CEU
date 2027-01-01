package tja.integration.ae2.blocks;

import appeng.api.config.Settings;
import appeng.fluids.block.BlockFluidInterface;
import com.cleanroommc.modularui.api.IPanelHandler;
import com.cleanroommc.modularui.api.drawable.IKey;
import com.cleanroommc.modularui.drawable.GuiTextures;
import com.cleanroommc.modularui.factory.GuiFactories;
import com.cleanroommc.modularui.factory.PosGuiData;
import com.cleanroommc.modularui.screen.ModularPanel;
import com.cleanroommc.modularui.screen.UISettings;
import com.cleanroommc.modularui.utils.IMultiFluidTankHandler;
import com.cleanroommc.modularui.value.sync.*;
import com.cleanroommc.modularui.widgets.*;
import com.cleanroommc.modularui.widgets.layout.Flow;
import com.cleanroommc.modularui.widgets.layout.Grid;
import com.cleanroommc.modularui.widgets.slot.FluidSlot;
import com.cleanroommc.modularui.widgets.slot.ItemSlot;
import com.cleanroommc.modularui.widgets.slot.SlotGroup;
import gregtech.api.mui.GTGuiTextures;
import net.minecraft.block.state.IBlockState;
import net.minecraft.client.resources.I18n;
import net.minecraft.client.util.ITooltipFlag;
import net.minecraft.entity.EntityLiving;
import net.minecraft.entity.player.EntityPlayer;
import net.minecraft.item.ItemStack;
import net.minecraft.util.EnumFacing;
import net.minecraft.util.EnumHand;
import net.minecraft.util.ResourceLocation;
import net.minecraft.util.math.BlockPos;
import net.minecraft.util.text.TextFormatting;
import net.minecraft.world.IBlockAccess;
import net.minecraft.world.World;
import net.minecraftforge.fml.common.registry.GameRegistry;
import net.minecraftforge.fml.relauncher.Side;
import net.minecraftforge.fml.relauncher.SideOnly;
import tja.TJA;
import tja.integration.ae2.ISuperFluidInterface;
import tja.integration.ae2.helpers.DualitySuperFluidInterface;
import tja.integration.ae2.tile.TileStockingFluidInterface;
import tja.mui.MUIUtils;
import tja.mui.TJAGuiTextures;
import tja.mui.slot.TJAModularSlot;
import tja.mui.sync.SelectionWidgetGroupSH;
import tja.mui.sync.TJALabelSH;
import tja.mui.sync.TJAPhantomAEFluidSlotSH;
import tja.mui.widget.SelectionWidgetGroup;
import tja.mui.widget.TJALabelWidget;
import tja.mui.widget.TJAPhantomFluidSlotWidget;

import javax.annotation.Nonnull;
import javax.annotation.Nullable;
import java.util.List;


public class BlockStockingFluidInterface extends BlockFluidInterface {

    public static final DualitySuperFluidInterface FLUID_DUALITY_INSTANCE =
            (DualitySuperFluidInterface) new TileStockingFluidInterface().getDualityFluidInterface();

    public BlockStockingFluidInterface() {
        this.setTileEntity(TileStockingFluidInterface.class);
        GameRegistry.registerTileEntity(TileStockingFluidInterface.class, new ResourceLocation(TJA.MOD_ID, "me.stocking_fluid_interface"));
    }

    @Override
    @SideOnly(Side.CLIENT)
    public void addInformation(ItemStack is, World world, List<String> lines, ITooltipFlag advancedItemTooltips) {
        if (FLUID_DUALITY_INSTANCE != null) {
            lines.add(I18n.format("tile.me.super_fluid_interface.fluid_tanks", FLUID_DUALITY_INSTANCE.getTanks().getSlots()));
            lines.add(I18n.format("tile.me.super_fluid_interface.upgrade_slots", FLUID_DUALITY_INSTANCE.getInventoryByName("upgrades").getSlots()));
        }
    }

    @Override
    public boolean canCreatureSpawn(@Nonnull IBlockState state,
                                    @Nonnull IBlockAccess world,
                                    @Nonnull BlockPos pos,
                                    @Nonnull EntityLiving.SpawnPlacementType type) {
        return false;
    }

    @Override
    public boolean onActivated(final World world,
                               final BlockPos pos,
                               final EntityPlayer player,
                               final EnumHand hand,
                               final @Nullable ItemStack heldItem,
                               final EnumFacing side,
                               final float hitX,
                               final float hitY,
                               final float hitZ) {
        if (player.isSneaking())
            return false;
        if (!world.isRemote)
            GuiFactories.tileEntity().open(player, pos);
        return true;
    }

    public static ModularPanel createFluidInterfaceGUI(PosGuiData data, PanelSyncManager syncManager, UISettings settings, ISuperFluidInterface iface) {
        syncManager.syncValue("machine_label", new TJALabelSH());
        final StringSyncValue interfaceName = new StringSyncValue(iface::getCustomInventoryName);
        syncManager.syncValue("interface_name", interfaceName);
        syncManager.syncValue("auto_pull", new BooleanSyncValue(() -> iface.getDualityFluidInterface().getConfigManager()
                .getSetting(Settings.BLOCK).ordinal() == 0, iface::setFluidAutoPull));
        syncManager.syncValue("auto_push", new BooleanSyncValue(() -> iface.getDualityFluidInterface().getConfigManager()
                .getSetting(Settings.STICKY_MODE).ordinal() == 0, iface::setFluidAutoPush));
        final SelectionWidgetGroupSH selectionWidgetGroupSH2 = new SelectionWidgetGroupSH();
        syncManager.syncValue("selection_2", selectionWidgetGroupSH2);

        syncManager.registerSlotGroup(new SlotGroup("upgrade_inventory", 1, 1, true));

        final Flow upgradeArea = Flow.col();
        settings.getRecipeViewerSettings().addExclusionArea(upgradeArea);
        final Flow buttonArea = Flow.col();
        settings.getRecipeViewerSettings().addExclusionArea(buttonArea);

        final IPanelHandler prioritySettings = syncManager.syncedPanel("me.interface.priority.panel", true,
                (panelBuilder, subPanel) -> MUIUtils.createPriorityPanel(panelBuilder, subPanel, iface));
        final IPanelHandler ticksSettings = syncManager.syncedPanel("tick.panel", true,
                (panelBuilder, subPanel) -> MUIUtils.createTicksPanel(panelBuilder, subPanel, iface));
        final IPanelHandler fluidConfig = syncManager.syncedPanel("fluid_config.panel", true,
                (panelBuilder, subPanel) -> MUIUtils.createFluidConfigPanel(panelBuilder, subPanel, iface, selectionWidgetGroupSH2));
        selectionWidgetGroupSH2.setIndexListener(i -> {
            if (!fluidConfig.isPanelOpen() && syncManager.isClient())
                fluidConfig.openPanel();
        });
        return ModularPanel.defaultPanel("me.stocking_fluid_interface.gui", 176, 292)
                .child(new TJALabelWidget()
                        .pos(7, -18)
                        .size(162, 18)
                        .background(GTGuiTextures.BUTTON)
                        .setLocale("item.me.part.stocking_fluid_interface.name")
                        .setItemLabel(iface.getItemStackRepresentation())
                        .syncHandler("machine_label"))
                .child(new RichTextWidget()
                        .pos(7, 2)
                        .size(162, 18)
                        .autoUpdate(true)
                        .textBuilder(richText -> richText.addLine(interfaceName.getStringValue())))
                .child(IKey.lang("gui.appliedenergistics2.Config").asWidget()
                        .pos(7, 23))
                .child(IKey.lang("gui.appliedenergistics2.StoredFluids").asWidget()
                        .pos(7, 109))
                .child(IKey.lang("container.inventory").asWidget()
                        .pos(7, 198))
                .child(new SelectionWidgetGroup()
                        .pos(7, 34)
                        .size(162, iface.getDualityFluidInterface().getConfig().getSlots() * 18 / 9)
                        .gridOfSizeWidth(iface.getDualityFluidInterface().getConfig().getSlots(), 9, (x, y, i) -> new TJAPhantomFluidSlotWidget()
                                .background(TJAGuiTextures.SLOT_DOWN)
                                .syncHandler(new TJAPhantomAEFluidSlotSH(iface.getDualityFluidInterface().getConfig(), i)))
                        .syncHandler("selection_2"))
                .child(new Grid()
                        .pos(7,121)
                        .size(162, iface.getDualityFluidInterface().getTanks().getSlots() * 18 / 9)
                        .gridOfSizeWidth(iface.getDualityFluidInterface().getTanks().getSlots(), 9, (x, y, i) -> new FluidSlot()
                                .background(GuiTextures.SLOT_ITEM)
                                .syncHandler((IMultiFluidTankHandler) iface.getDualityFluidInterface().getTanks(), i)))
                .child(upgradeArea
                        .left(179)
                        .size(32, 86)
                        .background(GuiTextures.MC_BACKGROUND)
                        .children(4, i -> new ItemSlot()
                                .marginTop(i == 0 ? 7 : 0)
                                .background(GuiTextures.SLOT_ITEM, TJAGuiTextures.UPGRADE_OVERLAY)
                                .slot(new TJAModularSlot(iface.getDualityFluidInterface().getInventoryByName("upgrades"), i)
                                        .slotGroup("upgrade_inventory"))))
                .child(buttonArea
                        .pos(-20, 8)
                        .coverChildren()
                        .child(new ToggleButton()
                                .marginTop(2)
                                .size(16)
                                .stateBackground(TJAGuiTextures.TOGGLE_AUTO_PULL)
                                .addTooltipLine(IKey.lang("tile.me.stocking_fluid_interface.auto_pull"))
                                .addTooltipLine(IKey.lang("tile.me.stocking_fluid_interface.auto_pull.description")
                                        .style(TextFormatting.GRAY))
                                .syncHandler("auto_pull"))
                        .child(new ToggleButton()
                                .marginTop(2)
                                .size(16)
                                .stateBackground(TJAGuiTextures.TOGGLE_BLOCKING_MODE)
                                .addTooltipLine(IKey.lang("tile.me.stocking_fluid_interface.auto_push"))
                                .addTooltipLine(IKey.lang("tile.me.stocking_fluid_interface.auto_push.description")
                                        .style(TextFormatting.GRAY))
                                .syncHandler("auto_push")))
                .child(new ButtonWidget<>()
                        .left(154)
                        .size(22)
                        .background(TJAGuiTextures.INTERFACE_SETTINGS_BASE_EDGE_RIGHT, TJAGuiTextures.CERTUS_QUARTZ_WRENCH)
                        .tooltip(richTooltip -> richTooltip.addLine(IKey.lang("gui.appliedenergistics2.Priority")))
                        .onMousePressed(mouseButton -> {
                            if (prioritySettings.isPanelOpen()) {
                                prioritySettings.closePanel();
                            } else prioritySettings.openPanel();
                            return true;
                        }))
                .child(new ButtonWidget<>()
                        .left(132)
                        .size(22)
                        .background(TJAGuiTextures.INTERFACE_SETTINGS_BASE_LEFT, TJAGuiTextures.CLOCK)
                        .tooltip(richTooltip -> richTooltip.addLine(IKey.lang("tja.machine.universal.ticks.operation")))
                        .onMousePressed(mouseButton -> {
                            if (ticksSettings.isPanelOpen()) {
                                ticksSettings.closePanel();
                            } else ticksSettings.openPanel();
                            return true;
                        }))
                .bindPlayerInventory();
    }
}
