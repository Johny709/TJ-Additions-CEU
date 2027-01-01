package tja.mui;

import appeng.core.Api;
import baubles.api.BaublesApi;
import com.cleanroommc.modularui.api.IPanelHandler;
import com.cleanroommc.modularui.api.drawable.IKey;
import com.cleanroommc.modularui.api.widget.IWidget;
import com.cleanroommc.modularui.drawable.GuiTextures;
import com.cleanroommc.modularui.factory.PosGuiData;
import com.cleanroommc.modularui.screen.ModularPanel;
import com.cleanroommc.modularui.screen.UISettings;
import com.cleanroommc.modularui.utils.serialization.ByteBufAdapters;
import com.cleanroommc.modularui.value.sync.IntSyncValue;
import com.cleanroommc.modularui.value.sync.InteractionSyncHandler;
import com.cleanroommc.modularui.value.sync.PanelSyncManager;
import com.cleanroommc.modularui.value.sync.StringSyncValue;
import com.cleanroommc.modularui.widget.Widget;
import com.cleanroommc.modularui.widget.scroll.HorizontalScrollData;
import com.cleanroommc.modularui.widgets.ButtonWidget;
import com.cleanroommc.modularui.widgets.RichTextWidget;
import com.cleanroommc.modularui.widgets.SlotGroupWidget;
import com.cleanroommc.modularui.widgets.TextWidget;
import com.cleanroommc.modularui.widgets.layout.Flow;
import com.cleanroommc.modularui.widgets.layout.Grid;
import com.cleanroommc.modularui.widgets.slot.ItemSlot;
import com.cleanroommc.modularui.widgets.slot.SlotGroup;
import com.cleanroommc.modularui.widgets.textfield.TextFieldWidget;
import gregtech.api.metatileentity.multiblock.ui.KeyManager;
import gregtech.api.metatileentity.multiblock.ui.Operation;
import gregtech.api.metatileentity.multiblock.ui.UISyncer;
import gregtech.api.mui.drawable.GTObjectDrawable;
import gregtech.api.util.KeyUtil;
import it.unimi.dsi.fastutil.objects.Object2ObjectLinkedOpenCustomHashMap;
import it.unimi.dsi.fastutil.objects.Object2ObjectLinkedOpenHashMap;
import it.unimi.dsi.fastutil.objects.Object2ObjectMap;
import net.minecraft.entity.player.EntityPlayer;
import net.minecraft.item.ItemStack;
import net.minecraft.nbt.NBTTagCompound;
import net.minecraft.nbt.NBTTagList;
import net.minecraft.util.text.TextFormatting;
import net.minecraft.world.World;
import net.minecraftforge.common.util.Constants;
import net.minecraftforge.fluids.FluidStack;
import net.minecraftforge.items.IItemHandler;
import net.minecraftforge.items.IItemHandlerModifiable;
import tja.TJAValues;
import tja.capability.IRecipeInfo;
import tja.integration.ae2.*;
import tja.items.TJAAE2Items;
import tja.items.handlers.FilteredItemStackHandler;
import tja.mui.slot.TJAModularSlot;
import tja.mui.slot.UnclickableItemSlot;
import tja.mui.sync.SelectionWidgetGroupSH;
import tja.util.Counter;
import tja.util.TJAItemUtils;
import tja.util.TJAUtility;
import tja.util.map.Strategies;

import javax.annotation.Nonnull;
import java.util.*;
import java.util.regex.Pattern;
import java.util.stream.Collectors;

public final class MUIUtils {

    private MUIUtils() {}
    
    public static void addRecipeInputOutputLine(KeyManager key, UISyncer syncer, IRecipeInfo recipeInfo, World world) {
        List<FluidStack> fluidInputs = new ArrayList<>();
        List<ItemStack> itemInputs = new ArrayList<>();
        List<FluidStack> fluidOutputs = new ArrayList<>();
        List<ItemStack> itemOutputs = new ArrayList<>();
        if (!world.isRemote) {
            fluidInputs.addAll(recipeInfo.getFluidInputs());
            itemInputs.addAll(recipeInfo.getItemInputs());
            fluidOutputs.addAll(recipeInfo.getFluidOutputs());
            itemOutputs.addAll(recipeInfo.getItemOutputs());
        }
        fluidInputs = syncer.syncCollection(fluidInputs, ByteBufAdapters.FLUID_STACK);
        itemInputs = syncer.syncCollection(itemInputs, ByteBufAdapters.ITEM_STACK);
        fluidOutputs = syncer.syncCollection(fluidOutputs, ByteBufAdapters.FLUID_STACK);
        itemOutputs = syncer.syncCollection(itemOutputs, ByteBufAdapters.ITEM_STACK);

        final Object2ObjectMap<ItemStack, Counter> itemInputMap = new Object2ObjectLinkedOpenCustomHashMap<>(Strategies.ITEMSTACK_STRATEGY);
        final Object2ObjectMap<ItemStack, Counter> itemOutputMap = new Object2ObjectLinkedOpenCustomHashMap<>(Strategies.ITEMSTACK_STRATEGY);
        final Object2ObjectMap<FluidStack, Counter> fluidInputMap = new Object2ObjectLinkedOpenHashMap<>();
        final Object2ObjectMap<FluidStack, Counter> fluidOutputMap = new Object2ObjectLinkedOpenHashMap<>();
        final int maxProgress = syncer.syncInt(recipeInfo.getMaxProgress());

        if (!fluidInputs.isEmpty() || !itemInputs.isEmpty()) {
            key.add(KeyUtil.lang(TextFormatting.GRAY, "tja.machine.universal.consuming"));

            for (ItemStack stack : itemInputs)
                itemInputMap.computeIfAbsent(stack, item -> new Counter(0))
                        .increment(stack.getCount());
            for (FluidStack fluidStack : fluidInputs)
                fluidInputMap.computeIfAbsent(fluidStack, fluid -> new Counter(0))
                        .increment(fluidStack.amount);
            for (Object2ObjectMap.Entry<ItemStack, Counter> entry : itemInputMap.object2ObjectEntrySet())
                MUIUtils.addItemOutputLine(key, entry.getKey(), entry.getValue().getValue(), maxProgress);
            for (Object2ObjectMap.Entry<FluidStack, Counter> entry : fluidInputMap.object2ObjectEntrySet())
                MUIUtils.addFluidOutputLine(key, entry.getKey(), entry.getValue().getValue(), maxProgress);
        }
        if (!fluidOutputs.isEmpty() || !itemOutputs.isEmpty()) {
            key.add(KeyUtil.lang("")); // new line
            key.add(KeyUtil.lang(TextFormatting.GRAY, "gregtech.gui.multiblock.recipe_producing"));

            for (ItemStack stack : itemOutputs)
                itemOutputMap.computeIfAbsent(stack, item -> new Counter(0))
                        .increment(stack.getCount());
            for (FluidStack fluidStack : fluidOutputs)
                fluidOutputMap.computeIfAbsent(fluidStack, fluid -> new Counter(0))
                        .increment(fluidStack.amount);
            for (Object2ObjectMap.Entry<ItemStack, Counter> entry : itemOutputMap.object2ObjectEntrySet())
                MUIUtils.addItemOutputLine(key, entry.getKey(), entry.getValue().getValue(), maxProgress);
            for (Object2ObjectMap.Entry<FluidStack, Counter> entry : fluidOutputMap.object2ObjectEntrySet())
                MUIUtils.addFluidOutputLine(key, entry.getKey(), entry.getValue().getValue(), maxProgress);
        }
    }

    /**
     * Add an item output of a recipe to the display.
     *
     * @param stack        the {@link ItemStack} to display.
     * @param recipeLength the recipe length, in ticks.
     */
    public static void addItemOutputLine(KeyManager keyManager, @Nonnull ItemStack stack, long count, int recipeLength) {
        IKey name = KeyUtil.string(TextFormatting.AQUA, stack.getDisplayName());
        IKey amount = KeyUtil.number(TextFormatting.GOLD, count);
        IKey rate = KeyUtil.string(TextFormatting.WHITE,
                formateRecipeRate(recipeLength, count));

        keyManager.add(Operation.add(new GTObjectDrawable(stack, count)
                .asIcon()
                .asHoverable()
                .addTooltipLine(formateRecipeData(name, amount, rate))));
    }

    /**
     * Add the fluid outputs of a recipe to the display.
     *
     * @param stack        a {@link FluidStack}s to display.
     * @param recipeLength the recipe length, in ticks.
     */
    public static void addFluidOutputLine(KeyManager keyManager, @Nonnull FluidStack stack, long count, int recipeLength) {
        IKey name = KeyUtil.fluid(TextFormatting.AQUA, stack);
        IKey amount = KeyUtil.number(TextFormatting.GOLD, count);
        IKey rate = KeyUtil.string(TextFormatting.WHITE,
                formateRecipeRate(recipeLength, count));

        keyManager.add(Operation.add(new GTObjectDrawable(stack, count)
                .asIcon()
                .asHoverable()
                .addTooltipLine(formateRecipeData(name, amount, rate))));
    }

    public static String formateRecipeRate(int recipeLength, long amount) {
        float perSecond = ((float) amount / recipeLength) * 20f;

        String rate;
        if (perSecond > 1) {
            rate = "(" + String.format("%,.2f", perSecond).replaceAll("\\.?0+$", "") + "/s)";
        } else {
            rate = "(" + String.format("%,.2f", 1 / (perSecond)).replaceAll("\\.?0+$", "") + "s/ea)";
        }

        return rate;
    }

    public static IKey formateRecipeData(IKey name, IKey amount, IKey rate) {
        return IKey.comp(name, KeyUtil.string(TextFormatting.WHITE, " x "), amount, IKey.SPACE, rate);
    }

    public static ModularPanel createPriorityPanel(PanelSyncManager syncManager, IPanelHandler panelHandler, IPrioritySetter iface) {
        syncManager.syncValue("priority_add_1", new InteractionSyncHandler()
                .setOnMousePressed(mouseData -> iface.setPriority((long) iface.getPriority() + 1)));
        syncManager.syncValue("priority_add_10", new InteractionSyncHandler()
                .setOnMousePressed(mouseData -> iface.setPriority((long) iface.getPriority() + 10)));
        syncManager.syncValue("priority_add_100", new InteractionSyncHandler()
                .setOnMousePressed(mouseData -> iface.setPriority((long) iface.getPriority() + 100)));
        syncManager.syncValue("priority_add_1000", new InteractionSyncHandler()
                .setOnMousePressed(mouseData -> iface.setPriority((long) iface.getPriority() + 1000)));
        syncManager.syncValue("priority_multiply_2", new InteractionSyncHandler()
                .setOnMousePressed(mouseData -> iface.setPriority((long) iface.getPriority() * 2)));
        syncManager.syncValue("priority_sub_1", new InteractionSyncHandler()
                .setOnMousePressed(mouseData -> iface.setPriority((long) iface.getPriority() - 1)));
        syncManager.syncValue("priority_sub_10", new InteractionSyncHandler()
                .setOnMousePressed(mouseData -> iface.setPriority((long) iface.getPriority() - 10)));
        syncManager.syncValue("priority_sub_100", new InteractionSyncHandler()
                .setOnMousePressed(mouseData -> iface.setPriority((long) iface.getPriority() - 100)));
        syncManager.syncValue("priority_sub_1000", new InteractionSyncHandler()
                .setOnMousePressed(mouseData -> iface.setPriority((long) iface.getPriority() - 1000)));
        syncManager.syncValue("priority_divide_2", new InteractionSyncHandler()
                .setOnMousePressed(mouseData -> iface.setPriority((long) iface.getPriority() / 2)));

        return ModularPanel.defaultPanel("me.interface.priority.panel", 198, 100)
                .child(IKey.lang("gui.appliedenergistics2.Priority").asWidget()
                        .pos(7, 7))
                .child(new TextFieldWidget()
                        .pos(27, 46)
                        .size(141, 18)
                        .setMaxLength(10)
                        .autoUpdateOnChange(true)
                        .setValidator(MUIUtils::numberValidatorInt)
                        .setPattern(Pattern.compile("\\*?[0-9_]*\\*?"))
                        .value(new StringSyncValue(() -> String.valueOf(iface.getPriority()), s ->
                                iface.setPriority(Long.parseLong(MUIUtils.numberValidatorInt(s))))))
                .child(new ButtonWidget<>()
                        .pos(182, 4)
                        .size(12)
                        .overlay(GuiTextures.CLOSE)
                        .onMousePressed(mouseButton -> {
                            panelHandler.closePanel();
                            return true;
                        }))
                .child(new ButtonWidget<>()
                        .pos(7, 20)
                        .size(31, 20)
                        .overlay(IKey.str("+1"))
                        .syncHandler("priority_add_1"))
                .child(new ButtonWidget<>()
                        .pos(43, 20)
                        .size(38, 20)
                        .overlay(IKey.str("+10"))
                        .syncHandler("priority_add_10"))
                .child(new ButtonWidget<>()
                        .pos(86, 20)
                        .size(45, 20)
                        .overlay(IKey.str("+100"))
                        .syncHandler("priority_add_100"))
                .child(new ButtonWidget<>()
                        .pos(136, 20)
                        .size(52, 20)
                        .overlay(IKey.str("+1000"))
                        .syncHandler("priority_add_1000"))
                .child(new ButtonWidget<>()
                        .pos(7, 46)
                        .overlay(IKey.str("*2"))
                        .syncHandler("priority_multiply_2"))
                .child(new ButtonWidget<>()
                        .pos(7, 70)
                        .size(31, 20)
                        .overlay(IKey.str("-1"))
                        .syncHandler("priority_sub_1"))
                .child(new ButtonWidget<>()
                        .pos(43, 70)
                        .size(38, 20)
                        .overlay(IKey.str("-10"))
                        .syncHandler("priority_sub_10"))
                .child(new ButtonWidget<>()
                        .pos(86, 70)
                        .size(45, 20)
                        .overlay(IKey.str("-100"))
                        .syncHandler("priority_sub_100"))
                .child(new ButtonWidget<>()
                        .pos(136, 70)
                        .size(52, 20)
                        .overlay(IKey.str("-1000"))
                        .syncHandler("priority_sub_1000"))
                .child(new ButtonWidget<>()
                        .pos(170, 46)
                        .overlay(IKey.str("/2"))
                        .syncHandler("priority_divide_2"));
    }

    public static ModularPanel createTicksPanel(PanelSyncManager syncManager, IPanelHandler panelHandler, ITIckSetter iface) {
        syncManager.syncValue("tick_add_1", new InteractionSyncHandler()
                .setOnMousePressed(mouseData -> iface.setTickTime((long) iface.getTickTime() + 1)));
        syncManager.syncValue("tick_add_10", new InteractionSyncHandler()
                .setOnMousePressed(mouseData -> iface.setTickTime((long) iface.getTickTime() + 10)));
        syncManager.syncValue("tick_add_100", new InteractionSyncHandler()
                .setOnMousePressed(mouseData -> iface.setTickTime((long) iface.getTickTime() + 100)));
        syncManager.syncValue("tick_add_1000", new InteractionSyncHandler()
                .setOnMousePressed(mouseData -> iface.setTickTime((long) iface.getTickTime() + 1000)));
        syncManager.syncValue("tick_multiply_2", new InteractionSyncHandler()
                .setOnMousePressed(mouseData -> iface.setTickTime((long) iface.getTickTime() * 2)));
        syncManager.syncValue("tick_sub_1", new InteractionSyncHandler()
                .setOnMousePressed(mouseData -> iface.setTickTime((long) iface.getTickTime() - 1)));
        syncManager.syncValue("tick_sub_10", new InteractionSyncHandler()
                .setOnMousePressed(mouseData -> iface.setTickTime((long) iface.getTickTime() - 10)));
        syncManager.syncValue("tick_sub_100", new InteractionSyncHandler()
                .setOnMousePressed(mouseData -> iface.setTickTime((long) iface.getTickTime() - 100)));
        syncManager.syncValue("tick_sub_1000", new InteractionSyncHandler()
                .setOnMousePressed(mouseData -> iface.setTickTime((long) iface.getTickTime() - 1000)));
        syncManager.syncValue("tick_divide_2", new InteractionSyncHandler()
                .setOnMousePressed(mouseData -> iface.setTickTime((long) iface.getTickTime() / 2)));

        return ModularPanel.defaultPanel("tick.panel", 198, 100)
                .child(IKey.lang("tja.machine.universal.ticks.operation").asWidget()
                        .pos(7, 7))
                .child(new TextFieldWidget()
                        .pos(27, 46)
                        .size(141, 18)
                        .setMaxLength(10)
                        .autoUpdateOnChange(true)
                        .setValidator(MUIUtils::numberValidatorInt)
                        .setPattern(Pattern.compile("\\*?[0-9_]*\\*?"))
                        .value(new StringSyncValue(() -> String.valueOf(iface.getTickTime()), s ->
                                iface.setTickTime(Long.parseLong(MUIUtils.numberValidatorInt(s))))))
                .child(new ButtonWidget<>()
                        .pos(182, 4)
                        .size(12)
                        .overlay(GuiTextures.CLOSE)
                        .onMousePressed(mouseButton -> {
                            panelHandler.closePanel();
                            return true;
                        }))
                .child(new ButtonWidget<>()
                        .pos(7, 20)
                        .size(31, 20)
                        .overlay(IKey.str("+1"))
                        .syncHandler("tick_add_1"))
                .child(new ButtonWidget<>()
                        .pos(43, 20)
                        .size(38, 20)
                        .overlay(IKey.str("+10"))
                        .syncHandler("tick_add_10"))
                .child(new ButtonWidget<>()
                        .pos(86, 20)
                        .size(45, 20)
                        .overlay(IKey.str("+100"))
                        .syncHandler("tick_add_100"))
                .child(new ButtonWidget<>()
                        .pos(136, 20)
                        .size(52, 20)
                        .overlay(IKey.str("+1000"))
                        .syncHandler("tick_add_1000"))
                .child(new ButtonWidget<>()
                        .pos(7, 46)
                        .overlay(IKey.str("*2"))
                        .syncHandler("tick_multiply_2"))
                .child(new ButtonWidget<>()
                        .pos(7, 70)
                        .size(31, 20)
                        .overlay(IKey.str("-1"))
                        .syncHandler("tick_sub_1"))
                .child(new ButtonWidget<>()
                        .pos(43, 70)
                        .size(38, 20)
                        .overlay(IKey.str("-10"))
                        .syncHandler("tick_sub_10"))
                .child(new ButtonWidget<>()
                        .pos(86, 70)
                        .size(45, 20)
                        .overlay(IKey.str("-100"))
                        .syncHandler("tick_sub_100"))
                .child(new ButtonWidget<>()
                        .pos(136, 70)
                        .size(52, 20)
                        .overlay(IKey.str("-1000"))
                        .syncHandler("tick_sub_1000"))
                .child(new ButtonWidget<>()
                        .pos(170, 46)
                        .overlay(IKey.str("/2"))
                        .syncHandler("tick_divide_2"));
    }

    public static ModularPanel createThroughputPanel(PanelSyncManager syncManager, IPanelHandler panelHandler, IThroughputSetter iface) {
        syncManager.syncValue("throughput_add_1", new InteractionSyncHandler()
                .setOnMousePressed(mouseData -> iface.setThroughput(iface.getThroughput() + 1.0)));
        syncManager.syncValue("throughput_add_10", new InteractionSyncHandler()
                .setOnMousePressed(mouseData -> iface.setThroughput(iface.getThroughput() + 10.0)));
        syncManager.syncValue("throughput_add_100", new InteractionSyncHandler()
                .setOnMousePressed(mouseData -> iface.setThroughput(iface.getThroughput() + 100.0)));
        syncManager.syncValue("throughput_add_1000", new InteractionSyncHandler()
                .setOnMousePressed(mouseData -> iface.setThroughput(iface.getThroughput() + 1000.0)));
        syncManager.syncValue("throughput_multiply_2", new InteractionSyncHandler()
                .setOnMousePressed(mouseData -> iface.setThroughput(iface.getThroughput() * 2.0)));
        syncManager.syncValue("throughput_sub_1", new InteractionSyncHandler()
                .setOnMousePressed(mouseData -> iface.setThroughput(iface.getThroughput() - 1.0)));
        syncManager.syncValue("throughput_sub_10", new InteractionSyncHandler()
                .setOnMousePressed(mouseData -> iface.setThroughput(iface.getThroughput() - 10.0)));
        syncManager.syncValue("throughput_sub_100", new InteractionSyncHandler()
                .setOnMousePressed(mouseData -> iface.setThroughput(iface.getThroughput() - 100.0)));
        syncManager.syncValue("throughput_sub_1000", new InteractionSyncHandler()
                .setOnMousePressed(mouseData -> iface.setThroughput(iface.getThroughput() - 1000.0)));
        syncManager.syncValue("throughput_divide_2", new InteractionSyncHandler()
                .setOnMousePressed(mouseData -> iface.setThroughput(iface.getThroughput() / 2.0)));

        return ModularPanel.defaultPanel("throughput.panel", 198, 100)
                .child(IKey.lang("tja.machine.universal.throughput.operation").asWidget()
                        .pos(7, 7))
                .child(new TextFieldWidget()
                        .pos(27, 46)
                        .size(141, 18)
                        .setMaxLength(10)
                        .autoUpdateOnChange(true)
                        .setValidator(MUIUtils::numberValidatorLong)
                        .setPattern(Pattern.compile("\\*?[0-9_]*\\*?"))
                        .value(new StringSyncValue(() -> String.valueOf(iface.getThroughput()), s ->
                                iface.setThroughput(Double.parseDouble(MUIUtils.numberValidatorLong(s))))))
                .child(new ButtonWidget<>()
                        .pos(182, 4)
                        .size(12)
                        .overlay(GuiTextures.CLOSE)
                        .onMousePressed(mouseButton -> {
                            panelHandler.closePanel();
                            return true;
                        }))
                .child(new ButtonWidget<>()
                        .pos(7, 20)
                        .size(31, 20)
                        .overlay(IKey.str("+1"))
                        .syncHandler("throughput_add_1"))
                .child(new ButtonWidget<>()
                        .pos(43, 20)
                        .size(38, 20)
                        .overlay(IKey.str("+10"))
                        .syncHandler("throughput_add_10"))
                .child(new ButtonWidget<>()
                        .pos(86, 20)
                        .size(45, 20)
                        .overlay(IKey.str("+100"))
                        .syncHandler("throughput_add_100"))
                .child(new ButtonWidget<>()
                        .pos(136, 20)
                        .size(52, 20)
                        .overlay(IKey.str("+1000"))
                        .syncHandler("throughput_add_1000"))
                .child(new ButtonWidget<>()
                        .pos(7, 46)
                        .overlay(IKey.str("*2"))
                        .syncHandler("throughput_multiply_2"))
                .child(new ButtonWidget<>()
                        .pos(7, 70)
                        .size(31, 20)
                        .overlay(IKey.str("-1"))
                        .syncHandler("throughput_sub_1"))
                .child(new ButtonWidget<>()
                        .pos(43, 70)
                        .size(38, 20)
                        .overlay(IKey.str("-10"))
                        .syncHandler("throughput_sub_10"))
                .child(new ButtonWidget<>()
                        .pos(86, 70)
                        .size(45, 20)
                        .overlay(IKey.str("-100"))
                        .syncHandler("throughput_sub_100"))
                .child(new ButtonWidget<>()
                        .pos(136, 70)
                        .size(52, 20)
                        .overlay(IKey.str("-1000"))
                        .syncHandler("throughput_sub_1000"))
                .child(new ButtonWidget<>()
                        .pos(170, 46)
                        .overlay(IKey.str("/2"))
                        .syncHandler("throughput_divide_2"));
    }

    public static ModularPanel createItemConfigPanel(PanelSyncManager syncManager,
                                                     IPanelHandler panelHandler,
                                                     IItemConfigSetter config,
                                                     SelectionWidgetGroupSH selectionWidgetGroupSH) {
        syncManager.syncValue("item_add_1", new InteractionSyncHandler()
                .setOnMousePressed(mouseData ->
                        config.setItemCount(config.getItemCount(selectionWidgetGroupSH.getSelectedIndex()) + 1L,
                                selectionWidgetGroupSH.getSelectedIndex())));
        syncManager.syncValue("item_add_10", new InteractionSyncHandler()
                .setOnMousePressed(mouseData ->
                        config.setItemCount(config.getItemCount(selectionWidgetGroupSH.getSelectedIndex()) + 10L,
                                selectionWidgetGroupSH.getSelectedIndex())));
        syncManager.syncValue("item_add_100", new InteractionSyncHandler()
                .setOnMousePressed(mouseData ->
                        config.setItemCount(config.getItemCount(selectionWidgetGroupSH.getSelectedIndex()) + 100L,
                                selectionWidgetGroupSH.getSelectedIndex())));
        syncManager.syncValue("item_add_1000", new InteractionSyncHandler()
                .setOnMousePressed(mouseData ->
                        config.setItemCount(config.getItemCount(selectionWidgetGroupSH.getSelectedIndex()) + 1000L,
                                selectionWidgetGroupSH.getSelectedIndex())));
        syncManager.syncValue("item_multiply_2", new InteractionSyncHandler()
                .setOnMousePressed(mouseData ->
                        config.setItemCount(config.getItemCount(selectionWidgetGroupSH.getSelectedIndex()) * 2L,
                                selectionWidgetGroupSH.getSelectedIndex())));
        syncManager.syncValue("item_sub_1", new InteractionSyncHandler()
                .setOnMousePressed(mouseData ->
                        config.setItemCount(config.getItemCount(selectionWidgetGroupSH.getSelectedIndex()) - 1L,
                                selectionWidgetGroupSH.getSelectedIndex())));
        syncManager.syncValue("item_sub_10", new InteractionSyncHandler()
                .setOnMousePressed(mouseData ->
                        config.setItemCount(config.getItemCount(selectionWidgetGroupSH.getSelectedIndex()) - 10L,
                                selectionWidgetGroupSH.getSelectedIndex())));
        syncManager.syncValue("item_sub_100", new InteractionSyncHandler()
                .setOnMousePressed(mouseData ->
                        config.setItemCount(config.getItemCount(selectionWidgetGroupSH.getSelectedIndex()) - 100L,
                                selectionWidgetGroupSH.getSelectedIndex())));
        syncManager.syncValue("item_sub_1000", new InteractionSyncHandler()
                .setOnMousePressed(mouseData ->
                        config.setItemCount(config.getItemCount(selectionWidgetGroupSH.getSelectedIndex()) - 1000L,
                                selectionWidgetGroupSH.getSelectedIndex())));
        syncManager.syncValue("item_divide_2", new InteractionSyncHandler()
                .setOnMousePressed(mouseData ->
                        config.setItemCount(config.getItemCount(selectionWidgetGroupSH.getSelectedIndex()) / 2L,
                                selectionWidgetGroupSH.getSelectedIndex())));

        return ModularPanel.defaultPanel("item_config.panel", 198, 100)
                .child(new RichTextWidget()
                        .pos(7, 7)
                        .size(162, 8)
                        .autoUpdate(true)
                        .textBuilder(richText -> richText.addLine(IKey.lang("tja.machine.universal.slot_amount.item",
                                selectionWidgetGroupSH.getSelectedIndex()))))
                .child(new TextFieldWidget()
                        .pos(27, 46)
                        .size(141, 18)
                        .setMaxLength(10)
                        .autoUpdateOnChange(true)
                        .setValidator(MUIUtils::numberValidatorInt)
                        .setPattern(Pattern.compile("\\*?[0-9_]*\\*?"))
                        .setEnabledIf(textFieldWidget -> selectionWidgetGroupSH.getSelectedIndex() >= 0)
                        .value(new StringSyncValue(() -> String.valueOf(config.getItemCount(selectionWidgetGroupSH.getSelectedIndex())),
                                s -> config.setItemCount(Long.parseLong(MUIUtils.numberValidatorInt(s)), selectionWidgetGroupSH.getSelectedIndex()))))
                .child(new ButtonWidget<>()
                        .pos(182, 4)
                        .size(12)
                        .overlay(GuiTextures.CLOSE)
                        .onMousePressed(mouseButton -> {
                            panelHandler.closePanel();
                            return true;
                        }))
                .child(new ButtonWidget<>()
                        .pos(7, 20)
                        .size(31, 20)
                        .overlay(IKey.str("+1"))
                        .syncHandler("item_add_1"))
                .child(new ButtonWidget<>()
                        .pos(43, 20)
                        .size(38, 20)
                        .overlay(IKey.str("+10"))
                        .syncHandler("item_add_10"))
                .child(new ButtonWidget<>()
                        .pos(86, 20)
                        .size(45, 20)
                        .overlay(IKey.str("+100"))
                        .syncHandler("item_add_100"))
                .child(new ButtonWidget<>()
                        .pos(136, 20)
                        .size(52, 20)
                        .overlay(IKey.str("+1000"))
                        .syncHandler("item_add_1000"))
                .child(new ButtonWidget<>()
                        .pos(7, 46)
                        .overlay(IKey.str("*2"))
                        .syncHandler("item_multiply_2"))
                .child(new ButtonWidget<>()
                        .pos(7, 70)
                        .size(31, 20)
                        .overlay(IKey.str("-1"))
                        .syncHandler("item_sub_1"))
                .child(new ButtonWidget<>()
                        .pos(43, 70)
                        .size(38, 20)
                        .overlay(IKey.str("-10"))
                        .syncHandler("item_sub_10"))
                .child(new ButtonWidget<>()
                        .pos(86, 70)
                        .size(45, 20)
                        .overlay(IKey.str("-100"))
                        .syncHandler("item_sub_100"))
                .child(new ButtonWidget<>()
                        .pos(136, 70)
                        .size(52, 20)
                        .overlay(IKey.str("-1000"))
                        .syncHandler("item_sub_1000"))
                .child(new ButtonWidget<>()
                        .pos(170, 46)
                        .overlay(IKey.str("/2"))
                        .syncHandler("item_divide_2"));
    }

    public static ModularPanel createFluidConfigPanel(PanelSyncManager syncManager,
                                                     IPanelHandler panelHandler,
                                                     IFluidConfigSetter config,
                                                     SelectionWidgetGroupSH selectionWidgetGroupSH) {
        syncManager.syncValue("fluid_add_1", new InteractionSyncHandler()
                .setOnMousePressed(mouseData ->
                        config.setFluidCount(config.getFluidCount(selectionWidgetGroupSH.getSelectedIndex()) + 1L,
                                selectionWidgetGroupSH.getSelectedIndex())));
        syncManager.syncValue("fluid_add_10", new InteractionSyncHandler()
                .setOnMousePressed(mouseData ->
                        config.setFluidCount(config.getFluidCount(selectionWidgetGroupSH.getSelectedIndex()) + 10L,
                                selectionWidgetGroupSH.getSelectedIndex())));
        syncManager.syncValue("fluid_add_100", new InteractionSyncHandler()
                .setOnMousePressed(mouseData ->
                        config.setFluidCount(config.getFluidCount(selectionWidgetGroupSH.getSelectedIndex()) + 100L,
                                selectionWidgetGroupSH.getSelectedIndex())));
        syncManager.syncValue("fluid_add_1000", new InteractionSyncHandler()
                .setOnMousePressed(mouseData ->
                        config.setFluidCount(config.getFluidCount(selectionWidgetGroupSH.getSelectedIndex()) + 1000L,
                                selectionWidgetGroupSH.getSelectedIndex())));
        syncManager.syncValue("fluid_multiply_2", new InteractionSyncHandler()
                .setOnMousePressed(mouseData ->
                        config.setFluidCount(config.getFluidCount(selectionWidgetGroupSH.getSelectedIndex()) * 2L,
                                selectionWidgetGroupSH.getSelectedIndex())));
        syncManager.syncValue("fluid_sub_1", new InteractionSyncHandler()
                .setOnMousePressed(mouseData ->
                        config.setFluidCount(config.getFluidCount(selectionWidgetGroupSH.getSelectedIndex()) - 1L,
                                selectionWidgetGroupSH.getSelectedIndex())));
        syncManager.syncValue("fluid_sub_10", new InteractionSyncHandler()
                .setOnMousePressed(mouseData ->
                        config.setFluidCount(config.getFluidCount(selectionWidgetGroupSH.getSelectedIndex()) - 10L,
                                selectionWidgetGroupSH.getSelectedIndex())));
        syncManager.syncValue("fluid_sub_100", new InteractionSyncHandler()
                .setOnMousePressed(mouseData ->
                        config.setFluidCount(config.getFluidCount(selectionWidgetGroupSH.getSelectedIndex()) - 100L,
                                selectionWidgetGroupSH.getSelectedIndex())));
        syncManager.syncValue("fluid_sub_1000", new InteractionSyncHandler()
                .setOnMousePressed(mouseData ->
                        config.setFluidCount(config.getFluidCount(selectionWidgetGroupSH.getSelectedIndex()) - 1000L,
                                selectionWidgetGroupSH.getSelectedIndex())));
        syncManager.syncValue("fluid_divide_2", new InteractionSyncHandler()
                .setOnMousePressed(mouseData ->
                        config.setFluidCount(config.getFluidCount(selectionWidgetGroupSH.getSelectedIndex()) / 2L,
                                selectionWidgetGroupSH.getSelectedIndex())));

        return ModularPanel.defaultPanel("fluid_config.panel", 198, 100)
                .child(new RichTextWidget()
                        .pos(7, 7)
                        .size(162, 8)
                        .autoUpdate(true)
                        .textBuilder(richText -> richText.addLine(IKey.lang("tja.machine.universal.slot_amount.fluid",
                                selectionWidgetGroupSH.getSelectedIndex()))))
                .child(new TextFieldWidget()
                        .pos(27, 46)
                        .size(141, 18)
                        .setMaxLength(10)
                        .autoUpdateOnChange(true)
                        .setValidator(MUIUtils::numberValidatorInt)
                        .setPattern(Pattern.compile("\\*?[0-9_]*\\*?"))
                        .setEnabledIf(textFieldWidget -> selectionWidgetGroupSH.getSelectedIndex() >= 0)
                        .value(new StringSyncValue(() -> String.valueOf(config.getFluidCount(selectionWidgetGroupSH.getSelectedIndex())),
                                s -> config.setFluidCount(Long.parseLong(MUIUtils.numberValidatorInt(s)), selectionWidgetGroupSH.getSelectedIndex()))))
                .child(new ButtonWidget<>()
                        .pos(182, 4)
                        .size(12)
                        .overlay(GuiTextures.CLOSE)
                        .onMousePressed(mouseButton -> {
                            panelHandler.closePanel();
                            return true;
                        }))
                .child(new ButtonWidget<>()
                        .pos(7, 20)
                        .size(31, 20)
                        .overlay(IKey.str("+1"))
                        .syncHandler("fluid_add_1"))
                .child(new ButtonWidget<>()
                        .pos(43, 20)
                        .size(38, 20)
                        .overlay(IKey.str("+10"))
                        .syncHandler("fluid_add_10"))
                .child(new ButtonWidget<>()
                        .pos(86, 20)
                        .size(45, 20)
                        .overlay(IKey.str("+100"))
                        .syncHandler("fluid_add_100"))
                .child(new ButtonWidget<>()
                        .pos(136, 20)
                        .size(52, 20)
                        .overlay(IKey.str("+1000"))
                        .syncHandler("fluid_add_1000"))
                .child(new ButtonWidget<>()
                        .pos(7, 46)
                        .overlay(IKey.str("*2"))
                        .syncHandler("fluid_multiply_2"))
                .child(new ButtonWidget<>()
                        .pos(7, 70)
                        .size(31, 20)
                        .overlay(IKey.str("-1"))
                        .syncHandler("fluid_sub_1"))
                .child(new ButtonWidget<>()
                        .pos(43, 70)
                        .size(38, 20)
                        .overlay(IKey.str("-10"))
                        .syncHandler("fluid_sub_10"))
                .child(new ButtonWidget<>()
                        .pos(86, 70)
                        .size(45, 20)
                        .overlay(IKey.str("-100"))
                        .syncHandler("fluid_sub_100"))
                .child(new ButtonWidget<>()
                        .pos(136, 70)
                        .size(52, 20)
                        .overlay(IKey.str("-1000"))
                        .syncHandler("fluid_sub_1000"))
                .child(new ButtonWidget<>()
                        .pos(170, 46)
                        .overlay(IKey.str("/2"))
                        .syncHandler("fluid_divide_2"));
    }

    public static Widget<?> createPatternMultiToolWidget(PanelSyncManager syncManager, UISettings settings, ItemStack patternMultiTool) {
        final boolean isUpgraded = patternMultiTool.isItemEqual(TJAAE2Items.SUPER_PATTERN_MULTIPLIER.maybeStack(1).orElse(ItemStack.EMPTY));
        final NBTTagCompound compound = TJAItemUtils.getCompoundFromStack(patternMultiTool);
        final NBTTagCompound invTag = compound.getCompoundTag("inv");
        final NBTTagCompound upgradeTag = compound.getCompoundTag("upgrades");
        final FilteredItemStackHandler multiPatternSlots = new FilteredItemStackHandler(isUpgraded ? 72 : 36, 64)
                .setItemStackPredicate((slot, itemStack) ->
                        itemStack.isItemEqual(Api.INSTANCE.definitions().materials().blankPattern().maybeStack(1).orElse(ItemStack.EMPTY)) ||
                        itemStack.isItemEqual(Api.INSTANCE.definitions().items().encodedPattern().maybeStack(1).orElse(ItemStack.EMPTY)) ||
                        itemStack.isItemEqual(TJAItemUtils.getItemStackFromName("ae2fc:dense_encoded_pattern")));
        multiPatternSlots.setOnContentsChangedPost((slot, itemStack) -> writePatternMultiToolToNBT(multiPatternSlots, invTag));
        final FilteredItemStackHandler multiUpgradeSlots = new FilteredItemStackHandler(isUpgraded ? 7 : 3, 1)
                .setItemStackPredicate((slot, itemStack) ->
                        itemStack.isItemEqual(Api.INSTANCE.definitions().materials().cardCapacity().maybeStack(1).orElse(ItemStack.EMPTY)));
        multiUpgradeSlots.setOnContentsChangedPost((slot, itemStack) -> writePatternMultiToolToNBT(multiUpgradeSlots, upgradeTag));

        syncManager.syncValue("pattern_multiply_2", new InteractionSyncHandler()
                .setOnMousePressed(mouseData -> TJAUtility.changeInterfacePatternAmount(multiPatternSlots, m -> m * 2,
                        () -> writePatternMultiToolToNBT(multiPatternSlots, invTag))));
        syncManager.syncValue("pattern_multiply_3", new InteractionSyncHandler()
                .setOnMousePressed(mouseData -> TJAUtility.changeInterfacePatternAmount(multiPatternSlots, m -> m * 3,
                        () -> writePatternMultiToolToNBT(multiPatternSlots, invTag))));
        syncManager.syncValue("pattern_add_1", new InteractionSyncHandler()
                .setOnMousePressed(mouseData -> TJAUtility.changeInterfacePatternAmount(multiPatternSlots, m -> m + 1,
                        () -> writePatternMultiToolToNBT(multiPatternSlots, invTag))));
        syncManager.syncValue("pattern_divide_2", new InteractionSyncHandler()
                .setOnMousePressed(mouseData -> TJAUtility.changeInterfacePatternAmount(multiPatternSlots, m -> m / 2,
                        () -> writePatternMultiToolToNBT(multiPatternSlots, invTag))));
        syncManager.syncValue("pattern_divide_3", new InteractionSyncHandler()
                .setOnMousePressed(mouseData -> TJAUtility.changeInterfacePatternAmount(multiPatternSlots, m -> m / 3,
                        () -> writePatternMultiToolToNBT(multiPatternSlots, invTag))));
        syncManager.syncValue("pattern_sub_1", new InteractionSyncHandler()
                .setOnMousePressed(mouseData -> TJAUtility.changeInterfacePatternAmount(multiPatternSlots, m -> m - 1,
                        () -> writePatternMultiToolToNBT(multiPatternSlots, invTag))));
        syncManager.syncValue("pattern_clear", new InteractionSyncHandler()
                .setOnMousePressed(mouseData -> TJAUtility.clearPatterns(multiPatternSlots,
                        () -> writePatternMultiToolToNBT(multiPatternSlots, invTag))));
        final IntSyncValue multiPatternUpgrades = new IntSyncValue(multiUpgradeSlots::getSlotsFilled);
        syncManager.syncValue("multi_pattern_upgrades", multiPatternUpgrades);

        syncManager.registerSlotGroup(new SlotGroup("multi_tool_inventory", 4, 0, true));
        syncManager.registerSlotGroup(new SlotGroup("multi_tool_upgrade_inventory", 1, 1, true));

        final Flow flow = Flow.col();
        settings.getRecipeViewerSettings().addExclusionArea(flow);

        syncManager.addOpenListener(player -> {
            if (!patternMultiTool.isEmpty()) {
                readPatternMultiToolNBT(multiPatternSlots, invTag.getTagList("Items", 10));
                readPatternMultiToolNBT(multiUpgradeSlots, upgradeTag.getTagList("Items", 10));
                if (patternMultiTool.getTagCompound() == null || patternMultiTool.getTagCompound().isEmpty()) {
                    compound.setTag("inv", invTag);
                    compound.setTag("upgrades", upgradeTag);
                    patternMultiTool.setTagCompound(compound);
                }
            }
        });

        return patternMultiTool.isEmpty() ? new Widget<>() :
                flow.rightRel(1.12f)
                        .size(105, 222)
                        .background(GuiTextures.MC_BACKGROUND)
                        .child(new TextWidget<>(IKey.str(patternMultiTool.getDisplayName()))
                                .pos(7, 4))
                        .child(new Grid()
                                .pos(7, 14)
                                .size(72, 166)
                                .scrollable(new HorizontalScrollData() {{
                                    this.setScrollSize(multiPatternSlots.getSlots() * 18 / 9);
                                }})
                                .gridOfSizeHeight(multiPatternSlots.getSlots(), 9, (x, y, i) -> new ItemSlot()
                                        .setEnabledIf(slot -> x <= multiPatternUpgrades.getIntValue())
                                        .background(GuiTextures.SLOT_ITEM, TJAGuiTextures.PATTERN_OVERLAY)
                                        .slot(new TJAModularSlot(multiPatternSlots, i)
                                                .slotGroup("multi_tool_inventory"))))
                        .child(Flow.col()
                                .pos(79, 14)
                                .size(18, multiUpgradeSlots.getSlots() * 18)
                                .children(multiUpgradeSlots.getSlots(), i -> new ItemSlot()
                                        .background(GuiTextures.SLOT_ITEM, TJAGuiTextures.UPGRADE_OVERLAY)
                                        .slot(new TJAModularSlot(multiUpgradeSlots, i)
                                                .slotGroup("multi_tool_upgrade_inventory"))))
                        .child(new ButtonWidget<>()
                                .pos(7, 180)
                                .size(18)
                                .overlay(IKey.str("*2"))
                                .hoverBackground(GuiTextures.MC_BUTTON_HOVERED)
                                .addTooltipLine(IKey.lang("gui.action.MULTIPLY_2.name"))
                                .addTooltipLine(IKey.lang("gui.pattern_term.auto_fill_pattern.MULTIPLY_2.text")
                                        .style(TextFormatting.GRAY))
                                .syncHandler("pattern_multiply_2"))
                        .child(new ButtonWidget<>()
                                .pos(25, 180)
                                .size(18)
                                .overlay(IKey.str("*3"))
                                .hoverBackground(GuiTextures.MC_BUTTON_HOVERED)
                                .addTooltipLine(IKey.lang("gui.action.MULTIPLY_3.name"))
                                .addTooltipLine(IKey.lang("gui.pattern_term.auto_fill_pattern.MULTIPLY_3.text")
                                        .style(TextFormatting.GRAY))
                                .syncHandler("pattern_multiply_3"))
                        .child(new ButtonWidget<>()
                                .pos(43, 180)
                                .size(18)
                                .overlay(IKey.str("+1"))
                                .hoverBackground(GuiTextures.MC_BUTTON_HOVERED)
                                .addTooltipLine(IKey.lang("gui.tooltips.appliedenergistics2.IncreaseByOne"))
                                .addTooltipLine(IKey.lang("gui.tooltips.appliedenergistics2.IncreaseByOneDesc")
                                        .style(TextFormatting.GRAY))
                                .syncHandler("pattern_add_1"))
                        .child(new ButtonWidget<>()
                                .pos(7, 198)
                                .size(18)
                                .overlay(IKey.str("/2"))
                                .hoverBackground(GuiTextures.MC_BUTTON_HOVERED)
                                .addTooltipLine(IKey.lang("gui.action.DIVIDE_2.name"))
                                .addTooltipLine(IKey.lang("gui.pattern_term.auto_fill_pattern.DIVIDE_2.text")
                                        .style(TextFormatting.GRAY))
                                .syncHandler("pattern_divide_2"))
                        .child(new ButtonWidget<>()
                                .pos(25, 198)
                                .size(18)
                                .overlay(IKey.str("/3"))
                                .hoverBackground(GuiTextures.MC_BUTTON_HOVERED)
                                .addTooltipLine(IKey.lang("gui.action.DIVIDE_3.name"))
                                .addTooltipLine(IKey.lang("gui.pattern_term.auto_fill_pattern.DIVIDE_3.text")
                                        .style(TextFormatting.GRAY))
                                .syncHandler("pattern_divide_3"))
                        .child(new ButtonWidget<>()
                                .pos(43, 198)
                                .size(18)
                                .overlay(IKey.str("-1"))
                                .hoverBackground(GuiTextures.MC_BUTTON_HOVERED)
                                .addTooltipLine(IKey.lang("gui.tooltips.appliedenergistics2.DecreaseByOne"))
                                .addTooltipLine(IKey.lang("gui.tooltips.appliedenergistics2.DecreaseByOneDesc")
                                        .style(TextFormatting.GRAY))
                                .syncHandler("pattern_sub_1"))
                        .child(new ButtonWidget<>()
                                .pos(61, 180)
                                .size(36)
                                .overlay(IKey.str("X"))
                                .hoverBackground(GuiTextures.MC_BUTTON_HOVERED)
                                .addTooltipLine(IKey.lang("nae2.pattern_multiplier.unencode"))
                                .addTooltipLine(IKey.lang("nae2.pattern_multiplier.unencode.desc")
                                        .style(TextFormatting.GRAY))
                                .syncHandler("pattern_clear"));
    }

    public static ItemStack getPatternMultiTool(PosGuiData data) {
        return Optional.of(data.getPlayer().inventory.mainInventory)
                .map(inventory -> {
                    final ItemStack multiPattern = TJAItemUtils.getItemStackFromName("nae2:pattern_multiplier");
                    final ItemStack multiPattern2 = TJAAE2Items.SUPER_PATTERN_MULTIPLIER.maybeStack(1).orElse(ItemStack.EMPTY);
                    for (final ItemStack stack : inventory) {
                        if ((TJAValues.isModLoaded(TJAValues.NAE2_MOD_ID) && stack.isItemEqual(multiPattern)) || stack.isItemEqual(multiPattern2))
                            return stack;
                    }
                    if (TJAValues.isModLoaded(TJAValues.BAUBLES_MOD_ID)) {
                        final IItemHandlerModifiable baubleSlots = BaublesApi.getBaublesHandler(data.getPlayer());
                        for (int i = 0; i < baubleSlots.getSlots(); i++) {
                            final ItemStack stack = baubleSlots.getStackInSlot(i);
                            if ((TJAValues.isModLoaded(TJAValues.NAE2_MOD_ID) && stack.isItemEqual(multiPattern)) || stack.isItemEqual(multiPattern2))
                                return baubleSlots.getStackInSlot(i);
                        }
                    }
                    return ItemStack.EMPTY;
                }).get();
    }

    public static void writePatternMultiToolToNBT(IItemHandler itemHandler, NBTTagCompound compound) {
        final NBTTagList tagList = new NBTTagList();
        for (int i = 0; i < itemHandler.getSlots(); i++) {
            final ItemStack stack = itemHandler.getStackInSlot(i);
            if (!stack.isEmpty()) {
                final NBTTagCompound tagCompound = stack.serializeNBT();
                tagCompound.setInteger("Slot", i);
                tagList.appendTag(tagCompound);
            }
        }
        compound.setTag("Items", tagList);
    }

    public static void readPatternMultiToolNBT(IItemHandlerModifiable itemHandler, NBTTagList tagList) {
        for (int i = 0; i < tagList.tagCount(); i++) {
            final NBTTagCompound compound = tagList.getCompoundTagAt(i);
            if (compound.hasKey("Slot")) {
                final ItemStack patternStack = TJAItemUtils.getItemStackFromName(compound.getString("id"),
                        compound.getInteger("Count"), compound.getShort("Damage"));
                if (compound.hasKey("tag", Constants.NBT.TAG_COMPOUND))
                    patternStack.setTagCompound(compound.getCompoundTag("tag"));
                itemHandler.setStackInSlot(compound.getInteger("Slot"), patternStack);
            }
        }
    }

    /**
     * @param itemBlacklist prevents the slots from being interacted with if they contain the passed in {@link ItemStack}
     * @return player slot group widget
     */
    public static IWidget createPlayerSlots(EntityPlayer player, ItemStack... itemBlacklist) {
        final IdentityHashMap<ItemStack, ItemStack> stackIdentityHashMap = new IdentityHashMap<>(Arrays.stream(itemBlacklist)
                .collect(Collectors.toMap(k -> k, v -> v)));
        return SlotGroupWidget.playerInventory(7, true, (i, slot) -> {
            final ItemStack stack = player.inventory.getStackInSlot(i);
            return stack.isEmpty() || !stackIdentityHashMap.containsValue(stack) ? slot : new UnclickableItemSlot();
        }).left(7);
    }

    public static String numberValidatorInt(String text) {
        if (text == null || text.isEmpty() || text.startsWith("-") && text.length() == 1)
            return String.valueOf(0);
        if (text.startsWith("0") && text.length() > 1)
            return String.valueOf(0);
        if (text.length() > 10)
            if (text.startsWith("-")) {
                if (text.length() > 11)
                    return String.valueOf(Integer.MIN_VALUE);
            } else return String.valueOf(Integer.MAX_VALUE);
        return text;
    }

    public static String numberValidatorLong(String text) {
        if (text == null || text.isEmpty() || text.startsWith("-") && text.length() == 1)
            return String.valueOf(0);
        if (text.startsWith("0") && text.length() > 1)
            return String.valueOf(0);
        if (text.length() > 18)
            if (text.startsWith("-")) {
                if (text.length() > 19)
                    return String.valueOf(Long.MIN_VALUE);
            } else return String.valueOf(Long.MAX_VALUE);
        return text;
    }
}
