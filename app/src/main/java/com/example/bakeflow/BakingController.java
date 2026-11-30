package com.example.bakeflow;

import java.util.ArrayList;
import java.util.Collections;
import java.util.EnumMap;
import java.util.EnumSet;
import java.util.List;
import java.util.Map;
import java.util.Set;

/**
 * Control layer: the Moore machine M = (Q, Sigma, Delta, delta, lambda, q0).
 *
 * <ul>
 *   <li>Q = {@link State}, Sigma = {@link Input}, Delta = {@link Output}</li>
 *   <li>delta: the 20 transitions of Table 4. Every other (state, input) pair
 *       is a self-loop: the input is ignored and the state does not change.</li>
 *   <li>lambda: the outputs of Table 1. They depend only on the current state.</li>
 *   <li>q0 = Idle, F = {Done}.</li>
 * </ul>
 *
 * The class holds the current state and a step-by-step trace. It knows nothing
 * about the console or the screen: the input layer feeds it {@link Input}s and
 * the output layer (or the W3 interface) listens for {@link Step}s.
 */
public final class BakingController {

    /** Called after every input, so an output layer or GUI can redraw. */
    public interface Listener {
        void onStep(Step step);

        void onRestart(State initial);
    }

    public static final State INITIAL_STATE = State.IDLE;
    public static final Set<State> FINAL_STATES = Collections.unmodifiableSet(EnumSet.of(State.DONE));

    private static final Map<State, Map<Input, State>> DELTA = new EnumMap<State, Map<Input, State>>(State.class);
    private static final Map<State, Set<Output>> LAMBDA = new EnumMap<State, Set<Output>>(State.class);

    static {
        for (State q : State.values()) {
            DELTA.put(q, new EnumMap<Input, State>(Input.class));
        }

        // delta: the 20 transitions of Table 4.
        // Normal cycle.
        transition(State.IDLE, Input.START, State.PREHEAT);
        transition(State.PREHEAT, Input.TEMP_REACHED, State.MIX);
        transition(State.MIX, Input.TIMER_DONE, State.KNEAD);
        transition(State.KNEAD, Input.TIMER_DONE, State.PROOF);
        transition(State.PROOF, Input.DOUGH_READY, State.BAKE);
        transition(State.BAKE, Input.TIMER_DONE, State.COOL);
        transition(State.COOL, Input.TIMER_DONE, State.DONE);

        // stop returns to Idle from every state inside the stop zone.
        State[] stopZone = {
            State.PREHEAT, State.MIX, State.KNEAD, State.PROOF,
            State.BAKE, State.COOL, State.DONE, State.PAUSED, State.DOOR_CLOSED
        };
        for (State q : stopZone) {
            transition(q, Input.STOP, State.IDLE);
        }

        // Door interlock (only during Bake).
        transition(State.BAKE, Input.DOOR_OPEN, State.PAUSED);
        transition(State.PAUSED, Input.DOOR_CLOSE, State.DOOR_CLOSED);
        transition(State.DOOR_CLOSED, Input.RESUME, State.BAKE);
        transition(State.DOOR_CLOSED, Input.START, State.BAKE);
        transition(State.DOOR_CLOSED, Input.DOOR_OPEN, State.PAUSED);

        // Overheat fault with cool-down lockout (only during Bake).
        transition(State.BAKE, Input.OVERHEAT, State.EMERGENCY);
        transition(State.EMERGENCY, Input.TEMP_SAFE, State.SAFE_TO_RESET);
        transition(State.SAFE_TO_RESET, Input.RESET, State.IDLE);

        // lambda: the outputs of Table 1.
        output(State.IDLE);
        output(State.PREHEAT, Output.HEATER);
        output(State.MIX, Output.MOTOR);
        output(State.KNEAD, Output.MOTOR);
        output(State.PROOF, Output.WARMER);
        output(State.BAKE, Output.HEATER);
        output(State.COOL, Output.FAN);
        output(State.DONE, Output.BUZZER);
        output(State.PAUSED);
        output(State.DOOR_CLOSED);
        output(State.EMERGENCY, Output.ALARM);
        output(State.SAFE_TO_RESET, Output.ALARM);
    }

    private static void transition(State from, Input input, State to) {
        if (DELTA.get(from).put(input, to) != null) {
            throw new IllegalStateException("Duplicate transition for " + from + ", " + input);
        }
    }

    private static void output(State q, Output... devices) {
        Set<Output> set = EnumSet.noneOf(Output.class);
        Collections.addAll(set, devices);
        LAMBDA.put(q, Collections.unmodifiableSet(set));
    }

    /** delta(q, a). An input with no entry in Table 4 leaves the state unchanged. */
    public static State delta(State q, Input a) {
        State next = DELTA.get(q).get(a);
        return next == null ? q : next;
    }

    /** lambda(q): the devices that are on in state q. */
    public static Set<Output> lambda(State q) {
        return LAMBDA.get(q);
    }

    /** True when (q, a) is one of the 20 transitions; false when Table 4 marks it with the empty set. */
    public static boolean hasTransition(State q, Input a) {
        return DELTA.get(q).containsKey(a);
    }

    /** Number of real transitions (20). The other pairs (90) are self-loops. */
    public static int transitionCount() {
        int n = 0;
        for (Map<Input, State> row : DELTA.values()) {
            n += row.size();
        }
        return n;
    }

    private State current = INITIAL_STATE;
    private final List<Step> trace = new ArrayList<Step>();
    private final List<Listener> listeners = new ArrayList<Listener>();

    public State getState() {
        return current;
    }

    /** lambda of the current state. */
    public Set<Output> getOutputs() {
        return lambda(current);
    }

    /** True when the controller is in a final state (Done). */
    public boolean isAccepting() {
        return FINAL_STATES.contains(current);
    }

    public List<Step> getTrace() {
        return Collections.unmodifiableList(trace);
    }

    public void addListener(Listener listener) {
        listeners.add(listener);
    }

    public void removeListener(Listener listener) {
        listeners.remove(listener);
    }

    /** Reads one input: applies delta, records the step and notifies the listeners. */
    public Step apply(Input input) {
        if (input == null) {
            throw new IllegalArgumentException("input must not be null");
        }
        State from = current;
        State to = delta(from, input);
        Step step = new Step(trace.size() + 1, from, input, to, lambda(to), !hasTransition(from, input));
        current = to;
        trace.add(step);
        for (Listener l : listeners) {
            l.onStep(step);
        }
        return step;
    }

    /** Reads several inputs in order, one at a time. */
    public List<Step> run(List<Input> inputs) {
        List<Step> steps = new ArrayList<Step>();
        for (Input in : inputs) {
            steps.add(apply(in));
        }
        return steps;
    }

    /** Puts the machine back in q0 and clears the trace (a new simulation run, not the reset input). */
    public void restart() {
        current = INITIAL_STATE;
        trace.clear();
        for (Listener l : listeners) {
            l.onRestart(current);
        }
    }
}
