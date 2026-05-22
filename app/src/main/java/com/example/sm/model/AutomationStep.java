package com.example.sm.model;

import java.util.ArrayList;
import java.util.List;

public class AutomationStep {

    public static final String TYPE_ACTION = "action";
    public static final String TYPE_WAIT = "wait";
    public static final String TYPE_SET_VARIABLE = "set_variable";
    public static final String TYPE_TEMPLATE_TEXT = "template_text";
    public static final String TYPE_IF_BLOCK = "if_block";
    public static final String TYPE_REPEAT = "repeat";
    public static final String TYPE_OPEN_APP = "open_app";
    public static final String TYPE_SHARE_TO_APP = "share_to_app";
    public static final String TYPE_RUN_COMMAND = "run_command";

    public static final String VAR_TEXT = "text";
    public static final String VAR_NUMBER = "number";
    public static final String VAR_BOOLEAN = "boolean";
    public static final String VAR_DATE = "date";
    public static final String VAR_TIME = "time";

    public static final String OP_CONTAINS = "contains";
    public static final String OP_EQUALS = "equals";
    public static final String OP_NOT_EQUALS = "not_equals";
    public static final String OP_GREATER = "greater";
    public static final String OP_LESS = "less";
    public static final String OP_IS_TRUE = "is_true";
    public static final String OP_IS_FALSE = "is_false";

    public static final String LOGIC_AND = "and";
    public static final String LOGIC_OR = "or";

    private final String type;
    private final String actionId;
    private final String variableName;
    private final String variableType;
    private final String template;
    private final String comparisonOperator;
    private final String compareValue;
    private final String secondaryVariableName;
    private final String secondaryComparisonOperator;
    private final String secondaryCompareValue;
    private final String logicOperator;
    private final String targetPackage;
    private final String targetAppLabel;
    private final List<AutomationStep> thenSteps;
    private final List<AutomationStep> elseSteps;
    private final List<AutomationStep> repeatSteps;
    private final int repeatCount;
    private final long waitMillis;

    public AutomationStep(
            String type,
            String actionId,
            String variableName,
            String variableType,
            String template,
            String comparisonOperator,
            String compareValue,
            String secondaryVariableName,
            String secondaryComparisonOperator,
            String secondaryCompareValue,
            String logicOperator,
            String targetPackage,
            String targetAppLabel,
            List<AutomationStep> thenSteps,
            List<AutomationStep> elseSteps,
            List<AutomationStep> repeatSteps,
            int repeatCount,
            long waitMillis
    ) {
        this.type = type;
        this.actionId = actionId;
        this.variableName = variableName;
        this.variableType = variableType;
        this.template = template;
        this.comparisonOperator = comparisonOperator;
        this.compareValue = compareValue;
        this.secondaryVariableName = secondaryVariableName;
        this.secondaryComparisonOperator = secondaryComparisonOperator;
        this.secondaryCompareValue = secondaryCompareValue;
        this.logicOperator = logicOperator;
        this.targetPackage = targetPackage;
        this.targetAppLabel = targetAppLabel;
        this.thenSteps = copy(thenSteps);
        this.elseSteps = copy(elseSteps);
        this.repeatSteps = copy(repeatSteps);
        this.repeatCount = repeatCount;
        this.waitMillis = waitMillis;
    }

    public static AutomationStep action(String actionId) {
        return new AutomationStep(
                TYPE_ACTION,
                actionId,
                null,
                null,
                null,
                null,
                null,
                null,
                null,
                null,
                null,
                null,
                null,
                null,
                null,
                null,
                0,
                0L
        );
    }

    public static AutomationStep waitStep(long waitMillis) {
        return new AutomationStep(
                TYPE_WAIT,
                null,
                null,
                null,
                null,
                null,
                null,
                null,
                null,
                null,
                null,
                null,
                null,
                null,
                null,
                null,
                0,
                waitMillis
        );
    }

    public static AutomationStep setVariable(String variableName, String template) {
        return setVariable(variableName, VAR_TEXT, template);
    }

    public static AutomationStep setVariable(String variableName, String variableType, String template) {
        return new AutomationStep(
                TYPE_SET_VARIABLE,
                null,
                variableName,
                variableType,
                template,
                null,
                null,
                null,
                null,
                null,
                null,
                null,
                null,
                null,
                null,
                null,
                0,
                0L
        );
    }

    public static AutomationStep templateText(String template) {
        return new AutomationStep(
                TYPE_TEMPLATE_TEXT,
                null,
                null,
                null,
                template,
                null,
                null,
                null,
                null,
                null,
                null,
                null,
                null,
                null,
                null,
                null,
                0,
                0L
        );
    }

    public static AutomationStep ifBlock(
            String variableName,
            String comparisonOperator,
            String compareValue,
            List<AutomationStep> thenSteps,
            List<AutomationStep> elseSteps
    ) {
        return ifBlock(variableName, comparisonOperator, compareValue, null, null, null, null, thenSteps, elseSteps);
    }

    public static AutomationStep ifBlock(
            String variableName,
            String comparisonOperator,
            String compareValue,
            String logicOperator,
            String secondaryVariableName,
            String secondaryComparisonOperator,
            String secondaryCompareValue,
            List<AutomationStep> thenSteps,
            List<AutomationStep> elseSteps
    ) {
        return new AutomationStep(
                TYPE_IF_BLOCK,
                null,
                variableName,
                null,
                null,
                comparisonOperator,
                compareValue,
                secondaryVariableName,
                secondaryComparisonOperator,
                secondaryCompareValue,
                logicOperator,
                null,
                null,
                thenSteps,
                elseSteps,
                null,
                0,
                0L
        );
    }

    public static AutomationStep repeatBlock(int repeatCount, List<AutomationStep> repeatSteps) {
        return new AutomationStep(
                TYPE_REPEAT,
                null,
                null,
                null,
                null,
                null,
                null,
                null,
                null,
                null,
                null,
                null,
                null,
                null,
                null,
                repeatSteps,
                repeatCount,
                0L
        );
    }

    public static AutomationStep openApp(String targetPackage, String targetAppLabel) {
        return new AutomationStep(
                TYPE_OPEN_APP,
                null,
                null,
                null,
                null,
                null,
                null,
                null,
                null,
                null,
                null,
                targetPackage,
                targetAppLabel,
                null,
                null,
                null,
                0,
                0L
        );
    }

    public static AutomationStep shareToApp(String targetPackage, String targetAppLabel, String template) {
        return new AutomationStep(
                TYPE_SHARE_TO_APP,
                null,
                null,
                null,
                template,
                null,
                null,
                null,
                null,
                null,
                null,
                targetPackage,
                targetAppLabel,
                null,
                null,
                null,
                0,
                0L
        );
    }

    public static AutomationStep runCommand(String commandId, String commandTitle) {
        return new AutomationStep(
                TYPE_RUN_COMMAND,
                null,
                null,
                null,
                null,
                null,
                null,
                null,
                null,
                null,
                null,
                commandId,
                commandTitle,
                null,
                null,
                null,
                0,
                0L
        );
    }

    private static List<AutomationStep> copy(List<AutomationStep> source) {
        return source == null ? new ArrayList<>() : new ArrayList<>(source);
    }

    public String getType() {
        return type;
    }

    public String getActionId() {
        return actionId;
    }

    public String getVariableName() {
        return variableName;
    }

    public String getVariableType() {
        return variableType;
    }

    public String getTemplate() {
        return template;
    }

    public String getComparisonOperator() {
        return comparisonOperator;
    }

    public String getCompareValue() {
        return compareValue;
    }

    public String getSecondaryVariableName() {
        return secondaryVariableName;
    }

    public String getSecondaryComparisonOperator() {
        return secondaryComparisonOperator;
    }

    public String getSecondaryCompareValue() {
        return secondaryCompareValue;
    }

    public String getLogicOperator() {
        return logicOperator;
    }

    public String getTargetPackage() {
        return targetPackage;
    }

    public String getTargetAppLabel() {
        return targetAppLabel;
    }

    public List<AutomationStep> getThenSteps() {
        return copy(thenSteps);
    }

    public List<AutomationStep> getElseSteps() {
        return copy(elseSteps);
    }

    public List<AutomationStep> getRepeatSteps() {
        return copy(repeatSteps);
    }

    public int getRepeatCount() {
        return repeatCount;
    }

    public long getWaitMillis() {
        return waitMillis;
    }

    public boolean hasSecondaryCondition() {
        return secondaryVariableName != null && !secondaryVariableName.trim().isEmpty()
                && secondaryComparisonOperator != null && !secondaryComparisonOperator.trim().isEmpty();
    }

    public String getTitle() {
        switch (type) {
            case TYPE_ACTION:
                return CommandAction.labelFor(actionId);
            case TYPE_WAIT:
                return "Wait";
            case TYPE_SET_VARIABLE:
                return "Переменная";
            case TYPE_TEMPLATE_TEXT:
                return "Шаблон текста";
            case TYPE_IF_BLOCK:
                return hasSecondaryCondition() ? "If / Else • AND/OR" : "If / Else";
            case TYPE_REPEAT:
                return "Repeat";
            case TYPE_OPEN_APP:
                return "Открыть приложение";
            case TYPE_SHARE_TO_APP:
                return "Передать в приложение";
            case TYPE_RUN_COMMAND:
                return "Запустить сценарий";
            default:
                return type == null ? "" : type;
        }
    }

    public String getDescription() {
        switch (type) {
            case TYPE_ACTION:
                return CommandAction.descriptionFor(actionId);
            case TYPE_WAIT:
                return "Пауза " + Math.max(0L, waitMillis / 1000L) + " сек.";
            case TYPE_SET_VARIABLE:
                return "Сохранить " + safe(variableName) + " (" + safe(variableType) + ") = " + safe(template);
            case TYPE_TEMPLATE_TEXT:
                return "Текст: " + safe(template);
            case TYPE_IF_BLOCK:
                return buildIfDescription();
            case TYPE_REPEAT:
                return "Повторить " + repeatCount + " раз: " + summarizeSteps(repeatSteps);
            case TYPE_OPEN_APP:
                return "Запуск приложения: " + safe(targetAppLabel == null ? targetPackage : targetAppLabel);
            case TYPE_SHARE_TO_APP:
                return "Передать текст в " + safe(targetAppLabel == null ? targetPackage : targetAppLabel)
                        + (template == null ? "" : ": " + template);
            case TYPE_RUN_COMMAND:
                return "Запустить другой сценарий: " + safe(targetAppLabel == null ? targetPackage : targetAppLabel);
            default:
                return "";
        }
    }

    public String getThenSummary() {
        return summarizeSteps(thenSteps);
    }

    public String getElseSummary() {
        return summarizeSteps(elseSteps);
    }

    public String getRepeatSummary() {
        return summarizeSteps(repeatSteps);
    }

    private String buildIfDescription() {
        StringBuilder builder = new StringBuilder();
        builder.append("Если {").append(safe(variableName)).append("} ").append(readableOperator(comparisonOperator));
        if (!OP_IS_TRUE.equals(comparisonOperator) && !OP_IS_FALSE.equals(comparisonOperator)) {
            builder.append(" \"").append(safe(compareValue)).append("\"");
        }
        if (hasSecondaryCondition()) {
            builder.append(" ").append(LOGIC_OR.equals(logicOperator) ? "OR" : "AND")
                    .append(" {").append(safe(secondaryVariableName)).append("} ")
                    .append(readableOperator(secondaryComparisonOperator));
            if (!OP_IS_TRUE.equals(secondaryComparisonOperator) && !OP_IS_FALSE.equals(secondaryComparisonOperator)) {
                builder.append(" \"").append(safe(secondaryCompareValue)).append("\"");
            }
        }
        builder.append(", то ").append(summarizeSteps(thenSteps)).append(", иначе ").append(summarizeSteps(elseSteps));
        return builder.toString();
    }

    private String summarizeSteps(List<AutomationStep> branchSteps) {
        if (branchSteps == null || branchSteps.isEmpty()) {
            return "ничего";
        }
        if (branchSteps.size() == 1) {
            return branchSteps.get(0).getTitle();
        }
        return branchSteps.get(0).getTitle() + " и еще " + (branchSteps.size() - 1);
    }

    private String readableOperator(String operator) {
        if (OP_EQUALS.equals(operator)) {
            return "=";
        }
        if (OP_NOT_EQUALS.equals(operator)) {
            return "!=";
        }
        if (OP_GREATER.equals(operator)) {
            return ">";
        }
        if (OP_LESS.equals(operator)) {
            return "<";
        }
        if (OP_IS_TRUE.equals(operator)) {
            return "is true";
        }
        if (OP_IS_FALSE.equals(operator)) {
            return "is false";
        }
        return "contains";
    }

    private String safe(String value) {
        return value == null ? "" : value;
    }
}
