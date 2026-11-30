package com.example.bakeflow;

import java.util.Collections;
import java.util.EnumSet;
import java.util.Set;

/**
 * One line of the trace: the controller was in {@code from}, read
 * {@code input}, moved to {@code to}, and now shows {@code outputs} = lambda(to).
 * {@code ignored} is true when Table 4 marks the pair with the empty set,
 * that is, a self-loop where nothing changes.
 */
public final class Step {
    private final int number;
    private final State from;
    private final Input input;
    private final State to;
    private final Set<Output> outputs;
    private final boolean ignored;

    public Step(int number, State from, Input input, State to, Set<Output> outputs, boolean ignored) {
        this.number = number;
        this.from = from;
        this.input = input;
        this.to = to;
        this.outputs = outputs.isEmpty()
                ? Collections.<Output>emptySet()
                : Collections.unmodifiableSet(EnumSet.copyOf(outputs));
        this.ignored = ignored;
    }

    public int number() {
        return number;
    }

    public State from() {
        return from;
    }

    public Input input() {
        return input;
    }

    public State to() {
        return to;
    }

    public Set<Output> outputs() {
        return outputs;
    }

    public boolean ignored() {
        return ignored;
    }

    @Override
    public String toString() {
        return number + ". " + from + " --" + input + "--> " + to + (ignored ? " (ignored)" : "");
    }
}
