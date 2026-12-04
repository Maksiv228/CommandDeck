package dev.commanddeck.model;

import java.util.ArrayList;
import java.util.UUID;

public final class CommandProfile {
    public String id = UUID.randomUUID().toString();
    public String name = "Новый профиль";
    public ArrayList<CommandEntry> commands = new ArrayList<>();

    public CommandProfile() {}

    public CommandProfile(String name) {
        this.name = name;
    }
}
