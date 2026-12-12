package net.forshen.createtrucksandstuff.ui;

/** A rectangle on screen, in GUI pixels: left, top, width and height. */
public record Box(int x, int y, int width, int height) {

    /** One past the right edge. */
    public int right() {
        return x + width;
    }

    /** One past the bottom edge. */
    public int bottom() {
        return y + height;
    }

    public boolean contains(double mouseX, double mouseY) {
        return mouseX >= x && mouseX < right() && mouseY >= y && mouseY < bottom();
    }
}
