package net.forshen.createtrucksandstuff.part;

import java.util.function.Function;

/** The light and the Industrial version of one thing, such as a block or a model. */
public record Looks<T>(T light, T industrial) {
    private static final String INDUSTRIAL_PREFIX = "industrial_";

    /** Makes both versions from the id of the light one: the Industrial id is the same with "industrial_" in front. */
    public static <T> Looks<T> of(String id, Function<String, T> maker) {
        return new Looks<>(maker.apply(id), maker.apply(INDUSTRIAL_PREFIX + id));
    }

    public T pick(boolean pickIndustrial) {
        return pickIndustrial ? industrial : light;
    }
}
