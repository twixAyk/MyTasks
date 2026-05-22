package com.example.sm.model;

import java.util.UUID;
import java.util.ArrayList;
import java.util.List;

public class QuickCommand {

    private final String id;
    private final String title;
    private final String phrase;
    private final List<AutomationStep> steps;
    private final String triggerId;
    private final int scheduleHour;
    private final int scheduleMinute;
    private final List<Integer> scheduleDays;

    public QuickCommand(String title, String phrase) {
        this(UUID.randomUUID().toString(), title, phrase, defaultSteps(), CommandTrigger.MANUAL, -1, -1, null);
    }

    public QuickCommand(String title, String phrase, List<String> actionIds) {
        this(UUID.randomUUID().toString(), title, phrase, mapActionIds(actionIds), CommandTrigger.MANUAL, -1, -1, null);
    }

    public QuickCommand(String title, String phrase, List<String> actionIds, String triggerId) {
        this(UUID.randomUUID().toString(), title, phrase, mapActionIds(actionIds), triggerId, -1, -1, null);
    }

    public QuickCommand(String id, String title, String phrase, List<AutomationStep> steps, String triggerId, int scheduleHour, int scheduleMinute) {
        this(id, title, phrase, steps, triggerId, scheduleHour, scheduleMinute, null);
    }

    public QuickCommand(
            String id,
            String title,
            String phrase,
            List<AutomationStep> steps,
            String triggerId,
            int scheduleHour,
            int scheduleMinute,
            List<Integer> scheduleDays
    ) {
        this.id = id == null || id.trim().isEmpty() ? UUID.randomUUID().toString() : id;
        this.title = title;
        this.phrase = phrase;
        this.steps = steps == null || steps.isEmpty() ? defaultSteps() : new ArrayList<>(steps);
        this.triggerId = triggerId == null || triggerId.trim().isEmpty() ? CommandTrigger.MANUAL : triggerId;
        this.scheduleHour = scheduleHour;
        this.scheduleMinute = scheduleMinute;
        this.scheduleDays = scheduleDays == null ? new ArrayList<>() : new ArrayList<>(scheduleDays);
    }

    private static List<AutomationStep> defaultSteps() {
        return new ArrayList<>();
    }

    private static List<AutomationStep> mapActionIds(List<String> actionIds) {
        ArrayList<AutomationStep> mapped = new ArrayList<>();
        List<String> source = actionIds == null || actionIds.isEmpty() ? CommandAction.defaultActions() : actionIds;
        for (String actionId : source) {
            mapped.add(AutomationStep.action(actionId));
        }
        return mapped;
    }

    public String getId() {
        return id;
    }

    public String getTitle() {
        return title;
    }

    public String getPhrase() {
        return phrase;
    }

    public List<AutomationStep> getSteps() {
        return new ArrayList<>(steps);
    }

    public List<String> getActionIds() {
        ArrayList<String> actionIds = new ArrayList<>();
        for (AutomationStep step : steps) {
            if (AutomationStep.TYPE_ACTION.equals(step.getType()) && step.getActionId() != null) {
                actionIds.add(step.getActionId());
            }
        }
        return actionIds;
    }

    public String getTriggerId() {
        return triggerId;
    }

    public int getScheduleHour() {
        return scheduleHour;
    }

    public int getScheduleMinute() {
        return scheduleMinute;
    }

    public List<Integer> getScheduleDays() {
        return new ArrayList<>(scheduleDays);
    }

    public String getActionSummary() {
        ArrayList<String> labels = new ArrayList<>();
        for (AutomationStep step : steps) {
            labels.add(step.getTitle());
        }
        return String.join(" • ", labels);
    }
}
