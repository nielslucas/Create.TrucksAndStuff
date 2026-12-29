package net.forshen.createtrucksandstuff.machine;

/** Where the items lie on a machine's table: in rows around the middle, smaller when there are more. */
public record TableLayout(int columns, int rows, float scale) {
    // how much of the table's top the items share
    private static final double SPREAD = 0.84;
    private static final float LARGEST = 1;

    /** A place on the table, from its middle, in blocks. */
    public record Spot(double x, double z) {
    }

    public static TableLayout of(int items) {
        int columns = (int) Math.ceil(Math.sqrt(items));
        int rows = Math.ceilDiv(items, columns);

        // an item is half a block wide at full size
        return new TableLayout(columns, rows, (float) Math.min(LARGEST, 2 * SPREAD / columns));
    }

    public Spot spot(int index) {
        return new Spot(along(index % columns, columns), along(index / columns, rows));
    }

    private double along(int place, int places) {
        return (place - (places - 1) / 2.0) * SPREAD / columns;
    }
}
