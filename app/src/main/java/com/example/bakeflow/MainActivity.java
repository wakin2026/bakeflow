package com.example.bakeflow;

import android.graphics.Color;
import android.os.Bundle;
import android.os.CountDownTimer;
import android.text.Html;
import android.view.Gravity;
import android.view.View;
import android.view.ViewGroup;
import android.widget.HorizontalScrollView;
import android.widget.LinearLayout;
import android.widget.ScrollView;
import android.widget.TextView;
import android.widget.Toast;

import androidx.appcompat.app.AppCompatActivity;
import androidx.core.content.ContextCompat;
import androidx.core.graphics.Insets;
import androidx.core.view.ViewCompat;
import androidx.core.view.WindowCompat;
import androidx.core.view.WindowInsetsCompat;

import com.example.bakeflow.databinding.ActivityMainBinding;

import java.util.Locale;
import java.util.Set;

public class MainActivity extends AppCompatActivity implements BakingController.Listener {

    private ActivityMainBinding binding;
    private BakingController controller;
    private ScrollView consoleScrollContainer;
    private ScrollView stepLogicScrollContainer;

    private CountDownTimer stageTimer;
    private long secondsRemaining = 0;

    @Override
    protected void onCreate(Bundle savedInstanceState) {
        super.onCreate(savedInstanceState);
        lockOrientationForDeviceType();
        WindowCompat.enableEdgeToEdge(getWindow());
        binding = ActivityMainBinding.inflate(getLayoutInflater());
        setContentView(binding.getRoot());

        ViewCompat.setOnApplyWindowInsetsListener(binding.main, (v, insets) -> {
            Insets systemBars = insets.getInsets(WindowInsetsCompat.Type.systemBars());
            v.setPadding(systemBars.left, systemBars.top, systemBars.right, systemBars.bottom);
            return insets;
        });

        controller = new BakingController();
        controller.addListener(this);

        setupClickListeners();
        setupDoorOpenProcedureText();
        setupStepLogicTable();
        applyAdaptiveTextScale(binding.getRoot());
        setupPortraitLayoutIfNeeded();
        setupLandscapeFooterIfNeeded();
        updateUiForState(controller.getState(), controller.getOutputs());
    }

    private void lockOrientationForDeviceType() {
        int smallestWidthDp = getResources().getConfiguration().smallestScreenWidthDp;
        setRequestedOrientation(smallestWidthDp >= 600
                ? android.content.pm.ActivityInfo.SCREEN_ORIENTATION_LANDSCAPE
                : android.content.pm.ActivityInfo.SCREEN_ORIENTATION_PORTRAIT);
    }

    /**
     * Scales UI text with the available tablet/window width while keeping
     * Android's user-selected font scale and clamping changes to a usable range.
     * The 800dp reference matches the original console layout's intended width.
     */
    private void applyAdaptiveTextScale(View view) {
        float widthScale = getResources().getConfiguration().screenWidthDp / 700f;
        float adaptiveScale = Math.max(0.9f, Math.min(1.55f, widthScale));
        applyAdaptiveTextScaleRecursively(view, adaptiveScale);
    }

    private void applyAdaptiveTextScaleRecursively(View view, float scale) {
        if (view instanceof TextView) {
            TextView textView = (TextView) view;
            float scaledDensity = getResources().getDisplayMetrics().density
                    * getResources().getConfiguration().fontScale;
            float currentSp = textView.getTextSize() / scaledDensity;
            boolean portrait = getResources().getConfiguration().orientation
                    == android.content.res.Configuration.ORIENTATION_PORTRAIT;
            boolean bold = textView.getTypeface() != null && textView.getTypeface().isBold();
            float textScale = portrait && bold ? Math.min(1f, scale * 1.1f) : scale;
            textView.setTextSize(android.util.TypedValue.COMPLEX_UNIT_SP, currentSp * textScale);
        }
        if (view instanceof ViewGroup) {
            ViewGroup group = (ViewGroup) view;
            for (int i = 0; i < group.getChildCount(); i++) {
                applyAdaptiveTextScaleRecursively(group.getChildAt(i), scale);
            }
        }
    }

    private void setupPortraitLayoutIfNeeded() {
        if (getResources().getConfiguration().orientation != android.content.res.Configuration.ORIENTATION_PORTRAIT) {
            return;
        }

        binding.tvDoorSensorValue.setTextSize(20);
        binding.tvSafetyRulesText.setTypeface(android.graphics.Typeface.create(
                binding.tvSafetyRulesText.getTypeface(), android.graphics.Typeface.BOLD));
        binding.headerBanner.setPadding(dp(12), dp(6), dp(12), dp(6));
        binding.tvHeaderTitle.setTextSize(16);
        binding.tvHeaderSubtitle.setTextSize(8);
        binding.tvHeaderSubtitle.setMaxLines(2);
        binding.containerBakingMode.setPadding(dp(10), dp(5), dp(10), dp(5));

        ViewGroup middle = binding.layoutMainMiddle;
        middle.removeView(binding.layoutConsoleTab);
        consoleScrollContainer = new ScrollView(this);
        ScrollView consoleScroll = consoleScrollContainer;
        consoleScroll.setFillViewport(false);
        consoleScroll.setClipToPadding(false);
        consoleScroll.setVerticalScrollBarEnabled(false);
        middle.addView(consoleScroll, 0, new ViewGroup.LayoutParams(
                ViewGroup.LayoutParams.MATCH_PARENT, ViewGroup.LayoutParams.MATCH_PARENT));
        consoleScroll.addView(binding.layoutConsoleTab, new ScrollView.LayoutParams(
                ViewGroup.LayoutParams.MATCH_PARENT, ViewGroup.LayoutParams.WRAP_CONTENT));

        binding.layoutConsoleTab.setOrientation(LinearLayout.VERTICAL);
        binding.layoutConsoleTab.setLayoutParams(new ScrollView.LayoutParams(
                ViewGroup.LayoutParams.MATCH_PARENT, ViewGroup.LayoutParams.WRAP_CONTENT));
        binding.statusMonitorPanel.setLayoutParams(new LinearLayout.LayoutParams(
                ViewGroup.LayoutParams.MATCH_PARENT, dp(420)));
        binding.statusMonitorContent.setLayoutParams(new LinearLayout.LayoutParams(
                ViewGroup.LayoutParams.MATCH_PARENT, 0, 1f));
        binding.safetyControlsPanel.setLayoutParams(new LinearLayout.LayoutParams(
                ViewGroup.LayoutParams.MATCH_PARENT, dp(500)));
        binding.safetyControlsContent.setLayoutParams(new LinearLayout.LayoutParams(
                ViewGroup.LayoutParams.MATCH_PARENT, 0, 1f));
        binding.stepCardsRow.setLayoutParams(new HorizontalScrollView.LayoutParams(
                ViewGroup.LayoutParams.WRAP_CONTENT, ViewGroup.LayoutParams.MATCH_PARENT));

        ViewGroup.MarginLayoutParams middleParams = (ViewGroup.MarginLayoutParams) binding.layoutMainMiddle.getLayoutParams();
        middleParams.setMargins(dp(12), middleParams.topMargin, dp(12), middleParams.bottomMargin);
        binding.layoutMainMiddle.setLayoutParams(middleParams);

        middle.removeView(binding.layoutStepLogicTab);
        stepLogicScrollContainer = new ScrollView(this);
        ScrollView logicScroll = stepLogicScrollContainer;
        logicScroll.setVisibility(View.GONE);
        logicScroll.setFillViewport(false);
        logicScroll.setClipToPadding(false);
        logicScroll.setVerticalScrollBarEnabled(false);
        middle.addView(logicScroll, 1, new ViewGroup.LayoutParams(
                ViewGroup.LayoutParams.MATCH_PARENT, ViewGroup.LayoutParams.MATCH_PARENT));
        logicScroll.addView(binding.layoutStepLogicTab, new ScrollView.LayoutParams(
                ViewGroup.LayoutParams.MATCH_PARENT, ViewGroup.LayoutParams.WRAP_CONTENT));
        binding.layoutStepLogicTab.setOrientation(LinearLayout.VERTICAL);
        binding.layoutStepLogicTab.setLayoutParams(new ScrollView.LayoutParams(
                ViewGroup.LayoutParams.MATCH_PARENT, ViewGroup.LayoutParams.WRAP_CONTENT));
        LinearLayout.LayoutParams processParams = new LinearLayout.LayoutParams(
                ViewGroup.LayoutParams.MATCH_PARENT, dp(560));
        processParams.bottomMargin = dp(12);
        binding.processTablePanel.setLayoutParams(processParams);
        binding.safetyRulesPanel.setLayoutParams(new LinearLayout.LayoutParams(
                ViewGroup.LayoutParams.MATCH_PARENT, dp(380)));
        binding.safetyRulesScroll.setLayoutParams(new LinearLayout.LayoutParams(
                ViewGroup.LayoutParams.MATCH_PARENT, 0, 1f));

        View[] cards = {binding.cardStep1, binding.cardStep2, binding.cardStep3, binding.cardStep4,
                binding.cardStep5, binding.cardStep6, binding.cardStep7, binding.cardStep8};
        for (View card : cards) {
            LinearLayout.LayoutParams params = new LinearLayout.LayoutParams(dp(128),
                    ViewGroup.LayoutParams.MATCH_PARENT);
            params.setMarginEnd(dp(5));
            card.setLayoutParams(params);
        }
    }

    private void setupLandscapeFooterIfNeeded() {
        if (getResources().getConfiguration().orientation != android.content.res.Configuration.ORIENTATION_LANDSCAPE) {
            return;
        }

        ViewGroup.LayoutParams rowParams = binding.stepsScrollView.getLayoutParams();
        rowParams.height = dp(64);
        binding.stepsScrollView.setLayoutParams(rowParams);

        binding.cardBakingSteps.setPadding(
                binding.cardBakingSteps.getPaddingLeft(),
                binding.cardBakingSteps.getPaddingTop(),
                binding.cardBakingSteps.getPaddingRight(),
                dp(18));

        View[] cards = {binding.cardStep1, binding.cardStep2, binding.cardStep3, binding.cardStep4,
                binding.cardStep5, binding.cardStep6, binding.cardStep7, binding.cardStep8};
        for (View card : cards) {
            card.setPadding(card.getPaddingLeft(), card.getPaddingTop(), card.getPaddingRight(), dp(10));
        }
    }

    private void scrollActiveStepIntoView(int activeStepNum) {
        if (getResources().getConfiguration().orientation != android.content.res.Configuration.ORIENTATION_PORTRAIT) {
            return;
        }
        HorizontalScrollView scroll = binding.stepsScrollView;
        View activeCard = new View[]{binding.cardStep1, binding.cardStep2, binding.cardStep3, binding.cardStep4,
                binding.cardStep5, binding.cardStep6, binding.cardStep7, binding.cardStep8}[activeStepNum - 1];
        scroll.post(() -> {
            int maxScroll = Math.max(0, binding.stepCardsRow.getWidth() - scroll.getWidth());
            int target;
            if (activeStepNum == 1) {
                target = 0;
            } else if (activeStepNum == 8) {
                target = maxScroll;
            } else {
                target = activeCard.getLeft() + activeCard.getWidth() / 2 - scroll.getWidth() / 2;
                target = Math.max(0, Math.min(maxScroll, target));
            }
            scroll.smoothScrollTo(target, 0);
        });
    }

    private void setupClickListeners() {
        // Tab switching
        binding.tabConsole.setOnClickListener(v -> showConsoleTab());
        binding.tabStepLogic.setOnClickListener(v -> showStepLogicTab());

        // 1. Ready Controls
        binding.btnStartBaking.setOnClickListener(v -> {
            controller.apply(Input.START);
        });

        // 2. Active Stage Controls
        binding.btnAdvanceSensor.setOnClickListener(v -> {
            Input sensor = InputLayer.simulateSensor(controller.getState());
            if (sensor != null) {
                controller.apply(sensor);
            } else if (controller.getState() == State.DONE) {
                controller.apply(Input.STOP);
            } else {
                Toast.makeText(this, "No simulated sensor for " + controller.getState().label(), Toast.LENGTH_SHORT).show();
            }
        });

        binding.btnOpenDoor.setOnClickListener(v -> {
            if (controller.getState() == State.BAKE) {
                controller.apply(Input.DOOR_OPEN);
            } else {
                Toast.makeText(this, "Door interlock is active during the Bake stage (Table 4)", Toast.LENGTH_SHORT).show();
            }
        });

        binding.btnTriggerOverheat.setOnClickListener(v -> {
            if (controller.getState() == State.BAKE) {
                controller.apply(Input.OVERHEAT);
            } else {
                Toast.makeText(this, "Overheating protection active during Bake stage (Table 4)", Toast.LENGTH_SHORT).show();
            }
        });

        binding.btnStopBaking.setOnClickListener(v -> {
            stopTimer();
            controller.apply(Input.STOP);
        });

        // 3. Door Open Paused Controls
        binding.btnCloseDoor.setOnClickListener(v -> {
            controller.apply(Input.DOOR_CLOSE);
        });

        binding.btnStopFromDoor.setOnClickListener(v -> {
            stopTimer();
            controller.apply(Input.STOP);
        });

        // 3b. Door Closed Controls
        binding.btnResumeBake.setOnClickListener(v -> {
            controller.apply(Input.RESUME);
        });

        binding.btnStopFromDoorClosed.setOnClickListener(v -> {
            stopTimer();
            controller.apply(Input.STOP);
        });

        // 4. Overheat Emergency Controls
        binding.btnSimulateCoolDown.setOnClickListener(v -> {
            if (controller.getState() == State.EMERGENCY) {
                controller.apply(Input.TEMP_SAFE);
            }
        });

        binding.btnResetEmergency.setOnClickListener(v -> {
            if (controller.getState() == State.SAFE_TO_RESET) {
                stopTimer();
                controller.apply(Input.RESET);
            } else {
                Toast.makeText(this, "RESET is locked until chamber cools below 50°C (temp_safe)", Toast.LENGTH_SHORT).show();
            }
        });
    }

    private void showConsoleTab() {
        binding.tabConsole.setBackgroundColor(ContextCompat.getColor(this, R.color.blue_navy));
        binding.tabConsoleIndicator.setBackgroundColor(ContextCompat.getColor(this, R.color.console_white));
        binding.tvTabConsoleText.setTextColor(ContextCompat.getColor(this, R.color.console_white));

        binding.tabStepLogic.setBackgroundColor(Color.TRANSPARENT);
        binding.tabStepLogicIndicator.setBackgroundColor(Color.TRANSPARENT);
        binding.tvTabStepLogicText.setTextColor(Color.parseColor("#D8E8F5"));

        binding.layoutConsoleTab.setVisibility(View.VISIBLE);
        binding.layoutStepLogicTab.setVisibility(View.GONE);
        if (consoleScrollContainer != null) consoleScrollContainer.setVisibility(View.VISIBLE);
        if (stepLogicScrollContainer != null) stepLogicScrollContainer.setVisibility(View.GONE);
    }

    private void showStepLogicTab() {
        binding.tabConsole.setBackgroundColor(Color.TRANSPARENT);
        binding.tabConsoleIndicator.setBackgroundColor(Color.TRANSPARENT);
        binding.tvTabConsoleText.setTextColor(Color.parseColor("#D8E8F5"));

        binding.tabStepLogic.setBackgroundColor(ContextCompat.getColor(this, R.color.blue_navy));
        binding.tabStepLogicIndicator.setBackgroundColor(ContextCompat.getColor(this, R.color.console_white));
        binding.tvTabStepLogicText.setTextColor(ContextCompat.getColor(this, R.color.console_white));

        binding.layoutConsoleTab.setVisibility(View.GONE);
        binding.layoutStepLogicTab.setVisibility(View.VISIBLE);
        if (consoleScrollContainer != null) consoleScrollContainer.setVisibility(View.GONE);
        if (stepLogicScrollContainer != null) stepLogicScrollContainer.setVisibility(View.VISIBLE);
    }

    @Override
    public void onStep(Step step) {
        runOnUiThread(() -> {
            if (step.ignored()) {
                Toast.makeText(this, "Input " + step.input().label() + " ignored in " + step.from().label() + " (self-loop)", Toast.LENGTH_SHORT).show();
            }
            boolean stepChanged = stepIndexFor(step.from()) != stepIndexFor(step.to());
            updateUiForState(step.to(), step.outputs());
            if (stepChanged
                    && getResources().getConfiguration().orientation == android.content.res.Configuration.ORIENTATION_PORTRAIT
                    && consoleScrollContainer != null
                    && consoleScrollContainer.getVisibility() == View.VISIBLE) {
                consoleScrollContainer.post(() -> consoleScrollContainer.smoothScrollTo(0, 0));
            }
        });
    }

    @Override
    public void onRestart(State initial) {
        runOnUiThread(() -> updateUiForState(initial, BakingController.lambda(initial)));
    }

    private void updateUiForState(State state, Set<Output> outputs) {
        // 1. Baking Mode indicator
        switch (state) {
            case PAUSED:
            case DOOR_CLOSED:
                binding.tvBakingMode.setText("BAKING MODE: PAUSED");
                binding.tvBakingMode.setTextColor(ContextCompat.getColor(this, R.color.warning_yellow_text));
                binding.containerBakingMode.setBackgroundResource(R.drawable.bg_console_hero_yellow);
                break;
            case EMERGENCY:
            case SAFE_TO_RESET:
                binding.tvBakingMode.setText("BAKING MODE: EMERGENCY STOP");
                binding.tvBakingMode.setTextColor(ContextCompat.getColor(this, R.color.alert_red_dark));
                binding.containerBakingMode.setBackgroundResource(R.drawable.bg_console_hero_red);
                break;
            default:
                binding.tvBakingMode.setText("BAKING MODE: AUTO");
                binding.tvBakingMode.setTextColor(ContextCompat.getColor(this, R.color.text_title));
                binding.containerBakingMode.setBackgroundResource(R.drawable.bg_console_box);
                break;
        }

        // 2. Door Sensor & Chamber Temp Defaults
        binding.tvDoorSensorValue.setText("CLOSED");
        binding.tvDoorSensorValue.setTextColor(ContextCompat.getColor(this, R.color.status_green));
        binding.tvDoorSensorSub.setText("[OK]");
        binding.tvDoorSensorSub.setTextColor(ContextCompat.getColor(this, R.color.status_green));

        // 3. State-Specific Layout Configuration
        switch (state) {
            case IDLE:
                stopTimer();
                setupHeroBox(false, "CURRENT STEP", "STEP 1 OF 8", "READY",
                        "Machine is ready. Press Start to begin.", R.drawable.bg_console_hero_blue);
                binding.tvStepTimerValue.setText("00:00");
                binding.tvStepTimerSub.setText("No active countdown");
                binding.tvChamberTempValue.setText("22°C");
                binding.tvChamberTempSub.setText("Room temperature");

                showRightControl(binding.rightControlsReady);
                updateBottomStepCards(1, false, false, false);
                break;

            case PREHEAT:
                setupHeroBox(false, "CURRENT STEP", "STEP 2 OF 8", "WARM UP",
                        "Heating oven to target operating temperature", R.drawable.bg_console_hero_green);
                binding.tvChamberTempValue.setText("45°C");
                binding.tvChamberTempSub.setText("Heating...");
                binding.btnAdvanceSensor.setText("Temp Reached");

                showRightControl(binding.rightControlsActive);
                startStageCountdown(180); // 03:00 timer
                updateBottomStepCards(2, false, false, false);
                break;

            case MIX:
                setupHeroBox(false, "CURRENT STEP", "STEP 3 OF 8", "MIX",
                        "Mixing ingredients together into uniform dough", R.drawable.bg_console_hero_green);
                binding.tvChamberTempValue.setText("30°C");
                binding.tvChamberTempSub.setText("Chamber ready");
                binding.btnAdvanceSensor.setText("Timer Done");

                showRightControl(binding.rightControlsActive);
                startStageCountdown(120);
                updateBottomStepCards(3, false, false, false);
                break;

            case KNEAD:
                setupHeroBox(false, "CURRENT STEP", "STEP 4 OF 8", "KNEAD",
                        "Mechanical kneading to develop gluten strands", R.drawable.bg_console_hero_green);
                binding.tvChamberTempValue.setText("32°C");
                binding.tvChamberTempSub.setText("Chamber ready");
                binding.btnAdvanceSensor.setText("Timer Done");

                showRightControl(binding.rightControlsActive);
                startStageCountdown(180);
                updateBottomStepCards(4, false, false, false);
                break;

            case PROOF:
                setupHeroBox(false, "CURRENT STEP", "STEP 5 OF 8", "LET RISE",
                        "Fermentation with gentle, steady warmth for dough rise", R.drawable.bg_console_hero_green);
                binding.tvChamberTempValue.setText("38°C");
                binding.tvChamberTempSub.setText("Gentle warmth");
                binding.btnAdvanceSensor.setText("Dough Ready");

                showRightControl(binding.rightControlsActive);
                startStageCountdown(240);
                updateBottomStepCards(5, false, false, false);
                break;

            case BAKE:
                setupHeroBox(false, "CURRENT STEP", "STEP 6 OF 8", "BAKE",
                        "Applying steady high heat for crust formation and crumb baking.", R.drawable.bg_console_hero_green);
                binding.tvChamberTempValue.setText("180°C");
                binding.tvChamberTempSub.setText("Steady high heat");
                binding.btnAdvanceSensor.setText("Timer Done");

                showRightControl(binding.rightControlsActive);
                startStageCountdown(1080); // 18:00 timer
                updateBottomStepCards(6, false, false, false);
                break;

            case COOL:
                setupHeroBox(false, "CURRENT STEP", "STEP 7 OF 8", "COOL",
                        "Cooling chamber with exhaust fan to safe handling temperature", R.drawable.bg_console_hero_green);
                binding.tvChamberTempValue.setText("60°C");
                binding.tvChamberTempSub.setText("Cooling down");
                binding.btnAdvanceSensor.setText("Timer Done");

                showRightControl(binding.rightControlsActive);
                startStageCountdown(120);
                updateBottomStepCards(7, false, false, false);
                break;

            case DONE:
                stopTimer();
                setupHeroBox(false, "CURRENT STEP", "STEP 8 OF 8", "DONE",
                        "Baking cycle complete! Chime is active. Bread is ready.", R.drawable.bg_console_hero_green);
                binding.tvStepTimerValue.setText("00:00");
                binding.tvStepTimerSub.setText("Cycle finished");
                binding.tvChamberTempValue.setText("40°C");
                binding.tvChamberTempSub.setText("Safe to unload");
                binding.btnAdvanceSensor.setText("Stop (Reset to Ready)");

                showRightControl(binding.rightControlsActive);
                updateBottomStepCards(8, false, false, false);
                break;

            case PAUSED:
                pauseTimer();
                setupHeroBox(true, "INTERRUPT STATE", "", "DOOR OPEN PAUSED",
                        "Door sensor opened during operation. All equipment stopped immediately.", R.drawable.bg_console_hero_yellow);
                binding.tvDoorSensorValue.setText("OPEN");
                binding.tvDoorSensorValue.setTextColor(ContextCompat.getColor(this, R.color.warning_yellow_text));
                binding.tvDoorSensorSub.setText("[ALERT]");
                binding.tvDoorSensorSub.setTextColor(ContextCompat.getColor(this, R.color.warning_yellow_text));

                binding.tvStepTimerSub.setText("Frozen at pause");
                binding.tvChamberTempValue.setText("180°C");
                binding.tvChamberTempSub.setText("Cooling slowly");

                showRightControl(binding.rightControlsDoorOpen);
                updateBottomStepCards(6, true, false, false);
                break;

            case DOOR_CLOSED:
                pauseTimer();
                setupHeroBox(true, "INTERRUPT STATE", "", "DOOR CLOSED",
                        "door_close received: returning to Bake, heater back on.", R.drawable.bg_console_hero_yellow);
                binding.tvDoorSensorValue.setText("CLOSED");
                binding.tvDoorSensorValue.setTextColor(Color.parseColor("#8B6508"));
                binding.tvDoorSensorSub.setText("[OK]");
                binding.tvDoorSensorSub.setTextColor(Color.parseColor("#8B6508"));

                binding.tvStepTimerSub.setText("Frozen at pause");
                binding.tvChamberTempValue.setText("180°C");
                binding.tvChamberTempSub.setText("Cooling slowly");

                binding.tvDoorClosedAlert.setText("Door closed. Bake resumes from " + binding.tvStepTimerValue.getText() + " with the heater on.");

                showRightControl(binding.rightControlsDoorClosed);
                updateBottomStepCards(6, false, false, true);
                break;

            case EMERGENCY:
            case SAFE_TO_RESET:
                pauseTimer();
                setupHeroBox(true, "INTERRUPT STATE", "", "OVERHEAT EMERGENCY STOP",
                        "Maximum temperature exceeded. Emergency thermal cutoff engaged.", R.drawable.bg_console_hero_red);

                binding.tvStepTimerSub.setText("Frozen at pause");

                showRightControl(binding.rightControlsOverheat);
                if (state == State.EMERGENCY) {
                    binding.tvChamberTempValue.setText("265°C");
                    binding.tvChamberTempSub.setText("Critical thermal fault");
                    binding.btnSimulateCoolDown.setEnabled(true);
                    binding.btnSimulateCoolDown.setText("SIMULATE COOL DOWN (CURRENT: 265°C)");
                    binding.btnResetEmergency.setEnabled(false);
                    binding.btnResetEmergency.setText("RESET (LOCKED UNTIL < 50°C)");
                    binding.btnResetEmergency.setAlpha(0.6f);
                } else {
                    binding.tvChamberTempValue.setText("45°C");
                    binding.tvChamberTempSub.setText("Temperature safe (< 50°C)");
                    binding.btnSimulateCoolDown.setEnabled(false);
                    binding.btnSimulateCoolDown.setText("CHAMBER COOLED (SAFE)");
                    binding.btnResetEmergency.setEnabled(true);
                    binding.btnResetEmergency.setText("RESET (UNLOCKED - PRESS TO RETURN TO STEP 1)");
                    binding.btnResetEmergency.setAlpha(1.0f);
                }
                updateBottomStepCards(6, false, true, false);
                break;
        }

        // Keep equipment indicators tied to the Moore output for the current state.
        updateActuators(outputs);
        updateStepLogicTable(state);
    }

    private void setupStepLogicTable() {
        String[] names = {"READY", "WARM UP", "MIX", "KNEAD", "LET RISE", "BAKE", "COOL", "DONE"};
        String[] transitions = {
                "Operator presses START (start)",
                "Target temp reached (temp_reached)",
                "Mixing timer ends (timer_done)",
                "Kneading timer ends (timer_done)",
                "Dough has risen (dough_ready)",
                "Baking timer ends (timer_done)",
                "Cooling timer ends (timer_done)",
                "Operator presses STOP (stop)"
        };

        boolean portrait = getResources().getConfiguration().orientation == android.content.res.Configuration.ORIENTATION_PORTRAIT;
        if (portrait) {
            binding.stepLogicTableHeader.setPadding(dp(15), 0, dp(15), 0);
            binding.tvTableHeaderNumber.setText("#");
            binding.tvTableHeaderNumber.setLayoutParams(new LinearLayout.LayoutParams(dp(24), ViewGroup.LayoutParams.WRAP_CONTENT));
            binding.tvTableHeaderName.setText("Step");
            binding.tvTableHeaderName.setLayoutParams(new LinearLayout.LayoutParams(dp(62), ViewGroup.LayoutParams.WRAP_CONTENT));
            binding.tvTableHeaderEquipment.setText("Equip.");
            binding.tvTableHeaderEquipment.setLayoutParams(new LinearLayout.LayoutParams(dp(64), ViewGroup.LayoutParams.WRAP_CONTENT));
            binding.tvTableHeaderCondition.setTextSize(10);
        }
        LinearLayout rows = binding.stepLogicRows;
        rows.removeAllViews();
        for (int i = 0; i < names.length; i++) {
            LinearLayout row = new LinearLayout(this);
            row.setGravity(Gravity.CENTER_VERTICAL);
            row.setOrientation(LinearLayout.HORIZONTAL);
            row.setMinimumHeight(dp(48));
            row.setPadding(dp(8), dp(6), dp(8), dp(6));

            TextView number = tableCell(String.valueOf(i + 1), portrait ? 24 : 45, false);
            TextView name = tableCell(names[i], portrait ? 0 : 90, true);
            TextView condition = tableCell(transitions[i], 0, false);
            condition.setLayoutParams(new LinearLayout.LayoutParams(0, ViewGroup.LayoutParams.WRAP_CONTENT, 1f));
            TextView equipment = tableCell("OFF", portrait ? 64 : 120, false);
            if (portrait) {
                condition.setTextSize(10);
                equipment.setTextSize(10);
                row.setMinimumHeight(dp(58));
            }

            LinearLayout nameCell = new LinearLayout(this);
            nameCell.setGravity(Gravity.CENTER_VERTICAL);
            nameCell.setOrientation(portrait ? LinearLayout.VERTICAL : LinearLayout.HORIZONTAL);
            nameCell.addView(name, portrait
                    ? new LinearLayout.LayoutParams(ViewGroup.LayoutParams.MATCH_PARENT, ViewGroup.LayoutParams.WRAP_CONTENT)
                    : new LinearLayout.LayoutParams(0, ViewGroup.LayoutParams.WRAP_CONTENT, 1f));
            TextView now = new TextView(this);
            now.setText("NOW");
            now.setTextColor(Color.WHITE);
            now.setTextSize(10);
            now.setTypeface(null, android.graphics.Typeface.BOLD);
            now.setGravity(Gravity.CENTER);
            now.setPadding(dp(5), dp(2), dp(5), dp(2));
            now.setBackgroundColor(Color.parseColor("#347DAE"));
            now.setVisibility(View.GONE);
            nameCell.addView(now);

            row.addView(number);
            row.addView(nameCell, new LinearLayout.LayoutParams(dp(portrait ? 62 : 130), ViewGroup.LayoutParams.WRAP_CONTENT));
            row.addView(condition);
            row.addView(equipment);
            row.setTag(new View[]{row, number, name, condition, equipment, now});
            rows.addView(row);

            View divider = new View(this);
            divider.setBackgroundColor(ContextCompat.getColor(this, R.color.console_border));
            rows.addView(divider, new LinearLayout.LayoutParams(ViewGroup.LayoutParams.MATCH_PARENT, dp(1)));
        }
    }

    private TextView tableCell(String text, int widthDp, boolean bold) {
        TextView cell = new TextView(this);
        cell.setText(text);
        cell.setTextColor(ContextCompat.getColor(this, R.color.text_body));
        cell.setTextSize(12);
        cell.setGravity(Gravity.CENTER_VERTICAL);
        cell.setPadding(dp(4), 0, dp(4), 0);
        if (bold) cell.setTypeface(null, android.graphics.Typeface.BOLD);
        if (widthDp > 0) {
            cell.setLayoutParams(new LinearLayout.LayoutParams(dp(widthDp), ViewGroup.LayoutParams.WRAP_CONTENT));
        }
        return cell;
    }

    private void updateStepLogicTable(State state) {
        int current = stepIndexFor(state);
        Set<Output> activeOutputs = BakingController.lambda(state);
        String activeEquipment = activeOutputs.isEmpty() ? "All equipment OFF" : describeOutputs(activeOutputs);

        LinearLayout rows = binding.stepLogicRows;
        for (int i = 0; i < 8; i++) {
            View rowView = rows.getChildAt(i * 2);
            View[] cells = (View[]) rowView.getTag();
            boolean isCurrent = i == current;
            int background = isCurrent ? Color.parseColor("#E4F0F8") : Color.WHITE;
            rowView.setBackgroundColor(background);
            for (int j = 1; j <= 4; j++) {
                TextView cell = (TextView) cells[j];
                cell.setTextColor(ContextCompat.getColor(this, isCurrent ? R.color.blue_navy : R.color.text_body));
                cell.setTypeface(null, isCurrent ? android.graphics.Typeface.BOLD : android.graphics.Typeface.NORMAL);
            }
            ((TextView) cells[4]).setText(isCurrent ? activeEquipment : "OFF");
            cells[5].setVisibility(isCurrent ? View.VISIBLE : View.GONE);
        }
    }

    private int stepIndexFor(State state) {
        switch (state) {
            case IDLE: return 0;
            case PREHEAT: return 1;
            case MIX: return 2;
            case KNEAD: return 3;
            case PROOF: return 4;
            case BAKE:
            case PAUSED:
            case DOOR_CLOSED:
            case EMERGENCY:
            case SAFE_TO_RESET: return 5;
            case COOL: return 6;
            case DONE: return 7;
            default: return 0;
        }
    }

    private String describeOutputs(Set<Output> outputs) {
        if (outputs.contains(Output.HEATER)) return "Heater ON";
        if (outputs.contains(Output.MOTOR)) return "Mixer ON";
        if (outputs.contains(Output.WARMER)) return "Gentle Heat ON";
        if (outputs.contains(Output.FAN)) return "Cooling Fan ON";
        if (outputs.contains(Output.BUZZER)) return "Chime ON";
        if (outputs.contains(Output.ALARM)) return "Alarm ON";
        return "All equipment OFF";
    }

    private int dp(int value) {
        return Math.round(value * getResources().getDisplayMetrics().density);
    }

    private void setupDoorOpenProcedureText() {
        binding.tvDoorOpenProcedure.setText(Html.fromHtml(
                "<b>1. Close the oven door</b> (door_close) to resume Bake where it paused.<br><b>2. Or press STOP</b> to cancel the cycle and return to Step 1 (Ready).",
                Html.FROM_HTML_MODE_LEGACY
        ));
        binding.tvDoorClosedProcedure.setText(Html.fromHtml(
                "<b>1. Door closed</b> (door_close): Bake resumes automatically.<br><b>2. Press STOP</b> at any time to cancel and return to Step 1 (Ready).",
                Html.FROM_HTML_MODE_LEGACY
        ));
    }

    private void setupHeroBox(boolean isInterrupt, String subHeader, String stepBadge,
                              String stepName, String description, int bgRes) {
        binding.boxCurrentStepHero.setBackgroundResource(bgRes);
        binding.tvHeroSubHeader.setText(subHeader);
        binding.tvHeroStepBadge.setText(stepBadge);
        if (stepBadge == null || stepBadge.isEmpty()) {
            binding.tvHeroStepBadge.setVisibility(View.GONE);
        } else {
            binding.tvHeroStepBadge.setVisibility(View.VISIBLE);
        }
        binding.tvHeroStepName.setText(stepName);
        binding.tvHeroStepDescription.setText(description);

        if (isInterrupt) {
            int accentColor = (subHeader.contains("OVERHEAT") || stepName.contains("OVERHEAT"))
                    ? ContextCompat.getColor(this, R.color.alert_red_dark)
                    : ContextCompat.getColor(this, R.color.warning_yellow_text);
            binding.tvHeroStepName.setTextColor(accentColor);
            binding.tvHeroStepDescription.setTextColor(accentColor);
        } else {
            binding.tvHeroStepName.setTextColor(ContextCompat.getColor(this, R.color.blue_dark));
            binding.tvHeroStepDescription.setTextColor(ContextCompat.getColor(this, R.color.text_body));
        }
    }

    private void showRightControl(View viewToShow) {
        binding.rightControlsReady.setVisibility(View.GONE);
        binding.rightControlsActive.setVisibility(View.GONE);
        binding.rightControlsDoorOpen.setVisibility(View.GONE);
        binding.rightControlsDoorClosed.setVisibility(View.GONE);
        binding.rightControlsOverheat.setVisibility(View.GONE);

        viewToShow.setVisibility(View.VISIBLE);
    }

    private void updateActuators(Set<Output> outputs) {
        setActuatorItem(binding.actuatorHeater, binding.tvLabelHeater, binding.tvStatusHeater, outputs.contains(Output.HEATER), false);
        setActuatorItem(binding.actuatorMixer, binding.tvLabelMixer, binding.tvStatusMixer, outputs.contains(Output.MOTOR), false);
        setActuatorItem(binding.actuatorWarmer, binding.tvLabelWarmer, binding.tvStatusWarmer, outputs.contains(Output.WARMER), false);
        setActuatorItem(binding.actuatorFan, binding.tvLabelFan, binding.tvStatusFan, outputs.contains(Output.FAN), false);
        setActuatorItem(binding.actuatorBuzzer, binding.tvLabelBuzzer, binding.tvStatusBuzzer, outputs.contains(Output.BUZZER), false);
        setActuatorItem(binding.actuatorAlarm, binding.tvLabelAlarm, binding.tvStatusAlarm, outputs.contains(Output.ALARM), true);
    }

    private void setActuatorItem(View container, TextView label, TextView status, boolean isOn, boolean isAlarm) {
        if (isOn) {
            if (isAlarm) {
                container.setBackgroundResource(R.drawable.bg_console_hero_red);
                label.setTextColor(ContextCompat.getColor(this, R.color.alert_red_dark));
                status.setTextColor(ContextCompat.getColor(this, R.color.alert_red_dark));
                status.setText("ON");
            } else {
                container.setBackgroundResource(R.drawable.bg_actuator_on);
                label.setTextColor(ContextCompat.getColor(this, R.color.console_white));
                status.setTextColor(ContextCompat.getColor(this, R.color.console_white));
                status.setText("ON");
            }
        } else {
            container.setBackgroundResource(R.drawable.bg_actuator_off);
            label.setTextColor(ContextCompat.getColor(this, R.color.text_body));
            status.setTextColor(ContextCompat.getColor(this, R.color.text_muted));
            status.setText("OFF");
        }
    }

    private void updateBottomStepCards(int activeStepNum, boolean isPaused, boolean isEmergency, boolean isResuming) {
        View[] cards = {
                binding.cardStep1, binding.cardStep2, binding.cardStep3, binding.cardStep4,
                binding.cardStep5, binding.cardStep6, binding.cardStep7, binding.cardStep8
        };
        TextView[] titles = {
                binding.tvStep1Title, binding.tvStep2Title, binding.tvStep3Title, binding.tvStep4Title,
                binding.tvStep5Title, binding.tvStep6Title, binding.tvStep7Title, binding.tvStep8Title
        };
        TextView[] statuses = {
                binding.tvStep1Status, binding.tvStep2Status, binding.tvStep3Status, binding.tvStep4Status,
                binding.tvStep5Status, binding.tvStep6Status, binding.tvStep7Status, binding.tvStep8Status
        };

        for (int i = 0; i < 8; i++) {
            int stepIndex = i + 1;
            if (stepIndex < activeStepNum) {
                // Done
                cards[i].setBackgroundResource(R.drawable.bg_step_card_done);
                titles[i].setTextColor(ContextCompat.getColor(this, R.color.text_body));
                statuses[i].setText("Done");
                statuses[i].setTextColor(ContextCompat.getColor(this, R.color.text_muted));
            } else if (stepIndex == activeStepNum) {
                if (isPaused) {
                    cards[i].setBackgroundResource(R.drawable.bg_console_hero_yellow);
                    titles[i].setTextColor(ContextCompat.getColor(this, R.color.warning_yellow_text));
                    statuses[i].setText("Paused");
                    statuses[i].setTextColor(ContextCompat.getColor(this, R.color.warning_yellow_text));
                } else if (isResuming) {
                    cards[i].setBackgroundResource(R.drawable.bg_console_hero_yellow);
                    titles[i].setTextColor(Color.parseColor("#8B6508"));
                    statuses[i].setText("Resuming");
                    statuses[i].setTextColor(Color.parseColor("#8B6508"));
                } else if (isEmergency) {
                    cards[i].setBackgroundResource(R.drawable.bg_console_hero_red);
                    titles[i].setTextColor(ContextCompat.getColor(this, R.color.alert_red_dark));
                    statuses[i].setText("Emergency");
                    statuses[i].setTextColor(ContextCompat.getColor(this, R.color.alert_red_dark));
                } else {
                    cards[i].setBackgroundResource(R.drawable.bg_step_card_active);
                    titles[i].setTextColor(ContextCompat.getColor(this, R.color.console_white));
                    statuses[i].setText("ACTIVE");
                    statuses[i].setTextColor(Color.parseColor("#D8E8F5"));
                }
            } else {
                // Pending
                cards[i].setBackgroundResource(R.drawable.bg_step_card_inactive);
                titles[i].setTextColor(ContextCompat.getColor(this, R.color.text_body));
                statuses[i].setText("Pending");
                statuses[i].setTextColor(ContextCompat.getColor(this, R.color.text_subtle));
            }
        }
        scrollActiveStepIntoView(activeStepNum);
    }

    private void startStageCountdown(long durationSeconds) {
        if (stageTimer != null) {
            stageTimer.cancel();
        }
        secondsRemaining = durationSeconds;
        binding.tvStepTimerValue.setText(formatTime(secondsRemaining));
        binding.tvStepTimerSub.setText("Countdown active");

        stageTimer = new CountDownTimer(durationSeconds * 1000, 1000) {
            @Override
            public void onTick(long millisUntilFinished) {
                secondsRemaining = millisUntilFinished / 1000;
                binding.tvStepTimerValue.setText(formatTime(secondsRemaining));
            }

            @Override
            public void onFinish() {
                binding.tvStepTimerValue.setText("00:00");
                binding.tvStepTimerSub.setText("Timer finished");
                Input sensor = InputLayer.simulateSensor(controller.getState());
                if (sensor != null) {
                    controller.apply(sensor);
                }
            }
        }.start();
    }

    private void pauseTimer() {
        if (stageTimer != null) {
            stageTimer.cancel();
        }
    }

    private void stopTimer() {
        if (stageTimer != null) {
            stageTimer.cancel();
            stageTimer = null;
        }
    }

    private String formatTime(long totalSecs) {
        long mins = totalSecs / 60;
        long secs = totalSecs % 60;
        return String.format(Locale.US, "%02d:%02d", mins, secs);
    }

    @Override
    protected void onDestroy() {
        super.onDestroy();
        stopTimer();
        controller.removeListener(this);
    }
}
