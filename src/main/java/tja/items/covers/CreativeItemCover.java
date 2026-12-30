package tja.items.covers;

import codechicken.lib.raytracer.CuboidRayTraceResult;
import codechicken.lib.render.CCRenderState;
import codechicken.lib.render.pipeline.IVertexOperation;
import codechicken.lib.vec.Cuboid6;
import codechicken.lib.vec.Matrix4;
import com.cleanroommc.modularui.api.IPanelHandler;
import com.cleanroommc.modularui.api.drawable.IKey;
import com.cleanroommc.modularui.drawable.Icon;
import com.cleanroommc.modularui.factory.SidedPosGuiData;
import com.cleanroommc.modularui.screen.ModularPanel;
import com.cleanroommc.modularui.screen.UISettings;
import com.cleanroommc.modularui.value.sync.*;
import com.cleanroommc.modularui.widgets.SlotGroupWidget;
import com.cleanroommc.modularui.widgets.ToggleButton;
import com.cleanroommc.modularui.widgets.layout.Flow;
import com.cleanroommc.modularui.widgets.textfield.TextFieldWidget;
import gregtech.api.capability.GregtechTileCapabilities;
import gregtech.api.capability.IWorkable;
import gregtech.api.cover.CoverBase;
import gregtech.api.cover.CoverDefinition;
import gregtech.api.cover.CoverWithUI;
import gregtech.api.cover.CoverableView;
import gregtech.api.mui.GTGuiTextures;
import net.minecraft.entity.player.EntityPlayer;
import net.minecraft.entity.player.EntityPlayerMP;
import net.minecraft.item.ItemStack;
import net.minecraft.nbt.NBTTagCompound;
import net.minecraft.network.PacketBuffer;
import net.minecraft.util.*;
import net.minecraft.util.text.TextFormatting;
import net.minecraftforge.common.capabilities.Capability;
import net.minecraftforge.items.CapabilityItemHandler;
import net.minecraftforge.items.IItemHandler;
import tja.integration.ae2.IItemConfigSetter;
import tja.integration.ae2.ITIckSetter;
import tja.items.handlers.LargeItemStackHandler;
import tja.mui.MUIUtils;
import tja.mui.sync.SelectionWidgetGroupSH;
import tja.mui.sync.TJALabelSH;
import tja.mui.sync.TJAPhantomItemSlotSH;
import tja.mui.widget.SelectionWidgetGroup;
import tja.mui.widget.TJALabelWidget;
import tja.mui.widget.TJAPhantomItemSlotWidget;
import tja.textures.TJATextures;
import tja.util.TJAItemUtils;

import javax.annotation.Nonnull;

import java.util.regex.Pattern;


public class CreativeItemCover extends CoverBase implements ITickable, CoverWithUI, IWorkable, ITIckSetter, IItemConfigSetter {

    private final LargeItemStackHandler itemFilter = new LargeItemStackHandler(9, Integer.MAX_VALUE);
    private final IItemHandler itemHandler;
    private boolean isWorking;
    private int speed = 1;

    public CreativeItemCover(@Nonnull CoverDefinition definition, @Nonnull CoverableView coverableView, @Nonnull EnumFacing attachedSide) {
        super(definition, coverableView, attachedSide);
        this.itemHandler = coverableView.getCapability(CapabilityItemHandler.ITEM_HANDLER_CAPABILITY, attachedSide);
    }

    @Override
    public boolean canAttach(@Nonnull CoverableView coverableView, @Nonnull EnumFacing enumFacing) {
        return coverableView.getCapability(CapabilityItemHandler.ITEM_HANDLER_CAPABILITY, enumFacing) != null;
    }

    @Nonnull
    @Override
    public EnumActionResult onScrewdriverClick(@Nonnull EntityPlayer player, @Nonnull EnumHand hand, @Nonnull CuboidRayTraceResult hitResult) {
        if (!this.getWorld().isRemote)
            this.openUI((EntityPlayerMP) player);
        return EnumActionResult.SUCCESS;
    }

    @Override
    public ModularPanel buildUI(SidedPosGuiData guiData, PanelSyncManager syncManager, UISettings settings) {
        syncManager.syncValue("machine_label", new TJALabelSH());
        syncManager.syncValue("is_working", new BooleanSyncValue(() -> this.isWorking, this::setWorking));
        final SelectionWidgetGroupSH selectionWidgetGroupSH = new SelectionWidgetGroupSH();
        syncManager.syncValue("selection", selectionWidgetGroupSH);

        final Icon detail = GTGuiTextures.BUTTON_POWER_DETAIL.asIcon().size(18, 6).marginTop(24);
        final IPanelHandler tickPanel = syncManager.syncedPanel("tick.panel", true,
                (sync, handler) -> MUIUtils.createTicksPanel(sync, handler, this));
        syncManager.syncValue("tick_open", new BooleanSyncValue(tickPanel::isPanelOpen, value -> {
            if (!value && tickPanel.isPanelOpen()) {
                tickPanel.closePanel();
            } else if (value)
                tickPanel.openPanel();
        }));
        final IPanelHandler itemConfig = syncManager.syncedPanel("item_config.panel", true,
                (panelBuilder, subPanel) ->
                        MUIUtils.createItemConfigPanel(panelBuilder, subPanel, this, selectionWidgetGroupSH));
        selectionWidgetGroupSH.setIndexListener(i -> {
            if (!itemConfig.isPanelOpen() && syncManager.isClient())
                itemConfig.openPanel();
        });
        return ModularPanel.defaultPanel("creative_item_cover_gui", 200, 187)
                .child(new TJALabelWidget()
                        .pos(7, -18)
                        .size(162, 18)
                        .background(GTGuiTextures.BUTTON)
                        .setLocale("metaitem.creative_item_cover.name")
                        .setItemLabel(this.getPickItem())
                        .syncHandler("machine_label"))
                .child(new SelectionWidgetGroup()
                        .pos(61, 25)
                        .size(54)
                        .gridOfSizeWidth(this.itemFilter.getSlots(), 3, (x, y, i) -> new TJAPhantomItemSlotWidget()
                                .syncHandler(new TJAPhantomItemSlotSH(this.itemFilter, i)))
                        .syncHandler("selection"))
                .child(new TextFieldWidget()
                        .pos(7, 82)
                        .size(162, 18)
                        .setMaxLength(10)
                        .autoUpdateOnChange(true)
                        .setValidator(MUIUtils::numberValidatorInt)
                        .setPattern(Pattern.compile("\\*?[0-9_]*\\*?"))
                        .addTooltipLine(IKey.lang("tja.machine.universal.ticks.operation"))
                        .value(new StringSyncValue(() -> String.valueOf(this.getTickTime()), s ->
                                this.setTickTime(Long.parseLong(MUIUtils.numberValidatorInt(s))))))
                .child(Flow.col()
                        .pos(174, 82)
                        .size(18, 54)
                        .child(new ToggleButton()
                                .overlay(GTGuiTextures.FILTER_SETTINGS_OVERLAY)
                                .addTooltipLine(IKey.lang("tja.machine.universal.configure.ticks_operation"))
                                .syncHandler("tick_open"))
                        .child(new ToggleButton()
                                .top(80)
                                .disableHoverBackground()
                                .overlay(true, detail, GTGuiTextures.BUTTON_POWER[1])
                                .overlay(false, detail, GTGuiTextures.BUTTON_POWER[0])
                                .addTooltip(false, IKey.lang("tja.machine.universal.power_off"))
                                .addTooltip(true, IKey.lang("tja.machine.universal.power_on"))
                                .addTooltipLine(IKey.lang("tja.machine.universal.power_toggle")
                                        .style(TextFormatting.GRAY))
                                .syncHandler("is_working")))
                .child(SlotGroupWidget.playerInventory(false)
                        .left(7).bottom(7));
    }

    @Override
    public void renderCover(@Nonnull CCRenderState ccRenderState,
                            @Nonnull Matrix4 matrix4,
                            @Nonnull IVertexOperation[] iVertexOperations,
                            @Nonnull Cuboid6 cuboid6,
                            @Nonnull BlockRenderLayer blockRenderLayer) {
        TJATextures.CREATIVE_FLUID_COVER_OVERLAY.renderSided(this.getAttachedSide(), ccRenderState, matrix4, iVertexOperations);
    }

    @Override
    public void update() {
        if (this.isWorking && this.getOffsetTimer() % this.speed == 0) {
            for (int i = 0; i < 9; i++) {
                final ItemStack filterStack = this.itemFilter.getStackInSlot(i).copy();
                TJAItemUtils.insertIntoItemHandlerNotifiable(this.itemHandler, filterStack, false);
            }
        }
    }

    @Override
    public void writeInitialSyncData(@Nonnull PacketBuffer packetBuffer) {
        packetBuffer.writeBoolean(this.isWorking);
        packetBuffer.writeInt(this.speed);
    }

    @Override
    public void readInitialSyncData(@Nonnull PacketBuffer packetBuffer) {
        this.isWorking = packetBuffer.readBoolean();
        this.speed = packetBuffer.readInt();
    }

    @Override
    public void writeToNBT(@Nonnull NBTTagCompound data) {
        super.writeToNBT(data);
        data.setTag("itemFilter", this.itemFilter.serializeNBT());
        data.setInteger("speed", this.speed);
        data.setBoolean("isWorking", this.isWorking);
    }

    @Override
    public void readFromNBT(@Nonnull NBTTagCompound data) {
        super.readFromNBT(data);
        this.itemFilter.deserializeNBT(data.getCompoundTag("itemFilter"));
        this.speed = Math.max(1, data.getInteger("speed"));
        this.isWorking = data.getBoolean("isWorking");
    }

    @Override
    public <T> T getCapability(@Nonnull Capability<T> capability, T defaultValue) {
        if (capability == GregtechTileCapabilities.CAPABILITY_WORKABLE)
            return GregtechTileCapabilities.CAPABILITY_WORKABLE.cast(this);
        return null;
    }

    @Override
    public void setItemCount(long count, int index) {
        if (index < 0 || index >= this.itemFilter.getSlots()) return;
        final ItemStack stack = this.itemFilter.getStackInSlot(index);
        if (stack.isEmpty()) return;
        stack.setCount((int) Math.min(Integer.MAX_VALUE, count));
        this.markAsDirty();
    }

    @Override
    public int getItemCount(int index) {
        return index >= 0 && index < this.itemFilter.getSlots() ? this.itemFilter.getStackInSlot(index).getCount() : 0;
    }

    private void setWorking(boolean isWorking) {
        this.isWorking = isWorking;
        this.markAsDirty();
    }

    @Override
    public int getProgress() {
        return (int) this.getOffsetTimer() % this.speed;
    }

    @Override
    public int getMaxProgress() {
        return this.speed;
    }

    @Override
    public boolean isActive() {
        return this.isWorking;
    }

    @Override
    public boolean isWorkingEnabled() {
        return this.isWorking;
    }

    @Override
    public void setWorkingEnabled(boolean b) {}

    @Override
    public void setTickTime(long tickTime) {
        this.speed = (int) Math.max(1, Math.min(Integer.MAX_VALUE, tickTime));
        this.markAsDirty();
    }

    @Override
    public int getTickTime() {
        return this.speed;
    }
}
