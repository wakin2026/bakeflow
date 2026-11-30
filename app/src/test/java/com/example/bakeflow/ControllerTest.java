package com.example.bakeflow;

import org.junit.Test;
import static org.junit.Assert.assertTrue;

import java.util.ArrayList;
import java.util.EnumSet;
import java.util.List;
import java.util.Set;

/**
 * Self-check for the three layers.
 *
 * Table 4 is typed in again below as a grid, separately from the code in
 * BakingController, so a typo in either one shows up as a failure.
 */
public final class ControllerTest {

    // Columns in Table 4 order:   s     x     r     t     d     g     o     c     h     k     u
    private static final String[][] TABLE_4 = {
        /* q0 Idle          */ {"q1", "-",  "-",  "-",  "-",  "-",  "-",  "-",  "-",  "-",  "-"},
        /* q1 Preheat       */ {"-",  "q0", "-",  "q2", "-",  "-",  "-",  "-",  "-",  "-",  "-"},
        /* q2 Mix           */ {"-",  "q0", "-",  "-",  "q3", "-",  "-",  "-",  "-",  "-",  "-"},
        /* q3 Knead         */ {"-",  "q0", "-",  "-",  "q4", "-",  "-",  "-",  "-",  "-",  "-"},
        /* q4 Proof         */ {"-",  "q0", "-",  "-",  "-",  "q5", "-",  "-",  "-",  "-",  "-"},
        /* q5 Bake          */ {"-",  "q0", "-",  "-",  "q6", "-",  "qp", "-",  "qe", "-",  "-"},
        /* q6 Cool          */ {"-",  "q0", "-",  "-",  "q7", "-",  "-",  "-",  "-",  "-",  "-"},
        /* q7 Done          */ {"-",  "q0", "-",  "-",  "-",  "-",  "-",  "-",  "-",  "-",  "-"},
        /* qp Paused        */ {"-",  "q0", "-",  "-",  "-",  "-",  "-",  "qdc","-",  "-",  "-"},
        /* qdc Door Closed  */ {"q5", "q0", "-",  "-",  "-",  "-",  "qp", "-",  "-",  "-",  "q5"},
        /* qe Emergency     */ {"-",  "-",  "-",  "-",  "-",  "-",  "-",  "-",  "-",  "qs", "-"},
        /* qs Safe to Reset */ {"-",  "-",  "q0", "-",  "-",  "-",  "-",  "-",  "-",  "-",  "-"},
    };

    private static int passed = 0;
    private static final List<String> failures = new ArrayList<String>();

    @Test
    public void runAllAutomatonTests() {
        passed = 0;
        failures.clear();

        checkTable4();
        checkLambda();
        checkSequences();
        checkInputLayer();
        checkTrace();

        System.out.println(passed + " checks passed, " + failures.size() + " failed.");
        for (String f : failures) {
            System.err.println("FAIL: " + f);
        }
        assertTrue("Failures detected: " + failures, failures.isEmpty());
    }

    /** All 132 state-input pairs against Table 4. */
    private static void checkTable4() {
        State[] states = State.values();
        Input[] inputs = Input.values();
        int transitions = 0;
        int selfLoops = 0;
        for (int i = 0; i < states.length; i++) {
            for (int j = 0; j < inputs.length; j++) {
                String cell = TABLE_4[i][j];
                State expected = cell.equals("-") ? states[i] : bySymbol(cell);
                State actual = BakingController.delta(states[i], inputs[j]);
                check(expected == actual, "delta(" + states[i] + ", " + inputs[j] + ") = " + actual
                        + ", Table 4 says " + expected);
                check(BakingController.hasTransition(states[i], inputs[j]) == !cell.equals("-"),
                        "hasTransition(" + states[i] + ", " + inputs[j] + ")");
                if (cell.equals("-")) {
                    selfLoops++;
                } else {
                    transitions++;
                }
            }
        }
        check(transitions == 24, "Table 4 has " + transitions + " transitions, expected 24");
        check(selfLoops == 108, "Table 4 has " + selfLoops + " self-loops, expected 108");
        check(BakingController.transitionCount() == 24,
                "controller has " + BakingController.transitionCount() + " transitions, expected 24");
        System.out.println("Table 4: checked " + (transitions + selfLoops) + " pairs ("
                + transitions + " transitions, " + selfLoops + " self-loops).");
    }

    /** Outputs of every state against Table 1. */
    private static void checkLambda() {
        expectOutputs(State.IDLE);
        expectOutputs(State.PREHEAT, Output.HEATER);
        expectOutputs(State.MIX, Output.MOTOR);
        expectOutputs(State.KNEAD, Output.MOTOR);
        expectOutputs(State.PROOF, Output.WARMER);
        expectOutputs(State.BAKE, Output.HEATER);
        expectOutputs(State.COOL, Output.FAN);
        expectOutputs(State.DONE, Output.BUZZER);
        expectOutputs(State.PAUSED);
        expectOutputs(State.DOOR_CLOSED);
        expectOutputs(State.EMERGENCY, Output.ALARM);
        expectOutputs(State.SAFE_TO_RESET, Output.ALARM);
        check(BakingController.INITIAL_STATE == State.IDLE, "q0 is Idle");
        check(BakingController.FINAL_STATES.equals(EnumSet.of(State.DONE)), "F = {q7 Done}");
        System.out.println("Table 1: checked lambda for all 12 states.");
    }

    /** The test sequences listed in Section V, step 6 of the proposal. */
    private static void checkSequences() {
        expectRun("normal cycle", State.IDLE, "stddgdd", "q1 q2 q3 q4 q5 q6 q7");
        expectRun("door interruption", State.BAKE, "ocu", "qp qdc q5");
        expectRun("overheating", State.BAKE, "hrkr", "qe qe qs q0");
        expectRun("cancel", State.IDLE, "stx", "q1 q2 q0");
        expectRun("ignored timer_done in Idle", State.IDLE, "d", "q0");
        expectRun("ignored stop in Emergency", State.EMERGENCY, "x", "qe");
        expectRun("ignored reset in Emergency", State.EMERGENCY, "r", "qe");

        BakingController c = new BakingController();
        c.run(InputLayer.parseJflapString("stddgdd"));
        check(c.isAccepting(), "stddgdd is accepted");
        c.restart();
        c.run(InputLayer.parseJflapString("stx"));
        check(!c.isAccepting(), "stx is not accepted");
        System.out.println("Section V: checked the 7 example sequences.");
    }

    private static void checkInputLayer() {
        check(InputLayer.parseOne("temp_reached") == Input.TEMP_REACHED, "parse name");
        check(InputLayer.parseOne("T") == Input.TEMP_REACHED, "parse code, any case");
        check(InputLayer.parse("start t, timer_done").size() == 3, "parse mixed list");
        check(InputLayer.parse("stddgdd").size() == 7, "parse JFLAP string");
        check(InputLayer.parse("  ").isEmpty(), "parse empty line");
        check(InputLayer.toJflapString(InputLayer.parse("start temp_reached stop")).equals("stx"),
                "back to a JFLAP string");
        boolean rejected = false;
        try {
            InputLayer.parse("start bogus");
        } catch (IllegalArgumentException e) {
            rejected = true;
        }
        check(rejected, "unknown input is rejected");

        // Following the simulated sensors from Preheat reaches Done without any fault.
        BakingController c = new BakingController();
        c.apply(Input.START);
        Input sensor;
        int guard = 0;
        while ((sensor = InputLayer.simulateSensor(c.getState())) != null && guard++ < 20) {
            c.apply(sensor);
        }
        check(c.getState() == State.DONE, "simulated sensors run the cycle to Done, got " + c.getState());
        check(InputLayer.simulateSensor(State.EMERGENCY) == Input.TEMP_SAFE, "cool-down sensor in Emergency");
        System.out.println("Input layer: checked parsing and simulated sensors.");
    }

    private static void checkTrace() {
        BakingController c = new BakingController();
        final List<Step> seen = new ArrayList<Step>();
        c.addListener(new BakingController.Listener() {
            public void onStep(Step step) {
                seen.add(step);
            }

            public void onRestart(State initial) {
                seen.clear();
            }
        });
        c.run(InputLayer.parse("s d t"));
        check(c.getTrace().size() == 3, "trace has 3 steps");
        check(seen.size() == 3, "listener saw 3 steps");
        check(c.getTrace().get(1).ignored(), "timer_done in Preheat is marked ignored");
        check(!c.getTrace().get(2).ignored(), "temp_reached in Preheat is a transition");
        check(c.getTrace().get(2).outputs().equals(EnumSet.of(Output.MOTOR)), "step 3 shows {motor}");
        c.restart();
        check(c.getState() == State.IDLE && c.getTrace().isEmpty() && seen.isEmpty(), "restart clears");
        System.out.println("Control layer: checked the trace and listeners.");
    }

    private static void expectRun(String name, State start, String jflap, String expectedStates) {
        String[] expected = expectedStates.split(" ");
        State q = start;
        List<Input> inputs = InputLayer.parseJflapString(jflap);
        for (int i = 0; i < inputs.size(); i++) {
            q = BakingController.delta(q, inputs.get(i));
            check(q.symbol().equals(expected[i]), name + " [" + jflap + "] step " + (i + 1)
                    + ": got " + q + ", expected " + expected[i]);
        }
    }

    private static void expectOutputs(State q, Output... devices) {
        Set<Output> expected = EnumSet.noneOf(Output.class);
        for (Output o : devices) {
            expected.add(o);
        }
        check(BakingController.lambda(q).equals(expected),
                "lambda(" + q + ") = " + BakingController.lambda(q) + ", Table 1 says " + expected);
    }

    private static State bySymbol(String symbol) {
        for (State q : State.values()) {
            if (q.symbol().equals(symbol)) {
                return q;
            }
        }
        throw new IllegalArgumentException(symbol);
    }

    private static void check(boolean ok, String what) {
        if (ok) {
            passed++;
        } else {
            failures.add(what);
        }
    }
}
