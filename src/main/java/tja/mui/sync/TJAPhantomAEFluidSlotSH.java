package tja.mui.sync;

import appeng.api.storage.data.IAEFluidStack;
import appeng.fluids.util.AEFluidStack;
import appeng.fluids.util.IAEFluidTank;
import gregtech.api.capability.IMultipleTankHandler;
import net.minecraft.nbt.NBTTagCompound;
import net.minecraft.network.PacketBuffer;
import net.minecraftforge.fluids.FluidStack;
import tja.TJA;

import java.io.IOException;
import java.util.function.Consumer;

public class TJAPhantomAEFluidSlotSH extends TJAPhantomFluidSlotSH {

    private final IAEFluidTank tanks;

    public TJAPhantomAEFluidSlotSH(IAEFluidTank tanks, int slotIndex) {
        this(tanks, slotIndex, null);
    }

    public TJAPhantomAEFluidSlotSH(IAEFluidTank tanks, int slotIndex, Consumer<FluidStack> onUpdate) {
        this(tanks, slotIndex, onUpdate, null);
    }

    public TJAPhantomAEFluidSlotSH(IAEFluidTank tanks, int slotIndex, Consumer<FluidStack> onUpdate, Consumer<FluidStack> onExtracted) {
        super((IMultipleTankHandler) null, slotIndex, onUpdate, onExtracted);
        this.tanks = tanks;
    }

    @Override
    public void readOnServer(int id, PacketBuffer buf) {
        if (id == 1) {
            try {
                final FluidStack fluidStack = FluidStack.loadFluidStackFromNBT(buf.readCompoundTag());
                if (this.putFluidsPredicate == null || this.putFluidsPredicate.test(fluidStack)) {
                    this.fluidStack = fluidStack;
                    this.tanks.setFluidInSlot(this.slotIndex, AEFluidStack.fromFluidStack(this.fluidStack));
                    if (this.onUpdate != null)
                        this.onUpdate.accept(this.fluidStack);
                } else if (this.fluidStack != null) {
                    this.syncToClient(1, buffer -> buffer.writeCompoundTag(this.fluidStack.writeToNBT(new NBTTagCompound())));
                } else this.syncToClient(2, buffer1 -> {});
            } catch (IOException e) {
                TJA.LOGGER.info(e.getMessage());
            }
        } else if (id == 2) {
            final FluidStack extracted = this.getFluidStack(this.slotIndex);
            if (extracted == null) return;
            if (this.takeFluidsPredicate == null || this.takeFluidsPredicate.test(extracted)) {
                final FluidStack fluidStack = this.getFluidStack(this.slotIndex);
                this.tanks.setFluidInSlot(this.slotIndex, null);
                if (this.onUpdate != null)
                    this.onUpdate.accept(null);
                if (this.onExtracted != null && fluidStack != null)
                    this.onExtracted.accept(fluidStack);
            } else this.syncToClient(1, buffer -> buffer.writeCompoundTag(extracted.writeToNBT(new NBTTagCompound())));
        }
    }

    @Override
    public void detectAndSendChanges(boolean init) {
        final IAEFluidStack iaeFluidStack = this.tanks.getFluidInSlot(this.slotIndex);
        if (iaeFluidStack != null) {
            final FluidStack stack = iaeFluidStack.getFluidStack();
            if (stack != null) {
                this.fluidStack = stack;
                this.syncToClient(1, buffer -> buffer.writeCompoundTag(this.fluidStack.writeToNBT(new NBTTagCompound())));
            }
        } else this.syncToClient(2, buffer -> {});
    }

    private FluidStack getFluidStack(int slotIndex) {
        final IAEFluidStack iaeFluidStack = this.tanks.getFluidInSlot(slotIndex);
        if (iaeFluidStack == null)
            return null;
        return iaeFluidStack.getFluidStack();
    }
}
