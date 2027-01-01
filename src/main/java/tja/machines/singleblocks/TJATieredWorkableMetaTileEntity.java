package tja.machines.singleblocks;

import codechicken.lib.raytracer.CuboidRayTraceResult;
import com.cleanroommc.modularui.api.drawable.IKey;
import com.cleanroommc.modularui.screen.ModularPanel;
import com.cleanroommc.modularui.screen.UISettings;
import com.cleanroommc.modularui.utils.Alignment;
import com.cleanroommc.modularui.value.sync.BooleanSyncValue;
import com.cleanroommc.modularui.value.sync.DoubleSyncValue;
import com.cleanroommc.modularui.value.sync.PanelSyncManager;
import com.cleanroommc.modularui.widget.Widget;
import com.cleanroommc.modularui.widgets.ProgressWidget;
import com.cleanroommc.modularui.widgets.SlotGroupWidget;
import com.cleanroommc.modularui.widgets.ToggleButton;
import com.cleanroommc.modularui.widgets.layout.Flow;
import com.cleanroommc.modularui.widgets.slot.ItemSlot;
import gregtech.api.capability.*;
import gregtech.api.cover.CoverRayTracer;
import gregtech.api.mui.GTGuiTextures;
import gregtech.api.mui.MetaTileEntityGuiData;
import net.minecraft.entity.player.EntityPlayer;
import net.minecraft.nbt.NBTTagCompound;
import net.minecraft.network.PacketBuffer;
import net.minecraft.util.EnumFacing;
import net.minecraft.util.EnumHand;
import net.minecraft.util.ResourceLocation;
import net.minecraft.util.text.TextComponentTranslation;
import net.minecraft.util.text.TextFormatting;
import net.minecraftforge.items.ItemStackHandler;
import tja.capability.IJEIRecipeUID;
import tja.capability.TJADataCodes;
import tja.capability.handler.IMachineHandler;
import tja.mui.TJAGuiTextures;
import tja.mui.sync.TJALabelSH;
import tja.mui.widget.TJALabelWidget;

import javax.annotation.Nonnull;

/**
 * Serves as a basis to implement your own recipe or workable handler for single blocks.
 */
public abstract class TJATieredWorkableMetaTileEntity extends TJATieredMetaTileEntity implements IActiveOutputSide,
        IMachineHandler,
        IJEIRecipeUID,
        IControllable {

    protected final ItemStackHandler chargerInventory;
    protected VoidingMode voidingMode = VoidingMode.VOID_NONE;
    private EnumFacing outputFacing = this.getInitialFacing();
    private boolean allowInputFromOutputSide;
    private boolean isItemAutoOutput;
    private boolean isFluidAutoOutput;
    private boolean isVoidingItems;
    private boolean isVoidingFluids;

    public TJATieredWorkableMetaTileEntity(ResourceLocation metaTileEntityId, int tier) {
        super(metaTileEntityId, tier);
        this.chargerInventory = new ItemStackHandler(1) {
            @Override
            public int getSlotLimit(int slot) {
                return 1;
            }
        };
    }

    @Override
    public void update() {
        super.update();
        if (!this.getWorld().isRemote) {
            final IElectricItem chargerContainer = this.chargerInventory.getStackInSlot(0)
                    .getCapability(GregtechCapabilities.CAPABILITY_ELECTRIC_ITEM, null);
            if (chargerContainer != null && this.energyContainer.getEnergyStored() >= this.getMaxVoltage()) {
                this.energyContainer.removeEnergy(chargerContainer.charge(this.getMaxVoltage(), 1, true, false));
            }
            if (this.getOffsetTimer() % 5 == 0) {
                if (this.isItemAutoOutput)
                    this.pushItemsIntoNearbyHandlers(this.outputFacing);
                if (this.isFluidAutoOutput)
                    this.pushFluidsIntoNearbyHandlers(this.outputFacing);
            }
        }
    }

    @Override
    public @Nonnull ModularPanel buildUI(MetaTileEntityGuiData data, PanelSyncManager syncManager, UISettings settings) {
        syncManager.syncValue("machine_label", new TJALabelSH(this::getRecipeUid));
        syncManager.syncValue("progress", new DoubleSyncValue(() -> this.getMaxProgress() == 0 ? 0 :
                1.0 * this.getProgress() / this.getMaxProgress()));
        syncManager.syncValue("item_auto_output", new BooleanSyncValue(this::isAutoOutputItems, this::setItemAutoOutput));
        syncManager.syncValue("fluid_auto_output", new BooleanSyncValue(this::isAutoOutputFluids, this::setFluidAutoOutput));
        syncManager.syncValue("void_items", new BooleanSyncValue(this::isVoidingItems, this::setVoidingItems));
        syncManager.syncValue("void_fluids", new BooleanSyncValue(this::isVoidingFluids, this::setVoidingFluids));

        return ModularPanel.defaultPanel(this.getMetaFullName() + ".gui", 200, 166)
                .child(new TJALabelWidget()
                        .pos(7, -20)
                        .size(162, 20)
                        .background(TJAGuiTextures.MACHINE_LABEL)
                        .setLocale(this.getMetaFullName())
                        .setItemLabel(this.getStackForm())
                        .syncHandler("machine_label"))
                .child(Flow.col()
                        .right(8).bottom(7)
                        .size(18, 115)
                        .mainAxisAlignment(Alignment.MainAxis.END)
                        .crossAxisAlignment(Alignment.CrossAxis.START)
                        .reverseLayout(true)
                        .child(GTGuiTextures.GREGTECH_LOGO.asWidget())
                        .child(new ItemSlot()
                                .marginBottom(4)
                                .background(GTGuiTextures.SLOT, GTGuiTextures.CHARGER_OVERLAY)
                                .addTooltipLine(IKey.lang("gregtech.gui.charger_slot.tooltip"))
                                .slot(this.chargerInventory, 0))
                        .childIf(this.exportFluids.getTanks() > 0, () -> new ToggleButton()
                                .overlay(GTGuiTextures.BUTTON_FLUID_OUTPUT)
                                .addTooltip(false, IKey.lang("gregtech.gui.fluid_auto_output.tooltip.disabled"))
                                .addTooltip(true, IKey.lang("gregtech.gui.fluid_auto_output.tooltip.enabled"))
                                .addTooltipLine(IKey.lang("tja.machine.universal.auto_output")
                                        .style(TextFormatting.GRAY))
                                .syncHandler("fluid_auto_output"))
                        .childIf(this.exportFluids.getTanks() < 1, () -> new Widget<>()
                                .background(GTGuiTextures.SLOT, GTGuiTextures.BUTTON_X)
                                .addTooltipLine(IKey.lang("tja.machine.universal.button_fluid_output.unavailable")))
                        .childIf(this.exportItems.getSlots() > 0, () -> new ToggleButton()
                                .overlay(GTGuiTextures.BUTTON_ITEM_OUTPUT)
                                .addTooltip(false, IKey.lang("gregtech.gui.item_auto_output.tooltip.disabled"))
                                .addTooltip(true, IKey.lang("gregtech.gui.item_auto_output.tooltip.enabled"))
                                .addTooltipLine(IKey.lang("tja.machine.universal.auto_output")
                                        .style(TextFormatting.GRAY))
                                .syncHandler("item_auto_output"))
                        .childIf(this.exportItems.getSlots() < 1, () -> new Widget<>()
                                .background(GTGuiTextures.SLOT, GTGuiTextures.BUTTON_X)
                                .addTooltipLine(IKey.lang("tja.machine.universal.button_item_output.unavailable")))
                        .childIf(this.exportFluids.getTanks() > 0, () -> new ToggleButton()
                                .marginBottom(4)
                                .overlay(GTGuiTextures.FLUID_VOID_OVERLAY)
                                .addTooltip(false, IKey.lang("tja.machine.universal.toggle.fluid_voiding.disabled"))
                                .addTooltip(true, IKey.lang("tja.machine.universal.toggle.fluid_voiding.enabled"))
                                .syncHandler("void_fluids"))
                        .childIf(this.exportFluids.getTanks() < 1, () -> new Widget<>()
                                .marginBottom(4)
                                .background(GTGuiTextures.SLOT, GTGuiTextures.BUTTON_X)
                                .addTooltipLine(IKey.lang("tja.machine.universal.button_void_fluids.unavailable")))
                        .childIf(this.exportItems.getSlots() > 0, () -> new ToggleButton()
                                .overlay(GTGuiTextures.ITEM_VOID_OVERLAY)
                                .addTooltip(false, IKey.lang("tja.machine.universal.toggle.item_voiding.disabled"))
                                .addTooltip(true, IKey.lang("tja.machine.universal.toggle.item_voiding.enabled"))
                                .syncHandler("void_items"))
                        .childIf(this.exportItems.getSlots() < 1, () -> new Widget<>()
                                .background(GTGuiTextures.SLOT, GTGuiTextures.BUTTON_X)
                                .addTooltipLine(IKey.lang("tja.machine.universal.button_void_items.unavailable"))))
                .childIf(this.getMaxProgress() >= 0, () -> new ProgressWidget()
                        .leftRel(0.4f)
                        .topRelAnchor(0.25f, 0.5f)
                        .size(22)
                        .texture(GTGuiTextures.PROGRESS_BAR_ARROW, 22)
                        .syncHandler("progress"))
                .child(SlotGroupWidget.playerInventory(false)
                        .left(7).bottom(7));
    }


    @Override
    public boolean onScrewdriverClick(EntityPlayer playerIn, EnumHand hand, EnumFacing facing, CuboidRayTraceResult hitResult) {
        final EnumFacing hitFacing = CoverRayTracer.determineGridSideHit(hitResult);
        if (facing == this.getOutputFacing() || (hitFacing == this.getOutputFacing() && playerIn.isSneaking())) {
            if (!this.getWorld().isRemote) {
                if (this.isAllowInputFromOutputSideItems()) {
                    this.setAllowInputFromOutputSide(false);
                    playerIn.sendMessage(new TextComponentTranslation("gregtech.machine.basic.input_from_output_side.disallow"));
                } else {
                    this.setAllowInputFromOutputSide(true);
                    playerIn.sendMessage(new TextComponentTranslation("gregtech.machine.basic.input_from_output_side.allow"));
                }
            }
            return true;
        }
        return super.onScrewdriverClick(playerIn, hand, facing, hitResult);
    }

    @Override
    public boolean onWrenchClick(EntityPlayer playerIn, EnumHand hand, EnumFacing facing, CuboidRayTraceResult hitResult) {
        if (!playerIn.isSneaking()) {
            final EnumFacing currentOutputSide = this.getOutputFacing();
            if (currentOutputSide == facing || this.getFrontFacing() == facing) {
                return false;
            }
            if (!this.getWorld().isRemote) {
                this.setOutputFacing(facing);
            }
            return true;
        }
        return super.onWrenchClick(playerIn, hand, facing, hitResult);
    }

    @Override
    public void receiveCustomData(int dataId, @Nonnull PacketBuffer buf) {
        super.receiveCustomData(dataId, buf);
        if (dataId == GregtechDataCodes.UPDATE_OUTPUT_FACING) {
            this.setOutputFacing(EnumFacing.VALUES[buf.readByte()]);
        } else if (dataId == GregtechDataCodes.UPDATE_AUTO_OUTPUT_ITEMS) {
            this.setItemAutoOutput(buf.readBoolean());
        } else if (dataId == GregtechDataCodes.UPDATE_AUTO_OUTPUT_FLUIDS) {
            this.setFluidAutoOutput(buf.readBoolean());
        } else if (dataId == GregtechDataCodes.UPDATE_IS_VOIDING) {
            this.setVoidingMode(buf.readInt());
        } else if (dataId == TJADataCodes.VOIDING_ITEMS) {
            this.setVoidingItems(buf.readBoolean());
        } else if (dataId == TJADataCodes.VOIDING_FLUIDS) {
            this.setVoidingFluids(buf.readBoolean());
        }
        this.scheduleRenderUpdate();
    }

    @Override
    public void writeInitialSyncData(@Nonnull PacketBuffer buf) {
        super.writeInitialSyncData(buf);
        buf.writeBoolean(this.isItemAutoOutput);
        buf.writeBoolean(this.isFluidAutoOutput);
        buf.writeInt(this.outputFacing.getIndex());
        buf.writeBoolean(this.allowInputFromOutputSide);
        buf.writeInt(this.voidingMode.ordinal());
        buf.writeBoolean(this.isVoidingItems);
        buf.writeBoolean(this.isVoidingFluids);
    }

    @Override
    public void receiveInitialSyncData(@Nonnull PacketBuffer buf) {
        super.receiveInitialSyncData(buf);
        this.isItemAutoOutput = buf.readBoolean();
        this.isFluidAutoOutput = buf.readBoolean();
        this.outputFacing = EnumFacing.VALUES[buf.readInt()];
        this.allowInputFromOutputSide = buf.readBoolean();
        this.voidingMode = VoidingMode.values()[buf.readInt()];
        this.isVoidingItems = buf.readBoolean();
        this.isVoidingFluids = buf.readBoolean();
    }

    @Override
    public NBTTagCompound writeToNBT(NBTTagCompound data) {
        super.writeToNBT(data);
        data.setBoolean("isItemAutoOutput", this.isItemAutoOutput);
        data.setBoolean("isFluidAutoOutput", this.isFluidAutoOutput);
        data.setBoolean("allowInputFromOutputSide", this.allowInputFromOutputSide);
        data.setInteger("outputFacing", this.outputFacing.getIndex());
        data.setInteger("voidingMode", this.voidingMode.ordinal());
        data.setBoolean("voidingItems", this.isVoidingItems);
        data.setBoolean("voidingFluids", this.isVoidingFluids);
        return data;
    }

    @Override
    public void readFromNBT(NBTTagCompound data) {
        super.readFromNBT(data);
        this.isItemAutoOutput = data.getBoolean("isItemAutoOutput");
        this.isFluidAutoOutput = data.getBoolean("isFluidAutoOutput");
        this.allowInputFromOutputSide = data.getBoolean("allowInputFromOutputSide");
        this.outputFacing = EnumFacing.VALUES[data.getInteger("outputFacing")];
        this.voidingMode = VoidingMode.values()[data.getInteger("voidingMode")];
        this.isVoidingItems = data.getBoolean("voidingItems");
        this.isVoidingFluids = data.getBoolean("voidingFluids");
    }

    protected void setOutputFacing(EnumFacing outputFacing) {
        this.outputFacing = outputFacing;
        if (!this.getWorld().isRemote) {
            this.getHolder().notifyBlockUpdate();
            this.writeCustomData(GregtechDataCodes.UPDATE_OUTPUT_FACING, buf -> buf.writeByte(outputFacing.getIndex()));
            this.markDirty();
        }
    }

    protected void setItemAutoOutput(boolean isItemAutoOutput) {
        this.isItemAutoOutput = isItemAutoOutput;
        if (!this.getWorld().isRemote) {
            this.writeCustomData(GregtechDataCodes.UPDATE_AUTO_OUTPUT_ITEMS, buffer -> buffer.writeBoolean(isItemAutoOutput));
            this.markDirty();
        }
    }

    protected void setFluidAutoOutput(boolean isFluidAutoOutput) {
        this.isFluidAutoOutput = isFluidAutoOutput;
        if (!this.getWorld().isRemote) {
            this.writeCustomData(GregtechDataCodes.UPDATE_AUTO_OUTPUT_FLUIDS, buffer -> buffer.writeBoolean(isFluidAutoOutput));
            this.markDirty();
        }
    }

    public void setVoidingItems(boolean isVoidingItems) {
        this.isVoidingItems = isVoidingItems;
        final int voidingMode = this.isVoidingItems && this.isVoidingFluids ? 3 : this.isVoidingFluids ? 2 : this.isVoidingItems ? 1 : 0;
        this.setVoidingMode(voidingMode);
        if (!this.getWorld().isRemote) {
            this.writeCustomData(TJADataCodes.VOIDING_ITEMS, buffer -> buffer.writeBoolean(this.isVoidingItems));
            this.markDirty();
        }
    }

    public void setVoidingFluids(boolean isVoidingFluids) {
        this.isVoidingFluids = isVoidingFluids;
        final int voidingMode = this.isVoidingItems && this.isVoidingFluids ? 3 : this.isVoidingFluids ? 2 : this.isVoidingItems ? 1 : 0;
        this.setVoidingMode(voidingMode);
        if (!this.getWorld().isRemote) {
            this.writeCustomData(TJADataCodes.VOIDING_FLUIDS, buffer -> buffer.writeBoolean(this.isVoidingFluids));
            this.markDirty();
        }
    }

    public void setVoidingMode(int voidingMode) {
        this.voidingMode = VoidingMode.values()[voidingMode];
        if (!this.getWorld().isRemote) {
            this.writeCustomData(GregtechDataCodes.UPDATE_IS_VOIDING, buffer -> buffer.writeInt(this.voidingMode.ordinal()));
            this.markDirty();
        }
    }

    public void setAllowInputFromOutputSide(boolean allowInputFromOutputSide) {
        this.allowInputFromOutputSide = allowInputFromOutputSide;
        if (!this.getWorld().isRemote) {
            this.getHolder().notifyBlockUpdate();
            this.writeCustomData(103, buffer -> buffer.writeBoolean(allowInputFromOutputSide));
            this.markDirty();
        }
    }

    protected int getProgress() {
        return 0;
    }

    /**
     * @return less than 0 to not build the designated progress widget.
     */
    protected int getMaxProgress() {
        return -1;
    }

    @Override
    public boolean isAllowInputFromOutputSideFluids() {
        return this.allowInputFromOutputSide;
    }

    @Override
    public boolean isAllowInputFromOutputSideItems() {
        return this.allowInputFromOutputSide;
    }

    public boolean isVoidingItems() {
        return this.isVoidingItems;
    }

    public boolean isVoidingFluids() {
        return this.isVoidingFluids;
    }

    public EnumFacing getOutputFacing() {
        return this.outputFacing;
    }

    public EnumFacing getInitialFacing() {
        return this.frontFacing.getOpposite();
    }

    @Override
    public boolean isAutoOutputItems() {
        return this.isItemAutoOutput;
    }

    @Override
    public boolean isAutoOutputFluids() {
        return isFluidAutoOutput;
    }

    @Override
    public int getVoidingModeInt() {
        return this.voidingMode.ordinal();
    }

    /**
     * Recipe Uid for JEI recipe click area.
     */
    @Override
    public String getRecipeUid() {
        return null;
    }
}
