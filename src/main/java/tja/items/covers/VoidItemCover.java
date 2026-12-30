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
import com.cleanroommc.modularui.utils.Alignment;
import com.cleanroommc.modularui.value.sync.BooleanSyncValue;
import com.cleanroommc.modularui.value.sync.PanelSyncManager;
import com.cleanroommc.modularui.value.sync.StringSyncValue;
import com.cleanroommc.modularui.widgets.SlotGroupWidget;
import com.cleanroommc.modularui.widgets.ToggleButton;
import com.cleanroommc.modularui.widgets.layout.Flow;
import com.cleanroommc.modularui.widgets.layout.Grid;
import com.cleanroommc.modularui.widgets.textfield.TextFieldWidget;
import gregtech.api.capability.GregtechTileCapabilities;
import gregtech.api.capability.IWorkable;
import gregtech.api.cover.CoverBase;
import gregtech.api.cover.CoverDefinition;
import gregtech.api.cover.CoverWithUI;
import gregtech.api.cover.CoverableView;
import gregtech.api.mui.GTGuiTextures;
import it.unimi.dsi.fastutil.objects.Object2ObjectMap;
import it.unimi.dsi.fastutil.objects.Object2ObjectOpenCustomHashMap;
import net.minecraft.entity.player.EntityPlayer;
import net.minecraft.entity.player.EntityPlayerMP;
import net.minecraft.item.ItemStack;
import net.minecraft.nbt.NBTTagCompound;
import net.minecraft.util.*;
import net.minecraft.util.text.TextFormatting;
import net.minecraftforge.common.capabilities.Capability;
import net.minecraftforge.items.CapabilityItemHandler;
import net.minecraftforge.items.IItemHandler;
import tja.integration.ae2.ITIckSetter;
import tja.items.handlers.LargeItemStackHandler;
import tja.mui.MUIUtils;
import tja.mui.TJAGuiTextures;
import tja.mui.sync.TJALabelSH;
import tja.mui.sync.TJAPhantomItemSlotSH;
import tja.mui.widget.TJALabelWidget;
import tja.mui.widget.TJAPhantomItemSlotWidget;
import tja.textures.TJATextures;
import tja.util.map.Strategies;

import javax.annotation.Nonnull;
import java.util.regex.Pattern;

public class VoidItemCover extends CoverBase implements ITickable, CoverWithUI, IWorkable, ITIckSetter {

    protected final Object2ObjectMap<ItemStack, ItemStack> itemType = new Object2ObjectOpenCustomHashMap<>(Strategies.ITEMSTACK_STRATEGY);
    protected final LargeItemStackHandler itemFilter = new LargeItemStackHandler(this.slotAmount(), Integer.MAX_VALUE);
    protected final IItemHandler itemHandler;
    protected boolean isWorking;
    protected int tickTime = 20;

    public VoidItemCover(@Nonnull CoverDefinition definition, @Nonnull CoverableView coverableView, @Nonnull EnumFacing attachedSide) {
        super(definition, coverableView, attachedSide);
        this.itemHandler = coverableView.getCapability(CapabilityItemHandler.ITEM_HANDLER_CAPABILITY, attachedSide);
    }

    @Override
    public boolean canAttach(@Nonnull CoverableView coverableView, @Nonnull EnumFacing enumFacing) {
        return coverableView.getCapability(CapabilityItemHandler.ITEM_HANDLER_CAPABILITY, enumFacing) != null;
    }

    @Override
    public void renderCover(@Nonnull CCRenderState ccRenderState,
                            @Nonnull Matrix4 matrix4,
                            @Nonnull IVertexOperation[] iVertexOperations,
                            @Nonnull Cuboid6 cuboid6,
                            @Nonnull BlockRenderLayer blockRenderLayer) {
        TJATextures.VOID_ITEM_COVER_OVERLAY.renderSided(this.getAttachedSide(), cuboid6, ccRenderState, iVertexOperations, matrix4);
        TJATextures.OUTSIDE_OVERLAY_BASE.renderSided(this.getAttachedSide(), cuboid6, ccRenderState, iVertexOperations, matrix4);
    }

    @Nonnull
    @Override
    public EnumActionResult onScrewdriverClick(@Nonnull EntityPlayer player, @Nonnull EnumHand hand, @Nonnull CuboidRayTraceResult hitResult) {
        if (!this.getWorld().isRemote)
            this.openUI((EntityPlayerMP) player);
        return EnumActionResult.SUCCESS;
    }

    @Override
    public ModularPanel buildUI(SidedPosGuiData data, PanelSyncManager syncManager, UISettings settings) {
        syncManager.syncValue("machine_label", new TJALabelSH());
        syncManager.syncValue("working", new BooleanSyncValue(this::isWorkingEnabled, this::setWorkingEnabled));
        syncManager.syncValue("reset", new BooleanSyncValue(() -> false, this::onReset));

        final Icon detail = GTGuiTextures.BUTTON_POWER_DETAIL.asIcon().size(18, 6).marginTop(24);
        final IPanelHandler tickPanel = syncManager.syncedPanel("tick.panel", true,
                (panelBuilder, subPanel) -> MUIUtils.createTicksPanel(panelBuilder, subPanel, this));
        syncManager.syncValue("tick_open", new BooleanSyncValue(tickPanel::isPanelOpen, value -> {
            if (!value && tickPanel.isPanelOpen()) {
                tickPanel.closePanel();
            } else if (value)
                tickPanel.openPanel();
        }));
        return ModularPanel.defaultPanel(this.getPickItem().getDisplayName() + ".gui", 200, 169)
                .child(new TJALabelWidget()
                        .pos(7, -18)
                        .size(162, 18)
                        .background(GTGuiTextures.BUTTON)
                        .setLocale(this.getName())
                        .setItemLabel(this.getPickItem())
                        .syncHandler("machine_label"))
                .childIf(this.slotAmount() == 9, () -> new Grid()
                        .pos(72, 8)
                        .size(54)
                        .gridOfSizeWidth(this.itemFilter.getSlots(), 3, (x, y, i) -> new TJAPhantomItemSlotWidget()
                                .syncHandler(new TJAPhantomItemSlotSH(this.itemFilter, i, item -> {
                                    if (item.isEmpty()) return;
                                    this.itemType.put(item, item);
                                }, this.itemType::remove).setPutItemsPredicate(item -> !this.itemType.containsKey(item)))))
                .child(new TextFieldWidget()
                        .left(7).bottom(88)
                        .size(162, 18)
                        .setMaxLength(10)
                        .autoUpdateOnChange(true)
                        .setValidator(MUIUtils::numberValidatorInt)
                        .setPattern(Pattern.compile("\\*?[0-9_]*\\*?"))
                        .addTooltipLine(IKey.lang("tja.machine.universal.ticks.operation"))
                        .value(new StringSyncValue(() -> String.valueOf(this.getTickTime()), s ->
                                this.setTickTime(Long.parseLong(MUIUtils.numberValidatorInt(s))))))
                .child(Flow.col()
                        .right(8).bottom(7)
                        .size(18, 115)
                        .mainAxisAlignment(Alignment.MainAxis.END)
                        .crossAxisAlignment(Alignment.CrossAxis.START)
                        .reverseLayout(true)
                        .child(new ToggleButton()
                                .disableHoverBackground()
                                .overlay(true, detail, GTGuiTextures.BUTTON_POWER[1])
                                .overlay(false, detail, GTGuiTextures.BUTTON_POWER[0])
                                .addTooltip(false, IKey.lang("tja.machine.universal.power_off"))
                                .addTooltip(true, IKey.lang("tja.machine.universal.power_on"))
                                .addTooltipLine(IKey.lang("tja.machine.universal.power_toggle")
                                        .style(TextFormatting.GRAY))
                                .syncHandler("working"))
                        .child(GTGuiTextures.GREGTECH_LOGO.asWidget()
                                .marginBottom(4))
                        .child(new ToggleButton()
                                .marginBottom(18)
                                .overlay(TJAGuiTextures.TOGGLE_RESET_BUTTON)
                                .addTooltipLine(IKey.lang("tja.machine.universal.reset"))
                                .syncHandler("reset"))
                        .child(new ToggleButton()
                                .marginBottom(4)
                                .overlay(GTGuiTextures.FILTER_SETTINGS_OVERLAY)
                                .addTooltipLine(IKey.lang("tja.machine.universal.configure.ticks_operation"))
                                .syncHandler("tick_open")))
                .child(SlotGroupWidget.playerInventory(false)
                        .left(7).bottom(7));
    }

    @Override
    public void update() {
        if (this.isWorking && this.getOffsetTimer() % this.tickTime == 0) {
            for (int i = 0; i < this.itemHandler.getSlots(); i++) {
                final ItemStack stack = this.itemHandler.getStackInSlot(i);
                if (stack.isEmpty() || !this.itemType.containsKey(stack)) continue;
                this.itemHandler.extractItem(i, Integer.MAX_VALUE, false);
            }
        }
    }

    @Override
    public void writeToNBT(@Nonnull NBTTagCompound tagCompound) {
        super.writeToNBT(tagCompound);
        tagCompound.setInteger("tickTime", this.tickTime);
        tagCompound.setBoolean("isWorking", this.isWorking);
        tagCompound.setTag("itemFilter", this.itemFilter.serializeNBT());
    }

    @Override
    public void readFromNBT(@Nonnull NBTTagCompound tagCompound) {
        super.readFromNBT(tagCompound);
        this.tickTime = Math.max(1, tagCompound.getInteger("tickTime"));
        this.isWorking = tagCompound.getBoolean("isWorking");
        this.itemFilter.deserializeNBT(tagCompound.getCompoundTag("itemFilter"));
        for (int i = 0; i < this.itemFilter.getSlots(); i++) {
            final ItemStack stack = this.itemFilter.getStackInSlot(i);
            if (stack.isEmpty()) continue;
            this.itemType.put(stack, stack);
        }
    }

    @Override
    public <T> T getCapability(@Nonnull Capability<T> capability, T defaultValue) {
        if (capability == GregtechTileCapabilities.CAPABILITY_WORKABLE)
            return GregtechTileCapabilities.CAPABILITY_WORKABLE.cast(this);
        return null;
    }

    public String getName() {
        return "metaitem.void_item_cover.name";
    }

    protected int slotAmount() {
        return 9;
    }

    private void onReset(boolean reset) {
        this.tickTime = 1;
        this.markAsDirty();
    }

    @Override
    public void setTickTime(long tickTime) {
        this.tickTime = (int) Math.max(1, Math.min(Integer.MAX_VALUE, tickTime));
        this.markAsDirty();
    }

    @Override
    public int getTickTime() {
        return tickTime;
    }

    @Override
    public int getProgress() {
        return (int) this.getOffsetTimer() % this.tickTime;
    }

    @Override
    public int getMaxProgress() {
        return this.tickTime;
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
    public void setWorkingEnabled(boolean b) {
        this.isWorking = b;
        this.markAsDirty();
    }
}
