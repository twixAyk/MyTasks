package com.example.sm.repository.impl;

import android.content.Context;

import com.example.sm.data.UserDataStore;
import com.example.sm.model.QuickCommand;
import com.example.sm.repository.CommandRepository;

import java.util.List;

public class SharedPrefsCommandRepository implements CommandRepository {

    private final UserDataStore userDataStore;

    public SharedPrefsCommandRepository(Context context) {
        this.userDataStore = new UserDataStore(context);
    }

    @Override
    public List<QuickCommand> loadCommands() {
        return userDataStore.loadCommands();
    }

    @Override
    public void saveCommands(List<QuickCommand> commands) {
        userDataStore.saveCommands(commands);
    }
}
