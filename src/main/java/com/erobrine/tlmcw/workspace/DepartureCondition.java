package com.erobrine.tlmcw.workspace;

import com.mojang.datafixers.util.Either;
import com.mojang.serialization.Codec;

/** Conditions store configuration only; world-dependent evaluation belongs to the controller. */
public sealed interface DepartureCondition
        permits DelayCondition, WirelessRedstoneCondition, ClockTimeCondition {
    Codec<DepartureCondition> CODEC =
            Codec.either(
                            DelayCondition.CODEC,
                            Codec.either(WirelessRedstoneCondition.CODEC, ClockTimeCondition.CODEC))
                    .xmap(
                            value ->
                                    value.map(
                                            delay -> delay,
                                            other -> other.map(wireless -> wireless, time -> time)),
                            value ->
                                    value instanceof DelayCondition delay
                                            ? Either.left(delay)
                                            : Either.right(
                                                    value
                                                                    instanceof
                                                                    WirelessRedstoneCondition
                                                                            wireless
                                                            ? Either.left(wireless)
                                                            : Either.right(
                                                                    (ClockTimeCondition) value)));
}
