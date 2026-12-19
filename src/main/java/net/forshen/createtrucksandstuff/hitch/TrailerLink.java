package net.forshen.createtrucksandstuff.hitch;

import com.simibubi.create.content.trains.entity.Carriage;

/**
 * A trailer resting with its Truck Kingpin on the Truck Saddle of {@code tractor}, its neighbouring carriage.
 * {@code kingpinAhead}: the kingpin is ahead of the trailer's axle (the tractor is the carriage in front).
 * {@code saddleAhead}: blocks the saddle is ahead of the tractor's leading bogey (negative is behind).
 */
public record TrailerLink(Carriage tractor, boolean kingpinAhead, double saddleAhead) {
}
