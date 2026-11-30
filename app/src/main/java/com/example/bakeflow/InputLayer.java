package com.example.bakeflow;

import java.util.ArrayList;
import java.util.List;

/**
 * Input layer: collects user commands and simulated sensor signals and turns
 * them into {@link Input} symbols for the control layer.
 *
 * Accepted forms (case-insensitive):
 * <ul>
 *   <li>an input name: {@code temp_reached}</li>
 *   <li>a JFLAP code: {@code t}</li>
 *   <li>several of either, separated by spaces or commas: {@code start t d}</li>
 *   <li>a JFLAP string: {@code stddgdd}</li>
 * </ul>
 */
public final class InputLayer {

    private InputLayer() {
    }

    /** Parses one input name or JFLAP code. */
    public static Input parseOne(String token) {
        String t = token.trim();
        Input byName = Input.fromLabel(t);
        if (byName != null) {
            return byName;
        }
        if (t.length() == 1) {
            Input byCode = Input.fromCode(t.charAt(0));
            if (byCode != null) {
                return byCode;
            }
        }
        throw new IllegalArgumentException("Unknown input \"" + t + "\". " + validInputsHint());
    }

    /** Parses a whole line into inputs, in order. An empty line gives an empty list. */
    public static List<Input> parse(String line) {
        List<Input> result = new ArrayList<Input>();
        String trimmed = line == null ? "" : line.trim();
        if (trimmed.isEmpty()) {
            return result;
        }
        for (String token : trimmed.split("[\\s,]+")) {
            if (Input.fromLabel(token) == null && token.length() > 1 && isJflapString(token)) {
                result.addAll(parseJflapString(token));
            } else {
                result.add(parseOne(token));
            }
        }
        return result;
    }

    /** Parses a JFLAP string such as "stddgdd". */
    public static List<Input> parseJflapString(String s) {
        List<Input> result = new ArrayList<Input>();
        for (char c : s.trim().toCharArray()) {
            Input in = Input.fromCode(c);
            if (in == null) {
                throw new IllegalArgumentException("Unknown JFLAP code '" + c + "'. " + validInputsHint());
            }
            result.add(in);
        }
        return result;
    }

    /** Turns inputs back into a JFLAP string: [start, temp_reached] gives "st". */
    public static String toJflapString(List<Input> inputs) {
        StringBuilder sb = new StringBuilder();
        for (Input in : inputs) {
            sb.append(in.code());
        }
        return sb.toString();
    }

    private static boolean isJflapString(String s) {
        for (char c : s.toCharArray()) {
            if (Input.fromCode(c) == null) {
                return false;
            }
        }
        return true;
    }

    /**
     * Simulated sensors: the signal the hardware would send when the current
     * stage finishes normally, or null when the state waits for the user
     * (Idle, Done, Paused, Door Closed, Safe to Reset).
     *
     * Time and temperature are outside the automaton (Section IV of the
     * proposal), so this stands in for the timers, the thermometer and the
     * dough sensor. Faults (door_open, overheat) are never simulated here;
     * the user triggers them on purpose.
     */
    public static Input simulateSensor(State q) {
        switch (q) {
            case PREHEAT:
                return Input.TEMP_REACHED;
            case MIX:
            case KNEAD:
            case BAKE:
            case COOL:
                return Input.TIMER_DONE;
            case PROOF:
                return Input.DOUGH_READY;
            case EMERGENCY:
                return Input.TEMP_SAFE;
            default:
                return null;
        }
    }

    /** One line listing every input with its code, for help and error messages. */
    public static String validInputsHint() {
        StringBuilder sb = new StringBuilder("Valid inputs: ");
        Input[] all = Input.values();
        for (int i = 0; i < all.length; i++) {
            if (i > 0) {
                sb.append(", ");
            }
            sb.append(all[i]);
        }
        return sb.append('.').toString();
    }
}
