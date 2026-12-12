package net.forshen.createtrucksandstuff.track.mesh;

import java.util.List;

/**
 * One convex quad of a model in model space: blocks, x across, y up, z along. The {@code along} of its corners is
 * unused (0).
 */
public record ModelQuad(List<MeshVertex> corners) {}
