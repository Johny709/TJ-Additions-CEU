package tja.integration.ae2.blocks;

import appeng.api.config.CondenserOutput;
import appeng.api.config.LockCraftingMode;
import appeng.api.config.Settings;
import appeng.api.config.Upgrades;
import appeng.block.misc.BlockInterface;
import com.circulation.random_complement.client.RCSettings;
import com.circulation.random_complement.common.interfaces.RCIConfigurableObject;
import com.cleanroommc.modularui.api.IPanelHandler;
import com.cleanroommc.modularui.api.drawable.IKey;
import com.cleanroommc.modularui.drawable.GuiTextures;
import com.cleanroommc.modularui.factory.GuiFactories;
import com.cleanroommc.modularui.factory.PosGuiData;
import com.cleanroommc.modularui.screen.ModularPanel;
import com.cleanroommc.modularui.screen.UISettings;
import com.cleanroommc.modularui.value.sync.*;
import com.cleanroommc.modularui.widget.scroll.VerticalScrollData;
import com.cleanroommc.modularui.widgets.*;
import com.cleanroommc.modularui.widgets.layout.Flow;
import com.cleanroommc.modularui.widgets.layout.Grid;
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
import org.apache.commons.lang3.tuple.Pair;
import tja.TJA;
import tja.TJAValues;
import tja.integration.ae2.ISuperInterface;
import tja.integration.ae2.helpers.DualitySuperInterface;
import tja.integration.ae2.tile.TileSuperInterface;
import tja.mui.MUIUtils;
import tja.mui.TJAGuiTextures;
import tja.mui.slot.TJAModularSlot;
import tja.mui.sync.SelectionWidgetGroupSH;
import tja.mui.sync.TJALabelSH;
import tja.mui.sync.TJAPhantomItemSlotSH;
import tja.mui.widget.SelectionWidgetGroup;
import tja.mui.widget.TJALabelWidget;
import tja.mui.widget.TJAPhantomItemSlotWidget;
import tja.util.TJAUtility;

import javax.annotation.Nonnull;
import javax.annotation.Nullable;
import java.util.List;

public class BlockSuperInterface extends BlockInterface {

    public static final DualitySuperInterface DUALITY_INSTANCE = (DualitySuperInterface) new TileSuperInterface().getInterfaceDuality();

    public BlockSuperInterface() {
        this.setTileEntity(TileSuperInterface.class);
        GameRegistry.registerTileEntity(TileSuperInterface.class, new ResourceLocation(TJA.MOD_ID, "me.super_interface"));
    }

    @Override
    @SideOnly(Side.CLIENT)
    public void addInformation(ItemStack is, World world, List<String> lines, ITooltipFlag advancedItemTooltips) {
        if (DUALITY_INSTANCE != null) {
            lines.add(I18n.format("tile.me.super_interface.pattern_slots", DUALITY_INSTANCE.getPatterns().getSlots()));
            lines.add(I18n.format("tile.me.super_interface.storage_slots", DUALITY_INSTANCE.getStorage().getSlots()));
            lines.add(I18n.format("tile.me.super_interface.upgrade_slots", DUALITY_INSTANCE.getInventoryByName("upgrades").getSlots()));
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

    public static ModularPanel createInterfaceGUI(PosGuiData data, PanelSyncManager syncManager, UISettings settings, ISuperInterface iface) {
        syncManager.syncValue("machine_label", new TJALabelSH());
        final StringSyncValue interfaceName = new StringSyncValue(iface::getCustomInventoryName);
        syncManager.syncValue("interface_name", interfaceName);
        syncManager.syncValue("blocking_mode", new BooleanSyncValue(() ->
                iface.getInterfaceDuality().getConfigManager().getSetting(Settings.BLOCK).ordinal() == 0, iface::setBlockingMode));
        syncManager.syncValue("lock_crafting", new IntSyncValue(() ->
                iface.getInterfaceDuality().getConfigManager().getSetting(Settings.UNLOCK).ordinal(), i ->
                iface.setLockCrafting(LockCraftingMode.values()[i])));
        syncManager.syncValue("interface_terminal", new BooleanSyncValue(() ->
                iface.getInterfaceDuality().getConfigManager().getSetting(Settings.INTERFACE_TERMINAL).ordinal() != 0,
                iface::setInterfaceTerminal));
        syncManager.syncValue("fluid_packet", new BooleanSyncValue(() ->
                iface.getInterfaceDuality().getConfigManager().getSetting(Settings.OPERATION_MODE).ordinal() != 0,
                iface::setFluidPacket));
        syncManager.syncValue("splitting_items_fluids", new BooleanSyncValue(() ->
                iface.getInterfaceDuality().getConfigManager().getSetting(Settings.LEVEL_TYPE).ordinal() == 0,
                iface::setSplittingItemsFluids));
        syncManager.syncValue("blocking_mode_ex", new IntSyncValue(() ->
                iface.getInterfaceDuality().getConfigManager().getSetting(Settings.CONDENSER_OUTPUT).ordinal(), i ->
                iface.setBlockModeEx(CondenserOutput.values()[i])));
        final IntSyncValue patternUpgrades = new IntSyncValue(() ->
                ((DualitySuperInterface.DualityUpgradeInventory) iface.getInterfaceDuality()
                        .getInventoryByName("upgrades")).getInstalledUpgrades(Upgrades.PATTERN_EXPANSION));
        syncManager.syncValue("pattern_upgrades", patternUpgrades);
        final SelectionWidgetGroupSH selectionWidgetGroupSH = new SelectionWidgetGroupSH();
        syncManager.syncValue("selection", selectionWidgetGroupSH);

        if (TJAValues.isModLoaded(TJAValues.RANDOM_COMPLEMENT_MOD_ID)) {
            syncManager.syncValue("intelligent_blocking", new BooleanSyncValue(() ->
                    ((RCIConfigurableObject) iface.getInterfaceDuality()).r$getConfigManager().getSetting(RCSettings.IntelligentBlocking).ordinal() == 0,
                    iface::setIntelligentBlocking));
        }

        syncManager.registerSlotGroup(new SlotGroup("pattern_inventory", 9, 0, true));
        syncManager.registerSlotGroup(new SlotGroup("upgrade_inventory", 1, 1, true));
        syncManager.registerSlotGroup(new SlotGroup("storage_inventory", 9, 2, true));

        final Flow upgradeArea = Flow.col();
        settings.getRecipeViewerSettings().addExclusionArea(upgradeArea);
        final Flow buttonArea = Flow.col();
        settings.getRecipeViewerSettings().addExclusionArea(buttonArea);

        final Pair<ItemStack, Integer> patternMultiTool = MUIUtils.getPatternMultiTool(data);
        final IPanelHandler prioritySettings = syncManager.syncedPanel("me.interface.priority.panel", true,
                (panelBuilder, subPanel) -> MUIUtils.createPriorityPanel(panelBuilder, subPanel, iface));
        final IPanelHandler itemConfig = syncManager.syncedPanel("item_config.panel", true,
                (panelBuilder, subPanel) -> MUIUtils.createItemConfigPanel(panelBuilder, subPanel, iface, selectionWidgetGroupSH));
        selectionWidgetGroupSH.setIndexListener(i -> {
            if (!itemConfig.isPanelOpen() && syncManager.isClient())
                itemConfig.openPanel();
        });
        return ModularPanel.defaultPanel("me.super_interface.gui", 176, 292)
                .child(new TJALabelWidget()
                        .pos(7, -18)
                        .size(162, 18)
                        .background(GTGuiTextures.BUTTON)
                        .setLocale("item.me.part.super_interface.name")
                        .setItemLabel(iface.getItemStackRepresentation())
                        .syncHandler("machine_label"))
                .childIf(patternMultiTool.getValue() != -1, () ->
                        MUIUtils.createPatternMultiToolWidget(syncManager, settings, patternMultiTool.getKey()))
                .child(new RichTextWidget()
                        .pos(7, 2)
                        .size(162, 18)
                        .autoUpdate(true)
                        .textBuilder(richText -> richText.addLine(interfaceName.getStringValue())))
                .child(IKey.lang("gui.appliedenergistics2.Config").asWidget()
                        .pos(7, 23))
                .child(IKey.lang("gui.appliedenergistics2.StoredItems").asWidget()
                        .pos(7, 73))
                .child(IKey.lang("gui.appliedenergistics2.Patterns").asWidget()
                        .pos(7, 124))
                .child(new SelectionWidgetGroup()
                        .pos(7, 34)
                        .size(162, iface.getInterfaceDuality().getConfig().getSlots() * 18 / 9)
                        .gridOfSizeWidth(iface.getInterfaceDuality().getConfig().getSlots(), 9, (x, y, i) -> new TJAPhantomItemSlotWidget()
                                .background(TJAGuiTextures.SLOT_DOWN)
                                .syncHandler(new TJAPhantomItemSlotSH(iface.getInterfaceDuality().getConfig(), i)))
                        .syncHandler("selection"))
                .child(new Grid()
                        .pos(7,85)
                        .size(162, iface.getInterfaceDuality().getStorage().getSlots() * 18 / 9)
                        .gridOfSizeWidth(iface.getInterfaceDuality().getStorage().getSlots(), 9, (x, y, i) -> new ItemSlot()
                                .slot(new TJAModularSlot(iface.getInterfaceDuality().getStorage(), i)
                                        .slotGroup("storage_inventory"))))
                .child(new Grid()
                        .pos(7, 136)
                        .size(166, 72)
                        .scrollable(new VerticalScrollData() {{
                            this.setScrollSize(144);
                        }})
                        .gridOfSizeWidth(iface.getInterfaceDuality().getPatterns().getSlots(), 9, (x, y, i) -> new ItemSlot()
                                .background(GuiTextures.SLOT_ITEM, TJAGuiTextures.PATTERN_OVERLAY)
                                .setEnabledIf(itemSlot -> i / 9 <= patternUpgrades.getIntValue())
                                .slot(new TJAModularSlot(iface.getInterfaceDuality().getPatterns(), i)
                                        .slotGroup("pattern_inventory"))))
                .child(upgradeArea
                        .left(179)
                        .size(32, 194)
                        .background(GuiTextures.MC_BACKGROUND)
                        .children(10, i -> new ItemSlot()
                                .marginTop(i == 0 ? 7 : 0)
                                .background(GuiTextures.SLOT_ITEM, TJAGuiTextures.UPGRADE_OVERLAY)
                                .slot(new TJAModularSlot(iface.getInterfaceDuality().getInventoryByName("upgrades"), i)
                                        .slotGroup("upgrade_inventory"))))
                .child(buttonArea
                        .pos(-20, 8)
                        .coverChildren()
                        .child(new ToggleButton()
                                .marginTop(2)
                                .size(16)
                                .stateBackground(TJAGuiTextures.TOGGLE_BLOCKING_MODE)
                                .addTooltipLine(IKey.lang("gui.tooltips.appliedenergistics2.InterfaceBlockingMode"))
                                .addTooltip(false, IKey.lang("gui.tooltips.appliedenergistics2.NonBlocking")
                                        .style(TextFormatting.GRAY))
                                .addTooltip(true, IKey.lang("gui.tooltips.appliedenergistics2.Blocking")
                                        .style(TextFormatting.GRAY))
                                .syncHandler("blocking_mode"))
                        .child(new CycleButtonWidget()
                                .marginTop(2)
                                .size(16)
                                .length(5)
                                .stateBackground(TJAGuiTextures.CYCLE_LOCK_CRAFTING)
                                .addTooltipLine(IKey.lang("gui.tooltips.appliedenergistics2.LockCraftingMode"))
                                .addTooltip(0, IKey.lang("gui.tooltips.appliedenergistics2.LockCraftingModeNone")
                                        .style(TextFormatting.GRAY))
                                .addTooltip(1, IKey.lang("gui.tooltips.appliedenergistics2.LockCraftingUntilRedstonePulse")
                                        .style(TextFormatting.GRAY))
                                .addTooltip(2, IKey.lang("gui.tooltips.appliedenergistics2.LockCraftingWhileRedstoneHigh")
                                        .style(TextFormatting.GRAY))
                                .addTooltip(3, IKey.lang("gui.tooltips.appliedenergistics2.LockCraftingWhileRedstoneLow")
                                        .style(TextFormatting.GRAY))
                                .addTooltip(4, IKey.lang("gui.tooltips.appliedenergistics2.LockCraftingUntilResultReturned")
                                        .style(TextFormatting.GRAY))
                                .syncHandler("lock_crafting"))
                        .child(new ToggleButton()
                                .marginTop(2)
                                .size(16)
                                .stateBackground(TJAGuiTextures.TOGGLE_INTERFACE_TERMINAL)
                                .addTooltipLine(IKey.lang("item.appliedenergistics2.multi_part.interface_terminal.name"))
                                .addTooltipLine(IKey.lang("gui.appliedenergistics2.InterfaceTerminalHint")
                                        .style(TextFormatting.GRAY))
                                .syncHandler("interface_terminal"))
                        .childIf(TJAValues.isModLoaded(TJAValues.AE2FC_MOD_ID), () -> new ToggleButton()
                                .marginTop(2)
                                .size(16)
                                .stateBackground(TJAGuiTextures.TOGGLE_SEND_FLUID)
                                .addTooltip(false, IKey.lang("ae2fc.tooltip.real_fluid"))
                                .addTooltip(true, IKey.lang("ae2fc.tooltip.fake_packet"))
                                .addTooltip(false, IKey.lang("ae2fc.tooltip.real_fluid.hint")
                                        .style(TextFormatting.GRAY))
                                .addTooltip(true, IKey.lang("ae2fc.tooltip.fake_packet.hint")
                                        .style(TextFormatting.GRAY))
                                .syncHandler("fluid_packet"))
                        .childIf(TJAValues.isModLoaded(TJAValues.AE2FC_MOD_ID), () -> new ToggleButton()
                                .marginTop(2)
                                .size(16)
                                .stateBackground(TJAGuiTextures.TOGGLE_SPLITTING_ITEMS_FLUIDS)
                                .addTooltipLine(IKey.lang("ae2fc.tooltip.allow_splitting"))
                                .addTooltip(false, IKey.lang("ae2fc.tooltip.allow_splitting.hint")
                                        .style(TextFormatting.GRAY))
                                .addTooltip(true, IKey.lang("ae2fc.tooltip.prevent_splitting.hint")
                                        .style(TextFormatting.GRAY))
                                .syncHandler("splitting_items_fluids"))
                        .childIf(TJAValues.isModLoaded(TJAValues.AE2FC_MOD_ID), () -> new CycleButtonWidget()
                                .marginTop(2)
                                .size(16)
                                .length(3)
                                .stateBackground(TJAGuiTextures.CYCLE_BLOCKING_MODE_EX)
                                .addTooltip(0, IKey.lang("ae2fc.tooltip.block_all"))
                                .addTooltip(1, IKey.lang("ae2fc.tooltip.block_item"))
                                .addTooltip(2, IKey.lang("ae2fc.tooltip.block_fluid"))
                                .addTooltip(0, IKey.lang("ae2fc.tooltip.block_all.hint")
                                        .style(TextFormatting.GRAY))
                                .addTooltip(1, IKey.lang("ae2fc.tooltip.block_item.hint")
                                        .style(TextFormatting.GRAY))
                                .addTooltip(2, IKey.lang("ae2fc.tooltip.block_fluid.hint")
                                        .style(TextFormatting.GRAY))
                                .syncHandler("blocking_mode_ex"))
                        .childIf(TJAValues.isModLoaded(TJAValues.RANDOM_COMPLEMENT_MOD_ID), () -> new ToggleButton()
                                .marginTop(2)
                                .size(16)
                                .stateBackground(TJAGuiTextures.TOGGLE_BLOCKING_MODE)
                                .addTooltipLine(IKey.lang("gui.intelligent_blocking.name"))
                                .addTooltip(false, IKey.lang("gui.intelligent_blocking.CLOSE.text")
                                        .style(TextFormatting.GRAY))
                                .addTooltip(true, IKey.lang("gui.intelligent_blocking.OPEN.text")
                                        .style(TextFormatting.GRAY))
                                .syncHandler("intelligent_blocking"))
                        .childIf(TJAValues.isModLoaded(TJAValues.RANDOM_COMPLEMENT_MOD_ID), () -> new ButtonWidget<>()
                                .marginTop(2)
                                .size(16)
                                .background(TJAGuiTextures.AE2_MULTIPLY2_BUTTON)
                                .onMousePressed(mouseButton -> TJAUtility.changeInterfacePatternAmount(iface.getInterfaceDuality().getPatterns(),
                                        m -> m * 2, () -> TJAUtility.updatePatterns(iface.getInterfaceDuality().getPatterns())))
                                .addTooltipLine(IKey.lang("gui.action.MULTIPLY_2.name"))
                                .addTooltipLine(IKey.lang("gui.pattern_term.auto_fill_pattern.MULTIPLY_2.text")
                                        .style(TextFormatting.GRAY)))
                        .childIf(TJAValues.isModLoaded(TJAValues.RANDOM_COMPLEMENT_MOD_ID), () -> new ButtonWidget<>()
                                .marginTop(2)
                                .size(16)
                                .background(TJAGuiTextures.AE2_DIVIDE2_BUTTON)
                                .onMousePressed(mouseButton -> TJAUtility.changeInterfacePatternAmount(iface.getInterfaceDuality().getPatterns(),
                                        m -> m / 2, () -> TJAUtility.updatePatterns(iface.getInterfaceDuality().getPatterns())))
                                .addTooltipLine(IKey.lang("gui.action.DIVIDE_2.name"))
                                .addTooltipLine(IKey.lang("gui.pattern_term.auto_fill_pattern.DIVIDE_2.text")
                                        .style(TextFormatting.GRAY)))
                        .childIf(TJAValues.isModLoaded(TJAValues.RANDOM_COMPLEMENT_MOD_ID), () -> new ButtonWidget<>()
                                .marginTop(2)
                                .size(16)
                                .background(TJAGuiTextures.AE2_MULTIPLY3_BUTTON)
                                .onMousePressed(mouseButton -> TJAUtility.changeInterfacePatternAmount(iface.getInterfaceDuality().getPatterns(),
                                        m -> m * 3, () -> TJAUtility.updatePatterns(iface.getInterfaceDuality().getPatterns())))
                                .addTooltipLine(IKey.lang("gui.action.MULTIPLY_3.name"))
                                .addTooltipLine(IKey.lang("gui.pattern_term.auto_fill_pattern.MULTIPLY_3.text")
                                        .style(TextFormatting.GRAY)))
                        .childIf(TJAValues.isModLoaded(TJAValues.RANDOM_COMPLEMENT_MOD_ID), () -> new ButtonWidget<>()
                                .marginTop(2)
                                .size(16)
                                .background(TJAGuiTextures.AE2_DIVIDE3_BUTTON)
                                .onMousePressed(mouseButton -> TJAUtility.changeInterfacePatternAmount(iface.getInterfaceDuality().getPatterns(),
                                        m -> m / 3, () -> TJAUtility.updatePatterns(iface.getInterfaceDuality().getPatterns())))
                                .addTooltipLine(IKey.lang("gui.action.DIVIDE_3.name"))
                                .addTooltipLine(IKey.lang("gui.pattern_term.auto_fill_pattern.DIVIDE_3.text")
                                        .style(TextFormatting.GRAY))))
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
                .child(SlotGroupWidget.playerInventory(7, true, (i, slot) -> {
                    if (i == patternMultiTool.getValue())
                        slot.setEnabled(false);
                    return slot;
                }));
    }
}
