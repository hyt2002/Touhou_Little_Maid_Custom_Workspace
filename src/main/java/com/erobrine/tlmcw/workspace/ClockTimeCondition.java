package com.erobrine.tlmcw.workspace;

import com.mojang.serialization.Codec;
import com.mojang.serialization.DataResult;
import com.mojang.serialization.codecs.RecordCodecBuilder;

import java.util.Locale;

/** A time on the same 24-hour clock used by TLM, with dawn (06:00) at tick zero. */
public record ClockTimeCondition(int minute) implements DepartureCondition {
    public static final int MINUTES_PER_DAY = 24 * 60;
    public static final int TICKS_PER_DAY = 24_000;
    private static final int DAWN_TICK = 6_000;

    public static final Codec<ClockTimeCondition> CODEC =
            RecordCodecBuilder.create(
                    i ->
                            i.group(
                                            Codec.STRING
                                                    .validate(
                                                            type ->
                                                                    type.equals("clock_time")
                                                                            ? DataResult.success(
                                                                                    type)
                                                                            : DataResult.error(
                                                                                    () ->
                                                                                            "Expected"
                                                                                                + " clock_time"
                                                                                                + " condition"))
                                                    .fieldOf("type")
                                                    .forGetter(c -> "clock_time"),
                                            Codec.intRange(0, MINUTES_PER_DAY - 1)
                                                    .fieldOf("minute")
                                                    .forGetter(ClockTimeCondition::minute))
                                    .apply(i, (type, minute) -> new ClockTimeCondition(minute)));

    public ClockTimeCondition {
        if (minute < 0 || minute >= MINUTES_PER_DAY) {
            throw new IllegalArgumentException("Invalid clock time");
        }
    }

    private int civilTick() {
        return Math.ceilDiv(minute * TICKS_PER_DAY, MINUTES_PER_DAY);
    }

    public long latestOccurrence(long dayTime) {
        int trigger = Math.floorMod(civilTick() - DAWN_TICK, TICKS_PER_DAY);
        int elapsed = Math.floorMod(Math.floorMod(dayTime, TICKS_PER_DAY) - trigger, TICKS_PER_DAY);
        return dayTime - elapsed;
    }

    public String displayTime() {
        return String.format(Locale.ROOT, "%02d:%02d", minute / 60, minute % 60);
    }
}
