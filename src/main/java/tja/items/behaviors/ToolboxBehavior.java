package tja.items.behaviors;

import com.cleanroommc.modularui.factory.HandGuiData;
import com.cleanroommc.modularui.screen.ModularPanel;
import com.cleanroommc.modularui.screen.UISettings;
import com.cleanroommc.modularui.value.sync.PanelSyncManager;
import com.cleanroommc.modularui.widgets.layout.Grid;
import com.cleanroommc.modularui.widgets.slot.ItemSlot;
import gregtech.api.items.gui.ItemUIFactory;
import gregtech.api.items.metaitem.stats.IItemBehaviour;
import gregtech.api.items.toolitem.ItemGTTool;
import gregtech.api.items.toolitem.ToolClasses;
import gregtech.api.items.toolitem.ToolHelper;
import gregtech.api.metatileentity.MetaTileEntity;
import gregtech.api.metatileentity.multiblock.IMaintenance;
import gregtech.api.mui.factory.MetaItemGuiFactory;
import gregtech.common.items.MetaItems;
import net.minecraft.client.resources.I18n;
import net.minecraft.entity.player.EntityPlayer;
import net.minecraft.item.ItemStack;
import net.minecraft.nbt.NBTTagCompound;
import net.minecraft.util.ActionResult;
import net.minecraft.util.EnumActionResult;
import net.minecraft.util.EnumFacing;
import net.minecraft.util.EnumHand;
import net.minecraft.util.math.BlockPos;
import net.minecraft.util.text.Style;
import net.minecraft.util.text.TextComponentTranslation;
import net.minecraft.util.text.TextFormatting;
import net.minecraft.world.World;
import net.minecraftforge.items.ItemStackHandler;
import tja.items.handlers.FilteredItemStackHandler;
import tja.machines.MetaTileEntityUtils;
import tja.mui.MUIUtils;
import tja.mui.TJAGuiTextures;
import tja.mui.slot.TJAModularSlot;
import tja.mui.sync.TJALabelSH;
import tja.mui.widget.TJALabelWidget;
import tja.util.TJAItemUtils;

import java.util.List;

public class ToolboxBehavior implements IItemBehaviour, ItemUIFactory {

    @Override
    public ActionResult<ItemStack> onItemRightClick(World world, EntityPlayer player, EnumHand hand) {
        if (world.isRemote || hand == EnumHand.OFF_HAND)
            return ActionResult.newResult(EnumActionResult.FAIL, player.getHeldItem(hand));
        MetaItemGuiFactory.open(player, hand);
        return ActionResult.newResult(EnumActionResult.SUCCESS, player.getHeldItem(hand));
    }

    @Override
    public EnumActionResult onItemUseFirst(EntityPlayer player, World world, BlockPos pos, EnumFacing side, float hitX, float hitY, float hitZ, EnumHand hand) {
        if (world.isRemote || hand == EnumHand.OFF_HAND)
            return EnumActionResult.PASS;
        final ItemStack toolStack = player.getHeldItem(hand);
        final NBTTagCompound compound = toolStack.getTagCompound();
        final MetaTileEntity metaTileEntity = MetaTileEntityUtils.getMetaTileEntityAt(world, pos);
        if (metaTileEntity instanceof IMaintenance) {
            final IMaintenance maintenance = (IMaintenance) metaTileEntity;
            if (!maintenance.hasMaintenanceProblems()) {
                player.sendMessage(new TextComponentTranslation("gtadditions.multiblock.universal.no_problems")
                        .setStyle(new Style().setColor(TextFormatting.GREEN)));
                return EnumActionResult.SUCCESS;
            }
            if (compound == null || !compound.hasKey("inventory"))
                return EnumActionResult.PASS;
            final ItemStackHandler handler = new ItemStackHandler(18);
            handler.deserializeNBT(compound.getCompoundTag("inventory"));

            for (int i = 0; i < handler.getSlots(); i++) {
                final ItemStack stack = handler.getStackInSlot(i);
                if (MetaItems.DUCT_TAPE.isItemEqual(stack)) {
                    stack.shrink(1);
                    maintenance.fixAllMaintenance();
                    maintenance.storeTaped(true);
                    break;
                }
            }

            final byte problems = maintenance.getMaintenanceProblems();
            for (byte i = 0; i < 6; i++) {
                if (((problems >> i) & 1) == 0) {
                    final String toolClass;
                    switch (i) {
                        case 0:
                            toolClass = ToolClasses.WRENCH;
                            break;
                        case 1:
                            toolClass = ToolClasses.SCREWDRIVER;
                            break;
                        case 2:
                            toolClass = ToolClasses.SOFT_MALLET;
                            break;
                        case 3:
                            toolClass = ToolClasses.HARD_HAMMER;
                            break;
                        case 4:
                            toolClass = ToolClasses.WIRE_CUTTER;
                            break;
                        case 5:
                            toolClass = ToolClasses.CROWBAR;
                            break;
                        default: toolClass = null;
                    }
                    for (int k = 0; k < handler.getSlots(); k++) {
                        final ItemStack itemStack = handler.getStackInSlot(k);
                        if (itemStack.getItem().getToolClasses(itemStack).contains(toolClass) && itemStack.getItem() instanceof ItemGTTool) {
                            maintenance.setMaintenanceFixed(i);
                            ToolHelper.damageItem(itemStack, null);
                            maintenance.storeTaped(false);
                        }
                    }
                }
            }

            compound.setTag("inventory", handler.serializeNBT());
            return EnumActionResult.SUCCESS;
        }
        return EnumActionResult.PASS;
    }

    @Override
    public ModularPanel buildUI(HandGuiData data, PanelSyncManager syncManager, UISettings settings) {
        syncManager.syncValue("item_label", new TJALabelSH());

        final ItemStack playerStack = data.getUsedItemStack();
        final NBTTagCompound compound = TJAItemUtils.getCompoundFromStack(playerStack);
        final FilteredItemStackHandler toolboxInventory = new FilteredItemStackHandler(18) {
            @Override
            protected void onContentsChanged(int slot) {
                compound.setTag("inventory", this.serializeNBT());
            }
        }.setItemStackPredicate((slot, stack) -> MetaItems.DUCT_TAPE.isItemEqual(stack) || stack.getItem() instanceof ItemGTTool);
        syncManager.addOpenListener(player -> toolboxInventory.deserializeNBT(compound.getCompoundTag("inventory")));
        syncManager.addCloseListener(player -> compound.setTag("inventory", toolboxInventory.serializeNBT()));

        return ModularPanel.defaultPanel("toolbox2.gui")
                .child(new TJALabelWidget()
                        .pos(7, -20)
                        .size(162, 20)
                        .background(TJAGuiTextures.MACHINE_LABEL)
                        .setLocale("metaitem.toolbox.name")
                        .setItemLabel(playerStack)
                        .syncHandler("item_label"))
                .child(new Grid()
                        .pos(7, 20)
                        .coverChildren()
                        .gridOfSizeWidth(toolboxInventory.getSlots(), 9, (x, y, i) -> new ItemSlot()
                                .slot(new TJAModularSlot(toolboxInventory, i))))
                .child(MUIUtils.createPlayerSlots(data.getPlayer(), playerStack));
    }

    @Override
    public void addInformation(ItemStack itemStack, List<String> lines) {
        lines.add(I18n.format("metaitem.toolbox.description"));
    }
}
