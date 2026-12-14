package net.forshen.createtrucksandstuff.frame;

import net.minecraft.util.StringRepresentable;

/** What stands behind a bull bar, so the struts on its corners reach it. */
public enum BullBarMount implements StringRepresentable {
    /** Nothing to hold on to: no struts. */
    NONE("none"),
    /** A block with a full face towards the bar: 2 px struts. */
    BLOCK("block"),
    /** A Truck Grille panel at the back of the block behind: struts through to it. */
    PANEL("panel");

    private final String serializedName;

    BullBarMount(String serializedName) {
        this.serializedName = serializedName;
    }

    @Override
    public String getSerializedName() {
        return serializedName;
    }
}
