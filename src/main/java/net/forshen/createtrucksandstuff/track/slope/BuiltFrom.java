package net.forshen.createtrucksandstuff.track.slope;

import org.jetbrains.annotations.Nullable;

/**
 * A cached value with the objects it was built from. It is stale as soon as any of them is replaced by another object,
 * even an equal one: Create changes a curve by putting new vectors into it, never by changing a vector.
 */
public final class BuiltFrom<V> {
    public final @Nullable V value;
    private final Object[] sources;

    public BuiltFrom(@Nullable V value, Object... sources) {
        this.value = value;
        this.sources = sources;
    }

    public boolean isBuiltFrom(Object... currentSources) {
        if (currentSources.length != sources.length) {
            return false;
        }

        for (int index = 0; index < sources.length; index++) {
            if (currentSources[index] != sources[index]) {
                return false;
            }
        }

        return true;
    }
}
