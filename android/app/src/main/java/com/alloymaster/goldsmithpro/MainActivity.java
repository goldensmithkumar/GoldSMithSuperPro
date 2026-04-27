package com.alloymaster.goldsmithpro;

import android.os.Bundle;
import android.util.ArrayMap;
import android.view.GestureDetector;
import android.view.MotionEvent;
import android.view.View;
import android.widget.Button;
import android.widget.TextView;
import androidx.appcompat.app.AppCompatActivity;
import androidx.core.content.ContextCompat;
import com.alloymaster.goldsmithpro.databinding.ActivityMainBinding;
import com.alloymaster.goldsmithpro.databinding.ItemDisplayFieldBinding;
import java.util.Map;

import android.app.Dialog;
import android.graphics.Color;
import android.graphics.drawable.ColorDrawable;
import android.view.Window;
import android.content.Intent;
import android.net.Uri;
import com.alloymaster.goldsmithpro.databinding.DialogAboutBinding;
import android.animation.AnimatorSet;
import android.animation.Keyframe;
import android.animation.ObjectAnimator;
import android.animation.PropertyValuesHolder;
import android.animation.ValueAnimator;
import android.animation.AnimatorListenerAdapter;
import android.animation.Animator;
import android.graphics.Typeface;
import android.view.animation.AnticipateOvershootInterpolator;

public class MainActivity extends AppCompatActivity {
    // ... existing variables ...

    private ActivityMainBinding binding;
    private Map<String, ItemDisplayFieldBinding> fieldBindings = new ArrayMap<>();

    private AlloyState state = new AlloyState();
    private Map<String, String> inputStrings = new ArrayMap<>();
    private Map<String, ValueAnimator> panAnimators = new ArrayMap<>();

    private String activeField = "goldWeight";
    private String activeCaratField = "goldCarat";
    private String activeWeightField = "goldWeight";
    private String lockedField = null;
    private boolean lastValidAlloyDisabled = true; // Initial state: Base > Goal (99.99 > 91.66)
    private boolean isMerchantMode = false;
    private String animatingField = null;
    private ObjectAnimator activeCaratAnimator = null;
    private ObjectAnimator activeWeightAnimator = null;
    private String lastManualWeightField = "goldWeight";
    private String error = null;
    private String currentLanguage = "en";
    private int weightPrecision = 3; // Range: 3 to 6

    private boolean isOunces = false;
    private static final double OZ_CONVERSION = 31.1035;

    private static final String[] FIELDS = {
            "goldCarat", "goldWeight",
            "alloyCarat", "alloyWeight",
            "targetCarat", "totalWeight"
    };

    // ====== LEVEL 2: Multi-Mix State ======
    private int currentLevel = 1;
    private Map<String, ItemDisplayFieldBinding> l2FieldBindings = new ArrayMap<>();
    private MixItem[] mixItems = new MixItem[3];
    private Map<String, String> l2InputStrings = new ArrayMap<>();
    private String l2ActiveField = "mix1Carat";

    private static final String[] L2_FIELDS = {
            "mix1Carat", "mix1Weight",
            "mix2Carat", "mix2Weight",
            "mix3Carat", "mix3Weight"
    };

    @Override
    protected void onCreate(Bundle savedInstanceState) {
        super.onCreate(savedInstanceState);
        binding = ActivityMainBinding.inflate(getLayoutInflater());
        setContentView(binding.getRoot());

        setupFieldBindings();
        setupL2FieldBindings();
        setupKeypad();
        setupFieldListeners();
        setupL2FieldListeners();

        initializeState();
        initializeL2State();
        updateUI();

        setupHeaderButtons();
        setupKaratButtons();
        setupTitleListener();
        updateStatusBarTip();
    }

    private void setupHeaderButtons() {
        binding.btnHelp.setOnClickListener(v -> {
            showHelpDialog();
        });

        binding.btnReset.setOnClickListener(v -> {
            resetApp();
        });
        binding.btnUnit.setOnClickListener(v -> toggleUnits());
        binding.btnLevel.setOnClickListener(v -> toggleLevel());
        binding.btnAbout.setOnClickListener(v -> showAboutDialog());

        // Merchant Mode toggle
        binding.btnMerchant.setOnClickListener(v -> {
            v.performHapticFeedback(android.view.HapticFeedbackConstants.CONTEXT_CLICK);
            animateButtonFlip(v);
            setMerchantMode(!isMerchantMode);
            // Recalculate with new mode
            try {
                String val = inputStrings.get(activeField);
                if (val != null && isValidInput(val)) {
                    double d = Double.parseDouble(val);
                    if (!isCaratField(activeField) && isOunces)
                        d = d * OZ_CONVERSION;
                    state = GoldCalculatorLogic.calculate(activeField, d, state, lastManualWeightField, activeField,
                            isMerchantMode);
                    updateRelatedStrings(activeField);
                }
            } catch (NumberFormatException e) {
                /* ignore */ }
            updateUI();
            updateStatusBarTip();
        });

        // Fractional precision controls
        binding.tvFracValue.setText(String.valueOf(weightPrecision));
        binding.btnFracDown.setOnClickListener(v -> {
            if (weightPrecision > 3) {
                weightPrecision--;
                binding.tvFracValue.setText(String.valueOf(weightPrecision));
                refreshAllPrecision();
            }
        });
        binding.btnFracUp.setOnClickListener(v -> {
            if (weightPrecision < 6) {
                weightPrecision++;
                binding.tvFracValue.setText(String.valueOf(weightPrecision));
                refreshAllPrecision();
            }
        });
    }

    private void refreshAllPrecision() {
        if (currentLevel == 1) {
            for (String f : FIELDS) {
                if (!f.contains("Carat")) {
                    double val = getFieldValue(f);
                    if (isOunces)
                        val = val / OZ_CONVERSION;
                    inputStrings.put(f, String.format(java.util.Locale.US, "%." + weightPrecision + "f", val));
                }
            }
            updateUI();
        } else {
            for (int i = 0; i < 3; i++) {
                String wf = "mix" + (i + 1) + "Weight";
                double wv = mixItems[i].weight;
                if (isOunces)
                    wv = wv / OZ_CONVERSION;
                l2InputStrings.put(wf, String.format(java.util.Locale.US, "%." + weightPrecision + "f", wv));
            }
            updateL2UI();
        }
    }

    private void toggleLevel() {
        binding.btnLevel.performHapticFeedback(android.view.HapticFeedbackConstants.CONTEXT_CLICK);
        animateButtonFlip(binding.btnLevel);

        final android.view.ViewGroup rootContainer = (android.view.ViewGroup) binding.getRoot().getChildAt(0);
        float slideDist = rootContainer.getWidth();
        if (slideDist == 0)
            slideDist = 1500f; // fallback if not measured

        if (currentLevel == 1) {
            currentLevel = 2;
            binding.btnLevel.setText("Level2");
            activeField = l2ActiveField;

            float cameraDist = rootContainer.getResources().getDisplayMetrics().density * 8000;
            binding.level1Container.setCameraDistance(cameraDist);
            binding.level2Container.setCameraDistance(cameraDist);

            ObjectAnimator flipOut = ObjectAnimator.ofFloat(binding.level1Container, "rotationY", 0f, -90f);
            flipOut.setDuration(220);
            flipOut.setInterpolator(new android.view.animation.AccelerateInterpolator());
            flipOut.addListener(new AnimatorListenerAdapter() {
                @Override
                public void onAnimationEnd(Animator animation) {
                    binding.level1Container.setVisibility(View.GONE);
                    rootContainer.setBackgroundResource(R.drawable.bg_main_l2);

                    binding.level2Container.setRotationY(90f);
                    binding.level2Container.setAlpha(1f);
                    binding.level2Container.setTranslationX(0f);
                    binding.level2Container.setVisibility(View.VISIBLE);

                    ObjectAnimator flipIn = ObjectAnimator.ofFloat(binding.level2Container, "rotationY", 90f, 0f);
                    flipIn.setDuration(280);
                    flipIn.setInterpolator(new android.view.animation.DecelerateInterpolator());
                    flipIn.start();
                    updateL2UI();
                }
            });
            flipOut.start();
        } else {
            currentLevel = 1;
            binding.btnLevel.setText("Level1");
            activeField = "goldWeight";

            float cameraDist = rootContainer.getResources().getDisplayMetrics().density * 8000;
            binding.level1Container.setCameraDistance(cameraDist);
            binding.level2Container.setCameraDistance(cameraDist);

            ObjectAnimator flipOut = ObjectAnimator.ofFloat(binding.level2Container, "rotationY", 0f, 90f);
            flipOut.setDuration(220);
            flipOut.setInterpolator(new android.view.animation.AccelerateInterpolator());
            flipOut.addListener(new AnimatorListenerAdapter() {
                @Override
                public void onAnimationEnd(Animator animation) {
                    binding.level2Container.setVisibility(View.GONE);
                    rootContainer.setBackgroundResource(R.drawable.bg_main_with_border);

                    binding.level1Container.setRotationY(-90f);
                    binding.level1Container.setAlpha(1f);
                    binding.level1Container.setTranslationX(0f);
                    binding.level1Container.setVisibility(View.VISIBLE);

                    ObjectAnimator flipIn = ObjectAnimator.ofFloat(binding.level1Container, "rotationY", -90f, 0f);
                    flipIn.setDuration(280);
                    flipIn.setInterpolator(new android.view.animation.DecelerateInterpolator());
                    flipIn.start();
                    updateUI();
                }
            });
            flipOut.start();
        }
        updateStatusBarTip();
    }

    private void animateButtonFlip(View v) {
        ObjectAnimator rotator = ObjectAnimator.ofFloat(v, "rotationY", 0f, 360f);
        rotator.setDuration(300);
        rotator.setInterpolator(new android.view.animation.AccelerateDecelerateInterpolator());
        rotator.start();
    }

    private void toggleUnits() {
        binding.btnUnit.performHapticFeedback(android.view.HapticFeedbackConstants.CONTEXT_CLICK);
        isOunces = !isOunces;

        binding.btnUnit.setText(isOunces ? "Ounce" : "Grams");

        if (currentLevel == 1) {
            // Force a full recalculation/refresh of all field strings to ensure sync
            for (String f : FIELDS) {
                double val = getFieldValue(f);
                if (!f.contains("Carat")) {
                    if (isOunces)
                        val = val / OZ_CONVERSION;
                    inputStrings.put(f, String.format("%." + weightPrecision + "f", val));
                    animateWeightFieldFlip(f);
                } else {
                    inputStrings.put(f, String.format("%.2f", val));
                }
            }
            setFieldLabels();
            updateUI();
        } else {
            // L2: refresh all mix field strings
            for (int i = 0; i < 3; i++) {
                String cf = "mix" + (i + 1) + "Carat";
                String wf = "mix" + (i + 1) + "Weight";
                l2InputStrings.put(cf, String.format("%.2f", mixItems[i].carat));
                double wv = mixItems[i].weight;
                if (isOunces)
                    wv = wv / OZ_CONVERSION;
                l2InputStrings.put(wf, String.format("%." + weightPrecision + "f", wv));
            }
            setL2FieldLabels();
            updateL2UI();
        }
    }

    private void animateWeightFieldFlip(String field) {
        ItemDisplayFieldBinding fb = fieldBindings.get(field);
        if (fb == null)
            return;

        // Change to rotationX (vertical) and slow down to 1200ms
        ObjectAnimator flip = ObjectAnimator.ofFloat(fb.getRoot(), "rotationX", 0f, 360f);
        flip.setDuration(1200);
        flip.setInterpolator(new android.view.animation.AccelerateDecelerateInterpolator());
        flip.start();

    }

    private void resetApp() {
        binding.btnReset.performHapticFeedback(android.view.HapticFeedbackConstants.CONTEXT_CLICK);
        setMerchantMode(false);
        if (currentLevel == 1) {
            initializeState();
            updateUI();
        } else {
            initializeL2State();
            updateL2UI();
        }

        // Reset tip
        int tipResId;
        switch (currentLanguage) {
            case "ta":
                tipResId = R.string.tip_default_ta;
                break;
            case "hi":
                tipResId = R.string.tip_default_hi;
                break;
            case "te":
                tipResId = R.string.tip_default_te;
                break;
            case "kn":
                tipResId = R.string.tip_default_kn;
                break;
            case "ml":
                tipResId = R.string.tip_default_ml;
                break;
            default:
                tipResId = R.string.tip_default_en;
                break;
        }
        updateStatusBarTip(tipResId);
    }

    private void setupTitleListener() {
        TextView title = binding.getRoot().findViewById(R.id.appTitle);
        final GestureDetector gestureDetector = new GestureDetector(this,
                new GestureDetector.SimpleOnGestureListener() {
                    @Override
                    public boolean onDoubleTap(MotionEvent e) {
                        showAboutDialog();
                        return true;
                    }
                });
        title.setOnTouchListener((v, event) -> {
            gestureDetector.onTouchEvent(event);
            return true;
        });
    }

    private void showHelpDialog() {
        Dialog dialog = new Dialog(this, R.style.FullScreenDialog);
        dialog.setContentView(R.layout.dialog_help);

        Button btnClose = dialog.findViewById(R.id.btnCloseHelp);

        // Language listeners
        dialog.findViewById(R.id.langEn).setOnClickListener(v -> updateHelpText(dialog, "en"));
        dialog.findViewById(R.id.langTa).setOnClickListener(v -> updateHelpText(dialog, "ta"));
        dialog.findViewById(R.id.langHi).setOnClickListener(v -> updateHelpText(dialog, "hi"));
        dialog.findViewById(R.id.langKn).setOnClickListener(v -> updateHelpText(dialog, "kn"));
        dialog.findViewById(R.id.langTe).setOnClickListener(v -> updateHelpText(dialog, "te"));
        dialog.findViewById(R.id.langMl).setOnClickListener(v -> updateHelpText(dialog, "ml"));

        // Default to English
        updateHelpText(dialog, "en");

        btnClose.setOnClickListener(v -> dialog.dismiss());
        dialog.show();
    }

    private void updateHelpText(Dialog dialog, String lang) {
        this.currentLanguage = lang;
        updateStatusBarTip();
        // Section 1: About This App
        TextView helpAboutTitle = dialog.findViewById(R.id.helpAboutTitle);
        TextView helpAboutText = dialog.findViewById(R.id.helpAboutText);

        // Section 2: Calculation Modes
        TextView helpModesTitle = dialog.findViewById(R.id.helpModesTitle);
        TextView helpModesText = dialog.findViewById(R.id.helpModesText);

        // Section 4: Accuracy Notice
        TextView helpAccuracyTitle = dialog.findViewById(R.id.helpAccuracyTitle);
        TextView helpAccuracyText = dialog.findViewById(R.id.helpAccuracyText);

        // Section 5: Privacy & Offline
        TextView helpPrivacyTitle = dialog.findViewById(R.id.helpPrivacyTitle);
        TextView helpPrivacyText = dialog.findViewById(R.id.helpPrivacyText);

        // Section 6: How to Use
        TextView helpUsageTitle = dialog.findViewById(R.id.helpUsageTitle);
        TextView helpUsageText = dialog.findViewById(R.id.helpUsageText);

        // Section 7: Pro Tips
        TextView helpTipsTitle = dialog.findViewById(R.id.helpTipsTitle);
        TextView helpTipsText = dialog.findViewById(R.id.helpTipsText);

        switch (lang) {
            case "ta":
                helpAboutTitle.setText(R.string.help_about_title_ta);
                helpAboutText.setText(R.string.help_about_text_ta);
                helpModesTitle.setText(R.string.help_modes_title_ta);
                helpModesText.setText(R.string.help_modes_text_ta);
                helpAccuracyTitle.setText(R.string.help_accuracy_title_ta);
                helpAccuracyText.setText(R.string.help_accuracy_text_ta);
                helpPrivacyTitle.setText(R.string.help_privacy_title_ta);
                helpPrivacyText.setText(R.string.help_privacy_text_ta);
                helpUsageTitle.setText(R.string.help_usage_title_ta);
                helpUsageText.setText(R.string.help_usage_text_ta);
                helpTipsTitle.setText(R.string.help_tips_title_ta);
                helpTipsText.setText(R.string.help_tips_text_ta);
                break;
            case "hi":
                helpAboutTitle.setText(R.string.help_about_title_hi);
                helpAboutText.setText(R.string.help_about_text_hi);
                helpModesTitle.setText(R.string.help_modes_title_hi);
                helpModesText.setText(R.string.help_modes_text_hi);
                helpAccuracyTitle.setText(R.string.help_accuracy_title_hi);
                helpAccuracyText.setText(R.string.help_accuracy_text_hi);
                helpPrivacyTitle.setText(R.string.help_privacy_title_hi);
                helpPrivacyText.setText(R.string.help_privacy_text_hi);
                helpUsageTitle.setText(R.string.help_usage_title_hi);
                helpUsageText.setText(R.string.help_usage_text_hi);
                helpTipsTitle.setText(R.string.help_tips_title_hi);
                helpTipsText.setText(R.string.help_tips_text_hi);
                break;
            case "kn":
                helpAboutTitle.setText(R.string.help_about_title_kn);
                helpAboutText.setText(R.string.help_about_text_kn);
                helpModesTitle.setText(R.string.help_modes_title_kn);
                helpModesText.setText(R.string.help_modes_text_kn);
                helpAccuracyTitle.setText(R.string.help_accuracy_title_kn);
                helpAccuracyText.setText(R.string.help_accuracy_text_kn);
                helpPrivacyTitle.setText(R.string.help_privacy_title_kn);
                helpPrivacyText.setText(R.string.help_privacy_text_kn);
                helpUsageTitle.setText(R.string.help_usage_title_kn);
                helpUsageText.setText(R.string.help_usage_text_kn);
                helpTipsTitle.setText(R.string.help_tips_title_kn);
                helpTipsText.setText(R.string.help_tips_text_kn);
                break;
            case "te":
                helpAboutTitle.setText(R.string.help_about_title_te);
                helpAboutText.setText(R.string.help_about_text_te);
                helpModesTitle.setText(R.string.help_modes_title_te);
                helpModesText.setText(R.string.help_modes_text_te);
                helpAccuracyTitle.setText(R.string.help_accuracy_title_te);
                helpAccuracyText.setText(R.string.help_accuracy_text_te);
                helpPrivacyTitle.setText(R.string.help_privacy_title_te);
                helpPrivacyText.setText(R.string.help_privacy_text_te);
                helpUsageTitle.setText(R.string.help_usage_title_te);
                helpUsageText.setText(R.string.help_usage_text_te);
                helpTipsTitle.setText(R.string.help_tips_title_te);
                helpTipsText.setText(R.string.help_tips_text_te);
                break;
            case "ml":
                helpAboutTitle.setText(R.string.help_about_title_ml);
                helpAboutText.setText(R.string.help_about_text_ml);
                helpModesTitle.setText(R.string.help_modes_title_ml);
                helpModesText.setText(R.string.help_modes_text_ml);
                helpAccuracyTitle.setText(R.string.help_accuracy_title_ml);
                helpAccuracyText.setText(R.string.help_accuracy_text_ml);
                helpPrivacyTitle.setText(R.string.help_privacy_title_ml);
                helpPrivacyText.setText(R.string.help_privacy_text_ml);
                helpUsageTitle.setText(R.string.help_usage_title_ml);
                helpUsageText.setText(R.string.help_usage_text_ml);
                helpTipsTitle.setText(R.string.help_tips_title_ml);
                helpTipsText.setText(R.string.help_tips_text_ml);
                break;
            default: // English
                helpAboutTitle.setText(R.string.help_about_title_en);
                helpAboutText.setText(R.string.help_about_text_en);
                helpModesTitle.setText(R.string.help_modes_title_en);
                helpModesText.setText(R.string.help_modes_text_en);
                helpAccuracyTitle.setText(R.string.help_accuracy_title_en);
                helpAccuracyText.setText(R.string.help_accuracy_text_en);
                helpPrivacyTitle.setText(R.string.help_privacy_title_en);
                helpPrivacyText.setText(R.string.help_privacy_text_en);
                helpUsageTitle.setText(R.string.help_usage_title_en);
                helpUsageText.setText(R.string.help_usage_text_en);
                helpTipsTitle.setText(R.string.help_tips_title_en);
                helpTipsText.setText(R.string.help_tips_text_en);
                break;
        }
    }

    private void updateStatusBarTip() {
        updateStatusBarTip(0);
    }

    private void updateStatusBarTip(int overrideResId) {
        int tipResId = overrideResId;

        if (tipResId == 0) {
            String val = inputStrings.get(activeField);
            // detection for empty/zero fields
            boolean isEmpty = (val == null || val.trim().isEmpty() || val.equals("0") || val.equals("0.0")
                    || val.equals("0.00") || val.equals("0.000"));

            if (isEmpty) {
                if (activeField.equals("alloyCarat")) {
                    switch (currentLanguage) {
                        case "ta":
                            tipResId = R.string.tip_alloy_carat_exclusive_ta;
                            break;
                        case "hi":
                            tipResId = R.string.tip_alloy_carat_exclusive_hi;
                            break;
                        case "kn":
                            tipResId = R.string.tip_alloy_carat_exclusive_kn;
                            break;
                        case "te":
                            tipResId = R.string.tip_alloy_carat_exclusive_te;
                            break;
                        case "ml":
                            tipResId = R.string.tip_alloy_carat_exclusive_ml;
                            break;
                        default:
                            tipResId = R.string.tip_alloy_carat_exclusive_en;
                            break;
                    }
                } else if (activeField.equals("totalWeight")) {
                    switch (currentLanguage) {
                        case "ta":
                            tipResId = R.string.tip_total_weight_ta;
                            break;
                        case "hi":
                            tipResId = R.string.tip_total_weight_hi;
                            break;
                        case "kn":
                            tipResId = R.string.tip_total_weight_kn;
                            break;
                        case "te":
                            tipResId = R.string.tip_total_weight_te;
                            break;
                        case "ml":
                            tipResId = R.string.tip_total_weight_ml;
                            break;
                        default:
                            tipResId = R.string.tip_total_weight_en;
                            break;
                    }
                } else if (activeField.equals("alloyWeight")) {
                    switch (currentLanguage) {
                        case "ta":
                            tipResId = R.string.tip_alloy_weight_ta;
                            break;
                        case "hi":
                            tipResId = R.string.tip_alloy_weight_hi;
                            break;
                        case "kn":
                            tipResId = R.string.tip_alloy_weight_kn;
                            break;
                        case "te":
                            tipResId = R.string.tip_alloy_weight_te;
                            break;
                        case "ml":
                            tipResId = R.string.tip_alloy_weight_ml;
                            break;
                        default:
                            tipResId = R.string.tip_alloy_weight_en;
                            break;
                    }
                } else {
                    switch (currentLanguage) {
                        case "ta":
                            tipResId = R.string.tip_empty_ta;
                            break;
                        case "hi":
                            tipResId = R.string.tip_empty_hi;
                            break;
                        case "kn":
                            tipResId = R.string.tip_empty_kn;
                            break;
                        case "te":
                            tipResId = R.string.tip_empty_te;
                            break;
                        case "ml":
                            tipResId = R.string.tip_empty_ml;
                            break;
                        default:
                            tipResId = R.string.tip_empty_en;
                            break;
                    }
                }
            } else {
                switch (activeField) {
                    case "goldWeight":
                        switch (currentLanguage) {
                            case "ta":
                                tipResId = R.string.tip_base_weight_ta;
                                break;
                            case "hi":
                                tipResId = R.string.tip_base_weight_hi;
                                break;
                            case "kn":
                                tipResId = R.string.tip_base_weight_kn;
                                break;
                            case "te":
                                tipResId = R.string.tip_base_weight_te;
                                break;
                            case "ml":
                                tipResId = R.string.tip_base_weight_ml;
                                break;
                            default:
                                tipResId = R.string.tip_base_weight_en;
                                break;
                        }
                        break;
                    case "goldCarat":
                        switch (currentLanguage) {
                            case "ta":
                                tipResId = R.string.tip_base_karat_ta;
                                break;
                            case "hi":
                                tipResId = R.string.tip_base_karat_hi;
                                break;
                            case "kn":
                                tipResId = R.string.tip_base_karat_kn;
                                break;
                            case "te":
                                tipResId = R.string.tip_base_karat_te;
                                break;
                            case "ml":
                                tipResId = R.string.tip_base_karat_ml;
                                break;
                            default:
                                tipResId = R.string.tip_base_karat_en;
                                break;
                        }
                        break;
                    case "alloyCarat":
                        switch (currentLanguage) {
                            case "ta":
                                tipResId = R.string.tip_alloy_karat_ta;
                                break;
                            case "hi":
                                tipResId = R.string.tip_alloy_karat_hi;
                                break;
                            case "kn":
                                tipResId = R.string.tip_alloy_karat_kn;
                                break;
                            case "te":
                                tipResId = R.string.tip_alloy_karat_te;
                                break;
                            case "ml":
                                tipResId = R.string.tip_alloy_karat_ml;
                                break;
                            default:
                                tipResId = R.string.tip_alloy_karat_en;
                                break;
                        }
                        break;
                    case "targetCarat":
                        switch (currentLanguage) {
                            case "ta":
                                tipResId = R.string.tip_goal_karat_ta;
                                break;
                            case "hi":
                                tipResId = R.string.tip_goal_karat_hi;
                                break;
                            case "kn":
                                tipResId = R.string.tip_goal_karat_kn;
                                break;
                            case "te":
                                tipResId = R.string.tip_goal_karat_te;
                                break;
                            case "ml":
                                tipResId = R.string.tip_goal_karat_ml;
                                break;
                            default:
                                tipResId = R.string.tip_goal_karat_en;
                                break;
                        }
                        break;
                    case "alloyWeight":
                        switch (currentLanguage) {
                            case "ta":
                                tipResId = R.string.tip_alloy_weight_ta;
                                break;
                            case "hi":
                                tipResId = R.string.tip_alloy_weight_hi;
                                break;
                            case "kn":
                                tipResId = R.string.tip_alloy_weight_kn;
                                break;
                            case "te":
                                tipResId = R.string.tip_alloy_weight_te;
                                break;
                            case "ml":
                                tipResId = R.string.tip_alloy_weight_ml;
                                break;
                            default:
                                tipResId = R.string.tip_alloy_weight_en;
                                break;
                        }
                        break;
                    case "totalWeight":
                        switch (currentLanguage) {
                            case "ta":
                                tipResId = R.string.tip_total_weight_ta;
                                break;
                            case "hi":
                                tipResId = R.string.tip_total_weight_hi;
                                break;
                            case "kn":
                                tipResId = R.string.tip_total_weight_kn;
                                break;
                            case "te":
                                tipResId = R.string.tip_total_weight_te;
                                break;
                            case "ml":
                                tipResId = R.string.tip_total_weight_ml;
                                break;
                            default:
                                tipResId = R.string.tip_total_weight_en;
                                break;
                        }
                        break;
                    default:
                        switch (currentLanguage) {
                            case "ta":
                                tipResId = R.string.tip_default_ta;
                                break;
                            case "hi":
                                tipResId = R.string.tip_default_hi;
                                break;
                            case "kn":
                                tipResId = R.string.tip_default_kn;
                                break;
                            case "te":
                                tipResId = R.string.tip_default_te;
                                break;
                            case "ml":
                                tipResId = R.string.tip_default_ml;
                                break;
                            default:
                                tipResId = R.string.tip_default_en;
                                break;
                        }
                        break;
                }
            }

        }

        if (tipResId == 0)
            return;

        // Catchy premium animation for text change
        if (binding.statusText.getText().toString().equals(getString(tipResId)))
            return;

        final int finalTipResId = tipResId;
        binding.statusText.animate()
                .alpha(0f)
                .translationY(10f)
                .setDuration(150)
                .withEndAction(() -> {
                    binding.statusText.setText(finalTipResId);
                    applyStatusGoldGradient(binding.statusText);
                    binding.statusText.setTranslationY(-10f);
                    binding.statusText.animate()
                            .alpha(1f)
                            .translationY(0f)
                            .setDuration(250)
                            .setInterpolator(new android.view.animation.OvershootInterpolator())
                            .start();
                }).start();
    }

    private void applyStatusGoldGradient(TextView textView) {
        textView.post(() -> {
            if (textView.getWidth() > 0) {
                int lightColor = Color.parseColor("#FFF9C4"); // Lighter gold
                int baseColor = Color.parseColor("#FFD700"); // Base gold
                int darkColor = Color.parseColor("#B8860B"); // Darker gold

                android.graphics.LinearGradient gradient = new android.graphics.LinearGradient(
                        0, 0, 0, textView.getHeight(),
                        new int[] { lightColor, baseColor, darkColor },
                        new float[] { 0.0f, 0.5f, 1.0f },
                        android.graphics.Shader.TileMode.CLAMP);

                textView.getPaint().setShader(gradient);
                textView.invalidate();
            }
        });
    }

    private void showAboutDialog() {
        Dialog dialog = new Dialog(this);
        dialog.requestWindowFeature(Window.FEATURE_NO_TITLE);
        DialogAboutBinding dialogBinding = DialogAboutBinding.inflate(getLayoutInflater());
        dialog.setContentView(dialogBinding.getRoot());
        dialog.getWindow().setBackgroundDrawable(new ColorDrawable(Color.TRANSPARENT));

        dialogBinding.btnClose.setOnClickListener(v -> dialog.dismiss());
        dialogBinding.btnEmail.setOnClickListener(v -> {
            Intent intent = new Intent(Intent.ACTION_SENDTO);
            intent.setData(Uri.parse("mailto:" + getString(R.string.about_email)));
            intent.putExtra(Intent.EXTRA_SUBJECT, "Query regarding GoldSmith Pro");
            try {
                startActivity(Intent.createChooser(intent, "Send Email"));
            } catch (Exception e) {
                // Ignore if no email app
            }
        });

        dialog.show();
    }

    private void setFieldLabels() {
        fieldBindings.get("goldCarat").textLabel.setText(R.string.base_carat);
        fieldBindings.get("goldWeight").textLabel.setText(R.string.base_weight);
        fieldBindings.get("alloyCarat").textLabel.setText(R.string.alloy_carat);
        fieldBindings.get("alloyWeight").textLabel.setText(R.string.alloy_weight);
        fieldBindings.get("targetCarat").textLabel.setText(R.string.goal_carat);
        fieldBindings.get("totalWeight").textLabel.setText(R.string.goal_weight);

        String weightSuffix = isOunces ? "Oz" : "G";
        for (String f : FIELDS) {
            ItemDisplayFieldBinding fb = fieldBindings.get(f);
            if (f.contains("Carat")) {
                fb.textSuffix.setText("%");
                fb.valueContainer.setGravity(android.view.Gravity.CENTER | android.view.Gravity.BOTTOM);
            } else {
                fb.textSuffix.setText(weightSuffix);
                fb.valueContainer.setGravity(android.view.Gravity.END | android.view.Gravity.BOTTOM);
            }

            // Use Premium Colors (Corrected for Reference Image Match)
            fb.textLabel.setTextColor(Color.parseColor("#E5C76B"));
            fb.textSuffix.setTextColor(Color.parseColor("#C5A059"));

            int colorRes = R.color.slate_200;
            if (f.equals("goldCarat"))
                colorRes = R.color.amber_200;
            else if (f.equals("goldWeight"))
                colorRes = R.color.amber_400;
            else if (f.equals("alloyCarat"))
                colorRes = R.color.pink_300;
            else if (f.equals("alloyWeight"))
                colorRes = R.color.orange_400;
            else if (f.equals("targetCarat"))
                colorRes = R.color.emerald_300;
            else if (f.equals("totalWeight"))
                colorRes = R.color.sky_400;

            fb.textValue.setTextColor(ContextCompat.getColor(this, colorRes));

            // Apply metallic gradient effect to text value
            applyMetallicGradient(fb.textValue, colorRes);
        }
    }

    private void applyMetallicGradient(TextView textView, int baseColorRes) {
        textView.post(() -> {
            if (textView.getWidth() > 0) {
                int baseColor = ContextCompat.getColor(this, baseColorRes);

                // Extract RGB components
                int r = Color.red(baseColor);
                int g = Color.green(baseColor);
                int b = Color.blue(baseColor);

                // Create lighter and darker versions for gradient
                int lightColor = Color.rgb(
                        Math.min(255, (int) (r * 1.3)),
                        Math.min(255, (int) (g * 1.3)),
                        Math.min(255, (int) (b * 1.3)));
                int darkColor = Color.rgb(
                        (int) (r * 0.7),
                        (int) (g * 0.7),
                        (int) (b * 0.7));

                android.graphics.LinearGradient gradient = new android.graphics.LinearGradient(
                        0, 0, textView.getWidth() * 2, 0, // Changed to spread horizontally for panning
                        new int[] { lightColor, baseColor, darkColor, lightColor }, // Loop colors
                        new float[] { 0.0f, 0.33f, 0.66f, 1.0f },
                        android.graphics.Shader.TileMode.REPEAT); // Allow repeatable panning

                textView.getPaint().setShader(gradient);
                textView.setTag(R.id.textValue, gradient);
                textView.invalidate();
            }
        });
    }

    private void startTextPanAnimation(String field) {
        ItemDisplayFieldBinding fb = fieldBindings.get(field);
        if (fb == null || fb.textValue == null || fb.textValue.getTag(R.id.textValue) == null)
            return;

        if (panAnimators.containsKey(field))
            return; // Already running

        android.graphics.LinearGradient gradient = (android.graphics.LinearGradient) fb.textValue
                .getTag(R.id.textValue);
        final android.graphics.Matrix matrix = new android.graphics.Matrix();

        ValueAnimator animator = ValueAnimator.ofFloat(0, 1f);
        animator.setDuration(2500);
        animator.setRepeatCount(ValueAnimator.INFINITE);
        animator.setInterpolator(new android.view.animation.LinearInterpolator());
        animator.addUpdateListener(animation -> {
            float progress = (float) animation.getAnimatedValue();
            if (fb.textValue.getWidth() > 0) {
                matrix.setTranslate(-progress * fb.textValue.getWidth() * 2, 0);
                gradient.setLocalMatrix(matrix);
                fb.textValue.invalidate();
            }
        });
        animator.start();
        panAnimators.put(field, animator);
    }

    private void stopTextPanAnimation(String field) {
        ValueAnimator anim = panAnimators.remove(field);
        if (anim != null) {
            anim.cancel();
            // Reset matrix safely
            ItemDisplayFieldBinding fb = fieldBindings.get(field);
            if (fb != null && fb.textValue.getTag(R.id.textValue) != null) {
                android.graphics.LinearGradient gradient = (android.graphics.LinearGradient) fb.textValue
                        .getTag(R.id.textValue);
                gradient.setLocalMatrix(null);
                fb.textValue.invalidate();
            }
        }
    }

    // ... initializeState ...

    private void setupKeypad() {
        int[] ids = {
                R.id.btn0, R.id.btn1, R.id.btn2, R.id.btn3, R.id.btn4,
                R.id.btn5, R.id.btn6, R.id.btn7, R.id.btn8, R.id.btn9,
                R.id.btnDot
        };

        View.OnClickListener numListener = v -> {
            animateKeyTap(v);
            String val = ((Button) v).getText().toString();
            if (currentLevel == 2) {
                handleL2KeyPress(val);
            } else {
                handleKeyPress(val);
            }
        };

        for (int id : ids) {
            binding.getRoot().findViewById(id).setOnClickListener(numListener);
        }

        binding.btnDel.setOnClickListener(v -> {
            animateKeyTap(v);
            if (currentLevel == 2) {
                handleL2KeyPress("backspace");
            } else {
                handleKeyPress("backspace");
            }
        });
    }

    private void setupKaratButtons() {
        int[] ids = {
                R.id.btnK9, R.id.btnK14, R.id.btnK18,
                R.id.btnK20, R.id.btnK22, R.id.btnK24
        };

        View.OnClickListener karatListener = v -> {
            animateKeyTap(v);
            String text = ((Button) v).getText().toString().replace("K", "");
            int karat = Integer.parseInt(text);
            double percentage = getKaratPercentage(karat);
            String valStr = String.format("%.2f", percentage);

            if (currentLevel == 2) {
                // L2: Set carat on active mix row
                if (l2ActiveField.contains("Carat")) {
                    l2InputStrings.put(l2ActiveField, valStr);
                    int row = getL2RowIndex(l2ActiveField);
                    mixItems[row].carat = percentage;
                    calculateL2Result();
                    updateL2UI();
                }
            } else {
                // L1: original behavior
                inputStrings.put(activeField, valStr);
                state = GoldCalculatorLogic.calculate(activeField, percentage, state, lastManualWeightField,
                        activeField, isMerchantMode);
                updateRelatedStrings(activeField);
                updateUI();
            }
        };

        for (int id : ids) {
            binding.getRoot().findViewById(id).setOnClickListener(karatListener);
        }
    }

    private double getKaratPercentage(int k) {
        switch (k) {
            case 24:
                return 99.99;
            case 22:
                return 91.66;
            case 20:
                return 83.33;
            case 18:
                return 75.00;
            case 14:
                return 58.33;
            case 9:
                return 37.50;
            default:
                return 0.0;
        }
    }

    private void animateKeyTap(View v) {
        v.performHapticFeedback(android.view.HapticFeedbackConstants.VIRTUAL_KEY);
        ObjectAnimator sX = ObjectAnimator.ofFloat(v, "scaleX", 1f, 0.9f, 1f);
        ObjectAnimator sY = ObjectAnimator.ofFloat(v, "scaleY", 1f, 0.9f, 1f);
        AnimatorSet set = new AnimatorSet();
        set.playTogether(sX, sY);
        set.setDuration(120);
        set.start();
    }

    private void setupFieldListeners() {
        for (String field : FIELDS) {
            ItemDisplayFieldBinding fb = fieldBindings.get(field);

            // Gesture detector for double tap
            GestureDetector detector = new GestureDetector(this, new GestureDetector.SimpleOnGestureListener() {
                @Override
                public boolean onSingleTapConfirmed(MotionEvent e) {
                    onFieldClicked(field);
                    return true;
                }

                @Override
                public boolean onDoubleTap(MotionEvent e) {
                    onFieldDoubleClicked(field);
                    return true;
                }

                @Override
                public boolean onFling(MotionEvent e1, MotionEvent e2, float velocityX, float velocityY) {
                    if (Math.abs(velocityX) > Math.abs(velocityY) && Math.abs(velocityX) > 50) { // Reduced threshold
                        fb.getRoot().performHapticFeedback(android.view.HapticFeedbackConstants.LONG_PRESS);
                        onFieldSwiped(field);
                        return true;
                    }
                    return false;
                }
            });

            fb.getRoot().setOnTouchListener((v, event) -> {
                detector.onTouchEvent(event);
                return true;
            });
        }
    }

    // ... other methods ...

    private void updateUI() {
        // Animate layout changes only if not locked (avoids shake conflict)
        if (lockedField == null) {
            android.transition.AutoTransition transition = new android.transition.AutoTransition();
            transition.excludeTarget(R.id.textValue, true);
            transition.excludeTarget(R.id.flipContainer, true);
            transition.excludeTarget(R.id.shimmerOverlay, true);
            android.transition.TransitionManager.beginDelayedTransition(binding.getRoot(), transition);
        }

        boolean isEnriching = state.goldCarat < state.targetCarat;

        // ... error logic ...

        // Update Fields
        for (String f : FIELDS) {
            ItemDisplayFieldBinding fb = fieldBindings.get(f);

            boolean isActive = f.equals(activeField);
            boolean isLocked = f.equals(lockedField);
            boolean isAlloyCarat = f.equals("alloyCarat");

            String baseStr = inputStrings.get("goldCarat");
            String goalStr = inputStrings.get("targetCarat");
            boolean isBaseValid = isValidInput(baseStr);
            boolean isGoalValid = isValidInput(goalStr);

            if (isBaseValid && isGoalValid) {
                // Only update the 'wait' state when we have valid numbers to check
                lastValidAlloyDisabled = (state.goldCarat > state.targetCarat);
            }

            // Persistence: Use the last known valid state if inputs are cleared
            boolean isAlloyInactive = isMerchantMode && (f.equals("alloyCarat") || f.equals("alloyWeight"));
            boolean isDisabled = (isAlloyCarat && lastValidAlloyDisabled) || isAlloyInactive;

            // Value
            String valStr = inputStrings.get(f);

            // If active, show typed string. If input is empty, show ""
            // BUT if active, we should NOT convert.
            // If NOT active/locked, we show formatted value.

            if (!isActive && !isLocked) {
                double val = getFieldValue(f);

                // If value is 0, display as empty string (except if active, handled elsewhere)
                // EXCEPTION: Alloy Carat should display "0.00" if 0.0 (requested by user)
                if (val == 0.0 && !f.equals("alloyCarat")) {
                    valStr = "";
                } else {
                    if (!f.contains("Carat") && isOunces) {
                        val = val / OZ_CONVERSION;
                    }

                    int prec = isCaratField(f) ? 2 : weightPrecision;
                    valStr = String.format("%." + prec + "f", val);
                }
            } else {
                // Active/Locked: Show input string directly?
                // If we switched units while active, the input string is still in GRAMS (base).
                // We should probably clear input string or convert it on toggle.
                // For now, let's assume inputStrings are always in core unit (GRAMS) if we
                // store them?
                // Wait, inputStrings store what user TYPED.
                // If user types "10" in grams mode, inputString is "10". State is 10.
                // If toggled to Oz, we should convert inputString? Or just clear it?
                // React app probably converts active input too.

                // Let's keep it simple: When toggling (in toggleUnits), we don't change
                // inputStrings.
                // But in updateUI, we must display properly.
                // If active, we usually show `inputStrings.get(f)`.
                // If we want to support conversion of typed text, we need to parse, convert,
                // and update string.

                // Simpler approach:
                // If active/locked, we still show the stored input string which is technically
                // "raw value".
                // BUT if unit changed, 10g should ideally become 0.32oz.
                // Let's implement inputString conversion in toggleUnits to be safe, creating a
                // helper.
                // For this block, just display valStr.
            }

            if (valStr == null)
                valStr = "";

            // ... rest of updateUI ...
            if (!isActive && !isLocked) {
                animateTextChange(fb, valStr);
            } else {
                fb.textValue.setText(valStr);
            }

            boolean isDependent = !isCaratField(f) && !f.equals(lastManualWeightField) && !f.equals(activeField);
            if (isDependent && !isLocked) {
                startTextPanAnimation(f);
            } else {
                stopTextPanAnimation(f);
            }

            // Dual Category Label Highlighting
            boolean isCarat = isCaratField(f);
            boolean isHighlighted = (isCarat && f.equals(activeCaratField))
                    || (!isCarat && f.equals(activeWeightField));

            if (isHighlighted && !isDisabled) {
                // Highlight labels of currently selected Carat and Weight fields
                fb.textLabel.setTextColor(Color.WHITE); // Glow White for selection
                fb.textLabel.setTypeface(null, Typeface.BOLD);
            } else {
                // Normal state for others
                fb.textLabel.setTextColor(Color.parseColor("#E5C76B")); // Luxury Gold default
                fb.textLabel.setTypeface(null, Typeface.NORMAL);
            }

            // Apply selected-state background for highlighted fields (L1 only)
            if (isHighlighted && !isDisabled) {
                if (isCarat) {
                    fb.getRoot().setBackgroundResource(R.drawable.bg_field_selected_carat);
                } else {
                    fb.getRoot().setBackgroundResource(R.drawable.bg_field_selected_weight);
                }
            } else {
                fb.getRoot().setBackgroundResource(R.drawable.bg_field_premium);
            }

            if (isActive) {
                fb.textValue.setAlpha(1.0f);
                fb.getRoot().setAlpha(1.0f);
            } else {
                if (isLocked) {
                    fb.textValue.setAlpha(1.0f);
                    fb.getRoot().setAlpha(1.0f);
                } else if (isDisabled) {
                    fb.textValue.setAlpha(0.2f);
                    fb.getRoot().setAlpha(0.4f);
                } else {
                    fb.textValue.setAlpha(0.95f);
                    fb.getRoot().setAlpha(0.95f);
                }
            }
        }

        // Final pass for categorical breathing effects on Highlighed Labels
        for (String f : FIELDS) {
            ItemDisplayFieldBinding fb = fieldBindings.get(f);
            if (fb == null)
                continue;
            boolean isCarat = isCaratField(f);
            boolean isHighlighted = (isCarat && f.equals(activeCaratField))
                    || (!isCarat && f.equals(activeWeightField));

            // Only highlighted labels breathe
            if (isHighlighted && !activeField.equals("alloyCarat")
                    && !(f.equals("alloyCarat") && lastValidAlloyDisabled)) {
                startLabelBreathingEffect(f);
            } else {
                stopLabelBreathingEffect(f);
            }
        }

        // Update Karat Buttons State
        boolean isCaratActive = isCaratField(activeField);
        binding.karatContainer.setAlpha(isCaratActive ? 1.0f : 0.3f);
        for (int i = 0; i < binding.karatContainer.getChildCount(); i++) {
            binding.karatContainer.getChildAt(i).setEnabled(isCaratActive);
        }

        // ... status bar ...
    }

    private void startLabelBreathingEffect(String field) {
        boolean isCarat = isCaratField(field);
        ObjectAnimator current = isCarat ? activeCaratAnimator : activeWeightAnimator;

        // If already animating this category, check if it's the SAME field
        if (current != null && field.equals(current.getTarget()))
            return;

        // Stop previous if target changed
        stopLabelBreathingEffect(field);

        ItemDisplayFieldBinding fb = fieldBindings.get(field);
        if (fb == null)
            return;

        View label = fb.textLabel;
        // Enhanced Breathing: Clearer pulse (alpha 1.0 to 0.4), catchier rhythm (800ms)
        ObjectAnimator pulse = ObjectAnimator.ofFloat(label, "alpha", 1.0f, 0.4f);
        pulse.setDuration(800);
        pulse.setRepeatMode(ValueAnimator.REVERSE);
        pulse.setRepeatCount(ValueAnimator.INFINITE);
        pulse.setInterpolator(new android.view.animation.AccelerateDecelerateInterpolator());
        pulse.start();

        if (isCarat)
            activeCaratAnimator = pulse;
        else
            activeWeightAnimator = pulse;
    }

    private void stopLabelBreathingEffect(String field) {
        boolean isCarat = isCaratField(field);
        ObjectAnimator anim = isCarat ? activeCaratAnimator : activeWeightAnimator;

        if (anim != null) {
            anim.cancel();
            // Reset alpha of the target that was just canceled
            View target = (View) anim.getTarget();
            if (target != null)
                target.setAlpha(1.0f);

            if (isCarat)
                activeCaratAnimator = null;
            else
                activeWeightAnimator = null;
        }
    }

    private void onFieldDoubleClicked(String field) {
        // Prevent clearing if Alloy Carat is disabled
        if (field.equals("alloyCarat") && lastValidAlloyDisabled) {
            int tipResId;
            switch (currentLanguage) {
                case "ta":
                    tipResId = R.string.tip_cannot_clear_disabled_ta;
                    break;
                case "hi":
                    tipResId = R.string.tip_cannot_clear_disabled_hi;
                    break;
                case "te":
                    tipResId = R.string.tip_cannot_clear_disabled_te;
                    break;
                case "kn":
                    tipResId = R.string.tip_cannot_clear_disabled_kn;
                    break;
                case "ml":
                    tipResId = R.string.tip_cannot_clear_disabled_ml;
                    break;
                default:
                    tipResId = R.string.tip_cannot_clear_disabled_en;
                    break;
            }
            updateStatusBarTip(tipResId);
            // startShakeAnimation(field); // Removed as per request
            return;
        }

        // Update categorical tracking
        if (isCaratField(field)) {
            activeCaratField = field;
        } else {
            activeWeightField = field;
        }

        // Reset field to empty
        inputStrings.put(field, "");
        lockedField = field;
        activeField = field;

        // Force state update only if it makes sense.
        // For Alloy Carat persistence, if we clear a Carat field, we WAIT.
        if (isValidInput("")) { // This will be false, so we skip calculation on clear
            lastManualWeightField = field.contains("Weight") ? field : "goldWeight";
            state = GoldCalculatorLogic.calculate(field, 0, state, lastManualWeightField, field, isMerchantMode);
            updateRelatedStrings(field);
        }
        // If we skip calculation, the 'state' remains at previous valid values.

        updateUI();
        startShakeAnimation(field);
        updateStatusBarTip();
    }

    private void onFieldClicked(String field) {
        // Prevent changing field if one is locked
        if (lockedField != null && !lockedField.equals(field)) {
            // Feedback: Shake the locked field (Now strictly Vertical)
            startShakeAnimation(lockedField);
            int overrideTip = 0;
            switch (currentLanguage) {
                case "ta":
                    overrideTip = R.string.tip_entry_required_ta;
                    break;
                default:
                    overrideTip = R.string.tip_entry_required_en;
                    break;
            }
            updateStatusBarTip(overrideTip);
            return;
        }

        // Validate current active field before allowing focus change
        if (!field.equals(activeField)) {
            String currentValue = inputStrings.get(activeField);

            // Check if current field is empty or just "0"
            if (currentValue == null || currentValue.isEmpty() || currentValue.equals("0")) {
                updateStatusBarTip();
                startShakeAnimation(activeField);
                return;
            }

            // Check if current field has incomplete decimal (ends with ".")
            if (currentValue.endsWith(".")) {
                int overrideTip = 0;
                switch (currentLanguage) {
                    case "ta":
                        overrideTip = R.string.tip_decimal_ta;
                        break;
                    default:
                        overrideTip = R.string.tip_decimal_en;
                        break;
                }
                updateStatusBarTip(overrideTip);
                startShakeAnimation(activeField);
                return;
            }

            // Validate it's a proper number
            try {
                double val = Double.parseDouble(currentValue);
                if (val == 0.0) {
                    updateStatusBarTip();
                    startShakeAnimation(activeField);
                    return;
                }
            } catch (NumberFormatException e) {
                int overrideTip = 0;
                switch (currentLanguage) {
                    case "ta":
                        overrideTip = R.string.tip_invalid_ta;
                        break;
                    default:
                        overrideTip = R.string.tip_invalid_en;
                        break;
                }
                updateStatusBarTip(overrideTip);
                startShakeAnimation(activeField);
                return;
            }
        }

        // Logic: Alloy Carat disabled if Base <= Goal
        if (field.equals("alloyCarat")) {
            if (lastValidAlloyDisabled) {
                // If it was disabled, stay disabled until valid input unlocks it
                int overrideTip = 0;
                switch (currentLanguage) {
                    case "ta":
                        overrideTip = R.string.tip_alloy_carat_exclusive_ta;
                        break;
                    case "hi":
                        overrideTip = R.string.tip_alloy_carat_exclusive_hi;
                        break;
                    case "te":
                        overrideTip = R.string.tip_alloy_carat_exclusive_te;
                        break;
                    case "kn":
                        overrideTip = R.string.tip_alloy_carat_exclusive_kn;
                        break;
                    default:
                        overrideTip = R.string.tip_alloy_carat_exclusive_en;
                        break;
                }
                updateStatusBarTip(overrideTip);
                return;
            }
        }

        boolean changed = !field.equals(activeField);
        activeField = field;

        // Update categorical tracking
        if (isCaratField(field)) {
            activeCaratField = field;
        } else {
            activeWeightField = field;
        }

        // Fix: Update anchor weight field on click so calculations respect the last
        // touched weight
        if (!isCaratField(activeField)) {
            lastManualWeightField = activeField;
        }

        // Bug Fix: If active field has no raw input (e.g. freshly clicked), populate it
        // with
        // the current display value so it's not empty text.
        String currentInput = inputStrings.get(activeField);
        if (currentInput == null || currentInput.isEmpty()) {
            double val = getFieldValue(activeField);
            // Special handling for Ounces if not a carat field
            if (!activeField.contains("Carat") && isOunces) {
                val = val / OZ_CONVERSION;
            }
            int prec = isCaratField(activeField) ? 2 : weightPrecision;
            // Use Locale.US to ensure dot separator
            inputStrings.put(activeField, String.format(java.util.Locale.US, "%." + prec + "f", val));
        }

        updateUI();
        updateStatusBarTip();

        if (changed) {
            ItemDisplayFieldBinding fb = fieldBindings.get(activeField);
            if (fb != null)
                animatePopup(fb.getRoot());
        }
    }

    private void animatePopup(View v) {
        ObjectAnimator sX = ObjectAnimator.ofFloat(v, "scaleX", 1f, 1.08f, 1f);
        ObjectAnimator sY = ObjectAnimator.ofFloat(v, "scaleY", 1f, 1.08f, 1f);
        AnimatorSet set = new AnimatorSet();
        set.playTogether(sX, sY);
        set.setDuration(700); // Increased time
        set.setInterpolator(new AnticipateOvershootInterpolator()); // More catchy
        set.start();
    }

    // NEED TO UPDATE toggleUnits to convert input strings!

    private void setupFieldBindings() {
        fieldBindings.put("goldCarat", ItemDisplayFieldBinding.bind(binding.fieldGoldCarat.getRoot()));
        fieldBindings.put("goldWeight", ItemDisplayFieldBinding.bind(binding.fieldGoldWeight.getRoot()));
        fieldBindings.put("alloyCarat", ItemDisplayFieldBinding.bind(binding.fieldAlloyCarat.getRoot()));
        fieldBindings.put("alloyWeight", ItemDisplayFieldBinding.bind(binding.fieldAlloyWeight.getRoot()));
        fieldBindings.put("targetCarat", ItemDisplayFieldBinding.bind(binding.fieldTargetCarat.getRoot()));
        fieldBindings.put("totalWeight", ItemDisplayFieldBinding.bind(binding.fieldTotalWeight.getRoot()));

        setFieldLabels();
    }

    private void initializeState() {
        state = new AlloyState();
        inputStrings.clear();
        lockedField = null;
        lastManualWeightField = "goldWeight";
        activeField = "goldWeight";
        activeCaratField = "goldCarat";
        activeWeightField = "goldWeight";
        lastValidAlloyDisabled = false; // Reset this too

        // Default Base Weight 10.000, Base Carat 99.99
        state.goldWeight = 10.0;
        inputStrings.put("goldWeight", String.format(java.util.Locale.US, "%." + weightPrecision + "f", 10.0));

        state.goldCarat = 99.99;
        inputStrings.put("goldCarat", "99.99");

        // Explicitly set Alloy Carat to 0.00 and Disabled
        state.alloyCarat = 0.0;
        inputStrings.put("alloyCarat", "0.00");
        lastValidAlloyDisabled = true;

        // Trigger calculation (will likely result in incomplete state until Target
        // Carat is added)
        // But ensures internal consistency
        state = GoldCalculatorLogic.calculate("goldWeight", 10.0, state, lastManualWeightField, "goldWeight",
                isMerchantMode);
        state = GoldCalculatorLogic.calculate("goldCarat", 99.99, state, lastManualWeightField, "goldCarat",
                isMerchantMode);
    }

    private boolean isCaratField(String f) {
        return f.toLowerCase().contains("carat");
    }

    private void onFieldSwiped(String field) {
        // Prevent swiping if Alloy Carat is disabled
        if (field.equals("alloyCarat") && lastValidAlloyDisabled) {
            int tipResId;
            switch (currentLanguage) {
                case "ta":
                    tipResId = R.string.tip_cannot_clear_disabled_ta;
                    break;
                case "hi":
                    tipResId = R.string.tip_cannot_clear_disabled_hi;
                    break;
                case "te":
                    tipResId = R.string.tip_cannot_clear_disabled_te;
                    break;
                case "kn":
                    tipResId = R.string.tip_cannot_clear_disabled_kn;
                    break;
                case "ml":
                    tipResId = R.string.tip_cannot_clear_disabled_ml;
                    break;
                default:
                    tipResId = R.string.tip_cannot_clear_disabled_en;
                    break;
            }
            updateStatusBarTip(tipResId);
            // startShakeAnimation(field); // Removed as per request
            return;
        }

        ItemDisplayFieldBinding fb = fieldBindings.get(field);
        if (fb == null)
            return;

        fb.getRoot().performHapticFeedback(android.view.HapticFeedbackConstants.LONG_PRESS);

        // Swipe to Empty Animation (slide out and clear)
        ObjectAnimator slideOut = ObjectAnimator.ofFloat(fb.textValue, "translationX", 0f, 500f);
        slideOut.setDuration(300);
        slideOut.addListener(new AnimatorListenerAdapter() {
            @Override
            public void onAnimationEnd(Animator animation) {
                onFieldDoubleClicked(field);
                fb.textValue.setTranslationX(-500f);
                ObjectAnimator slideIn = ObjectAnimator.ofFloat(fb.textValue, "translationX", -500f, 0f);
                slideIn.setDuration(300);
                slideIn.start();
            }
        });
        slideOut.start();
    }

    private void setMerchantMode(boolean on) {
        if (this.isMerchantMode == on)
            return;
        this.isMerchantMode = on;
        TextView title = findViewById(R.id.appTitle);
        if (on) {
            title.setText("GOLDSMITH - WASTAGE MODE");
            title.setTextColor(Color.parseColor("#F59E0B"));
            binding.btnMerchant.setBackgroundResource(R.drawable.bg_header_button_pill_amber);
            binding.btnMerchant.setTextColor(Color.parseColor("#FFFFFF"));
            binding.btnMerchant.setText("Wastage ✓");
        } else {
            title.setText("GOLDSMITH SUPER PRO");
            title.setTextColor(Color.parseColor("#E5C76B"));
            binding.btnMerchant.setBackgroundResource(R.drawable.bg_header_button_pill);
            binding.btnMerchant.setTextColor(Color.parseColor("#2A1E00"));
            binding.btnMerchant.setText("Wastage");
            String tc = inputStrings.get("targetCarat");
            if (tc != null) {
                try {
                    if (Double.parseDouble(tc) > 100)
                        inputStrings.put("targetCarat", "100.00");
                } catch (Exception e) {
                }
            }
        }
    }

    private void handleKeyPress(String key) {
        // Prevent input if Alloy Carat is disabled
        if (activeField.equals("alloyCarat") && lastValidAlloyDisabled) {
            int tipResId;
            switch (currentLanguage) {
                case "ta":
                    tipResId = R.string.tip_cannot_clear_disabled_ta;
                    break;
                case "hi":
                    tipResId = R.string.tip_cannot_clear_disabled_hi;
                    break;
                case "te":
                    tipResId = R.string.tip_cannot_clear_disabled_te;
                    break;
                case "kn":
                    tipResId = R.string.tip_cannot_clear_disabled_kn;
                    break;
                case "ml":
                    tipResId = R.string.tip_cannot_clear_disabled_ml;
                    break;
                default:
                    tipResId = R.string.tip_cannot_clear_disabled_en;
                    break;
            }
            updateStatusBarTip(tipResId);
            // startShakeAnimation("alloyCarat"); // Removed as per request
            return;
        }

        String current = inputStrings.get(activeField);
        if (current == null)
            current = "";
        String next = current;

        if (key.equals("backspace")) {
            if (current.length() > 0) {
                next = current.substring(0, current.length() - 1);
                if (next.isEmpty()) {
                    lockedField = activeField;
                }
            } else {
                lockedField = activeField;
            }
        } else if (key.equals(".")) {
            if (!current.contains(".")) {
                next = current.isEmpty() ? "0." : current + ".";
            }
        } else {
            // Number
            if (current.contains(".")) {
                String[] parts = current.split("\\.");
                int precision = isCaratField(activeField) ? 2 : weightPrecision;
                if (parts.length > 1 && parts[1].length() >= precision)
                    return;
            }
            if (current.equals("0"))
                next = key;
            else
                next = current + key;
        }

        // Validate 100% (or 200% for Merchant)
        if (isCaratField(activeField) && !next.isEmpty()) {
            try {
                double v = Double.parseDouble(next);
                boolean isTarget = activeField.equals("targetCarat");
                double limit = isTarget ? 200.0 : 100.0;
                if (v > limit)
                    return;

                if (isTarget) {
                    if (v > 100 && !isMerchantMode)
                        setMerchantMode(true);
                    else if (v <= 100 && isMerchantMode)
                        setMerchantMode(false);
                }
            } catch (NumberFormatException e) {
            }
        }

        // ... existing handleKeyPress logic ...

        inputStrings.put(activeField, next);

        // Stop shake if user is typing in the shaking field
        if (activeField.equals(animatingField)) {
            stopShakeAnimation();
        }

        // Unlock if typing
        if (lockedField != null && lockedField.equals(activeField) && !next.isEmpty()) {
            lockedField = null;
        }

        try {
            if (isValidInput(next)) {
                double val = Double.parseDouble(next);
                if (!isCaratField(activeField)) {
                    lastManualWeightField = activeField;
                    // If in Ounces mode, convert the input (which is in Oz) to Grams for
                    // calculation
                    if (isOunces) {
                        val = val * OZ_CONVERSION;
                    }
                }

                state = GoldCalculatorLogic.calculate(activeField, val, state, lastManualWeightField, activeField,
                        isMerchantMode);
                // Update input strings for OTHER fields
                updateRelatedStrings(activeField);
            } else {
                // Invalid input (empty or "."): Wait.
                // We don't update state, so Alloy Carat value persists.
            }
        } catch (NumberFormatException e) {
            // Ignore
        }

        updateUI();
        updateStatusBarTip();
    }

    private void updateRelatedStrings(String sourceField) {
        // Logic from React: updateRelatedStrings
        // We sync inputStrings with state values for all except sourceField
        // But only if they are not being edited... actually React updates all others.

        for (String f : FIELDS) {
            if (!f.equals(sourceField)) {
                double val = getFieldValue(f);
                int prec = isCaratField(f) ? 2 : weightPrecision;

                // For weight fields, if we are in Oz mode, the state is in Grams, so convert
                if (!isCaratField(f) && isOunces) {
                    val = val / OZ_CONVERSION;
                }

                inputStrings.put(f, String.format("%." + prec + "f", val));
            }
        }
    }

    private void startShakeAnimation(String field) {
        if (field.equals(animatingField))
            return;
        stopShakeAnimation();

        ItemDisplayFieldBinding fb = fieldBindings.get(field);
        if (fb == null)
            return;

        View target = fb.getRoot();

        // 0.5s shake + 2.5s pause = 3.0s (3000ms)
        // Shake sequence (up and down)
        float delta = 2f * getResources().getDisplayMetrics().density; // 2 pixels

        Keyframe[] frames = new Keyframe[13];
        frames[0] = Keyframe.ofFloat(0f, 0f);
        frames[1] = Keyframe.ofFloat(0.0166f, -delta);
        frames[2] = Keyframe.ofFloat(0.0333f, delta);
        frames[3] = Keyframe.ofFloat(0.05f, -delta);
        frames[4] = Keyframe.ofFloat(0.0666f, delta);
        frames[5] = Keyframe.ofFloat(0.0833f, -delta);
        frames[6] = Keyframe.ofFloat(0.1f, delta);
        frames[7] = Keyframe.ofFloat(0.1166f, -delta);
        frames[8] = Keyframe.ofFloat(0.1333f, delta);
        frames[9] = Keyframe.ofFloat(0.15f, -delta);
        frames[10] = Keyframe.ofFloat(0.1666f, 0f);
        frames[11] = Keyframe.ofFloat(0.1667f, 0f); // Explicitly mark end of shake
        frames[12] = Keyframe.ofFloat(1f, 0f); // Stay at 0 until 3000ms

        PropertyValuesHolder pvh = PropertyValuesHolder.ofKeyframe(View.TRANSLATION_Y, frames);
        // currentShakeAnimator = ObjectAnimator.ofPropertyValuesHolder(target, pvh); //
        // Removed
        // currentShakeAnimator.setDuration(3000); // Removed
        // currentShakeAnimator.setRepeatCount(ValueAnimator.INFINITE); // Removed
        // currentShakeAnimator.start(); // Removed
        animatingField = field;
    }

    private void stopShakeAnimation() {
        // if (currentShakeAnimator != null) { // Removed
        // currentShakeAnimator.cancel(); // Removed
        // currentShakeAnimator = null; // Removed
        // } // Removed
        if (animatingField != null) {
            ItemDisplayFieldBinding fb = fieldBindings.get(animatingField);
            if (fb != null) {
                fb.getRoot().setTranslationY(0);
            }
            animatingField = null;
        }
    }

    private void animateTextChange(final ItemDisplayFieldBinding fb, final String newText) {
        final TextView view = fb.textValue;
        if (view.getText().toString().equals(newText))
            return;

        // Shimmer Overlay Sweeping Animation
        final View shimmer = fb.shimmerOverlay;
        shimmer.setAlpha(1f);
        // Translate strongly from left to right across the slanted view
        ObjectAnimator shimmerAnim = ObjectAnimator.ofFloat(shimmer, "translationX", -400f, 1500f);
        shimmerAnim.setDuration(850);
        shimmerAnim.setInterpolator(new android.view.animation.AccelerateDecelerateInterpolator());
        shimmerAnim.addListener(new AnimatorListenerAdapter() {
            @Override
            public void onAnimationEnd(Animator animation) {
                shimmer.setAlpha(0f);
                // Reset translation
                shimmer.setTranslationX(-400f);
            }
        });
        shimmerAnim.start();

        final String oldText = view.getText().toString();
        view.setVisibility(android.view.View.INVISIBLE);
        fb.flipContainer.setVisibility(android.view.View.VISIBLE);
        fb.flipContainer.removeAllViews();

        final int maxLen = Math.max(oldText.length(), newText.length());

        for (int i = 0; i < maxLen; i++) {
            char oldC = (i < oldText.length()) ? oldText.charAt(i) : ' ';
            char newC = (i < newText.length()) ? newText.charAt(i) : ' ';

            final TextView charTv = new TextView(this);
            charTv.setLayoutParams(new android.widget.LinearLayout.LayoutParams(
                    android.widget.LinearLayout.LayoutParams.WRAP_CONTENT,
                    android.widget.LinearLayout.LayoutParams.WRAP_CONTENT));
            charTv.setTextSize(android.util.TypedValue.COMPLEX_UNIT_PX, view.getTextSize());
            charTv.setTypeface(view.getTypeface());
            charTv.setTextColor(view.getCurrentTextColor());
            charTv.setIncludeFontPadding(view.getIncludeFontPadding());
            charTv.setText(String.valueOf(oldC));

            // Add gradient if present
            if (view.getTag(R.id.textValue) != null) {
                charTv.getPaint().setShader((android.graphics.LinearGradient) view.getTag(R.id.textValue));
            }

            fb.flipContainer.addView(charTv);

            ObjectAnimator flipOut = ObjectAnimator.ofFloat(charTv, "rotationY", 0f, 90f);
            flipOut.setDuration(200);
            flipOut.setStartDelay(i * 50); // 50ms stagger per char

            final int index = i;
            flipOut.addListener(new AnimatorListenerAdapter() {
                @Override
                public void onAnimationEnd(Animator animation) {
                    charTv.setText(String.valueOf(newC));
                    charTv.setRotationY(-90f);
                    ObjectAnimator flipIn = ObjectAnimator.ofFloat(charTv, "rotationY", -90f, 0f);
                    flipIn.setDuration(200);
                    if (index == maxLen - 1) {
                        flipIn.addListener(new AnimatorListenerAdapter() {
                            @Override
                            public void onAnimationEnd(Animator a) {
                                view.setText(newText);
                                view.setVisibility(android.view.View.VISIBLE);
                                fb.flipContainer.setVisibility(android.view.View.GONE);
                                fb.flipContainer.removeAllViews();
                            }
                        });
                    }
                    flipIn.start();
                }
            });
            flipOut.start();
        }
    }

    private double getFieldValue(String f) {
        switch (f) {
            case "goldCarat":
                return state.goldCarat;
            case "goldWeight":
                return state.goldWeight;
            case "alloyCarat":
                return state.alloyCarat;
            case "alloyWeight":
                return state.alloyWeight;
            case "targetCarat":
                return state.targetCarat;
            case "totalWeight":
                return state.totalWeight;
            default:
                return 0;
        }
    }

    private void setFieldValue(String f, double v) {
        // This is only helper, real logic is in CalculatorLogic
    }

    private boolean isValidInput(String s) {
        if (s == null || s.isEmpty())
            return false;
        if (s.equals("."))
            return false;
        return true;
    }

    // ================================================================
    // =================== LEVEL 2: MULTI-MIX =========================
    // ================================================================

    private void setupL2FieldBindings() {
        l2FieldBindings.put("mix1Carat", ItemDisplayFieldBinding.bind(binding.fieldMix1Carat.getRoot()));
        l2FieldBindings.put("mix1Weight", ItemDisplayFieldBinding.bind(binding.fieldMix1Weight.getRoot()));
        l2FieldBindings.put("mix2Carat", ItemDisplayFieldBinding.bind(binding.fieldMix2Carat.getRoot()));
        l2FieldBindings.put("mix2Weight", ItemDisplayFieldBinding.bind(binding.fieldMix2Weight.getRoot()));
        l2FieldBindings.put("mix3Carat", ItemDisplayFieldBinding.bind(binding.fieldMix3Carat.getRoot()));
        l2FieldBindings.put("mix3Weight", ItemDisplayFieldBinding.bind(binding.fieldMix3Weight.getRoot()));
        setL2FieldLabels();
    }

    private void setL2FieldLabels() {
        String weightSuffix = isOunces ? "Oz" : "G";
        String[] itemLabels = { "ITEM 1 CARAT", "ITEM 1 WEIGHT", "ITEM 2 CARAT", "ITEM 2 WEIGHT",
                "ITEM 3 CARAT", "ITEM 3 WEIGHT" };

        // Color pairs per row
        int[][] rowColors = {
                { R.color.amber_200, R.color.amber_400 }, // Item 1
                { R.color.pink_300, R.color.orange_400 }, // Item 2
                { R.color.emerald_300, R.color.sky_400 } // Item 3
        };

        for (int i = 0; i < L2_FIELDS.length; i++) {
            ItemDisplayFieldBinding fb = l2FieldBindings.get(L2_FIELDS[i]);
            if (fb == null)
                continue;

            // Remove separator line and background solely for L2 fields
            fb.labelSeparator.setVisibility(View.GONE);
            fb.headerContainer.setBackground(null);

            fb.textLabel.setText(itemLabels[i]);
            fb.textLabel.setTextColor(Color.parseColor("#80A0B0"));

            boolean isCarat = L2_FIELDS[i].contains("Carat");
            fb.textSuffix.setText(isCarat ? "%" : weightSuffix);
            fb.textSuffix.setTextColor(Color.parseColor("#C5A059"));

            if (isCarat) {
                fb.valueContainer.setGravity(android.view.Gravity.CENTER);
            } else {
                fb.valueContainer.setGravity(android.view.Gravity.END | android.view.Gravity.CENTER_VERTICAL);
            }

            int row = i / 2;
            int col = i % 2;
            int colorRes = rowColors[row][col];
            fb.textValue.setTextColor(ContextCompat.getColor(this, colorRes));
            fb.textValue.setTextSize(android.util.TypedValue.COMPLEX_UNIT_SP, 18);
            fb.textLabel.setTextSize(android.util.TypedValue.COMPLEX_UNIT_SP, 8);
            fb.textSuffix.setTextSize(android.util.TypedValue.COMPLEX_UNIT_SP, 10);
            applyMetallicGradient(fb.textValue, colorRes);
        }
    }

    private void initializeL2State() {
        for (int i = 0; i < 3; i++) {
            mixItems[i] = new MixItem();
        }
        l2InputStrings.clear();
        for (String f : L2_FIELDS) {
            l2InputStrings.put(f, "");
        }
        l2ActiveField = "mix1Carat";
        if (currentLevel == 2) {
            activeField = l2ActiveField;
        }
    }

    private void setupL2FieldListeners() {
        for (String field : L2_FIELDS) {
            ItemDisplayFieldBinding fb = l2FieldBindings.get(field);
            if (fb == null)
                continue;

            android.view.GestureDetector detector = new android.view.GestureDetector(this,
                    new android.view.GestureDetector.SimpleOnGestureListener() {
                        @Override
                        public boolean onSingleTapConfirmed(MotionEvent e) {
                            onL2FieldClicked(field);
                            return true;
                        }

                        @Override
                        public boolean onDoubleTap(MotionEvent e) {
                            onL2FieldDoubleClicked(field);
                            return true;
                        }

                        @Override
                        public boolean onFling(MotionEvent e1, MotionEvent e2, float velocityX, float velocityY) {
                            if (Math.abs(velocityX) > Math.abs(velocityY) && Math.abs(velocityX) > 50) {
                                fb.getRoot().performHapticFeedback(android.view.HapticFeedbackConstants.LONG_PRESS);
                                onL2FieldSwiped(field);
                                return true;
                            }
                            return false;
                        }
                    });

            fb.getRoot().setOnTouchListener((v, event) -> {
                detector.onTouchEvent(event);
                return true;
            });
        }
    }

    private void onL2FieldClicked(String field) {
        if (currentLevel != 2)
            return;

        l2ActiveField = field;
        activeField = field;

        // Populate input string if empty
        String currentInput = l2InputStrings.get(field);
        if (currentInput == null || currentInput.isEmpty()) {
            int row = getL2RowIndex(field);
            boolean isCarat = field.contains("Carat");
            double val = isCarat ? mixItems[row].carat : mixItems[row].weight;
            if (!isCarat && isOunces) {
                val = val / OZ_CONVERSION;
            }
            int prec = isCarat ? 2 : weightPrecision;
            if (val > 0.0001) {
                l2InputStrings.put(field, String.format(java.util.Locale.US, "%." + prec + "f", val));
            }
        }

        updateL2UI();
        updateStatusBarTip();

        ItemDisplayFieldBinding fb = l2FieldBindings.get(field);
        if (fb != null)
            animatePopup(fb.getRoot());
    }

    private void onL2FieldDoubleClicked(String field) {
        if (currentLevel != 2)
            return;

        l2ActiveField = field;
        activeField = field;
        l2InputStrings.put(field, "");

        // Clear corresponding mixItem value
        int row = getL2RowIndex(field);
        if (field.contains("Carat")) {
            mixItems[row].carat = 0.0;
        } else {
            mixItems[row].weight = 0.0;
        }

        calculateL2Result();
        updateL2UI();
        updateStatusBarTip();
    }

    private void onL2FieldSwiped(final String field) {
        final ItemDisplayFieldBinding fb = l2FieldBindings.get(field);
        if (fb == null)
            return;

        ObjectAnimator slideOut = ObjectAnimator.ofFloat(fb.textValue, "translationX", 0f, 500f);
        slideOut.setDuration(300);
        slideOut.addListener(new AnimatorListenerAdapter() {
            @Override
            public void onAnimationEnd(Animator animation) {
                onL2FieldDoubleClicked(field);
                fb.textValue.setTranslationX(-500f);
                ObjectAnimator slideIn = ObjectAnimator.ofFloat(fb.textValue, "translationX", -500f, 0f);
                slideIn.setDuration(300);
                slideIn.start();
            }
        });
        slideOut.start();
    }

    private int getL2RowIndex(String field) {
        if (field.startsWith("mix1"))
            return 0;
        if (field.startsWith("mix2"))
            return 1;
        if (field.startsWith("mix3"))
            return 2;
        return 0;
    }

    private void handleL2KeyPress(String key) {
        if (currentLevel != 2)
            return;

        String field = l2ActiveField;
        String current = l2InputStrings.get(field);
        if (current == null)
            current = "";
        String next = current;
        boolean isCarat = field.contains("Carat");

        if (key.equals("backspace")) {
            if (current.length() > 0) {
                next = current.substring(0, current.length() - 1);
            }
        } else if (key.equals(".")) {
            if (!current.contains(".")) {
                next = current.isEmpty() ? "0." : current + ".";
            }
        } else {
            // Number key
            if (current.contains(".")) {
                String[] parts = current.split("\\.");
                int precision = isCarat ? 2 : weightPrecision;
                if (parts.length > 1 && parts[1].length() >= precision)
                    return;
            }
            if (current.equals("0"))
                next = key;
            else
                next = current + key;
        }

        // Validate max 100% for carat
        if (isCarat && !next.isEmpty()) {
            try {
                double v = Double.parseDouble(next);
                if (v > 100)
                    return;
            } catch (NumberFormatException e) {
            }
        }

        l2InputStrings.put(field, next);

        // Parse and update mixItem
        int row = getL2RowIndex(field);
        try {
            if (isValidInput(next)) {
                double val = Double.parseDouble(next);
                if (isCarat) {
                    mixItems[row].carat = val;
                } else {
                    if (isOunces) {
                        mixItems[row].weight = val * OZ_CONVERSION;
                    } else {
                        mixItems[row].weight = val;
                    }
                }
            }
        } catch (NumberFormatException e) {
            // Ignore
        }

        calculateL2Result();
        updateL2UI();
        updateStatusBarTip();
    }

    private void calculateL2Result() {
        double[] result = MixCalculatorLogic.calculate(mixItems);
        double resultCarat = result[0];
        double totalWeight = result[1];

        String newCaratText = String.format("%.2f", resultCarat);
        double displayWeight = totalWeight;
        if (isOunces)
            displayWeight = totalWeight / OZ_CONVERSION;
        String newWeightText = String.format("%." + weightPrecision + "f", displayWeight);

        animateL2ResultTextChange(
                binding.getRoot().findViewById(R.id.resultCaratValue),
                binding.getRoot().findViewById(R.id.resultCaratFlipContainer),
                binding.getRoot().findViewById(R.id.l2ResultShimmerOverlay),
                newCaratText);

        animateL2ResultTextChange(
                binding.getRoot().findViewById(R.id.resultWeightValue),
                binding.getRoot().findViewById(R.id.resultWeightFlipContainer),
                null, // Only animate shimmer once per update
                newWeightText);

        TextView suffix = binding.getRoot().findViewById(R.id.resultWeightSuffix);
        if (suffix != null) {
            suffix.setText(isOunces ? " Oz" : " G");
        }
    }

    private void animateL2ResultTextChange(final TextView view, final android.widget.LinearLayout flipContainer,
            final View shimmer, final String newText) {
        if (view == null || flipContainer == null)
            return;
        if (view.getText().toString().equals(newText))
            return;

        // Shimmer Overlay Sweeping Animation
        if (shimmer != null) {
            shimmer.setAlpha(1f);
            ObjectAnimator shimmerAnim = ObjectAnimator.ofFloat(shimmer, "translationX", -400f, 1500f);
            shimmerAnim.setDuration(850);
            shimmerAnim.setInterpolator(new android.view.animation.AccelerateDecelerateInterpolator());
            shimmerAnim.addListener(new AnimatorListenerAdapter() {
                @Override
                public void onAnimationEnd(Animator animation) {
                    shimmer.setAlpha(0f);
                    shimmer.setTranslationX(-400f);
                }
            });
            shimmerAnim.start();
        }

        final String oldText = view.getText().toString();
        view.setVisibility(android.view.View.INVISIBLE);
        flipContainer.setVisibility(android.view.View.VISIBLE);
        flipContainer.removeAllViews();

        final int maxLen = Math.max(oldText.length(), newText.length());

        for (int i = 0; i < maxLen; i++) {
            char oldC = (i < oldText.length()) ? oldText.charAt(i) : ' ';
            char newC = (i < newText.length()) ? newText.charAt(i) : ' ';

            final TextView charTv = new TextView(this);
            charTv.setLayoutParams(new android.widget.LinearLayout.LayoutParams(
                    android.widget.LinearLayout.LayoutParams.WRAP_CONTENT,
                    android.widget.LinearLayout.LayoutParams.WRAP_CONTENT));
            charTv.setTextSize(android.util.TypedValue.COMPLEX_UNIT_PX, view.getTextSize());
            charTv.setTypeface(view.getTypeface());
            charTv.setTextColor(view.getCurrentTextColor());
            charTv.setIncludeFontPadding(view.getIncludeFontPadding());
            charTv.setText(String.valueOf(oldC));

            flipContainer.addView(charTv);

            ObjectAnimator flipOut = ObjectAnimator.ofFloat(charTv, "rotationY", 0f, 90f);
            flipOut.setDuration(200);
            flipOut.setStartDelay(i * 50);

            final int index = i;
            flipOut.addListener(new AnimatorListenerAdapter() {
                @Override
                public void onAnimationEnd(Animator animation) {
                    charTv.setText(String.valueOf(newC));
                    charTv.setRotationY(-90f);
                    ObjectAnimator flipIn = ObjectAnimator.ofFloat(charTv, "rotationY", -90f, 0f);
                    flipIn.setDuration(200);
                    if (index == maxLen - 1) {
                        flipIn.addListener(new AnimatorListenerAdapter() {
                            @Override
                            public void onAnimationEnd(Animator a) {
                                view.setText(newText);
                                view.setVisibility(android.view.View.VISIBLE);
                                flipContainer.setVisibility(android.view.View.GONE);
                                flipContainer.removeAllViews();
                            }
                        });
                    }
                    flipIn.start();
                }
            });
            flipOut.start();
        }
    }

    private void updateL2UI() {
        for (String f : L2_FIELDS) {
            ItemDisplayFieldBinding fb = l2FieldBindings.get(f);
            if (fb == null)
                continue;

            boolean isActive = f.equals(l2ActiveField);
            boolean isCarat = f.contains("Carat");
            int row = getL2RowIndex(f);

            // Determine display value
            String valStr;
            if (isActive) {
                valStr = l2InputStrings.get(f);
            } else {
                double val = isCarat ? mixItems[row].carat : mixItems[row].weight;
                if (!isCarat && isOunces) {
                    val = val / OZ_CONVERSION;
                }
                if (val <= 0.0001) {
                    valStr = "";
                } else {
                    int prec = isCarat ? 2 : weightPrecision;
                    valStr = String.format("%." + prec + "f", val);
                }
            }
            if (valStr == null)
                valStr = "";

            fb.textValue.setText(valStr);

            // Active styling
            if (isActive) {
                fb.getRoot().setAlpha(1.0f);
                fb.textValue.setAlpha(1.0f);
                fb.textLabel.setTextColor(Color.parseColor("#10B981"));
                fb.textLabel.setTypeface(null, Typeface.BOLD);
            } else {
                fb.getRoot().setAlpha(valStr.isEmpty() ? 0.5f : 0.85f);
                fb.textValue.setAlpha(0.9f);
                fb.textLabel.setTextColor(Color.parseColor("#80A0B0"));
                fb.textLabel.setTypeface(null, Typeface.NORMAL);
            }
        }

        // Update Karat Buttons (active for carat fields only)
        boolean isCaratActive = l2ActiveField.contains("Carat");
        binding.karatContainer.setAlpha(isCaratActive ? 1.0f : 0.3f);
        for (int i = 0; i < binding.karatContainer.getChildCount(); i++) {
            binding.karatContainer.getChildAt(i).setEnabled(isCaratActive);
        }

        calculateL2Result();
    }

}
