package com.example.bakeflow;

/**
 * Delta (the output alphabet): the six devices the controller can switch on
 * (Table 3 of the proposal). lambda(q) is a set of these.
 */
public enum Output {
    HEATER("heater"),
    MOTOR("motor"),
    WARMER("warmer"),
    FAN("fan"),
    BUZZER("buzzer"),
    ALARM("alarm");

    private final String label;

    Output(String label) {
        this.label = label;
    }

    public String label() {
        return label;
    }

    @Override
    public String toString() {
        return label;
    }
}
