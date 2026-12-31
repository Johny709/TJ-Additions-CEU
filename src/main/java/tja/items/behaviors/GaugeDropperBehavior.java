package tja.items.behaviors;

import com.cleanroommc.modularui.api.IPanelHandler;
import com.cleanroommc.modularui.api.drawable.IKey;
import com.cleanroommc.modularui.factory.HandGuiData;
import com.cleanroommc.modularui.screen.ModularPanel;
import com.cleanroommc.modularui.screen.UISettings;
import com.cleanroommc.modularui.value.sync.BooleanSyncValue;
import com.cleanroommc.modularui.value.sync.InteractionSyncHandler;
import com.cleanroommc.modularui.value.sync.PanelSyncManager;
import com.cleanroommc.modularui.value.sync.StringSyncValue;
import com.cleanroommc.modularui.widgets.ButtonWidget;
import com.cleanroommc.modularui.widgets.SlotGroupWidget;
import com.cleanroommc.modularui.widgets.ToggleButton;
import com.cleanroommc.modularui.widgets.textfield.TextFieldWidget;
import gregtech.api.items.gui.ItemUIFactory;
import gregtech.api.items.metaitem.stats.IItemBehaviour;
import gregtech.api.items.metaitem.stats.IItemCapabilityProvider;
import gregtech.api.mui.GTGuiTextures;
import gregtech.api.mui.factory.MetaItemGuiFactory;
import net.minecraft.client.resources.I18n;
import net.minecraft.entity.player.EntityPlayer;
import net.minecraft.item.Item;
import net.minecraft.item.ItemStack;
import net.minecraft.nbt.NBTTagCompound;
import net.minecraft.util.ActionResult;
import net.minecraft.util.EnumActionResult;
import net.minecraft.util.EnumHand;
import net.minecraft.util.ResourceLocation;
import net.minecraft.world.World;
import net.minecraftforge.common.capabilities.ICapabilityProvider;
import net.minecraftforge.fluids.FluidStack;
import net.minecraftforge.fluids.capability.templates.FluidHandlerItemStack;
import tja.TJA;
import tja.integration.ae2.IThroughputSetter;
import tja.mui.MUIUtils;
import tja.mui.TJAGuiTextures;
import tja.mui.sync.TJALabelSH;
import tja.mui.widget.TJALabelWidget;

import javax.annotation.Nonnull;
import java.util.List;
import java.util.regex.Pattern;

public class GaugeDropperBehavior implements IItemBehaviour, ItemUIFactory, IItemCapabilityProvider {

    private static final ResourceLocation OVERRIDE_KEY_LOCATION = new ResourceLocation(TJA.MOD_ID, "gauge_dropper_void");

    @Override
    public ActionResult<ItemStack> onItemRightClick(World world, EntityPlayer player, EnumHand hand) {
        if (!world.isRemote)
            MetaItemGuiFactory.open(player, hand);
        return ActionResult.newResult(EnumActionResult.SUCCESS, player.getHeldItemMainhand());
    }

    @Override
    public void addPropertyOverride(@Nonnull Item item) {
        item.addPropertyOverride(OVERRIDE_KEY_LOCATION, (stack, world, entity) ->
                entity != null && this.isVoiding(stack) ? 1.0F : 0.0F);
    }

    @Override
    public ModularPanel buildUI(HandGuiData data, PanelSyncManager syncManager, UISettings settings) {
        syncManager.syncValue("item_label", new TJALabelSH());

        final ItemStack playerStack = data.getUsedItemStack();
        final NBTTagCompound compound = playerStack.getOrCreateSubCompound("settings");
        syncManager.syncValue("voiding_mode", new BooleanSyncValue(() -> compound.getBoolean("voiding"),
                value -> compound.setBoolean("voiding", value)));
        syncManager.addCloseListener(player -> playerStack.getOrCreateSubCompound("settings").merge(compound));
        final IThroughputSetter throughput = new IThroughputSetter() {
            @Override
            public void setThroughput(double throughput) {
                compound.setInteger("capacity", (int) throughput);
            }

            @Override
            public long getThroughput() {
                return compound.getInteger("capacity");
            }
        };
        syncManager.syncValue("reset", new InteractionSyncHandler()
                .setOnMousePressed(mouseData -> throughput.setThroughput(1000)));
        final IPanelHandler throughputPanel = syncManager.syncedPanel("throughput.panel", true,
                (panelBuilder, subPanel) -> MUIUtils.createThroughputPanel(panelBuilder, subPanel, throughput));
        syncManager.syncValue("throughput_open", new BooleanSyncValue(throughputPanel::isPanelOpen, value -> {
            if (!value && throughputPanel.isPanelOpen()) {
                throughputPanel.closePanel();
            } else if (value)
                throughputPanel.openPanel();
        }));
        return ModularPanel.defaultPanel("guage_droppper.gui")
                .child(new TJALabelWidget()
                        .pos(7, -18)
                        .size(162, 18)
                        .background(GTGuiTextures.BUTTON)
                        .setLocale("metaitem.gauge_dropper.name")
                        .setItemLabel(playerStack)
                        .syncHandler("item_label"))
                .child(new TextFieldWidget()
                        .pos(7, 30)
                        .size(139, 18)
                        .setMaxLength(10)
                        .autoUpdateOnChange(true)
                        .setValidator(MUIUtils::numberValidatorInt)
                        .setPattern(Pattern.compile("\\*?[0-9_]*\\*?"))
                        .value(new StringSyncValue(() -> String.valueOf(throughput.getThroughput()),
                                s -> throughput.setThroughput((int) Math.min(Integer.MAX_VALUE, Long.parseLong(MUIUtils.numberValidatorInt(s))))))
                        .tooltipDynamic(richTooltip -> richTooltip.addLine(IKey.lang("tja.machine.universal.throughput.fluid",
                                throughput.getThroughput()))))
                .child(new ButtonWidget<>()
                        .pos(151, 10)
                        .overlay(TJAGuiTextures.TOGGLE_RESET_BUTTON)
                        .addTooltipLine(IKey.lang("tja.machine.universal.reset"))
                        .syncHandler("reset"))
                .child(new ToggleButton()
                        .pos(151, 30)
                        .overlay(GTGuiTextures.FILTER_SETTINGS_OVERLAY)
                        .addTooltipLine(IKey.lang("tja.machine.universal.configure.throughput_operation"))
                        .syncHandler("throughput_open"))
                .child(new ToggleButton()
                        .pos(7, 50)
                        .size(162, 18)
                        .overlay(false, IKey.lang("tja.machine.universal.toggle.fluid_voiding.disabled"))
                        .overlay(true, IKey.lang("tja.machine.universal.toggle.fluid_voiding.enabled"))
                        .addTooltipLine(IKey.lang("metaitem.void_plunger.mode.toggle"))
                        .syncHandler("voiding_mode"))
                .child(SlotGroupWidget.playerInventory(7, true, (i, slot) -> {
                    if (data.getPlayer().inventory.getStackInSlot(i) == playerStack)
                        slot.setEnabled(false);
                    return slot;
                }));
    }

    @Override
    public ICapabilityProvider createProvider(ItemStack itemStack) {
        return new FluidHandlerItemStack(itemStack, 1000) {
            @Override
            public int fill(FluidStack resource, boolean doFill) {
                if (this.container.getCount() != 1 || resource == null || resource.amount <= 0 || !this.canFillFluidType(resource)) {
                    return 0;
                }
                final FluidStack contained = this.getFluid();
                final int capacity = this.container.getOrCreateSubCompound("settings").getInteger("capacity");
                final boolean voiding = this.container.getOrCreateSubCompound("settings").getBoolean("voiding");
                if (contained == null || voiding) {
                    final int fillAmount = Math.min(resource.amount, Math.min(voiding ? Integer.MAX_VALUE : this.capacity, capacity));
                    if (doFill && !voiding) {
                        final FluidStack filled = resource.copy();
                        filled.amount = fillAmount;
                        this.setFluid(filled);
                    }
                    return fillAmount;
                } else {
                    if (contained.isFluidEqual(resource)) {
                        final int fillAmount = Math.min(resource.amount, Math.min(this.capacity, capacity) - contained.amount);
                        if (doFill && fillAmount > 0) {
                            contained.amount += fillAmount;
                            this.setFluid(contained);
                        }
                        return fillAmount;
                    }
                    return 0;
                }
            }

            @Override
            public FluidStack drain(int maxDrain, boolean doDrain) {
                if (this.container.getCount() != 1 || maxDrain <= 0)
                    return null;

                final FluidStack contained = getFluid();
                if (contained == null || contained.amount <= 0 || !canDrainFluidType(contained))
                    return null;

                final int capacity = this.container.getOrCreateSubCompound("settings").getInteger("capacity");
                final int drainAmount = Math.min(maxDrain, Math.min(contained.amount, capacity));

                final FluidStack drained = contained.copy();
                drained.amount = drainAmount;

                if (doDrain) {
                    contained.amount -= drainAmount;
                    if (contained.amount == 0) {
                        this.setContainerToEmpty();
                    } else this.setFluid(contained);
                }

                return drained;
            }
        };
    }

    private boolean isVoiding(ItemStack stack) {
        return stack.getOrCreateSubCompound("settings").getBoolean("voiding");
    }

    @Override
    public void addInformation(ItemStack itemStack, List<String> lines) {
        lines.add(I18n.format("tja.machine.universal.throughput.fluid", itemStack.getOrCreateSubCompound("settings")
                .getInteger("capacity")));
        lines.add(I18n.format("metaitem.gauge_dropper.description"));
        lines.add(I18n.format("metaitem.void_plunger.mode", this.isVoiding(itemStack)));
        lines.add(I18n.format("metaitem.gauge_dropper.mode.description"));
    }
}
