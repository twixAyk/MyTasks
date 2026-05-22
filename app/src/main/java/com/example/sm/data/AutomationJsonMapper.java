package com.example.sm.data;

import com.example.sm.model.AutomationStep;
import com.example.sm.model.CommandAction;
import com.example.sm.model.CommandTrigger;
import com.example.sm.model.QuickCommand;

import org.json.JSONArray;
import org.json.JSONException;
import org.json.JSONObject;

import java.util.ArrayList;
import java.util.List;
import java.util.UUID;

public final class AutomationJsonMapper {

    private AutomationJsonMapper() {
    }

    public static QuickCommand fromJsonObject(JSONObject object) {
        ArrayList<AutomationStep> steps = jsonToSteps(object.optJSONArray("steps"));
        if (steps.isEmpty()) {
            JSONArray actionsArray = object.optJSONArray("actions");
            if (actionsArray != null) {
                for (int i = 0; i < actionsArray.length(); i++) {
                    steps.add(AutomationStep.action(actionsArray.optString(i)));
                }
            }
        }
        if (steps.isEmpty()) {
            for (String actionId : CommandAction.defaultActions()) {
                steps.add(AutomationStep.action(actionId));
            }
        }

        ArrayList<Integer> scheduleDays = new ArrayList<>();
        JSONArray daysArray = object.optJSONArray("scheduleDays");
        if (daysArray != null) {
            for (int i = 0; i < daysArray.length(); i++) {
                scheduleDays.add(daysArray.optInt(i));
            }
        }

        return new QuickCommand(
                object.optString("id", UUID.randomUUID().toString()),
                object.optString("title"),
                object.optString("phrase"),
                steps,
                object.optString("trigger", CommandTrigger.MANUAL),
                object.optInt("scheduleHour", -1),
                object.optInt("scheduleMinute", -1),
                scheduleDays
        );
    }

    public static JSONObject toJsonObject(QuickCommand command) throws JSONException {
        JSONObject object = new JSONObject();
        object.put("id", command.getId());
        object.put("title", command.getTitle());
        object.put("phrase", command.getPhrase());
        object.put("trigger", command.getTriggerId());
        object.put("scheduleHour", command.getScheduleHour());
        object.put("scheduleMinute", command.getScheduleMinute());

        JSONArray daysArray = new JSONArray();
        for (Integer day : command.getScheduleDays()) {
            daysArray.put(day);
        }
        object.put("scheduleDays", daysArray);
        object.put("steps", stepsToJson(command.getSteps()));
        return object;
    }

    public static String toJsonString(QuickCommand command) throws JSONException {
        return toJsonObject(command).toString();
    }

    public static QuickCommand fromJsonString(String json) throws JSONException {
        return fromJsonObject(new JSONObject(json));
    }

    public static JSONArray toJsonArray(List<QuickCommand> commands) throws JSONException {
        JSONArray array = new JSONArray();
        for (QuickCommand command : commands) {
            array.put(toJsonObject(command));
        }
        return array;
    }

    private static JSONArray stepsToJson(List<AutomationStep> steps) throws JSONException {
        JSONArray array = new JSONArray();
        if (steps == null) {
            return array;
        }
        for (AutomationStep step : steps) {
            JSONObject stepObject = new JSONObject();
            stepObject.put("type", step.getType());
            stepObject.put("actionId", step.getActionId());
            stepObject.put("variableName", step.getVariableName());
            stepObject.put("variableType", step.getVariableType());
            stepObject.put("template", step.getTemplate());
            stepObject.put("comparisonOperator", step.getComparisonOperator());
            stepObject.put("compareValue", step.getCompareValue());
            stepObject.put("secondaryVariableName", step.getSecondaryVariableName());
            stepObject.put("secondaryComparisonOperator", step.getSecondaryComparisonOperator());
            stepObject.put("secondaryCompareValue", step.getSecondaryCompareValue());
            stepObject.put("logicOperator", step.getLogicOperator());
            stepObject.put("targetPackage", step.getTargetPackage());
            stepObject.put("targetAppLabel", step.getTargetAppLabel());
            stepObject.put("thenSteps", stepsToJson(step.getThenSteps()));
            stepObject.put("elseSteps", stepsToJson(step.getElseSteps()));
            stepObject.put("repeatSteps", stepsToJson(step.getRepeatSteps()));
            stepObject.put("repeatCount", step.getRepeatCount());
            stepObject.put("waitMillis", step.getWaitMillis());
            array.put(stepObject);
        }
        return array;
    }

    private static ArrayList<AutomationStep> jsonToSteps(JSONArray array) {
        ArrayList<AutomationStep> steps = new ArrayList<>();
        if (array == null) {
            return steps;
        }
        for (int i = 0; i < array.length(); i++) {
            JSONObject stepObject = array.optJSONObject(i);
            if (stepObject == null) {
                continue;
            }
            steps.add(new AutomationStep(
                    stepObject.optString("type"),
                    stepObject.optString("actionId", null),
                    stepObject.optString("variableName", null),
                    stepObject.optString("variableType", null),
                    stepObject.optString("template", null),
                    stepObject.optString("comparisonOperator", null),
                    stepObject.optString("compareValue", null),
                    stepObject.optString("secondaryVariableName", null),
                    stepObject.optString("secondaryComparisonOperator", null),
                    stepObject.optString("secondaryCompareValue", null),
                    stepObject.optString("logicOperator", null),
                    stepObject.optString("targetPackage", null),
                    stepObject.optString("targetAppLabel", null),
                    jsonToSteps(stepObject.optJSONArray("thenSteps")),
                    jsonToSteps(stepObject.optJSONArray("elseSteps")),
                    jsonToSteps(stepObject.optJSONArray("repeatSteps")),
                    stepObject.optInt("repeatCount", 0),
                    stepObject.optLong("waitMillis", 0L)
            ));
        }
        return steps;
    }
}
