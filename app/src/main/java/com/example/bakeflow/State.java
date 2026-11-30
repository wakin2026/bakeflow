package com.example.bakeflow;

/**
 * Q: the 11 states of the baking controller (Table 1 of the proposal).
 *
 * Each state carries only its symbol and name. The behavior that belongs to
 * the automaton, the transition function (delta) and the output function
 * (lambda), lives in {@link BakingController}, the control layer.
 */
public enum State {
    IDLE("q0", "Idle"),
    PREHEAT("q1", "Preheat"),
    MIX("q2", "Mix"),
    KNEAD("q3", "Knead"),
    PROOF("q4", "Proof"),
    BAKE("q5", "Bake"),
    COOL("q6", "Cool"),
    DONE("q7", "Done"),
    PAUSED("qp", "Paused"),
    DOOR_CLOSED("qdc", "Door Closed"),
    EMERGENCY("qe", "Emergency"),
    SAFE_TO_RESET("qs", "Safe to Reset");

    private final String symbol;
    private final String label;

    State(String symbol, String label) {
        this.symbol = symbol;
        this.label = label;
    }

    /** The state's symbol, for example "q5". */
    public String symbol() {
        return symbol;
    }

    /** The state's name, for example "Bake". */
    public String label() {
        return label;
    }

    @Override
    public String toString() {
        return symbol + " " + label;
    }
}
