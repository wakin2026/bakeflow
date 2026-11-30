package com.example.bakeflow;

/**
 * Sigma: the 10 input symbols (Table 2 of the proposal), each with its
 * one-letter JFLAP code.
 *
 * start, stop and reset are user commands. The other seven are sensor
 * signals, which this project simulates.
 */
public enum Input {
    START("start", 's', true),
    STOP("stop", 'x', true),
    RESET("reset", 'r', true),
    TEMP_REACHED("temp_reached", 't', false),
    TIMER_DONE("timer_done", 'd', false),
    DOUGH_READY("dough_ready", 'g', false),
    DOOR_OPEN("door_open", 'o', false),
    DOOR_CLOSE("door_close", 'c', false),
    OVERHEAT("overheat", 'h', false),
    TEMP_SAFE("temp_safe", 'k', false),
    RESUME("resume", 'u', true);

    private final String label;
    private final char code;
    private final boolean command;

    Input(String label, char code, boolean command) {
        this.label = label;
        this.code = code;
        this.command = command;
    }

    /** The input's name, for example "temp_reached". */
    public String label() {
        return label;
    }

    /** The one-letter JFLAP code, for example 't'. */
    public char code() {
        return code;
    }

    /** True for user commands (start, stop, reset), false for sensor signals. */
    public boolean isCommand() {
        return command;
    }

    /** Returns the input with this JFLAP code, or null if there is none. */
    public static Input fromCode(char c) {
        char lower = Character.toLowerCase(c);
        for (Input in : values()) {
            if (in.code == lower) {
                return in;
            }
        }
        return null;
    }

    /** Returns the input with this name (case-insensitive), or null if there is none. */
    public static Input fromLabel(String name) {
        for (Input in : values()) {
            if (in.label.equalsIgnoreCase(name)) {
                return in;
            }
        }
        return null;
    }

    @Override
    public String toString() {
        return label + " (" + code + ")";
    }
}
