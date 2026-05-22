package com.example.sm;

import android.app.AlertDialog;
import android.app.TimePickerDialog;
import android.content.Intent;
import android.content.pm.PackageManager;
import android.content.pm.ResolveInfo;
import android.os.Bundle;
import android.text.InputType;
import android.text.TextUtils;
import android.view.View;
import android.widget.CheckBox;
import android.widget.EditText;
import android.widget.LinearLayout;
import android.widget.Space;
import android.widget.TextView;
import android.widget.Toast;

import androidx.annotation.Nullable;
import androidx.appcompat.app.AppCompatActivity;
import androidx.recyclerview.widget.ItemTouchHelper;
import androidx.recyclerview.widget.LinearLayoutManager;
import androidx.recyclerview.widget.RecyclerView;

import com.example.sm.data.AutomationJsonMapper;
import com.example.sm.data.UserDataStore;
import com.example.sm.model.AutomationStep;
import com.example.sm.model.CommandAction;
import com.example.sm.model.CommandTrigger;
import com.example.sm.model.QuickCommand;
import com.example.sm.ui.AutomationStepAdapter;
import com.example.sm.ui.SwipeDragTouchHelperCallback;
import com.google.android.material.chip.Chip;
import com.google.android.material.textfield.TextInputEditText;

import org.json.JSONException;

import java.util.ArrayList;
import java.util.Arrays;
import java.util.Calendar;
import java.util.Collections;
import java.util.Comparator;
import java.util.List;

public class AutomationEditorActivity extends AppCompatActivity {

    public static final String EXTRA_COMMAND_JSON = "extra_command_json";
    public static final String EXTRA_RESULT_COMMAND_JSON = "extra_result_command_json";

    private TextInputEditText titleInput;
    private TextInputEditText phraseInput;
    private TextView scheduleTimeText;
    private RecyclerView stepsContainer;

    private String commandId;
    private String selectedTrigger = CommandTrigger.MANUAL;
    private int scheduleHour = -1;
    private int scheduleMinute = -1;
    private final ArrayList<Integer> scheduleDays = new ArrayList<>();
    private final ArrayList<AutomationStep> steps = new ArrayList<>();
    private AutomationStepAdapter stepAdapter;

    @Override
    protected void onCreate(@Nullable Bundle savedInstanceState) {
        super.onCreate(savedInstanceState);
        setContentView(R.layout.activity_automation_editor);

        titleInput = findViewById(R.id.editorTitleInput);
        phraseInput = findViewById(R.id.editorPhraseInput);
        scheduleTimeText = findViewById(R.id.scheduleTimeText);
        stepsContainer = findViewById(R.id.editorStepsContainer);

        bindTriggerChip(R.id.editorTriggerManual, CommandTrigger.MANUAL);
        bindTriggerChip(R.id.editorTriggerAppStart, CommandTrigger.APP_START);
        bindTriggerChip(R.id.editorTriggerCharging, CommandTrigger.CHARGING);
        bindTriggerChip(R.id.editorTriggerTime, CommandTrigger.TIME_ONCE);
        bindTriggerChip(R.id.editorTriggerDaily, CommandTrigger.DAILY_SCHEDULE);
        bindTriggerChip(R.id.editorTriggerWeekly, CommandTrigger.WEEKLY_SCHEDULE);

        bindWeekdayChip(R.id.daySundayChip, Calendar.SUNDAY);
        bindWeekdayChip(R.id.dayMondayChip, Calendar.MONDAY);
        bindWeekdayChip(R.id.dayTuesdayChip, Calendar.TUESDAY);
        bindWeekdayChip(R.id.dayWednesdayChip, Calendar.WEDNESDAY);
        bindWeekdayChip(R.id.dayThursdayChip, Calendar.THURSDAY);
        bindWeekdayChip(R.id.dayFridayChip, Calendar.FRIDAY);
        bindWeekdayChip(R.id.daySaturdayChip, Calendar.SATURDAY);

        setupStepList();

        findViewById(R.id.pickScheduleTimeButton).setOnClickListener(v -> showTimePicker());
        findViewById(R.id.addActionStepButton).setOnClickListener(v -> showActionPicker(this::addStep));
        findViewById(R.id.addOpenAppStepButton).setOnClickListener(v -> addOpenAppStep());
        findViewById(R.id.addRunCommandStepButton).setOnClickListener(v -> addRunCommandStep());
        findViewById(R.id.addShareAppStepButton).setOnClickListener(v -> addShareAppStep());
        findViewById(R.id.addIfStepButton).setOnClickListener(v -> addIfStep());
        findViewById(R.id.addRepeatStepButton).setOnClickListener(v -> addRepeatStep());
        findViewById(R.id.addWaitStepButton).setOnClickListener(v -> addWaitStep());
        findViewById(R.id.addVariableStepButton).setOnClickListener(v -> addVariableStep());
        findViewById(R.id.addTemplateStepButton).setOnClickListener(v -> addTemplateStep());
        findViewById(R.id.saveAutomationButton).setOnClickListener(v -> saveAutomation());

        loadCommandFromIntent();
        refreshTriggerUi();
        renderStepList();
    }

    private void setupStepList() {
        stepAdapter = new AutomationStepAdapter(new AutomationStepAdapter.Listener() {
            @Override
            public void onEdit(int position) {
                editStep(position);
            }

            @Override
            public void onRemove(int position) {
                if (position >= 0 && position < steps.size()) {
                    steps.remove(position);
                    renderStepList();
                }
            }

            @Override
            public void onMove(int fromPosition, int toPosition) {
            }
        });
        stepsContainer.setLayoutManager(new LinearLayoutManager(this));
        stepsContainer.setNestedScrollingEnabled(false);
        stepsContainer.setAdapter(stepAdapter);
        new ItemTouchHelper(new SwipeDragTouchHelperCallback(this, new SwipeDragTouchHelperCallback.Listener() {
            @Override
            public boolean onMove(int fromPosition, int toPosition) {
                if (fromPosition < 0 || toPosition < 0 || fromPosition >= steps.size() || toPosition >= steps.size()) {
                    return false;
                }
                AutomationStep step = steps.remove(fromPosition);
                steps.add(toPosition, step);
                stepAdapter.moveItem(fromPosition, toPosition);
                return true;
            }

            @Override
            public void onEdit(int position) {
                editStep(position);
            }

            @Override
            public void onDelete(int position) {
                if (position >= 0 && position < steps.size()) {
                    steps.remove(position);
                    renderStepList();
                }
            }

            @Override
            public void onDragFinished() {
                renderStepList();
            }
        })).attachToRecyclerView(stepsContainer);
    }

    private void loadCommandFromIntent() {
        String json = getIntent().getStringExtra(EXTRA_COMMAND_JSON);
        if (TextUtils.isEmpty(json)) {
            steps.addAll(defaultEditorSteps());
            return;
        }
        try {
            QuickCommand command = AutomationJsonMapper.fromJsonString(json);
            commandId = command.getId();
            titleInput.setText(command.getTitle());
            phraseInput.setText(command.getPhrase());
            selectedTrigger = command.getTriggerId();
            scheduleHour = command.getScheduleHour();
            scheduleMinute = command.getScheduleMinute();
            scheduleDays.clear();
            scheduleDays.addAll(command.getScheduleDays());
            steps.clear();
            steps.addAll(command.getSteps());
        } catch (JSONException ignored) {
            steps.clear();
            steps.addAll(defaultEditorSteps());
        }
    }

    private List<AutomationStep> defaultEditorSteps() {
        return Arrays.asList(
                AutomationStep.action(CommandAction.ANALYZE_NOTE),
                AutomationStep.ifBlock(
                        "phrase",
                        AutomationStep.OP_CONTAINS,
                        "поездка",
                        AutomationStep.LOGIC_OR,
                        "city",
                        AutomationStep.OP_CONTAINS,
                        "Казань",
                        singleStepList(AutomationStep.action(CommandAction.SHOW_TRAVEL)),
                        singleStepList(AutomationStep.action(CommandAction.SHOW_WEATHER))
                )
        );
    }

    private void bindTriggerChip(int chipId, String triggerId) {
        Chip chip = findViewById(chipId);
        if (chip != null) {
            chip.setOnClickListener(v -> {
                selectedTrigger = triggerId;
                refreshTriggerUi();
            });
        }
    }

    private void bindWeekdayChip(int chipId, int day) {
        Chip chip = findViewById(chipId);
        if (chip != null) {
            chip.setOnClickListener(v -> {
                if (scheduleDays.contains(day)) {
                    scheduleDays.remove((Integer) day);
                } else {
                    scheduleDays.add(day);
                }
                refreshTriggerUi();
            });
        }
    }

    private void refreshTriggerUi() {
        setChipChecked(R.id.editorTriggerManual, CommandTrigger.MANUAL.equals(selectedTrigger));
        setChipChecked(R.id.editorTriggerAppStart, CommandTrigger.APP_START.equals(selectedTrigger));
        setChipChecked(R.id.editorTriggerCharging, CommandTrigger.CHARGING.equals(selectedTrigger));
        setChipChecked(R.id.editorTriggerTime, CommandTrigger.TIME_ONCE.equals(selectedTrigger));
        setChipChecked(R.id.editorTriggerDaily, CommandTrigger.DAILY_SCHEDULE.equals(selectedTrigger));
        setChipChecked(R.id.editorTriggerWeekly, CommandTrigger.WEEKLY_SCHEDULE.equals(selectedTrigger));

        boolean showTime = CommandTrigger.TIME_ONCE.equals(selectedTrigger)
                || CommandTrigger.DAILY_SCHEDULE.equals(selectedTrigger)
                || CommandTrigger.WEEKLY_SCHEDULE.equals(selectedTrigger);
        boolean showWeekdays = CommandTrigger.WEEKLY_SCHEDULE.equals(selectedTrigger);

        findViewById(R.id.pickScheduleTimeButton).setVisibility(showTime ? android.view.View.VISIBLE : android.view.View.GONE);
        scheduleTimeText.setVisibility(showTime ? android.view.View.VISIBLE : android.view.View.GONE);
        findViewById(R.id.editorWeekdaysGroup).setVisibility(showWeekdays ? android.view.View.VISIBLE : android.view.View.GONE);

        if (showTime && scheduleHour >= 0 && scheduleMinute >= 0) {
            scheduleTimeText.setText(getString(R.string.schedule_time_template, scheduleHour, scheduleMinute));
        } else if (showTime) {
            scheduleTimeText.setText("");
        }

        setChipChecked(R.id.daySundayChip, scheduleDays.contains(Calendar.SUNDAY));
        setChipChecked(R.id.dayMondayChip, scheduleDays.contains(Calendar.MONDAY));
        setChipChecked(R.id.dayTuesdayChip, scheduleDays.contains(Calendar.TUESDAY));
        setChipChecked(R.id.dayWednesdayChip, scheduleDays.contains(Calendar.WEDNESDAY));
        setChipChecked(R.id.dayThursdayChip, scheduleDays.contains(Calendar.THURSDAY));
        setChipChecked(R.id.dayFridayChip, scheduleDays.contains(Calendar.FRIDAY));
        setChipChecked(R.id.daySaturdayChip, scheduleDays.contains(Calendar.SATURDAY));
    }

    private void setChipChecked(int chipId, boolean checked) {
        Chip chip = findViewById(chipId);
        if (chip != null) {
            chip.setChecked(checked);
        }
    }

    private void showTimePicker() {
        Calendar calendar = Calendar.getInstance();
        int initialHour = scheduleHour >= 0 ? scheduleHour : calendar.get(Calendar.HOUR_OF_DAY);
        int initialMinute = scheduleMinute >= 0 ? scheduleMinute : calendar.get(Calendar.MINUTE);
        new TimePickerDialog(this, (view, hourOfDay, minute) -> {
            scheduleHour = hourOfDay;
            scheduleMinute = minute;
            refreshTriggerUi();
        }, initialHour, initialMinute, true).show();
    }

    private void showActionPicker(StepConsumer consumer) {
        final String[] actionIds = new String[]{
                CommandAction.ANALYZE_NOTE,
                CommandAction.SHOW_WEATHER,
                CommandAction.SHOW_TRAVEL,
                CommandAction.PREPARE_REMINDER,
                CommandAction.OPEN_NEWS,
                CommandAction.SEARCH_TRANSPORT,
                CommandAction.SEARCH_ANSWER,
                CommandAction.OPEN_CAMERA,
                CommandAction.OPEN_CALENDAR,
                CommandAction.OPEN_MUSIC,
                CommandAction.START_TIMER,
                CommandAction.OPEN_WIFI_SETTINGS,
                CommandAction.OPEN_VPN_SETTINGS,
                CommandAction.OPEN_FILES
        };
        String[] labels = new String[actionIds.length];
        for (int i = 0; i < actionIds.length; i++) {
            labels[i] = CommandAction.labelFor(actionIds[i]);
        }
        new AlertDialog.Builder(this)
                .setTitle(R.string.add_action_step)
                .setItems(labels, (dialog, which) -> consumer.accept(AutomationStep.action(actionIds[which])))
                .show();
    }

    private void addStep(AutomationStep step) {
        steps.add(step);
        renderStepList();
    }

    private void addWaitStep() {
        addStep(AutomationStep.waitStep(5000L));
    }

    private void addVariableStep() {
        addStep(AutomationStep.setVariable("current_date_copy", AutomationStep.VAR_DATE, "{current_date}"));
    }

    private void addTemplateStep() {
        addStep(AutomationStep.templateText("Сегодня {current_date}, время {current_time}, заметка: {phrase}"));
    }

    private void addIfStep() {
        addStep(AutomationStep.ifBlock(
                "phrase",
                AutomationStep.OP_CONTAINS,
                "дом",
                AutomationStep.LOGIC_OR,
                "current_time",
                AutomationStep.OP_GREATER,
                "20:00",
                singleStepList(AutomationStep.action(CommandAction.OPEN_WIFI_SETTINGS)),
                singleStepList(AutomationStep.action(CommandAction.OPEN_MUSIC))
        ));
    }

    private void addRepeatStep() {
        addStep(AutomationStep.repeatBlock(2, singleStepList(AutomationStep.action(CommandAction.OPEN_NEWS))));
    }

    private void addOpenAppStep() {
        pickTargetApp(false, appOption -> addStep(AutomationStep.openApp(appOption.packageName, appOption.label)));
    }

    private void addRunCommandStep() {
        pickTargetCommand(command -> addStep(AutomationStep.runCommand(command.getId(), command.getTitle())));
    }

    private void addShareAppStep() {
        pickTargetApp(true, appOption -> addStep(AutomationStep.shareToApp(appOption.packageName, appOption.label, "{phrase}")));
    }

    private void renderStepList() {
        stepAdapter.submitList(new ArrayList<>(steps));
    }

    private void editStep(int position) {
        if (position < 0 || position >= steps.size()) {
            return;
        }
        AutomationStep step = steps.get(position);
        switch (step.getType()) {
            case AutomationStep.TYPE_WAIT:
                editWaitStep(position, step);
                break;
            case AutomationStep.TYPE_SET_VARIABLE:
                editVariableStep(position, step);
                break;
            case AutomationStep.TYPE_TEMPLATE_TEXT:
                editTemplateStep(position, step);
                break;
            case AutomationStep.TYPE_IF_BLOCK:
                editIfStep(position, step);
                break;
            case AutomationStep.TYPE_REPEAT:
                editRepeatStep(position, step);
                break;
            case AutomationStep.TYPE_OPEN_APP:
                editOpenAppStep(position);
                break;
            case AutomationStep.TYPE_RUN_COMMAND:
                editRunCommandStep(position);
                break;
            case AutomationStep.TYPE_SHARE_TO_APP:
                editShareAppStep(position, step);
                break;
            case AutomationStep.TYPE_ACTION:
            default:
                showActionPicker(newStep -> {
                    steps.set(position, newStep);
                    renderStepList();
                });
                break;
        }
    }

    private void editWaitStep(int position, AutomationStep step) {
        EditText input = buildEditText(String.valueOf(step.getWaitMillis() / 1000L), InputType.TYPE_CLASS_NUMBER);
        new AlertDialog.Builder(this)
                .setTitle("Wait в секундах")
                .setView(input)
                .setPositiveButton(R.string.save_changes, (dialog, which) -> {
                    long seconds = parseLong(trimmed(input), 5L);
                    steps.set(position, AutomationStep.waitStep(seconds * 1000L));
                    renderStepList();
                })
                .setNegativeButton(R.string.cancel_action, null)
                .show();
    }

    private void editVariableStep(int position, AutomationStep step) {
        LinearLayout container = dialogContainer();
        EditText nameInput = buildEditText(step.getVariableName(), InputType.TYPE_CLASS_TEXT);
        EditText typeInput = buildEditText(step.getVariableType(), InputType.TYPE_CLASS_TEXT);
        EditText valueInput = buildEditText(step.getTemplate(), InputType.TYPE_CLASS_TEXT | InputType.TYPE_TEXT_FLAG_CAP_SENTENCES);
        nameInput.setHint("Имя переменной");
        typeInput.setHint("text / number / boolean / date / time");
        valueInput.setHint("Шаблон значения");
        container.addView(nameInput);
        container.addView(typeInput);
        container.addView(valueInput);
        new AlertDialog.Builder(this)
                .setTitle("Переменная")
                .setView(container)
                .setPositiveButton(R.string.save_changes, (dialog, which) -> {
                    steps.set(position, AutomationStep.setVariable(
                            trimmed(nameInput),
                            normalizeVariableType(trimmed(typeInput)),
                            trimmed(valueInput)
                    ));
                    renderStepList();
                })
                .setNegativeButton(R.string.cancel_action, null)
                .show();
    }

    private void editTemplateStep(int position, AutomationStep step) {
        EditText input = buildEditText(step.getTemplate(), InputType.TYPE_CLASS_TEXT | InputType.TYPE_TEXT_FLAG_MULTI_LINE | InputType.TYPE_TEXT_FLAG_CAP_SENTENCES);
        input.setMinLines(3);
        new AlertDialog.Builder(this)
                .setTitle("Шаблон текста")
                .setView(input)
                .setPositiveButton(R.string.save_changes, (dialog, which) -> {
                    steps.set(position, AutomationStep.templateText(trimmed(input)));
                    renderStepList();
                })
                .setNegativeButton(R.string.cancel_action, null)
                .show();
    }

    private void editIfStep(int position, AutomationStep step) {
        LinearLayout container = dialogContainer();
        EditText variableInput = buildEditText(step.getVariableName(), InputType.TYPE_CLASS_TEXT);
        EditText compareInput = buildEditText(step.getCompareValue(), InputType.TYPE_CLASS_TEXT);
        EditText secondVariableInput = buildEditText(step.getSecondaryVariableName(), InputType.TYPE_CLASS_TEXT);
        EditText secondCompareInput = buildEditText(step.getSecondaryCompareValue(), InputType.TYPE_CLASS_TEXT);
        final String[] selectedOperator = {normalizeOperator(step.getComparisonOperator())};
        final String[] selectedLogic = {normalizeLogic(step.getLogicOperator())};
        final String[] selectedSecondOperator = {normalizeOperator(step.getSecondaryComparisonOperator())};

        variableInput.setHint("Что проверяем. Например: phrase, city, current_time");
        compareInput.setHint("С чем сравнить. Например: дом, Казань, 20:00");
        secondVariableInput.setHint("Дополнительная проверка. Например: city");
        secondCompareInput.setHint("С чем сравнить вторую проверку");
        TextView contextHint = new TextView(this);
        contextHint.setText(getString(R.string.command_context_hint));
        contextHint.setTextColor(getColor(R.color.textSecondary));
        contextHint.setTextSize(12f);

        TextView firstConditionLabel = sectionLabel("1. Если");
        TextView secondConditionLabel = sectionLabel("2. Дополнительное условие");
        TextView thenLabel = sectionLabel("3. Что сделать, если условие выполнилось");
        TextView elseLabel = sectionLabel("4. Что сделать, если условие не выполнилось");

        TextView operatorButton = pickerField(operatorLabel(selectedOperator[0]));
        TextView logicButton = pickerField(logicLabel(selectedLogic[0]));
        TextView secondOperatorButton = pickerField(operatorLabel(selectedSecondOperator[0]));
        TextView thenPreview = pickerField(branchPreview(firstStep(step.getThenSteps()), "Нажмите, чтобы выбрать действие"));
        TextView elsePreview = pickerField(branchPreview(firstStep(step.getElseSteps()), "Нажмите, чтобы выбрать действие"));
        CheckBox secondConditionCheck = new CheckBox(this);
        secondConditionCheck.setText("Добавить ещё одну проверку");
        secondConditionCheck.setChecked(step.hasSecondaryCondition());
        secondConditionCheck.setTextColor(getColor(R.color.textPrimary));

        LinearLayout secondConditionGroup = new LinearLayout(this);
        secondConditionGroup.setOrientation(LinearLayout.VERTICAL);
        secondConditionGroup.addView(secondConditionLabel);
        secondConditionGroup.addView(logicButton);
        secondConditionGroup.addView(secondVariableInput);
        secondConditionGroup.addView(secondOperatorButton);
        secondConditionGroup.addView(secondCompareInput);
        secondConditionGroup.setVisibility(step.hasSecondaryCondition() ? View.VISIBLE : View.GONE);

        final AutomationStep[] selectedThenStep = {firstStep(step.getThenSteps())};
        final AutomationStep[] selectedElseStep = {firstStep(step.getElseSteps())};

        operatorButton.setOnClickListener(v -> pickOperator(selectedOperator[0], operator -> {
            selectedOperator[0] = operator;
            operatorButton.setText(operatorLabel(operator));
            compareInput.setEnabled(needsCompareValue(operator));
            compareInput.setAlpha(needsCompareValue(operator) ? 1f : 0.5f);
        }));
        logicButton.setOnClickListener(v -> pickLogic(selectedLogic[0], logic -> {
            selectedLogic[0] = logic;
            logicButton.setText(logicLabel(logic));
        }));
        secondOperatorButton.setOnClickListener(v -> pickOperator(selectedSecondOperator[0], operator -> {
            selectedSecondOperator[0] = operator;
            secondOperatorButton.setText(operatorLabel(operator));
            secondCompareInput.setEnabled(needsCompareValue(operator));
            secondCompareInput.setAlpha(needsCompareValue(operator) ? 1f : 0.5f);
        }));
        thenPreview.setOnClickListener(v -> chooseBranchStep("если да", selectedThenStep[0], chosen -> {
            selectedThenStep[0] = chosen;
            thenPreview.setText(branchPreview(chosen, "Нажмите, чтобы выбрать действие"));
        }));
        elsePreview.setOnClickListener(v -> chooseBranchStep("если нет", selectedElseStep[0], chosen -> {
            selectedElseStep[0] = chosen;
            elsePreview.setText(branchPreview(chosen, "Нажмите, чтобы выбрать действие"));
        }));
        secondConditionCheck.setOnCheckedChangeListener((buttonView, isChecked) -> secondConditionGroup.setVisibility(isChecked ? View.VISIBLE : View.GONE));

        compareInput.setEnabled(needsCompareValue(selectedOperator[0]));
        compareInput.setAlpha(needsCompareValue(selectedOperator[0]) ? 1f : 0.5f);
        secondCompareInput.setEnabled(needsCompareValue(selectedSecondOperator[0]));
        secondCompareInput.setAlpha(needsCompareValue(selectedSecondOperator[0]) ? 1f : 0.5f);

        container.addView(contextHint);
        container.addView(space());
        container.addView(firstConditionLabel);
        container.addView(variableInput);
        container.addView(operatorButton);
        container.addView(compareInput);
        container.addView(space());
        container.addView(secondConditionCheck);
        container.addView(secondConditionGroup);
        container.addView(space());
        container.addView(thenLabel);
        container.addView(thenPreview);
        container.addView(space());
        container.addView(elseLabel);
        container.addView(elsePreview);

        new AlertDialog.Builder(this)
                .setTitle("Условие")
                .setView(container)
                .setPositiveButton(R.string.save_changes, (dialog, which) -> editBranchSteps(
                        position,
                        trimmed(variableInput),
                        selectedOperator[0],
                        needsCompareValue(selectedOperator[0]) ? trimmed(compareInput) : "",
                        selectedLogic[0],
                        secondConditionCheck.isChecked() ? trimmed(secondVariableInput) : "",
                        secondConditionCheck.isChecked() ? selectedSecondOperator[0] : "",
                        secondConditionCheck.isChecked() && needsCompareValue(selectedSecondOperator[0]) ? trimmed(secondCompareInput) : "",
                        selectedThenStep[0],
                        selectedElseStep[0]
                ))
                .setNegativeButton(R.string.cancel_action, null)
                .show();
    }

    private void editBranchSteps(
            int position,
            String variableName,
            String operator,
            String compareValue,
            String logicOperator,
            String secondaryVariableName,
            String secondaryComparisonOperator,
            String secondaryCompareValue,
            @Nullable AutomationStep thenStep,
            @Nullable AutomationStep elseStep
    ) {
        ArrayList<AutomationStep> thenSteps = new ArrayList<>();
        ArrayList<AutomationStep> elseSteps = new ArrayList<>();
        if (thenStep != null) {
            thenSteps.add(thenStep);
        }
        if (elseStep != null) {
            elseSteps.add(elseStep);
        }
        boolean hasSecondary = !TextUtils.isEmpty(secondaryVariableName) && !TextUtils.isEmpty(secondaryComparisonOperator);
        steps.set(position, AutomationStep.ifBlock(
                variableName,
                operator,
                compareValue,
                hasSecondary ? logicOperator : null,
                hasSecondary ? secondaryVariableName : null,
                hasSecondary ? secondaryComparisonOperator : null,
                hasSecondary ? secondaryCompareValue : null,
                thenSteps,
                elseSteps
        ));
        renderStepList();
    }

    private void editRepeatStep(int position, AutomationStep step) {
        LinearLayout container = dialogContainer();
        EditText countInput = buildEditText(String.valueOf(Math.max(1, step.getRepeatCount())), InputType.TYPE_CLASS_NUMBER);
        countInput.setHint("Количество повторов");
        container.addView(countInput);
        new AlertDialog.Builder(this)
                .setTitle("Repeat")
                .setView(container)
                .setPositiveButton(R.string.save_changes, (dialog, which) -> chooseBranchStep("repeat", firstStep(step.getRepeatSteps()), repeatStep -> {
                    ArrayList<AutomationStep> repeatSteps = new ArrayList<>();
                    if (repeatStep != null) {
                        repeatSteps.add(repeatStep);
                    }
                    steps.set(position, AutomationStep.repeatBlock((int) Math.max(1L, parseLong(trimmed(countInput), 2L)), repeatSteps));
                    renderStepList();
                }))
                .setNegativeButton(R.string.cancel_action, null)
                .show();
    }

    private void chooseBranchStep(String branchName, @Nullable AutomationStep existingStep, StepConsumer consumer) {
        String[] items = new String[]{
                "Действие",
                "Вложенный if",
                "Repeat",
                "Wait",
                "Переменная",
                "Шаблон текста",
                "Запустить сценарий",
                "Открыть приложение",
                "Передать в приложение",
                "Ничего"
        };
        new AlertDialog.Builder(this)
                .setTitle("Шаг для ветки " + branchName)
                .setItems(items, (dialog, which) -> {
                    switch (which) {
                        case 0:
                            showActionPicker(consumer);
                            break;
                        case 1:
                            consumer.accept(AutomationStep.ifBlock(
                                    "phrase",
                                    AutomationStep.OP_CONTAINS,
                                    "поездка",
                                    singleStepList(AutomationStep.action(CommandAction.SHOW_TRAVEL)),
                                    singleStepList(AutomationStep.action(CommandAction.SHOW_WEATHER))
                            ));
                            break;
                        case 2:
                            consumer.accept(AutomationStep.repeatBlock(
                                    existingStep != null && AutomationStep.TYPE_REPEAT.equals(existingStep.getType()) ? Math.max(1, existingStep.getRepeatCount()) : 2,
                                    singleStepList(AutomationStep.action(CommandAction.OPEN_NEWS))
                            ));
                            break;
                        case 3:
                            consumer.accept(AutomationStep.waitStep(existingStep != null ? existingStep.getWaitMillis() : 5000L));
                            break;
                        case 4:
                            consumer.accept(AutomationStep.setVariable("temp_value", AutomationStep.VAR_TEXT, "{phrase}"));
                            break;
                        case 5:
                            consumer.accept(AutomationStep.templateText(existingStep != null ? existingStep.getTemplate() : "{phrase}"));
                            break;
                        case 6:
                            pickTargetCommand(command -> consumer.accept(AutomationStep.runCommand(command.getId(), command.getTitle())));
                            break;
                        case 7:
                            pickTargetApp(false, appOption -> consumer.accept(AutomationStep.openApp(appOption.packageName, appOption.label)));
                            break;
                        case 8:
                            pickTargetApp(true, appOption -> consumer.accept(AutomationStep.shareToApp(appOption.packageName, appOption.label, "{phrase}")));
                            break;
                        default:
                            consumer.accept(null);
                            break;
                    }
                })
                .show();
    }

    private void editOpenAppStep(int position) {
        pickTargetApp(false, appOption -> {
            steps.set(position, AutomationStep.openApp(appOption.packageName, appOption.label));
            renderStepList();
        });
    }

    private void editRunCommandStep(int position) {
        pickTargetCommand(command -> {
            steps.set(position, AutomationStep.runCommand(command.getId(), command.getTitle()));
            renderStepList();
        });
    }

    private void editShareAppStep(int position, AutomationStep step) {
        EditText templateInput = buildEditText(step.getTemplate(), InputType.TYPE_CLASS_TEXT | InputType.TYPE_TEXT_FLAG_MULTI_LINE | InputType.TYPE_TEXT_FLAG_CAP_SENTENCES);
        templateInput.setHint(getString(R.string.share_template_hint));
        new AlertDialog.Builder(this)
                .setTitle(step.getTargetAppLabel() == null ? getString(R.string.pick_target_app) : step.getTargetAppLabel())
                .setView(templateInput)
                .setPositiveButton(R.string.save_changes, (dialog, which) -> pickTargetApp(true, appOption -> {
                    steps.set(position, AutomationStep.shareToApp(appOption.packageName, appOption.label, trimmed(templateInput)));
                    renderStepList();
                }))
                .setNegativeButton(R.string.cancel_action, null)
                .show();
    }

    private void pickTargetApp(boolean shareOnly, AppSelectionListener listener) {
        List<AppOption> apps = queryApps(shareOnly);
        if (apps.isEmpty()) {
            Toast.makeText(this, "Подходящих приложений не найдено", Toast.LENGTH_SHORT).show();
            return;
        }
        String[] labels = new String[apps.size()];
        for (int i = 0; i < apps.size(); i++) {
            labels[i] = apps.get(i).label;
        }
        new AlertDialog.Builder(this)
                .setTitle(R.string.pick_target_app)
                .setItems(labels, (dialog, which) -> listener.onSelected(apps.get(which)))
                .show();
    }

    private void pickTargetCommand(CommandSelectionListener listener) {
        List<QuickCommand> storedCommands = new UserDataStore(this).loadCommands();
        ArrayList<QuickCommand> available = new ArrayList<>();
        for (QuickCommand command : storedCommands) {
            if (commandId == null || !commandId.equals(command.getId())) {
                available.add(command);
            }
        }
        if (available.isEmpty()) {
            Toast.makeText(this, "Сначала сохраните хотя бы один другой сценарий", Toast.LENGTH_SHORT).show();
            return;
        }
        String[] labels = new String[available.size()];
        for (int i = 0; i < available.size(); i++) {
            labels[i] = available.get(i).getTitle();
        }
        new AlertDialog.Builder(this)
                .setTitle(R.string.pick_target_command)
                .setItems(labels, (dialog, which) -> listener.onSelected(available.get(which)))
                .show();
    }

    private List<AppOption> queryApps(boolean shareOnly) {
        PackageManager packageManager = getPackageManager();
        Intent intent;
        if (shareOnly) {
            intent = new Intent(Intent.ACTION_SEND);
            intent.setType("text/plain");
        } else {
            intent = new Intent(Intent.ACTION_MAIN, null);
            intent.addCategory(Intent.CATEGORY_LAUNCHER);
        }
        List<ResolveInfo> resolveInfos = packageManager.queryIntentActivities(intent, PackageManager.MATCH_DEFAULT_ONLY);
        ArrayList<AppOption> apps = new ArrayList<>();
        for (ResolveInfo resolveInfo : resolveInfos) {
            String packageName = resolveInfo.activityInfo.packageName;
            CharSequence labelSequence = resolveInfo.loadLabel(packageManager);
            String label = labelSequence == null ? packageName : labelSequence.toString();
            if (getPackageName().equals(packageName)) {
                continue;
            }
            apps.add(new AppOption(packageName, label));
        }
        Collections.sort(apps, Comparator.comparing(option -> option.label.toLowerCase()));
        return apps;
    }

    private LinearLayout dialogContainer() {
        LinearLayout container = new LinearLayout(this);
        container.setOrientation(LinearLayout.VERTICAL);
        int padding = (int) (16 * getResources().getDisplayMetrics().density);
        container.setPadding(padding, padding, padding, padding / 2);
        return container;
    }

    private EditText buildEditText(String text, int inputType) {
        EditText editText = new EditText(this);
        editText.setText(text);
        editText.setInputType(inputType);
        return editText;
    }

    private TextView sectionLabel(String text) {
        TextView label = new TextView(this);
        label.setText(text);
        label.setTextColor(getColor(R.color.textPrimary));
        label.setTextSize(14f);
        label.setTypeface(label.getTypeface(), android.graphics.Typeface.BOLD);
        return label;
    }

    private TextView pickerField(String text) {
        TextView view = new TextView(this);
        int paddingHorizontal = dp(12);
        int paddingVertical = dp(10);
        view.setText(text);
        view.setTextColor(getColor(R.color.textPrimary));
        view.setTextSize(14f);
        view.setBackgroundResource(R.drawable.bg_ios_note_editor);
        view.setPadding(paddingHorizontal, paddingVertical, paddingHorizontal, paddingVertical);
        LinearLayout.LayoutParams params = new LinearLayout.LayoutParams(
                LinearLayout.LayoutParams.MATCH_PARENT,
                LinearLayout.LayoutParams.WRAP_CONTENT
        );
        params.topMargin = dp(8);
        view.setLayoutParams(params);
        return view;
    }

    private Space space() {
        Space space = new Space(this);
        space.setLayoutParams(new LinearLayout.LayoutParams(
                LinearLayout.LayoutParams.MATCH_PARENT,
                dp(12)
        ));
        return space;
    }

    private long parseLong(String raw, long fallback) {
        try {
            return Long.parseLong(raw);
        } catch (Exception ignored) {
            return fallback;
        }
    }

    private String trimmed(EditText editText) {
        return editText.getText() == null ? "" : editText.getText().toString().trim();
    }

    private String normalizeVariableType(String type) {
        if (AutomationStep.VAR_NUMBER.equals(type)
                || AutomationStep.VAR_BOOLEAN.equals(type)
                || AutomationStep.VAR_DATE.equals(type)
                || AutomationStep.VAR_TIME.equals(type)) {
            return type;
        }
        return AutomationStep.VAR_TEXT;
    }

    private String normalizeOperator(String operator) {
        if (AutomationStep.OP_EQUALS.equals(operator)
                || AutomationStep.OP_NOT_EQUALS.equals(operator)
                || AutomationStep.OP_GREATER.equals(operator)
                || AutomationStep.OP_LESS.equals(operator)
                || AutomationStep.OP_IS_TRUE.equals(operator)
                || AutomationStep.OP_IS_FALSE.equals(operator)) {
            return operator;
        }
        return AutomationStep.OP_CONTAINS;
    }

    private boolean needsCompareValue(String operator) {
        return !AutomationStep.OP_IS_TRUE.equals(operator) && !AutomationStep.OP_IS_FALSE.equals(operator);
    }

    private String normalizeLogic(String operator) {
        if (AutomationStep.LOGIC_OR.equals(operator)) {
            return AutomationStep.LOGIC_OR;
        }
        return AutomationStep.LOGIC_AND;
    }

    private String operatorLabel(String operator) {
        switch (normalizeOperator(operator)) {
            case AutomationStep.OP_EQUALS:
                return "Равно";
            case AutomationStep.OP_NOT_EQUALS:
                return "Не равно";
            case AutomationStep.OP_GREATER:
                return "Больше";
            case AutomationStep.OP_LESS:
                return "Меньше";
            case AutomationStep.OP_IS_TRUE:
                return "Да / Истина";
            case AutomationStep.OP_IS_FALSE:
                return "Нет / Ложь";
            case AutomationStep.OP_CONTAINS:
            default:
                return "Содержит текст";
        }
    }

    private String logicLabel(String logic) {
        return AutomationStep.LOGIC_OR.equals(logic) ? "ИЛИ" : "И";
    }

    private String branchPreview(@Nullable AutomationStep step, String emptyLabel) {
        return step == null ? emptyLabel : step.getTitle() + " • " + step.getDescription();
    }

    private void pickOperator(String current, ChoiceConsumer consumer) {
        String[] values = new String[]{
                AutomationStep.OP_CONTAINS,
                AutomationStep.OP_EQUALS,
                AutomationStep.OP_NOT_EQUALS,
                AutomationStep.OP_GREATER,
                AutomationStep.OP_LESS,
                AutomationStep.OP_IS_TRUE,
                AutomationStep.OP_IS_FALSE
        };
        String[] labels = new String[values.length];
        int checked = 0;
        for (int i = 0; i < values.length; i++) {
            labels[i] = operatorLabel(values[i]);
            if (values[i].equals(normalizeOperator(current))) {
                checked = i;
            }
        }
        new AlertDialog.Builder(this)
                .setTitle("Как проверять условие")
                .setSingleChoiceItems(labels, checked, (dialog, which) -> {
                    consumer.accept(values[which]);
                    dialog.dismiss();
                })
                .show();
    }

    private void pickLogic(String current, ChoiceConsumer consumer) {
        String[] values = new String[]{AutomationStep.LOGIC_AND, AutomationStep.LOGIC_OR};
        String[] labels = new String[]{"И", "ИЛИ"};
        int checked = AutomationStep.LOGIC_OR.equals(current) ? 1 : 0;
        new AlertDialog.Builder(this)
                .setTitle("Как объединить условия")
                .setSingleChoiceItems(labels, checked, (dialog, which) -> {
                    consumer.accept(values[which]);
                    dialog.dismiss();
                })
                .show();
    }

    private int dp(int value) {
        return (int) (value * getResources().getDisplayMetrics().density);
    }

    @Nullable
    private AutomationStep firstStep(List<AutomationStep> branchSteps) {
        return branchSteps == null || branchSteps.isEmpty() ? null : branchSteps.get(0);
    }

    private List<AutomationStep> singleStepList(AutomationStep step) {
        ArrayList<AutomationStep> result = new ArrayList<>();
        result.add(step);
        return result;
    }

    private void saveAutomation() {
        String title = titleInput.getText() == null ? "" : titleInput.getText().toString().trim();
        String phrase = phraseInput.getText() == null ? "" : phraseInput.getText().toString().trim();
        if (TextUtils.isEmpty(title) || TextUtils.isEmpty(phrase) || steps.isEmpty()) {
            Toast.makeText(this, "Заполните название, контекст и шаги", Toast.LENGTH_SHORT).show();
            return;
        }
        boolean timeTrigger = CommandTrigger.TIME_ONCE.equals(selectedTrigger)
                || CommandTrigger.DAILY_SCHEDULE.equals(selectedTrigger)
                || CommandTrigger.WEEKLY_SCHEDULE.equals(selectedTrigger);
        if (timeTrigger && (scheduleHour < 0 || scheduleMinute < 0)) {
            Toast.makeText(this, "Выберите время запуска", Toast.LENGTH_SHORT).show();
            return;
        }
        if (CommandTrigger.WEEKLY_SCHEDULE.equals(selectedTrigger) && scheduleDays.isEmpty()) {
            Toast.makeText(this, "Выберите хотя бы один день недели", Toast.LENGTH_SHORT).show();
            return;
        }

        QuickCommand command = new QuickCommand(
                commandId,
                title,
                phrase,
                new ArrayList<>(steps),
                selectedTrigger,
                scheduleHour,
                scheduleMinute,
                new ArrayList<>(scheduleDays)
        );
        try {
            Intent result = new Intent();
            result.putExtra(EXTRA_RESULT_COMMAND_JSON, AutomationJsonMapper.toJsonString(command));
            setResult(RESULT_OK, result);
            finish();
        } catch (JSONException exception) {
            Toast.makeText(this, "Не удалось сохранить автоматизацию", Toast.LENGTH_SHORT).show();
        }
    }

    private interface AppSelectionListener {
        void onSelected(AppOption appOption);
    }

    private interface CommandSelectionListener {
        void onSelected(QuickCommand command);
    }

    private interface StepConsumer {
        void accept(@Nullable AutomationStep step);
    }

    private interface ChoiceConsumer {
        void accept(String value);
    }

    private static class AppOption {
        private final String packageName;
        private final String label;

        private AppOption(String packageName, String label) {
            this.packageName = packageName;
            this.label = label;
        }
    }
}
