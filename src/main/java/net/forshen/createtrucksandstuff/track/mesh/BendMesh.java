package net.forshen.createtrucksandstuff.track.mesh;

import java.util.HashSet;
import java.util.List;
import java.util.Set;
import org.jetbrains.annotations.Nullable;

/**
 * The quads of a road bend. The ones that lie on mud are left out: the mud has a groove there. Pure logic: no Minecraft
 * types.
 */
public final class BendMesh {
    /** A quad higher above its block than this lies on something else than the ground. */
    private static final double ON_GROUND = 0.25;

    private final List<MeshQuad> quads;
    private final Set<Cell> cells = new HashSet<>();
    private volatile @Nullable Drawn drawn;

    /** Whether the block at a place in the world is mud. */
    @FunctionalInterface
    public interface Ground {
        boolean isMud(int x, int y, int z);
    }

    public BendMesh(List<MeshQuad> quads) {
        this.quads = quads;
        quads.stream().filter(BendMesh::isOnGround).forEach(quad -> cells.add(Cell.of(quad)));
    }

    /** The quads to draw on this ground: the same list as last time when nothing changed. */
    public List<MeshQuad> on(Ground ground) {
        Set<Cell> muddy = muddyCells(ground);
        Drawn last = drawn;

        if (last != null && last.muddy.equals(muddy)) {
            return last.quads;
        }

        List<MeshQuad> shown = quads.stream()
            .filter(quad -> !isOnGround(quad) || !muddy.contains(Cell.of(quad)))
            .toList();
        Drawn now = new Drawn(muddy, shown);

        drawn = now;

        return now.quads;
    }

    /** Whether the ground is different from what the quads were last drawn on. */
    public boolean isOutdated(Ground ground) {
        Drawn last = drawn;

        return last != null && !last.muddy.equals(muddyCells(ground));
    }

    private static boolean isOnGround(MeshQuad quad) {
        return quad.normalY() > 0 && quad.a().y() - quad.cellY() < ON_GROUND;
    }

    private Set<Cell> muddyCells(Ground ground) {
        Set<Cell> muddy = new HashSet<>();

        for (Cell cell : cells) {
            if (ground.isMud(cell.x, cell.y - 1, cell.z)) {
                muddy.add(cell);
            }
        }

        return muddy;
    }

    /** The block the road lies in. */
    private record Cell(int x, int y, int z) {
        static Cell of(MeshQuad quad) {
            return new Cell(quad.cellX(), quad.cellY(), quad.cellZ());
        }
    }

    private record Drawn(Set<Cell> muddy, List<MeshQuad> quads) {
    }
}
