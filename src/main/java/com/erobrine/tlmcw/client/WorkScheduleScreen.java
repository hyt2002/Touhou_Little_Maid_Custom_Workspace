package com.erobrine.tlmcw.client;

import com.erobrine.tlmcw.Config;
import com.erobrine.tlmcw.network.CompassEditPayload;
import com.erobrine.tlmcw.workspace.*;

import net.minecraft.client.gui.GuiGraphics;
import net.minecraft.network.chat.Component;
import net.neoforged.neoforge.network.PacketDistributor;

import java.util.ArrayList;
import java.util.Collections;
import java.util.List;
import java.util.UUID;

/** Edits both work tables, with separate controls for each rule's fields. */
final class WorkScheduleScreen extends PaperScreen {
    private static final int CARD_HEIGHT = 64, CARD_STEP = 72;
    final WorkspacePlan plan;
    private final List<WorkScheduleEntry> rotation = new ArrayList<>();
    private final List<WorkScheduleEntry> events = new ArrayList<>();
    List<WorkScheduleEntry> entries;
    private WorkspaceSchedules.Mode activeMode;
    private final int slot;
    private boolean cyclic, custom;
    private int scroll;
    private PaperButton add, loop;

    WorkScheduleScreen(int slot, WorkspacePlan plan) {
        super(tr("schedule_title"));
        this.slot = slot;
        this.plan = plan;
        custom = plan.schedule().custom();
        cyclic = plan.schedule().cyclic();
        if (custom) rotation.addAll(plan.schedule().entries());
        else seedDefaults();
        events.addAll(plan.schedules().events());
        activeMode = plan.schedules().mode();
        entries = activeMode == WorkspaceSchedules.Mode.EVENTS ? events : rotation;
    }

    private void seedDefaults() {
        rotation.clear();
        for (UUID area : plan.defaultWorkDestinations())
            rotation.add(new WorkScheduleEntry(area, new DelayCondition(Config.WORK_TICKS.get())));
    }

    boolean editingEvents() {
        return entries == events;
    }

    private void edit(List<WorkScheduleEntry> table) {
        entries = table;
        scroll = 0;
        rebuildWidgets();
    }

    private void edited() {
        if (!editingEvents()) custom = true;
    }

    private int viewportTop() {
        return top + 84;
    }

    private int viewportBottom() {
        return top + panelHeight - 56;
    }

    private int maxScroll() {
        return Math.max(0, entries.size() * CARD_STEP - (viewportBottom() - viewportTop()));
    }

    @Override
    protected void init() {
        super.init();
        scroll = Math.min(scroll, maxScroll());
        int tabWidth = (panelWidth - 32) / 2;
        button(left + 13, top + 33, tabWidth, "schedule_mode_rotation", () -> edit(rotation))
                        .active =
                editingEvents();
        button(left + 19 + tabWidth, top + 33, tabWidth, "schedule_mode_events", () -> edit(events))
                        .active =
                !editingEvents();
        WorkspaceSchedules.Mode editing =
                editingEvents() ? WorkspaceSchedules.Mode.EVENTS : WorkspaceSchedules.Mode.ROTATION;
        button(
                                left + panelWidth - 124,
                                top + 57,
                                111,
                                "schedule_enable_table",
                                () -> {
                                    activeMode = editing;
                                    rebuildWidgets();
                                })
                        .active =
                activeMode != editing;
        loop = null;
        if (!editingEvents()) {
            loop =
                    button(
                            left + 13,
                            top + panelHeight - 30,
                            73,
                            cyclic ? "loop_on" : "loop_off",
                            () -> {
                                cyclic = !cyclic;
                                custom = true;
                                loop.setMessage(tr(cyclic ? "loop_on" : "loop_off"));
                            });
            button(
                    left + 92,
                    top + panelHeight - 30,
                    80,
                    "schedule_default",
                    () -> {
                        custom = false;
                        cyclic = true;
                        scroll = 0;
                        seedDefaults();
                        rebuildWidgets();
                    });
        }
        add =
                button(
                        left + 13,
                        top + panelHeight - 53,
                        panelWidth - 26,
                        editingEvents() ? "schedule_add_event" : "schedule_add",
                        () -> {
                            var work = plan.nodes(AreaType.WORK);
                            UUID node =
                                    work.stream()
                                            .filter(
                                                    area ->
                                                            entries.stream()
                                                                    .noneMatch(
                                                                            entry ->
                                                                                    entry.destination()
                                                                                            .equals(
                                                                                                    area)))
                                            .findFirst()
                                            .orElse(work.getFirst());
                            entries.add(
                                    new WorkScheduleEntry(
                                            node,
                                            editingEvents()
                                                    ? new ClockTimeCondition(8 * 60)
                                                    : new DelayCondition(Config.WORK_TICKS.get())));
                            edited();
                            scroll = maxScroll();
                            updateButtons();
                        });
        iconButton(left + panelWidth - 62, top + panelHeight - 30, "×", "cancel", this::onClose);
        iconButton(
                left + panelWidth - 36,
                top + panelHeight - 30,
                "✔",
                "save",
                () -> {
                    WorkSchedule schedule =
                            custom && !rotation.isEmpty()
                                    ? new WorkSchedule(rotation, cyclic)
                                    : WorkSchedule.EMPTY;
                    PacketDistributor.sendToServer(
                            new CompassEditPayload(
                                    slot,
                                    plan,
                                    null,
                                    "",
                                    new WorkspaceSchedules(schedule, events, activeMode)));
                    onClose();
                });
        updateButtons();
    }

    private void updateButtons() {
        add.active =
                !plan.nodes(AreaType.WORK).isEmpty() && entries.size() < WorkSchedule.MAX_ENTRIES;
        if (loop != null) loop.active = !rotation.isEmpty();
    }

    void changeDestination(int index, UUID area) {
        entries.set(index, entries.get(index).withDestination(area));
        edited();
    }

    void changeCondition(int index, DepartureCondition condition) {
        entries.set(index, entries.get(index).withCondition(condition));
        edited();
    }

    @Override
    protected void renderContents(GuiGraphics g, int mx, int my, float partialTick) {
        g.drawString(
                font,
                tr(
                        activeMode == WorkspaceSchedules.Mode.EVENTS
                                ? "schedule_active_events"
                                : "schedule_active_rotation"),
                left + 13,
                top + 63,
                MUTED,
                false);
        int x = left + 15, cardWidth = panelWidth - 45;
        Component hover = null;
        g.enableScissor(left + 10, viewportTop(), left + panelWidth - 9, viewportBottom());
        if (entries.isEmpty()) {
            var lines =
                    font.split(
                            tr(editingEvents() ? "schedule_events_empty" : "schedule_empty"),
                            panelWidth - 40);
            for (int i = 0; i < lines.size(); i++)
                g.drawString(
                        font, lines.get(i), left + 20, viewportTop() + 15 + 11 * i, MUTED, false);
        }
        for (int i = 0; i < entries.size(); i++) {
            int y = viewportTop() + i * CARD_STEP - scroll;
            if (y + CARD_HEIGHT < viewportTop() || y > viewportBottom()) continue;
            WorkScheduleEntry entry = entries.get(i);
            frame(g, x, y, cardWidth, CARD_HEIGHT, 0xFFD0BA8E);
            if (!editingEvents()) g.fill(x + 3, y + 3, x + cardWidth - 3, y + 25, 0xFFF1E1BD);
            g.fill(x + 8, y + 5, x + 10, y + CARD_HEIGHT + 9, 0xFFAB8A50);
            g.drawString(font, Integer.toString(i + 1), x + 14, y + 9, MUTED, false);
            g.drawString(font, "×", x + cardWidth - 14, y + 7, INK, false);
            g.drawString(font, "+", x + cardWidth - 14, y + 48, INK, false);
            boolean visibleHover = my >= viewportTop() && my < viewportBottom();
            if (editingEvents()) {
                renderTrigger(
                        g,
                        entry.condition(),
                        x,
                        y + 5,
                        cardWidth,
                        visibleHover && inside(mx, my, x + 30, y + 5, cardWidth - 55, 22));
                frame(
                        g,
                        x + 30,
                        y + 33,
                        cardWidth - 55,
                        22,
                        visibleHover && inside(mx, my, x + 30, y + 33, cardWidth - 55, 22)
                                ? 0xFFF4EACF
                                : 0xFFE0CFAC);
                drawField(
                        g,
                        tr("event_action_summary", workAction(entry)),
                        x + 38,
                        y + 40,
                        cardWidth - 71);
            } else {
                drawField(
                        g,
                        AreaLabels.name(plan, entry.destination()),
                        x + 34,
                        y + 9,
                        cardWidth - 74);
                renderTrigger(
                        g,
                        entry.condition(),
                        x,
                        y + 31,
                        cardWidth,
                        visibleHover && inside(mx, my, x + 30, y + 31, cardWidth - 55, 22));
            }
            g.drawString(font, "↓", x + 13, y + 38, 0xFF866633, false);
            if (i > 0) g.drawString(font, "▲", x + cardWidth + 5, y + 16, INK, false);
            if (i + 1 < entries.size())
                g.drawString(font, "▼", x + cardWidth + 5, y + 34, INK, false);
            if (inside(mx, my, x, y, cardWidth + 20, CARD_HEIGHT)
                    && my >= viewportTop()
                    && my < viewportBottom()) {
                if (mx >= x + cardWidth) hover = tr("schedule_reorder");
                else if (mx >= x + cardWidth - 20)
                    hover = tr(my < y + 25 ? "schedule_remove" : "schedule_duplicate");
                else if (editingEvents())
                    hover =
                            my < y + 29
                                    ? tr("event_edit_hint")
                                    : tr("event_action_edit_hint", workAction(entry));
                else
                    hover =
                            my >= y + 27
                                    ? tr("condition_edit_hint")
                                    : AreaLabels.full(plan, entry.destination());
            }
        }
        g.disableScissor();
        if (maxScroll() > 0) {
            int track = viewportBottom() - viewportTop();
            int thumb = Math.max(12, track * track / (entries.size() * CARD_STEP));
            int y = viewportTop() + (track - thumb) * scroll / maxScroll();
            g.fill(
                    left + panelWidth - 10,
                    viewportTop(),
                    left + panelWidth - 8,
                    viewportBottom(),
                    0xFFB8A378);
            g.fill(left + panelWidth - 11, y, left + panelWidth - 7, y + thumb, 0xFF765F3A);
        }
        if (hover != null) g.renderTooltip(font, hover, mx, my);
    }

    private Component workAction(WorkScheduleEntry entry) {
        return tr("event_action_work_target", AreaLabels.name(plan, entry.destination()));
    }

    private void renderTrigger(
            GuiGraphics g,
            DepartureCondition condition,
            int x,
            int y,
            int cardWidth,
            boolean hovered) {
        frame(g, x + 30, y, cardWidth - 55, 22, hovered ? 0xFFF4EACF : 0xFFE0CFAC);
        Component summary =
                switch (condition) {
                    case DelayCondition delay -> tr("delay_summary", delay.ticks());
                    case ClockTimeCondition clock ->
                            tr(
                                    editingEvents() ? "event_clock_summary" : "clock_summary",
                                    clock.displayTime());
                    case WirelessRedstoneCondition wireless ->
                            tr(
                                    editingEvents()
                                            ? (wireless.powered()
                                                    ? "event_wireless_summary_on"
                                                    : "event_wireless_summary_off")
                                            : (wireless.powered()
                                                    ? "wireless_summary_on"
                                                    : "wireless_summary_off"));
                };
        if (editingEvents()) summary = tr("event_trigger_summary", summary);
        if (condition instanceof WirelessRedstoneCondition wireless) {
            drawField(g, summary, x + 38, y + 7, cardWidth - 105);
            g.renderItem(wireless.first().stack(), x + cardWidth - 63, y + 3);
            g.renderItem(wireless.second().stack(), x + cardWidth - 45, y + 3);
        } else {
            drawField(g, summary, x + 38, y + 7, cardWidth - 71);
        }
    }

    private void drawField(GuiGraphics g, Component text, int x, int y, int width) {
        g.drawString(font, font.plainSubstrByWidth(text.getString(), width), x, y, INK, false);
    }

    @Override
    public boolean mouseClicked(double mx, double my, int button) {
        if (my >= viewportTop() && my < viewportBottom()) {
            int index = (int) (my - viewportTop() + scroll) / CARD_STEP;
            if (index >= 0 && index < entries.size()) {
                int x = left + 15,
                        w = panelWidth - 45,
                        y = viewportTop() + index * CARD_STEP - scroll;
                if (inside(mx, my, x, y, w + 20, CARD_HEIGHT) && button == 0) {
                    if (mx >= x + w) {
                        int other = my < y + 30 ? index - 1 : index + 1;
                        if (other >= 0 && other < entries.size()) {
                            Collections.swap(entries, index, other);
                            edited();
                        }
                    } else if (mx >= x + w - 20 && my < y + 25) {
                        entries.remove(index);
                        edited();
                        scroll = Math.min(scroll, maxScroll());
                    } else if (mx >= x + w - 20) {
                        if (entries.size() < WorkSchedule.MAX_ENTRIES) {
                            entries.add(index + 1, entries.get(index).duplicate());
                            edited();
                        }
                    } else if (editingEvents() ? my < y + 29 : my >= y + 27)
                        minecraft.setScreen(
                                new DepartureConditionScreen(
                                        this, index, entries.get(index).condition()));
                    else
                        minecraft.setScreen(
                                new ScheduleDestinationScreen(
                                        this, index, entries.get(index).destination()));
                    updateButtons();
                    return true;
                }
            }
        }
        return super.mouseClicked(mx, my, button);
    }

    @Override
    public boolean mouseScrolled(double mx, double my, double horizontal, double vertical) {
        if (inside(
                mx,
                my,
                left + 10,
                viewportTop(),
                panelWidth - 20,
                viewportBottom() - viewportTop())) {
            scroll = Math.max(0, Math.min(maxScroll(), scroll - (int) (vertical * 24)));
            return true;
        }
        return super.mouseScrolled(mx, my, horizontal, vertical);
    }
}
