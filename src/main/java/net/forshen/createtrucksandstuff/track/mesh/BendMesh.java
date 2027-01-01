package net.forshen.createtrucksandstuff.track.mesh;

import java.util.ArrayList;
import java.util.HashSet;
import java.util.List;
import java.util.Set;
import org.jetbrains.annotations.Nullable;

/**
 * The quads of a road bend, in dirt and in mud; each block column shows the one of the ground under it. Pure logic: no
 * Minecraft types.
 */
public final class BendMesh {
    private final List<MeshQuad> dirt;
    private final List<MeshQuad> mud;
    private final Set<Cell> cells = new HashSet<>();
    private volatile @Nullable Drawn drawn;

    /** Whether the block at a place in the world is mud. */
    @FunctionalInterface
    public interface Ground {
        boolean isMud(int x, int y, int z);
    }

    public BendMesh(List<MeshQuad> dirt, List<MeshQuad> mud) {
        this.dirt = dirt;
        this.mud = mud;
        dirt.forEach(quad -> cells.add(Cell.of(quad)));
        mud.forEach(quad -> cells.add(Cell.of(quad)));
    }

    /** The quads to draw on this ground: the same list as last time when nothing changed. */
    public List<MeshQuad> on(Ground ground) {
        Set<Cell> muddy = muddyCells(ground);
        Drawn last = drawn;

        if (last != null && last.muddy.equals(muddy)) {
            return last.quads;
        }

        List<MeshQuad> quads = new ArrayList<>();

        dirt.stream().filter(quad -> !muddy.contains(Cell.of(quad))).forEach(quads::add);
        mud.stream().filter(quad -> muddy.contains(Cell.of(quad))).forEach(quads::add);

        Drawn now = new Drawn(muddy, List.copyOf(quads));

        drawn = now;

        return now.quads;
    }

    /** Whether the ground is different from what the quads were last drawn on. */
    public boolean isOutdated(Ground ground) {
        Drawn last = drawn;

        return last != null && !last.muddy.equals(muddyCells(ground));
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
