package net.forshen.createtrucksandstuff.frame;

/**
 * Picks the corner a placed Truck Steel Deck Corner cuts off. Its straight sides go against the decks next to it and
 * the cut toward the open sides. Where the decks leave a choice, the click decides: on a block's side face the cut
 * points away from that block, so its straight side lies against the block clicked on; on a top or bottom face it is the
 * corner nearest to the click. Pure logic, so it can be tested without Minecraft.
 */
final class CutCorner {
    /** A corner of the block, seen from above. */
    record Corner(boolean east, boolean south) {
    }

    private CutCorner() {
    }

    /**
     * @param offsetX     where the click hit, 0 to 1 across the new block
     * @param offsetZ     likewise along z
     * @param awayX       the clicked face's direction along x (1 when the new block is east of the block clicked on), 0
     *                    for a top or bottom face
     * @param awayZ       likewise along z
     * @param decksBeside whether a deck at the same height is next to the new block on its north, east, south and west
     *                    side
     */
    static Corner choose(double offsetX, double offsetZ, int awayX, int awayZ, boolean[] decksBeside) {
        boolean clickedEast = awayX != 0 ? awayX > 0 : offsetX > 0.5;
        boolean clickedSouth = awayZ != 0 ? awayZ > 0 : offsetZ > 0.5;
        Corner clicked = new Corner(clickedEast, clickedSouth);
        Corner best = clicked;
        int bestScore = score(clicked, decksBeside);

        for (Corner corner : new Corner[] {
            new Corner(clickedEast, !clickedSouth), new Corner(!clickedEast, clickedSouth), new Corner(!clickedEast, !clickedSouth)
        }) {
            int score = score(corner, decksBeside);

            if (score > bestScore) {
                best = corner;
                bestScore = score;
            }
        }

        return best;
    }

    // decks against the straight sides count for it, decks against the cut against it
    private static int score(Corner corner, boolean[] decksBeside) {
        boolean deckNorth = decksBeside[0];
        boolean deckEast = decksBeside[1];
        boolean deckSouth = decksBeside[2];
        boolean deckWest = decksBeside[3];
        boolean deckOnCutX = corner.east ? deckEast : deckWest;
        boolean deckOnCutZ = corner.south ? deckSouth : deckNorth;
        boolean deckOnStraightX = corner.east ? deckWest : deckEast;
        boolean deckOnStraightZ = corner.south ? deckNorth : deckSouth;

        return count(deckOnStraightX) + count(deckOnStraightZ) - count(deckOnCutX) - count(deckOnCutZ);
    }

    private static int count(boolean deck) {
        return deck ? 1 : 0;
    }
}
