package com.bittergiggle.android;

import android.animation.Animator;
import android.animation.AnimatorListenerAdapter;
import android.animation.ValueAnimator;
import android.app.Activity;
import android.app.DownloadManager;
import android.Manifest;
import android.content.ContentValues;
import android.content.ClipData;
import android.content.Intent;
import android.database.Cursor;
import android.content.pm.PackageManager;
import android.view.WindowManager;
import android.view.PointerIcon;
import android.view.KeyEvent;
import android.graphics.drawable.StateListDrawable;
import android.content.pm.ActivityInfo;
import android.content.pm.PackageInfo;
import android.graphics.Bitmap;
import android.graphics.BitmapFactory;
import android.graphics.Canvas;
import android.graphics.Paint;
import android.graphics.Path;
import android.graphics.RectF;
import android.media.MediaScannerConnection;
import android.net.Uri;
import android.os.Environment;
import android.provider.MediaStore;
import android.provider.Settings;
import android.content.Context;
import android.content.SharedPreferences;
import android.graphics.Color;
import android.graphics.Matrix;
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
import android.os.Handler;
import android.os.Looper;
import android.util.TypedValue;
import android.view.Gravity;
import android.view.inputmethod.EditorInfo;
import android.view.inputmethod.InputMethodManager;
import android.view.View;
import android.view.ViewGroup;
import android.view.WindowInsets;
import android.view.WindowInsetsController;
import android.view.animation.DecelerateInterpolator;
import android.webkit.CookieManager;
import android.webkit.RenderProcessGoneDetail;
import android.webkit.WebResourceRequest;
import android.webkit.WebChromeClient;
import android.webkit.WebSettings;
import android.webkit.WebView;
import android.webkit.WebViewClient;
import android.webkit.URLUtil;
import android.webkit.MimeTypeMap;
import androidx.core.content.FileProvider;
import androidx.webkit.WebSettingsCompat;
import androidx.webkit.WebViewCompat;
import androidx.webkit.WebViewFeature;
import android.widget.Button;
import android.widget.EditText;
import android.widget.ProgressBar;
import android.widget.FrameLayout;
import android.widget.HorizontalScrollView;
import android.widget.ImageView;
import android.widget.LinearLayout;
import android.widget.MediaController;
import android.widget.SeekBar;
import android.widget.VideoView;
import android.widget.ScrollView;
import android.widget.TextView;

import java.io.BufferedReader;
import java.io.File;
import java.io.FileOutputStream;
import java.io.IOException;
import java.io.InputStream;
import java.io.InputStreamReader;
import java.io.OutputStream;
import java.text.SimpleDateFormat;
import java.util.Date;
import java.util.Locale;
import java.util.ArrayList;
import java.util.LinkedHashMap;
import java.util.Map;
import java.net.HttpURLConnection;
import java.net.URL;
import java.net.URLEncoder;
import org.json.JSONObject;

public final class MainActivity extends Activity {
    private static final long EXIT_ANIMATION_DURATION_MS = 1400L;
    private static final String PREFERENCES_NAME = "bittergiggle_settings";
    private static final String PREFERENCE_AUDIO_SPEED = "audio_speed";
    private static final String PREFERENCE_INVERT_ARTWORK_WITH_AUDIO = "invert_artwork_with_audio";
    private static final String PREFERENCE_SHOW_ALIGNMENT_FRAME = "show_red_alignment_frame";
    private static final String PREFERENCE_ALIGNMENT_FRAME_COLOR = "alignment_frame_color";
    private static final String PREFERENCE_REPEAT_AUDIO = "repeat_audio_enabled";
    private static final String PREFERENCE_ARTWORK_VARIANT = "home_artwork_variant";
    private static final int ACTION_SAVE_ARTWORK = 1;
    private static final int ACTION_SAVE_ARTWORK_REVERSED = 2;
    private static final int ACTION_SAVE_ARTWORK_WITH_FRAME = 11;
    private static final int REQUEST_WRITE_STORAGE = 640;
    private static final int ACTION_DOWNLOAD_AUDIO_ORIGINAL = 4;
    private static final int ACTION_DOWNLOAD_AUDIO_REVERSED = 5;
    private static final int ACTION_DOWNLOAD_VIDEO_ORIGINAL = 6;
    private static final int ACTION_DOWNLOAD_VIDEO_REVERSED = 7;
    private static final int ACTION_DOWNLOAD_VIDEO_ORIGINAL_ART_REVERSED_AUDIO = 8;
    private static final int ACTION_DOWNLOAD_VIDEO_INVERTED_ART_ORIGINAL_AUDIO = 9;
    private static final int ACTION_OPEN_VIDEO_CUSTOMIZATION = 10;
    private static final int ACTION_SMART_DOWNLOAD_IMAGE = 12;
    private static final int ACTION_SMART_DOWNLOAD_AUDIO = 13;
    private static final int ACTION_SMART_DOWNLOAD_VIDEO = 14;
    private static final int ACTION_DOWNLOAD_AUDIO_WITH_EFFECT = 15;
    private static final int ACTION_DOWNLOAD_VIDEO_WITH_EFFECT = 16;
    private static final int ACTION_DOWNLOAD_WEB_FILE = 3;
    private static final int MAX_TRACKED_CREATOR_DOWNLOADS = 12;

    private static final class CreatorDownloadItem {
        final long id;
        final String filename;
        int status = DownloadManager.STATUS_PENDING;
        int progress;
        boolean cancelled;
        String message = "Na fila";

        CreatorDownloadItem(long id, String filename) {
            this.id = id;
            this.filename = filename;
        }

        boolean isActive() {
            return !cancelled && (status == DownloadManager.STATUS_PENDING
                    || status == DownloadManager.STATUS_RUNNING
                    || status == DownloadManager.STATUS_PAUSED);
        }
    }

    private static final String[][] CREATOR_LINKS = {
            {"Devlog original (versão AMP)", "Publicação em que o criador conta como Bittergiggle chegou ao PS3.", "https://itch.io/devlog/946470/oh-no-the-giggle-has-claimed-thy-third-station-of-play.amp"},
            {"Devlog original + comentários", "A mesma publicação, na página do itch.io com a área de comentários.", "https://fuchsia-da-jellyfish.itch.io/bittergiggle-on-the-console/devlog/946470/oh-no-the-giggle-has-claimed-thy-third-station-of-play#comments"},
            {"Bittergiggle — página de downloads", "Página oficial com os arquivos para PS4, Wii, PS Vita, PS3 e PSP.", "https://fuchsia-da-jellyfish.itch.io/bittergiggle-on-the-console#download"},
            {"Todos os projetos do criador", "Perfil oficial de Fuchsia The Jellyfish no itch.io.", "https://fuchsia-da-jellyfish.itch.io/"},
            {"Todos os devlogs de Bittergiggle", "Lista de publicações e novidades do projeto para consoles.", "https://fuchsia-da-jellyfish.itch.io/bittergiggle-on-the-console/devlog"},
            {"Bittergiggle para PlayStation Portable", "Publicação oficial sobre a versão de PSP, lançada em abril de 2026.", "https://fuchsia-da-jellyfish.itch.io/bittergiggle-on-the-console/devlog/1490530/bittergiggle-for-the-playstation-portable-launch"},
            {"Atualização do Bittergiggle para PS Vita", "Publicação oficial sobre melhorias e novidades da versão de PS Vita.", "https://fuchsia-da-jellyfish.itch.io/bittergiggle-on-the-console/devlog/978956/bittergiggle-for-the-playstation-vita-update"},
            {"Bluesky do criador", "Perfil social associado ao perfil oficial do itch.io.", "https://bsky.app/profile/owlbertwesker.bsky.social"},
            {"X (Twitter) do criador", "Conta @OwlbertWesker, indicada no perfil e nos devlogs oficiais.", "https://twitter.com/OwlbertWesker"}
    };

    private static final float[] PLAYBACK_SPEEDS = {
            0.50f, 0.75f, 1.00f, 1.25f, 1.50f, 1.75f, 2.00f
    };
    private static final String[] PLAYBACK_SPEED_LABELS = {
            "0,5×", "0,75×", "1,0×", "1,25×", "1,5×", "1,75×", "2,0×"
    };

    private AudioManager audioManager;
    private AudioFocusRequest audioFocusRequest;
    private MediaPlayer player;
    private MediaPlayer reversePlayer;
    // One pre-rendered AAC/M4A is loaded at a time; each preset has its own APK resource.
    private MediaPlayer voiceEffectPlayer;
    private View exitFadeOverlay;
    private ImageView artwork;
    private View artworkFrame;
    private int artworkVariant;
    private FrameLayout rootLayout;
    private FrameLayout speedMenuOverlay;
    private FrameLayout alignmentFrameColorsOverlay;
    private FrameLayout artworkDownloadMenuOverlay;
    private FrameLayout settingsOverlay;
    private Button exitButton;
    private Button speedButton;
    private Button photoButton;
    private Button downloadButton;
    private Button playPauseButton;
    private Button reverseAudioButton;
    private Button musicProgressButton;
    private Button toolsButton;
    private FrameLayout voiceEffectsOverlay;
    private String selectedVoiceEffectId = "normal";
    private FrameLayout toolsMenuOverlay;
    private FrameLayout dvdScreensaverOverlay;
    private DvdBounceView dvdBounceView;
    private FrameLayout artworkSwitchOverlay;
    private FrameLayout musicProgressOverlay;
    private ProgressBar musicProgressBar;
    private TextView musicProgressTrack;
    private TextView musicProgressElapsed;
    private TextView musicProgressRemaining;
    private TextView musicProgressRepeatHint;
    private final Handler musicProgressHandler = new Handler(Looper.getMainLooper());
    private final Runnable musicProgressUpdater = new Runnable() {
        @Override
        public void run() {
            if (musicProgressOverlay == null || isFinishing() || isClosing) return;
            updateMusicProgressDisplay();
            musicProgressHandler.postDelayed(this, 250L);
        }
    };
    private Button linksButton;
    private Button browserButton;
    private Button settingsButton;
    private Button tutorialButton;
    private Button settingsArtworkToggleButton;
    private Button settingsAlignmentFrameToggleButton;
    private Button settingsRepeatAudioToggleButton;
    private FrameLayout creatorLinksMenuOverlay;
    private FrameLayout creatorBrowserOverlay;
    private FrameLayout creatorTutorialOverlay;
    private LinearLayout creatorTutorialTabs;
    private LinearLayout creatorTutorialPageContent;
    private ScrollView creatorTutorialScroll;
    private TextView creatorTutorialPageIndicator;
    private Button creatorTutorialPreviousButton;
    private Button creatorTutorialNextButton;
    private int creatorTutorialSectionIndex;
    private FrameLayout storagePermissionExplanationOverlay;
    private WebView creatorWebView;
    private EditText creatorWebAddress;
    private Button creatorWebBackButton;
    private Button creatorWebForwardButton;
    private ProgressBar creatorWebProgress;
    private FrameLayout audioDownloadMenuOverlay;
    private FrameLayout videoCustomizationOverlay;
    private FrameLayout smartExportOverlay;
    private TextView smartExportStatus;
    private ProgressBar smartExportProgress;
    private Button smartExportCloseButton;
    private boolean smartExportActive;
    private boolean customVideoArtworkInverted;
    private boolean customVideoAudioReversed;
    private TextView creatorWebTitle;
    private FrameLayout creatorWebDownloadsButton;
    private TextView creatorWebDownloadsIcon;
    private TextView creatorWebDownloadsProgress;
    private FrameLayout creatorDownloadPanelOverlay;
    private LinearLayout creatorDownloadPanelRows;
    private FrameLayout creatorImageDownloadOverlay;
    private ImageView creatorImagePreview;
    private FrameLayout creatorMediaViewerOverlay;
    private ImageView creatorMediaViewerImage;
    private VideoView creatorMediaVideoView;
    private MediaPlayer creatorDownloadedAudioPlayer;
    private SeekBar creatorDownloadedAudioSeekBar;
    private TextView creatorDownloadedAudioTime;
    private Button creatorDownloadedAudioPlayButton;
    private boolean creatorDownloadedAudioPrepared;
    private boolean resumeDownloadedMediaAfterPause;
    private final Map<Long, CreatorDownloadItem> creatorDownloads = new LinkedHashMap<>();
    private final Handler creatorDownloadHandler = new Handler(Looper.getMainLooper());
    private final Handler creatorMediaHandler = new Handler(Looper.getMainLooper());
    private final Runnable creatorDownloadedAudioProgress = new Runnable() {
        @Override
        public void run() {
            MediaPlayer current = creatorDownloadedAudioPlayer;
            if (current == null || !creatorDownloadedAudioPrepared
                    || creatorDownloadedAudioSeekBar == null) return;
            try {
                int duration = current.getDuration();
                int position = current.getCurrentPosition();
                if (duration > 0) {
                    creatorDownloadedAudioSeekBar.setMax(duration);
                    creatorDownloadedAudioSeekBar.setProgress(position);
                    if (creatorDownloadedAudioTime != null) {
                        creatorDownloadedAudioTime.setText(
                                formatCreatorMediaTime(position) + " / "
                                        + formatCreatorMediaTime(duration));
                    }
                }
                if (current.isPlaying()) creatorMediaHandler.postDelayed(this, 500L);
            } catch (IllegalStateException ignored) {
                // The player may have been released while this progress task was queued.
            }
        }
    };
    private final Runnable creatorDownloadPoller = new Runnable() {
        @Override
        public void run() {
            updateCreatorDownloadStatuses();
            if (hasActiveCreatorDownloads()) {
                creatorDownloadHandler.postDelayed(this, 650L);
            }
        }
    };
    private int pendingMediaAction;
    private String pendingDownloadUrl;
    private String pendingDownloadUserAgent;
    private String pendingDownloadDisposition;
    private String pendingDownloadMimeType;
    private String pendingDownloadFilename;
    private ValueAnimator exitAnimator;
    private boolean activityResumed;
    private boolean isClosing;
    private boolean userPausedPlayback;
    private boolean repeatAudioEnabled = true;
    private boolean soundtrackCompleted;
    private boolean reverseAudioEnabled;
    private boolean invertArtworkWithAudio = true;
    private boolean showRedAlignmentFrame = true;
    private int alignmentFrameColor = Color.RED;
    private float focusVolume = 1f;
    private float playbackSpeed = 1.0f;

    private final AudioManager.OnAudioFocusChangeListener focusListener = change -> {
        if (isClosing) return;

        if (change == AudioManager.AUDIOFOCUS_GAIN) {
            focusVolume = 1f;
            setPlayerVolume(focusVolume);
            MediaPlayer activeMusic = getActiveMusicPlayer();
            if (activityResumed && !userPausedPlayback && !soundtrackCompleted
                    && activeMusic != null && !activeMusic.isPlaying()) {
                try {
                    activeMusic.start();
                } catch (IllegalStateException ignored) {
                    // The player may be closing while audio focus is being restored.
                }
            }
            updateMusicToggleButton();
        }
        // Losing audio focus must not pause the soundtrack. The user controls it
        // only with the app's visible ⏸️ / ▶️ button.
    };

    @Override
    protected void onCreate(Bundle savedInstanceState) {
        super.onCreate(savedInstanceState);
        configureOrientationForFormFactor();
        if (isLargeScreenFormFactor()) {
            getWindow().clearFlags(WindowManager.LayoutParams.FLAG_FULLSCREEN);
        }
        getWindow().setStatusBarColor(Color.BLACK);
        getWindow().setNavigationBarColor(Color.BLACK);
        getWindow().getDecorView().setBackgroundColor(Color.BLACK);

        artwork = new ImageView(this);
        artwork.setImageResource(R.drawable.bittergiggle_background);
        artwork.setScaleType(ImageView.ScaleType.FIT_CENTER);
        artwork.setContentDescription(getString(R.string.image_description));
        rootLayout = new FrameLayout(this);
        rootLayout.addOnLayoutChangeListener((view, left, top, right, bottom,
                                              oldLeft, oldTop, oldRight, oldBottom) ->
                updateResponsiveArtworkBounds());
        FrameLayout screen = rootLayout;
        screen.setBackgroundColor(Color.BLACK);
        screen.addView(artwork, new FrameLayout.LayoutParams(
                FrameLayout.LayoutParams.MATCH_PARENT,
                FrameLayout.LayoutParams.MATCH_PARENT,
                Gravity.CENTER
        ));

        // Thin red alignment frame follows the exact bounds of the central artwork.
        artworkFrame = new View(this);
        GradientDrawable artworkBorder = new GradientDrawable();
        artworkBorder.setShape(GradientDrawable.RECTANGLE);
        artworkBorder.setColor(Color.TRANSPARENT);
        artworkBorder.setStroke(dp(4), alignmentFrameColor);
        artworkFrame.setBackground(artworkBorder);
        artworkFrame.setClickable(false);
        artworkFrame.setFocusable(false);
        artworkFrame.setLongClickable(false);
        artworkFrame.setImportantForAccessibility(View.IMPORTANT_FOR_ACCESSIBILITY_NO);
        screen.addView(artworkFrame, new FrameLayout.LayoutParams(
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
                controlButtonSize(),
                controlButtonSize(),
                Gravity.TOP | Gravity.END
        );
        exitButtonParams.topMargin = controlTopOffset(0);
        exitButtonParams.setMarginEnd(controlSideMargin());
        screen.addView(exitButton, exitButtonParams);

        // Speed control sits directly below X in the unused right black bar.
        speedButton = createSpeedButton();
        FrameLayout.LayoutParams speedButtonParams = new FrameLayout.LayoutParams(
                controlButtonSize(),
                controlButtonSize(),
                Gravity.TOP | Gravity.END
        );
        speedButtonParams.topMargin = controlTopOffset(1);
        speedButtonParams.setMarginEnd(controlSideMargin());
        screen.addView(speedButton, speedButtonParams);

        // These controls stay in the unused right-side black bar, outside the artwork.
        photoButton = createMediaButton("📷", "Escolher imagem original ou invertida para salvar");
        FrameLayout.LayoutParams photoButtonParams = new FrameLayout.LayoutParams(
                controlButtonSize(),
                controlButtonSize(),
                Gravity.TOP | Gravity.END
        );
        photoButtonParams.topMargin = controlTopOffset(2);
        photoButtonParams.setMarginEnd(controlSideMargin());
        screen.addView(photoButton, photoButtonParams);
        photoButton.setOnClickListener(view -> showArtworkDownloadMenu());

        downloadButton = createMediaButton("⬇️", "Abrir downloads inteligentes e tradicionais de áudio, vídeo e imagem");
        FrameLayout.LayoutParams downloadButtonParams = new FrameLayout.LayoutParams(
                controlButtonSize(),
                controlButtonSize(),
                Gravity.TOP | Gravity.END
        );
        downloadButtonParams.topMargin = controlTopOffset(3);
        downloadButtonParams.setMarginEnd(controlSideMargin());
        screen.addView(downloadButton, downloadButtonParams);
        downloadButton.setOnClickListener(view -> showAudioDownloadMenu());

        playPauseButton = createMediaButton("⏸️", "Pausar música");
        FrameLayout.LayoutParams playPauseButtonParams = new FrameLayout.LayoutParams(
                controlButtonSize(),
                controlButtonSize(), Gravity.TOP | Gravity.END
        );
        playPauseButtonParams.topMargin = controlTopOffset(4);
        playPauseButtonParams.setMarginEnd(controlSideMargin());
        screen.addView(playPauseButton, playPauseButtonParams);
        playPauseButton.setOnClickListener(view -> toggleBackgroundMusic());

        reverseAudioButton = createMediaButton("🎭", "Abrir efeitos de voz e áudio");
        FrameLayout.LayoutParams reverseAudioButtonParams = new FrameLayout.LayoutParams(
                controlButtonSize(),
                controlButtonSize(), Gravity.TOP | Gravity.END
        );
        reverseAudioButtonParams.topMargin = controlTopOffset(5);
        reverseAudioButtonParams.setMarginEnd(controlSideMargin());
        screen.addView(reverseAudioButton, reverseAudioButtonParams);
        reverseAudioButton.setOnClickListener(view -> showVoiceEffectsMenu());

        linksButton = createMediaButton("🔗", "Abrir links do criador Fuchsia The Jellyfish");
        FrameLayout.LayoutParams linksButtonParams = new FrameLayout.LayoutParams(
                controlButtonSize(),
                controlButtonSize(), Gravity.TOP | Gravity.START
        );
        // Put the fifth button in the opposite pillarbox so it stays visible
        // on short landscape screens without covering the artwork.
        linksButtonParams.topMargin = controlTopOffset(0);
        linksButtonParams.setMarginStart(controlSideMargin());
        screen.addView(linksButton, linksButtonParams);
        linksButton.setOnClickListener(view -> {
            if (creatorLinksMenuOverlay != null) dismissCreatorLinksMenu();
            else showCreatorLinksMenu();
        });

        browserButton = createMediaButton("🌐", "Navegar na Web dentro do Bittergiggle");
        FrameLayout.LayoutParams browserButtonParams = new FrameLayout.LayoutParams(
                controlButtonSize(),
                controlButtonSize(), Gravity.TOP | Gravity.START
        );
        browserButtonParams.topMargin = controlTopOffset(1);
        browserButtonParams.setMarginStart(controlSideMargin());
        screen.addView(browserButton, browserButtonParams);
        browserButton.setOnClickListener(view -> {
            if (creatorBrowserOverlay != null) {
                closeCreatorBrowser();
            } else {
                if (creatorLinksMenuOverlay != null) dismissCreatorLinksMenu();
                showCreatorWebView("Google", "https://www.google.com/");
            }
        });

        // The tutorial belongs to the main app controls, directly under 🌐.
        tutorialButton = createMediaButton("📘", "Abrir tutorial do Bittergiggle");
        FrameLayout.LayoutParams tutorialButtonParams = new FrameLayout.LayoutParams(
                controlButtonSize(),
                controlButtonSize(), Gravity.TOP | Gravity.START
        );
        tutorialButtonParams.topMargin = controlTopOffset(2);
        tutorialButtonParams.setMarginStart(controlSideMargin());
        screen.addView(tutorialButton, tutorialButtonParams);
        tutorialButton.setOnClickListener(view -> showCreatorTutorial());

        // Configurações fica logo abaixo do tutorial, no painel lateral esquerdo.
        settingsButton = createMediaButton("⚙️", "Abrir configurações do Bittergiggle");
        FrameLayout.LayoutParams settingsButtonParams = new FrameLayout.LayoutParams(
                controlButtonSize(),
                controlButtonSize(), Gravity.TOP | Gravity.START
        );
        settingsButtonParams.topMargin = controlTopOffset(3);
        settingsButtonParams.setMarginStart(controlSideMargin());
        screen.addView(settingsButton, settingsButtonParams);
        settingsButton.setOnClickListener(view -> showSettingsMenu());

        musicProgressButton = createMediaButton("📊",
                "Abrir o Media Player e mostrar o progresso da música");
        FrameLayout.LayoutParams musicProgressButtonParams = new FrameLayout.LayoutParams(
                controlButtonSize(), controlButtonSize(), Gravity.TOP | Gravity.START
        );
        musicProgressButtonParams.topMargin = controlTopOffset(4);
        musicProgressButtonParams.setMarginStart(controlSideMargin());
        screen.addView(musicProgressButton, musicProgressButtonParams);
        musicProgressButton.setOnClickListener(view -> {
            if (musicProgressOverlay != null) dismissMusicProgressOverlay();
            else showMusicProgressOverlay();
        });

        toolsButton = createMediaButton("🧰", "Abrir o menu Recursos e ferramentas");
        FrameLayout.LayoutParams toolsButtonParams = new FrameLayout.LayoutParams(
                controlButtonSize(), controlButtonSize(), Gravity.TOP | Gravity.START
        );
        toolsButtonParams.topMargin = controlTopOffset(5);
        toolsButtonParams.setMarginStart(controlSideMargin());
        screen.addView(toolsButton, toolsButtonParams);
        toolsButton.setOnClickListener(view -> {
            if (toolsMenuOverlay != null) dismissToolsMenu();
            else showToolsMenu();
        });

        if (isTelevisionDevice()) {
            addTelevisionControlLabel(screen, exitButton, "SAIR", false, 0);
            addTelevisionControlLabel(screen, speedButton, "VELOCIDADE", false, 1);
            addTelevisionControlLabel(screen, photoButton, "SALVAR IMAGEM", false, 2);
            addTelevisionControlLabel(screen, downloadButton, "BAIXAR MÍDIA", false, 3);
            addTelevisionControlLabel(screen, playPauseButton, "PAUSAR / TOCAR", false, 4);
            addTelevisionControlLabel(screen, reverseAudioButton, "INVERTER ÁUDIO", false, 5);
            addTelevisionControlLabel(screen, linksButton, "LINKS DO CRIADOR", true, 0);
            addTelevisionControlLabel(screen, browserButton, "NAVEGADOR", true, 1);
            addTelevisionControlLabel(screen, tutorialButton, "TUTORIAL", true, 2);
            addTelevisionControlLabel(screen, settingsButton, "CONFIGURAÇÕES", true, 3);
            addTelevisionControlLabel(screen, musicProgressButton, "MEDIA PLAYER", true, 4);
            addTelevisionControlLabel(screen, toolsButton, "FERRAMENTAS", true, 5);
            configureTelevisionFocusNavigation();
        }

        screen.setFocusable(true);
        screen.setFocusableInTouchMode(true);
        screen.setContentDescription(getString(R.string.image_description));
        setContentView(screen);
        if (isTelevisionDevice()) requestTelevisionFocus(playPauseButton);

        SharedPreferences preferences =
                getSharedPreferences(PREFERENCES_NAME, Context.MODE_PRIVATE);
        playbackSpeed = normalizePlaybackSpeed(
                preferences.getFloat(PREFERENCE_AUDIO_SPEED, 1.0f)
        );
        invertArtworkWithAudio = preferences.getBoolean(
                PREFERENCE_INVERT_ARTWORK_WITH_AUDIO, true
        );
        showRedAlignmentFrame = preferences.getBoolean(
                PREFERENCE_SHOW_ALIGNMENT_FRAME, true
        );
        alignmentFrameColor = preferences.getInt(PREFERENCE_ALIGNMENT_FRAME_COLOR, Color.RED);
        repeatAudioEnabled = preferences.getBoolean(PREFERENCE_REPEAT_AUDIO, true);
        updateAlignmentFrameColor();
        updateAlignmentFrameVisibility();
        artworkVariant = normalizeArtworkVariant(
                preferences.getInt(PREFERENCE_ARTWORK_VARIANT, 0)
        );
        artwork.setImageResource(getArtworkResource(artworkVariant));
        updateArtworkAppearance();
        updateSpeedButtonLabel();

        audioManager = (AudioManager) getSystemService(Context.AUDIO_SERVICE);
        preparePlayer();
        updateMusicToggleButton();
        updateReverseAudioButton();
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

    private GradientDrawable createControlBackground(int fillColor, int strokeColor) {
        GradientDrawable background = new GradientDrawable();
        background.setColor(fillColor);
        background.setCornerRadius(dp(5));
        background.setStroke(Math.max(1, dp(isTelevisionDevice() ? 3 : 1)), strokeColor);
        return background;
    }

    private void applyControlButtonStyle(Button button) {
        StateListDrawable states = new StateListDrawable();
        states.addState(new int[]{android.R.attr.state_pressed},
                createControlBackground(Color.rgb(48, 68, 52), Color.WHITE));
        states.addState(new int[]{android.R.attr.state_hovered},
                createControlBackground(Color.rgb(38, 56, 43), Color.rgb(190, 230, 195)));
        states.addState(new int[]{android.R.attr.state_focused},
                createControlBackground(Color.rgb(34, 48, 39), Color.WHITE));
        states.addState(new int[]{},
                createControlBackground(Color.argb(145, 0, 0, 0),
                        Color.argb(170, 235, 235, 235)));
        button.setTextColor(Color.WHITE);
        button.setBackground(states);
        button.setFocusable(true);
        button.setElevation(0f);
        button.setStateListAnimator(null);
        button.setSoundEffectsEnabled(false);
        if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.N) {
            button.setPointerIcon(PointerIcon.getSystemIcon(this, PointerIcon.TYPE_HAND));
        }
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
        overlay.setBackgroundColor(Color.argb(205, 0, 0, 0));
        overlay.setClickable(true);
        overlay.setFocusable(true);
        overlay.setContentDescription("Menu de velocidade do áudio");
        overlay.setOnClickListener(view -> { });

        LinearLayout panel = new LinearLayout(this);
        panel.setOrientation(LinearLayout.VERTICAL);
        panel.setPadding(dp(14), dp(12), dp(14), dp(12));
        GradientDrawable panelBackground = new GradientDrawable(
                GradientDrawable.Orientation.TOP_BOTTOM,
                new int[]{Color.rgb(35, 49, 39), Color.rgb(12, 19, 14)}
        );
        panelBackground.setCornerRadius(dp(14));
        panelBackground.setStroke(Math.max(1, dp(1)), Color.argb(175, 220, 235, 222));
        panel.setBackground(panelBackground);
        panel.setElevation(dp(16));
        panel.setClickable(true);
        panel.setOnClickListener(view -> { });

        LinearLayout header = new LinearLayout(this);
        header.setOrientation(LinearLayout.HORIZONTAL);
        header.setGravity(Gravity.CENTER_VERTICAL);
        TextView title = new TextView(this);
        title.setText("⏱️ VELOCIDADE DO ÁUDIO");
        title.setTextColor(Color.WHITE);
        title.setTextSize(TypedValue.COMPLEX_UNIT_SP, 16);
        title.setTypeface(Typeface.DEFAULT_BOLD);
        title.setIncludeFontPadding(false);
        header.addView(title, new LinearLayout.LayoutParams(0, dp(42), 1f));

        Button close = createMediaButton("×", "Fechar menu de velocidade");
        close.setTextSize(TypedValue.COMPLEX_UNIT_SP, 21);
        header.addView(close, new LinearLayout.LayoutParams(dp(40), dp(40)));
        close.setOnClickListener(view -> dismissPlaybackSpeedMenu());
        panel.addView(header);

        TextView description = new TextView(this);
        description.setText("Escolha a velocidade de reprodução. A alteração vale para a trilha original, invertida e para o efeito selecionado.");
        description.setTextColor(Color.rgb(205, 219, 208));
        description.setTextSize(TypedValue.COMPLEX_UNIT_SP, 11);
        description.setPadding(0, 0, 0, dp(7));
        panel.addView(description);

        ScrollView scroll = new ScrollView(this);
        scroll.setFillViewport(false);
        scroll.setVerticalScrollBarEnabled(true);
        scroll.setHorizontalScrollBarEnabled(false);
        scroll.setScrollbarFadingEnabled(false);
        scroll.setOverScrollMode(View.OVER_SCROLL_NEVER);
        LinearLayout options = new LinearLayout(this);
        options.setOrientation(LinearLayout.VERTICAL);
        for (int i = 0; i < PLAYBACK_SPEEDS.length; i++) {
            options.addView(createSpeedOptionRow(i), new LinearLayout.LayoutParams(
                    LinearLayout.LayoutParams.MATCH_PARENT, dp(42)));
        }
        scroll.addView(options, new ScrollView.LayoutParams(
                ScrollView.LayoutParams.MATCH_PARENT, ScrollView.LayoutParams.WRAP_CONTENT));
        panel.addView(scroll, new LinearLayout.LayoutParams(
                LinearLayout.LayoutParams.MATCH_PARENT, 0, 1f));

        int screenWidth = rootLayout.getWidth() > 0
                ? rootLayout.getWidth() : getResources().getDisplayMetrics().widthPixels;
        int screenHeight = rootLayout.getHeight() > 0
                ? rootLayout.getHeight() : getResources().getDisplayMetrics().heightPixels;
        int menuWidth = Math.min(dp(390), Math.max(dp(270), screenWidth - dp(28)));
        int menuHeight = Math.min(dp(470), Math.max(dp(230), screenHeight - dp(32)));
        overlay.addView(panel, new FrameLayout.LayoutParams(
                menuWidth, menuHeight, Gravity.CENTER));

        speedMenuOverlay = overlay;
        rootLayout.addView(overlay, new FrameLayout.LayoutParams(
                FrameLayout.LayoutParams.MATCH_PARENT,
                FrameLayout.LayoutParams.MATCH_PARENT));
        requestTelevisionFocus(findFirstFocusable(options));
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
        StateListDrawable rowStates = new StateListDrawable();
        rowStates.addState(new int[]{android.R.attr.state_focused},
                createControlBackground(Color.rgb(34, 58, 40), Color.WHITE));
        rowStates.addState(new int[]{android.R.attr.state_pressed},
                createControlBackground(Color.rgb(48, 68, 52), Color.WHITE));
        rowStates.addState(new int[]{}, rowBackground);
        row.setBackground(rowStates);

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
        requestTelevisionFocus(speedButton);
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

    private MediaPlayer getActiveMusicPlayer() {
        if (reverseAudioEnabled && reversePlayer != null) return reversePlayer;
        if (!"normal".equals(selectedVoiceEffectId) && voiceEffectPlayer != null) {
            return voiceEffectPlayer;
        }
        return player;
    }

    private void updateMusicToggleButton() {
        if (playPauseButton == null) return;
        MediaPlayer activeMusic = getActiveMusicPlayer();
        boolean playing = activeMusic != null && activeMusic.isPlaying() && !userPausedPlayback;
        playPauseButton.setText(playing ? "⏸️" : "▶️");
        playPauseButton.setContentDescription(
                playing ? "Pausar música" : "Retomar música"
        );
        if (musicProgressOverlay != null) updateMusicProgressDisplay();
    }

    /**
     * Central toolbox for current and future optional features.
     * New functions should be added here instead of occupying another
     * permanent button slot around the artwork.
     */
    private int normalizeArtworkVariant(int variant) {
        return Math.max(0, Math.min(3, variant));
    }

    private int getArtworkResource(int variant) {
        switch (normalizeArtworkVariant(variant)) {
            case 1:
                return R.drawable.bittergiggle_alt_arms_open;
            case 2:
                return R.drawable.bittergiggle_alt_close_up;
            case 3:
                return R.drawable.bittergiggle_alt_close_up_black;
            case 0:
            default:
                return R.drawable.bittergiggle_background;
        }
    }

    private String getArtworkVariantLabel(int variant) {
        switch (normalizeArtworkVariant(variant)) {
            case 1:
                return "Bittergiggle — braços abertos";
            case 2:
                return "Bittergiggle — close-up (fundo original)";
            case 3:
                return "Bittergiggle — close-up (fundo preto)";
            case 0:
            default:
                return "Imagem original — rostos divididos";
        }
    }

    private void selectArtworkVariant(int variant) {
        artworkVariant = normalizeArtworkVariant(variant);
        if (artwork != null) {
            artwork.setImageResource(getArtworkResource(artworkVariant));
            artwork.setContentDescription(getArtworkVariantLabel(artworkVariant));
            updateArtworkAppearance();
        }
        getSharedPreferences(PREFERENCES_NAME, Context.MODE_PRIVATE)
                .edit()
                .putInt(PREFERENCE_ARTWORK_VARIANT, artworkVariant)
                .apply();
    }

    private LinearLayout createArtworkVariantOption(
            int variant, String title, int drawableResource
    ) {
        LinearLayout option = new LinearLayout(this);
        option.setOrientation(LinearLayout.HORIZONTAL);
        option.setGravity(Gravity.CENTER_VERTICAL);
        option.setPadding(dp(7), dp(5), dp(9), dp(5));
        GradientDrawable optionBackground = createControlBackground(
                Color.argb(125, 0, 0, 0),
                artworkVariant == variant
                        ? Color.rgb(145, 220, 155)
                        : Color.argb(150, 225, 235, 225)
        );
        optionBackground.setCornerRadius(dp(8));
        option.setBackground(optionBackground);
        option.setClickable(true);
        option.setFocusable(true);
        option.setContentDescription(
                "Usar imagem: " + title
                        + (artworkVariant == variant ? ". Imagem atualmente selecionada." : "")
        );

        ImageView preview = new ImageView(this);
        preview.setImageResource(drawableResource);
        preview.setScaleType(ImageView.ScaleType.CENTER_CROP);
        preview.setContentDescription("Prévia: " + title);
        option.addView(preview, new LinearLayout.LayoutParams(dp(86), dp(48)));

        LinearLayout textColumn = new LinearLayout(this);
        textColumn.setOrientation(LinearLayout.VERTICAL);
        textColumn.setGravity(Gravity.CENTER_VERTICAL);
        LinearLayout.LayoutParams textParams = new LinearLayout.LayoutParams(0,
                ViewGroup.LayoutParams.MATCH_PARENT, 1f);
        textParams.setMarginStart(dp(11));
        option.addView(textColumn, textParams);

        TextView label = new TextView(this);
        label.setText(title);
        label.setTextColor(Color.WHITE);
        label.setTextSize(TypedValue.COMPLEX_UNIT_SP, 13);
        label.setTypeface(Typeface.DEFAULT_BOLD);
        textColumn.addView(label);

        TextView status = new TextView(this);
        status.setText(artworkVariant == variant ? "✓ EM USO" : "TOCAR PARA USAR");
        status.setTextColor(artworkVariant == variant
                ? Color.rgb(150, 230, 160) : Color.rgb(175, 190, 178));
        status.setTextSize(TypedValue.COMPLEX_UNIT_SP, 10);
        textColumn.addView(status);

        option.setOnClickListener(view -> {
            selectArtworkVariant(variant);
            dismissArtworkSwitchMenu();
        });
        return option;
    }

    private void showArtworkSwitchMenu() {
        if (isClosing || rootLayout == null || artworkSwitchOverlay != null) return;

        FrameLayout overlay = new FrameLayout(this);
        overlay.setBackgroundColor(Color.argb(190, 0, 0, 0));
        overlay.setClickable(true);
        overlay.setFocusable(true);
        overlay.setContentDescription("Escolher imagem da tela inicial");
        overlay.setOnClickListener(view -> { });

        LinearLayout panel = new LinearLayout(this);
        panel.setOrientation(LinearLayout.VERTICAL);
        panel.setPadding(dp(15), dp(11), dp(15), dp(13));
        GradientDrawable panelBackground = new GradientDrawable(
                GradientDrawable.Orientation.TOP_BOTTOM,
                new int[]{Color.rgb(35, 49, 39), Color.rgb(12, 19, 14)}
        );
        panelBackground.setCornerRadius(dp(13));
        panelBackground.setStroke(Math.max(1, dp(1)), Color.argb(175, 220, 235, 222));
        panel.setBackground(panelBackground);
        panel.setElevation(dp(16));
        panel.setClickable(true);
        panel.setOnClickListener(view -> { });

        LinearLayout header = new LinearLayout(this);
        header.setOrientation(LinearLayout.HORIZONTAL);
        header.setGravity(Gravity.CENTER_VERTICAL);

        TextView title = new TextView(this);
        title.setText("🖼️ TROCAR IMAGEM");
        title.setTextColor(Color.WHITE);
        title.setTextSize(TypedValue.COMPLEX_UNIT_SP, 16);
        title.setTypeface(Typeface.DEFAULT_BOLD);
        header.addView(title, new LinearLayout.LayoutParams(0, dp(42), 1f));

        Button close = createMediaButton("×", "Fechar seleção de imagem");
        close.setTextSize(TypedValue.COMPLEX_UNIT_SP, 20);
        header.addView(close, new LinearLayout.LayoutParams(dp(40), dp(40)));
        close.setOnClickListener(view -> dismissArtworkSwitchMenu());
        panel.addView(header);

        TextView subtitle = new TextView(this);
        subtitle.setText("Escolha a imagem que aparece na tela inicial.");
        subtitle.setTextColor(Color.rgb(192, 205, 194));
        subtitle.setTextSize(TypedValue.COMPLEX_UNIT_SP, 11);
        subtitle.setPadding(0, 0, 0, dp(8));
        panel.addView(subtitle);

        LinearLayout original = createArtworkVariantOption(
                0, "Imagem original — rostos divididos", R.drawable.bittergiggle_background);
        panel.addView(original, new LinearLayout.LayoutParams(
                LinearLayout.LayoutParams.MATCH_PARENT, dp(58)));

        LinearLayout armsOpen = createArtworkVariantOption(
                1, "Bittergiggle — braços abertos", R.drawable.bittergiggle_alt_arms_open);
        LinearLayout.LayoutParams armsParams = new LinearLayout.LayoutParams(
                LinearLayout.LayoutParams.MATCH_PARENT, dp(58));
        armsParams.topMargin = dp(6);
        panel.addView(armsOpen, armsParams);

        LinearLayout closeUp = createArtworkVariantOption(
                2, "Bittergiggle — close-up (fundo original)", R.drawable.bittergiggle_alt_close_up);
        LinearLayout.LayoutParams closeUpParams = new LinearLayout.LayoutParams(
                LinearLayout.LayoutParams.MATCH_PARENT, dp(58));
        closeUpParams.topMargin = dp(6);
        panel.addView(closeUp, closeUpParams);

        LinearLayout closeUpBlack = createArtworkVariantOption(
                3, "Bittergiggle — close-up (fundo preto)",
                R.drawable.bittergiggle_alt_close_up_black);
        LinearLayout.LayoutParams closeUpBlackParams = new LinearLayout.LayoutParams(
                LinearLayout.LayoutParams.MATCH_PARENT, dp(58));
        closeUpBlackParams.topMargin = dp(6);
        panel.addView(closeUpBlack, closeUpBlackParams);

        Button backToTools = createMediaButton("‹  VOLTAR PARA FERRAMENTAS",
                "Voltar ao menu de ferramentas sem alterar a imagem selecionada");
        backToTools.setTextSize(TypedValue.COMPLEX_UNIT_SP, 12);
        LinearLayout.LayoutParams backToToolsParams = new LinearLayout.LayoutParams(
                LinearLayout.LayoutParams.MATCH_PARENT, dp(42));
        backToToolsParams.topMargin = dp(8);
        panel.addView(backToTools, backToToolsParams);
        backToTools.setOnClickListener(view -> {
            dismissArtworkSwitchMenu();
            showToolsMenu();
        });

        int availableWidth = rootLayout.getWidth() > 0
                ? rootLayout.getWidth() - dp(24) : dp(340);
        int panelWidth = Math.min(dp(460), Math.max(dp(270), availableWidth));
        overlay.addView(panel, new FrameLayout.LayoutParams(
                panelWidth, ViewGroup.LayoutParams.WRAP_CONTENT, Gravity.CENTER));

        artworkSwitchOverlay = overlay;
        rootLayout.addView(overlay, new FrameLayout.LayoutParams(
                FrameLayout.LayoutParams.MATCH_PARENT,
                FrameLayout.LayoutParams.MATCH_PARENT));
        requestTelevisionFocus(artworkVariant == 0 ? original
                : (artworkVariant == 1 ? armsOpen
                : (artworkVariant == 2 ? closeUp : closeUpBlack)));
    }

    private void dismissArtworkSwitchMenu() {
        if (artworkSwitchOverlay != null) {
            if (rootLayout != null && artworkSwitchOverlay.getParent() == rootLayout) {
                rootLayout.removeView(artworkSwitchOverlay);
            }
            artworkSwitchOverlay = null;
        }
        requestTelevisionFocus(toolsButton);
    }

    private void showAlignmentFrameColorsMenu() {
        if (isClosing || rootLayout == null || alignmentFrameColorsOverlay != null) return;

        FrameLayout overlay = new FrameLayout(this);
        overlay.setBackgroundColor(Color.argb(205, 0, 0, 0));
        overlay.setClickable(true);
        overlay.setFocusable(true);
        overlay.setOnClickListener(view -> { });

        LinearLayout panel = new LinearLayout(this);
        panel.setOrientation(LinearLayout.VERTICAL);
        panel.setPadding(dp(14), dp(12), dp(14), dp(12));
        GradientDrawable panelBackground = new GradientDrawable(
                GradientDrawable.Orientation.TOP_BOTTOM,
                new int[]{Color.rgb(35, 49, 39), Color.rgb(12, 19, 14)}
        );
        panelBackground.setCornerRadius(dp(14));
        panelBackground.setStroke(Math.max(1, dp(1)), Color.argb(175, 220, 235, 222));
        panel.setBackground(panelBackground);
        panel.setElevation(dp(16));
        panel.setClickable(true);
        panel.setOnClickListener(view -> { });

        LinearLayout header = new LinearLayout(this);
        header.setOrientation(LinearLayout.HORIZONTAL);
        header.setGravity(Gravity.CENTER_VERTICAL);
        TextView title = new TextView(this);
        title.setText("🎨 TROCAR CORES DA MOLDURA");
        title.setTextColor(Color.WHITE);
        title.setTextSize(TypedValue.COMPLEX_UNIT_SP, 15);
        title.setTypeface(Typeface.DEFAULT_BOLD);
        header.addView(title, new LinearLayout.LayoutParams(0, dp(42), 1f));

        Button close = createMediaButton("×", "Fechar seletor de cores");
        close.setTextSize(TypedValue.COMPLEX_UNIT_SP, 21);
        header.addView(close, new LinearLayout.LayoutParams(dp(40), dp(40)));
        close.setOnClickListener(view -> dismissAlignmentFrameColorsMenu());
        panel.addView(header);

        TextView description = new TextView(this);
        description.setText("As opções ficam aqui dentro. A cor escolhida é salva automaticamente.");
        description.setTextColor(Color.rgb(205, 219, 208));
        description.setTextSize(TypedValue.COMPLEX_UNIT_SP, 11);
        description.setPadding(0, 0, 0, dp(8));
        panel.addView(description);

        int[] frameColors = {
                Color.rgb(244, 37, 37), Color.rgb(255, 139, 0), Color.rgb(255, 220, 0),
                Color.rgb(38, 190, 75), Color.rgb(25, 116, 255), Color.rgb(76, 55, 190),
                Color.rgb(151, 52, 210), Color.rgb(0, 200, 210), Color.rgb(255, 90, 170),
                Color.WHITE
        };
        String[] frameColorNames = {
                "Vermelho", "Laranja", "Amarelo", "Verde", "Azul",
                "Índigo", "Violeta", "Ciano", "Rosa", "Branco"
        };

        ScrollView scroll = new ScrollView(this);
        scroll.setFillViewport(false);
        scroll.setVerticalScrollBarEnabled(true);
        scroll.setScrollbarFadingEnabled(false);
        LinearLayout colorList = new LinearLayout(this);
        colorList.setOrientation(LinearLayout.VERTICAL);
        for (int i = 0; i < frameColors.length; i++) {
            final int frameColor = frameColors[i];
            final String frameColorName = frameColorNames[i];
            Button choice = createMediaButton(
                    (alignmentFrameColor == frameColor ? "✓  " : "   ") + "●  " + frameColorName,
                    "Usar moldura " + frameColorName
            );
            choice.setTextSize(TypedValue.COMPLEX_UNIT_SP, 13);
            choice.setGravity(Gravity.CENTER_VERTICAL | Gravity.START);
            choice.setPadding(dp(12), 0, dp(10), 0);
            choice.setTextColor(Color.WHITE);
            GradientDrawable choiceBackground = createControlBackground(
                    Color.argb(55, Color.red(frameColor), Color.green(frameColor), Color.blue(frameColor)),
                    alignmentFrameColor == frameColor ? Color.WHITE : frameColor
            );
            choiceBackground.setCornerRadius(dp(7));
            choice.setBackground(choiceBackground);
            LinearLayout.LayoutParams choiceParams = new LinearLayout.LayoutParams(
                    LinearLayout.LayoutParams.MATCH_PARENT, dp(42));
            choiceParams.bottomMargin = dp(5);
            colorList.addView(choice, choiceParams);
            choice.setOnClickListener(view -> {
                setAlignmentFrameColor(frameColor);
                dismissAlignmentFrameColorsMenu();
                showAlignmentFrameColorsMenu();
            });
        }
        scroll.addView(colorList, new ScrollView.LayoutParams(
                ScrollView.LayoutParams.MATCH_PARENT, ScrollView.LayoutParams.WRAP_CONTENT));
        panel.addView(scroll, new LinearLayout.LayoutParams(
                LinearLayout.LayoutParams.MATCH_PARENT, 0, 1f));

        Button back = createMediaButton("‹  VOLTAR PARA FERRAMENTAS",
                "Voltar ao menu de ferramentas");
        back.setTextSize(TypedValue.COMPLEX_UNIT_SP, 12);
        LinearLayout.LayoutParams backParams = new LinearLayout.LayoutParams(
                LinearLayout.LayoutParams.MATCH_PARENT, dp(42));
        backParams.topMargin = dp(8);
        panel.addView(back, backParams);
        back.setOnClickListener(view -> {
            dismissAlignmentFrameColorsMenu();
            showToolsMenu();
        });

        int screenWidth = rootLayout.getWidth() > 0
                ? rootLayout.getWidth() : getResources().getDisplayMetrics().widthPixels;
        int screenHeight = rootLayout.getHeight() > 0
                ? rootLayout.getHeight() : getResources().getDisplayMetrics().heightPixels;
        int menuWidth = Math.min(dp(420), Math.max(dp(270), screenWidth - dp(28)));
        int menuHeight = Math.min(dp(560), Math.max(dp(250), screenHeight - dp(28)));
        overlay.addView(panel, new FrameLayout.LayoutParams(
                menuWidth, menuHeight, Gravity.CENTER));

        alignmentFrameColorsOverlay = overlay;
        rootLayout.addView(overlay, new FrameLayout.LayoutParams(
                FrameLayout.LayoutParams.MATCH_PARENT,
                FrameLayout.LayoutParams.MATCH_PARENT));
        requestTelevisionFocus(findFirstFocusable(colorList));
    }

    private void dismissAlignmentFrameColorsMenu() {
        if (alignmentFrameColorsOverlay != null) {
            if (rootLayout != null && alignmentFrameColorsOverlay.getParent() == rootLayout) {
                rootLayout.removeView(alignmentFrameColorsOverlay);
            }
            alignmentFrameColorsOverlay = null;
        }
        requestTelevisionFocus(toolsButton);
    }

    private void showToolsMenu() {
        if (isClosing || rootLayout == null || toolsMenuOverlay != null) return;

        FrameLayout overlay = new FrameLayout(this);
        overlay.setBackgroundColor(Color.argb(185, 0, 0, 0));
        overlay.setClickable(true);
        overlay.setFocusable(true);
        overlay.setContentDescription("Menu de ferramentas do Bittergiggle");
        overlay.setOnClickListener(view -> { });

        LinearLayout panel = new LinearLayout(this);
        panel.setOrientation(LinearLayout.VERTICAL);
        panel.setPadding(dp(16), dp(12), dp(16), dp(14));
        GradientDrawable background = new GradientDrawable(
                GradientDrawable.Orientation.TOP_BOTTOM,
                new int[]{Color.rgb(35, 49, 39), Color.rgb(12, 19, 14)}
        );
        background.setCornerRadius(dp(13));
        background.setStroke(Math.max(1, dp(1)), Color.argb(175, 220, 235, 222));
        panel.setBackground(background);
        panel.setElevation(dp(16));
        panel.setClickable(true);
        panel.setOnClickListener(view -> { });

        LinearLayout header = new LinearLayout(this);
        header.setOrientation(LinearLayout.HORIZONTAL);
        header.setGravity(Gravity.CENTER_VERTICAL);

        TextView title = new TextView(this);
        title.setText("🧰 FERRAMENTAS");
        title.setTextColor(Color.WHITE);
        title.setTextSize(TypedValue.COMPLEX_UNIT_SP, 17);
        title.setTypeface(Typeface.DEFAULT_BOLD);
        title.setIncludeFontPadding(false);
        header.addView(title, new LinearLayout.LayoutParams(0, dp(44), 1f));

        Button close = createMediaButton("×", "Fechar menu de ferramentas");
        close.setTextSize(TypedValue.COMPLEX_UNIT_SP, 20);
        header.addView(close, new LinearLayout.LayoutParams(dp(40), dp(40)));
        close.setOnClickListener(view -> dismissToolsMenu());
        panel.addView(header);

        TextView subtitle = new TextView(this);
        subtitle.setText("Escolha uma ferramenta: trocar a arte, personalizar a moldura ou abrir o protetor de tela Bittergiggle DVD.");
        subtitle.setTextColor(Color.rgb(192, 205, 194));
        subtitle.setTextSize(TypedValue.COMPLEX_UNIT_SP, 12);
        subtitle.setPadding(0, 0, 0, dp(8));
        panel.addView(subtitle);

        Button frameColorsButton = createMediaButton(
                "🎨  TROCAR CORES DA MOLDURA",
                "Abrir o menu com as cores de alinhamento disponíveis"
        );
        frameColorsButton.setTextSize(TypedValue.COMPLEX_UNIT_SP, 13);
        frameColorsButton.setGravity(Gravity.CENTER_VERTICAL | Gravity.START);
        frameColorsButton.setPadding(dp(12), dp(8), dp(12), dp(8));
        LinearLayout.LayoutParams frameColorsParams = new LinearLayout.LayoutParams(
                LinearLayout.LayoutParams.MATCH_PARENT, dp(52));
        frameColorsParams.bottomMargin = dp(8);
        panel.addView(frameColorsButton, frameColorsParams);
        frameColorsButton.setOnClickListener(view -> {
            dismissToolsMenu();
            showAlignmentFrameColorsMenu();
        });

        Button switchArtwork = createMediaButton(
                "🖼️  TROCAR IMAGEM",
                "Escolher uma das imagens para a tela inicial do Bittergiggle"
        );
        switchArtwork.setTextSize(TypedValue.COMPLEX_UNIT_SP, 13);
        switchArtwork.setGravity(Gravity.CENTER_VERTICAL | Gravity.START);
        switchArtwork.setPadding(dp(12), dp(8), dp(12), dp(8));
        switchArtwork.setMaxLines(2);
        LinearLayout.LayoutParams switchArtworkParams = new LinearLayout.LayoutParams(
                LinearLayout.LayoutParams.MATCH_PARENT, dp(54));
        switchArtworkParams.bottomMargin = dp(8);
        panel.addView(switchArtwork, switchArtworkParams);
        switchArtwork.setOnClickListener(view -> {
            dismissToolsMenu();
            showArtworkSwitchMenu();
        });

        Button dvdScreensaver = createMediaButton(
                "📀  BITTER GIGGLE DVD",
                "Abrir o protetor de tela DVD com o logotipo Bittergiggle quicando e mudando de cor"
        );
        dvdScreensaver.setTextSize(TypedValue.COMPLEX_UNIT_SP, 13);
        dvdScreensaver.setGravity(Gravity.CENTER_VERTICAL | Gravity.START);
        dvdScreensaver.setPadding(dp(12), dp(8), dp(12), dp(8));
        dvdScreensaver.setMaxLines(2);
        LinearLayout.LayoutParams dvdParams = new LinearLayout.LayoutParams(
                LinearLayout.LayoutParams.MATCH_PARENT, dp(54));
        dvdParams.bottomMargin = dp(8);
        panel.addView(dvdScreensaver, dvdParams);
        dvdScreensaver.setOnClickListener(view -> {
            dismissToolsMenu();
            showDvdScreensaver();
        });

        TextView futureHint = new TextView(this);
        futureHint.setText("O letreiro começa branco. Ao atingir cada borda, percorre nove cores (branco + oito cores clássicas) e continua quicando em loop infinito.");
        futureHint.setTextColor(Color.rgb(160, 177, 163));
        futureHint.setTextSize(TypedValue.COMPLEX_UNIT_SP, 11);
        futureHint.setGravity(Gravity.CENTER);
        futureHint.setPadding(0, dp(12), 0, dp(2));
        panel.addView(futureHint);

        int availableWidth = rootLayout.getWidth() > 0
                ? rootLayout.getWidth() - dp(24) : dp(340);
        int panelWidth = Math.min(dp(460), Math.max(dp(270), availableWidth));
        overlay.addView(panel, new FrameLayout.LayoutParams(
                panelWidth, ViewGroup.LayoutParams.WRAP_CONTENT, Gravity.CENTER));

        toolsMenuOverlay = overlay;
        rootLayout.addView(overlay, new FrameLayout.LayoutParams(
                FrameLayout.LayoutParams.MATCH_PARENT,
                FrameLayout.LayoutParams.MATCH_PARENT));
        requestTelevisionFocus(switchArtwork);
    }

    private void dismissToolsMenu() {
        if (toolsMenuOverlay != null) {
            if (rootLayout != null && toolsMenuOverlay.getParent() == rootLayout) {
                rootLayout.removeView(toolsMenuOverlay);
            }
            toolsMenuOverlay = null;
        }
        requestTelevisionFocus(toolsButton);
    }

    private void showDvdScreensaver() {
        if (isClosing || rootLayout == null || dvdScreensaverOverlay != null) return;

        FrameLayout overlay = new FrameLayout(this);
        overlay.setBackgroundColor(Color.BLACK);
        overlay.setFocusable(true);
        overlay.setFocusableInTouchMode(true);
        overlay.setContentDescription(
                "Protetor de tela Bittergiggle DVD. O logotipo quica nas bordas e muda de cor."
        );

        DvdBounceView animation = new DvdBounceView(this, R.drawable.bittergiggle_dvd_logo);
        overlay.addView(animation, new FrameLayout.LayoutParams(
                FrameLayout.LayoutParams.MATCH_PARENT,
                FrameLayout.LayoutParams.MATCH_PARENT
        ));

        Button close = createMediaButton("×", "Fechar o protetor de tela DVD");
        close.setTextSize(TypedValue.COMPLEX_UNIT_SP, 21);
        close.setAlpha(0.72f);
        FrameLayout.LayoutParams closeParams = new FrameLayout.LayoutParams(
                dp(42), dp(42), Gravity.TOP | Gravity.END);
        closeParams.topMargin = dp(10);
        closeParams.setMarginEnd(dp(10));
        overlay.addView(close, closeParams);
        close.setOnClickListener(view -> dismissDvdScreensaver());

        dvdScreensaverOverlay = overlay;
        dvdBounceView = animation;
        rootLayout.addView(overlay, new FrameLayout.LayoutParams(
                FrameLayout.LayoutParams.MATCH_PARENT,
                FrameLayout.LayoutParams.MATCH_PARENT
        ));
        hideSystemBars();
        overlay.requestFocus();
        requestTelevisionFocus(close);
    }

    private void dismissDvdScreensaver() {
        if (dvdScreensaverOverlay != null) {
            if (rootLayout != null && dvdScreensaverOverlay.getParent() == rootLayout) {
                rootLayout.removeView(dvdScreensaverOverlay);
            }
            dvdScreensaverOverlay = null;
        }
        dvdBounceView = null;
        hideSystemBars();
        requestTelevisionFocus(toolsButton);
    }

    private void showMusicProgressOverlay() {
        if (isClosing || rootLayout == null || musicProgressOverlay != null) return;

        FrameLayout overlay = new FrameLayout(this);
        overlay.setBackgroundColor(Color.argb(185, 0, 0, 0));
        overlay.setClickable(true);
        overlay.setFocusable(true);
        overlay.setContentDescription("Progresso em tempo real da música");
        overlay.setOnClickListener(view -> { });

        LinearLayout panel = new LinearLayout(this);
        panel.setOrientation(LinearLayout.VERTICAL);
        panel.setPadding(dp(16), dp(12), dp(16), dp(14));
        GradientDrawable background = new GradientDrawable(
                GradientDrawable.Orientation.TOP_BOTTOM,
                new int[]{Color.rgb(35, 49, 39), Color.rgb(12, 19, 14)}
        );
        background.setCornerRadius(dp(13));
        background.setStroke(Math.max(1, dp(1)), Color.argb(175, 220, 235, 222));
        panel.setBackground(background);
        panel.setElevation(dp(16));
        panel.setClickable(true);
        panel.setOnClickListener(view -> { });

        LinearLayout header = new LinearLayout(this);
        header.setOrientation(LinearLayout.HORIZONTAL);
        header.setGravity(Gravity.CENTER_VERTICAL);

        TextView title = new TextView(this);
        title.setText("📊 PROGRESSO DA MÚSICA");
        title.setTextColor(Color.WHITE);
        title.setTextSize(TypedValue.COMPLEX_UNIT_SP, 16);
        title.setTypeface(Typeface.DEFAULT_BOLD);
        title.setIncludeFontPadding(false);
        header.addView(title, new LinearLayout.LayoutParams(0, dp(42), 1f));

        Button close = createMediaButton("×", "Fechar progresso da música");
        close.setTextSize(TypedValue.COMPLEX_UNIT_SP, 20);
        header.addView(close, new LinearLayout.LayoutParams(dp(40), dp(40)));
        close.setOnClickListener(view -> dismissMusicProgressOverlay());
        panel.addView(header);

        musicProgressTrack = new TextView(this);
        musicProgressTrack.setTextColor(Color.rgb(220, 235, 222));
        musicProgressTrack.setTextSize(TypedValue.COMPLEX_UNIT_SP, 13);
        musicProgressTrack.setTypeface(Typeface.DEFAULT_BOLD);
        musicProgressTrack.setGravity(Gravity.CENTER);
        musicProgressTrack.setPadding(0, dp(5), 0, dp(6));
        panel.addView(musicProgressTrack, new LinearLayout.LayoutParams(
                LinearLayout.LayoutParams.MATCH_PARENT, dp(30)));

        musicProgressBar = new ProgressBar(
                this, null, android.R.attr.progressBarStyleHorizontal);
        musicProgressBar.setMax(1000);
        musicProgressBar.setProgress(0);
        musicProgressBar.setProgressTintList(
                android.content.res.ColorStateList.valueOf(Color.rgb(105, 220, 145)));
        musicProgressBar.setProgressBackgroundTintList(
                android.content.res.ColorStateList.valueOf(Color.rgb(62, 72, 64)));
        LinearLayout.LayoutParams barParams = new LinearLayout.LayoutParams(
                LinearLayout.LayoutParams.MATCH_PARENT, dp(9));
        barParams.topMargin = dp(9);
        barParams.bottomMargin = dp(12);
        panel.addView(musicProgressBar, barParams);

        LinearLayout times = new LinearLayout(this);
        times.setOrientation(LinearLayout.HORIZONTAL);
        times.setGravity(Gravity.CENTER_VERTICAL);

        musicProgressElapsed = new TextView(this);
        musicProgressElapsed.setTextColor(Color.WHITE);
        musicProgressElapsed.setTextSize(TypedValue.COMPLEX_UNIT_SP, 13);
        musicProgressElapsed.setTypeface(Typeface.MONOSPACE, Typeface.BOLD);
        times.addView(musicProgressElapsed, new LinearLayout.LayoutParams(0, dp(30), 1f));

        musicProgressRemaining = new TextView(this);
        musicProgressRemaining.setTextColor(Color.rgb(145, 235, 170));
        musicProgressRemaining.setTextSize(TypedValue.COMPLEX_UNIT_SP, 13);
        musicProgressRemaining.setTypeface(Typeface.DEFAULT_BOLD);
        musicProgressRemaining.setGravity(Gravity.END | Gravity.CENTER_VERTICAL);
        times.addView(musicProgressRemaining, new LinearLayout.LayoutParams(
                ViewGroup.LayoutParams.WRAP_CONTENT, dp(30)));
        panel.addView(times);

        musicProgressRepeatHint = new TextView(this);
        musicProgressRepeatHint.setText("A barra volta ao início automaticamente quando a trilha repetir.");
        musicProgressRepeatHint.setTextColor(Color.rgb(192, 205, 194));
        musicProgressRepeatHint.setTextSize(TypedValue.COMPLEX_UNIT_SP, 11);
        musicProgressRepeatHint.setGravity(Gravity.CENTER);
        musicProgressRepeatHint.setPadding(0, dp(5), 0, 0);
        panel.addView(musicProgressRepeatHint);

        Button restartAudio = createMediaButton(
                "↺  REINICIAR ÁUDIO", "Voltar a faixa atual ao início e reproduzi-la novamente"
        );
        restartAudio.setTextSize(TypedValue.COMPLEX_UNIT_SP, 12);
        LinearLayout.LayoutParams restartParams = new LinearLayout.LayoutParams(
                LinearLayout.LayoutParams.MATCH_PARENT, dp(42));
        restartParams.topMargin = dp(10);
        panel.addView(restartAudio, restartParams);
        restartAudio.setOnClickListener(view -> restartActiveAudioFromBeginning());

        int availableWidth = rootLayout.getWidth() > 0
                ? rootLayout.getWidth() - dp(36) : dp(320);
        int panelWidth = Math.min(dp(420), Math.max(dp(260), availableWidth));
        FrameLayout.LayoutParams panelParams = new FrameLayout.LayoutParams(
                panelWidth, ViewGroup.LayoutParams.WRAP_CONTENT, Gravity.CENTER);
        overlay.addView(panel, panelParams);

        musicProgressOverlay = overlay;
        updateMusicProgressRepeatVisibility();
        rootLayout.addView(overlay, new FrameLayout.LayoutParams(
                FrameLayout.LayoutParams.MATCH_PARENT,
                FrameLayout.LayoutParams.MATCH_PARENT));
        updateMusicProgressDisplay();
        musicProgressHandler.removeCallbacks(musicProgressUpdater);
        musicProgressHandler.post(musicProgressUpdater);
        requestTelevisionFocus(close);
    }

    private void restartActiveAudioFromBeginning() {
        MediaPlayer activeMusic = getActiveMusicPlayer();
        if (activeMusic == null || isClosing) return;
        boolean shouldPlay = !userPausedPlayback && activityResumed;
        try {
            activeMusic.seekTo(0);
            soundtrackCompleted = false;
            if (shouldPlay && !activeMusic.isPlaying()) activeMusic.start();
            if (!shouldPlay) {
                userPausedPlayback = true;
                pauseBundledMusicPlayers();
            }
        } catch (IllegalStateException exception) {
            android.util.Log.e("Bittergiggle", "Não foi possível reiniciar o áudio.", exception);
        }
        updateMusicToggleButton();
        updateMusicProgressDisplay();
    }

    private void dismissMusicProgressOverlay() {
        musicProgressHandler.removeCallbacks(musicProgressUpdater);
        if (musicProgressOverlay != null) {
            if (rootLayout != null && musicProgressOverlay.getParent() == rootLayout) {
                rootLayout.removeView(musicProgressOverlay);
            }
            musicProgressOverlay = null;
        }
        musicProgressBar = null;
        musicProgressTrack = null;
        musicProgressElapsed = null;
        musicProgressRemaining = null;
        musicProgressRepeatHint = null;
        if (settingsOverlay == null) requestTelevisionFocus(toolsButton);
    }

    private void updateMusicProgressRepeatVisibility() {
        int visibility = repeatAudioEnabled ? View.VISIBLE : View.GONE;
        if (musicProgressRemaining != null) musicProgressRemaining.setVisibility(visibility);
        if (musicProgressRepeatHint != null) musicProgressRepeatHint.setVisibility(visibility);
    }

    private void updateMusicProgressDisplay() {
        if (musicProgressOverlay == null) return;
        MediaPlayer activeMusic = getActiveMusicPlayer();
        if (activeMusic == null) {
            if (musicProgressTrack != null) musicProgressTrack.setText("MÚSICA INDISPONÍVEL");
            if (musicProgressElapsed != null) musicProgressElapsed.setText("--:-- / --:--");
            if (musicProgressRemaining != null) musicProgressRemaining.setText("REPETE EM --:--");
            if (musicProgressBar != null) musicProgressBar.setProgress(0);
            return;
        }

        try {
            int duration = Math.max(0, activeMusic.getDuration());
            int position = Math.max(0, activeMusic.getCurrentPosition());
            if (duration > 0) {
                position = Math.min(position, duration);
                int progress = (int) Math.round(position * 1000.0 / duration);
                if (musicProgressBar != null) {
                    musicProgressBar.setProgress(Math.max(0, Math.min(1000, progress)));
                }
                if (musicProgressElapsed != null) {
                    musicProgressElapsed.setText(
                            formatCreatorMediaTime(position) + " / "
                                    + formatCreatorMediaTime(duration));
                }

                // Convert remaining media time to wall-clock time at the current speed.
                double safeSpeed = Math.max(0.5, playbackSpeed);
                long remainingMediaMs = Math.max(0L, (long) duration - position);
                int remainingClockMs = (int) Math.min(Integer.MAX_VALUE,
                        Math.ceil(remainingMediaMs / safeSpeed));
                if (musicProgressRemaining != null) {
                    musicProgressRemaining.setText(
                            "REPETE EM " + formatCreatorMediaTime(remainingClockMs));
                }
            } else {
                if (musicProgressElapsed != null) musicProgressElapsed.setText("--:-- / --:--");
                if (musicProgressRemaining != null) {
                    musicProgressRemaining.setText("REPETE EM --:--");
                }
                if (musicProgressBar != null) musicProgressBar.setProgress(0);
            }

            boolean playing = activeMusic.isPlaying() && !userPausedPlayback;
            if (musicProgressTrack != null) {
                String trackLabel = reverseAudioEnabled
                        ? "ÁUDIO INVERTIDO"
                        : ("normal".equals(selectedVoiceEffectId)
                        ? "ÁUDIO ORIGINAL"
                        : BittergiggleVoiceEffects.get(selectedVoiceEffectId).name.toUpperCase(Locale.ROOT));
                musicProgressTrack.setText(trackLabel
                        + (playing ? "  •  TOCANDO" : "  •  PAUSADO"));
            }
        } catch (IllegalStateException exception) {
            // The player may be released while the progress overlay is closing.
        }
    }

    private void updateReverseAudioButton() {
        if (reverseAudioButton == null) return;
        boolean effectSelected = reverseAudioEnabled
                || !"normal".equals(selectedVoiceEffectId);
        reverseAudioButton.setText("🎭");
        reverseAudioButton.setContentDescription(
                "Efeitos de áudio. Selecionado: "
                        + BittergiggleVoiceEffects.get(selectedVoiceEffectId).name
                        + (reverseAudioEnabled ? ". Áudio invertido." : ". Abrir menu de efeitos.")
        );
        StateListDrawable states = new StateListDrawable();
        states.addState(new int[]{android.R.attr.state_focused},
                createControlBackground(effectSelected
                        ? Color.rgb(42, 112, 67) : Color.rgb(34, 48, 39), Color.WHITE));
        states.addState(new int[]{android.R.attr.state_pressed},
                createControlBackground(Color.rgb(48, 88, 58), Color.WHITE));
        states.addState(new int[]{},
                createControlBackground(effectSelected
                        ? Color.argb(205, 42, 104, 65) : Color.argb(145, 0, 0, 0),
                        Color.argb(170, 235, 235, 235)));
        reverseAudioButton.setBackground(states);
    }

    private void toggleBackgroundMusic() {
        MediaPlayer activeMusic = getActiveMusicPlayer();
        if (isClosing || activeMusic == null) return;

        if (userPausedPlayback || !activeMusic.isPlaying()) {
            userPausedPlayback = false;
            if (soundtrackCompleted) {
                try {
                    activeMusic.seekTo(0);
                    soundtrackCompleted = false;
                } catch (IllegalStateException exception) {
                    android.util.Log.e("Bittergiggle",
                            "Não foi possível voltar a música ao início.", exception);
                }
            }
            startPlayback();
        } else {
            userPausedPlayback = true;
            pauseBundledMusicPlayers();
            updateMusicToggleButton();
        }
    }

    private void setRepeatAudioEnabled(boolean enabled) {
        if (repeatAudioEnabled == enabled) return;
        repeatAudioEnabled = enabled;
        getSharedPreferences(PREFERENCES_NAME, Context.MODE_PRIVATE)
                .edit()
                .putBoolean(PREFERENCE_REPEAT_AUDIO, repeatAudioEnabled)
                .apply();
        setMusicPlayerLooping(player, repeatAudioEnabled);
        setMusicPlayerLooping(reversePlayer, repeatAudioEnabled);
        setMusicPlayerLooping(voiceEffectPlayer, repeatAudioEnabled);
        updateMusicProgressRepeatVisibility();
        updateSettingsRepeatAudioToggleButton();

        if (repeatAudioEnabled && soundtrackCompleted && !userPausedPlayback && !isClosing) {
            MediaPlayer activeMusic = getActiveMusicPlayer();
            try {
                if (activeMusic != null) activeMusic.seekTo(0);
                soundtrackCompleted = false;
                startPlayback();
            } catch (IllegalStateException exception) {
                android.util.Log.e("Bittergiggle",
                        "Não foi possível reiniciar a música ao ativar a repetição.", exception);
            }
        }
        updateMusicToggleButton();
    }

    private void setMusicPlayerLooping(MediaPlayer music, boolean looping) {
        if (music == null) return;
        try {
            music.setLooping(looping);
        } catch (IllegalStateException exception) {
            android.util.Log.e("Bittergiggle",
                    "Não foi possível alterar a repetição da música.", exception);
        }
    }


    private void showVoiceEffectsMenu() {
        if (isClosing || rootLayout == null || voiceEffectsOverlay != null) return;
        FrameLayout overlay = new FrameLayout(this);
        overlay.setBackgroundColor(Color.argb(210, 0, 0, 0));
        overlay.setClickable(true);
        overlay.setFocusable(true);
        overlay.setOnClickListener(view -> { });

        LinearLayout panel = new LinearLayout(this);
        panel.setOrientation(LinearLayout.VERTICAL);
        panel.setPadding(dp(14), dp(12), dp(14), dp(12));
        GradientDrawable background = new GradientDrawable(
                GradientDrawable.Orientation.TOP_BOTTOM,
                new int[]{Color.rgb(35, 49, 39), Color.rgb(12, 19, 14)}
        );
        background.setCornerRadius(dp(14));
        background.setStroke(Math.max(1, dp(1)), Color.argb(175, 220, 235, 222));
        panel.setBackground(background);
        panel.setElevation(dp(16));
        panel.setClickable(true);
        panel.setOnClickListener(view -> { });

        LinearLayout header = new LinearLayout(this);
        header.setOrientation(LinearLayout.HORIZONTAL);
        header.setGravity(Gravity.CENTER_VERTICAL);
        TextView title = new TextView(this);
        title.setText("🎭 EFEITOS DE ÁUDIO");
        title.setTextColor(Color.WHITE);
        title.setTextSize(TypedValue.COMPLEX_UNIT_SP, 17);
        title.setTypeface(Typeface.DEFAULT_BOLD);
        title.setPadding(0, 0, 0, dp(5));
        header.addView(title, new LinearLayout.LayoutParams(0, dp(42), 1f));
        Button close = createMediaButton("×", "Fechar menu de efeitos de áudio");
        close.setTextSize(TypedValue.COMPLEX_UNIT_SP, 21);
        header.addView(close, new LinearLayout.LayoutParams(dp(40), dp(40)));
        close.setOnClickListener(view -> dismissVoiceEffectsMenu());
        panel.addView(header);

        TextView description = new TextView(this);
        description.setText("Escolha um efeito e ouça a mudança imediatamente, sem gerar um arquivo de prévia. “Para trás” continua sendo o modo especial que também pode espelhar a imagem.");
        description.setTextColor(Color.rgb(210, 222, 213));
        description.setTextSize(TypedValue.COMPLEX_UNIT_SP, 11);
        description.setPadding(0, 0, 0, dp(8));
        panel.addView(description);

        ScrollView scroll = new ScrollView(this);
        scroll.setVerticalScrollBarEnabled(false);
        LinearLayout rows = new LinearLayout(this);
        rows.setOrientation(LinearLayout.VERTICAL);

        addDownloadSectionTitle(rows, "EFEITOS DE VOZ E ÁUDIO");
        for (BittergiggleVoiceEffects.Preset preset : BittergiggleVoiceEffects.voice()) {
            addVoiceEffectChoice(rows, preset);
        }
        addDownloadSectionTitle(rows, "ESTILOS MUSICAIS");
        for (BittergiggleVoiceEffects.Preset preset : BittergiggleVoiceEffects.music()) {
            addVoiceEffectChoice(rows, preset);
        }

        scroll.addView(rows);
        panel.addView(scroll, new LinearLayout.LayoutParams(
                LinearLayout.LayoutParams.MATCH_PARENT, 0, 1f));

        int width = Math.min(dp(isTelevisionDevice() ? 620 : 520),
                getResources().getDisplayMetrics().widthPixels - dp(24));
        int height = Math.min((int) (getResources().getDisplayMetrics().heightPixels * 0.82f),
                dp(isTelevisionDevice() ? 720 : 690));
        overlay.addView(panel, new FrameLayout.LayoutParams(
                width, height, Gravity.CENTER));
        voiceEffectsOverlay = overlay;
        rootLayout.addView(overlay, new FrameLayout.LayoutParams(
                FrameLayout.LayoutParams.MATCH_PARENT, FrameLayout.LayoutParams.MATCH_PARENT));
        requestTelevisionFocus(close);
    }

    private void addVoiceEffectChoice(
            LinearLayout container,
            BittergiggleVoiceEffects.Preset preset
    ) {
        String selected = selectedVoiceEffectId.equals(preset.id)
                ? "  •  SELECIONADO"
                : "";
        Button choice = createMediaButton(
                (preset.backwards ? "⏪  " : preset.musicStyle ? "♫  " : "🎭  ")
                        + preset.name + selected,
                preset.description()
        );
        choice.setTextSize(TypedValue.COMPLEX_UNIT_SP, 12);
        choice.setGravity(Gravity.CENTER_VERTICAL | Gravity.START);
        LinearLayout.LayoutParams params = new LinearLayout.LayoutParams(
                LinearLayout.LayoutParams.MATCH_PARENT, dp(44));
        params.bottomMargin = dp(3);
        container.addView(choice, params);
        choice.setOnClickListener(view -> selectVoiceEffect(preset));
    }

    private void dismissVoiceEffectsMenu() {
        if (voiceEffectsOverlay == null) return;
        if (rootLayout != null && voiceEffectsOverlay.getParent() == rootLayout) {
            rootLayout.removeView(voiceEffectsOverlay);
        }
        voiceEffectsOverlay = null;
        requestTelevisionFocus(reverseAudioButton);
    }

    private BittergiggleVoiceEffects.Preset getSelectedVoiceEffect() {
        return BittergiggleVoiceEffects.get(selectedVoiceEffectId);
    }

    private void selectVoiceEffect(BittergiggleVoiceEffects.Preset preset) {
        if (isClosing || preset == null) return;
        if (preset.backwards) {
            if (!reverseAudioEnabled) toggleAudioDirection();
            selectedVoiceEffectId = "backwards";
            updateReverseAudioButton();
            dismissVoiceEffectsMenu();
            return;
        }

        MediaPlayer previous = getActiveMusicPlayer();
        boolean wasPlaying = false;
        float progress = 0f;
        try {
            wasPlaying = previous != null && previous.isPlaying();
            if (previous != null) {
                int duration = previous.getDuration();
                int position = Math.max(0, previous.getCurrentPosition());
                if (duration > 0) progress = Math.max(0f, Math.min(1f, position / (float) duration));
            }
        } catch (IllegalStateException ignored) { }
        boolean shouldResume = wasPlaying || (!userPausedPlayback && activityResumed);

        // The effect is already rendered in its own compact AAC/M4A. There is no encoding,
        // SoundTouch pass, or DSP work when the user changes the selected preset.
        pauseBundledMusicPlayers();

        if ("normal".equals(preset.id)) {
            MediaPlayer oldEffect = voiceEffectPlayer;
            voiceEffectPlayer = null;
            reverseAudioEnabled = false;
            selectedVoiceEffectId = "normal";
            if (oldEffect != null) {
                try { oldEffect.release(); } catch (RuntimeException ignored) { }
            }
            if (player != null) {
                try {
                    int duration = player.getDuration();
                    if (duration > 0) player.seekTo(Math.min(duration - 1, (int) (duration * progress)));
                    else player.seekTo(0);
                } catch (IllegalStateException ignored) { }
            }
            soundtrackCompleted = false;
            applyPlaybackSpeed(player, playbackSpeed);
            updateArtworkAppearance();
            updateReverseAudioButton();
            dismissVoiceEffectsMenu();
            userPausedPlayback = !shouldResume;
            if (shouldResume) startPlayback();
            else pauseBundledMusicPlayers();
            updateMusicToggleButton();
            if (musicProgressOverlay != null) updateMusicProgressDisplay();
            return;
        }

        int audioResource = getResources().getIdentifier(
                "voice_" + preset.id, "raw", getPackageName());
        if (audioResource == 0) {
            android.util.Log.e("Bittergiggle",
                    "Áudio AAC pré-renderizado não encontrado para o efeito: " + preset.id);
            if (shouldResume) startPlayback();
            updateMusicToggleButton();
            return;
        }

        MediaPlayer nextEffect;
        try {
            nextEffect = createBundledMusicPlayer(audioResource);
            int duration = nextEffect.getDuration();
            if (duration > 0) {
                nextEffect.seekTo(Math.min(duration - 1, (int) (duration * progress)));
            }
            if (!applyPlaybackSpeed(nextEffect, playbackSpeed)) {
                nextEffect.release();
                if (shouldResume) startPlayback();
                return;
            }
        } catch (IOException | IllegalStateException exception) {
            android.util.Log.e("Bittergiggle",
                    "Não foi possível abrir o M4A do efeito " + preset.id, exception);
            if (shouldResume) startPlayback();
            return;
        }

        MediaPlayer oldEffect = voiceEffectPlayer;
        voiceEffectPlayer = nextEffect;
        reverseAudioEnabled = false;
        selectedVoiceEffectId = preset.id;
        soundtrackCompleted = false;
        if (oldEffect != null && oldEffect != nextEffect) {
            try { oldEffect.release(); } catch (RuntimeException ignored) { }
        }

        updateArtworkAppearance();
        updateReverseAudioButton();
        dismissVoiceEffectsMenu();
        userPausedPlayback = !shouldResume;
        setPlayerVolume(focusVolume);
        if (shouldResume) startPlayback();
        else pauseBundledMusicPlayers();
        updateMusicToggleButton();
        if (musicProgressOverlay != null) updateMusicProgressDisplay();
    }


    private void toggleAudioDirection() {
        if (isClosing || player == null || reversePlayer == null) return;

        // Stop both players before changing direction. The selected direction
        // always resumes immediately, even when the previous track was paused.
        pauseBundledMusicPlayers();
        if (voiceEffectPlayer != null) {
            try { voiceEffectPlayer.release(); } catch (RuntimeException ignored) { }
            voiceEffectPlayer = null;
        }
        selectedVoiceEffectId = "normal";
        reverseAudioEnabled = !reverseAudioEnabled;
        userPausedPlayback = false;
        updateArtworkAppearance();
        applyPlaybackSpeed(getActiveMusicPlayer(), playbackSpeed);
        setPlayerVolume(focusVolume);
        startPlayback();
        updateReverseAudioButton();
        updateMusicToggleButton();
    }

    private boolean applyPlaybackSpeed(float speed) {
        return applyPlaybackSpeed(getActiveMusicPlayer(), speed);
    }

    private boolean applyPlaybackSpeed(MediaPlayer target, float speed) {
        if (target == null) return false;
        try {
            // The selected effect is already baked into its AAC/M4A. Only the user's
            // playback-speed control is applied here; pitch/effect are not layered twice.
            PlaybackParams parameters = new PlaybackParams();
            parameters.setSpeed(Math.max(0.25f, Math.min(4.0f, speed)));
            parameters.setPitch(1.0f);
            target.setPlaybackParams(parameters);
            return true;
        } catch (IllegalStateException | IllegalArgumentException exception) {
            android.util.Log.e("Bittergiggle",
                    "Não foi possível alterar a velocidade da faixa selecionada.", exception);
            return false;
        }
    }


    private boolean setPlaybackSpeed(float speed) {
        float safeSpeed = normalizePlaybackSpeed(speed);
        if (!applyPlaybackSpeed(player, safeSpeed)
                || !applyPlaybackSpeed(reversePlayer, safeSpeed)
                || (voiceEffectPlayer != null && !applyPlaybackSpeed(voiceEffectPlayer, safeSpeed))) return false;

        playbackSpeed = safeSpeed;
        getSharedPreferences(PREFERENCES_NAME, Context.MODE_PRIVATE)
                .edit()
                .putFloat(PREFERENCE_AUDIO_SPEED, playbackSpeed)
                .apply();
        updateSpeedButtonLabel();
        return true;
    }


    private void updateArtworkAppearance() {
        if (artwork == null) return;
        // Mirror left-to-right while reversed audio is active; keep the original colors.
        artwork.setScaleX(reverseAudioEnabled && invertArtworkWithAudio ? -1f : 1f);
    }

    private Bitmap createMirroredArtwork(Bitmap source) {
        Matrix horizontalFlip = new Matrix();
        horizontalFlip.setScale(-1f, 1f);
        horizontalFlip.postTranslate(source.getWidth(), 0f);
        return Bitmap.createBitmap(
                source, 0, 0, source.getWidth(), source.getHeight(), horizontalFlip, true
        );
    }

    private void showArtworkDownloadMenu() {
        if (isClosing || rootLayout == null || artworkDownloadMenuOverlay != null) return;
        FrameLayout overlay = new FrameLayout(this);
        overlay.setBackgroundColor(Color.argb(205, 0, 0, 0));
        overlay.setClickable(true);
        overlay.setFocusable(true);
        overlay.setOnClickListener(view -> { });

        LinearLayout panel = new LinearLayout(this);
        panel.setOrientation(LinearLayout.VERTICAL);
        panel.setPadding(dp(16), dp(14), dp(16), dp(14));
        GradientDrawable background = new GradientDrawable(
                GradientDrawable.Orientation.TOP_BOTTOM,
                new int[]{Color.rgb(35, 49, 39), Color.rgb(12, 19, 14)}
        );
        background.setCornerRadius(dp(14));
        background.setStroke(Math.max(1, dp(1)), Color.argb(170, 220, 235, 222));
        panel.setBackground(background);
        panel.setElevation(dp(16));
        panel.setClickable(true);
        panel.setOnClickListener(view -> { });

        LinearLayout header = new LinearLayout(this);
        header.setOrientation(LinearLayout.HORIZONTAL);
        header.setGravity(Gravity.CENTER_VERTICAL);
        TextView title = new TextView(this);
        title.setText("📷 SALVAR IMAGEM");
        title.setTextColor(Color.WHITE);
        title.setTextSize(TypedValue.COMPLEX_UNIT_SP, 17);
        title.setTypeface(Typeface.DEFAULT_BOLD);
        title.setPadding(0, 0, 0, dp(10));
        header.addView(title, new LinearLayout.LayoutParams(0, dp(42), 1f));
        Button close = createMediaButton("×", "Fechar menu de salvar imagem");
        close.setTextSize(TypedValue.COMPLEX_UNIT_SP, 21);
        header.addView(close, new LinearLayout.LayoutParams(dp(40), dp(40)));
        close.setOnClickListener(view -> dismissArtworkDownloadMenu());
        panel.addView(header);

        Button original = createMediaButton("📷  IMAGEM ORIGINAL", "Salvar a imagem original");
        original.setTextSize(TypedValue.COMPLEX_UNIT_SP, 13);
        panel.addView(original, new LinearLayout.LayoutParams(
                LinearLayout.LayoutParams.MATCH_PARENT, dp(48)));
        original.setOnClickListener(view -> {
            dismissArtworkDownloadMenu();
            requestMediaAction(ACTION_SAVE_ARTWORK);
        });

        Button reversed = createMediaButton("🪞  IMAGEM INVERTIDA", "Salvar a imagem com as cores invertidas");
        reversed.setTextSize(TypedValue.COMPLEX_UNIT_SP, 13);
        LinearLayout.LayoutParams reversedParams = new LinearLayout.LayoutParams(
                LinearLayout.LayoutParams.MATCH_PARENT, dp(48));
        reversedParams.topMargin = dp(8);
        panel.addView(reversed, reversedParams);
        reversed.setOnClickListener(view -> {
            dismissArtworkDownloadMenu();
            requestMediaAction(ACTION_SAVE_ARTWORK_REVERSED);
        });

        Button framed = createMediaButton(
                "🟥  IMAGEM ATUAL + MOLDURA VERMELHA",
                "Salvar a imagem selecionada com a moldura vermelha de alinhamento"
        );
        framed.setTextSize(TypedValue.COMPLEX_UNIT_SP, 12);
        LinearLayout.LayoutParams framedParams = new LinearLayout.LayoutParams(
                LinearLayout.LayoutParams.MATCH_PARENT, dp(48));
        framedParams.topMargin = dp(8);
        panel.addView(framed, framedParams);
        framed.setOnClickListener(view -> {
            dismissArtworkDownloadMenu();
            requestMediaAction(ACTION_SAVE_ARTWORK_WITH_FRAME);
        });

        int width = Math.min(dp(420),
                Math.max(dp(260), getResources().getDisplayMetrics().widthPixels - dp(32)));
        overlay.addView(panel, new FrameLayout.LayoutParams(
                width, FrameLayout.LayoutParams.WRAP_CONTENT, Gravity.CENTER));
        artworkDownloadMenuOverlay = overlay;
        rootLayout.addView(overlay, new FrameLayout.LayoutParams(
                FrameLayout.LayoutParams.MATCH_PARENT, FrameLayout.LayoutParams.MATCH_PARENT));
        requestTelevisionFocus(original);
    }

    private void dismissArtworkDownloadMenu() {
        if (artworkDownloadMenuOverlay == null) return;
        if (rootLayout != null && artworkDownloadMenuOverlay.getParent() == rootLayout) {
            rootLayout.removeView(artworkDownloadMenuOverlay);
        }
        artworkDownloadMenuOverlay = null;
        requestTelevisionFocus(photoButton);
    }

    private void updateSettingsArtworkToggleButton() {
        if (settingsArtworkToggleButton == null) return;
        settingsArtworkToggleButton.setText(
                "🪞 Imagem junto com ⏪: " + (invertArtworkWithAudio ? "LIGADO" : "DESLIGADO")
        );
        settingsArtworkToggleButton.setContentDescription(
                "Alternar inversão da imagem junto com o áudio"
        );
    }

    private void updateAlignmentFrameColor() {
        if (artworkFrame == null) return;
        GradientDrawable frame = new GradientDrawable();
        frame.setShape(GradientDrawable.RECTANGLE);
        frame.setColor(Color.TRANSPARENT);
        frame.setStroke(dp(4), alignmentFrameColor);
        artworkFrame.setBackground(frame);
        artworkFrame.invalidate();
    }

    private void setAlignmentFrameColor(int color) {
        alignmentFrameColor = color;
        getSharedPreferences(PREFERENCES_NAME, Context.MODE_PRIVATE)
                .edit().putInt(PREFERENCE_ALIGNMENT_FRAME_COLOR, color).apply();
        updateAlignmentFrameColor();
        updateSettingsAlignmentFrameToggleButton();
    }

    private String getAlignmentFrameColorName() {
        if (alignmentFrameColor == Color.rgb(255, 139, 0)) return "Laranja";
        if (alignmentFrameColor == Color.rgb(255, 220, 0)) return "Amarelo";
        if (alignmentFrameColor == Color.rgb(38, 190, 75)) return "Verde";
        if (alignmentFrameColor == Color.rgb(25, 116, 255)) return "Azul";
        if (alignmentFrameColor == Color.rgb(76, 55, 190)) return "Índigo";
        if (alignmentFrameColor == Color.rgb(151, 52, 210)) return "Violeta";
        if (alignmentFrameColor == Color.rgb(0, 200, 210)) return "Ciano";
        if (alignmentFrameColor == Color.rgb(255, 90, 170)) return "Rosa";
        if (alignmentFrameColor == Color.WHITE) return "Branco";
        return "Vermelho";
    }

    private void updateAlignmentFrameVisibility() {
        if (artworkFrame == null) return;
        artworkFrame.setVisibility(showRedAlignmentFrame ? View.VISIBLE : View.GONE);
    }

    private void updateSettingsAlignmentFrameToggleButton() {
        if (settingsAlignmentFrameToggleButton == null) return;
        settingsAlignmentFrameToggleButton.setText(
                "🟥 Moldura " + getAlignmentFrameColorName() + ": "
                        + (showRedAlignmentFrame ? "LIGADA" : "DESLIGADA")
        );
        settingsAlignmentFrameToggleButton.setContentDescription(
                "Alternar moldura vermelha de alinhamento"
        );
    }

    private void updateSettingsRepeatAudioToggleButton() {
        if (settingsRepeatAudioToggleButton == null) return;
        settingsRepeatAudioToggleButton.setText(
                "🔁 Repetição da música: " + (repeatAudioEnabled ? "LIGADA" : "DESLIGADA")
        );
        settingsRepeatAudioToggleButton.setContentDescription(
                "Alternar repetição automática da música"
        );
    }

    private void showSettingsMenu() {
        if (isClosing || rootLayout == null || settingsOverlay != null) return;
        FrameLayout overlay = new FrameLayout(this);
        overlay.setBackgroundColor(Color.argb(205, 0, 0, 0));
        overlay.setClickable(true);
        overlay.setFocusable(true);
        overlay.setOnClickListener(view -> { });

        LinearLayout panel = new LinearLayout(this);
        panel.setOrientation(LinearLayout.VERTICAL);
        panel.setPadding(dp(16), dp(12), dp(16), dp(12));
        GradientDrawable background = new GradientDrawable(
                GradientDrawable.Orientation.TOP_BOTTOM,
                new int[]{Color.rgb(35, 49, 39), Color.rgb(12, 19, 14)}
        );
        background.setCornerRadius(dp(14));
        background.setStroke(Math.max(1, dp(1)), Color.argb(170, 220, 235, 222));
        panel.setBackground(background);
        panel.setElevation(dp(16));
        panel.setClickable(true);
        panel.setOnClickListener(view -> { });

        LinearLayout header = new LinearLayout(this);
        header.setOrientation(LinearLayout.HORIZONTAL);
        header.setGravity(Gravity.CENTER_VERTICAL);
        TextView title = new TextView(this);
        title.setText("⚙️ CONFIGURAÇÕES");
        title.setTextColor(Color.WHITE);
        title.setTextSize(TypedValue.COMPLEX_UNIT_SP, 17);
        title.setTypeface(Typeface.DEFAULT_BOLD);
        header.addView(title, new LinearLayout.LayoutParams(0, dp(42), 1f));
        Button close = createMediaButton("×", "Fechar configurações");
        close.setTextSize(TypedValue.COMPLEX_UNIT_SP, 21);
        header.addView(close, new LinearLayout.LayoutParams(dp(40), dp(40)));
        close.setOnClickListener(view -> dismissSettingsMenu());
        panel.addView(header);

        ScrollView scroll = new ScrollView(this);
        scroll.setFillViewport(false);
        scroll.setVerticalScrollBarEnabled(true);
        scroll.setHorizontalScrollBarEnabled(false);
        scroll.setScrollbarFadingEnabled(false);
        scroll.setScrollBarStyle(View.SCROLLBARS_INSIDE_INSET);
        LinearLayout settingsContent = new LinearLayout(this);
        settingsContent.setOrientation(LinearLayout.VERTICAL);
        settingsContent.setPadding(0, dp(3), dp(4), dp(8));
        scroll.addView(settingsContent, new ScrollView.LayoutParams(
                ScrollView.LayoutParams.MATCH_PARENT, ScrollView.LayoutParams.WRAP_CONTENT));
        panel.addView(scroll, new LinearLayout.LayoutParams(
                LinearLayout.LayoutParams.MATCH_PARENT, 0, 1f));

        TextView description = new TextView(this);
        description.setText("Personalize a tela principal: repetição automática, inversão da imagem junto com o áudio e moldura de alinhamento. Deslize para cima ou para baixo para acessar todas as opções.");
        description.setTextColor(Color.rgb(220, 229, 221));
        description.setTextSize(TypedValue.COMPLEX_UNIT_SP, 13);
        description.setLineSpacing(dp(3), 1f);
        LinearLayout.LayoutParams descriptionParams = new LinearLayout.LayoutParams(
                LinearLayout.LayoutParams.MATCH_PARENT, LinearLayout.LayoutParams.WRAP_CONTENT);
        descriptionParams.topMargin = dp(6);
        descriptionParams.bottomMargin = dp(12);
        settingsContent.addView(description, descriptionParams);

        settingsRepeatAudioToggleButton = createMediaButton(
                "", "Alternar repetição automática da música");
        settingsRepeatAudioToggleButton.setTextSize(TypedValue.COMPLEX_UNIT_SP, 12);
        settingsContent.addView(settingsRepeatAudioToggleButton, new LinearLayout.LayoutParams(
                LinearLayout.LayoutParams.MATCH_PARENT, dp(48)));
        updateSettingsRepeatAudioToggleButton();
        settingsRepeatAudioToggleButton.setOnClickListener(view ->
                setRepeatAudioEnabled(!repeatAudioEnabled));

        settingsArtworkToggleButton = createMediaButton(
                "", "Alternar inversão da imagem junto com o áudio");
        settingsArtworkToggleButton.setTextSize(TypedValue.COMPLEX_UNIT_SP, 12);
        LinearLayout.LayoutParams artworkParams = new LinearLayout.LayoutParams(
                LinearLayout.LayoutParams.MATCH_PARENT, dp(48));
        artworkParams.topMargin = dp(8);
        settingsContent.addView(settingsArtworkToggleButton, artworkParams);
        updateSettingsArtworkToggleButton();
        settingsArtworkToggleButton.setOnClickListener(view -> {
            invertArtworkWithAudio = !invertArtworkWithAudio;
            getSharedPreferences(PREFERENCES_NAME, Context.MODE_PRIVATE)
                    .edit()
                    .putBoolean(PREFERENCE_INVERT_ARTWORK_WITH_AUDIO, invertArtworkWithAudio)
                    .apply();
            updateArtworkAppearance();
            updateSettingsArtworkToggleButton();
        });

        settingsAlignmentFrameToggleButton = createMediaButton(
                "", "Alternar moldura de alinhamento");
        settingsAlignmentFrameToggleButton.setTextSize(TypedValue.COMPLEX_UNIT_SP, 12);
        LinearLayout.LayoutParams alignmentFrameParams = new LinearLayout.LayoutParams(
                LinearLayout.LayoutParams.MATCH_PARENT, dp(48));
        alignmentFrameParams.topMargin = dp(8);
        settingsContent.addView(settingsAlignmentFrameToggleButton, alignmentFrameParams);
        updateSettingsAlignmentFrameToggleButton();
        settingsAlignmentFrameToggleButton.setOnClickListener(view -> {
            showRedAlignmentFrame = !showRedAlignmentFrame;
            getSharedPreferences(PREFERENCES_NAME, Context.MODE_PRIVATE)
                    .edit()
                    .putBoolean(PREFERENCE_SHOW_ALIGNMENT_FRAME, showRedAlignmentFrame)
                    .apply();
            updateAlignmentFrameVisibility();
            updateSettingsAlignmentFrameToggleButton();
        });

        TextView speedInfo = new TextView(this);
        speedInfo.setText("⏱️ Para trocar a velocidade, use o botão de relógio na tela principal.");
        speedInfo.setTextColor(Color.rgb(190, 204, 193));
        speedInfo.setTextSize(TypedValue.COMPLEX_UNIT_SP, 12);
        speedInfo.setPadding(0, dp(12), 0, dp(12));
        settingsContent.addView(speedInfo);

        int screenWidth = rootLayout.getWidth() > 0
                ? rootLayout.getWidth() : getResources().getDisplayMetrics().widthPixels;
        int screenHeight = rootLayout.getHeight() > 0
                ? rootLayout.getHeight() : getResources().getDisplayMetrics().heightPixels;
        int width = Math.min(dp(430), Math.max(dp(270), screenWidth - dp(32)));
        int height = Math.min(dp(590), Math.max(dp(235), screenHeight - dp(28)));
        overlay.addView(panel, new FrameLayout.LayoutParams(width, height, Gravity.CENTER));
        settingsOverlay = overlay;
        rootLayout.addView(overlay, new FrameLayout.LayoutParams(
                FrameLayout.LayoutParams.MATCH_PARENT, FrameLayout.LayoutParams.MATCH_PARENT));
        requestTelevisionFocus(settingsRepeatAudioToggleButton);
    }

    private void dismissSettingsMenu() {
        if (settingsOverlay != null) {
            if (rootLayout != null && settingsOverlay.getParent() == rootLayout) {
                rootLayout.removeView(settingsOverlay);
            }
            settingsOverlay = null;
        }
        settingsArtworkToggleButton = null;
        settingsAlignmentFrameToggleButton = null;
        settingsRepeatAudioToggleButton = null;
        requestTelevisionFocus(settingsButton);
    }

    private void requestMediaAction(int action) {
        if (isClosing) return;

        if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.M
                && Build.VERSION.SDK_INT <= Build.VERSION_CODES.P
                && checkSelfPermission(Manifest.permission.WRITE_EXTERNAL_STORAGE)
                != PackageManager.PERMISSION_GRANTED) {
            pendingMediaAction = action;
            showLegacyStoragePermissionExplanation(action);
            return;
        }
        performMediaAction(action);
    }

    /**
     * Android 6–9 require a runtime storage permission for files in public folders.
     * Explain the exact destination inside Bittergiggle before showing Android's
     * permission prompt. No storage permission is requested during app startup.
     */
    private void showLegacyStoragePermissionExplanation(int action) {
        if (rootLayout == null || storagePermissionExplanationOverlay != null || isClosing) return;

        String destination;
        if (action == ACTION_DOWNLOAD_WEB_FILE) {
            destination = "Downloads/BG Download";
        } else if (action == ACTION_SAVE_ARTWORK || action == ACTION_SAVE_ARTWORK_REVERSED
                || action == ACTION_SAVE_ARTWORK_WITH_FRAME
                || action == ACTION_SMART_DOWNLOAD_IMAGE) {
            destination = "Pictures/Bittergiggle";
        } else {
            destination = "Downloads/Bittergiggle";
        }

        FrameLayout overlay = new FrameLayout(this);
        overlay.setBackgroundColor(Color.argb(220, 0, 0, 0));
        overlay.setClickable(true);
        overlay.setFocusable(true);
        overlay.setOnClickListener(view -> cancelLegacyStoragePermissionRequest());

        LinearLayout panel = new LinearLayout(this);
        panel.setOrientation(LinearLayout.VERTICAL);
        panel.setPadding(dp(16), dp(14), dp(16), dp(14));
        GradientDrawable panelBackground = new GradientDrawable(
                GradientDrawable.Orientation.TOP_BOTTOM,
                new int[]{Color.rgb(35, 49, 39), Color.rgb(12, 19, 14)});
        panelBackground.setCornerRadius(dp(13));
        panelBackground.setStroke(Math.max(1, dp(1)), Color.argb(170, 220, 235, 222));
        panel.setBackground(panelBackground);
        panel.setElevation(dp(16));
        panel.setClickable(true);
        panel.setOnClickListener(view -> { /* keep taps inside the explanation */ });

        LinearLayout header = new LinearLayout(this);
        header.setOrientation(LinearLayout.HORIZONTAL);
        header.setGravity(Gravity.CENTER_VERTICAL);
        TextView title = new TextView(this);
        title.setText("📁 Permissão para salvar arquivos");
        title.setTextColor(Color.WHITE);
        title.setTextSize(TypedValue.COMPLEX_UNIT_SP, 17);
        title.setTypeface(Typeface.DEFAULT_BOLD);
        header.addView(title, new LinearLayout.LayoutParams(0, dp(42), 1f));
        Button close = createMediaButton("×", "Cancelar e fechar a explicação de armazenamento");
        close.setTextSize(TypedValue.COMPLEX_UNIT_SP, 21);
        header.addView(close, new LinearLayout.LayoutParams(dp(40), dp(40)));
        close.setOnClickListener(view -> cancelLegacyStoragePermissionRequest());
        panel.addView(header);

        TextView message = new TextView(this);
        message.setText("Para salvar o arquivo solicitado em " + destination
                + ", esta versão antiga do Android exige uma permissão de armazenamento. "
                + "O Bittergiggle usará essa permissão para gravar o arquivo que você escolheu. "
                + "Você pode continuar ou cancelar. Nenhum arquivo será salvo sem sua autorização.");
        message.setTextColor(Color.rgb(220, 229, 221));
        message.setTextSize(TypedValue.COMPLEX_UNIT_SP, 13);
        message.setLineSpacing(dp(3), 1.0f);
        LinearLayout.LayoutParams messageParams = new LinearLayout.LayoutParams(
                LinearLayout.LayoutParams.MATCH_PARENT, LinearLayout.LayoutParams.WRAP_CONTENT);
        messageParams.topMargin = dp(10);
        panel.addView(message, messageParams);

        LinearLayout actions = new LinearLayout(this);
        actions.setOrientation(LinearLayout.HORIZONTAL);
        actions.setGravity(Gravity.END | Gravity.CENTER_VERTICAL);
        LinearLayout.LayoutParams actionsParams = new LinearLayout.LayoutParams(
                LinearLayout.LayoutParams.MATCH_PARENT, dp(46));
        actionsParams.topMargin = dp(14);
        panel.addView(actions, actionsParams);

        Button continueButton = createMediaButton("CONTINUAR", "Continuar para a permissão do Android");
        continueButton.setTextSize(TypedValue.COMPLEX_UNIT_SP, 12);
        LinearLayout.LayoutParams continueParams = new LinearLayout.LayoutParams(
                LinearLayout.LayoutParams.MATCH_PARENT, dp(42));
        actions.addView(continueButton, continueParams);
        continueButton.setOnClickListener(view -> {
            dismissLegacyStoragePermissionExplanation();
            requestPermissions(
                    new String[]{Manifest.permission.WRITE_EXTERNAL_STORAGE},
                    REQUEST_WRITE_STORAGE
            );
        });

        int width = Math.min(dp(430), Math.max(dp(270), rootLayout.getWidth() - dp(30)));
        overlay.addView(panel, new FrameLayout.LayoutParams(
                width, FrameLayout.LayoutParams.WRAP_CONTENT, Gravity.CENTER));
        storagePermissionExplanationOverlay = overlay;
        rootLayout.addView(overlay, new FrameLayout.LayoutParams(
                FrameLayout.LayoutParams.MATCH_PARENT, FrameLayout.LayoutParams.MATCH_PARENT));
    }

    private void dismissLegacyStoragePermissionExplanation() {
        if (storagePermissionExplanationOverlay != null) {
            if (rootLayout != null
                    && storagePermissionExplanationOverlay.getParent() == rootLayout) {
                rootLayout.removeView(storagePermissionExplanationOverlay);
            }
            storagePermissionExplanationOverlay = null;
        }
    }

    private void cancelLegacyStoragePermissionRequest() {
        dismissLegacyStoragePermissionExplanation();
        pendingMediaAction = 0;
        pendingDownloadUrl = null;
        pendingDownloadUserAgent = null;
        pendingDownloadDisposition = null;
        pendingDownloadMimeType = null;
        pendingDownloadFilename = null;
    }

    private void performMediaAction(int action) {
        if (action == ACTION_SAVE_ARTWORK) {
            saveStaticArtwork(false);
        } else if (action == ACTION_SAVE_ARTWORK_REVERSED) {
            saveStaticArtwork(true);
        } else if (action == ACTION_SAVE_ARTWORK_WITH_FRAME) {
            saveStaticArtworkWithAlignmentFrame();
        } else if (action == ACTION_SMART_DOWNLOAD_IMAGE) {
            saveSmartCurrentArtwork();
        } else if (action == ACTION_SMART_DOWNLOAD_AUDIO) {
            startSmartAudioDownload();
        } else if (action == ACTION_SMART_DOWNLOAD_VIDEO) {
            startSmartVideoDownload();
        } else if (action == ACTION_DOWNLOAD_AUDIO_ORIGINAL) {
            downloadBackgroundMusic(false);
        } else if (action == ACTION_DOWNLOAD_AUDIO_REVERSED) {
            downloadBackgroundMusic(true);
        } else if (action == ACTION_DOWNLOAD_AUDIO_WITH_EFFECT) {
            startTraditionalEffectAudioDownload();
        } else if (action == ACTION_DOWNLOAD_VIDEO_WITH_EFFECT) {
            startTraditionalEffectVideoDownload();
        } else if (action == ACTION_DOWNLOAD_VIDEO_ORIGINAL
                || action == ACTION_DOWNLOAD_VIDEO_REVERSED
                || action == ACTION_DOWNLOAD_VIDEO_ORIGINAL_ART_REVERSED_AUDIO
                || action == ACTION_DOWNLOAD_VIDEO_INVERTED_ART_ORIGINAL_AUDIO) {
            downloadBackgroundVideo(action);
        }
    }

    private String createMediaTimestamp() {
        return new SimpleDateFormat("yyyyMMdd-HHmmss-SSS", Locale.US).format(new Date());
    }

    private void saveStaticArtwork(boolean inverted) {
        saveStaticArtwork(inverted, false, false);
    }

    private void saveStaticArtworkWithAlignmentFrame() {
        // Export the artwork currently selected on the home screen, including its
        // current left/right orientation, and draw the same red alignment border.
        boolean inverted = reverseAudioEnabled && invertArtworkWithAudio;
        saveStaticArtwork(inverted, true, true);
    }

    private void saveSmartCurrentArtwork() {
        // Match the selected home artwork, its current mirror state and the frame setting.
        boolean inverted = reverseAudioEnabled && invertArtworkWithAudio;
        saveStaticArtwork(inverted, showRedAlignmentFrame, true, true);
    }

    private void saveStaticArtwork(
            boolean inverted, boolean withAlignmentFrame, boolean currentArtwork
    ) {
        saveStaticArtwork(inverted, withAlignmentFrame, currentArtwork, false);
    }

    private void saveStaticArtwork(
            boolean inverted, boolean withAlignmentFrame, boolean currentArtwork,
            boolean intelligentDownload
    ) {
        // Export only the artwork, never the screen or its controls.
        int artworkResource = currentArtwork
                ? getArtworkResource(artworkVariant)
                : R.drawable.bittergiggle_background;
        Bitmap sourceBitmap = BitmapFactory.decodeResource(getResources(), artworkResource);
        if (sourceBitmap == null) {
            android.util.Log.e("Bittergiggle", "Não foi possível carregar a arte para exportação.");
            return;
        }

        Bitmap exportBitmap = null;
        Uri insertedUri = null;
        String imageLabel;
        if (intelligentDownload) {
            imageLabel = "Inteligente-" + (inverted ? "Espelhada" : "Normal")
                    + (withAlignmentFrame ? "-Moldura-" + getAlignmentFrameColorName() : "");
        } else {
            imageLabel = withAlignmentFrame
                    ? "Com-Moldura-" + getAlignmentFrameColorName() + (inverted ? "-Invertida" : "")
                    : (inverted ? "Invertida" : "Original");
        }
        String filename = "Bittergiggle-Imagem-" + imageLabel + "-"
                + createMediaTimestamp() + ".png";
        try {
            Bitmap imageBitmap = inverted ? createMirroredArtwork(sourceBitmap) : sourceBitmap;
            exportBitmap = imageBitmap;

            if (withAlignmentFrame) {
                Bitmap framedBitmap = imageBitmap.copy(Bitmap.Config.ARGB_8888, true);
                if (framedBitmap == null) {
                    throw new IOException("Não foi possível preparar a imagem com moldura.");
                }
                if (imageBitmap != sourceBitmap && !imageBitmap.isRecycled()) {
                    imageBitmap.recycle();
                }
                exportBitmap = framedBitmap;

                Paint alignmentPaint = new Paint(Paint.ANTI_ALIAS_FLAG);
                alignmentPaint.setColor(alignmentFrameColor);
                alignmentPaint.setStyle(Paint.Style.STROKE);
                alignmentPaint.setStrokeWidth(Math.max(4f, framedBitmap.getWidth() * 0.005f));
                float halfStroke = alignmentPaint.getStrokeWidth() / 2f;
                Canvas artworkCanvas = new Canvas(framedBitmap);
                artworkCanvas.drawRect(
                        halfStroke,
                        halfStroke,
                        framedBitmap.getWidth() - halfStroke,
                        framedBitmap.getHeight() - halfStroke,
                        alignmentPaint
                );
            }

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
                if (insertedUri == null) {
                    throw new IOException("Não foi possível criar o arquivo da imagem.");
                }

                try (OutputStream output = getContentResolver().openOutputStream(insertedUri)) {
                    if (output == null || !exportBitmap.compress(Bitmap.CompressFormat.PNG, 100, output)) {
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
                    if (!exportBitmap.compress(Bitmap.CompressFormat.PNG, 100, output)) {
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
        } catch (Exception exception) {
            if (insertedUri != null) getContentResolver().delete(insertedUri, null, null);
            android.util.Log.e("Bittergiggle", "Falha ao salvar a imagem estática.", exception);
        } finally {
            if (exportBitmap != null && exportBitmap != sourceBitmap
                    && !exportBitmap.isRecycled()) {
                exportBitmap.recycle();
            }
            if (!sourceBitmap.isRecycled()) sourceBitmap.recycle();
        }
    }

        private void showAudioDownloadMenu() {
        if (isClosing || rootLayout == null || audioDownloadMenuOverlay != null) return;

        FrameLayout overlay = new FrameLayout(this);
        overlay.setBackgroundColor(Color.argb(205, 0, 0, 0));
        overlay.setClickable(true);
        overlay.setFocusable(true);
        overlay.setOnClickListener(view -> { });

        LinearLayout panel = new LinearLayout(this);
        panel.setOrientation(LinearLayout.VERTICAL);
        panel.setPadding(dp(14), dp(12), dp(14), dp(12));
        GradientDrawable panelBackground = new GradientDrawable(
                GradientDrawable.Orientation.TOP_BOTTOM,
                new int[]{Color.rgb(35, 49, 39), Color.rgb(12, 19, 14)}
        );
        panelBackground.setCornerRadius(dp(14));
        panelBackground.setStroke(Math.max(1, dp(1)), Color.argb(170, 220, 235, 222));
        panel.setBackground(panelBackground);
        panel.setElevation(dp(16));
        panel.setClickable(true);
        panel.setOnClickListener(view -> { });

        LinearLayout header = new LinearLayout(this);
        header.setOrientation(LinearLayout.HORIZONTAL);
        header.setGravity(Gravity.CENTER_VERTICAL);
        TextView title = new TextView(this);
        title.setText("BAIXAR ÁUDIO E VÍDEO");
        title.setTextColor(Color.WHITE);
        title.setTextSize(TypedValue.COMPLEX_UNIT_SP, 16);
        title.setTypeface(Typeface.DEFAULT_BOLD);
        title.setIncludeFontPadding(false);
        header.addView(title, new LinearLayout.LayoutParams(0, dp(40), 1f));
        Button close = createMediaButton("×", "Fechar menu de downloads");
        close.setTextSize(TypedValue.COMPLEX_UNIT_SP, 21);
        header.addView(close, new LinearLayout.LayoutParams(dp(40), dp(40)));
        close.setOnClickListener(view -> dismissAudioDownloadMenu());
        panel.addView(header);

        TextView description = new TextView(this);
        description.setText("O Download inteligente monta os arquivos com as configurações atuais da tela. Os downloads tradicionais continuam disponíveis logo abaixo.");
        description.setTextColor(Color.rgb(210, 222, 213));
        description.setTextSize(TypedValue.COMPLEX_UNIT_SP, 12);
        description.setPadding(0, dp(2), 0, dp(8));
        panel.addView(description);

        ScrollView scroll = new ScrollView(this);
        scroll.setFillViewport(false);
        scroll.setVerticalScrollBarEnabled(false);
        LinearLayout options = new LinearLayout(this);
        options.setOrientation(LinearLayout.VERTICAL);
        addDownloadSectionTitle(options, "🧠 DOWNLOAD INTELIGENTE · CONFIGURAÇÃO ATUAL");
        addDownloadChoice(options, "🖼️ IMAGEM INTELIGENTE",
                "PNG da arte escolhida, espelhamento atual e moldura conforme Configurações",
                ACTION_SMART_DOWNLOAD_IMAGE);
        addDownloadChoice(options, "🎵 ÁUDIO INTELIGENTE",
                "M4A com o áudio original/invertido e a velocidade atualmente selecionada",
                ACTION_SMART_DOWNLOAD_AUDIO);
        addDownloadChoice(options, "🎬 VÍDEO INTELIGENTE",
                "MP4 com a arte atual, espelhamento, moldura, direção do áudio e velocidade",
                ACTION_SMART_DOWNLOAD_VIDEO);
        addDownloadSectionTitle(options, "DOWNLOAD TRADICIONAL · ARQUIVOS PRÉ-GERADOS");
        addDownloadChoice(options, "🎵 ÁUDIO ORIGINAL", "Baixar áudio original", ACTION_DOWNLOAD_AUDIO_ORIGINAL);
        addDownloadChoice(options, "⏪ ÁUDIO INVERTIDO", "Baixar áudio invertido", ACTION_DOWNLOAD_AUDIO_REVERSED);
        addDownloadChoice(options, "🎭 ÁUDIO COM EFEITO ATUAL",
                "Gerar um M4A com o efeito selecionado no menu 🎭", ACTION_DOWNLOAD_AUDIO_WITH_EFFECT);
        addDownloadChoice(options, "🎬 VÍDEO COM EFEITO ATUAL",
                "Gerar um MP4 com a arte e o efeito selecionados", ACTION_DOWNLOAD_VIDEO_WITH_EFFECT);
        addDownloadChoice(options, "🎬 VÍDEO · IMAGEM NORMAL + ÁUDIO ORIGINAL", "Baixar vídeo com imagem normal e áudio original", ACTION_DOWNLOAD_VIDEO_ORIGINAL);
        addDownloadChoice(options, "🎬 VÍDEO · IMAGEM INVERTIDA + ÁUDIO INVERTIDO", "Baixar vídeo com imagem espelhada e áudio invertido", ACTION_DOWNLOAD_VIDEO_REVERSED);
        addDownloadChoice(options, "🎬 VÍDEO · IMAGEM NORMAL + ÁUDIO INVERTIDO", "Baixar vídeo com imagem normal e áudio invertido", ACTION_DOWNLOAD_VIDEO_ORIGINAL_ART_REVERSED_AUDIO);
        addDownloadChoice(options, "🎬 VÍDEO · IMAGEM INVERTIDA + ÁUDIO ORIGINAL", "Baixar vídeo com imagem espelhada e áudio original", ACTION_DOWNLOAD_VIDEO_INVERTED_ART_ORIGINAL_AUDIO);
        addDownloadChoice(options, "🎛️ PERSONALIZAR VÍDEO", "Escolher separadamente a imagem e o áudio", ACTION_OPEN_VIDEO_CUSTOMIZATION);
        scroll.addView(options);
        panel.addView(scroll, new LinearLayout.LayoutParams(
                LinearLayout.LayoutParams.MATCH_PARENT, 0, 1f));

        int menuWidth = Math.min(dp(460),
                Math.max(dp(270), getResources().getDisplayMetrics().widthPixels - dp(28)));
        int menuHeight = Math.min(dp(500),
                Math.max(dp(260), getResources().getDisplayMetrics().heightPixels - dp(34)));
        FrameLayout.LayoutParams panelParams = new FrameLayout.LayoutParams(
                menuWidth, menuHeight, Gravity.CENTER);
        panelParams.setMargins(dp(12), dp(12), dp(12), dp(12));
        overlay.addView(panel, panelParams);
        audioDownloadMenuOverlay = overlay;
        rootLayout.addView(overlay, new FrameLayout.LayoutParams(
                FrameLayout.LayoutParams.MATCH_PARENT, FrameLayout.LayoutParams.MATCH_PARENT));
        requestTelevisionFocus(findFirstFocusable(options));
    }

    private void addDownloadSectionTitle(LinearLayout container, String titleText) {
        TextView heading = new TextView(this);
        heading.setText(titleText);
        heading.setTextColor(Color.rgb(165, 220, 174));
        heading.setTextSize(TypedValue.COMPLEX_UNIT_SP, 11);
        heading.setTypeface(Typeface.DEFAULT_BOLD);
        heading.setPadding(dp(2), dp(9), dp(2), dp(3));
        container.addView(heading, new LinearLayout.LayoutParams(
                LinearLayout.LayoutParams.MATCH_PARENT, LinearLayout.LayoutParams.WRAP_CONTENT));
    }

    private void addDownloadChoice(
            LinearLayout container, String label, String description, int action
    ) {
        Button choice = createMediaButton(label, description);
        choice.setTextSize(TypedValue.COMPLEX_UNIT_SP, 11);
        choice.setMaxLines(2);
        LinearLayout.LayoutParams params = new LinearLayout.LayoutParams(
                LinearLayout.LayoutParams.MATCH_PARENT, dp(48));
        params.topMargin = dp(4);
        container.addView(choice, params);
        choice.setOnClickListener(view -> {
            dismissAudioDownloadMenu();
            if (action == ACTION_OPEN_VIDEO_CUSTOMIZATION) {
                showVideoCustomizationMenu();
            } else {
                requestMediaAction(action);
            }
        });
    }

    private void showVideoCustomizationMenu() {
        if (isClosing || rootLayout == null || videoCustomizationOverlay != null) return;

        customVideoArtworkInverted = false;
        customVideoAudioReversed = false;

        FrameLayout overlay = new FrameLayout(this);
        overlay.setBackgroundColor(Color.argb(210, 0, 0, 0));
        overlay.setClickable(true);
        overlay.setFocusable(true);
        overlay.setOnClickListener(view -> { });

        LinearLayout panel = new LinearLayout(this);
        panel.setOrientation(LinearLayout.VERTICAL);
        panel.setPadding(dp(16), dp(14), dp(16), dp(14));
        GradientDrawable background = new GradientDrawable(
                GradientDrawable.Orientation.TOP_BOTTOM,
                new int[]{Color.rgb(35, 49, 39), Color.rgb(12, 19, 14)}
        );
        background.setCornerRadius(dp(14));
        background.setStroke(Math.max(1, dp(1)), Color.argb(170, 220, 235, 222));
        panel.setBackground(background);
        panel.setElevation(dp(16));
        panel.setClickable(true);
        panel.setOnClickListener(view -> { });

        LinearLayout header = new LinearLayout(this);
        header.setOrientation(LinearLayout.HORIZONTAL);
        header.setGravity(Gravity.CENTER_VERTICAL);
        TextView title = new TextView(this);
        title.setText("PERSONALIZAR VÍDEO");
        title.setTextColor(Color.WHITE);
        title.setTextSize(TypedValue.COMPLEX_UNIT_SP, 17);
        title.setTypeface(Typeface.DEFAULT_BOLD);
        title.setGravity(Gravity.CENTER_VERTICAL);
        header.addView(title, new LinearLayout.LayoutParams(0, dp(42), 1f));
        Button close = createMediaButton("×", "Fechar personalização de vídeo");
        close.setTextSize(TypedValue.COMPLEX_UNIT_SP, 21);
        header.addView(close, new LinearLayout.LayoutParams(dp(40), dp(40)));
        close.setOnClickListener(view -> dismissVideoCustomizationMenu());
        panel.addView(header);

        TextView explanation = new TextView(this);
        explanation.setText("Escolha cada parte separadamente. A imagem pode ficar normal ou espelhada; o áudio pode ficar original ou reproduzido de trás para frente.");
        explanation.setTextColor(Color.rgb(210, 222, 213));
        explanation.setTextSize(TypedValue.COMPLEX_UNIT_SP, 13);
        explanation.setPadding(0, dp(2), 0, dp(10));
        panel.addView(explanation);

        Button imageChoice = createMediaButton(
                "🖼️ IMAGEM: NORMAL", "Alternar entre imagem normal e espelhada horizontalmente");
        imageChoice.setTextSize(TypedValue.COMPLEX_UNIT_SP, 13);
        imageChoice.setMaxLines(2);
        panel.addView(imageChoice, new LinearLayout.LayoutParams(
                LinearLayout.LayoutParams.MATCH_PARENT, dp(54)));

        Button audioChoice = createMediaButton(
                "🎵 ÁUDIO: ORIGINAL", "Alternar entre áudio original e áudio invertido no tempo");
        audioChoice.setTextSize(TypedValue.COMPLEX_UNIT_SP, 13);
        audioChoice.setMaxLines(2);
        LinearLayout.LayoutParams audioParams = new LinearLayout.LayoutParams(
                LinearLayout.LayoutParams.MATCH_PARENT, dp(54));
        audioParams.topMargin = dp(8);
        panel.addView(audioChoice, audioParams);

        Runnable refreshChoices = () -> {
            imageChoice.setText(customVideoArtworkInverted
                    ? "🖼️ IMAGEM: ESPELHADA" : "🖼️ IMAGEM: NORMAL");
            imageChoice.setContentDescription(customVideoArtworkInverted
                    ? "Imagem espelhada horizontalmente; toque para usar imagem normal"
                    : "Imagem normal; toque para espelhar horizontalmente");
            audioChoice.setText(customVideoAudioReversed
                    ? "🎵 ÁUDIO: INVERTIDO" : "🎵 ÁUDIO: ORIGINAL");
            audioChoice.setContentDescription(customVideoAudioReversed
                    ? "Áudio reproduzido de trás para frente; toque para usar áudio original"
                    : "Áudio original; toque para reproduzir de trás para frente");
        };
        imageChoice.setOnClickListener(view -> {
            customVideoArtworkInverted = !customVideoArtworkInverted;
            refreshChoices.run();
        });
        audioChoice.setOnClickListener(view -> {
            customVideoAudioReversed = !customVideoAudioReversed;
            refreshChoices.run();
        });
        refreshChoices.run();

        Button save = createMediaButton("⬇️ SALVAR VÍDEO", "Gerar o download com as opções selecionadas");
        save.setTextSize(TypedValue.COMPLEX_UNIT_SP, 13);
        LinearLayout.LayoutParams saveParams = new LinearLayout.LayoutParams(
                LinearLayout.LayoutParams.MATCH_PARENT, dp(48));
        saveParams.topMargin = dp(12);
        panel.addView(save, saveParams);
        save.setOnClickListener(view -> {
            int action;
            if (customVideoArtworkInverted && customVideoAudioReversed) {
                action = ACTION_DOWNLOAD_VIDEO_REVERSED;
            } else if (customVideoArtworkInverted) {
                action = ACTION_DOWNLOAD_VIDEO_INVERTED_ART_ORIGINAL_AUDIO;
            } else if (customVideoAudioReversed) {
                action = ACTION_DOWNLOAD_VIDEO_ORIGINAL_ART_REVERSED_AUDIO;
            } else {
                action = ACTION_DOWNLOAD_VIDEO_ORIGINAL;
            }
            dismissVideoCustomizationMenu();
            requestMediaAction(action);
        });

        int menuWidth = Math.min(dp(460),
                Math.max(dp(270), getResources().getDisplayMetrics().widthPixels - dp(28)));
        int menuHeight = Math.min(dp(390),
                Math.max(dp(310), getResources().getDisplayMetrics().heightPixels - dp(34)));
        FrameLayout.LayoutParams panelParams = new FrameLayout.LayoutParams(
                menuWidth, menuHeight, Gravity.CENTER);
        panelParams.setMargins(dp(12), dp(12), dp(12), dp(12));
        overlay.addView(panel, panelParams);
        videoCustomizationOverlay = overlay;
        rootLayout.addView(overlay, new FrameLayout.LayoutParams(
                FrameLayout.LayoutParams.MATCH_PARENT, FrameLayout.LayoutParams.MATCH_PARENT));
        requestTelevisionFocus(imageChoice);
    }

    private void dismissVideoCustomizationMenu() {
        if (videoCustomizationOverlay == null) return;
        if (rootLayout != null && videoCustomizationOverlay.getParent() == rootLayout) {
            rootLayout.removeView(videoCustomizationOverlay);
        }
        videoCustomizationOverlay = null;
        requestTelevisionFocus(downloadButton);
    }

    private void dismissAudioDownloadMenu() {
        if (audioDownloadMenuOverlay == null) return;
        if (rootLayout != null && audioDownloadMenuOverlay.getParent() == rootLayout) {
            rootLayout.removeView(audioDownloadMenuOverlay);
        }
        audioDownloadMenuOverlay = null;
        requestTelevisionFocus(downloadButton);
    }

    private void startSmartAudioDownload() {
        startEffectAudioDownload(true);
    }

    private void startTraditionalEffectAudioDownload() {
        startEffectAudioDownload(false);
    }

    private int getSelectedAudioResource() {
        if (reverseAudioEnabled) return R.raw.bittergiggle_download_reverse;
        if ("normal".equals(selectedVoiceEffectId)) return R.raw.bittergiggle_download_original;
        return getResources().getIdentifier(
                "voice_" + selectedVoiceEffectId, "raw", getPackageName());
    }

    private void startEffectAudioDownload(boolean intelligent) {
        if (smartExportActive) return;
        boolean reversed = reverseAudioEnabled;
        BittergiggleVoiceEffects.Preset voiceEffect = reversed
                ? BittergiggleVoiceEffects.get("normal") : getSelectedVoiceEffect();
        int audioResource = getSelectedAudioResource();
        if (audioResource == 0) {
            android.util.Log.e("Bittergiggle", "O áudio selecionado não está incluído no APK.");
            return;
        }
        String effectLabel = reversed ? "Invertido"
                : ("normal".equals(selectedVoiceEffectId) ? "Normal" : voiceEffect.name.replace(' ', '-'));
        String prefix = intelligent ? "Inteligente" : "Tradicional";
        boolean useOriginalMp3 = reversed || "normal".equals(selectedVoiceEffectId);
        String audioExtension = useOriginalMp3 ? ".mp3" : ".m4a";
        String audioMimeType = useOriginalMp3 ? "audio/mpeg" : "audio/mp4";
        String filename = "Bittergiggle-" + prefix + "-Audio-" + effectLabel
                + "-" + createMediaTimestamp() + audioExtension;
        File output = new File(getCacheDir(), "Bittergiggle-" + createMediaTimestamp() + audioExtension);
        runSmartExport((intelligent ? "ÁUDIO INTELIGENTE · " : "ÁUDIO TRADICIONAL · ")
                        + effectLabel.toUpperCase(Locale.ROOT),
                "Copiando a faixa pronta selecionada, sem recalcular nem recodificar o efeito.");
        new Thread(() -> {
            try {
                SmartMediaExporter.copyRawResourceToFile(
                        getApplicationContext(), audioResource, output,
                        (stage, percent) -> updateSmartExportProgress(stage, percent)
                );
                publishSmartDownload(output, filename, audioMimeType);
                runOnUiThread(() -> finishSmartExport(true,
                        "Áudio salvo em Downloads/Bittergiggle."));
            } catch (Exception exception) {
                android.util.Log.e("Bittergiggle", "Falha ao copiar o áudio selecionado.", exception);
                runOnUiThread(() -> finishSmartExport(false,
                        "Não foi possível salvar o áudio: " + safeSmartExportError(exception)));
            } finally {
                if (output.exists()) output.delete();
            }
        }, "Bittergiggle-Effect-Audio-Export").start();
    }

    private void startSmartVideoDownload() {
        startEffectVideoDownload(true);
    }

    private void startTraditionalEffectVideoDownload() {
        startEffectVideoDownload(false);
    }

    private void startEffectVideoDownload(boolean intelligent) {
        if (smartExportActive) return;
        boolean reversed = reverseAudioEnabled;
        BittergiggleVoiceEffects.Preset voiceEffect = reversed
                ? BittergiggleVoiceEffects.get("normal") : getSelectedVoiceEffect();
        boolean mirrored = reverseAudioEnabled && invertArtworkWithAudio;
        boolean includeFrame = showRedAlignmentFrame;
        int selectedFrameColor = alignmentFrameColor;
        int selectedArtwork = getArtworkResource(artworkVariant);
        int selectedAudio = getSelectedAudioResource();
        if (selectedAudio == 0) {
            android.util.Log.e("Bittergiggle", "O áudio selecionado para o vídeo não está incluído no APK.");
            return;
        }
        float selectedSpeed = playbackSpeed;
        String imageLabel = "Arte-" + (artworkVariant + 1) + (mirrored ? "-Espelhada" : "-Normal")
                + (includeFrame ? "-Moldura" : "");
        String audioLabel = reversed ? "Invertido" : voiceEffect.name.replace(' ', '-');
        String speedLabel = String.format(Locale.US, "%.2fx", selectedSpeed).replace('.', '-');
        String prefix = intelligent ? "Inteligente" : "Tradicional";
        String filename = "Bittergiggle-" + prefix + "-Video-" + imageLabel + "-"
                + audioLabel + "-Velocidade-" + speedLabel + "-"
                + createMediaTimestamp() + ".mp4";
        File output = new File(getCacheDir(), "Bittergiggle-" + createMediaTimestamp() + ".mp4");
        runSmartExport((intelligent ? "VÍDEO INTELIGENTE" : "VÍDEO TRADICIONAL")
                        + " · " + audioLabel.toUpperCase(Locale.ROOT),
                "Renderizando a imagem atual e sincronizando o áudio com o efeito selecionado.");
        new Thread(() -> {
            try {
                SmartMediaExporter.createSmartVideo(
                        getApplicationContext(), selectedArtwork, mirrored, includeFrame,
                        selectedFrameColor, selectedAudio, selectedSpeed,
                        voiceEffect.pitchSemiTones, voiceEffect.tempo, voiceEffect.rate,
                        voiceEffect.dspMode, output,
                        (stage, percent) -> updateSmartExportProgress(stage, percent)
                );
                publishSmartDownload(output, filename, "video/mp4");
                runOnUiThread(() -> finishSmartExport(true,
                        "Vídeo salvo em Downloads/Bittergiggle."));
            } catch (Exception exception) {
                android.util.Log.e("Bittergiggle", "Falha no download de vídeo com efeito.", exception);
                runOnUiThread(() -> finishSmartExport(false,
                        "Não foi possível gerar o vídeo: " + safeSmartExportError(exception)));
            } finally {
                if (output.exists()) output.delete();
            }
        }, "Bittergiggle-Effect-Video-Export").start();
    }

    private void runSmartExport(String titleText, String initialMessage) {
        if (smartExportActive || rootLayout == null || isClosing) return;
        smartExportActive = true;
        FrameLayout overlay = new FrameLayout(this);
        overlay.setBackgroundColor(Color.argb(215, 0, 0, 0));
        overlay.setClickable(true);
        overlay.setFocusable(true);
        overlay.setOnClickListener(view -> { });

        LinearLayout panel = new LinearLayout(this);
        panel.setOrientation(LinearLayout.VERTICAL);
        panel.setPadding(dp(18), dp(16), dp(18), dp(16));
        GradientDrawable background = new GradientDrawable(
                GradientDrawable.Orientation.TOP_BOTTOM,
                new int[]{Color.rgb(35, 49, 39), Color.rgb(12, 19, 14)}
        );
        background.setCornerRadius(dp(14));
        background.setStroke(Math.max(1, dp(1)), Color.argb(175, 220, 235, 222));
        panel.setBackground(background);
        panel.setElevation(dp(16));
        panel.setClickable(true);
        panel.setOnClickListener(view -> { });

        TextView title = new TextView(this);
        title.setText("🧠 " + titleText);
        title.setTextColor(Color.WHITE);
        title.setTextSize(TypedValue.COMPLEX_UNIT_SP, 16);
        title.setTypeface(Typeface.DEFAULT_BOLD);
        panel.addView(title);

        smartExportStatus = new TextView(this);
        smartExportStatus.setText(initialMessage);
        smartExportStatus.setTextColor(Color.rgb(220, 229, 221));
        smartExportStatus.setTextSize(TypedValue.COMPLEX_UNIT_SP, 13);
        smartExportStatus.setPadding(0, dp(12), 0, dp(10));
        panel.addView(smartExportStatus);

        smartExportProgress = new ProgressBar(this, null,
                android.R.attr.progressBarStyleHorizontal);
        smartExportProgress.setIndeterminate(true);
        smartExportProgress.setMax(100);
        smartExportProgress.setProgress(0);
        panel.addView(smartExportProgress, new LinearLayout.LayoutParams(
                LinearLayout.LayoutParams.MATCH_PARENT, dp(8)));

        int width = Math.min(dp(440), Math.max(dp(270),
                getResources().getDisplayMetrics().widthPixels - dp(32)));
        overlay.addView(panel, new FrameLayout.LayoutParams(
                width, ViewGroup.LayoutParams.WRAP_CONTENT, Gravity.CENTER));
        smartExportOverlay = overlay;
        rootLayout.addView(overlay, new FrameLayout.LayoutParams(
                FrameLayout.LayoutParams.MATCH_PARENT, FrameLayout.LayoutParams.MATCH_PARENT));
    }

    private void updateSmartExportProgress(String stage, int percent) {
        runOnUiThread(() -> {
            if (smartExportOverlay == null || smartExportStatus == null) return;
            smartExportStatus.setText(stage + " · " + percent + "%");
            if (smartExportProgress != null) {
                smartExportProgress.setIndeterminate(false);
                smartExportProgress.setProgress(percent);
            }
        });
    }

    private void finishSmartExport(boolean success, String message) {
        if (smartExportOverlay == null || rootLayout == null) {
            smartExportActive = false;
            return;
        }
        smartExportActive = false;
        if (smartExportStatus != null) smartExportStatus.setText(message);
        if (smartExportProgress != null) {
            smartExportProgress.setIndeterminate(false);
            smartExportProgress.setProgress(success ? 100 : smartExportProgress.getProgress());
        }
        if (smartExportCloseButton == null) {
            smartExportCloseButton = createMediaButton("FECHAR", "Fechar o resultado do download inteligente");
            smartExportCloseButton.setTextSize(TypedValue.COMPLEX_UNIT_SP, 12);
            LinearLayout panel = (LinearLayout) smartExportOverlay.getChildAt(0);
            LinearLayout.LayoutParams closeParams = new LinearLayout.LayoutParams(
                    LinearLayout.LayoutParams.MATCH_PARENT, dp(42));
            closeParams.topMargin = dp(12);
            panel.addView(smartExportCloseButton, closeParams);
            smartExportCloseButton.setOnClickListener(view -> dismissSmartExportOverlay());
        }
    }

    private void dismissSmartExportOverlay() {
        if (smartExportOverlay != null) {
            if (rootLayout != null && smartExportOverlay.getParent() == rootLayout) {
                rootLayout.removeView(smartExportOverlay);
            }
            smartExportOverlay = null;
        }
        smartExportStatus = null;
        smartExportProgress = null;
        smartExportCloseButton = null;
        requestTelevisionFocus(downloadButton);
    }

    private String safeSmartExportError(Exception exception) {
        String message = exception.getMessage();
        if (message == null || message.trim().isEmpty()) return "verifique o espaço livre e a compatibilidade de mídia do aparelho";
        return message.length() > 180 ? message.substring(0, 180) : message;
    }

    private void publishSmartDownload(File source, String filename, String mimeType)
            throws IOException {
        if (source == null || !source.isFile() || source.length() <= 0) {
            throw new IOException("O arquivo inteligente não foi criado.");
        }
        Uri insertedUri = null;
        try {
            if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.Q) {
                ContentValues values = new ContentValues();
                values.put(MediaStore.MediaColumns.DISPLAY_NAME, filename);
                values.put(MediaStore.MediaColumns.MIME_TYPE, mimeType);
                values.put(MediaStore.MediaColumns.RELATIVE_PATH,
                        Environment.DIRECTORY_DOWNLOADS + "/Bittergiggle");
                values.put(MediaStore.MediaColumns.IS_PENDING, 1);
                insertedUri = getContentResolver().insert(
                        MediaStore.Downloads.EXTERNAL_CONTENT_URI, values);
                if (insertedUri == null) {
                    throw new IOException("Não foi possível criar o destino em Downloads/Bittergiggle.");
                }
                try (InputStream input = new java.io.FileInputStream(source);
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
                        "Bittergiggle");
                if (!directory.exists() && !directory.mkdirs()) {
                    throw new IOException("Não foi possível criar Downloads/Bittergiggle.");
                }
                File destination = new File(directory, filename);
                try (InputStream input = new java.io.FileInputStream(source);
                     OutputStream output = new FileOutputStream(destination)) {
                    copyMediaStream(input, output);
                }
                MediaScannerConnection.scanFile(this,
                        new String[]{destination.getAbsolutePath()}, new String[]{mimeType}, null);
            }
        } catch (Exception exception) {
            if (insertedUri != null) getContentResolver().delete(insertedUri, null, null);
            if (exception instanceof IOException) throw (IOException) exception;
            throw new IOException("Falha ao copiar o arquivo inteligente para Downloads.", exception);
        }
    }

    private void downloadBackgroundMusic(boolean reversed) {
        String extension = getString(R.string.bittergiggle_audio_file_extension).trim();
        if (extension.startsWith(".")) extension = extension.substring(1);
        if (extension.isEmpty()) extension = "mp3";
        String mimeType = getString(R.string.bittergiggle_audio_mime_type).trim();
        if (mimeType.isEmpty()) mimeType = "application/octet-stream";

        int audioResource = reversed
                ? R.raw.bittergiggle_download_reverse
                : R.raw.bittergiggle_download_original;
        String versionLabel = reversed ? "Invertida" : "Original";
        String filename = "Bittergiggle-Trilha-Sonora-" + versionLabel + "-"
                + createMediaTimestamp() + "." + extension;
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

                try (InputStream input = getResources().openRawResource(audioResource);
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
                try (InputStream input = getResources().openRawResource(audioResource);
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

        } catch (Exception exception) {
            if (insertedUri != null) getContentResolver().delete(insertedUri, null, null);
            android.util.Log.e("Bittergiggle",
                    "Falha ao baixar a trilha sonora " + versionLabel.toLowerCase(Locale.ROOT) + ".",
                    exception);

        }
    }

    private void downloadBackgroundVideo(int action) {
        int videoResource;
        String label;
        if (action == ACTION_DOWNLOAD_VIDEO_REVERSED) {
            videoResource = R.raw.bittergiggle_video_reversed;
            label = "Imagem-Invertida-Audio-Invertido";
        } else if (action == ACTION_DOWNLOAD_VIDEO_ORIGINAL_ART_REVERSED_AUDIO) {
            videoResource = R.raw.bittergiggle_video_original_art_reversed_audio;
            label = "Imagem-Normal-Audio-Invertido";
        } else if (action == ACTION_DOWNLOAD_VIDEO_INVERTED_ART_ORIGINAL_AUDIO) {
            videoResource = R.raw.bittergiggle_video_inverted_art_original_audio;
            label = "Imagem-Invertida-Audio-Original";
        } else {
            videoResource = R.raw.bittergiggle_video_original;
            label = "Imagem-Normal-Audio-Original";
        }

        String filename = "Bittergiggle-Video-" + label + "-" + createMediaTimestamp() + ".mp4";
        Uri insertedUri = null;
        try {
            if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.Q) {
                ContentValues values = new ContentValues();
                values.put(MediaStore.MediaColumns.DISPLAY_NAME, filename);
                values.put(MediaStore.MediaColumns.MIME_TYPE, "video/mp4");
                values.put(
                        MediaStore.MediaColumns.RELATIVE_PATH,
                        Environment.DIRECTORY_DOWNLOADS + "/Bittergiggle"
                );
                values.put(MediaStore.MediaColumns.IS_PENDING, 1);
                insertedUri = getContentResolver().insert(
                        MediaStore.Downloads.EXTERNAL_CONTENT_URI, values
                );
                if (insertedUri == null) {
                    throw new IOException("Não foi possível criar o arquivo de vídeo.");
                }
                try (InputStream input = getResources().openRawResource(videoResource);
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
                    throw new IOException("Não foi possível criar Downloads/Bittergiggle.");
                }
                File videoFile = new File(directory, filename);
                try (InputStream input = getResources().openRawResource(videoResource);
                     FileOutputStream output = new FileOutputStream(videoFile)) {
                    copyMediaStream(input, output);
                }
                MediaScannerConnection.scanFile(
                        this, new String[]{videoFile.getAbsolutePath()},
                        new String[]{"video/mp4"}, null
                );
            }

        } catch (Exception exception) {
            if (insertedUri != null) getContentResolver().delete(insertedUri, null, null);
            android.util.Log.e("Bittergiggle", "Falha ao salvar o vídeo " + label, exception);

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
        dismissLegacyStoragePermissionExplanation();
        if (grantResults.length > 0
                && grantResults[0] == PackageManager.PERMISSION_GRANTED) {
            if (action == ACTION_DOWNLOAD_WEB_FILE) startCreatorWebDownload();
            else performMediaAction(action);
        } else {
            pendingDownloadUrl = null;
            pendingDownloadUserAgent = null;
            pendingDownloadDisposition = null;
            pendingDownloadMimeType = null;
            pendingDownloadFilename = null;

        }
    }


    private void showCreatorLinksMenu() {
        if (isClosing || rootLayout == null || creatorLinksMenuOverlay != null
                || creatorBrowserOverlay != null) return;

        FrameLayout overlay = new FrameLayout(this);
        overlay.setBackgroundColor(Color.argb(190, 0, 0, 0));
        overlay.setClickable(true);
        overlay.setFocusable(true);
        overlay.setOnClickListener(view -> { });

        LinearLayout panel = new LinearLayout(this);
        panel.setOrientation(LinearLayout.VERTICAL);
        panel.setPadding(dp(10), dp(8), dp(10), dp(10));
        panel.setClickable(true);
        panel.setFocusable(true);
        panel.setOnClickListener(view -> { /* consume taps inside the panel */ });

        GradientDrawable panelBackground = new GradientDrawable(
                GradientDrawable.Orientation.TOP_BOTTOM,
                new int[]{Color.rgb(31, 43, 34), Color.rgb(12, 17, 14)}
        );
        panelBackground.setCornerRadius(dp(12));
        panelBackground.setStroke(Math.max(1, dp(1)), Color.argb(145, 230, 245, 232));
        panel.setBackground(panelBackground);
        panel.setElevation(dp(14));

        LinearLayout header = new LinearLayout(this);
        header.setOrientation(LinearLayout.HORIZONTAL);
        header.setGravity(Gravity.CENTER_VERTICAL);
        header.setPadding(dp(8), 0, 0, 0);
        LinearLayout heading = new LinearLayout(this);
        heading.setOrientation(LinearLayout.VERTICAL);
        heading.setGravity(Gravity.CENTER_VERTICAL);

        TextView title = new TextView(this);
        title.setText("🔗 Links do criador");
        title.setTextColor(Color.WHITE);
        title.setTextSize(TypedValue.COMPLEX_UNIT_SP, 17);
        title.setTypeface(Typeface.DEFAULT_BOLD);
        title.setIncludeFontPadding(false);
        heading.addView(title);

        TextView subtitle = new TextView(this);
        subtitle.setText("Fuchsia The Jellyfish");
        subtitle.setTextColor(Color.rgb(190, 205, 192));
        subtitle.setTextSize(TypedValue.COMPLEX_UNIT_SP, 12);
        subtitle.setIncludeFontPadding(false);
        LinearLayout.LayoutParams subtitleParams = new LinearLayout.LayoutParams(
                LinearLayout.LayoutParams.WRAP_CONTENT, LinearLayout.LayoutParams.WRAP_CONTENT
        );
        subtitleParams.topMargin = dp(4);
        heading.addView(subtitle, subtitleParams);
        header.addView(heading, new LinearLayout.LayoutParams(0, dp(48), 1f));

        Button closeButton = createMediaButton("×", "Fechar menu de links");
        header.addView(closeButton, new LinearLayout.LayoutParams(dp(40), dp(40)));
        closeButton.setOnClickListener(view -> dismissCreatorLinksMenu());
        panel.addView(header);

        ScrollView scroll = new ScrollView(this);
        scroll.setFillViewport(false);
        scroll.setVerticalScrollBarEnabled(false);
        scroll.setHorizontalScrollBarEnabled(false);
        scroll.setOverScrollMode(View.OVER_SCROLL_NEVER);
        LinearLayout list = new LinearLayout(this);
        list.setOrientation(LinearLayout.VERTICAL);
        for (int i = 0; i < CREATOR_LINKS.length; i++) list.addView(createCreatorLinkRow(i));
        scroll.addView(list, new ScrollView.LayoutParams(
                ScrollView.LayoutParams.MATCH_PARENT, ScrollView.LayoutParams.WRAP_CONTENT
        ));
        LinearLayout.LayoutParams scrollParams = new LinearLayout.LayoutParams(
                LinearLayout.LayoutParams.MATCH_PARENT, 0, 1f
        );
        scrollParams.topMargin = dp(8);
        panel.addView(scroll, scrollParams);

        int screenWidth = rootLayout.getWidth();
        int screenHeight = rootLayout.getHeight();
        int panelWidth = Math.min(dp(390), Math.max(dp(250), screenWidth - dp(28)));
        int panelHeight = Math.min(dp(430), Math.max(dp(220), screenHeight - dp(28)));
        overlay.addView(panel, new FrameLayout.LayoutParams(panelWidth, panelHeight, Gravity.CENTER));
        creatorLinksMenuOverlay = overlay;
        rootLayout.addView(overlay, new FrameLayout.LayoutParams(
                FrameLayout.LayoutParams.MATCH_PARENT, FrameLayout.LayoutParams.MATCH_PARENT
        ));
        requestTelevisionFocus(findFirstFocusable(list));
        if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.S && artwork != null) {
            artwork.setRenderEffect(RenderEffect.createBlurEffect(dp(3), dp(3), Shader.TileMode.CLAMP));
        }
    }

    private View createCreatorLinkRow(int index) {
        String[] link = CREATOR_LINKS[index];
        LinearLayout row = new LinearLayout(this);
        row.setOrientation(LinearLayout.VERTICAL);
        row.setGravity(Gravity.CENTER_VERTICAL);
        row.setPadding(dp(12), dp(7), dp(10), dp(7));
        row.setMinimumHeight(dp(isTelevisionDevice() ? 72 : 54));
        row.setClickable(true);
        row.setFocusable(true);
        row.setSoundEffectsEnabled(false);

        GradientDrawable background = new GradientDrawable();
        background.setColor(index % 2 == 0
                ? Color.argb(42, 225, 245, 230) : Color.argb(18, 225, 245, 230));
        background.setCornerRadius(dp(7));
        StateListDrawable rowStates = new StateListDrawable();
        rowStates.addState(new int[]{android.R.attr.state_pressed},
                createControlBackground(Color.rgb(48, 68, 52), Color.WHITE));
        rowStates.addState(new int[]{android.R.attr.state_focused},
                createControlBackground(Color.rgb(34, 48, 39), Color.WHITE));
        rowStates.addState(new int[]{android.R.attr.state_hovered},
                createControlBackground(Color.rgb(38, 56, 43), Color.rgb(190, 230, 195)));
        rowStates.addState(new int[]{}, background);
        row.setBackground(rowStates);

        TextView name = new TextView(this);
        name.setText(link[0]);
        name.setTextColor(Color.WHITE);
        name.setTextSize(TypedValue.COMPLEX_UNIT_SP, isTelevisionDevice() ? 18 : 14);
        name.setTypeface(Typeface.DEFAULT_BOLD);
        name.setIncludeFontPadding(false);
        row.addView(name);

        TextView description = new TextView(this);
        description.setText(link[1]);
        description.setTextColor(Color.rgb(195, 207, 197));
        description.setTextSize(TypedValue.COMPLEX_UNIT_SP, isTelevisionDevice() ? 14 : 11);
        description.setIncludeFontPadding(false);
        LinearLayout.LayoutParams descriptionParams = new LinearLayout.LayoutParams(
                LinearLayout.LayoutParams.MATCH_PARENT, LinearLayout.LayoutParams.WRAP_CONTENT
        );
        descriptionParams.topMargin = dp(4);
        row.addView(description, descriptionParams);

        LinearLayout.LayoutParams rowParams = new LinearLayout.LayoutParams(
                LinearLayout.LayoutParams.MATCH_PARENT, LinearLayout.LayoutParams.WRAP_CONTENT
        );
        rowParams.bottomMargin = dp(5);
        row.setLayoutParams(rowParams);
        row.setContentDescription(link[0] + ". " + link[1]);
        row.setOnClickListener(view -> openCreatorLink(index));
        return row;
    }

    private void dismissCreatorLinksMenu() {
        if (creatorLinksMenuOverlay != null) {
            if (rootLayout != null && creatorLinksMenuOverlay.getParent() == rootLayout) {
                rootLayout.removeView(creatorLinksMenuOverlay);
            }
            creatorLinksMenuOverlay = null;
        }
        if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.S && artwork != null) {
            artwork.setRenderEffect(null);
        }
        requestTelevisionFocus(linksButton);
    }

    private void openCreatorLink(int index) {
        if (index < 0 || index >= CREATOR_LINKS.length) return;
        String[] link = CREATOR_LINKS[index];
        dismissCreatorLinksMenu();
        showCreatorWebView(link[0], link[2]);
    }

    private boolean isKnownCreatorDownloadLink(String url) {
        if (url == null || !url.startsWith("https://")) return false;
        String path = Uri.parse(url).getPath();
        if (path == null) return false;
        String extension = MimeTypeMap.getFileExtensionFromUrl(path);
        if (extension == null || extension.trim().isEmpty()) return false;
        switch (extension.toLowerCase(Locale.ROOT)) {
            case "mp4": case "m4v": case "webm": case "mov": case "mkv":
            case "mp3": case "m4a": case "aac": case "ogg": case "opus": case "wav": case "flac":
            case "zip": case "7z": case "rar": case "tar": case "gz":
            case "pkg": case "vpk": case "wad": case "iso": case "bin": case "cue":
            case "apk": case "pdf": case "epub": case "txt":
            case "doc": case "docx": case "xls": case "xlsx": case "ppt": case "pptx":
                return true;
            default:
                return false;
        }
    }

    private void startCreatorLongPressDownload(String url, String fallbackMimeType) {
        if (url == null || !url.toLowerCase(Locale.ROOT).startsWith("https://")) {

            return;
        }
        String lowerUrl = url.toLowerCase(Locale.ROOT);
        if (lowerUrl.contains(".m3u8") || lowerUrl.contains(".mpd")
                || lowerUrl.startsWith("blob:")) {

            return;
        }
        String path = Uri.parse(url).getPath();
        String extension = MimeTypeMap.getFileExtensionFromUrl(path);
        String mime = extension == null || extension.isEmpty()
                ? fallbackMimeType
                : MimeTypeMap.getSingleton().getMimeTypeFromExtension(
                        extension.toLowerCase(Locale.ROOT));
        if (mime == null || mime.trim().isEmpty()) mime = fallbackMimeType;
        if (mime == null || mime.trim().isEmpty()) mime = "application/octet-stream";
        String userAgent = creatorWebView != null
                ? creatorWebView.getSettings().getUserAgentString() : null;
        requestCreatorWebDownload(url, userAgent, null, mime);
    }

    private void downloadCreatorMediaAtPoint(WebView webView, float touchX, float touchY) {
        if (webView == null) return;
        float viewWidth = Math.max(1f, webView.getWidth());
        float viewHeight = Math.max(1f, webView.getHeight());
        String x = Float.toString(touchX / viewWidth);
        String y = Float.toString(touchY / viewHeight);
        String script = "(function(){"
                + "var px=(" + x + ")*window.innerWidth;"
                + "var py=(" + y + ")*window.innerHeight;"
                + "var e=document.elementFromPoint(px,py);"
                + "if(!e)return null;"
                + "var m=e.closest?e.closest('video,audio'):null;"
                + "var a=e.closest?e.closest('a'):null;"
                + "var s='';"
                + "if(m){s=m.currentSrc||m.src||'';"
                + "if(!s){var n=m.querySelector('source[src]');"
                + "if(n)s=n.src||n.getAttribute('src')||'';}}"
                + "return {kind:m?m.tagName.toLowerCase():'',src:s,"
                + "href:a?(a.href||''):''};"
                + "})()";
        webView.evaluateJavascript(script, result -> {
            if (result == null || "null".equals(result)) return;
            try {
                JSONObject media = new JSONObject(result);
                String kind = media.optString("kind", "");
                String src = media.optString("src", "");
                String href = media.optString("href", "");
                if (!src.isEmpty() && ("video".equals(kind) || "audio".equals(kind))) {
                    startCreatorLongPressDownload(
                            src, "audio".equals(kind) ? "audio/*" : "video/mp4");
                } else if (isKnownCreatorDownloadLink(href)) {
                    startCreatorLongPressDownload(href, null);
                }
            } catch (Exception exception) {
                android.util.Log.w("Bittergiggle", "Não foi possível identificar a mídia pressionada.", exception);
            }
        });
    }

    private FrameLayout createCreatorDownloadsControl() {
        FrameLayout control = new FrameLayout(this);

        GradientDrawable background = new GradientDrawable();
        background.setColor(Color.argb(145, 0, 0, 0));
        background.setCornerRadius(dp(3));
        background.setStroke(Math.max(1, dp(1)), Color.argb(150, 235, 235, 235));
        control.setBackground(background);
        control.setClickable(true);
        control.setFocusable(true);
        control.setSoundEffectsEnabled(false);
        control.setElevation(0f);
        control.setContentDescription("Ver downloads e andamento");

        // The arrow/check and progress label use separate fixed areas so
        // the percentage can never collide with the lower edge of the button.
        creatorWebDownloadsIcon = new TextView(this);
        creatorWebDownloadsIcon.setText("↓");
        creatorWebDownloadsIcon.setTextColor(Color.WHITE);
        creatorWebDownloadsIcon.setTextSize(TypedValue.COMPLEX_UNIT_SP, 20);
        creatorWebDownloadsIcon.setTypeface(Typeface.DEFAULT_BOLD);
        creatorWebDownloadsIcon.setGravity(Gravity.CENTER);
        creatorWebDownloadsIcon.setIncludeFontPadding(false);
        FrameLayout.LayoutParams iconParams = new FrameLayout.LayoutParams(
                FrameLayout.LayoutParams.MATCH_PARENT, dp(26),
                Gravity.TOP | Gravity.CENTER_HORIZONTAL
        );
        iconParams.topMargin = dp(1);
        control.addView(creatorWebDownloadsIcon, iconParams);

        creatorWebDownloadsProgress = new TextView(this);
        creatorWebDownloadsProgress.setText("");
        creatorWebDownloadsProgress.setTextColor(Color.WHITE);
        creatorWebDownloadsProgress.setTextSize(TypedValue.COMPLEX_UNIT_SP, 9);
        creatorWebDownloadsProgress.setTypeface(Typeface.DEFAULT_BOLD);
        creatorWebDownloadsProgress.setGravity(Gravity.CENTER);
        creatorWebDownloadsProgress.setIncludeFontPadding(false);
        creatorWebDownloadsProgress.setSingleLine(true);
        FrameLayout.LayoutParams progressParams = new FrameLayout.LayoutParams(
                FrameLayout.LayoutParams.MATCH_PARENT, dp(13), Gravity.BOTTOM
        );
        progressParams.bottomMargin = dp(2);
        control.addView(creatorWebDownloadsProgress, progressParams);
        return control;
    }

    private void showCreatorWebView(String pageTitle, String url) {
        if (rootLayout == null || isClosing) return;
        closeCreatorBrowser();

        FrameLayout overlay = new FrameLayout(this);
        overlay.setBackgroundColor(Color.BLACK);
        overlay.setFocusable(true);

        LinearLayout page = new LinearLayout(this);
        page.setOrientation(LinearLayout.VERTICAL);
        page.setBackgroundColor(Color.BLACK);

        LinearLayout navigationBar = new LinearLayout(this);
        navigationBar.setOrientation(LinearLayout.HORIZONTAL);
        navigationBar.setGravity(Gravity.CENTER_VERTICAL);
        navigationBar.setPadding(dp(5), 0, dp(5), 0);
        navigationBar.setBackgroundColor(Color.rgb(18, 25, 20));

        creatorWebBackButton = createMediaButton("‹", "Voltar à página anterior");
        navigationBar.addView(creatorWebBackButton,
                new LinearLayout.LayoutParams(dp(40), dp(44)));
        creatorWebBackButton.setOnClickListener(view -> {
            if (creatorWebView != null && creatorWebView.canGoBack()) creatorWebView.goBack();
            else closeCreatorBrowser();
        });

        creatorWebForwardButton = createMediaButton("›", "Avançar para a próxima página");
        navigationBar.addView(creatorWebForwardButton,
                new LinearLayout.LayoutParams(dp(40), dp(44)));
        creatorWebForwardButton.setOnClickListener(view -> {
            if (creatorWebView != null && creatorWebView.canGoForward()) creatorWebView.goForward();
        });

        Button homeButton = createMediaButton("⌂", "Abrir página inicial do Google");
        navigationBar.addView(homeButton, new LinearLayout.LayoutParams(dp(40), dp(44)));
        homeButton.setOnClickListener(view -> {
            if (creatorWebView != null) creatorWebView.loadUrl("https://www.google.com/");
        });

        creatorWebTitle = new TextView(this);
        creatorWebTitle.setText(pageTitle);
        creatorWebTitle.setTextColor(Color.WHITE);
        creatorWebTitle.setTextSize(TypedValue.COMPLEX_UNIT_SP, 12);
        creatorWebTitle.setTypeface(Typeface.DEFAULT_BOLD);
        creatorWebTitle.setSingleLine(true);
        creatorWebTitle.setEllipsize(android.text.TextUtils.TruncateAt.END);
        creatorWebTitle.setPadding(dp(7), 0, dp(4), 0);
        navigationBar.addView(creatorWebTitle,
                new LinearLayout.LayoutParams(0, dp(44), 1f));

        creatorWebDownloadsButton = createCreatorDownloadsControl();
        navigationBar.addView(creatorWebDownloadsButton,
                new LinearLayout.LayoutParams(dp(40), dp(44)));
        creatorWebDownloadsButton.setOnClickListener(view -> showCreatorDownloadPanel());

        Button reloadButton = createMediaButton("↻", "Recarregar página");
        navigationBar.addView(reloadButton, new LinearLayout.LayoutParams(dp(40), dp(44)));
        reloadButton.setOnClickListener(view -> {
            if (creatorWebView != null) creatorWebView.reload();
        });

        Button closeButton = createMediaButton("×", "Fechar navegador interno");
        navigationBar.addView(closeButton, new LinearLayout.LayoutParams(dp(40), dp(44)));
        closeButton.setOnClickListener(view -> closeCreatorBrowser());
        page.addView(navigationBar, new LinearLayout.LayoutParams(
                LinearLayout.LayoutParams.MATCH_PARENT, dp(48)));

        LinearLayout addressRow = new LinearLayout(this);
        addressRow.setOrientation(LinearLayout.HORIZONTAL);
        addressRow.setGravity(Gravity.CENTER_VERTICAL);
        addressRow.setPadding(dp(7), dp(4), dp(7), dp(4));
        addressRow.setBackgroundColor(Color.rgb(10, 15, 12));

        creatorWebAddress = new EditText(this);
        creatorWebAddress.setSingleLine(true);
        creatorWebAddress.setTextColor(Color.WHITE);
        creatorWebAddress.setHintTextColor(Color.rgb(170, 184, 174));
        creatorWebAddress.setTextSize(TypedValue.COMPLEX_UNIT_SP, 14);
        creatorWebAddress.setHint("Pesquisar ou digitar endereço");
        creatorWebAddress.setPadding(dp(11), 0, dp(8), 0);
        creatorWebAddress.setSelectAllOnFocus(true);
        creatorWebAddress.setInputType(
                android.text.InputType.TYPE_CLASS_TEXT
                        | android.text.InputType.TYPE_TEXT_VARIATION_URI);
        creatorWebAddress.setImeOptions(EditorInfo.IME_ACTION_GO);
        GradientDrawable addressBackground = new GradientDrawable();
        addressBackground.setColor(Color.rgb(35, 43, 37));
        addressBackground.setCornerRadius(dp(9));
        addressBackground.setStroke(Math.max(1, dp(1)), Color.rgb(73, 91, 78));
        creatorWebAddress.setBackground(addressBackground);
        addressRow.addView(creatorWebAddress, new LinearLayout.LayoutParams(0, dp(40), 1f));
        creatorWebAddress.setOnEditorActionListener((text, actionId, event) -> {
            if (actionId == EditorInfo.IME_ACTION_GO
                    || actionId == EditorInfo.IME_ACTION_DONE) {
                navigateCreatorBrowserAddress();
                return true;
            }
            return false;
        });

        Button goButton = createMediaButton("IR", "Abrir endereço ou pesquisar");
        goButton.setTextSize(TypedValue.COMPLEX_UNIT_SP, 12);
        LinearLayout.LayoutParams goParams = new LinearLayout.LayoutParams(dp(48), dp(40));
        goParams.leftMargin = dp(6);
        addressRow.addView(goButton, goParams);
        goButton.setOnClickListener(view -> navigateCreatorBrowserAddress());
        page.addView(addressRow, new LinearLayout.LayoutParams(
                LinearLayout.LayoutParams.MATCH_PARENT, dp(48)));

        FrameLayout content = new FrameLayout(this);
        creatorWebView = new WebView(this);
        WebSettings settings = creatorWebView.getSettings();
        settings.setJavaScriptEnabled(true);
        settings.setDomStorageEnabled(true);
        settings.setDatabaseEnabled(true);
        settings.setLoadsImagesAutomatically(true);
        settings.setSupportMultipleWindows(false);
        settings.setJavaScriptCanOpenWindowsAutomatically(false);
        settings.setSupportZoom(true);
        settings.setBuiltInZoomControls(true);
        settings.setDisplayZoomControls(false);
        settings.setAllowFileAccess(false);
        settings.setAllowContentAccess(false);
        settings.setMixedContentMode(WebSettings.MIXED_CONTENT_NEVER_ALLOW);
        CookieManager cookies = CookieManager.getInstance();
        cookies.setAcceptCookie(true);
        cookies.setAcceptThirdPartyCookies(creatorWebView, true);

        if (WebViewFeature.isFeatureSupported(WebViewFeature.SAFE_BROWSING_ENABLE)) {
            WebSettingsCompat.setSafeBrowsingEnabled(settings, true);
        }
        PackageInfo provider = WebViewCompat.getCurrentWebViewPackage(this);
        if (provider != null) {
            android.util.Log.i("Bittergiggle",
                    "WebView provider: " + provider.packageName + " " + provider.versionName);
        } else {
            android.util.Log.w("Bittergiggle", "Android System WebView provider is unavailable.");
        }

        creatorWebView.setWebViewClient(new WebViewClient() {
            @Override
            public boolean shouldOverrideUrlLoading(WebView view, WebResourceRequest request) {
                return shouldOverrideUrlLoading(view, request.getUrl().toString());
            }

            @Override
            public boolean shouldOverrideUrlLoading(WebView view, String nextUrl) {
                String scheme = Uri.parse(nextUrl).getScheme();
                if (!"https".equalsIgnoreCase(scheme) && !"http".equalsIgnoreCase(scheme)) {

                    return true;
                }
                return false;
            }

            @Override
            public void onPageStarted(WebView view, String pageUrl, Bitmap favicon) {
                if (creatorWebAddress != null && !creatorWebAddress.hasFocus()) {
                    creatorWebAddress.setText(pageUrl);
                }
                updateCreatorBrowserNavigation();
                if (creatorWebProgress != null) {
                    creatorWebProgress.setProgress(0);
                    creatorWebProgress.setVisibility(View.VISIBLE);
                }
            }

            @Override
            public void onPageFinished(WebView view, String pageUrl) {
                if (creatorWebAddress != null && !creatorWebAddress.hasFocus()) {
                    creatorWebAddress.setText(pageUrl);
                }
                updateCreatorBrowserNavigation();
                if (creatorWebProgress != null) {
                    creatorWebProgress.setProgress(100);
                    creatorWebProgress.setVisibility(View.GONE);
                }
            }

            @Override
            public void onReceivedError(WebView view, int code, String description, String failingUrl) {
                if (failingUrl != null && failingUrl.equals(view.getUrl())) {

                }
            }

            @Override
            public boolean onRenderProcessGone(WebView view, RenderProcessGoneDetail detail) {
                closeCreatorBrowser(false);

                return true;
            }
        });

        creatorWebView.setWebChromeClient(new WebChromeClient() {
            @Override
            public void onReceivedTitle(WebView view, String title) {
                if (creatorWebTitle != null && title != null && !title.trim().isEmpty()) {
                    creatorWebTitle.setText(title);
                }
            }

            @Override
            public void onProgressChanged(WebView view, int progress) {
                if (creatorWebProgress != null) {
                    creatorWebProgress.setProgress(progress);
                    creatorWebProgress.setVisibility(progress >= 100 ? View.GONE : View.VISIBLE);
                }
            }
        });
        creatorWebView.setDownloadListener((downloadUrl, userAgent, disposition, mimeType, length) ->
                requestCreatorWebDownload(downloadUrl, userAgent, disposition, mimeType));
        final float[] creatorWebLastTouch = new float[]{-1f, -1f};
        creatorWebView.setOnTouchListener((view, event) -> {
            int action = event.getActionMasked();
            if (action == android.view.MotionEvent.ACTION_DOWN
                    || action == android.view.MotionEvent.ACTION_MOVE) {
                creatorWebLastTouch[0] = event.getX();
                creatorWebLastTouch[1] = event.getY();
            }
            return false;
        });
        creatorWebView.setOnLongClickListener(view -> {
            WebView webView = (WebView) view;
            WebView.HitTestResult hit = webView.getHitTestResult();
            if (hit != null && hit.getExtra() != null) {
                int hitType = hit.getType();
                if (hitType == WebView.HitTestResult.IMAGE_TYPE
                        || hitType == WebView.HitTestResult.SRC_IMAGE_ANCHOR_TYPE) {
                    showCreatorImageDownloadDialog(hit.getExtra());
                    return true;
                }
                if (hitType == WebView.HitTestResult.SRC_ANCHOR_TYPE
                        && isKnownCreatorDownloadLink(hit.getExtra())) {
                    startCreatorLongPressDownload(hit.getExtra(), null);
                    return true;
                }
            }
            if (creatorWebLastTouch[0] >= 0f && creatorWebLastTouch[1] >= 0f) {
                downloadCreatorMediaAtPoint(
                        webView, creatorWebLastTouch[0], creatorWebLastTouch[1]);
                return true;
            }
            return false;
        });

        content.addView(creatorWebView, new FrameLayout.LayoutParams(
                FrameLayout.LayoutParams.MATCH_PARENT, FrameLayout.LayoutParams.MATCH_PARENT));
        creatorWebProgress = new ProgressBar(this, null, android.R.attr.progressBarStyleHorizontal);
        creatorWebProgress.setMax(100);
        creatorWebProgress.setProgress(0);
        content.addView(creatorWebProgress, new FrameLayout.LayoutParams(
                FrameLayout.LayoutParams.MATCH_PARENT, dp(3), Gravity.TOP));
        page.addView(content, new LinearLayout.LayoutParams(
                LinearLayout.LayoutParams.MATCH_PARENT, 0, 1f));

        overlay.addView(page, new FrameLayout.LayoutParams(
                FrameLayout.LayoutParams.MATCH_PARENT, FrameLayout.LayoutParams.MATCH_PARENT));
        creatorBrowserOverlay = overlay;
        rootLayout.addView(overlay, new FrameLayout.LayoutParams(
                FrameLayout.LayoutParams.MATCH_PARENT, FrameLayout.LayoutParams.MATCH_PARENT));
        requestTelevisionFocus(creatorWebBackButton);
        updateCreatorDownloadStatuses();
        updateCreatorBrowserNavigation();
        if (hasActiveCreatorDownloads()) {
            creatorDownloadHandler.removeCallbacks(creatorDownloadPoller);
            creatorDownloadHandler.postDelayed(creatorDownloadPoller, 250L);
        }
        creatorWebView.loadUrl(url);
    }

    private static final String[] CREATOR_TUTORIAL_SECTION_NAMES = {
            "Início", "Música", "Imagens", "Downloads",
            "Ferramentas", "Navegador", "TV", "Config.", "Atualizações"
    };

    private String getCreatorTutorialSectionTitle(int section) {
        switch (section) {
            case 1: return "🎵 Música e Media Player";
            case 2: return "🖼️ Imagens da tela inicial";
            case 3: return "⬇️ Downloads de áudio e vídeo";
            case 4: return "🧰 Ferramentas";
            case 5: return "🌐 Navegador interno";
            case 6: return "📺 TV, teclado e controle remoto";
            case 7: return "⚙️ Configurações";
            case 8: return "🆕 Atualizações e controles";
            case 0:
            default: return "🏠 Conhecendo a tela inicial";
        }
    }

    private String getCreatorTutorialSectionText(int section) {
        switch (section) {
            case 1:
                return "⏸️ Pausar ou retomar a trilha.\n"
                        + "🎭 O botão de efeitos abre Normal, 47 efeitos de voz, oito estilos musicais e Para trás. As 55 faixas dos efeitos foram pré-renderizadas e ficam separadas dentro do APK; ao selecionar uma, o player carrega diretamente o arquivo correspondente.\n"
                        + "⏱️ Abrir o menu de velocidade, com o mesmo painel verde dos outros menus, e escolher a velocidade da reprodução.\n"
                        + "🔁 Em ⚙️ Configurações, a repetição pode ser ligada ou desligada. Com o loop desligado, a faixa toca uma vez e para, mas o 📊 Media Player continua disponível; somente o contador REPETE EM e a explicação do loop ficam ocultos.";
            case 2:
                return "📷 Na tela inicial, toque no botão de câmera para abrir SALVAR IMAGEM. As duas primeiras opções salvam a arte original ou invertida sem moldura. A nova opção 🟥 IMAGEM ATUAL + MOLDURA VERMELHA salva a arte que está selecionada na tela, com a borda vermelha de alinhamento incluída no próprio PNG. Se o áudio invertido também estiver espelhando a arte, a imagem exportada respeita essa orientação.\\n"
                        + "Os arquivos são salvos em Pictures/Bittergiggle. Segurar a foto principal não abre o menu de salvar; use sempre o botão 📷.\\n"
                        + "Para trocar a arte que aparece na tela inicial, abra 🧰 Ferramentas e escolha 🖼️ Trocar imagem. Há quatro opções: original, braços abertos, close-up com fundo original e close-up com fundo preto. A escolha fica salva. O botão VOLTAR PARA FERRAMENTAS retorna ao menu anterior sem precisar fechar tudo.";
            case 3:
                return "⬇️ Na tela inicial, o botão de download oferece o 🧠 DOWNLOAD INTELIGENTE, que gera PNG, M4A e MP4 usando a arte, a direção e o efeito de voz selecionados, a velocidade atual, o espelhamento e a moldura configurados.\n"
                        + "🎭 O áudio inteligente e o vídeo inteligente aplicam o efeito de voz ou estilo musical escolhido no menu de efeitos. O Para trás usa a faixa invertida e pode espelhar a imagem.\n"
                        + "O DOWNLOAD TRADICIONAL mantém os MP3 e MP4 pré-gerados e também inclui ÁUDIO COM EFEITO ATUAL e VÍDEO COM EFEITO ATUAL. Os arquivos gerados são salvos em Downloads/Bittergiggle; a imagem fica em Pictures/Bittergiggle.";
            case 4:
                return "🧰 O botão Ferramentas reúne recursos extras. O 📊 Media Player aparece na tela inicial quando a repetição está ligada.\n"
                        + "🎨 TROCAR CORES DA MOLDURA abre um submenu próprio com vermelho, laranja, amarelo, verde, azul, índigo, violeta, ciano, rosa e branco. A cor escolhida fica salva no aparelho.\n"
                        + "🖼️ TROCAR IMAGEM abre a seleção das quatro artes da tela inicial. O botão VOLTAR PARA FERRAMENTAS retorna a este menu. 📀 BITTER GIGGLE DVD abre o protetor de tela com novas cores geradas pelo Android, sem conexão com a internet.";
            case 5:
                return "🌐 Toque no botão do navegador para abrir páginas dentro do Bittergiggle. Digite um endereço ou uma pesquisa na barra e confirme em IR/GO.\n"
                        + "‹ volta à página anterior; › avança; ⌂ abre a página inicial do Google; ↻ atualiza; × fecha o navegador. O botão ↓ mostra os downloads do navegador. Arquivos baixados por ele ficam em Downloads/BG Download.\n"
                        + "Em páginas compatíveis, toque e segure um link ou uma imagem dentro do navegador para iniciar o download. Isso é diferente da foto da tela inicial, que não abre o menu ao ser pressionada.";
            case 6:
                return "📺 GOOGLE TV E ANDROID TV\\n"
                        + "Use as setas do controle para mover o foco, OK/Enter para selecionar e Voltar para fechar o painel atual ou retornar à página anterior. Os botões exibem seus nomes ao lado na interface de TV.\\n\\n"
                        + "📱 CONTROLE PELO TELEFONE\\n"
                        + "Em uma TV compatível, abra o app Google TV no telefone, entre em Controle remoto/TVs próximas, selecione a televisão e digite o código mostrado na TV. Normalmente, os dois aparelhos precisam estar na mesma rede Wi-Fi.\\n\\n"
                        + "⌨️ TECLADO E MOUSE\\n"
                        + "Ctrl+L seleciona a barra de endereço; Ctrl+D abre os downloads do navegador; Espaço alterna tocar/pausar quando nenhum campo de texto ou botão está em foco; R alterna o áudio quando nenhum campo de texto ou botão está em foco; Esc executa Voltar. Com mouse, clique nos botões; o destaque aparece ao passar o ponteiro sobre os controles.";
            case 7:
                return "🔁 REPETIÇÃO DA MÚSICA: ligada, a faixa recomeça automaticamente quando termina e o 📊 Media Player aparece. Desligada, a música toca uma vez e o Media Player desaparece. A escolha fica salva no aparelho.\n"
                        + "🪞 A imagem principal também pode espelhar horizontalmente quando você ativa ⏪. Se desligar essa opção, o áudio ainda pode ser invertido, mas a imagem permanece no sentido normal.\n"
                        + "🔴 MOLDURA DE ALINHAMENTO liga ou desliga a borda ao redor da arte principal; a cor é escolhida separadamente em 🧰 Ferramentas → 🎨 Trocar cores da moldura.\n"
                        + "A velocidade é escolhida no botão ⏱️. As opções desta tela podem ser acessadas deslizando a área de Configurações para cima ou para baixo.";
            case 8:
                return readBundledTutorialUpdates();
            case 0:
            default:
                return "A imagem principal fica no centro. Os controles ficam organizados em duas colunas laterais.\n"
                        + "Coluna esquerda: 🔗 links do criador, 🌐 navegador, 📘 tutorial, ⚙️ configurações, 📊 Media Player (quando a repetição está ligada) e 🧰 ferramentas.\n"
                        + "Coluna direita: ❌ sair, ⏱️ velocidade, 📷 salvar imagem, ⬇️ baixar áudio/vídeo, ⏸️ pausar/retomar e ⏪ inverter o áudio.\n"
                        + "Os menus não fecham mais quando você toca no fundo ou em uma área vazia; use o botão × no cabeçalho para fechar.";
        }
    }

    private String readBundledTutorialUpdates() {
        StringBuilder text = new StringBuilder();
        try (BufferedReader reader = new BufferedReader(
                new InputStreamReader(getAssets().open("tutorial-android.txt"),
                        java.nio.charset.StandardCharsets.UTF_8))) {
            String line;
            while ((line = reader.readLine()) != null) {
                if (text.length() > 0) text.append('\n');
                text.append(line);
            }
            return text.toString();
        } catch (IOException error) {
            android.util.Log.e("Bittergiggle",
                    "Não foi possível ler o tutorial atualizado empacotado no APK.", error);
            return "O tutorial atualizado não foi encontrado neste APK. "
                    + "O arquivo TUTORIAL-ANDROID.txt é copiado automaticamente pelo workflow de compilação.";
        }
    }

    private void styleCreatorTutorialTab(TextView tab, boolean selected) {
        GradientDrawable background = new GradientDrawable();
        background.setCornerRadius(dp(8));
        background.setColor(selected
                ? Color.rgb(62, 103, 70)
                : Color.argb(95, 0, 0, 0));
        background.setStroke(Math.max(1, dp(1)), selected
                ? Color.rgb(176, 230, 181)
                : Color.argb(105, 220, 235, 222));
        tab.setBackground(background);
        tab.setTextColor(selected ? Color.WHITE : Color.rgb(192, 205, 194));
        tab.setTypeface(selected ? Typeface.DEFAULT_BOLD : Typeface.DEFAULT);
    }

    private void showCreatorTutorialSection(int section) {
        if (creatorTutorialPageContent == null || creatorTutorialTabs == null) return;
        creatorTutorialSectionIndex = Math.max(0,
                Math.min(CREATOR_TUTORIAL_SECTION_NAMES.length - 1, section));

        for (int i = 0; i < creatorTutorialTabs.getChildCount(); i++) {
            View child = creatorTutorialTabs.getChildAt(i);
            if (child instanceof TextView) {
                styleCreatorTutorialTab((TextView) child, i == creatorTutorialSectionIndex);
            }
        }

        if (creatorTutorialPreviousButton != null) {
            creatorTutorialPreviousButton.setEnabled(creatorTutorialSectionIndex > 0);
            creatorTutorialPreviousButton.setAlpha(creatorTutorialSectionIndex > 0 ? 1f : 0.4f);
        }
        if (creatorTutorialNextButton != null) {
            boolean hasNext = creatorTutorialSectionIndex
                    < CREATOR_TUTORIAL_SECTION_NAMES.length - 1;
            creatorTutorialNextButton.setEnabled(hasNext);
            creatorTutorialNextButton.setAlpha(hasNext ? 1f : 0.4f);
        }
        if (creatorTutorialPageIndicator != null) {
            creatorTutorialPageIndicator.setText((creatorTutorialSectionIndex + 1)
                    + " / " + CREATOR_TUTORIAL_SECTION_NAMES.length);
        }

        creatorTutorialPageContent.removeAllViews();

        TextView heading = new TextView(this);
        heading.setText(getCreatorTutorialSectionTitle(creatorTutorialSectionIndex));
        heading.setTextColor(Color.WHITE);
        heading.setTextSize(TypedValue.COMPLEX_UNIT_SP, 16);
        heading.setTypeface(Typeface.DEFAULT_BOLD);
        heading.setPadding(dp(2), dp(5), dp(2), dp(3));
        creatorTutorialPageContent.addView(heading);

        TextView subtitle = new TextView(this);
        subtitle.setText(creatorTutorialSectionIndex >= 8
                ? "Conteúdo lido de TUTORIAL-ANDROID.txt e atualizado automaticamente em cada APK."
                : "Ilustração com setas: veja onde ficam os controles desta parte.");
        subtitle.setTextColor(Color.rgb(166, 194, 171));
        subtitle.setTextSize(TypedValue.COMPLEX_UNIT_SP, 11);
        subtitle.setPadding(dp(2), 0, dp(2), dp(6));
        creatorTutorialPageContent.addView(subtitle);

        TutorialDiagramView diagram = new TutorialDiagramView(this, creatorTutorialSectionIndex);
        diagram.setContentDescription("Ilustração média da seção "
                + CREATOR_TUTORIAL_SECTION_NAMES[creatorTutorialSectionIndex]
                + ", com setas apontando para os controles.");
        if (creatorTutorialSectionIndex >= 8) diagram.setVisibility(View.GONE);
        LinearLayout.LayoutParams diagramParams = new LinearLayout.LayoutParams(
                LinearLayout.LayoutParams.MATCH_PARENT, dp(148));
        diagramParams.bottomMargin = dp(8);
        creatorTutorialPageContent.addView(diagram, diagramParams);

        TextView guide = new TextView(this);
        guide.setText(getCreatorTutorialSectionText(creatorTutorialSectionIndex));
        guide.setTextColor(Color.rgb(225, 233, 226));
        guide.setTextSize(TypedValue.COMPLEX_UNIT_SP, 12);
        guide.setLineSpacing(dp(3), 1.0f);
        guide.setPadding(dp(3), dp(2), dp(3), dp(12));
        creatorTutorialPageContent.addView(guide);

        if (creatorTutorialScroll != null) creatorTutorialScroll.post(() -> {
            if (creatorTutorialScroll != null) creatorTutorialScroll.scrollTo(0, 0);
        });
    }

    private final class TutorialDiagramView extends View {
        private static final float DESIGN_WIDTH = 480f;
        private static final float DESIGN_HEIGHT = 190f;
        private final int section;
        private final Paint paint = new Paint(Paint.ANTI_ALIAS_FLAG);
        private final Bitmap[] artworkPreviews = new Bitmap[4];

        TutorialDiagramView(Context context, int section) {
            super(context);
            this.section = section;
            int[] resources = {
                    R.drawable.bittergiggle_background,
                    R.drawable.bittergiggle_alt_arms_open,
                    R.drawable.bittergiggle_alt_close_up,
                    R.drawable.bittergiggle_alt_close_up_black
            };
            BitmapFactory.Options options = new BitmapFactory.Options();
            options.inSampleSize = 4;
            options.inPreferredConfig = Bitmap.Config.RGB_565;
            for (int i = 0; i < resources.length; i++) {
                artworkPreviews[i] = BitmapFactory.decodeResource(
                        getResources(), resources[i], options);
            }
            setLayerType(View.LAYER_TYPE_SOFTWARE, null);
        }

        private void fill(int color) {
            paint.setColor(color);
            paint.setStyle(Paint.Style.FILL);
            paint.setStrokeWidth(1f);
        }

        private void stroke(int color, float width) {
            paint.setColor(color);
            paint.setStyle(Paint.Style.STROKE);
            paint.setStrokeWidth(width);
        }

        private void text(Canvas canvas, String value, float x, float y,
                          float size, int color, boolean bold) {
            fill(color);
            paint.setTextSize(size);
            paint.setTypeface(bold ? Typeface.DEFAULT_BOLD : Typeface.DEFAULT);
            canvas.drawText(value, x, y, paint);
        }

        private void card(Canvas canvas, float left, float top, float right, float bottom,
                          int fillColor, int borderColor) {
            fill(fillColor);
            canvas.drawRoundRect(left, top, right, bottom, 8f, 8f, paint);
            stroke(borderColor, 1.5f);
            canvas.drawRoundRect(left, top, right, bottom, 8f, 8f, paint);
        }

        private void button(Canvas canvas, float x, float y, String icon) {
            card(canvas, x, y, x + 28, y + 26,
                    Color.rgb(25, 34, 28), Color.rgb(180, 199, 184));
            text(canvas, icon, x + 5, y + 18, 15f, Color.WHITE, true);
        }

        private void arrow(Canvas canvas, float x1, float y1, float x2, float y2,
                           String number) {
            stroke(Color.rgb(150, 226, 161), 2.4f);
            canvas.drawLine(x1, y1, x2, y2, paint);
            double angle = Math.atan2(y2 - y1, x2 - x1);
            float head = 8f;
            Path headPath = new Path();
            headPath.moveTo(x2, y2);
            headPath.lineTo((float) (x2 - head * Math.cos(angle - 0.48)),
                    (float) (y2 - head * Math.sin(angle - 0.48)));
            headPath.lineTo((float) (x2 - head * Math.cos(angle + 0.48)),
                    (float) (y2 - head * Math.sin(angle + 0.48)));
            headPath.close();
            fill(Color.rgb(150, 226, 161));
            canvas.drawPath(headPath, paint);
            fill(Color.rgb(47, 90, 54));
            canvas.drawCircle(x1, y1, 9f, paint);
            stroke(Color.rgb(190, 245, 196), 1.2f);
            canvas.drawCircle(x1, y1, 9f, paint);
            text(canvas, number, x1 - 3.2f, y1 + 3.8f, 10f, Color.WHITE, true);
        }

        private void drawFrame(Canvas canvas) {
            card(canvas, 4, 4, 476, 186,
                    Color.rgb(5, 8, 6), Color.rgb(91, 119, 96));
        }

        private void drawPreview(Canvas canvas, int index, float left, float top,
                                 float right, float bottom) {
            Bitmap bitmap = artworkPreviews[Math.max(0, Math.min(3, index))];
            if (bitmap != null && !bitmap.isRecycled()) {
                fill(Color.WHITE);
                canvas.drawBitmap(bitmap, null,
                        new RectF(left, top, right, bottom), paint);
            } else {
                card(canvas, left, top, right, bottom,
                        Color.rgb(35, 53, 39), Color.rgb(120, 150, 124));
            }
        }

        private void drawHome(Canvas canvas) {
            drawFrame(canvas);
            card(canvas, 111, 17, 369, 173, Color.rgb(19, 27, 21), Color.rgb(75, 94, 78));
            drawPreview(canvas, 0, 119, 25, 361, 165);
            String[] left = {"🔗", "🌐", "📘", "⚙️", "📊", "🧰"};
            String[] right = {"❌", "⏱️", "📷", "⬇️", "⏸️", "⏪"};
            for (int i = 0; i < left.length; i++) {
                float y = 18 + i * 27;
                button(canvas, 19, y, left[i]);
                button(canvas, 433, y, right[i]);
            }
            arrow(canvas, 82, 34, 109, 34, "1");
            arrow(canvas, 398, 59, 370, 59, "2");
            arrow(canvas, 398, 145, 370, 145, "3");
            text(canvas, "COLUNA ESQUERDA", 52, 180, 8.5f, Color.rgb(185, 205, 188), true);
            text(canvas, "COLUNA DIREITA", 365, 180, 8.5f, Color.rgb(185, 205, 188), true);
        }

        private void drawMusic(Canvas canvas) {
            drawFrame(canvas);
            text(canvas, "CONTROLES DE ÁUDIO", 18, 23, 13f, Color.WHITE, true);
            button(canvas, 24, 43, "⏱️");
            button(canvas, 24, 79, "⏸️");
            button(canvas, 24, 115, "⏪");
            card(canvas, 100, 39, 457, 152, Color.rgb(20, 31, 23), Color.rgb(91, 122, 96));
            text(canvas, "📊 PROGRESSO DA MÚSICA", 116, 61, 13f, Color.WHITE, true);
            text(canvas, "01:24 / 03:40", 116, 88, 12f, Color.rgb(228, 239, 229), true);
            text(canvas, "REPETE EM 02:16", 330, 88, 11f, Color.rgb(146, 226, 157), true);
            card(canvas, 116, 104, 440, 115, Color.rgb(54, 67, 57), Color.rgb(54, 67, 57));
            card(canvas, 116, 104, 240, 115, Color.rgb(102, 211, 129), Color.rgb(102, 211, 129));
            text(canvas, "A barra acompanha o player ativo", 116, 139, 10f, Color.rgb(194, 210, 197), false);
            arrow(canvas, 75, 55, 100, 55, "1");
            arrow(canvas, 75, 91, 100, 91, "2");
            arrow(canvas, 75, 127, 100, 127, "3");
            arrow(canvas, 410, 30, 410, 40, "4");
        }

        private void drawImages(Canvas canvas) {
            drawFrame(canvas);
            text(canvas, "ESCOLHA UMA ARTE PARA A TELA INICIAL", 15, 22, 13f, Color.WHITE, true);
            String[] labels = {"ORIGINAL", "BRAÇOS", "CLOSE-UP", "FUNDO PRETO"};
            for (int i = 0; i < 4; i++) {
                float x = 14 + i * 116;
                card(canvas, x, 38, x + 106, 157, Color.rgb(20, 28, 22),
                        Color.rgb(119, 148, 123));
                drawPreview(canvas, i, x + 5, 43, x + 101, 124);
                text(canvas, labels[i], x + 7, 143, 8.5f, Color.WHITE, true);
            }
            stroke(Color.RED, 2.8f);
            canvas.drawRect(17, 41, 111, 126, paint);
            text(canvas, "📷 OPÇÃO EXTRA: SALVAR COM MOLDURA VERMELHA",
                    18, 178, 9f, Color.rgb(255, 92, 92), true);
            arrow(canvas, 465, 27, 430, 42, "1");
        }

        private void drawDownloads(Canvas canvas) {
            drawFrame(canvas);
            card(canvas, 75, 15, 408, 176, Color.rgb(20, 29, 23), Color.rgb(96, 126, 101));
            text(canvas, "⬇ BAIXAR ÁUDIO E VÍDEO", 94, 38, 14f, Color.WHITE, true);
            String[] rows = {
                    "🧠 DOWNLOAD INTELIGENTE",
                    "🖼️ IMAGEM · ÁUDIO · VÍDEO ATUAIS",
                    "🎵 ÁUDIO ORIGINAL / INVERTIDO",
                    "🎬 4 VÍDEOS TRADICIONAIS",
                    "🎛️ PERSONALIZAR VÍDEO"
            };
            for (int i = 0; i < rows.length; i++) {
                float y = 49 + i * 29;
                card(canvas, 91, y, 392, y + 24, Color.rgb(35, 49, 39),
                        Color.rgb(87, 115, 92));
                text(canvas, rows[i], 103, y + 16, 10.5f, Color.WHITE, true);
            }
            button(canvas, 22, 75, "⬇️");
            arrow(canvas, 60, 88, 91, 88, "1");
            arrow(canvas, 432, 145, 392, 145, "2");
        }

        private void drawTools(Canvas canvas) {
            drawFrame(canvas);
            button(canvas, 22, 76, "🧰");
            arrow(canvas, 65, 89, 125, 89, "1");
            card(canvas, 124, 23, 459, 166, Color.rgb(20, 29, 23), Color.rgb(93, 124, 98));
            text(canvas, "🧰 FERRAMENTAS", 143, 47, 15f, Color.WHITE, true);
            card(canvas, 143, 58, 440, 100, Color.rgb(47, 68, 51), Color.rgb(138, 190, 144));
            text(canvas, "🎨 TROCAR CORES", 160, 82, 12f, Color.WHITE, true);
            card(canvas, 143, 108, 440, 151, Color.rgb(47, 68, 51), Color.rgb(138, 190, 144));
            text(canvas, "🖼️ TROCAR IMAGEM", 160, 134, 12f, Color.WHITE, true);
            arrow(canvas, 350, 157, 350, 151, "2");
        }

        private void drawBrowser(Canvas canvas) {
            drawFrame(canvas);
            card(canvas, 17, 17, 463, 174, Color.rgb(17, 24, 19), Color.rgb(83, 109, 88));
            String[] controls = {"‹", "›", "⌂", "↓", "↻", "×"};
            for (int i = 0; i < controls.length; i++) button(canvas, 27 + i * 37, 25, controls[i]);
            card(canvas, 28, 63, 451, 94, Color.rgb(43, 56, 46), Color.rgb(103, 132, 108));
            text(canvas, "Pesquisar ou digitar endereço", 44, 82, 11f,
                    Color.rgb(205, 218, 207), false);
            card(canvas, 28, 103, 451, 162, Color.rgb(29, 39, 31), Color.rgb(70, 91, 73));
            text(canvas, "PÁGINA ABERTA AQUI", 46, 131, 13f, Color.WHITE, true);
            text(canvas, "↓ abre a lista de downloads", 46, 151, 10f,
                    Color.rgb(176, 200, 180), false);
            arrow(canvas, 192, 18, 192, 30, "1");
            arrow(canvas, 190, 96, 190, 103, "2");
        }

        private void drawTv(Canvas canvas) {
            drawFrame(canvas);
            card(canvas, 24, 20, 310, 168, Color.rgb(20, 29, 23), Color.rgb(105, 136, 110));
            text(canvas, "BITTERGIGGLE NA TV", 42, 44, 13f, Color.WHITE, true);
            text(canvas, "Botões com foco destacado", 42, 71, 11f,
                    Color.rgb(185, 205, 189), false);
            card(canvas, 43, 91, 289, 146, Color.rgb(39, 55, 43), Color.rgb(111, 151, 117));
            text(canvas, "←  ↑  ↓  →", 77, 121, 18f, Color.WHITE, true);
            text(canvas, "OK / ENTER", 113, 139, 10f, Color.rgb(160, 231, 169), true);
            card(canvas, 348, 32, 456, 158, Color.rgb(20, 29, 23), Color.rgb(105, 136, 110));
            text(canvas, "CONTROLE", 364, 54, 11f, Color.WHITE, true);
            text(canvas, "↑", 393, 79, 17f, Color.WHITE, true);
            text(canvas, "←  OK  →", 362, 102, 12f, Color.WHITE, true);
            text(canvas, "↓", 394, 125, 17f, Color.WHITE, true);
            text(canvas, "VOLTAR", 377, 146, 9f, Color.rgb(171, 214, 176), true);
            arrow(canvas, 324, 107, 347, 107, "1");
        }

        private void drawSettings(Canvas canvas) {
            drawFrame(canvas);
            button(canvas, 24, 74, "⚙️");
            arrow(canvas, 66, 87, 104, 87, "1");
            card(canvas, 104, 20, 456, 168, Color.rgb(20, 29, 23), Color.rgb(96, 126, 101));
            text(canvas, "⚙️ CONFIGURAÇÕES", 122, 45, 14f, Color.WHITE, true);
            text(canvas, "Imagem junto com ⏪:", 122, 76, 12f,
                    Color.rgb(217, 231, 219), false);
            card(canvas, 122, 91, 430, 125, Color.rgb(45, 68, 50), Color.rgb(129, 185, 136));
            text(canvas, "LIGADO / DESLIGADO", 140, 113, 12f, Color.WHITE, true);
            text(canvas, "Deslize para ver todas as opções.", 122, 149, 10.5f,
                    Color.rgb(184, 204, 187), false);
            arrow(canvas, 430, 85, 430, 91, "2");
        }

        @Override
        protected void onDraw(Canvas canvas) {
            super.onDraw(canvas);
            float sx = getWidth() / DESIGN_WIDTH;
            float sy = getHeight() / DESIGN_HEIGHT;
            canvas.save();
            canvas.scale(sx, sy);
            fill(Color.rgb(8, 12, 9));
            canvas.drawRoundRect(0, 0, DESIGN_WIDTH, DESIGN_HEIGHT, 11f, 11f, paint);
            stroke(Color.rgb(82, 111, 87), 1.2f);
            canvas.drawRoundRect(0.6f, 0.6f, DESIGN_WIDTH - 0.6f,
                    DESIGN_HEIGHT - 0.6f, 11f, 11f, paint);
            switch (section) {
                case 1: drawMusic(canvas); break;
                case 2: drawImages(canvas); break;
                case 3: drawDownloads(canvas); break;
                case 4: drawTools(canvas); break;
                case 5: drawBrowser(canvas); break;
                case 6: drawTv(canvas); break;
                case 7: drawSettings(canvas); break;
                case 0:
                default: drawHome(canvas); break;
            }
            canvas.restore();
        }

        @Override
        protected void onDetachedFromWindow() {
            for (Bitmap bitmap : artworkPreviews) {
                if (bitmap != null && !bitmap.isRecycled()) bitmap.recycle();
            }
            super.onDetachedFromWindow();
        }
    }

    private void showCreatorTutorial() {
        if (rootLayout == null || isClosing || creatorTutorialOverlay != null) return;
        FrameLayout overlay = new FrameLayout(this);
        overlay.setBackgroundColor(Color.argb(220, 0, 0, 0));
        overlay.setClickable(true);
        overlay.setFocusable(true);
        overlay.setOnClickListener(view -> { });

        LinearLayout panel = new LinearLayout(this);
        panel.setOrientation(LinearLayout.VERTICAL);
        panel.setPadding(dp(12), dp(8), dp(12), dp(9));
        GradientDrawable panelBackground = new GradientDrawable(
                GradientDrawable.Orientation.TOP_BOTTOM,
                new int[]{Color.rgb(35, 49, 39), Color.rgb(12, 19, 14)});
        panelBackground.setCornerRadius(dp(13));
        panelBackground.setStroke(Math.max(1, dp(1)), Color.argb(170, 220, 235, 222));
        panel.setBackground(panelBackground);
        panel.setElevation(dp(16));
        panel.setClickable(true);
        panel.setOnClickListener(view -> { /* consume taps inside the tutorial */ });

        LinearLayout header = new LinearLayout(this);
        header.setOrientation(LinearLayout.HORIZONTAL);
        header.setGravity(Gravity.CENTER_VERTICAL);
        TextView title = new TextView(this);
        title.setText("📘 Tutorial do Bittergiggle");
        title.setTextColor(Color.WHITE);
        title.setTextSize(TypedValue.COMPLEX_UNIT_SP, 17);
        title.setTypeface(Typeface.DEFAULT_BOLD);
        title.setIncludeFontPadding(false);
        header.addView(title, new LinearLayout.LayoutParams(0, dp(40), 1f));

        Button close = createMediaButton("×", "Fechar tutorial");
        close.setTextSize(TypedValue.COMPLEX_UNIT_SP, 20);
        header.addView(close, new LinearLayout.LayoutParams(dp(38), dp(38)));
        close.setOnClickListener(view -> dismissCreatorTutorial());
        panel.addView(header);

        HorizontalScrollView tabsScroll = new HorizontalScrollView(this);
        tabsScroll.setHorizontalScrollBarEnabled(false);
        tabsScroll.setFillViewport(false);
        tabsScroll.setOverScrollMode(View.OVER_SCROLL_NEVER);
        creatorTutorialTabs = new LinearLayout(this);
        creatorTutorialTabs.setOrientation(LinearLayout.HORIZONTAL);
        String[] tabLabels = {"🏠 Início", "🎵 Música", "🖼️ Imagens", "⬇️ Downloads",
                "🧰 Ferramentas", "🌐 Web", "📺 TV", "⚙️ Config.", "🆕 Atualizações"};
        for (int i = 0; i < tabLabels.length; i++) {
            final int section = i;
            TextView tab = new TextView(this);
            tab.setText(tabLabels[i]);
            tab.setTextSize(TypedValue.COMPLEX_UNIT_SP, 10);
            tab.setGravity(Gravity.CENTER);
            tab.setSingleLine(true);
            tab.setPadding(dp(10), 0, dp(10), 0);
            tab.setFocusable(true);
            tab.setClickable(true);
            tab.setContentDescription("Abrir parte " + (i + 1) + ": "
                    + CREATOR_TUTORIAL_SECTION_NAMES[i]);
            styleCreatorTutorialTab(tab, i == 0);
            LinearLayout.LayoutParams tabParams = new LinearLayout.LayoutParams(
                    ViewGroup.LayoutParams.WRAP_CONTENT, dp(34));
            tabParams.setMarginEnd(dp(5));
            creatorTutorialTabs.addView(tab, tabParams);
            tab.setOnClickListener(view -> showCreatorTutorialSection(section));
        }
        tabsScroll.addView(creatorTutorialTabs, new HorizontalScrollView.LayoutParams(
                HorizontalScrollView.LayoutParams.WRAP_CONTENT,
                HorizontalScrollView.LayoutParams.MATCH_PARENT));
        LinearLayout.LayoutParams tabsParams = new LinearLayout.LayoutParams(
                LinearLayout.LayoutParams.MATCH_PARENT, dp(38));
        tabsParams.topMargin = dp(3);
        panel.addView(tabsScroll, tabsParams);

        creatorTutorialScroll = new ScrollView(this);
        creatorTutorialScroll.setFillViewport(false);
        creatorTutorialScroll.setVerticalScrollBarEnabled(false);
        creatorTutorialPageContent = new LinearLayout(this);
        creatorTutorialPageContent.setOrientation(LinearLayout.VERTICAL);
        creatorTutorialPageContent.setPadding(dp(2), dp(2), dp(2), dp(3));
        creatorTutorialScroll.addView(creatorTutorialPageContent, new ScrollView.LayoutParams(
                ScrollView.LayoutParams.MATCH_PARENT, ScrollView.LayoutParams.WRAP_CONTENT));
        panel.addView(creatorTutorialScroll, new LinearLayout.LayoutParams(
                LinearLayout.LayoutParams.MATCH_PARENT, 0, 1f));

        LinearLayout footer = new LinearLayout(this);
        footer.setOrientation(LinearLayout.HORIZONTAL);
        footer.setGravity(Gravity.CENTER_VERTICAL);
        footer.setPadding(0, dp(5), 0, 0);

        creatorTutorialPreviousButton = createMediaButton("‹ ANTERIOR", "Parte anterior do tutorial");
        creatorTutorialPreviousButton.setTextSize(TypedValue.COMPLEX_UNIT_SP, 10);
        footer.addView(creatorTutorialPreviousButton,
                new LinearLayout.LayoutParams(0, dp(38), 1f));
        creatorTutorialPreviousButton.setOnClickListener(view ->
                showCreatorTutorialSection(creatorTutorialSectionIndex - 1));

        creatorTutorialPageIndicator = new TextView(this);
        creatorTutorialPageIndicator.setTextColor(Color.rgb(190, 211, 194));
        creatorTutorialPageIndicator.setTextSize(TypedValue.COMPLEX_UNIT_SP, 11);
        creatorTutorialPageIndicator.setTypeface(Typeface.DEFAULT_BOLD);
        creatorTutorialPageIndicator.setGravity(Gravity.CENTER);
        footer.addView(creatorTutorialPageIndicator,
                new LinearLayout.LayoutParams(dp(50), dp(38)));

        creatorTutorialNextButton = createMediaButton("PRÓXIMA ›", "Próxima parte do tutorial");
        creatorTutorialNextButton.setTextSize(TypedValue.COMPLEX_UNIT_SP, 10);
        footer.addView(creatorTutorialNextButton,
                new LinearLayout.LayoutParams(0, dp(38), 1f));
        creatorTutorialNextButton.setOnClickListener(view ->
                showCreatorTutorialSection(creatorTutorialSectionIndex + 1));
        panel.addView(footer);

        int width = Math.min(dp(560), Math.max(dp(275), rootLayout.getWidth() - dp(22)));
        int height = Math.max(dp(220), Math.min(dp(620), rootLayout.getHeight() - dp(20)));
        overlay.addView(panel, new FrameLayout.LayoutParams(width, height, Gravity.CENTER));
        creatorTutorialOverlay = overlay;
        rootLayout.addView(overlay, new FrameLayout.LayoutParams(
                FrameLayout.LayoutParams.MATCH_PARENT, FrameLayout.LayoutParams.MATCH_PARENT));
        showCreatorTutorialSection(0);
        requestTelevisionFocus(creatorTutorialTabs.getChildAt(0));
    }

    private void dismissCreatorTutorial() {
        if (creatorTutorialOverlay != null) {
            if (rootLayout != null && creatorTutorialOverlay.getParent() == rootLayout) {
                rootLayout.removeView(creatorTutorialOverlay);
            }
            creatorTutorialOverlay = null;
        }
        creatorTutorialTabs = null;
        creatorTutorialPageContent = null;
        creatorTutorialScroll = null;
        creatorTutorialPageIndicator = null;
        creatorTutorialPreviousButton = null;
        creatorTutorialNextButton = null;
        requestTelevisionFocus(tutorialButton);
    }

    private void navigateCreatorBrowserAddress() {
        if (creatorWebView == null || creatorWebAddress == null) return;
        String requested = creatorWebAddress.getText().toString().trim();
        if (requested.isEmpty()) return;

        String target;
        if (requested.startsWith("https://") || requested.startsWith("http://")) {
            target = requested;
        } else if (requested.contains("://")) {

            return;
        } else if (requested.contains(".") && !requested.matches(".*\\s+.*")) {
            target = "https://" + requested;
        } else {
            try {
                target = "https://www.google.com/search?q="
                        + URLEncoder.encode(requested, "UTF-8");
            } catch (Exception exception) {

                return;
            }
        }

        InputMethodManager keyboard =
                (InputMethodManager) getSystemService(INPUT_METHOD_SERVICE);
        if (keyboard != null) {
            keyboard.hideSoftInputFromWindow(creatorWebAddress.getWindowToken(), 0);
        }
        creatorWebAddress.clearFocus();
        creatorWebView.loadUrl(target);
    }

    private void updateCreatorBrowserNavigation() {
        if (creatorWebView == null) return;
        boolean canGoBack = creatorWebView.canGoBack();
        boolean canGoForward = creatorWebView.canGoForward();
        if (creatorWebBackButton != null) {
            creatorWebBackButton.setEnabled(canGoBack);
            creatorWebBackButton.setAlpha(canGoBack ? 1f : 0.42f);
        }
        if (creatorWebForwardButton != null) {
            creatorWebForwardButton.setEnabled(canGoForward);
            creatorWebForwardButton.setAlpha(canGoForward ? 1f : 0.42f);
        }
    }

    private void closeCreatorBrowser() {
        closeCreatorBrowser(true);
    }

    private void closeCreatorBrowser(boolean clearPageBeforeDestroy) {
        dismissCreatorTutorial();
        dismissCreatorImageDownloadDialog();
        dismissCreatorDownloadPanel();
        dismissCreatorMediaViewer(false);
        WebView old = creatorWebView;
        creatorWebView = null;
        creatorWebAddress = null;
        creatorWebBackButton = null;
        creatorWebForwardButton = null;
        creatorWebProgress = null;
        creatorWebTitle = null;
        creatorWebDownloadsButton = null;
        creatorWebDownloadsIcon = null;
        creatorWebDownloadsProgress = null;
        if (creatorBrowserOverlay != null) {
            if (rootLayout != null && creatorBrowserOverlay.getParent() == rootLayout) {
                rootLayout.removeView(creatorBrowserOverlay);
            }
            creatorBrowserOverlay = null;
        }
        requestTelevisionFocus(browserButton);
        if (old != null) {
            old.stopLoading();
            if (clearPageBeforeDestroy) old.loadUrl("about:blank");
            old.setWebChromeClient(null);
            old.setWebViewClient(new WebViewClient());
            old.destroy();
        }
    }

    private void requestCreatorWebDownload(
            String url, String userAgent, String disposition, String mimeType
    ) {
        requestCreatorWebDownload(url, userAgent, disposition, mimeType, null);
    }

    private void requestCreatorWebDownload(
            String url, String userAgent, String disposition, String mimeType,
            String suggestedFilename
    ) {
        if (url == null || !url.toLowerCase(Locale.ROOT).startsWith("https://")) {

            return;
        }
        pendingDownloadUrl = url;
        pendingDownloadUserAgent = userAgent;
        pendingDownloadDisposition = disposition;
        pendingDownloadMimeType = mimeType;
        pendingDownloadFilename = suggestedFilename;
        if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.M
                && Build.VERSION.SDK_INT <= Build.VERSION_CODES.P
                && checkSelfPermission(Manifest.permission.WRITE_EXTERNAL_STORAGE)
                != PackageManager.PERMISSION_GRANTED) {
            pendingMediaAction = ACTION_DOWNLOAD_WEB_FILE;
            showLegacyStoragePermissionExplanation(ACTION_DOWNLOAD_WEB_FILE);
            return;
        }
        startCreatorWebDownload();
    }

    private void startCreatorWebDownload() {
        if (pendingDownloadUrl == null) return;
        try {
            String filename = pendingDownloadFilename != null
                    && !pendingDownloadFilename.trim().isEmpty()
                    ? pendingDownloadFilename
                    : URLUtil.guessFileName(
                            pendingDownloadUrl, pendingDownloadDisposition, pendingDownloadMimeType
                    );
            // Some image CDNs return a URL whose last segment is only ".png"
            // (or another extension). Never expose that as the saved filename.
            if (filename == null || filename.trim().isEmpty()
                    || filename.trim().startsWith(".")) {
                String extension = pendingDownloadMimeType == null
                        ? null
                        : MimeTypeMap.getSingleton().getExtensionFromMimeType(
                                pendingDownloadMimeType.toLowerCase(Locale.ROOT));
                if (extension == null || extension.trim().isEmpty()) {
                    extension = MimeTypeMap.getFileExtensionFromUrl(pendingDownloadUrl);
                }
                if (extension == null || extension.trim().isEmpty()) extension = "bin";
                String prefix = pendingDownloadMimeType != null
                        && pendingDownloadMimeType.toLowerCase(Locale.ROOT).startsWith("image/")
                        ? "imagem-" : "arquivo-";
                filename = prefix + new SimpleDateFormat(
                        "yyyyMMdd-HHmmss-SSS", Locale.ROOT
                ).format(new Date()) + "." + extension;
            }
            DownloadManager manager = (DownloadManager) getSystemService(DOWNLOAD_SERVICE);
            if (manager == null) throw new IOException("Gerenciador de downloads indisponível.");

            DownloadManager.Request request = new DownloadManager.Request(Uri.parse(pendingDownloadUrl));
            request.setTitle(filename);
            request.setDescription("Download iniciado pelo navegador do Bittergiggle.");
            request.setNotificationVisibility(DownloadManager.Request.VISIBILITY_VISIBLE_NOTIFY_COMPLETED);
            request.setAllowedOverMetered(true);
            request.setAllowedOverRoaming(false);
            if (pendingDownloadUserAgent != null && !pendingDownloadUserAgent.isEmpty()) {
                request.addRequestHeader("User-Agent", pendingDownloadUserAgent);
            }
            String cookie = CookieManager.getInstance().getCookie(pendingDownloadUrl);
            if (cookie != null && !cookie.isEmpty()) request.addRequestHeader("Cookie", cookie);
            String referer = creatorWebView != null ? creatorWebView.getUrl() : null;
            if (referer != null && referer.startsWith("https://")) {
                request.addRequestHeader("Referer", referer);
            }
            // DownloadManager creates Downloads/BG Download on the first save.
            // Android 10+ does not need broad storage access for this public folder.
            request.setDestinationInExternalPublicDir(
                    Environment.DIRECTORY_DOWNLOADS, "BG Download/" + filename);
            if (pendingDownloadMimeType != null && !pendingDownloadMimeType.trim().isEmpty()) {
                request.setMimeType(pendingDownloadMimeType);
            }
            request.allowScanningByMediaScanner();
            long downloadId = manager.enqueue(request);
            creatorDownloads.put(downloadId, new CreatorDownloadItem(downloadId, filename));
            while (creatorDownloads.size() > MAX_TRACKED_CREATOR_DOWNLOADS) {
                Long oldestId = creatorDownloads.keySet().iterator().next();
                creatorDownloads.remove(oldestId);
            }
            updateCreatorDownloadStatuses();
            creatorDownloadHandler.removeCallbacks(creatorDownloadPoller);
            if (hasActiveCreatorDownloads()) {
                creatorDownloadHandler.postDelayed(creatorDownloadPoller, 300L);
            }

        } catch (Exception error) {
            android.util.Log.e("Bittergiggle", "Falha ao iniciar download pelo WebView.", error);

        } finally {
            pendingDownloadUrl = null;
            pendingDownloadUserAgent = null;
            pendingDownloadDisposition = null;
            pendingDownloadMimeType = null;
            pendingDownloadFilename = null;
        }
    }

    private void showCreatorImageDownloadDialog(String imageUrl) {
        if (imageUrl == null || imageUrl.trim().isEmpty()
                || creatorImageDownloadOverlay != null || rootLayout == null) return;
        if (!imageUrl.toLowerCase(Locale.ROOT).startsWith("https://")) {

            return;
        }

        String extension = MimeTypeMap.getFileExtensionFromUrl(imageUrl);
        String imageMimeType = extension == null || extension.isEmpty()
                ? "image/jpeg"
                : MimeTypeMap.getSingleton().getMimeTypeFromExtension(
                        extension.toLowerCase(Locale.ROOT));
        if (imageMimeType == null) imageMimeType = "image/jpeg";
        final String finalMimeType = imageMimeType;

        String filename = URLUtil.guessFileName(imageUrl, null, finalMimeType);
        if (filename == null || filename.trim().isEmpty() || filename.trim().startsWith(".")) {
            String extensionForName = MimeTypeMap.getSingleton()
                    .getExtensionFromMimeType(finalMimeType);
            if (extensionForName == null || extensionForName.trim().isEmpty()) {
                extensionForName = "jpg";
            }
            filename = "imagem-" + new SimpleDateFormat(
                    "yyyyMMdd-HHmmss-SSS", Locale.ROOT
            ).format(new Date()) + "." + extensionForName;
        }
        final String displayFilename = filename;
        final String displayUrl = imageUrl;

        FrameLayout overlay = new FrameLayout(this);
        overlay.setBackgroundColor(Color.argb(205, 0, 0, 0));
        overlay.setClickable(true);
        overlay.setFocusable(true);
        overlay.setOnClickListener(view -> { });

        LinearLayout panel = new LinearLayout(this);
        panel.setOrientation(LinearLayout.VERTICAL);
        panel.setPadding(dp(14), dp(10), dp(14), dp(10));
        panel.setClickable(true);
        panel.setFocusable(true);
        panel.setElevation(dp(16));
        panel.setOnClickListener(view -> { /* keep taps inside the panel */ });

        GradientDrawable panelBackground = new GradientDrawable(
                GradientDrawable.Orientation.TOP_BOTTOM,
                new int[]{Color.rgb(35, 49, 39), Color.rgb(12, 19, 14)}
        );
        panelBackground.setCornerRadius(dp(14));
        panelBackground.setStroke(Math.max(1, dp(1)), Color.argb(170, 220, 235, 222));
        panel.setBackground(panelBackground);

        LinearLayout header = new LinearLayout(this);
        header.setOrientation(LinearLayout.HORIZONTAL);
        header.setGravity(Gravity.CENTER_VERTICAL);
        TextView title = new TextView(this);
        title.setText("BAIXAR IMAGEM");
        title.setTextColor(Color.WHITE);
        title.setTextSize(TypedValue.COMPLEX_UNIT_SP, 18);
        title.setTypeface(Typeface.DEFAULT_BOLD);
        title.setIncludeFontPadding(false);
        header.addView(title, new LinearLayout.LayoutParams(0, dp(36), 1f));

        Button close = createMediaButton("×", "Fechar sem baixar");
        close.setTextSize(TypedValue.COMPLEX_UNIT_SP, 20);
        header.addView(close, new LinearLayout.LayoutParams(dp(42), dp(42)));
        close.setOnClickListener(view -> dismissCreatorImageDownloadDialog());
        panel.addView(header);

        LinearLayout details = new LinearLayout(this);
        details.setOrientation(LinearLayout.HORIZONTAL);
        details.setGravity(Gravity.CENTER_VERTICAL);
        LinearLayout.LayoutParams detailsParams = new LinearLayout.LayoutParams(
                LinearLayout.LayoutParams.MATCH_PARENT, LinearLayout.LayoutParams.WRAP_CONTENT
        );
        detailsParams.topMargin = dp(9);
        panel.addView(details, detailsParams);

        FrameLayout previewFrame = new FrameLayout(this);
        previewFrame.setBackgroundColor(Color.rgb(20, 29, 23));
        previewFrame.setForegroundGravity(Gravity.CENTER);
        details.addView(previewFrame, new LinearLayout.LayoutParams(dp(96), dp(76)));

        ImageView preview = new ImageView(this);
        preview.setScaleType(ImageView.ScaleType.FIT_CENTER);
        preview.setContentDescription("Prévia da imagem que será salva");
        previewFrame.addView(preview, new FrameLayout.LayoutParams(
                FrameLayout.LayoutParams.MATCH_PARENT, FrameLayout.LayoutParams.MATCH_PARENT
        ));
        creatorImagePreview = preview;

        TextView placeholder = new TextView(this);
        placeholder.setText("🖼");
        placeholder.setTextSize(TypedValue.COMPLEX_UNIT_SP, 32);
        placeholder.setTextColor(Color.WHITE);
        placeholder.setGravity(Gravity.CENTER);
        previewFrame.addView(placeholder, new FrameLayout.LayoutParams(
                FrameLayout.LayoutParams.MATCH_PARENT, FrameLayout.LayoutParams.MATCH_PARENT
        ));

        LinearLayout fileInfo = new LinearLayout(this);
        fileInfo.setOrientation(LinearLayout.VERTICAL);
        fileInfo.setGravity(Gravity.CENTER_VERTICAL);
        fileInfo.setPadding(dp(12), 0, 0, 0);
        details.addView(fileInfo, new LinearLayout.LayoutParams(
                0, LinearLayout.LayoutParams.WRAP_CONTENT, 1f
        ));

        TextView filenameLabel = new TextView(this);
        filenameLabel.setText(displayFilename);
        filenameLabel.setTextColor(Color.WHITE);
        filenameLabel.setTextSize(TypedValue.COMPLEX_UNIT_SP, 13);
        filenameLabel.setTypeface(Typeface.DEFAULT_BOLD);
        filenameLabel.setMaxLines(3);
        filenameLabel.setEllipsize(android.text.TextUtils.TruncateAt.MIDDLE);
        fileInfo.addView(filenameLabel);

        TextView folderLabel = new TextView(this);
        folderLabel.setText("Salvar em");
        folderLabel.setTextColor(Color.rgb(189, 204, 192));
        folderLabel.setTextSize(TypedValue.COMPLEX_UNIT_SP, 11);
        LinearLayout.LayoutParams folderParams = new LinearLayout.LayoutParams(
                LinearLayout.LayoutParams.MATCH_PARENT, LinearLayout.LayoutParams.WRAP_CONTENT
        );
        folderParams.topMargin = dp(9);
        fileInfo.addView(folderLabel, folderParams);

        TextView folderPath = new TextView(this);
        folderPath.setText("Downloads/BG Download");
        folderPath.setTextColor(Color.WHITE);
        folderPath.setTextSize(TypedValue.COMPLEX_UNIT_SP, 12);
        folderPath.setTypeface(Typeface.DEFAULT_BOLD);
        LinearLayout.LayoutParams pathParams = new LinearLayout.LayoutParams(
                LinearLayout.LayoutParams.MATCH_PARENT, LinearLayout.LayoutParams.WRAP_CONTENT
        );
        pathParams.topMargin = dp(2);
        fileInfo.addView(folderPath, pathParams);

        TextView hint = new TextView(this);
        hint.setText("A imagem será baixada diretamente para essa pasta.");
        hint.setTextColor(Color.rgb(190, 204, 193));
        hint.setTextSize(TypedValue.COMPLEX_UNIT_SP, 12);
        hint.setGravity(Gravity.CENTER_VERTICAL);
        LinearLayout.LayoutParams hintParams = new LinearLayout.LayoutParams(
                LinearLayout.LayoutParams.MATCH_PARENT, LinearLayout.LayoutParams.WRAP_CONTENT
        );
        hintParams.topMargin = dp(9);
        panel.addView(hint, hintParams);

        Button save = new Button(this);
        save.setText("⬇  SALVAR IMAGEM");
        save.setTextColor(Color.WHITE);
        save.setTextSize(TypedValue.COMPLEX_UNIT_SP, 16);
        save.setTypeface(Typeface.DEFAULT_BOLD);
        save.setAllCaps(false);
        save.setGravity(Gravity.CENTER);
        save.setIncludeFontPadding(false);
        save.setMinHeight(dp(52));
        save.setMinimumHeight(dp(52));
        save.setPadding(dp(12), dp(8), dp(12), dp(8));
        GradientDrawable saveBackground = new GradientDrawable();
        saveBackground.setColor(Color.rgb(43, 130, 75));
        saveBackground.setCornerRadius(dp(9));
        saveBackground.setStroke(Math.max(1, dp(1)), Color.rgb(115, 205, 145));
        save.setBackground(saveBackground);
        LinearLayout.LayoutParams saveParams = new LinearLayout.LayoutParams(
                LinearLayout.LayoutParams.MATCH_PARENT, dp(52)
        );
        saveParams.topMargin = dp(10);
        panel.addView(save, saveParams);
        save.setOnClickListener(view -> {
            String userAgent = creatorWebView != null
                    ? creatorWebView.getSettings().getUserAgentString() : null;
            dismissCreatorImageDownloadDialog();
            requestCreatorWebDownload(displayUrl, userAgent, null, finalMimeType, displayFilename);
        });

        int panelWidth = Math.min(dp(480), Math.max(dp(270), rootLayout.getWidth() - dp(32)));
        overlay.addView(panel, new FrameLayout.LayoutParams(
                panelWidth, FrameLayout.LayoutParams.WRAP_CONTENT, Gravity.CENTER
        ));
        creatorImageDownloadOverlay = overlay;
        rootLayout.addView(overlay, new FrameLayout.LayoutParams(
                FrameLayout.LayoutParams.MATCH_PARENT, FrameLayout.LayoutParams.MATCH_PARENT
        ));
        loadCreatorImagePreview(displayUrl, preview, placeholder);
    }

    private void loadCreatorImagePreview(
            String imageUrl, ImageView preview, TextView placeholder
    ) {
        final String userAgent = creatorWebView != null
                ? creatorWebView.getSettings().getUserAgentString() : "";
        final String cookie = CookieManager.getInstance().getCookie(imageUrl);
        final String referer = creatorWebView != null ? creatorWebView.getUrl() : null;

        Thread previewLoader = new Thread(() -> {
            HttpURLConnection connection = null;
            Bitmap bitmap = null;
            try {
                connection = (HttpURLConnection) new URL(imageUrl).openConnection();
                connection.setConnectTimeout(9000);
                connection.setReadTimeout(12000);
                connection.setInstanceFollowRedirects(true);
                connection.setRequestProperty("User-Agent", userAgent);
                if (cookie != null && !cookie.isEmpty()) {
                    connection.setRequestProperty("Cookie", cookie);
                }
                if (referer != null && referer.startsWith("https://")) {
                    connection.setRequestProperty("Referer", referer);
                }
                int responseCode = connection.getResponseCode();
                if (responseCode >= 200 && responseCode < 300) {
                    android.graphics.BitmapFactory.Options options =
                            new android.graphics.BitmapFactory.Options();
                    options.inSampleSize = 4;
                    try (InputStream input = connection.getInputStream()) {
                        bitmap = BitmapFactory.decodeStream(input, null, options);
                    }
                }
            } catch (Exception error) {
                android.util.Log.w("Bittergiggle", "Não foi possível carregar a prévia da imagem.", error);
            } finally {
                if (connection != null) connection.disconnect();
            }

            final Bitmap loadedBitmap = bitmap;
            creatorDownloadHandler.post(() -> {
                if (creatorImageDownloadOverlay != null && creatorImagePreview == preview
                        && loadedBitmap != null) {
                    preview.setImageBitmap(loadedBitmap);
                    placeholder.setVisibility(View.GONE);
                } else if (loadedBitmap != null && !loadedBitmap.isRecycled()) {
                    loadedBitmap.recycle();
                }
            });
        }, "Bittergiggle-ImagePreview");
        previewLoader.setDaemon(true);
        previewLoader.start();
    }

    private void dismissCreatorImageDownloadDialog() {
        if (creatorImageDownloadOverlay != null) {
            if (rootLayout != null && creatorImageDownloadOverlay.getParent() == rootLayout) {
                rootLayout.removeView(creatorImageDownloadOverlay);
            }
            creatorImageDownloadOverlay = null;
            creatorImagePreview = null;
        }
    }

    private String getCreatorDownloadMimeType(CreatorDownloadItem item) {
        DownloadManager manager = (DownloadManager) getSystemService(DOWNLOAD_SERVICE);
        String mime = null;
        if (manager != null) {
            try {
                mime = manager.getMimeTypeForDownloadedFile(item.id);
            } catch (Exception ignored) { }
        }
        if (item.filename != null && item.filename.toLowerCase(Locale.ROOT).endsWith(".apk")) {
            return "application/vnd.android.package-archive";
        }
        if (mime == null || mime.trim().isEmpty()
                || "application/octet-stream".equalsIgnoreCase(mime)) {
            String extension = MimeTypeMap.getFileExtensionFromUrl(item.filename);
            if (extension != null && !extension.isEmpty()) {
                String mapped = MimeTypeMap.getSingleton().getMimeTypeFromExtension(
                        extension.toLowerCase(Locale.ROOT));
                if (mapped != null) mime = mapped;
            }
        }
        return mime == null || mime.trim().isEmpty() ? "*/*" : mime;
    }

    private Uri getCreatorDownloadContentUri(CreatorDownloadItem item) {
        DownloadManager manager = (DownloadManager) getSystemService(DOWNLOAD_SERVICE);
        Uri downloadedUri = manager != null ? manager.getUriForDownloadedFile(item.id) : null;
        if (downloadedUri != null && "content".equalsIgnoreCase(downloadedUri.getScheme())) {
            return downloadedUri;
        }
        File downloadsRoot = Environment.getExternalStoragePublicDirectory(
                Environment.DIRECTORY_DOWNLOADS);
        File targetFile = new File(new File(downloadsRoot, "BG Download"), item.filename);
        if (targetFile.isFile()) {
            try {
                return FileProvider.getUriForFile(
                        this, getPackageName() + ".fileprovider", targetFile);
            } catch (IllegalArgumentException error) {
                android.util.Log.e("Bittergiggle", "Não foi possível criar URI segura para o download.", error);
            }
        }
        return downloadedUri;
    }

    private boolean isCreatorPreviewableMime(String mime) {
        return mime != null && (mime.startsWith("image/")
                || mime.startsWith("audio/") || mime.startsWith("video/"));
    }

    private void openCreatorDownload(CreatorDownloadItem item) {
        if (item == null || item.status != DownloadManager.STATUS_SUCCESSFUL) {

            return;
        }
        Uri uri = getCreatorDownloadContentUri(item);
        if (uri == null) {

            return;
        }
        String mime = getCreatorDownloadMimeType(item);
        if (mime.startsWith("image/")) {
            showCreatorDownloadImage(uri, item.filename);
        } else if (mime.startsWith("video/")) {
            showCreatorDownloadVideo(uri, item.filename);
        } else if (mime.startsWith("audio/")) {
            showCreatorDownloadAudio(uri, item.filename);
        } else {
            openCreatorDownloadWithExternalApp(uri, mime, item.filename);
        }
    }

    private void shareCreatorDownload(CreatorDownloadItem item) {
        if (item == null || item.status != DownloadManager.STATUS_SUCCESSFUL) {

            return;
        }
        Uri uri = getCreatorDownloadContentUri(item);
        if (uri == null) {

            return;
        }
        String mime = getCreatorDownloadMimeType(item);
        Intent send = new Intent(Intent.ACTION_SEND);
        send.setType(mime);
        send.putExtra(Intent.EXTRA_STREAM, uri);
        send.putExtra(Intent.EXTRA_TITLE, item.filename);
        send.setClipData(ClipData.newUri(getContentResolver(), item.filename, uri));
        send.addFlags(Intent.FLAG_GRANT_READ_URI_PERMISSION);
        try {
            startActivity(Intent.createChooser(send, "Compartilhar arquivo"));
        } catch (Exception error) {
            android.util.Log.e("Bittergiggle", "Não foi possível compartilhar o download.", error);

        }
    }

    private void openCreatorDownloadWithExternalApp(Uri uri, String mime, String filename) {
        boolean isAndroidPackage = filename != null
                && filename.toLowerCase(Locale.ROOT).endsWith(".apk");
        if (isAndroidPackage) {
            mime = "application/vnd.android.package-archive";
            if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.O
                    && !getPackageManager().canRequestPackageInstalls()) {
                Intent permission = new Intent(
                        Settings.ACTION_MANAGE_UNKNOWN_APP_SOURCES,
                        Uri.parse("package:" + getPackageName()));
                try {
                    startActivity(permission);
                } catch (Exception error) {
                    android.util.Log.w("Bittergiggle",
                            "Não foi possível abrir a configuração de instalação de APK.", error);
                }
                return;
            }
        }
        Intent open = new Intent(Intent.ACTION_VIEW);
        open.setDataAndType(uri, mime);
        open.addFlags(Intent.FLAG_GRANT_READ_URI_PERMISSION);
        open.setClipData(ClipData.newUri(getContentResolver(), filename, uri));
        try {
            startActivity(Intent.createChooser(open, "Abrir arquivo com"));
        } catch (Exception error) {
            android.util.Log.w("Bittergiggle", "Nenhum aplicativo abriu o arquivo; oferecendo compartilhamento.", error);
            for (CreatorDownloadItem item : creatorDownloads.values()) {
                if (item.filename.equals(filename)) {
                    shareCreatorDownload(item);
                    return;
                }
            }

        }
    }

    private void addMediaViewerCloseButton(FrameLayout overlay) {
        Button close = createMediaButton("×", "Fechar arquivo e voltar aos downloads");
        FrameLayout.LayoutParams params = new FrameLayout.LayoutParams(
                dp(isTelevisionDevice() ? 60 : 44),
                dp(isTelevisionDevice() ? 60 : 44), Gravity.TOP | Gravity.END);
        params.topMargin = dp(14);
        params.setMarginEnd(dp(14));
        overlay.addView(close, params);
        close.setOnClickListener(view -> dismissCreatorMediaViewer());
        requestTelevisionFocus(close);
    }

    private void showCreatorDownloadImage(Uri uri, String filename) {
        dismissCreatorMediaViewer(false);
        FrameLayout overlay = new FrameLayout(this);
        overlay.setBackgroundColor(Color.BLACK);
        overlay.setFocusable(true);
        ImageView image = new ImageView(this);
        image.setBackgroundColor(Color.BLACK);
        image.setScaleType(ImageView.ScaleType.FIT_CENTER);
        image.setImageURI(uri);
        image.setContentDescription(filename);
        overlay.addView(image, new FrameLayout.LayoutParams(
                FrameLayout.LayoutParams.MATCH_PARENT, FrameLayout.LayoutParams.MATCH_PARENT));
        creatorMediaViewerImage = image;
        addMediaViewerCloseButton(overlay);
        creatorMediaViewerOverlay = overlay;
        rootLayout.addView(overlay, new FrameLayout.LayoutParams(
                FrameLayout.LayoutParams.MATCH_PARENT, FrameLayout.LayoutParams.MATCH_PARENT));
        hideSystemBars();
    }

    private void showCreatorDownloadVideo(Uri uri, String filename) {
        dismissCreatorMediaViewer(false);
        FrameLayout overlay = new FrameLayout(this);
        overlay.setBackgroundColor(Color.BLACK);
        overlay.setFocusable(true);
        VideoView video = new VideoView(this);
        creatorMediaVideoView = video;
        overlay.addView(video, new FrameLayout.LayoutParams(
                FrameLayout.LayoutParams.MATCH_PARENT, FrameLayout.LayoutParams.MATCH_PARENT));
        MediaController controls = new MediaController(this);
        controls.setAnchorView(video);
        video.setMediaController(controls);
        video.setOnPreparedListener(mediaPlayer -> {
            resumeDownloadedMediaAfterPause = false;
            video.start();
        });
        video.setOnErrorListener((mediaPlayer, what, extra) -> {

            return true;
        });
        video.setVideoURI(uri);
        addMediaViewerCloseButton(overlay);
        creatorMediaViewerOverlay = overlay;
        rootLayout.addView(overlay, new FrameLayout.LayoutParams(
                FrameLayout.LayoutParams.MATCH_PARENT, FrameLayout.LayoutParams.MATCH_PARENT));
        hideSystemBars();
    }

    private void showCreatorDownloadAudio(Uri uri, String filename) {
        dismissCreatorMediaViewer(false);
        FrameLayout overlay = new FrameLayout(this);
        overlay.setBackgroundColor(Color.rgb(5, 8, 6));
        overlay.setFocusable(true);
        LinearLayout content = new LinearLayout(this);
        content.setOrientation(LinearLayout.VERTICAL);
        content.setGravity(Gravity.CENTER);
        content.setPadding(dp(24), dp(60), dp(24), dp(24));

        TextView heading = new TextView(this);
        heading.setText("♫");
        heading.setTextColor(Color.WHITE);
        heading.setTextSize(TypedValue.COMPLEX_UNIT_SP, 58);
        heading.setGravity(Gravity.CENTER);
        content.addView(heading, new LinearLayout.LayoutParams(
                LinearLayout.LayoutParams.MATCH_PARENT, dp(100)));

        TextView name = new TextView(this);
        name.setText(filename);
        name.setTextColor(Color.WHITE);
        name.setTextSize(TypedValue.COMPLEX_UNIT_SP, 16);
        name.setTypeface(Typeface.DEFAULT_BOLD);
        name.setGravity(Gravity.CENTER);
        name.setMaxLines(2);
        name.setEllipsize(android.text.TextUtils.TruncateAt.END);
        content.addView(name, new LinearLayout.LayoutParams(
                LinearLayout.LayoutParams.MATCH_PARENT, LinearLayout.LayoutParams.WRAP_CONTENT));

        SeekBar seek = new SeekBar(this);
        creatorDownloadedAudioSeekBar = seek;
        LinearLayout.LayoutParams seekParams = new LinearLayout.LayoutParams(
                LinearLayout.LayoutParams.MATCH_PARENT, dp(42));
        seekParams.topMargin = dp(28);
        content.addView(seek, seekParams);

        TextView time = new TextView(this);
        creatorDownloadedAudioTime = time;
        time.setText("00:00 / 00:00");
        time.setTextColor(Color.rgb(205, 215, 207));
        time.setTextSize(TypedValue.COMPLEX_UNIT_SP, 12);
        time.setGravity(Gravity.CENTER);
        content.addView(time);

        Button playPause = createMediaButton("▶", "Reproduzir ou pausar áudio");
        creatorDownloadedAudioPlayButton = playPause;
        playPause.setTextSize(TypedValue.COMPLEX_UNIT_SP, 24);
        LinearLayout.LayoutParams playParams = new LinearLayout.LayoutParams(dp(64), dp(54));
        playParams.topMargin = dp(18);
        content.addView(playPause, playParams);
        overlay.addView(content, new FrameLayout.LayoutParams(
                FrameLayout.LayoutParams.MATCH_PARENT, FrameLayout.LayoutParams.MATCH_PARENT));
        addMediaViewerCloseButton(overlay);
        creatorMediaViewerOverlay = overlay;
        rootLayout.addView(overlay, new FrameLayout.LayoutParams(
                FrameLayout.LayoutParams.MATCH_PARENT, FrameLayout.LayoutParams.MATCH_PARENT));

        MediaPlayer media = new MediaPlayer();
        creatorDownloadedAudioPlayer = media;
        creatorDownloadedAudioPrepared = false;
        media.setAudioAttributes(new AudioAttributes.Builder()
                .setUsage(AudioAttributes.USAGE_MEDIA)
                .setContentType(AudioAttributes.CONTENT_TYPE_MUSIC)
                .build());
        media.setOnPreparedListener(prepared -> {
            if (creatorDownloadedAudioPlayer != prepared) return;
            creatorDownloadedAudioPrepared = true;
            seek.setMax(Math.max(1, prepared.getDuration()));
            time.setText("00:00 / " + formatCreatorMediaTime(prepared.getDuration()));
            if (activityResumed) {
                prepared.start();
                playPause.setText("Ⅱ");
                creatorMediaHandler.removeCallbacks(creatorDownloadedAudioProgress);
                creatorMediaHandler.post(creatorDownloadedAudioProgress);
            } else {
                resumeDownloadedMediaAfterPause = true;
            }
        });
        media.setOnCompletionListener(completed -> {
            if (creatorDownloadedAudioPlayButton != null) {
                creatorDownloadedAudioPlayButton.setText("▶");
            }
            creatorMediaHandler.removeCallbacks(creatorDownloadedAudioProgress);
            try {
                if (creatorDownloadedAudioSeekBar != null) {
                    creatorDownloadedAudioSeekBar.setProgress(completed.getDuration());
                }
            } catch (IllegalStateException ignored) { }
        });
        media.setOnErrorListener((failed, what, extra) -> {

            return true;
        });
        playPause.setOnClickListener(view -> toggleCreatorDownloadedAudio());
        seek.setOnSeekBarChangeListener(new SeekBar.OnSeekBarChangeListener() {
            @Override public void onProgressChanged(SeekBar bar, int progress, boolean fromUser) {
                if (fromUser && creatorDownloadedAudioPrepared && creatorDownloadedAudioTime != null) {
                    int duration = creatorDownloadedAudioPlayer.getDuration();
                    creatorDownloadedAudioTime.setText(formatCreatorMediaTime(progress)
                            + " / " + formatCreatorMediaTime(duration));
                }
            }
            @Override public void onStartTrackingTouch(SeekBar bar) { }
            @Override public void onStopTrackingTouch(SeekBar bar) {
                if (creatorDownloadedAudioPrepared && creatorDownloadedAudioPlayer != null) {
                    try { creatorDownloadedAudioPlayer.seekTo(bar.getProgress()); }
                    catch (IllegalStateException ignored) { }
                }
            }
        });
        try {
            media.setDataSource(this, uri);
            media.prepareAsync();
        } catch (Exception error) {
            android.util.Log.e("Bittergiggle", "Falha ao abrir áudio baixado.", error);

        }
        hideSystemBars();
    }

    private void toggleCreatorDownloadedAudio() {
        MediaPlayer media = creatorDownloadedAudioPlayer;
        if (media == null || !creatorDownloadedAudioPrepared) return;
        try {
            if (media.isPlaying()) {
                media.pause();
                if (creatorDownloadedAudioPlayButton != null) {
                    creatorDownloadedAudioPlayButton.setText("▶");
                }
            } else {
                media.start();
                if (creatorDownloadedAudioPlayButton != null) {
                    creatorDownloadedAudioPlayButton.setText("Ⅱ");
                }
                creatorMediaHandler.removeCallbacks(creatorDownloadedAudioProgress);
                creatorMediaHandler.post(creatorDownloadedAudioProgress);
            }
        } catch (IllegalStateException ignored) { }
    }

    private String formatCreatorMediaTime(int milliseconds) {
        int totalSeconds = Math.max(0, milliseconds / 1000);
        return String.format(Locale.ROOT, "%02d:%02d",
                totalSeconds / 60, totalSeconds % 60);
    }

    private void dismissCreatorMediaViewer() {
        dismissCreatorMediaViewer(true);
    }

    private void dismissCreatorMediaViewer(boolean resumeMainAudio) {
        creatorMediaHandler.removeCallbacks(creatorDownloadedAudioProgress);
        if (creatorMediaVideoView != null) {
            try {
                creatorMediaVideoView.stopPlayback();
            } catch (Exception ignored) { }
            creatorMediaVideoView = null;
        }
        if (creatorDownloadedAudioPlayer != null) {
            try {
                creatorDownloadedAudioPlayer.setOnPreparedListener(null);
                creatorDownloadedAudioPlayer.setOnCompletionListener(null);
                creatorDownloadedAudioPlayer.setOnErrorListener(null);
                creatorDownloadedAudioPlayer.release();
            } catch (Exception ignored) { }
            creatorDownloadedAudioPlayer = null;
        }
        creatorDownloadedAudioPrepared = false;
        creatorDownloadedAudioSeekBar = null;
        creatorDownloadedAudioTime = null;
        creatorDownloadedAudioPlayButton = null;
        creatorMediaViewerImage = null;
        resumeDownloadedMediaAfterPause = false;
        if (creatorMediaViewerOverlay != null) {
            if (rootLayout != null && creatorMediaViewerOverlay.getParent() == rootLayout) {
                rootLayout.removeView(creatorMediaViewerOverlay);
            }
            creatorMediaViewerOverlay = null;
        }
        if (resumeMainAudio && activityResumed && !isClosing) startPlayback();
    }

    private void cancelCreatorDownload(CreatorDownloadItem item) {
        if (item == null || !item.isActive()) return;

        // Refresh first so a download that just completed is not deleted by a late tap.
        updateCreatorDownloadStatuses();
        if (!item.isActive()) {

            return;
        }

        DownloadManager manager = (DownloadManager) getSystemService(DOWNLOAD_SERVICE);
        if (manager == null) {

            return;
        }

        try {
            int removed = manager.remove(item.id);
            if (removed > 0) {
                item.cancelled = true;
                item.status = DownloadManager.STATUS_FAILED;
                item.message = "Cancelado";

                updateCreatorDownloadStatuses();
                creatorDownloadHandler.removeCallbacks(creatorDownloadPoller);
                if (hasActiveCreatorDownloads()) {
                    creatorDownloadHandler.postDelayed(creatorDownloadPoller, 650L);
                }
            } else {
                updateCreatorDownloadStatuses();

            }
        } catch (Exception error) {
            android.util.Log.e("Bittergiggle", "Falha ao cancelar download " + item.id, error);

        }
    }

    private void deleteCreatorDownload(CreatorDownloadItem item) {
        if (item == null) return;
        if (item.isActive()) {

            return;
        }

        DownloadManager manager = (DownloadManager) getSystemService(DOWNLOAD_SERVICE);
        int removedFromManager = 0;
        if (manager != null) {
            try {
                removedFromManager = manager.remove(item.id);
            } catch (Exception error) {
                android.util.Log.w("Bittergiggle",
                        "O registro do download já pode ter sido removido.", error);
            }
        }

        String safeFilename = new File(item.filename).getName();
        if (safeFilename.isEmpty() || !safeFilename.equals(item.filename)) {

            return;
        }
        File downloadsRoot = Environment.getExternalStoragePublicDirectory(
                Environment.DIRECTORY_DOWNLOADS);
        File targetFile = new File(new File(downloadsRoot, "BG Download"), safeFilename);
        boolean fileGone = !targetFile.exists() || targetFile.delete();

        if (removedFromManager > 0 || fileGone) {
            creatorDownloads.remove(item.id);
            updateCreatorDownloadStatuses();

        } else {

        }
    }

    private boolean hasActiveCreatorDownloads() {
        for (CreatorDownloadItem item : creatorDownloads.values()) {
            if (item.isActive()) return true;
        }
        return false;
    }

    private void updateCreatorDownloadStatuses() {
        DownloadManager manager = (DownloadManager) getSystemService(DOWNLOAD_SERVICE);
        if (manager != null) {
            for (CreatorDownloadItem item : creatorDownloads.values()) {
                if (item.cancelled) continue;
                try (Cursor cursor = manager.query(
                        new DownloadManager.Query().setFilterById(item.id))) {
                    if (cursor == null || !cursor.moveToFirst()) {
                        item.message = "Não encontrado no gerenciador";
                        continue;
                    }
                    item.status = cursor.getInt(
                            cursor.getColumnIndexOrThrow(DownloadManager.COLUMN_STATUS));
                    long downloaded = cursor.getLong(
                            cursor.getColumnIndexOrThrow(
                                    DownloadManager.COLUMN_BYTES_DOWNLOADED_SO_FAR));
                    long total = cursor.getLong(
                            cursor.getColumnIndexOrThrow(DownloadManager.COLUMN_TOTAL_SIZE_BYTES));
                    item.progress = total > 0
                            ? (int) Math.min(100L, downloaded * 100L / total) : 0;
                    if (item.status == DownloadManager.STATUS_PENDING) {
                        item.message = "Aguardando início";
                    } else if (item.status == DownloadManager.STATUS_RUNNING) {
                        item.message = total > 0
                                ? "Baixando · " + item.progress + "%"
                                : "Baixando…";
                    } else if (item.status == DownloadManager.STATUS_PAUSED) {
                        item.message = "Pausado";
                    } else if (item.status == DownloadManager.STATUS_SUCCESSFUL) {
                        item.progress = 100;
                        item.message = "Concluído";
                    } else if (item.status == DownloadManager.STATUS_FAILED) {
                        int reason = cursor.getInt(
                                cursor.getColumnIndexOrThrow(DownloadManager.COLUMN_REASON));
                        item.message = "Falhou (código " + reason + ")";
                    } else {
                        item.message = "Status desconhecido";
                    }
                } catch (Exception error) {
                    android.util.Log.w("Bittergiggle",
                            "Não foi possível atualizar o download " + item.id, error);
                }
            }
        }

        if (creatorWebDownloadsButton != null
                && creatorWebDownloadsIcon != null
                && creatorWebDownloadsProgress != null) {
            CreatorDownloadItem activeItem = null;
            int activeCount = 0;
            for (CreatorDownloadItem item : creatorDownloads.values()) {
                if (item.isActive()) {
                    activeCount++;
                    if (activeItem == null) activeItem = item;
                }
            }

            String description;
            if (activeCount > 1) {
                creatorWebDownloadsIcon.setText("↓");
                creatorWebDownloadsProgress.setText(String.valueOf(activeCount));
                description = "Downloads em andamento: " + activeCount
                        + ". Toque para ver o progresso.";
            } else if (activeItem != null) {
                if (activeItem.status == DownloadManager.STATUS_PAUSED) {
                    creatorWebDownloadsIcon.setText("Ⅱ");
                    creatorWebDownloadsProgress.setText("PAUSA");
                } else {
                    creatorWebDownloadsIcon.setText("↓");
                    creatorWebDownloadsProgress.setText(
                            activeItem.status == DownloadManager.STATUS_RUNNING
                                    && activeItem.progress > 0
                                    ? activeItem.progress + "%" : "…"
                    );
                }
                description = "Download em andamento. Toque para ver o progresso.";
            } else {
                // Once every transfer is complete, restore the idle download
                // icon and clear the temporary progress label. The download
                // history remains available in the panel for every file type.
                creatorWebDownloadsIcon.setText("↓");
                creatorWebDownloadsProgress.setText("");
                description = "Ver downloads recentes";
            }
            creatorWebDownloadsButton.setContentDescription(description);
        }
        rebuildCreatorDownloadPanelRows();
    }

    private void showCreatorDownloadPanel() {
        if (creatorDownloadPanelOverlay != null || rootLayout == null) return;
        FrameLayout overlay = new FrameLayout(this);
        overlay.setBackgroundColor(Color.argb(168, 0, 0, 0));
        overlay.setClickable(true);
        overlay.setFocusable(true);
        overlay.setOnClickListener(view -> { });

        LinearLayout panel = new LinearLayout(this);
        panel.setOrientation(LinearLayout.VERTICAL);
        panel.setPadding(dp(12), dp(10), dp(12), dp(10));
        panel.setBackground(new GradientDrawable(
                GradientDrawable.Orientation.TOP_BOTTOM,
                new int[]{Color.rgb(31, 43, 34), Color.rgb(12, 17, 14)}
        ));
        panel.setElevation(dp(14));
        panel.setClickable(true);
        panel.setOnClickListener(view -> { /* consume taps inside the panel */ });

        LinearLayout header = new LinearLayout(this);
        header.setGravity(Gravity.CENTER_VERTICAL);
        TextView heading = new TextView(this);
        heading.setText("⬇ Downloads");
        heading.setTextColor(Color.WHITE);
        heading.setTextSize(TypedValue.COMPLEX_UNIT_SP, 16);
        heading.setTypeface(Typeface.DEFAULT_BOLD);
        header.addView(heading, new LinearLayout.LayoutParams(0, dp(40), 1f));
        Button close = createMediaButton("×", "Fechar downloads");
        header.addView(close, new LinearLayout.LayoutParams(dp(40), dp(40)));
        close.setOnClickListener(view -> dismissCreatorDownloadPanel());
        panel.addView(header);

        ScrollView scroll = new ScrollView(this);
        scroll.setVerticalScrollBarEnabled(true);
        scroll.setFillViewport(false);
        creatorDownloadPanelRows = new LinearLayout(this);
        creatorDownloadPanelRows.setOrientation(LinearLayout.VERTICAL);
        scroll.addView(creatorDownloadPanelRows, new ScrollView.LayoutParams(
                ScrollView.LayoutParams.MATCH_PARENT, ScrollView.LayoutParams.WRAP_CONTENT
        ));
        panel.addView(scroll, new LinearLayout.LayoutParams(
                LinearLayout.LayoutParams.MATCH_PARENT, 0, 1f
        ));

        TextView folder = new TextView(this);
        folder.setText("Pasta: Downloads/BG Download");
        folder.setTextColor(Color.rgb(195, 207, 197));
        folder.setTextSize(TypedValue.COMPLEX_UNIT_SP, 11);
        folder.setPadding(dp(4), dp(8), dp(4), 0);
        panel.addView(folder);

        int width = Math.min(dp(430), Math.max(dp(250), rootLayout.getWidth() - dp(28)));
        int height = Math.min(dp(300), Math.max(dp(190), rootLayout.getHeight() - dp(28)));
        overlay.addView(panel, new FrameLayout.LayoutParams(width, height, Gravity.CENTER));
        creatorDownloadPanelOverlay = overlay;
        rootLayout.addView(overlay, new FrameLayout.LayoutParams(
                FrameLayout.LayoutParams.MATCH_PARENT, FrameLayout.LayoutParams.MATCH_PARENT
        ));
        rebuildCreatorDownloadPanelRows();
        requestTelevisionFocus(findFirstFocusable(creatorDownloadPanelRows));
    }

    private void rebuildCreatorDownloadPanelRows() {
        if (creatorDownloadPanelRows == null) return;
        creatorDownloadPanelRows.removeAllViews();
        if (creatorDownloads.isEmpty()) {
            TextView empty = new TextView(this);
            empty.setText("Nenhum download iniciado nesta sessão.");
            empty.setTextColor(Color.WHITE);
            empty.setTextSize(TypedValue.COMPLEX_UNIT_SP, 13);
            empty.setPadding(dp(6), dp(14), dp(6), dp(14));
            creatorDownloadPanelRows.addView(empty);
            return;
        }
        ArrayList<CreatorDownloadItem> items =
                new ArrayList<>(creatorDownloads.values());
        for (int i = items.size() - 1; i >= 0; i--) {
            CreatorDownloadItem item = items.get(i);
            LinearLayout row = new LinearLayout(this);
            row.setOrientation(LinearLayout.VERTICAL);
            row.setPadding(dp(7), dp(8), dp(7), dp(8));
            TextView name = new TextView(this);
            name.setText(item.filename);
            name.setTextColor(Color.WHITE);
            name.setTextSize(TypedValue.COMPLEX_UNIT_SP, 12);
            name.setMaxLines(2);
            name.setEllipsize(android.text.TextUtils.TruncateAt.END);
            row.addView(name);
            TextView status = new TextView(this);
            status.setText(item.message);
            status.setTextColor(Color.rgb(194, 211, 197));
            status.setTextSize(TypedValue.COMPLEX_UNIT_SP, 11);
            LinearLayout.LayoutParams statusParams = new LinearLayout.LayoutParams(
                    LinearLayout.LayoutParams.MATCH_PARENT, LinearLayout.LayoutParams.WRAP_CONTENT);
            statusParams.topMargin = dp(3);
            row.addView(status, statusParams);
            if (item.isActive() || item.status == DownloadManager.STATUS_SUCCESSFUL) {
                ProgressBar progress = new ProgressBar(this, null,
                        android.R.attr.progressBarStyleHorizontal);
                progress.setMax(100);
                progress.setProgress(item.progress);
                LinearLayout.LayoutParams progressParams = new LinearLayout.LayoutParams(
                        LinearLayout.LayoutParams.MATCH_PARENT, dp(5));
                progressParams.topMargin = dp(5);
                row.addView(progress, progressParams);
            }
            if (item.isActive()) {
                LinearLayout actions = new LinearLayout(this);
                actions.setOrientation(LinearLayout.HORIZONTAL);
                actions.setGravity(Gravity.END | Gravity.CENTER_VERTICAL);
                LinearLayout.LayoutParams actionsParams = new LinearLayout.LayoutParams(
                        LinearLayout.LayoutParams.MATCH_PARENT, dp(42));
                actionsParams.topMargin = dp(6);
                Button cancel = createMediaButton(
                        "CANCELAR DOWNLOAD", "Cancelar download " + item.filename);
                cancel.setTextSize(TypedValue.COMPLEX_UNIT_SP, 9);
                actions.addView(cancel, new LinearLayout.LayoutParams(
                        dp(154), dp(38)));
                cancel.setOnClickListener(view -> cancelCreatorDownload(item));
                row.addView(actions, actionsParams);
            }
            if (item.status == DownloadManager.STATUS_SUCCESSFUL) {
                String mime = getCreatorDownloadMimeType(item);
                boolean canPreviewInsideApp = isCreatorPreviewableMime(mime);
                name.setClickable(true);
                name.setFocusable(true);
                name.setOnClickListener(view -> {
                    if (canPreviewInsideApp) {
                        openCreatorDownload(item);
                    } else {
                        Uri uri = getCreatorDownloadContentUri(item);
                        if (uri != null) openCreatorDownloadWithExternalApp(uri, mime, item.filename);

                    }
                });

                LinearLayout actions = new LinearLayout(this);
                actions.setOrientation(LinearLayout.HORIZONTAL);
                actions.setGravity(Gravity.END | Gravity.CENTER_VERTICAL);
                LinearLayout.LayoutParams actionsParams = new LinearLayout.LayoutParams(
                        LinearLayout.LayoutParams.MATCH_PARENT, dp(42));
                actionsParams.topMargin = dp(6);
                if (canPreviewInsideApp) {
                    Button open = createMediaButton("ABRIR", "Abrir " + item.filename);
                    open.setTextSize(TypedValue.COMPLEX_UNIT_SP, 10);
                    actions.addView(open, new LinearLayout.LayoutParams(dp(82), dp(38)));
                    open.setOnClickListener(view -> openCreatorDownload(item));
                }
                Button share = createMediaButton("COMPARTILHAR", "Compartilhar " + item.filename);
                share.setTextSize(TypedValue.COMPLEX_UNIT_SP, 9);
                LinearLayout.LayoutParams shareParams = new LinearLayout.LayoutParams(dp(124), dp(38));
                shareParams.setMarginStart(dp(6));
                actions.addView(share, shareParams);
                share.setOnClickListener(view -> shareCreatorDownload(item));
                row.addView(actions, actionsParams);
                addCreatorDownloadDeleteButton(row, item);
            } else if (!item.isActive()) {
                addCreatorDownloadDeleteButton(row, item);
            }
            creatorDownloadPanelRows.addView(row, new LinearLayout.LayoutParams(
                    LinearLayout.LayoutParams.MATCH_PARENT, LinearLayout.LayoutParams.WRAP_CONTENT
            ));
        }
    }

    private void addCreatorDownloadDeleteButton(
            LinearLayout row, CreatorDownloadItem item
    ) {
        Button delete = createMediaButton("EXCLUIR", "Excluir arquivo " + item.filename);
        delete.setTextSize(TypedValue.COMPLEX_UNIT_SP, 10);
        LinearLayout.LayoutParams deleteParams = new LinearLayout.LayoutParams(
                dp(112), dp(38));
        deleteParams.topMargin = dp(6);
        deleteParams.gravity = Gravity.END;
        row.addView(delete, deleteParams);
        delete.setOnClickListener(view -> deleteCreatorDownload(item));
    }

    private void dismissCreatorDownloadPanel() {
        if (creatorDownloadPanelOverlay != null) {
            if (rootLayout != null && creatorDownloadPanelOverlay.getParent() == rootLayout) {
                rootLayout.removeView(creatorDownloadPanelOverlay);
            }
            creatorDownloadPanelOverlay = null;
            creatorDownloadPanelRows = null;
        }
        requestTelevisionFocus(creatorWebDownloadsButton);
    }

    private void beginExitSequence() {
        if (isClosing) return;
        isClosing = true;
        dismissCreatorDownloadPanel();
        dismissCreatorMediaViewer(false);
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
        if (playPauseButton != null) {
            playPauseButton.setEnabled(false);
            playPauseButton.setClickable(false);
        }
        if (reverseAudioButton != null) {
            reverseAudioButton.setEnabled(false);
            reverseAudioButton.setClickable(false);
        }
        if (linksButton != null) {
            linksButton.setEnabled(false);
            linksButton.setClickable(false);
        }
        if (browserButton != null) {
            browserButton.setEnabled(false);
            browserButton.setClickable(false);
        }
        if (tutorialButton != null) {
            tutorialButton.setEnabled(false);
            tutorialButton.setClickable(false);
        }
        if (settingsButton != null) {
            settingsButton.setEnabled(false);
            settingsButton.setClickable(false);
        }
        if (musicProgressButton != null) {
            musicProgressButton.setEnabled(false);
            musicProgressButton.setClickable(false);
        }
        if (toolsButton != null) {
            toolsButton.setEnabled(false);
            toolsButton.setClickable(false);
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
            if (playPauseButton != null) {
                playPauseButton.setAlpha(1f - progress);
            }
            if (reverseAudioButton != null) {
                reverseAudioButton.setAlpha(1f - progress);
            }
            if (linksButton != null) {
                linksButton.setAlpha(1f - progress);
            }
            if (browserButton != null) {
                browserButton.setAlpha(1f - progress);
            }
            if (tutorialButton != null) {
                tutorialButton.setAlpha(1f - progress);
            }
            if (settingsButton != null) {
                settingsButton.setAlpha(1f - progress);
            }
            if (musicProgressButton != null) {
                musicProgressButton.setAlpha(1f - progress);
            }
            if (toolsButton != null) {
                toolsButton.setAlpha(1f - progress);
            }
            setPlayerVolume(startingVolume * (1f - progress));
        });
        exitAnimator.addListener(new AnimatorListenerAdapter() {
            @Override
            public void onAnimationEnd(Animator animation) {
                stopBundledMusicPlayers();
                abandonAudioFocus();
                finishAndRemoveTask();
            }
        });
        exitAnimator.start();
    }

    private boolean isLargeScreenFormFactor() {
        return isTelevisionDevice()
                || getResources().getConfiguration().smallestScreenWidthDp >= 600;
    }

    private void configureOrientationForFormFactor() {
        setRequestedOrientation(isLargeScreenFormFactor()
                ? ActivityInfo.SCREEN_ORIENTATION_UNSPECIFIED
                : ActivityInfo.SCREEN_ORIENTATION_LANDSCAPE);
    }

    private boolean isTelevisionDevice() {
        return getPackageManager().hasSystemFeature(PackageManager.FEATURE_LEANBACK);
    }

    private int controlButtonSize() {
        return dp(isTelevisionDevice() ? 60 : (isLargeScreenFormFactor() ? 48 : 40));
    }

    private int controlSideMargin() {
        return dp(isTelevisionDevice() ? 18 : (isLargeScreenFormFactor() ? 8 : 10));
    }

    private int controlTopOffset(int index) {
        if (isTelevisionDevice()) return dp(14 + index * 68);
        return dp((isLargeScreenFormFactor() ? 8 : 10)
                + index * (isLargeScreenFormFactor() ? 58 : 52));
    }

    private void addTelevisionControlLabel(
            FrameLayout screen, View anchor, String labelText, boolean leftColumn, int index
    ) {
        TextView label = new TextView(this);
        label.setText(labelText);
        label.setTextColor(Color.WHITE);
        label.setTextSize(TypedValue.COMPLEX_UNIT_SP, 13);
        label.setTypeface(Typeface.DEFAULT_BOLD);
        label.setGravity(leftColumn ? Gravity.CENTER_VERTICAL | Gravity.START
                : Gravity.CENTER_VERTICAL | Gravity.END);
        label.setSingleLine(true);
        label.setEllipsize(android.text.TextUtils.TruncateAt.END);
        label.setIncludeFontPadding(false);
        label.setImportantForAccessibility(View.IMPORTANT_FOR_ACCESSIBILITY_NO);
        FrameLayout.LayoutParams params = new FrameLayout.LayoutParams(
                dp(122), controlButtonSize(),
                Gravity.TOP | (leftColumn ? Gravity.START : Gravity.END));
        params.topMargin = controlTopOffset(index);
        if (leftColumn) {
            params.setMarginStart(controlSideMargin() + controlButtonSize() + dp(12));
        } else {
            params.setMarginEnd(controlSideMargin() + controlButtonSize() + dp(12));
        }
        screen.addView(label, params);
    }

    private void configureTelevisionFocusNavigation() {
        if (!isTelevisionDevice()) return;
        Button[] left = {linksButton, browserButton, tutorialButton, settingsButton,
                musicProgressButton, toolsButton};
        Button[] right = {exitButton, speedButton, photoButton, downloadButton,
                playPauseButton, reverseAudioButton};
        for (Button button : left) {
            if (button.getId() == View.NO_ID) button.setId(View.generateViewId());
        }
        for (Button button : right) {
            if (button.getId() == View.NO_ID) button.setId(View.generateViewId());
        }
        for (int i = 0; i < left.length; i++) {
            left[i].setNextFocusUpId(left[(i + left.length - 1) % left.length].getId());
            left[i].setNextFocusDownId(left[(i + 1) % left.length].getId());
            left[i].setNextFocusRightId(right[Math.min(i, right.length - 1)].getId());
        }
        for (int i = 0; i < right.length; i++) {
            right[i].setNextFocusUpId(right[(i + right.length - 1) % right.length].getId());
            right[i].setNextFocusDownId(right[(i + 1) % right.length].getId());
            right[i].setNextFocusLeftId(left[Math.min(i, left.length - 1)].getId());
        }
    }

    private void requestTelevisionFocus(View target) {
        if (!isTelevisionDevice() || target == null) return;
        target.post(() -> {
            if (target.isShown() && target.isEnabled() && target.isFocusable()) {
                target.requestFocus();
            }
        });
    }

    private View findFirstFocusable(View root) {
        if (root == null || root.getVisibility() != View.VISIBLE || !root.isEnabled()) return null;
        if (root.isFocusable()) return root;
        if (root instanceof ViewGroup) {
            ViewGroup group = (ViewGroup) root;
            for (int i = 0; i < group.getChildCount(); i++) {
                View candidate = findFirstFocusable(group.getChildAt(i));
                if (candidate != null) return candidate;
            }
        }
        return null;
    }

    private void updateResponsiveArtworkBounds() {
        if (rootLayout == null || artwork == null) return;
        int width = rootLayout.getWidth();
        int height = rootLayout.getHeight();
        if (width <= 0 || height <= 0) return;

        int gutter = dp(isTelevisionDevice() ? 220 : (isLargeScreenFormFactor() ? 64 : 60));
        int availableWidth = Math.max(dp(1), width - gutter * 2);
        double aspectRatio = 960.0 / 544.0;
        int artworkWidth = Math.min(availableWidth, (int) Math.round(height * aspectRatio));
        int artworkHeight = Math.max(dp(1), (int) Math.round(artworkWidth / aspectRatio));
        artwork.setLayoutParams(new FrameLayout.LayoutParams(
                artworkWidth, artworkHeight, Gravity.CENTER));
        if (artworkFrame != null) {
            artworkFrame.setLayoutParams(new FrameLayout.LayoutParams(
                    artworkWidth, artworkHeight, Gravity.CENTER));
        }
    }

    private int dp(float value) {
        return Math.round(value * getResources().getDisplayMetrics().density);
    }

    private void setPlayerVolume(float volume) {
        float safeVolume = Math.max(0f, Math.min(1f, volume));
        MediaPlayer activeMusic = getActiveMusicPlayer();
        MediaPlayer[] allPlayers = {player, reversePlayer, voiceEffectPlayer};
        for (MediaPlayer candidate : allPlayers) {
            if (candidate == null) continue;
            try {
                if (candidate != activeMusic) {
                    if (candidate.isPlaying()) candidate.pause();
                    candidate.setVolume(0f, 0f);
                } else {
                    candidate.setVolume(safeVolume, safeVolume);
                }
            } catch (IllegalStateException ignored) {
                // Ignore a late callback after a player has been released.
            }
        }
    }

    private void pauseMusicPlayer(MediaPlayer music) {
        if (music == null) return;
        try {
            if (music.isPlaying()) music.pause();
        } catch (IllegalStateException ignored) {
            // The player may already be stopping or released.
        }
    }

    private void pauseBundledMusicPlayers() {
        pauseMusicPlayer(player);
        pauseMusicPlayer(reversePlayer);
        pauseMusicPlayer(voiceEffectPlayer);
    }

    private void stopMusicPlayer(MediaPlayer music) {
        if (music == null) return;
        try {
            music.stop();
        } catch (IllegalStateException ignored) {
            // The player may already be stopped or released.
        }
    }

    private void stopBundledMusicPlayers() {
        stopMusicPlayer(player);
        stopMusicPlayer(reversePlayer);
        stopMusicPlayer(voiceEffectPlayer);
    }

    private MediaPlayer createBundledMusicPlayer(int audioResource) throws IOException {
        try (android.content.res.AssetFileDescriptor descriptor =
                     getResources().openRawResourceFd(audioResource)) {
            MediaPlayer music = new MediaPlayer();
            music.setAudioAttributes(new AudioAttributes.Builder()
                    .setUsage(AudioAttributes.USAGE_MEDIA)
                    .setContentType(AudioAttributes.CONTENT_TYPE_MUSIC)
                    .build());
            music.setDataSource(
                    descriptor.getFileDescriptor(),
                    descriptor.getStartOffset(),
                    descriptor.getLength()
            );
            music.setLooping(repeatAudioEnabled);
            music.setOnCompletionListener(completed -> {
                if (completed == getActiveMusicPlayer()) {
                    soundtrackCompleted = true;
                    updateMusicToggleButton();
                }
            });
            music.setOnErrorListener((mediaPlayer, what, extra) -> {
                android.util.Log.e("Bittergiggle",
                        "Falha no MediaPlayer: what=" + what + ", extra=" + extra);
                return true;
            });
            music.prepare();
            return music;
        }
    }

    private void preparePlayer() {
        try {
            player = createBundledMusicPlayer(R.raw.bittergiggle_theme);
            reversePlayer = createBundledMusicPlayer(R.raw.bittergiggle_theme_reverse);
            applyPlaybackSpeed(player, playbackSpeed);
            applyPlaybackSpeed(reversePlayer, playbackSpeed);
            // On launch, only the normal soundtrack is selected and audible.
            setPlayerVolume(focusVolume);
        } catch (IOException | IllegalStateException exception) {
            android.util.Log.e("Bittergiggle",
                    "Falha ao carregar a trilha normal ou invertida.", exception);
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
    public boolean dispatchKeyEvent(KeyEvent event) {
        if (event != null && event.getAction() == KeyEvent.ACTION_DOWN
                && event.getRepeatCount() == 0) {
            int keyCode = event.getKeyCode();
            View focused = getCurrentFocus();
            boolean editingText = focused instanceof EditText;
            boolean browserContentFocused = creatorWebView != null && creatorWebView.hasFocus();

            if (keyCode == KeyEvent.KEYCODE_MEDIA_PLAY_PAUSE
                    || keyCode == KeyEvent.KEYCODE_MEDIA_PLAY
                    || keyCode == KeyEvent.KEYCODE_MEDIA_PAUSE) {
                boolean requestPlay = keyCode == KeyEvent.KEYCODE_MEDIA_PLAY;
                boolean requestPause = keyCode == KeyEvent.KEYCODE_MEDIA_PAUSE;
                if (creatorMediaVideoView != null) {
                    if (requestPlay || (keyCode == KeyEvent.KEYCODE_MEDIA_PLAY_PAUSE
                            && !creatorMediaVideoView.isPlaying())) {
                        creatorMediaVideoView.start();
                    } else if (requestPause || creatorMediaVideoView.isPlaying()) {
                        creatorMediaVideoView.pause();
                    }
                } else if (creatorDownloadedAudioPlayer != null) {
                    if (requestPlay) {
                        if (!creatorDownloadedAudioPlayer.isPlaying()) toggleCreatorDownloadedAudio();
                    } else if (requestPause) {
                        if (creatorDownloadedAudioPlayer.isPlaying()) toggleCreatorDownloadedAudio();
                    } else {
                        toggleCreatorDownloadedAudio();
                    }
                } else {
                    if (requestPlay) {
                        if (userPausedPlayback) toggleBackgroundMusic();
                    } else if (requestPause) {
                        if (!userPausedPlayback) toggleBackgroundMusic();
                    } else {
                        toggleBackgroundMusic();
                    }
                }
                return true;
            }
            if (keyCode == KeyEvent.KEYCODE_ESCAPE && !editingText) {
                onBackPressed();
                return true;
            }
            if (keyCode == KeyEvent.KEYCODE_SPACE && !editingText
                    && !browserContentFocused && !(focused instanceof Button)) {
                toggleBackgroundMusic();
                return true;
            }
            if (event.isCtrlPressed() && keyCode == KeyEvent.KEYCODE_L
                    && creatorWebAddress != null) {
                creatorWebAddress.requestFocus();
                creatorWebAddress.selectAll();
                return true;
            }
            if (event.isCtrlPressed() && keyCode == KeyEvent.KEYCODE_D
                    && creatorWebView != null && !editingText) {
                showCreatorDownloadPanel();
                return true;
            }
            if (!editingText && !browserContentFocused) {
                if (keyCode == KeyEvent.KEYCODE_R && !event.isCtrlPressed()
                        && !event.isAltPressed() && !event.isMetaPressed()
                        && !(focused instanceof Button)) {
                    toggleAudioDirection();
                    return true;
                }
            }
        }
        return super.dispatchKeyEvent(event);
    }

    @Override
    public void onBackPressed() {
        if (dvdScreensaverOverlay != null) {
            dismissDvdScreensaver();
            return;
        }
        if (creatorTutorialOverlay != null) {
            dismissCreatorTutorial();
            return;
        }
        if (artworkSwitchOverlay != null) {
            dismissArtworkSwitchMenu();
            return;
        }
        if (toolsMenuOverlay != null) {
            dismissToolsMenu();
            return;
        }
        if (musicProgressOverlay != null) {
            dismissMusicProgressOverlay();
            return;
        }
        if (videoCustomizationOverlay != null) {
            dismissVideoCustomizationMenu();
            return;
        }
        if (audioDownloadMenuOverlay != null) {
            dismissAudioDownloadMenu();
            return;
        }
        if (artworkDownloadMenuOverlay != null) {
            dismissArtworkDownloadMenu();
            return;
        }
        if (settingsOverlay != null) {
            dismissSettingsMenu();
            return;
        }
        if (creatorMediaViewerOverlay != null) {
            dismissCreatorMediaViewer();
            return;
        }
        if (creatorImageDownloadOverlay != null) {
            dismissCreatorImageDownloadDialog();
            return;
        }
        if (creatorDownloadPanelOverlay != null) {
            dismissCreatorDownloadPanel();
            return;
        }
        if (creatorWebView != null) {
            if (creatorWebView.canGoBack()) creatorWebView.goBack();
            else closeCreatorBrowser();
            return;
        }
        if (creatorBrowserOverlay != null) {
            closeCreatorBrowser();
            return;
        }
        if (creatorLinksMenuOverlay != null) {
            dismissCreatorLinksMenu();
            return;
        }
        if (speedMenuOverlay != null) {
            dismissPlaybackSpeedMenu();
            return;
        }
        super.onBackPressed();
    }

    @Override
    protected void onResume() {
        super.onResume();
        activityResumed = true;
        if (creatorWebView != null) creatorWebView.onResume();
        hideSystemBars();
        if (musicProgressOverlay != null) {
            updateMusicProgressDisplay();
            musicProgressHandler.removeCallbacks(musicProgressUpdater);
            musicProgressHandler.post(musicProgressUpdater);
        }
        if (creatorMediaViewerOverlay != null) {
            if (resumeDownloadedMediaAfterPause) {
                try {
                    if (creatorMediaVideoView != null) creatorMediaVideoView.start();
                    if (creatorDownloadedAudioPlayer != null && creatorDownloadedAudioPrepared) {
                        creatorDownloadedAudioPlayer.start();
                        creatorMediaHandler.removeCallbacks(creatorDownloadedAudioProgress);
                        creatorMediaHandler.post(creatorDownloadedAudioProgress);
                    }
                } catch (IllegalStateException ignored) { }
                resumeDownloadedMediaAfterPause = false;
            }
        }
        if (!isClosing && !userPausedPlayback && !soundtrackCompleted) startPlayback();
    }

    @Override
    protected void onPause() {
        activityResumed = false;
        musicProgressHandler.removeCallbacks(musicProgressUpdater);
        dismissPlaybackSpeedMenu();
        if (creatorWebView != null) creatorWebView.onPause();
        resumeDownloadedMediaAfterPause = false;
        try {
            if (creatorMediaVideoView != null && creatorMediaVideoView.isPlaying()) {
                creatorMediaVideoView.pause();
                resumeDownloadedMediaAfterPause = true;
            }
            if (creatorDownloadedAudioPlayer != null && creatorDownloadedAudioPrepared
                    && creatorDownloadedAudioPlayer.isPlaying()) {
                creatorDownloadedAudioPlayer.pause();
                resumeDownloadedMediaAfterPause = true;
            }
        } catch (IllegalStateException ignored) { }
        // Leaving the activity must stop both soundtrack directions.
        // In-app pages and menus do not trigger this lifecycle callback.
        pauseBundledMusicPlayers();
        abandonAudioFocus();
        super.onPause();
    }

    @Override
    public void onWindowFocusChanged(boolean hasFocus) {
        super.onWindowFocusChanged(hasFocus);
        if (hasFocus && !isClosing) hideSystemBars();
    }

    private void hideSystemBars() {
        if (isTelevisionDevice()) {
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
            return;
        }
        if (isLargeScreenFormFactor()) {
            if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.R) {
                getWindow().setDecorFitsSystemWindows(true);
                WindowInsetsController controller = getWindow().getInsetsController();
                if (controller != null) {
                    controller.show(WindowInsets.Type.statusBars() | WindowInsets.Type.navigationBars());
                }
            } else {
                getWindow().getDecorView().setSystemUiVisibility(View.SYSTEM_UI_FLAG_VISIBLE);
            }
            return;
        }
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
        MediaPlayer activeMusic = getActiveMusicPlayer();
        if (isClosing || userPausedPlayback || activeMusic == null) {
            updateMusicToggleButton();
            return;
        }

        // Request focus for normal playback integration, but never let a focus
        // change from a WebView or another app interrupt this soundtrack.
        // Mute and pause the non-selected direction before starting playback.
        setPlayerVolume(focusVolume);
        if (audioManager != null) requestAudioFocus();
        try {
            if (!activeMusic.isPlaying()) activeMusic.start();
            soundtrackCompleted = false;
        } catch (IllegalStateException exception) {
            android.util.Log.e("Bittergiggle", "Não foi possível iniciar a trilha sonora.", exception);
        }
        updateMusicToggleButton();
    }

    @Override
    protected void onDestroy() {
        musicProgressHandler.removeCallbacks(musicProgressUpdater);
        creatorDownloadHandler.removeCallbacks(creatorDownloadPoller);
        creatorMediaHandler.removeCallbacks(creatorDownloadedAudioProgress);
        dismissCreatorImageDownloadDialog();
        dismissCreatorDownloadPanel();
        dismissCreatorMediaViewer(false);
        dismissAudioDownloadMenu();
        dismissVoiceEffectsMenu();
        dismissSmartExportOverlay();
        dismissPlaybackSpeedMenu();
        dismissCreatorLinksMenu();
        closeCreatorBrowser();
        if (exitAnimator != null && exitAnimator.isStarted()) {
            exitAnimator.removeAllListeners();
            exitAnimator.removeAllUpdateListeners();
            exitAnimator.cancel();
            exitAnimator = null;
        }
        abandonAudioFocus();
        stopBundledMusicPlayers();
        if (player != null) {
            player.release();
            player = null;
        }
        if (reversePlayer != null) {
            reversePlayer.release();
            reversePlayer = null;
        }
        if (voiceEffectPlayer != null) {
            voiceEffectPlayer.release();
            voiceEffectPlayer = null;
        }
        super.onDestroy();
    }
}
