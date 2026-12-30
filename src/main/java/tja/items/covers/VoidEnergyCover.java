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
import com.cleanroommc.modularui.value.sync.*;
import com.cleanroommc.modularui.widgets.ProgressWidget;
import com.cleanroommc.modularui.widgets.SlotGroupWidget;
import com.cleanroommc.modularui.widgets.ToggleButton;
import com.cleanroommc.modularui.widgets.layout.Flow;
import com.cleanroommc.modularui.widgets.textfield.TextFieldWidget;
import gregtech.api.capability.GregtechCapabilities;
import gregtech.api.capability.GregtechTileCapabilities;
import gregtech.api.capability.IEnergyContainer;
import gregtech.api.capability.IWorkable;
import gregtech.api.cover.CoverBase;
import gregtech.api.cover.CoverDefinition;
import gregtech.api.cover.CoverWithUI;
import gregtech.api.cover.CoverableView;
import gregtech.api.mui.GTGuiTextures;
import net.minecraft.entity.player.EntityPlayer;
import net.minecraft.entity.player.EntityPlayerMP;
import net.minecraft.nbt.NBTTagCompound;
import net.minecraft.util.*;
import net.minecraft.util.text.TextFormatting;
import net.minecraftforge.common.capabilities.Capability;
import tja.integration.ae2.ITIckSetter;
import tja.mui.MUIUtils;
import tja.mui.TJAGuiTextures;
import tja.mui.sync.TJALabelSH;
import tja.mui.widget.TJALabelWidget;
import tja.textures.TJATextures;

import javax.annotation.Nonnull;
import java.util.regex.Pattern;

public class VoidEnergyCover extends CoverBase implements ITickable, CoverWithUI, IWorkable, ITIckSetter {

    protected final IEnergyContainer energyContainer;
    protected boolean isWorking;
    protected int tickTime = 1;

    public VoidEnergyCover(@Nonnull CoverDefinition definition, @Nonnull CoverableView coverableView, @Nonnull EnumFacing attachedSide) {
        super(definition, coverableView, attachedSide);
        this.energyContainer = coverableView.getCapability(GregtechCapabilities.CAPABILITY_ENERGY_CONTAINER, attachedSide);
    }

    @Override
    public boolean canAttach(@Nonnull CoverableView coverableView, @Nonnull EnumFacing enumFacing) {
        return coverableView.getCapability(GregtechCapabilities.CAPABILITY_ENERGY_CONTAINER, enumFacing) != null;
    }

    @Nonnull
    @Override
    public EnumActionResult onScrewdriverClick(@Nonnull EntityPlayer player, @Nonnull EnumHand hand, @Nonnull CuboidRayTraceResult hitResult) {
        if (!this.getWorld().isRemote)
            this.openUI((EntityPlayerMP) player);
        return EnumActionResult.SUCCESS;
    }

    @Override
    public void renderCover(@Nonnull CCRenderState ccRenderState,
                            @Nonnull Matrix4 matrix4,
                            @Nonnull IVertexOperation[] iVertexOperations,
                            @Nonnull Cuboid6 cuboid6,
                            @Nonnull BlockRenderLayer blockRenderLayer) {
        TJATextures.VOID_ENERGY_COVER_OVERLAY.renderSided(this.getAttachedSide(), cuboid6, ccRenderState, iVertexOperations, matrix4);
        TJATextures.OUTSIDE_OVERLAY_BASE.renderSided(this.getAttachedSide(), cuboid6, ccRenderState, iVertexOperations, matrix4);
    }

    @Override
    public ModularPanel buildUI(SidedPosGuiData data, PanelSyncManager syncManager, UISettings settings) {
        syncManager.syncValue("machine_label", new TJALabelSH());
        final LongSyncValue energyStored = new LongSyncValue(this.energyContainer::getEnergyStored);
        syncManager.syncValue("energy_stored", energyStored);
        final LongSyncValue energyCapacity = new LongSyncValue(this.energyContainer::getEnergyCapacity);
        syncManager.syncValue("energy_capacity", energyCapacity);
        syncManager.syncValue("energy", new DoubleSyncValue(() -> this.energyContainer.getEnergyCapacity() == 0 ? 0 :
                1.0 * this.energyContainer.getEnergyStored() / this.energyContainer.getEnergyCapacity()));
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
                .child(new ProgressWidget()
                        .pos(7,7)
                        .size(162, 54)
                        .texture(GTGuiTextures.PROGRESS_BAR_MULTI_ENERGY_YELLOW, 190)
                        .tooltipDynamic(richTooltip -> richTooltip
                                .addLine(IKey.lang("gregtech.multiblock.power_substation.stored", energyStored.getIntValue()))
                                .addLine(IKey.lang("gregtech.multiblock.power_substation.capacity", energyCapacity.getIntValue())))
                        .syncHandler("energy"))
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
                        .size(18, 97)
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
            this.energyContainer.removeEnergy(Long.MAX_VALUE);
        }
    }

    @Override
    public void writeToNBT(@Nonnull NBTTagCompound tagCompound) {
        super.writeToNBT(tagCompound);
        tagCompound.setInteger("tickTime", this.tickTime);
        tagCompound.setBoolean("isWorking", this.isWorking);
    }

    @Override
    public void readFromNBT(@Nonnull NBTTagCompound tagCompound) {
        super.readFromNBT(tagCompound);
        this.tickTime = Math.max(1, tagCompound.getInteger("tickTime"));
        this.isWorking = tagCompound.getBoolean("isWorking");
    }

    @Override
    public <T> T getCapability(@Nonnull Capability<T> capability, T defaultValue) {
        if (capability == GregtechTileCapabilities.CAPABILITY_WORKABLE)
            return GregtechTileCapabilities.CAPABILITY_WORKABLE.cast(this);
        return null;
    }

    public String getName() {
        return "metaitem.void_energy_cover.name";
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
