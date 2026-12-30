package tja.items.covers;

import codechicken.lib.render.CCRenderState;
import codechicken.lib.render.pipeline.IVertexOperation;
import codechicken.lib.vec.Cuboid6;
import codechicken.lib.vec.Matrix4;
import com.cleanroommc.modularui.api.IPanelHandler;
import com.cleanroommc.modularui.api.drawable.IKey;
import com.cleanroommc.modularui.factory.SidedPosGuiData;
import com.cleanroommc.modularui.screen.ModularPanel;
import com.cleanroommc.modularui.screen.UISettings;
import com.cleanroommc.modularui.value.sync.IntSyncValue;
import com.cleanroommc.modularui.value.sync.PanelSyncManager;
import com.cleanroommc.modularui.widgets.CycleButtonWidget;
import gregtech.api.cover.CoverDefinition;
import gregtech.api.cover.CoverableView;
import net.minecraft.nbt.NBTTagCompound;
import net.minecraft.util.BlockRenderLayer;
import net.minecraft.util.EnumFacing;
import net.minecraftforge.fluids.FluidStack;
import net.minecraftforge.fluids.capability.IFluidTankProperties;
import tja.integration.ae2.IFluidConfigSetter;
import tja.mui.MUIUtils;
import tja.mui.sync.SelectionWidgetGroupSH;
import tja.mui.sync.TJAPhantomFluidSlotSH;
import tja.mui.widget.SelectionWidgetGroup;
import tja.mui.widget.TJAPhantomFluidSlotWidget;
import tja.textures.TJATextures;

import javax.annotation.Nonnull;

public class VoidAdvancedFluidCover extends VoidFluidCover implements IFluidConfigSetter {

    private VoidMode voidMode = VoidMode.NORMAL;

    public VoidAdvancedFluidCover(@Nonnull CoverDefinition definition, @Nonnull CoverableView coverableView, @Nonnull EnumFacing attachedSide) {
        super(definition, coverableView, attachedSide);
    }

    @Override
    public void renderCover(@Nonnull CCRenderState ccRenderState,
                            @Nonnull Matrix4 matrix4,
                            @Nonnull IVertexOperation[] iVertexOperations,
                            @Nonnull Cuboid6 cuboid6,
                            @Nonnull BlockRenderLayer blockRenderLayer) {
        super.renderCover(ccRenderState, matrix4, iVertexOperations, cuboid6, blockRenderLayer);
        final int oldBaseColor = ccRenderState.baseColour;
        final int oldAlphaOverride = ccRenderState.alphaOverride;

        ccRenderState.baseColour = 0x27FF00 << 8;
        ccRenderState.alphaOverride = 0xFF;

        TJATextures.INSIDE_OVERLAY_BASE.renderSided(this.getAttachedSide(), cuboid6, ccRenderState, iVertexOperations, matrix4);

        ccRenderState.baseColour = oldBaseColor;
        ccRenderState.alphaOverride = oldAlphaOverride;
    }

    @Override
    public ModularPanel buildUI(SidedPosGuiData data, PanelSyncManager syncManager, UISettings settings) {
        syncManager.syncValue("void_mode", new IntSyncValue(this::getVoidMode, this::setVoidMode));

        final SelectionWidgetGroupSH fluidSelectionSH = new SelectionWidgetGroupSH();
        syncManager.syncValue("fluid_selection", fluidSelectionSH);
        final IPanelHandler itemConfig = syncManager.syncedPanel("fluid_config.panel", true,
                (panelBuilder, subPanel) -> MUIUtils.createFluidConfigPanel(panelBuilder, subPanel, this, fluidSelectionSH));
        fluidSelectionSH.setIndexListener(i -> {
            if (!itemConfig.isPanelOpen() && syncManager.isClient())
                itemConfig.openPanel();
        });
        return super.buildUI(data, syncManager, settings)
                .height(208)
                .child(new SelectionWidgetGroup()
                        .pos(61, 8)
                        .size(72)
                        .gridOfSizeWidth(this.fluidFilter.getTanks(), 4, (x, y, i) -> new TJAPhantomFluidSlotWidget()
                                .syncHandler(new TJAPhantomFluidSlotSH(this.fluidFilter, i, fluid -> {
                                    if (fluid == null) return;
                                    this.fluidFilter.getTankAt(i).drain(Integer.MAX_VALUE, true);
                                    this.fluidFilter.getTankAt(i).fill(fluid, true);
                                    this.fluidType.put(fluid, fluid);
                                }, this.fluidType::remove).setPutFluidsPredicate(fluid -> !this.fluidType.containsKey(fluid))))
                        .syncHandler("fluid_selection"))
                .child(new CycleButtonWidget()
                        .pos(7, 84)
                        .size(162, 18)
                        .stateOverlay(0, IKey.lang(VoidMode.NORMAL.getName()))
                        .stateOverlay(1, IKey.lang(VoidMode.EXACT.getName()))
                        .addTooltip(0, IKey.lang(VoidMode.NORMAL.getName()))
                        .addTooltip(1, IKey.lang(VoidMode.EXACT.getName()))
                        .syncHandler("void_mode"));
    }

    @Override
    public void update() {
        if (this.isWorking && this.getOffsetTimer() % this.tickTime == 0) {
            if (this.voidMode == VoidMode.EXACT) {
                for (IFluidTankProperties fluidTankProperties : this.fluidHandler.getTankProperties()) {
                    final FluidStack fluidStack = fluidTankProperties.getContents();
                    if (fluidStack == null) continue;
                    final FluidStack filterStack = this.fluidType.get(fluidStack);
                    if (filterStack != null && fluidStack.amount > filterStack.amount) {
                        final FluidStack stack = filterStack.copy();
                        stack.amount = fluidStack.amount - filterStack.amount;
                        this.fluidHandler.drain(stack, true);
                    }
                }
            } else for (IFluidTankProperties fluidTankProperties : this.fluidHandler.getTankProperties()) {
                final FluidStack fluidStack = fluidTankProperties.getContents();
                if (fluidStack == null) continue;
                final FluidStack filterStack = this.fluidType.get(fluidStack);
                if (filterStack != null)
                    this.fluidHandler.drain(filterStack, true);
            }
        }
    }

    @Override
    public void writeToNBT(@Nonnull NBTTagCompound tagCompound) {
        super.writeToNBT(tagCompound);
        tagCompound.setInteger("voidMode", this.voidMode.ordinal());
    }

    @Override
    public void readFromNBT(@Nonnull NBTTagCompound tagCompound) {
        super.readFromNBT(tagCompound);
        this.voidMode = VoidMode.values()[tagCompound.getInteger("voidMode")];
    }

    @Override
    public String getName() {
        return "metaitem.void_advanced_fluid_cover.name";
    }

    @Override
    protected int tankAmount() {
        return 16;
    }

    @Override
    public void setFluidCount(long count, int index) {
        if (index < 0 || index >= this.fluidFilter.getTanks()) return;
        final FluidStack fluidStack = this.fluidFilter.getTankAt(index).getFluid();
        if (fluidStack == null) return;
        fluidStack.amount = (int) Math.min(Integer.MAX_VALUE, count);
        this.fluidType.put(fluidStack, fluidStack);
        this.markAsDirty();
    }

    @Override
    public int getFluidCount(int index) {
        return index >= 0 && index < this.fluidFilter.getTanks() ? this.fluidFilter.getTankAt(index).getFluidAmount() : 0;
    }

    public int getVoidMode() {
        return this.voidMode.ordinal();
    }

    public void setVoidMode(int voidMode) {
        this.voidMode = VoidMode.values()[voidMode];
        this.markAsDirty();
    }
}
