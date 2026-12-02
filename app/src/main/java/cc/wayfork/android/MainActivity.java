package cc.wayfork.android;

import android.app.Activity;
import android.content.SharedPreferences;
import android.graphics.Bitmap;
import android.graphics.BitmapFactory;
import android.graphics.Insets;
import android.graphics.Rect;
import android.os.Build;
import android.os.Bundle;
import android.text.Editable;
import android.text.TextWatcher;
import android.util.Log;
import android.view.View;
import android.view.ViewGroup;
import android.view.WindowInsets;
import android.view.WindowInsetsController;
import android.view.inputmethod.EditorInfo;
import android.view.inputmethod.InputMethodManager;
import android.widget.Button;
import android.widget.EditText;
import android.widget.ImageView;
import android.widget.ScrollView;
import android.widget.TextView;

import java.io.IOException;
import java.io.InputStream;
import java.util.concurrent.ThreadLocalRandom;

public final class MainActivity extends Activity {
    private static final String PREFERENCES = "wayfork";
    private static final String FIRST_OPTION = "first_option";
    private static final String SECOND_OPTION = "second_option";
    private static final String RESULT = "result";

    private ScrollView scrollView;
    private View content;
    private EditText firstOption;
    private EditText secondOption;
    private Button chooseButton;
    private View resultCard;
    private TextView resultValue;
    private SharedPreferences preferences;
    private String currentResult;

    @Override
    protected void onCreate(Bundle savedInstanceState) {
        super.onCreate(savedInstanceState);
        setContentView(R.layout.activity_main);
        scrollView = findViewById(R.id.scroll);
        content = findViewById(R.id.content);
        firstOption = findViewById(R.id.first_option);
        secondOption = findViewById(R.id.second_option);
        chooseButton = findViewById(R.id.choose_button);
        resultCard = findViewById(R.id.result_card);
        resultValue = findViewById(R.id.result_value);
        preferences = getSharedPreferences(PREFERENCES, MODE_PRIVATE);

        configureLayout();
        restoreOption(firstOption, FIRST_OPTION, R.string.first_option_default);
        restoreOption(secondOption, SECOND_OPTION, R.string.second_option_default);
        loadGooglePlayImage();

        chooseButton.setOnClickListener(view -> chooseOption());
        secondOption.setOnEditorActionListener((view, action, event) -> {
            if (action == EditorInfo.IME_ACTION_DONE) {
                chooseOption();
                return true;
            }
            return false;
        });

        if (savedInstanceState != null) {
            showResult(savedInstanceState.getString(RESULT));
        } else {
            content.requestFocus();
        }
    }

    @Override
    protected void onSaveInstanceState(Bundle outState) {
        super.onSaveInstanceState(outState);
        outState.putString(RESULT, currentResult);
    }

    private void configureLayout() {
        int start = scrollView.getPaddingLeft();
        int end = scrollView.getPaddingRight();
        if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.R) {
            getWindow().setDecorFitsSystemWindows(false);
            WindowInsetsController controller = getWindow().getInsetsController();
            if (controller != null) {
                int lightBars = WindowInsetsController.APPEARANCE_LIGHT_STATUS_BARS
                        | WindowInsetsController.APPEARANCE_LIGHT_NAVIGATION_BARS;
                controller.setSystemBarsAppearance(lightBars, lightBars);
            }
            scrollView.setOnApplyWindowInsetsListener((view, insets) -> {
                Insets safeArea = insets.getInsets(WindowInsets.Type.systemBars()
                        | WindowInsets.Type.displayCutout() | WindowInsets.Type.ime());
                view.setPadding(start + safeArea.left, safeArea.top,
                        end + safeArea.right, safeArea.bottom);
                return WindowInsets.CONSUMED;
            });
        }

        int maxContentWidth = Math.round(480 * getResources().getDisplayMetrics().density);
        scrollView.addOnLayoutChangeListener((view, left, top, right, bottom,
                oldLeft, oldTop, oldRight, oldBottom) -> {
            int availableWidth = right - left - view.getPaddingLeft() - view.getPaddingRight();
            if (availableWidth <= 0) {
                return;
            }
            int contentWidth = Math.min(maxContentWidth, availableWidth);
            ViewGroup.LayoutParams params = content.getLayoutParams();
            if (params.width != contentWidth) {
                params.width = contentWidth;
                content.setLayoutParams(params);
            }
        });
    }

    private void restoreOption(EditText input, String key, int defaultValue) {
        input.setText(preferences.getString(key, getString(defaultValue)));
        input.addTextChangedListener(new TextWatcher() {
            @Override
            public void beforeTextChanged(CharSequence text, int start, int count, int after) {
            }

            @Override
            public void onTextChanged(CharSequence text, int start, int before, int count) {
                preferences.edit().putString(key, text.toString()).apply();
                if (currentResult != null) {
                    showResult(null);
                }
            }

            @Override
            public void afterTextChanged(Editable text) {
            }
        });
    }

    private void chooseOption() {
        String first = trimWhitespace(firstOption.getText().toString());
        String second = trimWhitespace(secondOption.getText().toString());
        if (first.isEmpty() || second.isEmpty()) {
            EditText invalidOption = first.isEmpty() ? firstOption : secondOption;
            int error = first.isEmpty() ? R.string.first_option_required : R.string.second_option_required;
            invalidOption.requestFocus();
            invalidOption.setError(getString(error));
            getSystemService(InputMethodManager.class)
                    .showSoftInput(invalidOption, InputMethodManager.SHOW_IMPLICIT);
            return;
        }

        getSystemService(InputMethodManager.class)
                .hideSoftInputFromWindow(content.getWindowToken(), 0);
        if (firstOption.hasFocus() || secondOption.hasFocus()) {
            content.requestFocus();
        }
        showResult(ThreadLocalRandom.current().nextBoolean() ? first : second);
        resultCard.post(() -> resultCard.requestRectangleOnScreen(
                new Rect(0, 0, resultCard.getWidth(), resultCard.getHeight()), false));
    }

    private static String trimWhitespace(String value) {
        int start = 0;
        int end = value.length();
        while (start < end && isWhitespace(value.charAt(start))) {
            start++;
        }
        while (end > start && isWhitespace(value.charAt(end - 1))) {
            end--;
        }
        return value.substring(start, end);
    }

    private static boolean isWhitespace(char value) {
        return Character.isWhitespace(value) || Character.isSpaceChar(value) || value == '\u0085';
    }

    private void showResult(String result) {
        currentResult = result;
        resultValue.setText(result);
        resultCard.setVisibility(result == null ? View.GONE : View.VISIBLE);
        chooseButton.setText(result == null ? R.string.choose : R.string.choose_again);
    }

    private void loadGooglePlayImage() {
        ImageView image = findViewById(R.id.google_play_image);
        try (InputStream input = getAssets().open("googleplay.png")) {
            Bitmap bitmap = BitmapFactory.decodeStream(input);
            if (bitmap != null) {
                image.setImageBitmap(bitmap);
                return;
            }
        } catch (IOException exception) {
            Log.w("Wayfork", "Unable to load googleplay.png", exception);
        }
        image.setVisibility(View.GONE);
    }
}
