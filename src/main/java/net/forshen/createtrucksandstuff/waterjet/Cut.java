package net.forshen.createtrucksandstuff.waterjet;

/** One step of the Waterjet: a part it leaves and how many of it, and the water and time it takes. */
public record Cut<T, R>(T part, int count, int water, int duration, R recipe) {
}
