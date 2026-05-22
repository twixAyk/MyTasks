package com.example.sm.repository;

import com.example.sm.model.QuickCommand;

import java.util.List;

public interface CommandRepository {
    List<QuickCommand> loadCommands();
    void saveCommands(List<QuickCommand> commands);
}
