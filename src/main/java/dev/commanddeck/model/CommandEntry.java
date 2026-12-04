package dev.commanddeck.model;

import java.util.ArrayList;
import java.util.List;
import java.util.UUID;

public final class CommandEntry {
    public String id = UUID.randomUUID().toString();
    public String name = "Новая команда";
    public String category = "Общее";
    public String template = "";
    public int keyCode = -1;
    public boolean dangerous = false;
    public List<CommandParameter> parameters = new ArrayList<>();

    public CommandEntry() {}

    public CommandEntry(String name, String category, String template) {
        this.name = name;
        this.category = category;
        this.template = template;
    }
}