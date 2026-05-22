package com.example.sm.viewmodel;

import androidx.lifecycle.LiveData;
import androidx.lifecycle.MutableLiveData;
import androidx.lifecycle.ViewModel;

import com.example.sm.model.ParsedInsight;
import com.example.sm.model.QuickCommand;
import com.example.sm.model.TravelPlanResult;
import com.example.sm.model.WeatherResult;
import com.example.sm.model.WeatherUiState;
import com.example.sm.parser.NoteParser;
import com.example.sm.model.CommandAction;
import com.example.sm.model.CommandTrigger;
import com.example.sm.repository.CommandRepository;
import com.example.sm.repository.NotesRepository;
import com.example.sm.repository.TravelPlannerRepository;
import com.example.sm.repository.WeatherRepository;

import java.util.ArrayList;
import java.util.List;
import java.util.concurrent.ExecutorService;
import java.util.concurrent.Executors;

public class MainViewModel extends ViewModel {

    private final NotesRepository notesRepository;
    private final CommandRepository commandRepository;
    private final WeatherRepository weatherRepository;
    private final TravelPlannerRepository travelPlannerRepository;
    private final ExecutorService executor = Executors.newSingleThreadExecutor();

    private final MutableLiveData<List<String>> notes = new MutableLiveData<>(new ArrayList<>());
    private final MutableLiveData<List<QuickCommand>> commands = new MutableLiveData<>(new ArrayList<>());
    private final MutableLiveData<ParsedInsight> parsedInsight = new MutableLiveData<>();
    private final MutableLiveData<TravelPlanResult> travelPlan = new MutableLiveData<>();
    private final MutableLiveData<WeatherUiState> insightWeatherState = new MutableLiveData<>();
    private final MutableLiveData<WeatherUiState> locationWeatherState = new MutableLiveData<>();
    private final MutableLiveData<Boolean> commandExecuted = new MutableLiveData<>(false);

    public MainViewModel(
            NotesRepository notesRepository,
            CommandRepository commandRepository,
            WeatherRepository weatherRepository,
            TravelPlannerRepository travelPlannerRepository
    ) {
        this.notesRepository = notesRepository;
        this.commandRepository = commandRepository;
        this.weatherRepository = weatherRepository;
        this.travelPlannerRepository = travelPlannerRepository;
    }

    public LiveData<List<String>> getNotes() {
        return notes;
    }

    public LiveData<List<QuickCommand>> getCommands() {
        return commands;
    }

    public LiveData<ParsedInsight> getParsedInsight() {
        return parsedInsight;
    }

    public LiveData<TravelPlanResult> getTravelPlan() {
        return travelPlan;
    }

    public LiveData<WeatherUiState> getInsightWeatherState() {
        return insightWeatherState;
    }

    public LiveData<WeatherUiState> getLocationWeatherState() {
        return locationWeatherState;
    }

    public LiveData<Boolean> getCommandExecuted() {
        return commandExecuted;
    }

    public void loadInitialData() {
        notes.setValue(new ArrayList<>(notesRepository.loadNotes()));
        commands.setValue(new ArrayList<>(commandRepository.loadCommands()));
    }

    public void analyzeNote(String text) {
        analyzeNoteInternal(text, false);
    }

    public void savePlainNote(String text) {
        saveNoteIfNeeded(text);
    }

    public void analyzeCommandPhrase(String phrase) {
        analyzeNoteInternal(phrase, true);
    }

    private void analyzeNoteInternal(String text, boolean fromCommand) {
        ParsedInsight insight = NoteParser.parse(text);
        parsedInsight.setValue(insight);
        saveNoteIfNeeded(text);

        if (insight.hasDestinationCity()) {
            insightWeatherState.setValue(WeatherUiState.loading());
            executor.execute(() -> {
                try {
                    WeatherResult result = weatherRepository.getWeatherForCity(insight.getDestinationCity(), insight.getTravelDate());
                    insightWeatherState.postValue(WeatherUiState.success(result.getPresentation()));
                } catch (Exception exception) {
                    insightWeatherState.postValue(WeatherUiState.error(exception.getMessage()));
                }
            });
        } else {
            insightWeatherState.setValue(WeatherUiState.error("NO_CITY"));
        }

        if (fromCommand) {
            commandExecuted.setValue(true);
        }
    }

    public void loadWeatherForCurrentLocation(double latitude, double longitude, String city) {
        locationWeatherState.setValue(WeatherUiState.loading());
        executor.execute(() -> {
            try {
                WeatherResult result = weatherRepository.getWeatherForCoordinates(latitude, longitude, city);
                locationWeatherState.postValue(WeatherUiState.success(result.getPresentation()));
            } catch (Exception exception) {
                locationWeatherState.postValue(WeatherUiState.error(exception.getMessage()));
            }
        });
    }

    public void saveCommand(String title, String phrase, List<String> actionIds, String triggerId) {
        ArrayList<QuickCommand> updated = new ArrayList<>(commands.getValue() == null ? new ArrayList<>() : commands.getValue());
        updated.add(0, new QuickCommand(title, phrase, actionIds, triggerId));
        commandRepository.saveCommands(updated);
        commands.setValue(updated);
    }

    public void saveCommand(QuickCommand command) {
        ArrayList<QuickCommand> updated = new ArrayList<>(commands.getValue() == null ? new ArrayList<>() : commands.getValue());
        updated.add(0, command);
        commandRepository.saveCommands(updated);
        commands.setValue(updated);
    }

    public void upsertCommand(QuickCommand command) {
        ArrayList<QuickCommand> current = new ArrayList<>(commands.getValue() == null ? new ArrayList<>() : commands.getValue());
        int index = findCommandIndex(current, command.getId());
        if (index >= 0) {
            current.set(index, command);
        } else {
            current.add(0, command);
        }
        commandRepository.saveCommands(current);
        commands.setValue(current);
    }

    public void buildTravelPlan(String from, ParsedInsight insight, boolean preciseLocation) {
        if (insight == null || !insight.hasDestinationCity()) {
            travelPlan.setValue(new TravelPlanResult("Как только в заметке появится направление поездки, здесь появятся варианты маршрута.", ""));
            return;
        }
        travelPlan.setValue(travelPlannerRepository.buildPlan(from, insight.getDestinationCity(), insight.getTravelDate(), preciseLocation));
    }

    public void updateNote(String oldText, String newText) {
        ArrayList<String> current = new ArrayList<>(notes.getValue() == null ? new ArrayList<>() : notes.getValue());
        int index = current.indexOf(oldText);
        if (index < 0) {
            return;
        }

        current.remove(oldText);
        if (!current.contains(newText)) {
            current.add(index, newText);
        } else {
            current.add(index, oldText);
            return;
        }

        notesRepository.saveNotes(current);
        notes.setValue(current);
    }

    public void deleteNote(String text) {
        ArrayList<String> current = new ArrayList<>(notes.getValue() == null ? new ArrayList<>() : notes.getValue());
        if (!current.remove(text)) {
            return;
        }
        notesRepository.saveNotes(current);
        notes.setValue(current);
    }

    public void restoreNote(String text, int position) {
        ArrayList<String> current = new ArrayList<>(notes.getValue() == null ? new ArrayList<>() : notes.getValue());
        int safePosition = Math.max(0, Math.min(position, current.size()));
        current.add(safePosition, text);
        notesRepository.saveNotes(current);
        notes.setValue(current);
    }

    public void reorderNotes(List<String> orderedNotes) {
        notesRepository.saveNotes(orderedNotes);
        notes.setValue(new ArrayList<>(orderedNotes));
    }

    public void updateCommand(QuickCommand oldCommand, String newTitle, String newPhrase) {
        ArrayList<QuickCommand> current = new ArrayList<>(commands.getValue() == null ? new ArrayList<>() : commands.getValue());
        int index = current.indexOf(oldCommand);
        if (index < 0) {
            return;
        }
        current.set(index, new QuickCommand(newTitle, newPhrase, oldCommand.getActionIds(), oldCommand.getTriggerId()));
        commandRepository.saveCommands(current);
        commands.setValue(current);
    }

    public QuickCommand findCommandById(String commandId) {
        List<QuickCommand> current = commands.getValue();
        if (current == null || commandId == null) {
            return null;
        }
        for (QuickCommand command : current) {
            if (commandId.equals(command.getId())) {
                return command;
            }
        }
        return null;
    }

    public void deleteCommand(QuickCommand command) {
        ArrayList<QuickCommand> current = new ArrayList<>(commands.getValue() == null ? new ArrayList<>() : commands.getValue());
        if (!current.remove(command)) {
            return;
        }
        commandRepository.saveCommands(current);
        commands.setValue(current);
    }

    public void restoreCommand(QuickCommand command, int position) {
        ArrayList<QuickCommand> current = new ArrayList<>(commands.getValue() == null ? new ArrayList<>() : commands.getValue());
        int safePosition = Math.max(0, Math.min(position, current.size()));
        current.add(safePosition, command);
        commandRepository.saveCommands(current);
        commands.setValue(current);
    }

    public void reorderCommands(List<QuickCommand> orderedCommands) {
        commandRepository.saveCommands(orderedCommands);
        commands.setValue(new ArrayList<>(orderedCommands));
    }

    public void consumeCommandExecuted() {
        commandExecuted.setValue(false);
    }

    private void saveNoteIfNeeded(String text) {
        ArrayList<String> current = new ArrayList<>(notes.getValue() == null ? new ArrayList<>() : notes.getValue());
        if (current.contains(text)) {
            return;
        }
        current.add(0, text);
        notesRepository.saveNotes(current);
        notes.setValue(current);
    }

    private int findCommandIndex(List<QuickCommand> commands, String commandId) {
        for (int i = 0; i < commands.size(); i++) {
            if (commandId != null && commandId.equals(commands.get(i).getId())) {
                return i;
            }
        }
        return -1;
    }

    @Override
    protected void onCleared() {
        super.onCleared();
        executor.shutdownNow();
    }
}
