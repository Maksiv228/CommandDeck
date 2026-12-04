package dev.commanddeck.model;

public final class CommandParameter {
    public String name = "";
    public String label = "";
    public String defaultValue = "";
    public String lastValue = "";
    public String hint = "";
    public boolean required = true;

    public CommandParameter() {}

    public CommandParameter(String name, String label, String defaultValue, String hint, boolean required) {
        this.name = name;
        this.label = label;
        this.defaultValue = defaultValue;
        this.lastValue = defaultValue;
        this.hint = hint;
        this.required = required;
    }
}
