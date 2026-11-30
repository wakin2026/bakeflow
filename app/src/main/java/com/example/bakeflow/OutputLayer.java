package com.example.bakeflow;

import java.io.PrintStream;
import java.util.List;
import java.util.Set;

/**
 * Output layer: shows the current state and which devices are on, that is,
 * lambda of the current state, plus the step-by-step trace.
 *
 * This version prints text to the console. The W3 interface can listen to
 * the controller the same way and draw the screens instead.
 */
public final class OutputLayer implements BakingController.Listener {

    private final PrintStream out;

    public OutputLayer(PrintStream out) {
        this.out = out;
    }

    @Override
    public void onStep(Step step) {
        out.println(formatStep(step));
        out.println("   " + deviceBoard(step.outputs()));
        if (BakingController.FINAL_STATES.contains(step.to()) && !step.ignored()) {
            out.println("   Cycle complete: the machine is in the final state " + step.to() + ".");
        }
    }

    @Override
    public void onRestart(State initial) {
        out.println("Restarted in " + initial + ".");
        out.println("   " + deviceBoard(BakingController.lambda(initial)));
    }

    /** Prints the current state and its outputs. */
    public void showState(BakingController controller) {
        out.println("State: " + controller.getState() + "   Outputs: " + formatOutputs(controller.getOutputs()));
        out.println("   " + deviceBoard(controller.getOutputs()));
    }

    /** Prints the whole trace as a table. */
    public void showTrace(List<Step> trace) {
        if (trace.isEmpty()) {
            out.println("(no inputs yet)");
            return;
        }
        out.println(String.format("%-4s %-18s %-18s %-18s %s", "#", "From", "Input", "To", "Outputs"));
        for (Step s : trace) {
            out.println(String.format("%-4d %-18s %-18s %-18s %s%s",
                    s.number(), s.from(), s.input(), s.to(), formatOutputs(s.outputs()),
                    s.ignored() ? "   (ignored)" : ""));
        }
    }

    /** "2. q1 Preheat --temp_reached (t)--> q2 Mix", with "(ignored, no change)" for self-loops. */
    public static String formatStep(Step s) {
        String line = s.number() + ". " + s.from() + " --" + s.input() + "--> " + s.to();
        return s.ignored() ? line + "   (ignored, no change)" : line;
    }

    /** "{heater}" or "{} (all off)". */
    public static String formatOutputs(Set<Output> outputs) {
        if (outputs.isEmpty()) {
            return "{} (all off)";
        }
        StringBuilder sb = new StringBuilder("{");
        boolean first = true;
        for (Output o : outputs) {
            if (!first) {
                sb.append(", ");
            }
            sb.append(o.label());
            first = false;
        }
        return sb.append('}').toString();
    }

    /** One indicator per device: "[HEATER ON] [motor off] ...". */
    public static String deviceBoard(Set<Output> outputs) {
        StringBuilder sb = new StringBuilder();
        for (Output o : Output.values()) {
            if (sb.length() > 0) {
                sb.append(' ');
            }
            if (outputs.contains(o)) {
                sb.append('[').append(o.label().toUpperCase()).append(" ON]");
            } else {
                sb.append('[').append(o.label()).append(" off]");
            }
        }
        return sb.toString();
    }
}
