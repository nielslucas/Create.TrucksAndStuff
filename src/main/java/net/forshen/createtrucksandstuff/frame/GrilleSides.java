package net.forshen.createtrucksandstuff.frame;

/**
 * Which sides of a truck grille join another grille, seen from the front of the grille: a joined side has no chrome
 * rim, so grilles next to each other show one rim around all of them.
 */
public record GrilleSides(boolean up, boolean down, boolean left, boolean right) {
    /** The sides after a mirror, which turns the grille around: what was on its left is now on its right. */
    public GrilleSides mirrored() {
        return new GrilleSides(up, down, right, left);
    }
}
