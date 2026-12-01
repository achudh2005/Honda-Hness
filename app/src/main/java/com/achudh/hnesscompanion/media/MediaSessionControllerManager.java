package com.achudh.hnesscompanion.media;

import android.Manifest;
import android.app.Notification;
import android.app.PendingIntent;
import android.content.ComponentName;
import android.content.Context;
import android.content.Intent;
import android.content.SharedPreferences;
import android.content.pm.PackageManager;
import android.graphics.Bitmap;
import android.graphics.BitmapFactory;
import android.media.AudioDeviceCallback;
import android.media.AudioDeviceInfo;
import android.media.AudioManager;
import android.media.MediaMetadata;
import android.media.session.MediaController;
import android.media.session.MediaSessionManager;
import android.media.session.PlaybackState;
import android.net.Uri;
import android.os.Build;
import android.os.Handler;
import android.os.Looper;
import android.text.TextUtils;
import android.view.KeyEvent;

import androidx.annotation.NonNull;
import androidx.annotation.Nullable;
import androidx.core.app.NotificationCompat;
import androidx.core.app.NotificationManagerCompat;
import androidx.core.content.ContextCompat;
import androidx.lifecycle.LiveData;
import androidx.lifecycle.MutableLiveData;
import androidx.media.app.NotificationCompat.MediaStyle;

import com.achudh.hnesscompanion.HnessApplication;
import com.achudh.hnesscompanion.R;
import com.achudh.hnesscompanion.service.MediaNotificationListenerService;
import com.achudh.hnesscompanion.ui.main.MainActivity;
import com.achudh.hnesscompanion.util.AppExecutors;

import java.io.InputStream;
import java.util.List;
import java.util.Set;

/**
 * Coordinates MediaSessionManager, active MediaController, artwork loading,
 * smart-previous, fallback media keys, and optional MediaStyle mirror notification.
 */
public final class MediaSessionControllerManager {

    private static final String PREFS_NAME = "music_prefs";
    private static final String KEY_PREFERRED_APP = "preferred_app";
    private static final String KEY_SMART_PREVIOUS = "smart_previous";
    private static final String KEY_MIRROR_NOTIF = "mirror_notif";
    private static final String KEY_LAST_TITLE = "last_title";
    private static final String KEY_LAST_ARTIST = "last_artist";
    private static final String KEY_LAST_PKG = "last_pkg";

    private static final int MIRROR_NOTIFICATION_ID = 3001;

    private static volatile MediaSessionControllerManager instance;

    private final Context appContext;
    private final SharedPreferences prefs;
    private final AudioManager audioManager;
    private final MediaSessionManager mediaSessionManager;
    private final ComponentName listenerComponent;
    private final Handler mainHandler = new Handler(Looper.getMainLooper());
    private final MutableLiveData<MusicUiState> uiState = new MutableLiveData<>(new MusicUiState());

    private MediaController activeController;
    private boolean listenerRegistered = false;
    private String lastArtworkUri = "";
    private Bitmap cachedArtwork = null;

    private final MediaSessionManager.OnActiveSessionsChangedListener sessionsChangedListener =
            this::onActiveSessionsChanged;

    private final MediaController.Callback controllerCallback = new MediaController.Callback() {
        @Override
        public void onPlaybackStateChanged(@Nullable PlaybackState state) {
            publishCurrentControllerState();
        }

        @Override
        public void onMetadataChanged(@Nullable MediaMetadata metadata) {
            publishCurrentControllerState();
        }

        @Override
        public void onSessionDestroyed() {
            refreshSessions();
        }
    };

    private MediaSessionControllerManager(Context context) {
        this.appContext = context.getApplicationContext();
        this.prefs = appContext.getSharedPreferences(PREFS_NAME, Context.MODE_PRIVATE);
        this.audioManager = (AudioManager) appContext.getSystemService(Context.AUDIO_SERVICE);
        this.mediaSessionManager = (MediaSessionManager) appContext.getSystemService(Context.MEDIA_SESSION_SERVICE);
        this.listenerComponent = new ComponentName(appContext, MediaNotificationListenerService.class);

        if (audioManager != null) {
            audioManager.registerAudioDeviceCallback(new AudioDeviceCallback() {
                @Override
                public void onAudioDevicesAdded(AudioDeviceInfo[] addedDevices) {
                    publishCurrentControllerState();
                }

                @Override
                public void onAudioDevicesRemoved(AudioDeviceInfo[] removedDevices) {
                    publishCurrentControllerState();
                }
            }, mainHandler);
        }
        refreshSessions();
    }

    public static MediaSessionControllerManager getInstance(Context context) {
        if (instance == null) {
            synchronized (MediaSessionControllerManager.class) {
                if (instance == null) {
                    instance = new MediaSessionControllerManager(context);
                }
            }
        }
        return instance;
    }

    public LiveData<MusicUiState> observeState() {
        return uiState;
    }

    public boolean hasListenerAccess() {
        Set<String> enabled = NotificationManagerCompat.getEnabledListenerPackages(appContext);
        return enabled.contains(appContext.getPackageName());
    }

    public void refreshSessions() {
        if (!hasListenerAccess() || mediaSessionManager == null) {
            detachController();
            MusicUiState state = new MusicUiState();
            state.status = MusicUiState.Status.ACCESS_NEEDED;
            state.audioRouteLabel = resolveAudioRouteLabel();
            applyLastKnownCache(state);
            uiState.postValue(state);
            cancelMirrorNotification();
            return;
        }

        try {
            if (!listenerRegistered) {
                mediaSessionManager.addOnActiveSessionsChangedListener(sessionsChangedListener, listenerComponent, mainHandler);
                listenerRegistered = true;
            }
            List<MediaController> controllers = mediaSessionManager.getActiveSessions(listenerComponent);
            onActiveSessionsChanged(controllers);
        } catch (SecurityException e) {
            listenerRegistered = false;
            MusicUiState state = new MusicUiState();
            state.status = MusicUiState.Status.ACCESS_NEEDED;
            state.audioRouteLabel = resolveAudioRouteLabel();
            uiState.postValue(state);
            cancelMirrorNotification();
        }
    }

    private void onActiveSessionsChanged(@Nullable List<MediaController> controllers) {
        MediaController chosen = selectBestController(controllers);
        if (activeController != chosen) {
            detachController();
            activeController = chosen;
            if (activeController != null) {
                activeController.registerCallback(controllerCallback, mainHandler);
            }
        }
        publishCurrentControllerState();
    }

    private void detachController() {
        if (activeController != null) {
            try {
                activeController.unregisterCallback(controllerCallback);
            } catch (Exception ignored) {
            }
            activeController = null;
        }
    }

    @Nullable
    private MediaController selectBestController(@Nullable List<MediaController> controllers) {
        if (controllers == null || controllers.isEmpty()) {
            return null;
        }
        String preferredPkg = getPreferredApp();
        MediaController preferredMatch = null;
        for (MediaController mc : controllers) {
            PlaybackState ps = mc.getPlaybackState();
            if (ps != null && ps.getState() == PlaybackState.STATE_PLAYING) {
                return mc;
            }
            if (!preferredPkg.isEmpty() && preferredPkg.equals(mc.getPackageName())) {
                preferredMatch = mc;
            }
        }
        return preferredMatch != null ? preferredMatch : controllers.get(0);
    }

    private void publishCurrentControllerState() {
        if (!hasListenerAccess()) {
            MusicUiState s = new MusicUiState();
            s.status = MusicUiState.Status.ACCESS_NEEDED;
            s.audioRouteLabel = resolveAudioRouteLabel();
            uiState.postValue(s);
            return;
        }
        if (activeController == null) {
            MusicUiState s = new MusicUiState();
            s.status = MusicUiState.Status.NO_SESSION;
            s.audioRouteLabel = resolveAudioRouteLabel();
            applyLastKnownCache(s);
            uiState.postValue(s);
            cancelMirrorNotification();
            return;
        }

        MusicUiState s = new MusicUiState();
        s.packageName = activeController.getPackageName();
        s.appLabel = KnownMusicApps.getDisplayName(s.packageName);
        s.audioRouteLabel = resolveAudioRouteLabel();

        PlaybackState ps = activeController.getPlaybackState();
        if (ps != null) {
            s.status = MusicUiState.mapPlaybackState(ps.getState());
            s.positionMs = ps.getPosition();
            s.lastPositionUpdateElapsedMs = ps.getLastPositionUpdateTime();
            s.playbackSpeed = ps.getPlaybackSpeed();

            long actions = ps.getActions();
            s.canSkipNext = (actions & PlaybackState.ACTION_SKIP_TO_NEXT) != 0;
            s.canSkipPrevious = (actions & PlaybackState.ACTION_SKIP_TO_PREVIOUS) != 0;
            s.canSeek = (actions & PlaybackState.ACTION_SEEK_TO) != 0;
            s.canPlayPause = (actions & (PlaybackState.ACTION_PLAY | PlaybackState.ACTION_PAUSE | PlaybackState.ACTION_PLAY_PAUSE)) != 0
                    || s.status == MusicUiState.Status.PLAYING
                    || s.status == MusicUiState.Status.PAUSED;
        } else {
            s.status = MusicUiState.Status.PAUSED;
        }

        MediaMetadata meta = activeController.getMetadata();
        if (meta != null) {
            s.title = nonNull(meta.getString(MediaMetadata.METADATA_KEY_TITLE));
            s.artist = nonNull(meta.getString(MediaMetadata.METADATA_KEY_ARTIST));
            s.album = nonNull(meta.getString(MediaMetadata.METADATA_KEY_ALBUM));
            s.durationMs = Math.max(0L, meta.getLong(MediaMetadata.METADATA_KEY_DURATION));

            Bitmap bmp = meta.getBitmap(MediaMetadata.METADATA_KEY_ALBUM_ART);
            if (bmp == null) {
                bmp = meta.getBitmap(MediaMetadata.METADATA_KEY_ART);
            }
            if (bmp != null) {
                cachedArtwork = downscaleArtwork(bmp);
                s.artwork = cachedArtwork;
                lastArtworkUri = "";
            } else {
                String uriStr = firstNonEmpty(
                        meta.getString(MediaMetadata.METADATA_KEY_ALBUM_ART_URI),
                        meta.getString(MediaMetadata.METADATA_KEY_ART_URI),
                        meta.getString(MediaMetadata.METADATA_KEY_DISPLAY_ICON_URI)
                );
                if (!uriStr.isEmpty()) {
                    if (uriStr.equals(lastArtworkUri) && cachedArtwork != null) {
                        s.artwork = cachedArtwork;
                    } else {
                        loadArtworkFromUriAsync(uriStr);
                    }
                } else {
                    cachedArtwork = null;
                    lastArtworkUri = "";
                }
            }
        }

        if (!s.title.isEmpty()) {
            prefs.edit()
                    .putString(KEY_LAST_TITLE, s.title)
                    .putString(KEY_LAST_ARTIST, s.artist)
                    .putString(KEY_LAST_PKG, s.packageName)
                    .apply();
        }

        uiState.postValue(s);
        updateMirrorNotification(s);
    }

    private void loadArtworkFromUriAsync(String uriStr) {
        lastArtworkUri = uriStr;
        AppExecutors.getInstance().diskIO().execute(() -> {
            try (InputStream is = appContext.getContentResolver().openInputStream(Uri.parse(uriStr))) {
                if (is == null) return;
                Bitmap raw = BitmapFactory.decodeStream(is);
                if (raw == null) return;
                cachedArtwork = downscaleArtwork(raw);
                if (cachedArtwork != raw) raw.recycle();
                mainHandler.post(this::publishCurrentControllerState);
            } catch (Exception ignored) {
            }
        });
    }

    private static Bitmap downscaleArtwork(Bitmap src) {
        int maxDim = 512;
        int w = src.getWidth();
        int h = src.getHeight();
        if (w <= maxDim && h <= maxDim) {
            return src;
        }
        float ratio = Math.min((float) maxDim / w, (float) maxDim / h);
        return Bitmap.createScaledBitmap(src, Math.max(1, Math.round(w * ratio)),
                Math.max(1, Math.round(h * ratio)), true);
    }

    private void applyLastKnownCache(MusicUiState s) {
        String lastTitle = prefs.getString(KEY_LAST_TITLE, "");
        if (!lastTitle.isEmpty()) {
            s.title = lastTitle;
            s.artist = prefs.getString(KEY_LAST_ARTIST, "");
            s.packageName = prefs.getString(KEY_LAST_PKG, "");
            s.appLabel = KnownMusicApps.getDisplayName(s.packageName);
            s.isUsingLastKnownCache = true;
        }
    }

    public void playPause() {
        if (activeController != null) {
            PlaybackState ps = activeController.getPlaybackState();
            if (ps != null && ps.getState() == PlaybackState.STATE_PLAYING) {
                activeController.getTransportControls().pause();
            } else {
                activeController.getTransportControls().play();
            }
        } else {
            dispatchMediaKey(KeyEvent.KEYCODE_MEDIA_PLAY_PAUSE);
        }
    }

    public void skipToNext() {
        if (activeController != null) {
            activeController.getTransportControls().skipToNext();
        } else {
            dispatchMediaKey(KeyEvent.KEYCODE_MEDIA_NEXT);
        }
    }

    public void skipToPrevious() {
        if (activeController != null) {
            MusicUiState current = uiState.getValue();
            boolean smartPrev = isSmartPreviousEnabled();
            if (smartPrev && current != null && current.getCurrentPositionMs() > 3000L) {
                activeController.getTransportControls().skipToPrevious();
                mainHandler.postDelayed(() -> {
                    if (activeController != null) {
                        activeController.getTransportControls().skipToPrevious();
                    }
                }, 350L);
            } else {
                activeController.getTransportControls().skipToPrevious();
            }
        } else {
            dispatchMediaKey(KeyEvent.KEYCODE_MEDIA_PREVIOUS);
        }
    }

    public void seekTo(long posMs) {
        if (activeController != null) {
            activeController.getTransportControls().seekTo(Math.max(0L, posMs));
        }
    }

    public void dispatchMediaKey(int keyCode) {
        if (audioManager == null) return;
        audioManager.dispatchMediaKeyEvent(new KeyEvent(KeyEvent.ACTION_DOWN, keyCode));
        audioManager.dispatchMediaKeyEvent(new KeyEvent(KeyEvent.ACTION_UP, keyCode));
    }

    public int getMusicVolume() {
        return audioManager != null ? audioManager.getStreamVolume(AudioManager.STREAM_MUSIC) : 0;
    }

    public int getMusicMaxVolume() {
        return audioManager != null ? audioManager.getStreamMaxVolume(AudioManager.STREAM_MUSIC) : 15;
    }

    public void setMusicVolume(int volume) {
        if (audioManager != null) {
            audioManager.setStreamVolume(AudioManager.STREAM_MUSIC, volume, 0);
        }
    }

    public void adjustMusicVolume(int direction) {
        if (audioManager != null) {
            audioManager.adjustStreamVolume(AudioManager.STREAM_MUSIC, direction, AudioManager.FLAG_SHOW_UI);
        }
    }

    public String getPreferredApp() {
        return prefs.getString(KEY_PREFERRED_APP, "");
    }

    public void setPreferredApp(String packageName) {
        prefs.edit().putString(KEY_PREFERRED_APP, packageName != null ? packageName : "").apply();
        refreshSessions();
    }

    public boolean isSmartPreviousEnabled() {
        return prefs.getBoolean(KEY_SMART_PREVIOUS, false);
    }

    public void setSmartPreviousEnabled(boolean enabled) {
        prefs.edit().putBoolean(KEY_SMART_PREVIOUS, enabled).apply();
    }

    public boolean isMirrorNotificationEnabled() {
        return prefs.getBoolean(KEY_MIRROR_NOTIF, false);
    }

    public void setMirrorNotificationEnabled(boolean enabled) {
        prefs.edit().putBoolean(KEY_MIRROR_NOTIF, enabled).apply();
        if (!enabled) {
            cancelMirrorNotification();
        } else {
            MusicUiState state = uiState.getValue();
            if (state != null) {
                updateMirrorNotification(state);
            }
        }
    }

    public String resolveAudioRouteLabel() {
        if (audioManager == null) return "Phone speaker";
        AudioDeviceInfo[] outputs = audioManager.getDevices(AudioManager.GET_DEVICES_OUTPUTS);
        for (AudioDeviceInfo dev : outputs) {
            int t = dev.getType();
            if (t == AudioDeviceInfo.TYPE_BLUETOOTH_A2DP
                    || t == AudioDeviceInfo.TYPE_BLE_HEADSET
                    || t == AudioDeviceInfo.TYPE_BLUETOOTH_SCO) {
                CharSequence name = dev.getProductName();
                return name != null && name.length() > 0 ? name.toString() : "Bluetooth headset";
            }
        }
        for (AudioDeviceInfo dev : outputs) {
            int t = dev.getType();
            if (t == AudioDeviceInfo.TYPE_WIRED_HEADSET
                    || t == AudioDeviceInfo.TYPE_WIRED_HEADPHONES
                    || t == AudioDeviceInfo.TYPE_USB_HEADSET) {
                return "Wired headphones";
            }
        }
        return "Phone speaker";
    }

    private void updateMirrorNotification(@NonNull MusicUiState s) {
        if (!isMirrorNotificationEnabled()) return;
        if (s.status != MusicUiState.Status.PLAYING && s.status != MusicUiState.Status.PAUSED) {
            cancelMirrorNotification();
            return;
        }
        if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.TIRAMISU
                && ContextCompat.checkSelfPermission(appContext, Manifest.permission.POST_NOTIFICATIONS)
                != PackageManager.PERMISSION_GRANTED) {
            return;
        }

        Intent openIntent = new Intent(appContext, MainActivity.class);
        PendingIntent contentPi = PendingIntent.getActivity(
                appContext, 0, openIntent, PendingIntent.FLAG_IMMUTABLE);

        PendingIntent prevPi = actionPendingIntent(MediaActionReceiver.ACTION_PREV, 1);
        PendingIntent playPausePi = actionPendingIntent(MediaActionReceiver.ACTION_PLAY_PAUSE, 2);
        PendingIntent nextPi = actionPendingIntent(MediaActionReceiver.ACTION_NEXT, 3);

        Notification notif = new NotificationCompat.Builder(appContext, HnessApplication.CHANNEL_MUSIC)
                .setSmallIcon(R.drawable.ic_music)
                .setContentTitle(s.title.isEmpty() ? appContext.getString(R.string.app_name) : s.title)
                .setContentText(s.artist.isEmpty() ? s.appLabel : s.artist)
                .setLargeIcon(s.artwork)
                .setContentIntent(contentPi)
                .setSilent(true)
                .setOngoing(s.status == MusicUiState.Status.PLAYING)
                .addAction(android.R.drawable.ic_media_previous, "Previous", prevPi)
                .addAction(s.status == MusicUiState.Status.PLAYING
                                ? android.R.drawable.ic_media_pause
                                : android.R.drawable.ic_media_play,
                        s.status == MusicUiState.Status.PLAYING ? "Pause" : "Play", playPausePi)
                .addAction(android.R.drawable.ic_media_next, "Next", nextPi)
                .setStyle(new MediaStyle().setShowActionsInCompactView(0, 1, 2))
                .build();

        NotificationManagerCompat.from(appContext).notify(MIRROR_NOTIFICATION_ID, notif);
    }

    private PendingIntent actionPendingIntent(String action, int reqCode) {
        Intent intent = new Intent(appContext, MediaActionReceiver.class);
        intent.setAction(action);
        return PendingIntent.getBroadcast(
                appContext, reqCode, intent, PendingIntent.FLAG_UPDATE_CURRENT | PendingIntent.FLAG_IMMUTABLE);
    }

    private void cancelMirrorNotification() {
        NotificationManagerCompat.from(appContext).cancel(MIRROR_NOTIFICATION_ID);
    }

    private static String nonNull(String s) {
        return s != null ? s : "";
    }

    private static String firstNonEmpty(String... items) {
        for (String item : items) {
            if (!TextUtils.isEmpty(item)) return item;
        }
        return "";
    }
}
