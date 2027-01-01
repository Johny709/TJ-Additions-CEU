package tja.items.behaviors;

import com.cleanroommc.modularui.factory.HandGuiData;
import com.cleanroommc.modularui.screen.ModularPanel;
import com.cleanroommc.modularui.screen.UISettings;
import com.cleanroommc.modularui.value.sync.BooleanSyncValue;
import com.cleanroommc.modularui.value.sync.PanelSyncManager;
import com.cleanroommc.modularui.widget.Widget;
import com.cleanroommc.modularui.widgets.SlotGroupWidget;
import com.cleanroommc.modularui.widgets.slot.ItemSlot;
import gregtech.api.items.gui.ItemUIFactory;
import gregtech.api.items.metaitem.stats.IItemBehaviour;
import gregtech.api.mui.GTGuiTextures;
import gregtech.api.mui.factory.MetaItemGuiFactory;
import gregtech.common.mui.widget.ScrollableTextWidget;
import net.minecraft.client.resources.I18n;
import net.minecraft.entity.player.EntityPlayer;
import net.minecraft.item.Item;
import net.minecraft.item.ItemStack;
import net.minecraft.nbt.NBTTagCompound;
import net.minecraft.tileentity.TileEntity;
import net.minecraft.util.*;
import net.minecraft.util.math.BlockPos;
import net.minecraft.util.text.TextComponentTranslation;
import net.minecraft.world.World;
import tja.TJA;
import tja.items.TJAMetaItems;
import tja.items.handlers.FilteredItemStackHandler;
import tja.mui.slot.TJAModularSlot;
import tja.mui.sync.TJALabelSH;
import tja.mui.widget.TJALabelWidget;
import tja.util.references.ObjectReference;

import javax.annotation.Nonnull;
import java.util.List;

public class NBTReaderBehavior implements IItemBehaviour, ItemUIFactory {

    private static final ResourceLocation OVERRIDE_KEY_LOCATION = new ResourceLocation(TJA.MOD_ID, "nbt_reader");

    @Override
    public void addPropertyOverride(@Nonnull Item item) {
        item.addPropertyOverride(OVERRIDE_KEY_LOCATION, (stack, world, entity) ->
                entity != null && (stack.getOrCreateSubCompound("NBTReader").hasKey("TEName") ||
                        stack.getOrCreateSubCompound("NBTReader").hasKey("NBTReaderSlot"))
                        ? 1.0F : 0.0F);
    }

    @Override
    public ActionResult<ItemStack> onItemRightClick(World world, EntityPlayer player, EnumHand hand) {
        final NBTTagCompound compound = player.getHeldItemMainhand().getOrCreateSubCompound("NBTReader");
        if (!player.isSneaking()) {
            if (!world.isRemote)
                MetaItemGuiFactory.open(player, hand);
        } else {
            compound.removeTag("TEName");
            compound.removeTag("TEData");
            if (world.isRemote)
                player.sendStatusMessage(new TextComponentTranslation("metaitem.nbt_reader.clear"), true);
        }
        return ActionResult.newResult(EnumActionResult.SUCCESS, player.getHeldItemMainhand());
    }

    @Override
    public EnumActionResult onItemUseFirst(EntityPlayer player, World world, BlockPos pos, EnumFacing side, float hitX, float hitY, float hitZ, EnumHand hand) {
        if (!player.isSneaking())
            return EnumActionResult.FAIL;
        final ItemStack stack = player.getHeldItem(EnumHand.MAIN_HAND);
        if (!TJAMetaItems.NBT_READER.isItemEqual(stack))
            return EnumActionResult.FAIL;
        final TileEntity tileEntity = world.getTileEntity(pos);
        if (tileEntity == null)
            return EnumActionResult.FAIL;
        final NBTTagCompound compound = stack.getOrCreateSubCompound("NBTReader");
        compound.setTag("TEData", tileEntity.writeToNBT(new NBTTagCompound()));
        compound.setString("TEName", tileEntity.getBlockType().getTranslationKey() + ".name");
        if (world.isRemote)
            player.sendStatusMessage(new TextComponentTranslation("metaitem.nbt_reader.saved",
                    new TextComponentTranslation(tileEntity.getBlockType().getTranslationKey() + ".name")), true);
        return EnumActionResult.SUCCESS;
    }

    @Override
    public ModularPanel buildUI(HandGuiData data, PanelSyncManager syncManager, UISettings settings) {
        final ItemStack playerStack = data.getUsedItemStack();
        final NBTTagCompound compound = playerStack.getOrCreateSubCompound("NBTReader");
        final String name = compound.getString("TEName");
        final String teData = compound.hasKey("TEData") ? compound.getTag("TEData").toString().replace(":", ":§e ")
                .replace(",", "\n§r ")
                .replace("[", "§b[§r")
                .replace("]", "§b]§r")
                .replace("{", "§b{§r")
                .replace("}", "§b}§r") : "";
        final ObjectReference<String> itemData = new ObjectReference<>("");
        final FilteredItemStackHandler largeItemStackHandler = new FilteredItemStackHandler(1, 64)
                .setOnContentsChangedPost((slot, stack) -> {
                    if (!stack.isEmpty()) {
                        itemData.setValue(stack.serializeNBT().toString().replace(":", ":§e ")
                                .replace(",", "\n§r ")
                                .replace("[", "§b[§r")
                                .replace("]", "§b]§r")
                                .replace("{", "§b{§r")
                                .replace("}", "§b}§r"));
                        compound.setTag("NBTReaderSlot", stack.serializeNBT());
                    } else {
                        itemData.setValue("");
                        compound.removeTag("NBTReaderSlot");
                    }
                });
        syncManager.syncValue("item_label", new TJALabelSH(() -> name));
        final BooleanSyncValue emptySlot = new BooleanSyncValue(() -> largeItemStackHandler.getStackInSlot(0).isEmpty());
        syncManager.syncValue("slot_empty", emptySlot);
        syncManager.addOpenListener(player -> {
            if (compound.hasKey("NBTReaderSlot")) {
                largeItemStackHandler.setStackInSlot(0, new ItemStack(compound.getCompoundTag("NBTReaderSlot")));
                itemData.setValue(largeItemStackHandler.getStackInSlot(0).serializeNBT().toString().replace(":", ":§e ")
                        .replace(",", "\n§r ")
                        .replace("[", "§b[§r")
                        .replace("]", "§b]§r")
                        .replace("{", "§b{§r")
                        .replace("}", "§b}§r"));
            }
        });
        syncManager.addCloseListener(player -> playerStack.getOrCreateSubCompound("NBTReader").merge(compound));
        return ModularPanel.defaultPanel("nbt_reader.gui", 200, 237)
                .child(new TJALabelWidget()
                        .pos(7, -18)
                        .size(162, 18)
                        .background(GTGuiTextures.BUTTON)
                        .setLocale("metaitem.nbt_reader.name")
                        .setItemLabel(playerStack)
                        .syncHandler("item_label"))
                .child(new Widget<>()
                        .pos(7, 4)
                        .size(188, 145)
                        .background(GTGuiTextures.DISPLAY))
                .child(new ItemSlot()
                        .bottom(7).right(8)
                        .slot(new TJAModularSlot(largeItemStackHandler, 0)))
                .child(new ScrollableTextWidget()
                        .pos(10, 7)
                        .size(181, 140)
                        .autoUpdate(true)
                        .textBuilder(textBuilder -> textBuilder.add(emptySlot.getBoolValue() ? teData : itemData.getValue())))
                .child(SlotGroupWidget.playerInventory(7, true, (i, slot) -> {
                    if (data.getPlayer().inventory.getStackInSlot(i) == playerStack)
                        slot.setEnabled(false);
                    return slot;
                }).left(7));
    }

    @Override
    public void addInformation(ItemStack itemStack, List<String> lines) {
        lines.add(I18n.format("metaitem.nbt_reader.description"));
    }
}
