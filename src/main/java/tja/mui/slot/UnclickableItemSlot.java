package tja.mui.slot;

import com.cleanroommc.modularui.widgets.slot.ItemSlot;

import javax.annotation.Nonnull;

public class UnclickableItemSlot extends ItemSlot {

    @Nonnull
    @Override
    public Result onMousePressed(int mouseButton) {
        return Result.SUCCESS;
    }

    @Override
    public void onMouseDrag(int mouseButton, long timeSinceClick) {}
}
