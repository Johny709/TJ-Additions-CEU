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
import com.cleanroommc.modularui.value.sync.BooleanSyncValue;
import com.cleanroommc.modularui.value.sync.IntSyncValue;
import com.cleanroommc.modularui.value.sync.PanelSyncManager;
import com.cleanroommc.modularui.value.sync.StringSyncValue;
import com.cleanroommc.modularui.widgets.CycleButtonWidget;
import com.cleanroommc.modularui.widgets.ToggleButton;
import com.cleanroommc.modularui.widgets.textfield.TextFieldWidget;
import gregtech.api.cover.CoverDefinition;
import gregtech.api.cover.CoverableView;
import gregtech.api.mui.GTGuiTextures;
import net.minecraft.nbt.NBTTagCompound;
import net.minecraft.util.BlockRenderLayer;
import net.minecraft.util.EnumFacing;
import tja.integration.ae2.IThroughputSetter;
import tja.mui.MUIUtils;
import tja.textures.TJATextures;

import javax.annotation.Nonnull;
import java.util.regex.Pattern;

public class VoidAdvancedEnergyCover extends VoidEnergyCover implements IThroughputSetter {

    private VoidMode voidMode = VoidMode.NORMAL;
    private long throughput = Long.MAX_VALUE;

    public VoidAdvancedEnergyCover(@Nonnull CoverDefinition definition, @Nonnull CoverableView coverableView, @Nonnull EnumFacing attachedSide) {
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

        final IPanelHandler throughputPanel = syncManager.syncedPanel("throughput.panel", true,
                (panelBuilder, subPanel) -> MUIUtils.createThroughputPanel(panelBuilder, subPanel, this));
        syncManager.syncValue("throughput_open", new BooleanSyncValue(throughputPanel::isPanelOpen, value -> {
            if (!value && throughputPanel.isPanelOpen()) {
                throughputPanel.closePanel();
            } else if (value)
                throughputPanel.openPanel();
        }));
        return super.buildUI(data, syncManager, settings)
                .height(208)
                .child(new CycleButtonWidget()
                        .pos(7, 62)
                        .size(162, 18)
                        .stateOverlay(0, IKey.lang(VoidMode.NORMAL.getName()))
                        .stateOverlay(1, IKey.lang(VoidMode.EXACT.getName()))
                        .addTooltip(0, IKey.lang(VoidMode.NORMAL.getName()))
                        .addTooltip(1, IKey.lang(VoidMode.EXACT.getName()))
                        .syncHandler("void_mode"))
                .child(new TextFieldWidget()
                        .pos(7, 82)
                        .size(162, 18)
                        .setMaxLength(19)
                        .autoUpdateOnChange(true)
                        .setValidator(MUIUtils::numberValidatorLong)
                        .setPattern(Pattern.compile("\\*?[0-9_]*\\*?"))
                        .addTooltipLine(IKey.lang("metaitem.void_energy_cover.throughput"))
                        .value(new StringSyncValue(() -> String.valueOf(this.getThroughput()), s ->
                                this.setThroughput(Double.parseDouble(MUIUtils.numberValidatorLong(s))))))
                .child(new ToggleButton()
                        .right(8).top(82)
                        .overlay(GTGuiTextures.FILTER_SETTINGS_OVERLAY)
                        .addTooltipLine(IKey.lang("tja.machine.universal.configure.throughput_operation"))
                        .syncHandler("throughput_open"));
    }

    @Override
    public void update() {
        if (this.isWorking && this.getOffsetTimer() % this.tickTime == 0) {
            if (this.voidMode == VoidMode.EXACT) {
                if (this.energyContainer.getEnergyStored() > this.throughput)
                    this.energyContainer.removeEnergy(this.energyContainer.getEnergyStored() - this.throughput);
            } else this.energyContainer.removeEnergy(Long.MAX_VALUE);
        }
    }

    @Override
    public void writeToNBT(@Nonnull NBTTagCompound tagCompound) {
        super.writeToNBT(tagCompound);
        tagCompound.setInteger("voidMode", this.voidMode.ordinal());
        tagCompound.setLong("throughput", this.throughput);
    }

    @Override
    public void readFromNBT(@Nonnull NBTTagCompound tagCompound) {
        super.readFromNBT(tagCompound);
        this.voidMode = VoidMode.values()[tagCompound.getInteger("voidMode")];
        this.throughput = tagCompound.getLong("throughput");
    }

    @Override
    public String getName() {
        return "metaitem.void_advanced_item_cover.name";
    }

    @Override
    public void setThroughput(double throughput) {
        this.throughput = (long) Math.max(0, Math.min(Long.MAX_VALUE, throughput));
        this.markAsDirty();
    }

    @Override
    public long getThroughput() {
        return this.throughput;
    }

    public int getVoidMode() {
        return this.voidMode.ordinal();
    }

    public void setVoidMode(int voidMode) {
        this.voidMode = VoidMode.values()[voidMode];
        this.markAsDirty();
    }
}
