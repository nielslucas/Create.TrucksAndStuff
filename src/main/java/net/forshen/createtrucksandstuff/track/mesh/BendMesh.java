package net.forshen.createtrucksandstuff.track.mesh;

import java.util.HashSet;
import java.util.List;
import java.util.Set;
import java.util.stream.DoubleStream;
import java.util.stream.Stream;
import org.jetbrains.annotations.Nullable;

/**
 * The quads of a road bend. The ones that lie on mud are left out: the mud has a groove there. The extra ruts of fixed
 * axles are also left out where there is no ground under them. Pure logic: no Minecraft types.
 */
public final class BendMesh {
    private final List<MeshQuad> quads;
    private final List<MeshQuad> extraQuads;
    private final int originY;
    private final Set<Cell> cells = new HashSet<>();
    private final Set<Cell> extraCells = new HashSet<>();
    private volatile @Nullable Drawn drawn;

    /** The ground with its top at a height in the world, in half blocks. */
    @FunctionalInterface
    public interface Ground {
        boolean isMud(int x, int halfY, int z);

        /** Whether nothing there can carry a rut. */
        default boolean isOpen(int x, int halfY, int z) {
            return false;
        }
    }

    /** @param originY the height in the world that the corners of the quads count from */
    public BendMesh(List<MeshQuad> quads, int originY) {
        this(quads, List.of(), originY);
    }

    /** @param extraQuads the ruts of fixed axles */
    public BendMesh(List<MeshQuad> quads, List<MeshQuad> extraQuads, int originY) {
        this.quads = quads;
        this.extraQuads = extraQuads;
        this.originY = originY;
        quads.forEach(quad -> cells.add(cell(quad)));
        extraQuads.forEach(quad -> extraCells.add(cell(quad)));
    }

    /** The quads to draw on this ground: the same list as last time when nothing changed. */
    public List<MeshQuad> on(Ground ground) {
        Set<Cell> muddy = muddyCells(ground);
        Set<Cell> bare = bareCells(ground);
        Drawn last = drawn;

        if (last != null && last.muddy.equals(muddy) && last.bare.equals(bare)) {
            return last.quads;
        }

        List<MeshQuad> shown = Stream.concat(quads.stream()
                .filter(quad -> !muddy.contains(cell(quad))),
            extraQuads.stream()
                .filter(quad -> !bare.contains(cell(quad))))
            .toList();
        Drawn now = new Drawn(muddy, bare, shown);

        drawn = now;

        return now.quads;
    }

    /** Whether the ground is different from what the quads were last drawn on. */
    public boolean isOutdated(Ground ground) {
        Drawn last = drawn;

        return last != null && !(last.muddy.equals(muddyCells(ground)) && last.bare.equals(bareCells(ground)));
    }

    /** The ground a quad lies on. The upright ones of a step lie against the higher ground behind them. */
    private Cell cell(MeshQuad quad) {
        boolean isUpright = Math.abs(quad.normalY()) < Math.hypot(quad.normalX(), quad.normalZ());
        int behindX = isUpright ? (int) Math.round(quad.normalX()) : 0;
        int behindZ = isUpright ? (int) Math.round(quad.normalZ()) : 0;
        double top = DoubleStream.of(quad.a().y(), quad.b().y(), quad.c().y(), quad.d().y()).max().orElseThrow();

        // a rut lies a little above its ground
        return new Cell(quad.cellX() - behindX, (int) Math.floor((originY + top) * 2), quad.cellZ() - behindZ);
    }

    private Set<Cell> muddyCells(Ground ground) {
        Set<Cell> muddy = new HashSet<>();

        for (Cell cell : cells) {
            if (ground.isMud(cell.x, cell.halfY, cell.z)) {
                muddy.add(cell);
            }
        }

        return muddy;
    }

    /** Where the extra ruts are left out. */
    private Set<Cell> bareCells(Ground ground) {
        Set<Cell> bare = new HashSet<>();

        for (Cell cell : extraCells) {
            if (ground.isMud(cell.x, cell.halfY, cell.z) || ground.isOpen(cell.x, cell.halfY, cell.z)) {
                bare.add(cell);
            }
        }

        return bare;
    }

    /** A block column and the height of its ground, in half blocks. */
    private record Cell(int x, int halfY, int z) {
    }

    private record Drawn(Set<Cell> muddy, Set<Cell> bare, List<MeshQuad> quads) {
    }
}
