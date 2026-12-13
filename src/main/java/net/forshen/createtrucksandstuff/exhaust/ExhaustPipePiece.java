package net.forshen.createtrucksandstuff.exhaust;

/**
 * Which piece of a stacked exhaust pipe one block is: whether it has the heat shield at its bottom and the cut end at
 * its top. A pipe on its own has both, the bottom of a stack only the shield, the top only the cut end, and the blocks in
 * between neither.
 */
public record ExhaustPipePiece(boolean shield, boolean tip) {
    public static final ExhaustPipePiece SINGLE = new ExhaustPipePiece(true, true);
    public static final ExhaustPipePiece BOTTOM = new ExhaustPipePiece(true, false);
    public static final ExhaustPipePiece MIDDLE = new ExhaustPipePiece(false, false);
    public static final ExhaustPipePiece TOP = new ExhaustPipePiece(false, true);

    /** The piece for a pipe in a stack: the shield where no pipe is below, the cut end where none is above. */
    public static ExhaustPipePiece joined(boolean pipeAbove, boolean pipeBelow) {
        return new ExhaustPipePiece(!pipeBelow, !pipeAbove);
    }

    /** The piece the wrench switches to: single, bottom, middle, top, and round again. */
    public ExhaustPipePiece next() {
        if (equals(SINGLE)) {
            return BOTTOM;
        }

        if (equals(BOTTOM)) {
            return MIDDLE;
        }

        if (equals(MIDDLE)) {
            return TOP;
        }

        return SINGLE;
    }
}
