package net.forshen.createtrucksandstuff.track.mesh;

import java.util.List;

/** A convex piece of a road mesh inside one block column (cell), corners in the winding of the original polygon. */
public record CellPolygon(int cellX, int cellZ, List<MeshVertex> corners) {}
