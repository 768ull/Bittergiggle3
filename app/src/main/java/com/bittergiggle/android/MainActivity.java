package com.bittergiggle.android;

import android.animation.Animator;
import android.animation.AnimatorListenerAdapter;
import android.animation.ValueAnimator;
import android.app.Activity;
import android.Manifest;
import android.content.ContentValues;
import android.content.pm.PackageManager;
import android.graphics.Bitmap;
import android.graphics.BitmapFactory;
import android.media.MediaScannerConnection;
import android.net.Uri;
import android.os.Environment;
import android.provider.MediaStore;
import android.content.Context;
import android.content.SharedPreferences;
import android.graphics.Color;
import android.graphics.RenderEffect;
import android.graphics.Shader;
import android.graphics.Typeface;
import android.graphics.drawable.GradientDrawable;
import android.media.AudioAttributes;
import android.media.AudioFocusRequest;
import android.media.AudioManager;
import android.media.MediaPlayer;
import android.media.PlaybackParams;
import android.os.Build;
import android.os.Bundle;
import android.util.TypedValue;
import android.view.Gravity;
import android.view.View;
import android.view.WindowInsets;
import android.view.WindowInsetsController;
import android.view.animation.DecelerateInterpolator;
import android.widget.Button;
import android.widget.FrameLayout;
import android.widget.ImageView;
import android.widget.LinearLayout;
import android.widget.ScrollView;
import android.widget.TextView;
import android.widget.Toast;

import java.io.File;
import java.io.FileOutputStream;
import java.io.IOException;
import java.io.InputStream;
import java.io.OutputStream;
import java.text.SimpleDateFormat;
import java.util.Date;
import java.util.Locale;

public final class MainActivity extends Activity {
    private static final long EXIT_ANIMATION_DURATION_MS = 1400L;
    private static final String PREFERENCES_NAME = "bittergiggle_settings";
    private static final String PREFERENCE_AUDIO_SPEED = "audio_speed";
    private static final int ACTION_SAVE_ARTWORK = 1;
    private static final int ACTION_DOWNLOAD_AUDIO = 2;
    private static final int REQUEST_WRITE_STORAGE = 640;

    private static final float[] PLAYBACK_SPEEDS = {
            0.50f, 0.75f, 1.00f, 1.25f, 1.50f, 1.75f, 2.00f
    };
    private static final String[] PLAYBACK_SPEED_LABELS = {
            "0,5×", "0,75×", "1,0×", "1,25×", "1,5×", "1,75×", "2,0×"
    };

    private AudioManager audioManager;
    private AudioFocusRequest audioFocusRequest;
    private MediaPlayer player;
    private View exitFadeOverlay;
    private ImageView artwork;
    private FrameLayout rootLayout;
    private FrameLayout speedMenuOverlay;
    private Button exitButton;
    private Button speedButton;
    private Button photoButton;
    private Button downloadButton;
    private int pendingMediaAction;
    private ValueAnimator exitAnimator;
    private boolean activityResumed;
    private boolean isClosing;
    private float focusVolume = 1f;
    private float playbackSpeed = 1.0f;

    private final AudioManager.OnAudioFocusChangeListener focusListener = change -> {
        if (isClosing) return;

        if (change == AudioManager.AUDIOFOCUS_GAIN) {
            focusVolume = 1f;
            setPlayerVolume(focusVolume);
            if (player != null && activityResumed && !player.isPlaying()) {
                player.start();
            }
        } else if (change == AudioManager.AUDIOFOCUS_LOSS_TRANSIENT_CAN_DUCK) {
            focusVolume = 0.25f;
            setPlayerVolume(focusVolume);
        } else if (change == AudioManager.AUDIOFOCUS_LOSS_TRANSIENT
                || change == AudioManager.AUDIOFOCUS_LOSS) {
            if (player != null && player.isPlaying()) player.pause();
        }
    };

    @Override
    protected void onCreate(Bundle savedInstanceState) {
        super.onCreate(savedInstanceState);
        getWindow().setStatusBarColor(Color.BLACK);
        getWindow().setNavigationBarColor(Color.BLACK);
        getWindow().getDecorView().setBackgroundColor(Color.BLACK);

        artwork = new ImageView(this);
        artwork.setImageResource(R.drawable.bittergiggle_background);
        artwork.setScaleType(ImageView.ScaleType.FIT_CENTER);
        artwork.setContentDescription(getString(R.string.image_description));

        rootLayout = new FrameLayout(this);
        FrameLayout screen = rootLayout;
        screen.setBackgroundColor(Color.BLACK);
        screen.addView(artwork, new FrameLayout.LayoutParams(
                FrameLayout.LayoutParams.MATCH_PARENT,
                FrameLayout.LayoutParams.MATCH_PARENT,
                Gravity.CENTER
        ));

        // Keep the artwork and the right-side controls separate.
        exitFadeOverlay = new View(this);
        exitFadeOverlay.setBackgroundColor(Color.BLACK);
        exitFadeOverlay.setAlpha(0f);
        exitFadeOverlay.setClickable(false);
        exitFadeOverlay.setImportantForAccessibility(View.IMPORTANT_FOR_ACCESSIBILITY_NO);
        screen.addView(exitFadeOverlay, new FrameLayout.LayoutParams(
                FrameLayout.LayoutParams.MATCH_PARENT,
                FrameLayout.LayoutParams.MATCH_PARENT
        ));

        exitButton = createExitButton();
        FrameLayout.LayoutParams exitButtonParams = new FrameLayout.LayoutParams(
                dp(40),
                dp(40),
                Gravity.TOP | Gravity.END
        );
        exitButtonParams.topMargin = dp(10);
        exitButtonParams.setMarginEnd(dp(10));
        screen.addView(exitButton, exitButtonParams);

        // Speed control sits directly below X in the unused right black bar.
        speedButton = createSpeedButton();
        FrameLayout.LayoutParams speedButtonParams = new FrameLayout.LayoutParams(
                dp(40),
                dp(40),
                Gravity.TOP | Gravity.END
        );
        speedButtonParams.topMargin = dp(62);
        speedButtonParams.setMarginEnd(dp(10));
        screen.addView(speedButton, speedButtonParams);

        // These controls stay in the unused right-side black bar, outside the artwork.
        photoButton = createMediaButton("📷", "Salvar somente a imagem estática");
        FrameLayout.LayoutParams photoButtonParams = new FrameLayout.LayoutParams(
                dp(40),
                dp(40),
                Gravity.TOP | Gravity.END
        );
        photoButtonParams.topMargin = dp(114);
        photoButtonParams.setMarginEnd(dp(10));
        screen.addView(photoButton, photoButtonParams);
        photoButton.setOnClickListener(view -> requestMediaAction(ACTION_SAVE_ARTWORK));

        downloadButton = createMediaButton("⬇️", "Baixar a música de Bittergiggle");
        FrameLayout.LayoutParams downloadButtonParams = new FrameLayout.LayoutParams(
                dp(40),
                dp(40),
                Gravity.TOP | Gravity.END
        );
        downloadButtonParams.topMargin = dp(166);
        downloadButtonParams.setMarginEnd(dp(10));
        screen.addView(downloadButton, downloadButtonParams);
        downloadButton.setOnClickListener(view -> requestMediaAction(ACTION_DOWNLOAD_AUDIO));

        screen.setContentDescription(getString(R.string.image_description));
        setContentView(screen);

        SharedPreferences preferences =
                getSharedPreferences(PREFERENCES_NAME, Context.MODE_PRIVATE);
        playbackSpeed = normalizePlaybackSpeed(
                preferences.getFloat(PREFERENCE_AUDIO_SPEED, 1.0f)
        );
        updateSpeedButtonLabel();

        audioManager = (AudioManager) getSystemService(Context.AUDIO_SERVICE);
        preparePlayer();
    }

    private Button createExitButton() {
        Button button = new Button(this);
        button.setText("❌");
        button.setTextColor(Color.WHITE);
        button.setTextSize(TypedValue.COMPLEX_UNIT_SP, 16);
        button.setTypeface(Typeface.DEFAULT_BOLD);
        button.setAllCaps(false);
        button.setGravity(Gravity.CENTER);
        button.setIncludeFontPadding(false);
        button.setPadding(0, 0, 0, 0);
        button.setMinWidth(0);
        button.setMinimumWidth(0);
        button.setMinHeight(0);
        button.setMinimumHeight(0);
        button.setContentDescription("Fechar aplicativo");
        applyControlButtonStyle(button);
        button.setOnClickListener(view -> beginExitSequence());
        return button;
    }

    private Button createSpeedButton() {
        Button button = new Button(this);
        button.setText("⏱️");
        button.setTextSize(TypedValue.COMPLEX_UNIT_SP, 20);
        button.setTypeface(Typeface.DEFAULT_BOLD);
        button.setAllCaps(false);
        button.setGravity(Gravity.CENTER);
        button.setIncludeFontPadding(false);
        button.setPadding(0, 0, 0, 0);
        button.setMinWidth(0);
        button.setMinimumWidth(0);
        button.setMinHeight(0);
        button.setMinimumHeight(0);
        button.setContentDescription("Abrir o menu de velocidade do áudio.");
        applyControlButtonStyle(button);
        button.setOnClickListener(view -> {
            if (speedMenuOverlay != null) {
                dismissPlaybackSpeedMenu();
            } else {
                showPlaybackSpeedMenu();
            }
        });
        return button;
    }

    private Button createMediaButton(String symbol, String description) {
        Button button = new Button(this);
        button.setText(symbol);
        button.setTextSize(TypedValue.COMPLEX_UNIT_SP, 20);
        button.setTypeface(Typeface.DEFAULT_BOLD);
        button.setAllCaps(false);
        button.setGravity(Gravity.CENTER);
        button.setIncludeFontPadding(false);
        button.setPadding(0, 0, 0, 0);
        button.setMinWidth(0);
        button.setMinimumWidth(0);
        button.setMinHeight(0);
        button.setMinimumHeight(0);
        button.setContentDescription(description);
        applyControlButtonStyle(button);
        return button;
    }

    private void applyControlButtonStyle(Button button) {
        GradientDrawable background = new GradientDrawable();
        background.setColor(Color.argb(145, 0, 0, 0));
        background.setCornerRadius(dp(3));
        background.setStroke(Math.max(1, dp(1)), Color.argb(150, 235, 235, 235));
        button.setTextColor(Color.WHITE);
        button.setBackground(background);
        button.setElevation(0f);
        button.setStateListAnimator(null);
        button.setSoundEffectsEnabled(false);
    }

    /**
     * App-owned translucent speed panel. It deliberately avoids PopupMenu so Android
     * never substitutes the platform's menu surface or theme.
     */
    private void showPlaybackSpeedMenu() {
        if (isClosing || speedButton == null || rootLayout == null || speedMenuOverlay != null) {
            return;
        }

        FrameLayout overlay = new FrameLayout(this);
        overlay.setBackgroundColor(Color.TRANSPARENT);
        overlay.setClickable(true);
        overlay.setFocusable(true);
        overlay.setContentDescription("Menu de velocidade do áudio");
        overlay.setOnClickListener(view -> dismissPlaybackSpeedMenu());

        ScrollView scroll = new ScrollView(this);
        scroll.setFillViewport(false);
        scroll.setVerticalScrollBarEnabled(false);
        scroll.setHorizontalScrollBarEnabled(false);
        scroll.setOverScrollMode(View.OVER_SCROLL_NEVER);
        scroll.setBackgroundColor(Color.TRANSPARENT);
        scroll.setOnClickListener(view -> {
            // Consume taps on the panel surface without dismissing the menu.
        });

        LinearLayout panel = new LinearLayout(this);
        panel.setOrientation(LinearLayout.VERTICAL);
        panel.setPadding(dp(6), dp(6), dp(6), dp(6));
        panel.setClickable(true);
        panel.setOnClickListener(view -> {
            // Keep taps inside the glass panel from reaching the dismiss layer.
        });

        GradientDrawable glassBackground = new GradientDrawable(
                GradientDrawable.Orientation.TOP_BOTTOM,
                new int[] {
                        // Lower alpha keeps the original still artwork clearly visible
                        // through the dark green-tinted glass panel.
                        Color.argb(112, 25, 39, 29),
                        Color.argb(94, 8, 15, 10)
                }
        );
        glassBackground.setCornerRadius(dp(11));
        glassBackground.setStroke(Math.max(1, dp(1)), Color.argb(100, 245, 255, 245));
        panel.setBackground(glassBackground);
        panel.setElevation(dp(10));

        // Header and options are regular views inside this Activity, not Android popup UI.
        TextView menuTitle = new TextView(this);
        menuTitle.setText("⏱️ Velocidade do áudio");
        menuTitle.setTextColor(Color.WHITE);
        menuTitle.setTextSize(TypedValue.COMPLEX_UNIT_SP, 13);
        menuTitle.setTypeface(Typeface.DEFAULT_BOLD);
        menuTitle.setGravity(Gravity.CENTER_VERTICAL);
        menuTitle.setIncludeFontPadding(false);
        menuTitle.setPadding(dp(8), 0, dp(8), 0);
        panel.addView(menuTitle, new LinearLayout.LayoutParams(
                LinearLayout.LayoutParams.MATCH_PARENT,
                dp(30)
        ));

        for (int i = 0; i < PLAYBACK_SPEEDS.length; i++) {
            panel.addView(createSpeedOptionRow(i), new LinearLayout.LayoutParams(
                    LinearLayout.LayoutParams.MATCH_PARENT,
                    dp(36)
            ));
        }

        scroll.addView(panel, new ScrollView.LayoutParams(
                ScrollView.LayoutParams.MATCH_PARENT,
                ScrollView.LayoutParams.WRAP_CONTENT
        ));

        int screenHeight = rootLayout.getHeight();
        int availableHeight = screenHeight > 0 ? screenHeight - dp(112) : dp(280);
        int menuHeight = Math.max(dp(160), Math.min(dp(320), availableHeight));
        FrameLayout.LayoutParams menuParams = new FrameLayout.LayoutParams(
                dp(190),
                menuHeight,
                Gravity.TOP | Gravity.END
        );
        menuParams.topMargin = dp(106);
        menuParams.setMarginEnd(dp(10));

        overlay.addView(scroll, menuParams);
        speedMenuOverlay = overlay;
        rootLayout.addView(overlay, new FrameLayout.LayoutParams(
                FrameLayout.LayoutParams.MATCH_PARENT,
                FrameLayout.LayoutParams.MATCH_PARENT
        ));

        // A subtle backdrop softening on Android 12+ completes the frosted-glass look.
        // Older Android versions still get the translucent panel without unsupported APIs.
        if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.S && artwork != null) {
            artwork.setRenderEffect(RenderEffect.createBlurEffect(
                    dp(4), dp(4), Shader.TileMode.CLAMP
            ));
        }
    }

    private View createSpeedOptionRow(int index) {
        boolean selected = index == getPlaybackSpeedIndex(playbackSpeed);

        LinearLayout row = new LinearLayout(this);
        row.setOrientation(LinearLayout.HORIZONTAL);
        row.setGravity(Gravity.CENTER_VERTICAL);
        row.setPadding(dp(10), 0, dp(8), 0);
        row.setClickable(true);
        row.setFocusable(true);
        row.setSoundEffectsEnabled(false);

        GradientDrawable rowBackground = new GradientDrawable();
        rowBackground.setCornerRadius(dp(6));
        rowBackground.setColor(selected
                ? Color.argb(78, 220, 245, 224)
                : Color.TRANSPARENT);
        if (selected) {
            rowBackground.setStroke(Math.max(1, dp(1)), Color.argb(120, 235, 255, 238));
        }
        row.setBackground(rowBackground);

        TextView label = new TextView(this);
        label.setText(PLAYBACK_SPEED_LABELS[index]);
        label.setTextColor(Color.WHITE);
        label.setTextSize(TypedValue.COMPLEX_UNIT_SP, 14);
        label.setTypeface(Typeface.DEFAULT_BOLD);
        label.setGravity(Gravity.CENTER_VERTICAL);
        label.setIncludeFontPadding(false);
        row.addView(label, new LinearLayout.LayoutParams(
                0,
                LinearLayout.LayoutParams.MATCH_PARENT,
                1f
        ));

        TextView checkmark = new TextView(this);
        checkmark.setText(selected ? "✓" : "");
        checkmark.setTextColor(Color.WHITE);
        checkmark.setTextSize(TypedValue.COMPLEX_UNIT_SP, 13);
        checkmark.setTypeface(Typeface.DEFAULT_BOLD);
        checkmark.setGravity(Gravity.CENTER);
        checkmark.setIncludeFontPadding(false);

        GradientDrawable checkBackground = new GradientDrawable();
        checkBackground.setCornerRadius(dp(3));
        checkBackground.setColor(selected
                ? Color.argb(205, 76, 135, 87)
                : Color.argb(35, 0, 0, 0));
        checkBackground.setStroke(Math.max(1, dp(1)), Color.argb(175, 245, 255, 245));
        checkmark.setBackground(checkBackground);
        row.addView(checkmark, new LinearLayout.LayoutParams(dp(18), dp(18)));

        row.setContentDescription(
                PLAYBACK_SPEED_LABELS[index] + (selected ? ", selecionada" : "")
        );
        row.setOnClickListener(view -> {
            if (setPlaybackSpeed(PLAYBACK_SPEEDS[index])) {
                dismissPlaybackSpeedMenu();
            } else {
                Toast.makeText(
                        this,
                        "Não foi possível alterar a velocidade agora.",
                        Toast.LENGTH_SHORT
                ).show();
            }
        });
        return row;
    }

    private void dismissPlaybackSpeedMenu() {
        if (speedMenuOverlay != null) {
            if (rootLayout != null && speedMenuOverlay.getParent() == rootLayout) {
                rootLayout.removeView(speedMenuOverlay);
            }
            speedMenuOverlay = null;
        }
        if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.S && artwork != null) {
            artwork.setRenderEffect(null);
        }
    }

    private int getPlaybackSpeedIndex(float speed) {
        for (int i = 0; i < PLAYBACK_SPEEDS.length; i++) {
            if (Math.abs(PLAYBACK_SPEEDS[i] - speed) < 0.01f) return i;
        }
        return 2;
    }

    private float normalizePlaybackSpeed(float speed) {
        return PLAYBACK_SPEEDS[getPlaybackSpeedIndex(speed)];
    }

    private void updateSpeedButtonLabel() {
        if (speedButton == null) return;
        int index = getPlaybackSpeedIndex(playbackSpeed);
        // Keep this control an icon-only 40 x 40 dp square, matching the exit button.
        speedButton.setText("⏱️");
        speedButton.setTextSize(TypedValue.COMPLEX_UNIT_SP, 20);
        speedButton.setContentDescription(
                "Velocidade atual do áudio: " + PLAYBACK_SPEED_LABELS[index]
                        + ". Abrir o menu para alterar."
        );
    }

    private boolean applyPlaybackSpeed(float speed) {
        if (player == null) return false;
        try {
            PlaybackParams parameters = player.getPlaybackParams();
            parameters.setSpeed(speed);
            // Keep the original musical pitch while changing playback speed.
            parameters.setPitch(1.0f);
            player.setPlaybackParams(parameters);
            return true;
        } catch (IllegalStateException | IllegalArgumentException exception) {
            android.util.Log.e(
                    "Bittergiggle",
                    "Não foi possível alterar a velocidade do áudio.",
                    exception
            );
            return false;
        }
    }

    private boolean setPlaybackSpeed(float speed) {
        float safeSpeed = normalizePlaybackSpeed(speed);
        if (!applyPlaybackSpeed(safeSpeed)) return false;

        playbackSpeed = safeSpeed;
        getSharedPreferences(PREFERENCES_NAME, Context.MODE_PRIVATE)
                .edit()
                .putFloat(PREFERENCE_AUDIO_SPEED, playbackSpeed)
                .apply();
        updateSpeedButtonLabel();
        return true;
    }


    private void requestMediaAction(int action) {
        if (isClosing) return;

        if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.M
                && Build.VERSION.SDK_INT <= Build.VERSION_CODES.P
                && checkSelfPermission(Manifest.permission.WRITE_EXTERNAL_STORAGE)
                != PackageManager.PERMISSION_GRANTED) {
            pendingMediaAction = action;
            requestPermissions(
                    new String[]{Manifest.permission.WRITE_EXTERNAL_STORAGE},
                    REQUEST_WRITE_STORAGE
            );
            return;
        }
        performMediaAction(action);
    }

    private void performMediaAction(int action) {
        if (action == ACTION_SAVE_ARTWORK) {
            saveStaticArtwork();
        } else if (action == ACTION_DOWNLOAD_AUDIO) {
            downloadBackgroundMusic();
        }
    }

    private String createMediaTimestamp() {
        return new SimpleDateFormat("yyyyMMdd-HHmmss-SSS", Locale.US).format(new Date());
    }

    private void saveStaticArtwork() {
        // Decode the actual still artwork resource, not the screen. This excludes
        // the black FIT_CENTER bars, all buttons, and every other UI element.
        Bitmap bitmap = BitmapFactory.decodeResource(
                getResources(),
                R.drawable.bittergiggle_background
        );
        if (bitmap == null) {
            Toast.makeText(this, "Não foi possível carregar a imagem.", Toast.LENGTH_SHORT).show();
            return;
        }

        String filename = "Bittergiggle-Imagem-Estatica-" + createMediaTimestamp() + ".png";
        Uri insertedUri = null;
        try {
            if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.Q) {
                ContentValues values = new ContentValues();
                values.put(MediaStore.MediaColumns.DISPLAY_NAME, filename);
                values.put(MediaStore.MediaColumns.MIME_TYPE, "image/png");
                values.put(
                        MediaStore.MediaColumns.RELATIVE_PATH,
                        Environment.DIRECTORY_PICTURES + "/Bittergiggle"
                );
                values.put(MediaStore.MediaColumns.IS_PENDING, 1);
                insertedUri = getContentResolver().insert(
                        MediaStore.Images.Media.EXTERNAL_CONTENT_URI,
                        values
                );
                if (insertedUri == null) throw new IOException("Não foi possível criar o arquivo da imagem.");

                try (OutputStream output = getContentResolver().openOutputStream(insertedUri)) {
                    if (output == null || !bitmap.compress(Bitmap.CompressFormat.PNG, 100, output)) {
                        throw new IOException("Falha ao gravar a imagem.");
                    }
                }
                ContentValues completed = new ContentValues();
                completed.put(MediaStore.MediaColumns.IS_PENDING, 0);
                getContentResolver().update(insertedUri, completed, null, null);
            } else {
                File directory = new File(
                        Environment.getExternalStoragePublicDirectory(Environment.DIRECTORY_PICTURES),
                        "Bittergiggle"
                );
                if (!directory.exists() && !directory.mkdirs()) {
                    throw new IOException("Não foi possível criar a pasta Pictures/Bittergiggle.");
                }
                File imageFile = new File(directory, filename);
                try (FileOutputStream output = new FileOutputStream(imageFile)) {
                    if (!bitmap.compress(Bitmap.CompressFormat.PNG, 100, output)) {
                        throw new IOException("Falha ao gravar a imagem.");
                    }
                }
                MediaScannerConnection.scanFile(
                        this,
                        new String[]{imageFile.getAbsolutePath()},
                        new String[]{"image/png"},
                        null
                );
            }
            Toast.makeText(this, "Imagem salva em Pictures/Bittergiggle.", Toast.LENGTH_LONG).show();
        } catch (Exception exception) {
            if (insertedUri != null) getContentResolver().delete(insertedUri, null, null);
            android.util.Log.e("Bittergiggle", "Falha ao salvar a imagem estática.", exception);
            Toast.makeText(this, "Não foi possível salvar a imagem.", Toast.LENGTH_SHORT).show();
        } finally {
            bitmap.recycle();
        }
    }

    private void downloadBackgroundMusic() {
        String extension = getString(R.string.bittergiggle_audio_file_extension).trim();
        if (extension.startsWith(".")) extension = extension.substring(1);
        if (extension.isEmpty()) extension = "mp3";
        String mimeType = getString(R.string.bittergiggle_audio_mime_type).trim();
        if (mimeType.isEmpty()) mimeType = "application/octet-stream";

        String filename = "Bittergiggle-Trilha-Sonora-" + createMediaTimestamp()
                + "." + extension;
        Uri insertedUri = null;
        try {
            if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.Q) {
                ContentValues values = new ContentValues();
                values.put(MediaStore.MediaColumns.DISPLAY_NAME, filename);
                values.put(MediaStore.MediaColumns.MIME_TYPE, mimeType);
                values.put(
                        MediaStore.MediaColumns.RELATIVE_PATH,
                        Environment.DIRECTORY_DOWNLOADS + "/Bittergiggle"
                );
                values.put(MediaStore.MediaColumns.IS_PENDING, 1);
                insertedUri = getContentResolver().insert(
                        MediaStore.Downloads.EXTERNAL_CONTENT_URI,
                        values
                );
                if (insertedUri == null) throw new IOException("Não foi possível criar o arquivo de áudio.");

                try (InputStream input = getResources().openRawResource(R.raw.bittergiggle_theme);
                     OutputStream output = getContentResolver().openOutputStream(insertedUri)) {
                    if (output == null) throw new IOException("Não foi possível abrir o arquivo de destino.");
                    copyMediaStream(input, output);
                }
                ContentValues completed = new ContentValues();
                completed.put(MediaStore.MediaColumns.IS_PENDING, 0);
                getContentResolver().update(insertedUri, completed, null, null);
            } else {
                File directory = new File(
                        Environment.getExternalStoragePublicDirectory(Environment.DIRECTORY_DOWNLOADS),
                        "Bittergiggle"
                );
                if (!directory.exists() && !directory.mkdirs()) {
                    throw new IOException("Não foi possível criar a pasta Downloads/Bittergiggle.");
                }
                File audioFile = new File(directory, filename);
                try (InputStream input = getResources().openRawResource(R.raw.bittergiggle_theme);
                     FileOutputStream output = new FileOutputStream(audioFile)) {
                    copyMediaStream(input, output);
                }
                MediaScannerConnection.scanFile(
                        this,
                        new String[]{audioFile.getAbsolutePath()},
                        new String[]{mimeType},
                        null
                );
            }
            Toast.makeText(this, "Música salva em Downloads/Bittergiggle.", Toast.LENGTH_LONG).show();
        } catch (Exception exception) {
            if (insertedUri != null) getContentResolver().delete(insertedUri, null, null);
            android.util.Log.e("Bittergiggle", "Falha ao baixar a trilha sonora.", exception);
            Toast.makeText(this, "Não foi possível baixar a música.", Toast.LENGTH_SHORT).show();
        }
    }

    private void copyMediaStream(InputStream input, OutputStream output) throws IOException {
        byte[] buffer = new byte[8192];
        int count;
        while ((count = input.read(buffer)) != -1) {
            output.write(buffer, 0, count);
        }
        output.flush();
    }

    @Override
    public void onRequestPermissionsResult(
            int requestCode,
            String[] permissions,
            int[] grantResults
    ) {
        super.onRequestPermissionsResult(requestCode, permissions, grantResults);
        if (requestCode != REQUEST_WRITE_STORAGE) return;

        int action = pendingMediaAction;
        pendingMediaAction = 0;
        if (grantResults.length > 0
                && grantResults[0] == PackageManager.PERMISSION_GRANTED) {
            performMediaAction(action);
        } else {
            Toast.makeText(
                    this,
                    "Permissão de armazenamento não concedida.",
                    Toast.LENGTH_SHORT
            ).show();
        }
    }

    private void beginExitSequence() {
        if (isClosing) return;
        isClosing = true;
        dismissPlaybackSpeedMenu();

        if (exitButton != null) {
            exitButton.setEnabled(false);
            exitButton.setClickable(false);
        }
        if (speedButton != null) {
            speedButton.setEnabled(false);
            speedButton.setClickable(false);
        }
        if (photoButton != null) {
            photoButton.setEnabled(false);
            photoButton.setClickable(false);
        }
        if (downloadButton != null) {
            downloadButton.setEnabled(false);
            downloadButton.setClickable(false);
        }

        final float startingVolume = focusVolume;
        exitAnimator = ValueAnimator.ofFloat(0f, 1f);
        exitAnimator.setDuration(EXIT_ANIMATION_DURATION_MS);
        exitAnimator.setInterpolator(new DecelerateInterpolator(1.25f));
        exitAnimator.addUpdateListener(animation -> {
            float progress = (Float) animation.getAnimatedValue();

            // The artwork darkening and audio fade share one animation timeline.
            if (exitFadeOverlay != null) {
                exitFadeOverlay.setAlpha(progress);
            }
            if (exitButton != null) {
                exitButton.setAlpha(1f - progress);
            }
            if (speedButton != null) {
                speedButton.setAlpha(1f - progress);
            }
            if (photoButton != null) {
                photoButton.setAlpha(1f - progress);
            }
            if (downloadButton != null) {
                downloadButton.setAlpha(1f - progress);
            }
            setPlayerVolume(startingVolume * (1f - progress));
        });
        exitAnimator.addListener(new AnimatorListenerAdapter() {
            @Override
            public void onAnimationEnd(Animator animation) {
                if (player != null) {
                    try {
                        if (player.isPlaying()) player.stop();
                    } catch (IllegalStateException ignored) {
                        // Android may already have stopped the player.
                    }
                }
                abandonAudioFocus();
                finishAndRemoveTask();
            }
        });
        exitAnimator.start();
    }

    private int dp(float value) {
        return Math.round(value * getResources().getDisplayMetrics().density);
    }

    private void setPlayerVolume(float volume) {
        if (player == null) return;
        float safeVolume = Math.max(0f, Math.min(1f, volume));
        try {
            player.setVolume(safeVolume, safeVolume);
        } catch (IllegalStateException ignored) {
            // Ignore a late audio-focus callback after the player is released.
        }
    }

    private void preparePlayer() {
        try (android.content.res.AssetFileDescriptor descriptor =
                     getResources().openRawResourceFd(R.raw.bittergiggle_theme)) {
            player = new MediaPlayer();
            player.setAudioAttributes(new AudioAttributes.Builder()
                    .setUsage(AudioAttributes.USAGE_MEDIA)
                    .setContentType(AudioAttributes.CONTENT_TYPE_MUSIC)
                    .build());
            player.setDataSource(
                    descriptor.getFileDescriptor(),
                    descriptor.getStartOffset(),
                    descriptor.getLength()
            );
            player.setLooping(true);
            player.setOnErrorListener((mediaPlayer, what, extra) -> {
                android.util.Log.e("Bittergiggle", "Falha no MediaPlayer: what=" + what + ", extra=" + extra);
                return true;
            });
            player.prepare();
            applyPlaybackSpeed(playbackSpeed);
        } catch (IOException | IllegalStateException exception) {
            android.util.Log.e("Bittergiggle", "Falha ao carregar a trilha sonora.", exception);
            finish();
        }

        if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.O) {
            AudioAttributes attributes = new AudioAttributes.Builder()
                    .setUsage(AudioAttributes.USAGE_MEDIA)
                    .setContentType(AudioAttributes.CONTENT_TYPE_MUSIC)
                    .build();
            audioFocusRequest = new AudioFocusRequest.Builder(AudioManager.AUDIOFOCUS_GAIN)
                    .setAudioAttributes(attributes)
                    .setOnAudioFocusChangeListener(focusListener)
                    .setWillPauseWhenDucked(false)
                    .build();
        }
    }

    @Override
    protected void onResume() {
        super.onResume();
        activityResumed = true;
        hideSystemBars();
        if (!isClosing) startPlayback();
    }

    @Override
    protected void onPause() {
        activityResumed = false;
        dismissPlaybackSpeedMenu();
        if (player != null && player.isPlaying()) player.pause();
        abandonAudioFocus();
        super.onPause();
    }

    @Override
    public void onWindowFocusChanged(boolean hasFocus) {
        super.onWindowFocusChanged(hasFocus);
        if (hasFocus && !isClosing) hideSystemBars();
    }

    private void hideSystemBars() {
        if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.R) {
            getWindow().setDecorFitsSystemWindows(false);
            WindowInsetsController controller = getWindow().getInsetsController();
            if (controller != null) {
                controller.hide(WindowInsets.Type.statusBars() | WindowInsets.Type.navigationBars());
                controller.setSystemBarsBehavior(
                        WindowInsetsController.BEHAVIOR_SHOW_TRANSIENT_BARS_BY_SWIPE
                );
            }
        } else {
            getWindow().getDecorView().setSystemUiVisibility(
                    View.SYSTEM_UI_FLAG_FULLSCREEN
                            | View.SYSTEM_UI_FLAG_HIDE_NAVIGATION
                            | View.SYSTEM_UI_FLAG_IMMERSIVE_STICKY
                            | View.SYSTEM_UI_FLAG_LAYOUT_FULLSCREEN
                            | View.SYSTEM_UI_FLAG_LAYOUT_HIDE_NAVIGATION
                            | View.SYSTEM_UI_FLAG_LAYOUT_STABLE
            );
        }
    }

    private boolean requestAudioFocus() {
        if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.O) {
            return audioManager.requestAudioFocus(audioFocusRequest)
                    == AudioManager.AUDIOFOCUS_REQUEST_GRANTED;
        }
        //noinspection deprecation
        return audioManager.requestAudioFocus(
                focusListener,
                AudioManager.STREAM_MUSIC,
                AudioManager.AUDIOFOCUS_GAIN
        ) == AudioManager.AUDIOFOCUS_REQUEST_GRANTED;
    }

    private void abandonAudioFocus() {
        if (audioManager == null) return;
        if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.O) {
            if (audioFocusRequest != null) audioManager.abandonAudioFocusRequest(audioFocusRequest);
        } else {
            //noinspection deprecation
            audioManager.abandonAudioFocus(focusListener);
        }
    }

    private void startPlayback() {
        if (!isClosing && player != null && requestAudioFocus() && !player.isPlaying()) {
            player.start();
        }
    }

    @Override
    protected void onDestroy() {
        dismissPlaybackSpeedMenu();
        if (exitAnimator != null && exitAnimator.isStarted()) {
            exitAnimator.removeAllListeners();
            exitAnimator.removeAllUpdateListeners();
            exitAnimator.cancel();
            exitAnimator = null;
        }
        abandonAudioFocus();
        if (player != null) {
            player.release();
            player = null;
        }
        super.onDestroy();
    }
}
