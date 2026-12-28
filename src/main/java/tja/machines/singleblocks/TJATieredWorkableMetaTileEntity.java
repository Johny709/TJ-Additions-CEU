package tja.machines.singleblocks;

import codechicken.lib.raytracer.CuboidRayTraceResult;
import com.cleanroommc.modularui.api.drawable.IKey;
import com.cleanroommc.modularui.screen.ModularPanel;
import com.cleanroommc.modularui.screen.UISettings;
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
import tja.capability.handler.IMachineHandler;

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
        syncManager.syncValue("progress", new DoubleSyncValue(() -> this.getMaxProgress() == 0 ? 0 :
                1.0 * this.getProgress() / this.getMaxProgress()));
        syncManager.syncValue("item_auto_output", new BooleanSyncValue(this::isAutoOutputItems, this::setItemAutoOutput));
        syncManager.syncValue("fluid_auto_output", new BooleanSyncValue(this::isAutoOutputFluids, this::setFluidAutoOutput));

        return ModularPanel.defaultPanel(this.getMetaFullName() + ".gui", 200, 166)
                .child(IKey.lang(this.getMetaFullName()).asWidget()
                        .pos(7, 5))
                .child(Flow.col()
                        .left(174)
                        .bottom(7)
                        .size(18, 54)
                        .child(GTGuiTextures.GREGTECH_LOGO.asWidget()
                                .bottom(0))
                        .child(new ItemSlot()
                                .bottom(22)
                                .background(GTGuiTextures.SLOT, GTGuiTextures.CHARGER_OVERLAY)
                                .addTooltipLine(IKey.lang("gregtech.gui.charger_slot.tooltip"))
                                .slot(this.chargerInventory, 0))
                        .childIf(this.exportFluids.getTanks() > 0, () -> new ToggleButton()
                                .bottom(40)
                                .overlay(GTGuiTextures.BUTTON_FLUID_OUTPUT)
                                .addTooltip(false, IKey.lang("gregtech.gui.fluid_auto_output.tooltip.disabled"))
                                .addTooltip(true, IKey.lang("gregtech.gui.fluid_auto_output.tooltip.enabled"))
                                .addTooltipLine(IKey.lang("tja.machine.universal.auto_output")
                                        .style(TextFormatting.GRAY))
                                .syncHandler("fluid_auto_output"))
                        .childIf(this.exportFluids.getTanks() < 1, () -> new Widget<>()
                                .bottom(40)
                                .background(GTGuiTextures.SLOT, GTGuiTextures.BUTTON_X)
                                .addTooltipLine(IKey.lang("tja.machine.universal.button_fluid_output.unavailable")))
                        .childIf(this.exportItems.getSlots() > 0, () -> new ToggleButton()
                                .bottom(58)
                                .overlay(GTGuiTextures.BUTTON_ITEM_OUTPUT)
                                .addTooltip(false, IKey.lang("gregtech.gui.item_auto_output.tooltip.disabled"))
                                .addTooltip(true, IKey.lang("gregtech.gui.item_auto_output.tooltip.enabled"))
                                .addTooltipLine(IKey.lang("tja.machine.universal.auto_output")
                                        .style(TextFormatting.GRAY))
                                .syncHandler("item_auto_output"))
                        .childIf(this.exportItems.getSlots() < 1, () -> new Widget<>()
                                .bottom(58)
                                .background(GTGuiTextures.SLOT, GTGuiTextures.BUTTON_X)
                                .addTooltipLine(IKey.lang("tja.machine.universal.button_item_output.unavailable"))))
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
    }

    @Override
    public void receiveInitialSyncData(@Nonnull PacketBuffer buf) {
        super.receiveInitialSyncData(buf);
        this.isItemAutoOutput = buf.readBoolean();
        this.isFluidAutoOutput = buf.readBoolean();
        this.outputFacing = EnumFacing.VALUES[buf.readInt()];
        this.allowInputFromOutputSide = buf.readBoolean();
        this.voidingMode = VoidingMode.values()[buf.readInt()];
    }

    @Override
    public NBTTagCompound writeToNBT(NBTTagCompound data) {
        super.writeToNBT(data);
        data.setBoolean("isItemAutoOutput", this.isItemAutoOutput);
        data.setBoolean("isFluidAutoOutput", this.isFluidAutoOutput);
        data.setBoolean("allowInputFromOutputSide", this.allowInputFromOutputSide);
        data.setInteger("outputFacing", this.outputFacing.getIndex());
        data.setInteger("voidingMode", this.voidingMode.ordinal());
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
        final int voidingMode = this.isItemAutoOutput && this.isFluidAutoOutput ? 3 : this.isFluidAutoOutput ? 2 : this.isItemAutoOutput ? 1 : 0;
        this.setVoidingMode(voidingMode);
        if (!this.getWorld().isRemote) {
            this.writeCustomData(GregtechDataCodes.UPDATE_AUTO_OUTPUT_ITEMS, buffer -> buffer.writeBoolean(isItemAutoOutput));
            this.markDirty();
        }
    }

    protected void setFluidAutoOutput(boolean isFluidAutoOutput) {
        this.isFluidAutoOutput = isFluidAutoOutput;
        final int voidingMode = this.isItemAutoOutput && this.isFluidAutoOutput ? 3 : this.isFluidAutoOutput ? 2 : this.isItemAutoOutput ? 1 : 0;
        this.setVoidingMode(voidingMode);
        if (!this.getWorld().isRemote) {
            this.writeCustomData(GregtechDataCodes.UPDATE_AUTO_OUTPUT_FLUIDS, buffer -> buffer.writeBoolean(isFluidAutoOutput));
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

    public void setVoidingMode(int voidingMode) {
        this.voidingMode = VoidingMode.values()[voidingMode];
        if (this.getWorld().isRemote) {
            this.writeCustomData(GregtechDataCodes.UPDATE_IS_VOIDING, buffer -> buffer.writeInt(this.voidingMode.ordinal()));
            this.markDirty();
        }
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
