package tja.items.covers;

import net.minecraft.util.IStringSerializable;

import javax.annotation.Nonnull;

public enum VoidMode implements IStringSerializable {

    NORMAL("void_cover.mode.normal"),
    EXACT("void_cover.mode.exact");

    private final String mode;

    VoidMode(String mode) {
        this.mode = mode;
    }

    @Nonnull
    @Override
    public String getName() {
        return this.mode;
    }
}
