package com.example.sm.viewmodel;

import androidx.annotation.NonNull;
import androidx.lifecycle.ViewModel;
import androidx.lifecycle.ViewModelProvider;

import com.example.sm.repository.CommandRepository;
import com.example.sm.repository.NotesRepository;
import com.example.sm.repository.TravelPlannerRepository;
import com.example.sm.repository.WeatherRepository;

public class MainViewModelFactory implements ViewModelProvider.Factory {

    private final NotesRepository notesRepository;
    private final CommandRepository commandRepository;
    private final WeatherRepository weatherRepository;
    private final TravelPlannerRepository travelPlannerRepository;

    public MainViewModelFactory(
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

    @NonNull
    @Override
    @SuppressWarnings("unchecked")
    public <T extends ViewModel> T create(@NonNull Class<T> modelClass) {
        if (modelClass.isAssignableFrom(MainViewModel.class)) {
            return (T) new MainViewModel(notesRepository, commandRepository, weatherRepository, travelPlannerRepository);
        }
        throw new IllegalArgumentException("Unknown ViewModel class: " + modelClass.getName());
    }
}
