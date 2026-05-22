package com.example.sm;

import android.Manifest;
import android.app.DatePickerDialog;
import android.app.TimePickerDialog;
import android.content.BroadcastReceiver;
import android.content.Context;
import android.content.Intent;
import android.content.IntentFilter;
import android.content.pm.PackageManager;
import android.net.Uri;
import android.os.Build;
import android.os.Bundle;
import android.os.Handler;
import android.os.Looper;
import android.provider.AlarmClock;
import android.provider.CalendarContract;
import android.provider.MediaStore;
import android.provider.Settings;
import android.text.Editable;
import android.text.TextWatcher;
import android.text.TextUtils;
import android.view.LayoutInflater;
import android.view.View;
import android.widget.EditText;
import android.widget.ArrayAdapter;
import android.widget.LinearLayout;
import android.widget.ScrollView;
import android.widget.TextView;
import android.widget.Toast;

import com.google.android.material.dialog.MaterialAlertDialogBuilder;
import com.google.android.material.textfield.MaterialAutoCompleteTextView;
import com.google.android.material.textfield.TextInputEditText;
import com.google.android.material.textfield.TextInputLayout;

import androidx.activity.EdgeToEdge;
import androidx.activity.result.ActivityResultLauncher;
import androidx.activity.result.contract.ActivityResultContracts;
import androidx.annotation.NonNull;
import androidx.annotation.Nullable;
import androidx.appcompat.app.AppCompatActivity;
import androidx.core.app.ActivityCompat;
import androidx.core.graphics.Insets;
import androidx.core.view.ViewCompat;
import androidx.core.view.WindowInsetsCompat;
import androidx.lifecycle.ViewModelProvider;
import androidx.recyclerview.widget.ItemTouchHelper;
import androidx.recyclerview.widget.GridLayoutManager;
import androidx.recyclerview.widget.LinearLayoutManager;
import androidx.recyclerview.widget.RecyclerView;

import com.example.sm.data.AutomationJsonMapper;
import com.example.sm.data.UserDataStore;
import com.example.sm.model.AutomationStep;
import com.example.sm.model.CommandAction;
import com.example.sm.model.CommandTrigger;
import com.example.sm.model.ParsedInsight;
import com.example.sm.model.QuickCommand;
import com.example.sm.model.ReminderEntry;
import com.example.sm.model.TravelPlanResult;
import com.example.sm.model.WeatherUiState;
import com.example.sm.repository.CommandRepository;
import com.example.sm.repository.NotesRepository;
import com.example.sm.repository.TravelPlannerRepository;
import com.example.sm.repository.WeatherRepository;
import com.example.sm.repository.impl.HeuristicTravelPlannerRepository;
import com.example.sm.repository.impl.SharedPrefsCommandRepository;
import com.example.sm.repository.impl.SharedPrefsNotesRepository;
import com.example.sm.repository.impl.YandexWeatherRepository;
import com.example.sm.services.AutomationScheduler;
import com.example.sm.services.LocationService;
import com.example.sm.services.ReminderScheduler;
import com.example.sm.ui.CardListRenderer;
import com.example.sm.ui.CommandAdapter;
import com.example.sm.ui.NoteAdapter;
import com.example.sm.ui.ReminderAdapter;
import com.example.sm.ui.SectionController;
import com.example.sm.ui.SwipeDragTouchHelperCallback;
import com.example.sm.viewmodel.MainViewModel;
import com.example.sm.viewmodel.MainViewModelFactory;
import com.google.android.material.bottomnavigation.BottomNavigationView;
import com.google.android.material.card.MaterialCardView;
import com.google.android.material.chip.Chip;
import com.google.android.material.snackbar.Snackbar;
import com.google.android.material.textfield.TextInputEditText;

import java.util.ArrayList;
import java.text.SimpleDateFormat;
import java.util.Calendar;
import java.util.Date;
import java.util.HashMap;
import java.util.List;
import java.util.Locale;
import java.util.Map;

import org.json.JSONException;
import org.json.JSONArray;
import org.json.JSONObject;

public class MainActivity extends AppCompatActivity {

    private static final int REQUEST_LOCATION_PERMISSION = 1001;
    private static final int REQUEST_NOTIFICATION_PERMISSION = 1002;

    private final Calendar plannerCalendar = Calendar.getInstance();

    private MainViewModel viewModel;
    private ReminderScheduler reminderScheduler;
    private LocationService locationService;
    private UserDataStore userDataStore;
    private SectionController sectionController;
    private CardListRenderer cardListRenderer;

    private TextInputEditText noteInput;
    private TextInputEditText reminderTitleInput;
    private TextInputEditText commandTitleInput;
    private TextInputEditText commandPhraseInput;

    private TextView parsedSummaryText;
    private TextView parsedWeatherText;
    private TextView currentLocationText;
    private TextView plannerDateText;
    private TextView plannerTimeText;
    private TextView travelPlanText;
    private TextView notesTitleText;
    private TextView editFoldersButton;
    private TextView backToFoldersButton;
    private EditText notesSearchInput;

    private RecyclerView notesContainer;
    private RecyclerView commandsContainer;
    private RecyclerView remindersContainer;
    private ReminderAdapter reminderAdapter;
    private LinearLayout notesFoldersContainer;
    private LinearLayout commandStepsContainer;

    private MaterialCardView parsedCard;

    private ParsedInsight lastInsight;
    private TravelPlanResult lastTravelPlan;
    private boolean locationWeatherRequested;
    private boolean travelPlanLocationRequested;
    private boolean appStartAutomationsExecuted;
    private NoteAdapter noteAdapter;
    private CommandAdapter commandAdapter;
    private final ArrayList<String> allNotesSnapshot = new ArrayList<>();
    private final ArrayList<String> noteFolders = new ArrayList<>();
    private final HashMap<String, String> noteFolderMap = new HashMap<>();
    private String selectedNoteFolder;
    private boolean notesFolderOpen;
    private boolean foldersEditMode;
    private String notesSearchQuery = "";
    private final ArrayList<String> commandBuilderActions = new ArrayList<>();
    private String selectedCommandTrigger = CommandTrigger.MANUAL;
    private String pendingAutomationCommandId;
    private final HashMap<String, Object> sharedCommandVariables = new HashMap<>();
    private final Handler automationHandler = new Handler(Looper.getMainLooper());
    private final ActivityResultLauncher<Intent> automationEditorLauncher = registerForActivityResult(
            new ActivityResultContracts.StartActivityForResult(),
            result -> {
                if (result.getResultCode() != RESULT_OK || result.getData() == null) {
                    return;
                }
                String json = result.getData().getStringExtra(AutomationEditorActivity.EXTRA_RESULT_COMMAND_JSON);
                if (TextUtils.isEmpty(json)) {
                    return;
                }
                try {
                    QuickCommand command = AutomationJsonMapper.fromJsonString(json);
                    viewModel.upsertCommand(command);
                    syncCommandSchedule(command);
                    toast("Автоматизация сохранена");
                } catch (JSONException ignored) {
                    toast("Не удалось сохранить автоматизацию");
                }
            }
    );
    private final BroadcastReceiver chargingReceiver = new BroadcastReceiver() {
        @Override
        public void onReceive(Context context, Intent intent) {
            if (Intent.ACTION_POWER_CONNECTED.equals(intent.getAction())) {
                runTriggeredCommands(CommandTrigger.CHARGING);
            }
        }
    };

    @Override
    protected void onCreate(Bundle savedInstanceState) {
        super.onCreate(savedInstanceState);
        EdgeToEdge.enable(this);
        setContentView(R.layout.activity_main);

        setupWindowInsets();
        initDependencies();
        initViews();
        bindListeners();
        bindViewModel();

        reminderScheduler.createNotificationChannel();
        updatePlannerLabels();
        loadNoteFolders();
        showFoldersScreen();
        loadSavedReminders();
        sectionController.show(R.id.nav_assistant);
        pendingAutomationCommandId = getIntent().getStringExtra(AutomationReceiver.EXTRA_COMMAND_ID);
        viewModel.loadInitialData();
    }

    private void setupWindowInsets() {
        View root = findViewById(R.id.main);
        ViewCompat.setOnApplyWindowInsetsListener(root, (v, insets) -> {
            Insets systemBars = insets.getInsets(WindowInsetsCompat.Type.systemBars());
            v.setPadding(systemBars.left, systemBars.top, systemBars.right, systemBars.bottom);
            return insets;
        });
    }

    private void initDependencies() {
        userDataStore = new UserDataStore(this);

        NotesRepository notesRepository = new SharedPrefsNotesRepository(this);
        CommandRepository commandRepository = new SharedPrefsCommandRepository(this);
        WeatherRepository weatherRepository = new YandexWeatherRepository(this);
        TravelPlannerRepository travelPlannerRepository = new HeuristicTravelPlannerRepository();

        reminderScheduler = new ReminderScheduler(this);
        locationService = new LocationService(this);

        MainViewModelFactory factory = new MainViewModelFactory(
                notesRepository,
                commandRepository,
                weatherRepository,
                travelPlannerRepository
        );
        viewModel = new ViewModelProvider(this, factory).get(MainViewModel.class);
    }

    private void initViews() {
        ScrollView assistantSection = findViewById(R.id.section_assistant);
        ScrollView plannerSection = findViewById(R.id.section_planner);
        ScrollView commandsSection = findViewById(R.id.section_commands);

        sectionController = new SectionController()
                .register(R.id.nav_assistant, assistantSection)
                .register(R.id.nav_planner, plannerSection)
                .register(R.id.nav_commands, commandsSection);

        cardListRenderer = new CardListRenderer(this);

        noteInput = findViewById(R.id.noteInput);
        reminderTitleInput = findViewById(R.id.reminderTitleInput);
        commandTitleInput = findViewById(R.id.commandTitleInput);
        commandPhraseInput = findViewById(R.id.commandPhraseInput);

        parsedSummaryText = findViewById(R.id.parsedSummaryText);
        parsedWeatherText = findViewById(R.id.parsedWeatherText);
        currentLocationText = findViewById(R.id.currentLocationText);
        plannerDateText = findViewById(R.id.plannerDateText);
        plannerTimeText = findViewById(R.id.plannerTimeText);
        travelPlanText = findViewById(R.id.travelPlanText);
        notesTitleText = findViewById(R.id.notesTitleText);
        editFoldersButton = findViewById(R.id.editFoldersButton);
        backToFoldersButton = findViewById(R.id.backToFoldersButton);
        notesSearchInput = findViewById(R.id.notesSearchInput);

        notesContainer = findViewById(R.id.notesContainer);
        commandsContainer = findViewById(R.id.commandsContainer);
        remindersContainer = findViewById(R.id.remindersRecycler);
        notesFoldersContainer = findViewById(R.id.notesFoldersContainer);
        commandStepsContainer = findViewById(R.id.commandStepsContainer);
        parsedCard = findViewById(R.id.parsedCard);

        setupNotesList();
        setupCommandsList();
        setupRemindersList();
        setupCommandBuilder();

        BottomNavigationView bottomNavigationView = findViewById(R.id.bottomNav);
        bottomNavigationView.setOnItemSelectedListener(item -> {
            sectionController.show(item.getItemId());
            return true;
        });
    }

    private void bindListeners() {
        findViewById(R.id.parseNoteButton).setOnClickListener(v -> handleAnalyzeNote());
        findViewById(R.id.newNoteButton).setOnClickListener(v -> focusNewNote());
        findViewById(R.id.createFolderButton).setOnClickListener(v -> showCreateFolderDialog());
        editFoldersButton.setOnClickListener(v -> toggleFoldersEditMode());
        backToFoldersButton.setOnClickListener(v -> showFoldersScreen());
        notesSearchInput.addTextChangedListener(new TextWatcher() {
            @Override
            public void beforeTextChanged(CharSequence s, int start, int count, int after) {
            }

            @Override
            public void onTextChanged(CharSequence s, int start, int before, int count) {
                notesSearchQuery = s == null ? "" : s.toString().trim().toLowerCase(Locale.getDefault());
                if (notesFolderOpen) {
                    renderFilteredNotes();
                } else {
                    renderNoteFolders();
                }
            }

            @Override
            public void afterTextChanged(Editable s) {
            }
        });

        findViewById(R.id.pickPlannerDateButton).setOnClickListener(v -> showPlannerDatePicker());
        findViewById(R.id.pickPlannerTimeButton).setOnClickListener(v -> showPlannerTimePicker());
        findViewById(R.id.scheduleReminderButton).setOnClickListener(v -> scheduleReminderFromPlanner());

        findViewById(R.id.saveCommandButton).setOnClickListener(v -> saveCommand());
        findViewById(R.id.openAutomationEditorButton).setOnClickListener(v -> openAutomationEditor(null));
        findViewById(R.id.openTravelSearchButton).setOnClickListener(v -> openCurrentTravelSearch());
    }

    private void setupCommandBuilder() {
        bindTriggerChip(R.id.chipTriggerManual, CommandTrigger.MANUAL);
        bindTriggerChip(R.id.chipTriggerAppStart, CommandTrigger.APP_START);
        bindTriggerChip(R.id.chipTriggerCharging, CommandTrigger.CHARGING);
        bindCommandChip(R.id.chipAnalyzeCommand, CommandAction.ANALYZE_NOTE);
        bindCommandChip(R.id.chipWeatherCommand, CommandAction.SHOW_WEATHER);
        bindCommandChip(R.id.chipTravelCommand, CommandAction.SHOW_TRAVEL);
        bindCommandChip(R.id.chipReminderCommand, CommandAction.PREPARE_REMINDER);
        bindCommandChip(R.id.chipCameraCommand, CommandAction.OPEN_CAMERA);
        bindCommandChip(R.id.chipCalendarCommand, CommandAction.OPEN_CALENDAR);
        bindCommandChip(R.id.chipMusicCommand, CommandAction.OPEN_MUSIC);
        bindCommandChip(R.id.chipTimerCommand, CommandAction.START_TIMER);
        bindCommandChip(R.id.chipWifiCommand, CommandAction.OPEN_WIFI_SETTINGS);
        resetCommandActionSelection();
    }

    private void bindTriggerChip(int chipId, String triggerId) {
        Chip chip = findViewById(chipId);
        if (chip == null) {
            return;
        }
        chip.setOnClickListener(v -> setSelectedCommandTrigger(triggerId));
    }

    private void bindCommandChip(int chipId, String actionId) {
        Chip chip = findViewById(chipId);
        if (chip == null) {
            return;
        }
        chip.setOnClickListener(v -> toggleCommandAction(actionId));
    }

    private void bindViewModel() {
        viewModel.getNotes().observe(this, notes -> {
            allNotesSnapshot.clear();
            if (notes != null) {
                allNotesSnapshot.addAll(notes);
            }
            if (notesFolderOpen) {
                renderFilteredNotes();
            } else {
                renderNoteFolders();
            }
        });
        viewModel.getCommands().observe(this, commands -> {
            commandAdapter.submitList(commands);
            syncCommandSchedules(commands);
            if (!appStartAutomationsExecuted && commands != null && !commands.isEmpty()) {
                appStartAutomationsExecuted = true;
                runTriggeredCommands(CommandTrigger.APP_START);
            }
            handlePendingAutomationIntent();
        });
        viewModel.getParsedInsight().observe(this, this::renderParsedInsight);
        viewModel.getInsightWeatherState().observe(this, state -> renderWeatherState(parsedWeatherText, state, true));
        viewModel.getLocationWeatherState().observe(this, state -> renderWeatherState(currentLocationText, state, false));
        viewModel.getTravelPlan().observe(this, this::renderTravelPlan);
        viewModel.getCommandExecuted().observe(this, executed -> {
            if (Boolean.TRUE.equals(executed)) {
                sectionController.show(R.id.nav_assistant);
                toast("Команда выполнена: заметка разобрана, маршрут и погода обновлены");
                viewModel.consumeCommandExecuted();
            }
        });
    }

    private void setupNotesList() {
        noteAdapter = new NoteAdapter(new NoteAdapter.Listener() {
            @Override
            public void onOpen(String note) {
                showFullNoteDialog(note);
            }

            @Override
            public void onSaveEdit(String oldText, String newText) {
                viewModel.updateNote(oldText, newText);
                moveFolderMapping(oldText, newText);
                noteInput.setText(newText);
                toast(getString(R.string.note_updated));
            }

            @Override
            public void onDelete(String note) {
                deleteNoteFromUi(note);
            }

            @Override
            public void onValidationError() {
                toast(getString(R.string.note_empty_error));
            }
        });
        notesContainer.setLayoutManager(new LinearLayoutManager(this));
        notesContainer.setNestedScrollingEnabled(false);
        notesContainer.setAdapter(noteAdapter);
        new ItemTouchHelper(new SwipeDragTouchHelperCallback(this, new SwipeDragTouchHelperCallback.Listener() {
            @Override
            public boolean onMove(int fromPosition, int toPosition) {
                noteAdapter.moveItem(fromPosition, toPosition);
                return true;
            }

            @Override
            public void onEdit(int position) {
                showNoteActionsDialog(noteAdapter.getItemAt(position), position);
            }

            @Override
            public void onDelete(int position) {
                String deletedNote = noteAdapter.getItemAt(position);
                String deletedFolder = noteFolderMap.get(deletedNote);
                deleteNoteFromUi(deletedNote);
                Snackbar.make(findViewById(R.id.main), R.string.note_deleted, Snackbar.LENGTH_LONG)
                        .setAction(R.string.cancel_action, v -> {
                            if (!TextUtils.isEmpty(deletedFolder)) {
                                noteFolderMap.put(deletedNote, deletedFolder);
                                saveNoteFolders();
                            }
                            viewModel.restoreNote(deletedNote, position);
                        })
                        .show();
            }

            @Override
            public void onDragFinished() {
                notesContainer.post(() -> reorderVisibleNotes(noteAdapter.getItemsSnapshot()));
            }
        })).attachToRecyclerView(notesContainer);
    }

    private void setupCommandsList() {
        commandAdapter = new CommandAdapter(new CommandAdapter.Listener() {
            @Override
            public void onOpen(QuickCommand command) {
                executeCommand(command);
            }

            @Override
            public void onSaveEdit(QuickCommand oldCommand, String newTitle, String newPhrase) {
                viewModel.updateCommand(oldCommand, newTitle, newPhrase);
                toast(getString(R.string.command_updated));
            }

            @Override
            public void onDelete(QuickCommand command) {
                deleteCommandFromUi(command);
            }

            @Override
            public void onValidationError() {
                toast(getString(R.string.command_empty_error));
            }
        });
        commandsContainer.setLayoutManager(new androidx.recyclerview.widget.LinearLayoutManager(this));
        commandsContainer.setNestedScrollingEnabled(false);
        commandsContainer.setAdapter(commandAdapter);
        new ItemTouchHelper(new SwipeDragTouchHelperCallback(this, new SwipeDragTouchHelperCallback.Listener() {
            @Override
            public boolean onMove(int fromPosition, int toPosition) {
                commandAdapter.moveItem(fromPosition, toPosition);
                return true;
            }

            @Override
            public void onEdit(int position) {
                openAutomationEditor(commandAdapter.getItemAt(position));
            }

            @Override
            public void onDelete(int position) {
                QuickCommand deletedCommand = commandAdapter.getItemAt(position);
                deleteCommandFromUi(deletedCommand);
                Snackbar.make(findViewById(R.id.main), R.string.command_deleted, Snackbar.LENGTH_LONG)
                        .setAction(R.string.cancel_action, v -> viewModel.restoreCommand(deletedCommand, position))
                        .show();
            }

            @Override
            public void onDragFinished() {
                commandsContainer.post(() -> viewModel.reorderCommands(commandAdapter.getItemsSnapshot()));
            }
        })).attachToRecyclerView(commandsContainer);
    }

    private void setupRemindersList() {
        reminderAdapter = new ReminderAdapter();
        remindersContainer.setLayoutManager(new LinearLayoutManager(this));
        remindersContainer.setNestedScrollingEnabled(false);
        remindersContainer.setAdapter(reminderAdapter);

        new ItemTouchHelper(new SwipeDragTouchHelperCallback(this, new SwipeDragTouchHelperCallback.Listener() {
            @Override
            public boolean onMove(int fromPosition, int toPosition) {
                return false;
            }

            @Override
            public void onEdit(int position) {
                ReminderEntry reminder = reminderAdapter.getItemAt(position);
                if (reminder != null) {
                    showReminderEditorDialog(reminder);
                }
            }

            @Override
            public void onDelete(int position) {
                ReminderEntry reminder = reminderAdapter.getItemAt(position);
                if (reminder != null) {
                    deleteReminderEntry(reminder);
                }
            }

            @Override
            public void onDragFinished() {
            }
        })).attachToRecyclerView(remindersContainer);
    }

    private void handleAnalyzeNote() {
        String text = safeText(noteInput);
        if (TextUtils.isEmpty(text)) {
            toast("Введите заметку или команду");
            return;
        }
        viewModel.analyzeNote(text);
        assignNoteToSelectedFolder(text);
    }

    private void focusNewNote() {
        showNoteEditorDialog(null);
    }

    private void showNoteEditorDialog(@Nullable String oldNote) {
        View dialogView = LayoutInflater.from(this).inflate(R.layout.dialog_note_editor, null);
        TextInputEditText titleInput = dialogView.findViewById(R.id.dialogNoteTitleInput);
        TextInputEditText bodyInput = dialogView.findViewById(R.id.dialogNoteBodyInput);
        MaterialAutoCompleteTextView folderDropdown = dialogView.findViewById(R.id.dialogNoteFolderDropdown);

        titleInput.setText(oldNote == null ? "" : noteTitle(oldNote));
        bodyInput.setText(oldNote == null ? "" : noteBody(oldNote));

        ArrayAdapter<String> adapter = new ArrayAdapter<>(this, android.R.layout.simple_dropdown_item_1line, noteFolders);
        folderDropdown.setAdapter(adapter);
        String initialFolder = oldNote == null ? selectedNoteFolder : folderForNote(oldNote);
        folderDropdown.setText(initialFolder, false);

        new MaterialAlertDialogBuilder(this)
                .setView(dialogView)
                .setTitle(oldNote == null ? R.string.new_note_title : R.string.edit_note_title)
                .setPositiveButton(R.string.save_changes, (dialog, which) -> {
                    String title = titleInput.getText() == null ? "" : titleInput.getText().toString().trim();
                    String body = bodyInput.getText() == null ? "" : bodyInput.getText().toString().trim();
                    if (TextUtils.isEmpty(title)) {
                        toast("Введите заголовок");
                        return;
                    }
                    String note = TextUtils.isEmpty(body) ? title : title + "\n" + body;
                    String folder = folderDropdown.getText() == null ? "" : folderDropdown.getText().toString().trim();
                    if (TextUtils.isEmpty(folder)) {
                        folder = getString(R.string.default_notes_folder);
                    }
                    if (oldNote == null) {
                        viewModel.savePlainNote(note);
                    } else {
                        viewModel.updateNote(oldNote, note);
                        noteFolderMap.remove(oldNote);
                    }
                    assignNoteToFolder(note, folder);
                    noteInput.setText(note);
                    toast(getString(R.string.note_updated));
                })
                .setNegativeButton(R.string.cancel_action, null)
                .show();
    }

    private void showFullNoteDialog(String note) {
        View dialogView = LayoutInflater.from(this).inflate(R.layout.dialog_note_view, null);
        TextView titleView = dialogView.findViewById(R.id.dialogNoteTitle);
        TextView bodyView = dialogView.findViewById(R.id.dialogNoteBody);

        titleView.setText(noteTitle(note));
        bodyView.setText(TextUtils.isEmpty(noteBody(note)) ? note : noteBody(note));

        new MaterialAlertDialogBuilder(this)
                .setView(dialogView)
                .setPositiveButton(R.string.edit_note, (dialog, which) -> showNoteEditorDialog(note))
                .setNegativeButton(R.string.move_note_action, (dialog, which) -> showMoveNoteDialog(note))
                .setNeutralButton(R.string.cancel_action, null)
                .show();
    }

    private String noteTitle(String note) {
        String cleaned = note == null ? "" : note.trim();
        if (TextUtils.isEmpty(cleaned)) {
            return getString(R.string.new_note_title);
        }
        String[] lines = cleaned.split("\\R+", 2);
        return lines[0].trim();
    }

    private String noteBody(String note) {
        String cleaned = note == null ? "" : note.trim();
        String[] lines = cleaned.split("\\R+", 2);
        return lines.length > 1 ? lines[1].trim() : "";
    }

    private String folderForNote(String note) {
        String folder = noteFolderMap.get(note);
        return TextUtils.isEmpty(folder) ? getString(R.string.default_notes_folder) : folder;
    }

    private void loadNoteFolders() {
        noteFolders.clear();
        noteFolderMap.clear();
        String defaultFolder = getString(R.string.default_notes_folder);
        noteFolders.add(defaultFolder);
        noteFolders.addAll(userDataStore.loadNoteFolders());
        noteFolderMap.putAll(userDataStore.loadNoteFolderMapping());
        selectedNoteFolder = defaultFolder;
    }

    private void renderNoteFolders() {
        if (notesFoldersContainer == null) {
            return;
        }
        notesFoldersContainer.removeAllViews();
        notesFoldersContainer.setVisibility(View.VISIBLE);
        notesContainer.setVisibility(View.GONE);
        for (int i = 0; i < noteFolders.size(); i++) {
            String folder = noteFolders.get(i);
            if (!TextUtils.isEmpty(notesSearchQuery)
                    && !displayFolderName(folder).toLowerCase(Locale.getDefault()).contains(notesSearchQuery)) {
                continue;
            }
            notesFoldersContainer.addView(buildFolderRow(folder, i < noteFolders.size() - 1));
        }
    }

    private void showFoldersScreen() {
        notesFolderOpen = false;
        foldersEditMode = false;
        selectedNoteFolder = getString(R.string.default_notes_folder);
        notesTitleText.setText(R.string.notes_history_title);
        backToFoldersButton.setVisibility(View.GONE);
        editFoldersButton.setText(R.string.edit_action);
        renderNoteFolders();
    }

    private void openNoteFolder(String folder) {
        selectedNoteFolder = folder;
        notesFolderOpen = true;
        foldersEditMode = false;
        notesTitleText.setText(displayFolderName(folder));
        backToFoldersButton.setVisibility(View.VISIBLE);
        editFoldersButton.setText(R.string.edit_action);
        notesFoldersContainer.setVisibility(View.GONE);
        notesContainer.setVisibility(View.VISIBLE);
        renderFilteredNotes();
    }

    private void toggleFoldersEditMode() {
        if (notesFolderOpen) {
            toast("Свайпните заметку, чтобы редактировать или переместить");
            return;
        }
        foldersEditMode = !foldersEditMode;
        editFoldersButton.setText(foldersEditMode ? R.string.save_changes : R.string.edit_action);
        renderNoteFolders();
    }

    private View buildFolderRow(String folder, boolean showDivider) {
        LinearLayout outer = new LinearLayout(this);
        outer.setOrientation(LinearLayout.VERTICAL);
        outer.setPadding(dp(14), 0, 0, 0);

        LinearLayout row = new LinearLayout(this);
        row.setGravity(android.view.Gravity.CENTER_VERTICAL);
        row.setOrientation(LinearLayout.HORIZONTAL);
        row.setMinimumHeight(dp(58));
        row.setPadding(0, 0, dp(12), 0);

        TextView icon = new TextView(this);
        icon.setText(foldersEditMode && !isSystemFolder(folder) ? "−" : "□");
        icon.setTextColor(getColor(foldersEditMode && !isSystemFolder(folder) ? R.color.shortcutPinkAccent : R.color.notesYellow));
        icon.setTextSize(foldersEditMode && !isSystemFolder(folder) ? 24f : 30f);
        row.addView(icon, new LinearLayout.LayoutParams(dp(44), LinearLayout.LayoutParams.WRAP_CONTENT));

        TextView title = new TextView(this);
        title.setText(displayFolderName(folder));
        title.setTextColor(getColor(R.color.textPrimary));
        title.setTextSize(21f);
        title.setSingleLine(true);
        row.addView(title, new LinearLayout.LayoutParams(0, LinearLayout.LayoutParams.WRAP_CONTENT, 1f));

        TextView count = new TextView(this);
        count.setText(String.valueOf(countNotesInFolder(folder)));
        count.setTextColor(getColor(R.color.textSecondary));
        count.setTextSize(20f);
        row.addView(count);

        if (!foldersEditMode) {
            TextView arrow = new TextView(this);
            arrow.setText("›");
            arrow.setTextColor(getColor(R.color.bottomNavInactive));
            arrow.setTextSize(34f);
            arrow.setPadding(dp(12), 0, 0, 0);
            row.addView(arrow);
        }

        outer.addView(row, new LinearLayout.LayoutParams(
                LinearLayout.LayoutParams.MATCH_PARENT,
                LinearLayout.LayoutParams.WRAP_CONTENT
        ));

        if (showDivider) {
            View divider = new View(this);
            divider.setBackgroundColor(getColor(R.color.dividerSoft));
            LinearLayout.LayoutParams dividerParams = new LinearLayout.LayoutParams(
                    LinearLayout.LayoutParams.MATCH_PARENT,
                    Math.max(1, dp(1))
            );
            dividerParams.setMarginStart(dp(58));
            outer.addView(divider, dividerParams);
        }
        outer.setOnClickListener(v -> {
            if (foldersEditMode && !isSystemFolder(folder)) {
                deleteFolder(folder);
            } else if (!foldersEditMode) {
                openNoteFolder(folder);
            }
        });
        return outer;
    }

    private boolean isSystemFolder(String folder) {
        return getString(R.string.default_notes_folder).equals(folder);
    }

    private void deleteFolder(String folder) {
        new MaterialAlertDialogBuilder(this)
                .setTitle("Удалить папку?")
                .setMessage(folder)
                .setPositiveButton(R.string.delete_note, (dialog, which) -> {
                    noteFolders.remove(folder);
                    ArrayList<String> notesToMove = new ArrayList<>();
                    for (Map.Entry<String, String> entry : noteFolderMap.entrySet()) {
                        if (folder.equals(entry.getValue())) {
                            notesToMove.add(entry.getKey());
                        }
                    }
                    for (String note : notesToMove) {
                        noteFolderMap.remove(note);
                    }
                    saveNoteFolders();
                    renderNoteFolders();
                })
                .setNegativeButton(R.string.cancel_action, null)
                .show();
    }

    private String displayFolderName(String folder) {
        return folder;
    }

    private int countNotesInFolder(String folder) {
        if (getString(R.string.all_notes_folder).equals(folder)) {
            return allNotesSnapshot.size();
        }
        if (getString(R.string.default_notes_folder).equals(folder)) {
            int count = 0;
            for (String note : allNotesSnapshot) {
                if (TextUtils.isEmpty(noteFolderMap.get(note))) {
                    count++;
                }
            }
            return count;
        }
        int count = 0;
        for (String note : allNotesSnapshot) {
            if (folder.equals(noteFolderMap.get(note))) {
                count++;
            }
        }
        return count;
    }

    private void renderFilteredNotes() {
        if (noteAdapter == null) {
            return;
        }
        notesFoldersContainer.setVisibility(View.GONE);
        notesContainer.setVisibility(View.VISIBLE);
        String allFolder = getString(R.string.all_notes_folder);
        if (allFolder.equals(selectedNoteFolder)) {
            noteAdapter.submitList(filterNotesBySearch(allNotesSnapshot));
            return;
        }
        ArrayList<String> filtered = new ArrayList<>();
        for (String note : allNotesSnapshot) {
            if (getString(R.string.default_notes_folder).equals(selectedNoteFolder)
                    && TextUtils.isEmpty(noteFolderMap.get(note))) {
                filtered.add(note);
            } else if (selectedNoteFolder.equals(noteFolderMap.get(note))) {
                filtered.add(note);
            }
        }
        noteAdapter.submitList(filterNotesBySearch(filtered));
    }

    private ArrayList<String> filterNotesBySearch(List<String> notes) {
        ArrayList<String> filtered = new ArrayList<>();
        for (String note : notes) {
            if (TextUtils.isEmpty(notesSearchQuery)
                    || note.toLowerCase(Locale.getDefault()).contains(notesSearchQuery)) {
                filtered.add(note);
            }
        }
        return filtered;
    }

    private void showCreateFolderDialog() {
        TextInputLayout layout = new TextInputLayout(this);
        layout.setHint("Название папки");
        layout.setBoxBackgroundMode(TextInputLayout.BOX_BACKGROUND_OUTLINE);
        layout.setBoxCornerRadii(16, 16, 16, 16);
        TextInputEditText input = new TextInputEditText(layout.getContext());
        input.setSingleLine(true);
        input.setTextColor(getColor(R.color.textPrimary));
        input.setHintTextColor(getColor(R.color.textSecondary));
        layout.addView(input);

        new MaterialAlertDialogBuilder(this)
                .setTitle(R.string.create_folder_action)
                .setView(layout)
                .setPositiveButton(R.string.save_changes, (dialog, which) -> {
                    String name = input.getText() == null ? "" : input.getText().toString().trim();
                    if (TextUtils.isEmpty(name)) {
                        toast("Введите название папки");
                        return;
                    }
                    if (!noteFolders.contains(name)) {
                        noteFolders.add(name);
                    }
                    selectedNoteFolder = name;
                    saveNoteFolders();
                    renderNoteFolders();
                    renderFilteredNotes();
                })
                .setNegativeButton(R.string.cancel_action, null)
                .show();
    }

    private void showNoteActionsDialog(String note, int position) {
        String[] actions = new String[]{
                getString(R.string.edit_note),
                getString(R.string.move_note_action)
        };
        new MaterialAlertDialogBuilder(this)
                .setTitle("Выберите действие")
                .setItems(actions, (dialog, which) -> {
                    if (which == 0) {
                        showNoteEditorDialog(note);
                    } else {
                        showMoveNoteDialog(note);
                    }
                })
                .setNegativeButton(R.string.cancel_action, null)
                .show();
    }

    private void showMoveNoteDialog(String note) {
        String[] folders = noteFolders.toArray(new String[0]);
        new MaterialAlertDialogBuilder(this)
                .setTitle(R.string.move_note_action)
                .setItems(folders, (dialog, which) -> {
                    String folder = folders[which];
                    if (getString(R.string.all_notes_folder).equals(folder)
                            || getString(R.string.default_notes_folder).equals(folder)) {
                        noteFolderMap.remove(note);
                    } else {
                        noteFolderMap.put(note, folder);
                    }
                    saveNoteFolders();
                    renderNoteFolders();
                    renderFilteredNotes();
                    toast("Заметка перемещена");
                })
                .setNegativeButton(R.string.cancel_action, null)
                .show();
    }

    private void assignNoteToSelectedFolder(String note) {
        assignNoteToFolder(note, selectedNoteFolder);
    }

    private void assignNoteToFolder(String note, String folder) {
        if (getString(R.string.default_notes_folder).equals(folder)) {
            noteFolderMap.remove(note);
            saveNoteFolders();
            renderNoteFolders();
        } else if (!getString(R.string.all_notes_folder).equals(folder)) {
            noteFolderMap.put(note, folder);
            saveNoteFolders();
            renderNoteFolders();
        }
        if (notesFolderOpen) {
            renderFilteredNotes();
        }
    }

    private void moveFolderMapping(String oldText, String newText) {
        String folder = noteFolderMap.remove(oldText);
        if (!TextUtils.isEmpty(folder)) {
            noteFolderMap.put(newText, folder);
            saveNoteFolders();
        }
    }

    private void removeFolderMapping(String note) {
        if (noteFolderMap.remove(note) != null) {
            saveNoteFolders();
            renderNoteFolders();
        }
    }

    private void reorderVisibleNotes(List<String> visibleNotes) {
        if (getString(R.string.all_notes_folder).equals(selectedNoteFolder)) {
            viewModel.reorderNotes(visibleNotes);
            return;
        }
        ArrayList<String> reordered = new ArrayList<>(allNotesSnapshot);
        reordered.removeAll(visibleNotes);
        int insertAt = 0;
        for (int i = 0; i < allNotesSnapshot.size(); i++) {
            if (selectedNoteFolder.equals(noteFolderMap.get(allNotesSnapshot.get(i)))) {
                insertAt = i;
                break;
            }
        }
        reordered.addAll(Math.min(insertAt, reordered.size()), visibleNotes);
        viewModel.reorderNotes(reordered);
    }

    private void saveNoteFolders() {
        ArrayList<String> foldersToStore = new ArrayList<>();
        String defaultFolder = getString(R.string.default_notes_folder);
        for (String folder : noteFolders) {
            if (!defaultFolder.equals(folder) && !TextUtils.isEmpty(folder)) {
                foldersToStore.add(folder);
            }
        }
        userDataStore.saveNoteFolders(foldersToStore);
        userDataStore.saveNoteFolderMapping(noteFolderMap);
    }

    private int dp(int value) {
        return Math.round(value * getResources().getDisplayMetrics().density);
    }

    private void renderParsedInsight(ParsedInsight insight) {
        if (insight == null) {
            parsedCard.setVisibility(View.GONE);
            return;
        }

        lastInsight = insight;
        parsedCard.setVisibility(View.GONE);
        parsedSummaryText.setText(insight.summaryText());
        currentLocationText.setText(R.string.location_hint);
    }

    private void renderTravelPlan(TravelPlanResult plan) {
        lastTravelPlan = plan;
        if (plan == null) {
            travelPlanText.setText(R.string.travel_plan_placeholder);
            findViewById(R.id.openTravelSearchButton).setEnabled(false);
            return;
        }
        travelPlanText.setText(plan.getPresentation());
        findViewById(R.id.openTravelSearchButton).setEnabled(!TextUtils.isEmpty(plan.getSearchQuery()));
    }

    private void renderWeatherState(TextView target, WeatherUiState state, boolean noteWeather) {
        if (state == null) {
            return;
        }

        if (state.isLoading()) {
            target.setText(getString(R.string.weather_loading));
            return;
        }

        if (state.hasError()) {
            if (noteWeather && "NO_CITY".equals(state.getErrorMessage())) {
                target.setText(getString(R.string.no_city_in_note));
            } else {
                target.setText(getString(R.string.weather_error, state.getErrorMessage()));
            }
            return;
        }

        if (!TextUtils.isEmpty(state.getPresentation())) {
            target.setText(state.getPresentation());
        }
    }

    private void requestCurrentLocationWeather() {
        if (!hasLocationPermission()) {
            locationWeatherRequested = true;
            ActivityCompat.requestPermissions(
                    this,
                    new String[]{Manifest.permission.ACCESS_FINE_LOCATION, Manifest.permission.ACCESS_COARSE_LOCATION},
                    REQUEST_LOCATION_PERMISSION
            );
            return;
        }

        try {
            android.location.Location location = locationService.getBestLocation();
            if (location == null) {
                currentLocationText.setText(getString(R.string.weather_error, "Локация недоступна"));
                return;
            }

            String city = locationService.resolveCityName(location.getLatitude(), location.getLongitude(), "вашем городе");
            viewModel.loadWeatherForCurrentLocation(location.getLatitude(), location.getLongitude(), city);
        } catch (Exception exception) {
            currentLocationText.setText(getString(R.string.weather_error, exception.getMessage()));
        }
    }

    private void requestTravelPlanForInsight(ParsedInsight insight, boolean allowPermissionPrompt) {
        if (insight == null || !insight.hasDestinationCity()) {
            viewModel.buildTravelPlan(getString(R.string.default_departure_city), insight, false);
            return;
        }

        if (!hasLocationPermission()) {
            if (allowPermissionPrompt) {
                travelPlanLocationRequested = true;
                ActivityCompat.requestPermissions(
                        this,
                        new String[]{Manifest.permission.ACCESS_FINE_LOCATION, Manifest.permission.ACCESS_COARSE_LOCATION},
                        REQUEST_LOCATION_PERMISSION
                );
            }
            viewModel.buildTravelPlan(getString(R.string.default_departure_city), insight, false);
            return;
        }

        try {
            android.location.Location location = locationService.getBestLocation();
            if (location == null) {
                viewModel.buildTravelPlan(getString(R.string.default_departure_city), insight, false);
                return;
            }

            String city = locationService.resolveCityName(location.getLatitude(), location.getLongitude(), getString(R.string.default_departure_city));
            viewModel.buildTravelPlan(city, insight, true);
        } catch (Exception exception) {
            viewModel.buildTravelPlan(getString(R.string.default_departure_city), insight, false);
        }
    }

    private void showPlannerDatePicker() {
        DatePickerDialog dialog = new DatePickerDialog(
                this,
                (view, year, month, dayOfMonth) -> {
                    plannerCalendar.set(Calendar.YEAR, year);
                    plannerCalendar.set(Calendar.MONTH, month);
                    plannerCalendar.set(Calendar.DAY_OF_MONTH, dayOfMonth);
                    updatePlannerLabels();
                },
                plannerCalendar.get(Calendar.YEAR),
                plannerCalendar.get(Calendar.MONTH),
                plannerCalendar.get(Calendar.DAY_OF_MONTH)
        );
        dialog.show();
    }

    private void showPlannerTimePicker() {
        TimePickerDialog dialog = new TimePickerDialog(
                this,
                (view, hourOfDay, minute) -> {
                    plannerCalendar.set(Calendar.HOUR_OF_DAY, hourOfDay);
                    plannerCalendar.set(Calendar.MINUTE, minute);
                    plannerCalendar.set(Calendar.SECOND, 0);
                    plannerCalendar.set(Calendar.MILLISECOND, 0);
                    updatePlannerLabels();
                },
                plannerCalendar.get(Calendar.HOUR_OF_DAY),
                plannerCalendar.get(Calendar.MINUTE),
                true
        );
        dialog.show();
    }

    private void scheduleReminderFromPlanner() {
        String title = resolveReminderTitle();
        if (title == null) {
            return;
        }

        if (plannerCalendar.getTimeInMillis() <= System.currentTimeMillis()) {
            toast("Выберите будущую дату и время");
            return;
        }

        if (needsNotificationPermission()) {
            ActivityCompat.requestPermissions(this, new String[]{Manifest.permission.POST_NOTIFICATIONS}, REQUEST_NOTIFICATION_PERMISSION);
            toast("Повторите сохранение после выдачи разрешения на уведомления");
            return;
        }

        long reminderId = saveReminderCard(title, plannerCalendar.getTimeInMillis());
        ReminderEntry reminder = new ReminderEntry(reminderId, title, plannerCalendar.getTimeInMillis());
        reminderScheduler.scheduleReminder(title, plannerCalendar.getTimeInMillis());
        reminderTitleInput.setText("");
        renderReminderEntry(reminder);
        toast("Напоминание запланировано");
    }

    private void loadSavedReminders() {
        reminderAdapter.submitList(userDataStore.loadReminders());
    }

    private void refreshSavedReminders() {
        reminderAdapter.submitList(userDataStore.loadReminders());
    }

    private long saveReminderCard(String title, long timeMillis) {
        return userDataStore.saveReminder(title, timeMillis);
    }

    private void renderReminderEntry(ReminderEntry reminder) {
        reminderAdapter.addItem(reminder);
    }

    private void deleteReminderEntry(ReminderEntry reminder) {
        reminderScheduler.cancelReminder(reminder.getTitle(), reminder.getTimeMillis());
        userDataStore.deleteReminder(reminder.getId());
        reminderAdapter.submitList(userDataStore.loadReminders());
        toast("Напоминание удалено");
    }

    private void showReminderEditorDialog(ReminderEntry reminder) {
        View dialogView = LayoutInflater.from(this).inflate(R.layout.dialog_reminder_editor, null);
        TextInputEditText titleInput = dialogView.findViewById(R.id.reminderEditorTitleInput);
        View dateButton = dialogView.findViewById(R.id.reminderEditorDateButton);
        View timeButton = dialogView.findViewById(R.id.reminderEditorTimeButton);
        TextView dateText = dialogView.findViewById(R.id.reminderEditorDateText);
        TextView timeText = dialogView.findViewById(R.id.reminderEditorTimeText);

        Calendar editCalendar = Calendar.getInstance();
        editCalendar.setTimeInMillis(reminder.getTimeMillis());
        titleInput.setText(reminder.getTitle());
        updateReminderEditorLabels(editCalendar, dateText, timeText);

        dateButton.setOnClickListener(v -> showDatePicker(editCalendar, dateText, timeText));
        timeButton.setOnClickListener(v -> showTimePicker(editCalendar, dateText, timeText));

        new MaterialAlertDialogBuilder(this)
                .setTitle("Редактировать напоминание")
                .setView(dialogView)
                .setPositiveButton(R.string.save_changes, (dialog, which) -> {
                    String newTitle = titleInput.getText() == null ? "" : titleInput.getText().toString().trim();
                    if (TextUtils.isEmpty(newTitle)) {
                        toast("Введите текст напоминания");
                        return;
                    }
                    long newTime = editCalendar.getTimeInMillis();
                    if (newTime <= System.currentTimeMillis()) {
                        toast("Выберите будущую дату и время");
                        return;
                    }
                    reminderScheduler.cancelReminder(reminder.getTitle(), reminder.getTimeMillis());
                    userDataStore.updateReminder(reminder.getId(), newTitle, newTime);
                    reminderScheduler.scheduleReminder(newTitle, newTime);
                    refreshSavedReminders();
                    toast("Напоминание обновлено");
                })
                .setNegativeButton(R.string.cancel_action, null)
                .show();
    }

    private void showDatePicker(Calendar calendar, TextView dateText, TextView timeText) {
        DatePickerDialog dialog = new DatePickerDialog(
                this,
                (view, year, month, dayOfMonth) -> {
                    calendar.set(Calendar.YEAR, year);
                    calendar.set(Calendar.MONTH, month);
                    calendar.set(Calendar.DAY_OF_MONTH, dayOfMonth);
                    updateReminderEditorLabels(calendar, dateText, timeText);
                },
                calendar.get(Calendar.YEAR),
                calendar.get(Calendar.MONTH),
                calendar.get(Calendar.DAY_OF_MONTH)
        );
        dialog.show();
    }

    private void showTimePicker(Calendar calendar, TextView dateText, TextView timeText) {
        TimePickerDialog dialog = new TimePickerDialog(
                this,
                (view, hourOfDay, minute) -> {
                    calendar.set(Calendar.HOUR_OF_DAY, hourOfDay);
                    calendar.set(Calendar.MINUTE, minute);
                    calendar.set(Calendar.SECOND, 0);
                    calendar.set(Calendar.MILLISECOND, 0);
                    updateReminderEditorLabels(calendar, dateText, timeText);
                },
                calendar.get(Calendar.HOUR_OF_DAY),
                calendar.get(Calendar.MINUTE),
                true
        );
        dialog.show();
    }

    private void updateReminderEditorLabels(Calendar calendar, TextView dateText, TextView timeText) {
        dateText.setText("Дата: " + formatDate(calendar.getTimeInMillis()));
        timeText.setText("Время: " + formatTime(calendar.getTimeInMillis()));
    }

    private String formatDate(long dateMillis) {
        return android.text.format.DateFormat.format("dd.MM.yyyy", dateMillis).toString();
    }

    private String formatTime(long dateMillis) {
        return android.text.format.DateFormat.format("HH:mm", dateMillis).toString();
    }

    private String resolveReminderTitle() {
        String title = safeText(reminderTitleInput);
        if (!TextUtils.isEmpty(title)) {
            return title;
        }
        if (lastInsight != null && !TextUtils.isEmpty(lastInsight.getOriginalText())) {
            return "Напоминание: " + lastInsight.getOriginalText();
        }
        toast("Введите текст напоминания");
        return null;
    }

    private boolean needsNotificationPermission() {
        return Build.VERSION.SDK_INT >= Build.VERSION_CODES.TIRAMISU
                && ActivityCompat.checkSelfPermission(this, Manifest.permission.POST_NOTIFICATIONS) != PackageManager.PERMISSION_GRANTED;
    }

    private void saveCommand() {
        String title = safeText(commandTitleInput);
        String phrase = safeText(commandPhraseInput);
        List<String> actions = collectSelectedCommandActions();
        if (TextUtils.isEmpty(title) || TextUtils.isEmpty(phrase) || actions.isEmpty()) {
            toast("Заполните название, текст и добавьте хотя бы один шаг");
            return;
        }

        viewModel.saveCommand(title, phrase, actions, selectedCommandTrigger);
        QuickCommand saved = viewModel.getCommands().getValue() == null || viewModel.getCommands().getValue().isEmpty()
                ? null
                : viewModel.getCommands().getValue().get(0);
        if (saved != null) {
            syncCommandSchedule(saved);
        }
        commandTitleInput.setText("");
        commandPhraseInput.setText("");
        resetCommandActionSelection();
        toast("Команда сохранена");
    }

    private void executeCommand(QuickCommand command) {
        executeCommand(command, null, () -> toast("Автоматизация выполнена"));
    }

    private void executeCommand(
            @Nullable QuickCommand command,
            @Nullable Map<String, Object> inheritedVariables,
            @Nullable Runnable onComplete
    ) {
        if (command == null) {
            return;
        }
        HashMap<String, Object> variables = new HashMap<>();
        variables.putAll(sharedCommandVariables);
        if (inheritedVariables != null) {
            variables.putAll(inheritedVariables);
        }
        String resolvedTitle = resolveTemplate(command.getTitle(), variables);
        String resolvedPhrase = resolveTemplate(command.getPhrase(), variables);
        noteInput.setText(resolvedPhrase);
        variables.put("command_id", command.getId());
        variables.put("command_title", resolvedTitle);
        variables.put("title", resolvedTitle);
        variables.put("phrase", resolvedPhrase);
        variables.put("note", resolvedPhrase);
        variables.put("city", lastInsight != null ? lastInsight.getDestinationCity() : "");
        variables.put("current_date", new SimpleDateFormat("yyyy-MM-dd", Locale.getDefault()).format(new Date()));
        variables.put("current_time", new SimpleDateFormat("HH:mm", Locale.getDefault()).format(new Date()));
        variables.put("current_datetime", new SimpleDateFormat("yyyy-MM-dd HH:mm", Locale.getDefault()).format(new Date()));
        executeCommandSteps(command, command.getSteps(), 0, variables, () -> {
            persistCommandContext(command, variables);
            if (onComplete != null) {
                onComplete.run();
            }
        });
    }

    private void executeCommandSteps(
            QuickCommand command,
            List<AutomationStep> steps,
            int index,
            Map<String, Object> variables,
            @Nullable Runnable onComplete
    ) {
        if (index >= steps.size()) {
            if (onComplete != null) {
                onComplete.run();
            }
            return;
        }

        AutomationStep step = steps.get(index);
        switch (step.getType()) {
            case AutomationStep.TYPE_ACTION:
                executeCommandAction(command, step.getActionId(), variables);
                automationHandler.post(() -> executeCommandSteps(command, steps, index + 1, variables, onComplete));
                break;
            case AutomationStep.TYPE_WAIT:
                automationHandler.postDelayed(
                        () -> executeCommandSteps(command, steps, index + 1, variables, onComplete),
                        Math.max(0L, step.getWaitMillis())
                );
                break;
            case AutomationStep.TYPE_SET_VARIABLE:
                variables.put(step.getVariableName(), parseTypedValue(step.getVariableType(), resolveTemplate(step.getTemplate(), variables)));
                executeCommandSteps(command, steps, index + 1, variables, onComplete);
                break;
            case AutomationStep.TYPE_TEMPLATE_TEXT:
                String rendered = resolveTemplate(step.getTemplate(), variables);
                noteInput.setText(rendered);
                variables.put("note", rendered);
                toast(rendered);
                executeCommandSteps(command, steps, index + 1, variables, onComplete);
                break;
            case AutomationStep.TYPE_IF_BLOCK:
                List<AutomationStep> branch = evaluateCondition(step, variables) ? step.getThenSteps() : step.getElseSteps();
                executeNestedBranch(command, branch, variables, () -> executeCommandSteps(command, steps, index + 1, variables, onComplete));
                break;
            case AutomationStep.TYPE_REPEAT:
                executeRepeat(command, step, variables, () -> executeCommandSteps(command, steps, index + 1, variables, onComplete));
                break;
            case AutomationStep.TYPE_OPEN_APP:
                launchPackage(step.getTargetPackage());
                executeCommandSteps(command, steps, index + 1, variables, onComplete);
                break;
            case AutomationStep.TYPE_SHARE_TO_APP:
                shareToPackage(step.getTargetPackage(), resolveTemplate(step.getTemplate(), variables));
                executeCommandSteps(command, steps, index + 1, variables, onComplete);
                break;
            case AutomationStep.TYPE_RUN_COMMAND:
                QuickCommand linkedCommand = viewModel.findCommandById(step.getTargetPackage());
                if (linkedCommand != null) {
                    executeCommand(linkedCommand, new HashMap<>(variables),
                            () -> executeCommandSteps(command, steps, index + 1, variables, onComplete));
                } else {
                    toast("Не удалось найти связанный сценарий");
                    executeCommandSteps(command, steps, index + 1, variables, onComplete);
                }
                break;
            default:
                executeCommandSteps(command, steps, index + 1, variables, onComplete);
                break;
        }
    }

    private void executeNestedBranch(
            QuickCommand command,
            @Nullable List<AutomationStep> branch,
            Map<String, Object> variables,
            Runnable onComplete
    ) {
        if (branch == null || branch.isEmpty()) {
            onComplete.run();
            return;
        }
        executeCommandSteps(command, branch, 0, new HashMap<>(variables), onComplete);
    }

    private void executeRepeat(
            QuickCommand command,
            AutomationStep step,
            Map<String, Object> variables,
            Runnable onComplete
    ) {
        int repeatCount = Math.max(0, step.getRepeatCount());
        List<AutomationStep> repeatSteps = step.getRepeatSteps();
        if (repeatCount == 0 || repeatSteps == null || repeatSteps.isEmpty()) {
            onComplete.run();
            return;
        }
        executeRepeatIteration(command, repeatSteps, repeatCount, variables, onComplete);
    }

    private void executeRepeatIteration(
            QuickCommand command,
            List<AutomationStep> repeatSteps,
            int remainingRuns,
            Map<String, Object> variables,
            Runnable onComplete
    ) {
        if (remainingRuns <= 0) {
            onComplete.run();
            return;
        }
        executeCommandSteps(
                command,
                repeatSteps,
                0,
                new HashMap<>(variables),
                () -> executeRepeatIteration(command, repeatSteps, remainingRuns - 1, variables, onComplete)
        );
    }

    private void executeCommandAction(QuickCommand command, String actionId, Map<String, Object> variables) {
        String phrase = resolveTemplate(command.getPhrase(), variables);
        variables.put("last_action", actionId);
        switch (actionId) {
            case CommandAction.ANALYZE_NOTE:
            case CommandAction.SHOW_WEATHER:
            case CommandAction.SHOW_TRAVEL:
                viewModel.analyzeCommandPhrase(phrase);
                variables.put("note", phrase);
                break;
            case CommandAction.PREPARE_REMINDER:
                reminderTitleInput.setText(phrase);
                sectionController.show(R.id.nav_planner);
                break;
            case CommandAction.OPEN_NEWS:
                openWebSearch("последние новости " + phrase);
                break;
            case CommandAction.SEARCH_TRANSPORT:
                openWebSearch("маршрут транспорт билеты " + phrase);
                break;
            case CommandAction.SEARCH_ANSWER:
                openWebSearch("ответ на вопрос " + phrase);
                break;
            case CommandAction.OPEN_CAMERA:
                launchIntent(new Intent(MediaStore.ACTION_IMAGE_CAPTURE));
                break;
            case CommandAction.OPEN_CALENDAR:
                Intent calendarIntent = new Intent(Intent.ACTION_INSERT).setData(CalendarContract.Events.CONTENT_URI);
                calendarIntent.putExtra(CalendarContract.Events.TITLE, resolveTemplate(command.getTitle(), variables));
                calendarIntent.putExtra(CalendarContract.Events.DESCRIPTION, phrase);
                launchIntent(calendarIntent);
                break;
            case CommandAction.OPEN_MUSIC:
                Intent musicIntent = Intent.makeMainSelectorActivity(Intent.ACTION_MAIN, Intent.CATEGORY_APP_MUSIC);
                launchIntent(musicIntent);
                break;
            case CommandAction.START_TIMER:
                Intent timerIntent = new Intent(AlarmClock.ACTION_SET_TIMER);
                timerIntent.putExtra(AlarmClock.EXTRA_LENGTH, 5 * 60);
                timerIntent.putExtra(AlarmClock.EXTRA_MESSAGE, resolveTemplate(command.getTitle(), variables));
                launchIntent(timerIntent);
                break;
            case CommandAction.OPEN_WIFI_SETTINGS:
                launchIntent(new Intent(Settings.ACTION_WIFI_SETTINGS));
                break;
            case CommandAction.OPEN_VPN_SETTINGS:
                launchIntent(new Intent(Settings.ACTION_VPN_SETTINGS));
                break;
            case CommandAction.OPEN_FILES:
                Intent filesIntent = new Intent(Intent.ACTION_OPEN_DOCUMENT);
                filesIntent.addCategory(Intent.CATEGORY_OPENABLE);
                filesIntent.setType("*/*");
                launchIntent(filesIntent);
                break;
            default:
                break;
        }
    }

    private String resolveTemplate(String template, Map<String, Object> variables) {
        if (template == null) {
            return "";
        }
        String resolved = template;
        for (Map.Entry<String, Object> entry : variables.entrySet()) {
            resolved = resolved.replace("{" + entry.getKey() + "}", entry.getValue() == null ? "" : String.valueOf(entry.getValue()));
        }
        if (lastInsight != null) {
            resolved = resolved.replace("{destination}", lastInsight.getDestinationCity() == null ? "" : lastInsight.getDestinationCity());
            resolved = resolved.replace("{travel_date}", lastInsight.getTravelDate() == null ? "" : String.valueOf(lastInsight.getTravelDate()));
        }
        return resolved;
    }

    private void persistCommandContext(QuickCommand command, Map<String, Object> variables) {
        sharedCommandVariables.putAll(variables);
        sharedCommandVariables.put("last_command_id", command.getId());
        sharedCommandVariables.put("last_command_title", valueOrEmpty(variables.get("title")));
        sharedCommandVariables.put("last_command_phrase", valueOrEmpty(variables.get("phrase")));
        sharedCommandVariables.put("last_note", valueOrEmpty(variables.get("note")));
        sharedCommandVariables.put("last_city", valueOrEmpty(variables.get("city")));
        sharedCommandVariables.put("last_action", valueOrEmpty(variables.get("last_action")));
        if (lastInsight != null) {
            sharedCommandVariables.put("last_destination", valueOrEmpty(lastInsight.getDestinationCity()));
            sharedCommandVariables.put("last_travel_date", lastInsight.getTravelDate() == null ? "" : String.valueOf(lastInsight.getTravelDate()));
        }
        if (lastTravelPlan != null) {
            sharedCommandVariables.put("last_travel_plan", valueOrEmpty(lastTravelPlan.getPresentation()));
        }
    }

    private String valueOrEmpty(@Nullable Object value) {
        return value == null ? "" : String.valueOf(value);
    }

    private Object parseTypedValue(String variableType, String value) {
        if (AutomationStep.VAR_DATE.equals(variableType)) {
            return normalizeDate(value);
        }
        if (AutomationStep.VAR_TIME.equals(variableType)) {
            return normalizeTime(value);
        }
        if (AutomationStep.VAR_NUMBER.equals(variableType)) {
            try {
                return Double.parseDouble(value);
            } catch (Exception ignored) {
                return 0d;
            }
        }
        if (AutomationStep.VAR_BOOLEAN.equals(variableType)) {
            return "true".equalsIgnoreCase(value) || "1".equals(value) || "yes".equalsIgnoreCase(value);
        }
        return value;
    }

    private boolean evaluateCondition(AutomationStep step, Map<String, Object> variables) {
        boolean primary = evaluateSingleCondition(
                step.getVariableName(),
                step.getComparisonOperator(),
                step.getCompareValue(),
                variables
        );
        if (!step.hasSecondaryCondition()) {
            return primary;
        }
        boolean secondary = evaluateSingleCondition(
                step.getSecondaryVariableName(),
                step.getSecondaryComparisonOperator(),
                step.getSecondaryCompareValue(),
                variables
        );
        if (AutomationStep.LOGIC_OR.equals(step.getLogicOperator())) {
            return primary || secondary;
        }
        return primary && secondary;
    }

    private boolean evaluateSingleCondition(
            String variableName,
            String operator,
            String rawCompareValue,
            Map<String, Object> variables
    ) {
        Object rawValue = variables.get(variableName);
        String compareValue = rawCompareValue == null ? "" : resolveTemplate(rawCompareValue, variables);
        if (AutomationStep.OP_IS_TRUE.equals(operator)) {
            return Boolean.TRUE.equals(parseTypedValue(AutomationStep.VAR_BOOLEAN, String.valueOf(rawValue)));
        }
        if (AutomationStep.OP_IS_FALSE.equals(operator)) {
            return !Boolean.TRUE.equals(parseTypedValue(AutomationStep.VAR_BOOLEAN, String.valueOf(rawValue)));
        }
        if (rawValue == null) {
            return false;
        }
        String value = String.valueOf(rawValue);
        switch (operator) {
            case AutomationStep.OP_EQUALS:
                return value.equals(compareValue);
            case AutomationStep.OP_NOT_EQUALS:
                return !value.equals(compareValue);
            case AutomationStep.OP_GREATER:
                return compareValues(value, compareValue) > 0;
            case AutomationStep.OP_LESS:
                return compareValues(value, compareValue) < 0;
            case AutomationStep.OP_CONTAINS:
            default:
                return value.toLowerCase(Locale.getDefault()).contains(compareValue.toLowerCase(Locale.getDefault()));
        }
    }

    private int compareValues(String left, String right) {
        Double leftNumber = tryParseDouble(left);
        Double rightNumber = tryParseDouble(right);
        if (leftNumber != null && rightNumber != null) {
            return Double.compare(leftNumber, rightNumber);
        }
        return left.compareToIgnoreCase(right);
    }

    private double parseDouble(String value) {
        try {
            return Double.parseDouble(value);
        } catch (Exception ignored) {
            return 0d;
        }
    }

    @Nullable
    private Double tryParseDouble(String value) {
        try {
            return Double.parseDouble(value);
        } catch (Exception ignored) {
            return null;
        }
    }

    private String normalizeDate(String value) {
        if (TextUtils.isEmpty(value)) {
            return new SimpleDateFormat("yyyy-MM-dd", Locale.getDefault()).format(new Date());
        }
        return value;
    }

    private String normalizeTime(String value) {
        if (TextUtils.isEmpty(value)) {
            return new SimpleDateFormat("HH:mm", Locale.getDefault()).format(new Date());
        }
        return value;
    }

    private List<String> collectSelectedCommandActions() {
        return new ArrayList<>(commandBuilderActions);
    }

    private void resetCommandActionSelection() {
        commandBuilderActions.clear();
        setSelectedCommandTrigger(CommandTrigger.MANUAL);
        syncCommandActionChips();
        renderCommandBuilderSteps();
    }

    private void toggleCommandAction(String actionId) {
        if (commandBuilderActions.contains(actionId)) {
            commandBuilderActions.remove(actionId);
        } else {
            commandBuilderActions.add(actionId);
        }
        syncCommandActionChips();
        renderCommandBuilderSteps();
    }

    private void moveCommandAction(int from, int to) {
        if (from < 0 || to < 0 || from >= commandBuilderActions.size() || to >= commandBuilderActions.size()) {
            return;
        }
        String action = commandBuilderActions.remove(from);
        commandBuilderActions.add(to, action);
        renderCommandBuilderSteps();
    }

    private void removeCommandActionAt(int position) {
        if (position < 0 || position >= commandBuilderActions.size()) {
            return;
        }
        commandBuilderActions.remove(position);
        syncCommandActionChips();
        renderCommandBuilderSteps();
    }

    private void renderCommandBuilderSteps() {
        commandStepsContainer.removeAllViews();
        LayoutInflater inflater = LayoutInflater.from(this);
        for (int i = 0; i < commandBuilderActions.size(); i++) {
            final int position = i;
            String actionId = commandBuilderActions.get(i);
            View view = inflater.inflate(R.layout.item_command_step, commandStepsContainer, false);
            ((TextView) view.findViewById(R.id.stepIndexView)).setText(String.valueOf(i + 1));
            ((TextView) view.findViewById(R.id.stepTitleView)).setText(CommandAction.labelFor(actionId));
            ((TextView) view.findViewById(R.id.stepSubtitleView)).setText(CommandAction.descriptionFor(actionId));
            view.findViewById(R.id.editStepButton).setVisibility(View.GONE);
            View upButton = view.findViewById(R.id.moveStepUpButton);
            View downButton = view.findViewById(R.id.moveStepDownButton);
            upButton.setEnabled(i > 0);
            upButton.setAlpha(i > 0 ? 1f : 0.35f);
            downButton.setEnabled(i < commandBuilderActions.size() - 1);
            downButton.setAlpha(i < commandBuilderActions.size() - 1 ? 1f : 0.35f);
            upButton.setOnClickListener(v -> moveCommandAction(position, position - 1));
            downButton.setOnClickListener(v -> moveCommandAction(position, position + 1));
            view.findViewById(R.id.removeStepButton).setOnClickListener(v -> removeCommandActionAt(position));
            commandStepsContainer.addView(view);
        }
        if (commandBuilderActions.isEmpty()) {
            TextView emptyView = new TextView(this);
            emptyView.setText(R.string.command_chain_hint);
            emptyView.setTextColor(getColor(R.color.textSecondary));
            emptyView.setTextSize(13f);
            commandStepsContainer.addView(emptyView);
        }
    }

    private void syncCommandActionChips() {
        setChipChecked(R.id.chipAnalyzeCommand, commandBuilderActions.contains(CommandAction.ANALYZE_NOTE));
        setChipChecked(R.id.chipWeatherCommand, commandBuilderActions.contains(CommandAction.SHOW_WEATHER));
        setChipChecked(R.id.chipTravelCommand, commandBuilderActions.contains(CommandAction.SHOW_TRAVEL));
        setChipChecked(R.id.chipReminderCommand, commandBuilderActions.contains(CommandAction.PREPARE_REMINDER));
        setChipChecked(R.id.chipCameraCommand, commandBuilderActions.contains(CommandAction.OPEN_CAMERA));
        setChipChecked(R.id.chipCalendarCommand, commandBuilderActions.contains(CommandAction.OPEN_CALENDAR));
        setChipChecked(R.id.chipMusicCommand, commandBuilderActions.contains(CommandAction.OPEN_MUSIC));
        setChipChecked(R.id.chipTimerCommand, commandBuilderActions.contains(CommandAction.START_TIMER));
        setChipChecked(R.id.chipWifiCommand, commandBuilderActions.contains(CommandAction.OPEN_WIFI_SETTINGS));
        setChipChecked(R.id.chipTriggerManual, CommandTrigger.MANUAL.equals(selectedCommandTrigger));
        setChipChecked(R.id.chipTriggerAppStart, CommandTrigger.APP_START.equals(selectedCommandTrigger));
        setChipChecked(R.id.chipTriggerCharging, CommandTrigger.CHARGING.equals(selectedCommandTrigger));
    }

    private void setChipChecked(int chipId, boolean checked) {
        Chip chip = findViewById(chipId);
        if (chip != null) {
            chip.setChecked(checked);
        }
    }

    private void deleteNoteFromUi(String note) {
        viewModel.deleteNote(note);
        removeFolderMapping(note);
        if (note.equals(safeText(noteInput))) {
            noteInput.setText("");
        }
        toast(getString(R.string.note_deleted));
    }

    private void deleteCommandFromUi(QuickCommand command) {
        AutomationScheduler.cancel(this, command);
        viewModel.deleteCommand(command);
        toast(getString(R.string.command_deleted));
    }

    private void setSelectedCommandTrigger(String triggerId) {
        selectedCommandTrigger = triggerId;
        syncCommandActionChips();
    }

    private void runTriggeredCommands(String triggerId) {
        List<QuickCommand> commands = viewModel.getCommands().getValue();
        if (commands == null || commands.isEmpty()) {
            return;
        }
        for (QuickCommand command : commands) {
            if (triggerId.equals(command.getTriggerId())) {
                executeCommand(command);
            }
        }
    }

    private void handlePendingAutomationIntent() {
        if (TextUtils.isEmpty(pendingAutomationCommandId)) {
            return;
        }
        QuickCommand command = viewModel.findCommandById(pendingAutomationCommandId);
        if (command != null) {
            executeCommand(command);
            pendingAutomationCommandId = null;
        }
    }

    private void syncCommandSchedules(@Nullable List<QuickCommand> commands) {
        if (commands == null) {
            return;
        }
        for (QuickCommand command : commands) {
            syncCommandSchedule(command);
        }
    }

    private void syncCommandSchedule(QuickCommand command) {
        if (CommandTrigger.TIME_ONCE.equals(command.getTriggerId())
                || CommandTrigger.DAILY_SCHEDULE.equals(command.getTriggerId())
                || CommandTrigger.WEEKLY_SCHEDULE.equals(command.getTriggerId())) {
            AutomationScheduler.schedule(this, command);
        } else {
            AutomationScheduler.cancel(this, command);
        }
    }

    private void openAutomationEditor(@Nullable QuickCommand command) {
        Intent intent = new Intent(this, AutomationEditorActivity.class);
        if (command != null) {
            try {
                intent.putExtra(AutomationEditorActivity.EXTRA_COMMAND_JSON, AutomationJsonMapper.toJsonString(command));
            } catch (JSONException ignored) {
                toast("Не удалось открыть редактор");
                return;
            }
        }
        automationEditorLauncher.launch(intent);
    }

    private void launchIntent(Intent intent) {
        try {
            if (intent.resolveActivity(getPackageManager()) != null) {
                startActivity(intent);
            } else {
                toast("Действие недоступно на этом устройстве");
            }
        } catch (Exception exception) {
            toast("Не удалось выполнить действие");
        }
    }

    private void launchPackage(String packageName) {
        if (TextUtils.isEmpty(packageName)) {
            toast("Приложение не выбрано");
            return;
        }
        Intent launchIntent = getPackageManager().getLaunchIntentForPackage(packageName);
        if (launchIntent == null) {
            toast("Не удалось открыть приложение");
            return;
        }
        launchIntent.addFlags(Intent.FLAG_ACTIVITY_NEW_TASK);
        launchIntent(launchIntent);
    }

    private void shareToPackage(String packageName, String text) {
        if (TextUtils.isEmpty(packageName)) {
            toast("Приложение не выбрано");
            return;
        }
        Intent sendIntent = new Intent(Intent.ACTION_SEND);
        sendIntent.setType("text/plain");
        sendIntent.setPackage(packageName);
        sendIntent.putExtra(Intent.EXTRA_TEXT, text);
        launchIntent(sendIntent);
    }

    private void openCurrentTravelSearch() {
        if (lastTravelPlan == null || TextUtils.isEmpty(lastTravelPlan.getSearchQuery())) {
            toast("Сначала разберите заметку с поездкой");
            return;
        }
        openWebSearch(lastTravelPlan.getSearchQuery());
    }

    private void openWebSearch(String query) {
        String effectiveQuery = TextUtils.isEmpty(query) ? "поиск информации" : query;
        Uri uri = Uri.parse("https://yandex.ru/search/?text=" + Uri.encode(effectiveQuery));
        startActivity(new Intent(Intent.ACTION_VIEW, uri));
    }

    private void updatePlannerLabels() {
        plannerDateText.setText(new SimpleDateFormat("dd MMMM yyyy", Locale.getDefault()).format(plannerCalendar.getTime()));
        plannerTimeText.setText(new SimpleDateFormat("HH:mm", Locale.getDefault()).format(plannerCalendar.getTime()));
    }

    private String formatReminderDate(long dateMillis) {
        return new SimpleDateFormat("dd MMM yyyy, HH:mm", Locale.getDefault()).format(dateMillis);
    }

    private boolean hasLocationPermission() {
        return ActivityCompat.checkSelfPermission(this, Manifest.permission.ACCESS_FINE_LOCATION) == PackageManager.PERMISSION_GRANTED
                || ActivityCompat.checkSelfPermission(this, Manifest.permission.ACCESS_COARSE_LOCATION) == PackageManager.PERMISSION_GRANTED;
    }

    private String safeText(TextInputEditText editText) {
        return editText.getText() == null ? "" : editText.getText().toString().trim();
    }

    private void toast(String text) {
        Toast.makeText(this, text, Toast.LENGTH_SHORT).show();
    }

    @Override
    protected void onStart() {
        super.onStart();
        registerReceiver(chargingReceiver, new IntentFilter(Intent.ACTION_POWER_CONNECTED));
    }

    @Override
    protected void onStop() {
        super.onStop();
        try {
            unregisterReceiver(chargingReceiver);
        } catch (IllegalArgumentException ignored) {
        }
    }

    @Override
    protected void onNewIntent(Intent intent) {
        super.onNewIntent(intent);
        setIntent(intent);
        pendingAutomationCommandId = intent.getStringExtra(AutomationReceiver.EXTRA_COMMAND_ID);
        handlePendingAutomationIntent();
    }

    @Override
    public void onRequestPermissionsResult(int requestCode, @NonNull String[] permissions, @NonNull int[] grantResults) {
        super.onRequestPermissionsResult(requestCode, permissions, grantResults);
        if (requestCode == REQUEST_LOCATION_PERMISSION) {
            if (hasLocationPermission()) {
                if (locationWeatherRequested) {
                    locationWeatherRequested = false;
                    requestCurrentLocationWeather();
                }
                if (travelPlanLocationRequested && lastInsight != null) {
                    travelPlanLocationRequested = false;
                    requestTravelPlanForInsight(lastInsight, false);
                }
            } else if (travelPlanLocationRequested && lastInsight != null) {
                travelPlanLocationRequested = false;
                requestTravelPlanForInsight(lastInsight, false);
            }
        }
    }
}
