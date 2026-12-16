package com.erobrine.tlmcw.workspace;

import com.mojang.serialization.Codec;
import com.mojang.serialization.codecs.RecordCodecBuilder;

import java.util.List;
import java.util.Objects;
import java.util.UUID;
import java.util.function.Predicate;
import java.util.stream.Stream;

/** Both editors' data and the table selected for execution. */
public record WorkspaceSchedules(WorkSchedule rotation, List<WorkScheduleEntry> events, Mode mode) {
    public enum Mode {
        ROTATION,
        EVENTS;

        private static final Codec<Mode> CODEC =
                Codec.STRING.xmap(
                        name ->
                                switch (name) {
                                    case "rotation" -> ROTATION;
                                    case "events" -> EVENTS;
                                    default ->
                                            throw new IllegalArgumentException(
                                                    "Invalid schedule mode: " + name);
                                },
                        mode -> mode == EVENTS ? "events" : "rotation");
    }

    public static final WorkspaceSchedules EMPTY = new WorkspaceSchedules(WorkSchedule.EMPTY);
    public static final Codec<WorkspaceSchedules> CODEC =
            RecordCodecBuilder.create(
                    i ->
                            i.group(
                                            WorkSchedule.CODEC
                                                    .optionalFieldOf("rotation", WorkSchedule.EMPTY)
                                                    .forGetter(WorkspaceSchedules::rotation),
                                            WorkScheduleEntry.CODEC
                                                    .listOf(0, WorkSchedule.MAX_ENTRIES)
                                                    .optionalFieldOf("events", List.of())
                                                    .forGetter(WorkspaceSchedules::events),
                                            Mode.CODEC
                                                    .optionalFieldOf("active", Mode.ROTATION)
                                                    .forGetter(WorkspaceSchedules::mode))
                                    .apply(i, WorkspaceSchedules::new));

    public WorkspaceSchedules {
        Objects.requireNonNull(rotation);
        Objects.requireNonNull(mode);
        events = List.copyOf(events);
        if (events.size() > WorkSchedule.MAX_ENTRIES
                || events.stream().map(WorkScheduleEntry::id).distinct().count() != events.size()
                || events.stream().anyMatch(entry -> entry.condition() instanceof DelayCondition)) {
            throw new IllegalArgumentException("Invalid event schedule");
        }
    }

    public WorkspaceSchedules(WorkSchedule rotation) {
        this(rotation, List.of(), Mode.ROTATION);
    }

    public boolean eventDriven() {
        return mode == Mode.EVENTS;
    }

    public boolean destinationsMatch(Predicate<UUID> predicate) {
        return Stream.concat(rotation.entries().stream(), events.stream())
                .allMatch(entry -> predicate.test(entry.destination()));
    }

    public WorkspaceSchedules retainDestinations(Predicate<UUID> predicate) {
        return new WorkspaceSchedules(
                new WorkSchedule(retain(rotation.entries(), predicate), rotation.cyclic()),
                retain(events, predicate),
                mode);
    }

    private static List<WorkScheduleEntry> retain(
            List<WorkScheduleEntry> entries, Predicate<UUID> predicate) {
        return entries.stream().filter(e -> predicate.test(e.destination())).toList();
    }
}
