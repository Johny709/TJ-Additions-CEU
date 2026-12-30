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
import net.minecraft.item.ItemStack;
import net.minecraft.nbt.NBTTagCompound;
import net.minecraft.util.BlockRenderLayer;
import net.minecraft.util.EnumFacing;
import tja.integration.ae2.IItemConfigSetter;
import tja.mui.MUIUtils;
import tja.mui.sync.SelectionWidgetGroupSH;
import tja.mui.sync.TJAPhantomItemSlotSH;
import tja.mui.widget.SelectionWidgetGroup;
import tja.mui.widget.TJAPhantomItemSlotWidget;
import tja.textures.TJATextures;

import javax.annotation.Nonnull;

public class VoidAdvancedItemCover extends VoidItemCover implements IItemConfigSetter {

    private VoidMode voidMode = VoidMode.NORMAL;

    public VoidAdvancedItemCover(@Nonnull CoverDefinition definition, @Nonnull CoverableView coverableView, @Nonnull EnumFacing attachedSide) {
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

        final SelectionWidgetGroupSH itemSelectionSH = new SelectionWidgetGroupSH();
        syncManager.syncValue("item_selection", itemSelectionSH);
        final IPanelHandler itemConfig = syncManager.syncedPanel("item_config.panel", true,
                (panelBuilder, subPanel) -> MUIUtils.createItemConfigPanel(panelBuilder, subPanel, this, itemSelectionSH));
        itemSelectionSH.setIndexListener(i -> {
            if (!itemConfig.isPanelOpen() && syncManager.isClient())
                itemConfig.openPanel();
        });
        return super.buildUI(data, syncManager, settings)
                .height(208)
                .child(new SelectionWidgetGroup()
                        .pos(61, 8)
                        .size(72)
                        .gridOfSizeWidth(this.itemFilter.getSlots(), 4, (x, y, i) -> new TJAPhantomItemSlotWidget()
                                .syncHandler(new TJAPhantomItemSlotSH(this.itemFilter, i, item -> {
                                    if (item.isEmpty()) return;
                                    this.itemType.put(item, item);
                                }, this.itemType::remove).setPutItemsPredicate(item -> !this.itemType.containsKey(item))))
                        .syncHandler("item_selection"))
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
                for (int i = 0; i < this.itemHandler.getSlots(); i++) {
                    final ItemStack stack = this.itemHandler.getStackInSlot(i);
                    if (stack.isEmpty()) continue;
                    final ItemStack filterStack = this.itemType.get(stack);
                    if (filterStack != null && stack.getCount() > filterStack.getCount())
                        this.itemHandler.extractItem(i, stack.getCount() - filterStack.getCount(), false);
                }
            } else for (int i = 0; i < this.itemHandler.getSlots(); i++) {
                final ItemStack stack = this.itemHandler.getStackInSlot(i);
                if (stack.isEmpty() || !this.itemType.containsKey(stack)) continue;
                this.itemHandler.extractItem(i, Integer.MAX_VALUE, false);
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
        return "metaitem.void_advanced_item_cover.name";
    }

    @Override
    protected int slotAmount() {
        return 16;
    }

    public int getVoidMode() {
        return this.voidMode.ordinal();
    }

    public void setVoidMode(int voidMode) {
        this.voidMode = VoidMode.values()[voidMode];
        this.markAsDirty();
    }

    @Override
    public void setItemCount(long count, int index) {
        if (index < 0 || index >= this.itemFilter.getSlots()) return;
        final ItemStack stack = this.itemFilter.getStackInSlot(index);
        if (stack.isEmpty()) return;
        stack.setCount((int) Math.min(Integer.MAX_VALUE, count));
        this.itemType.put(stack, stack);
        this.markAsDirty();
    }

    @Override
    public int getItemCount(int index) {
        return index >= 0 && index < this.itemFilter.getSlots() ? this.itemFilter.getStackInSlot(index).getCount() : 0;
    }
}
