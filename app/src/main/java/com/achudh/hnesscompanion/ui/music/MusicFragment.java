package com.achudh.hnesscompanion.ui.music;

import android.content.BroadcastReceiver;
import android.content.Context;
import android.content.Intent;
import android.content.IntentFilter;
import android.media.AudioManager;
import android.os.Bundle;
import android.os.Handler;
import android.os.Looper;
import android.provider.Settings;
import android.view.LayoutInflater;
import android.view.View;
import android.view.ViewGroup;
import android.widget.SeekBar;
import android.widget.Toast;

import androidx.annotation.NonNull;
import androidx.annotation.Nullable;
import androidx.fragment.app.Fragment;
import androidx.navigation.Navigation;

import com.achudh.hnesscompanion.BuildConfig;
import com.achudh.hnesscompanion.R;
import com.achudh.hnesscompanion.databinding.FragmentMusicBinding;
import com.achudh.hnesscompanion.media.KnownMusicApps;
import com.achudh.hnesscompanion.media.MediaSessionControllerManager;
import com.achudh.hnesscompanion.media.MusicUiState;
import com.google.android.material.dialog.MaterialAlertDialogBuilder;

import java.util.ArrayList;
import java.util.List;
import java.util.Locale;
import java.util.Map;

public class MusicFragment extends Fragment {

    private FragmentMusicBinding binding;
    private MediaSessionControllerManager mediaManager;
    private final Handler progressHandler = new Handler(Looper.getMainLooper());
    private MusicUiState latestState = new MusicUiState();
    private boolean userSeeking = false;

    private final Runnable progressTick = new Runnable() {
        @Override
        public void run() {
            if (binding != null && latestState.status == MusicUiState.Status.PLAYING && !userSeeking) {
                updateProgressViews(latestState);
                progressHandler.postDelayed(this, 500L);
            }
        }
    };

    private final BroadcastReceiver volumeReceiver = new BroadcastReceiver() {
        @Override
        public void onReceive(Context context, Intent intent) {
            syncVolumeBar();
        }
    };

    @Nullable
    @Override
    public View onCreateView(@NonNull LayoutInflater inflater, @Nullable ViewGroup container,
                             @Nullable Bundle savedInstanceState) {
        binding = FragmentMusicBinding.inflate(inflater, container, false);
        return binding.getRoot();
    }

    @Override
    public void onViewCreated(@NonNull View view, @Nullable Bundle savedInstanceState) {
        super.onViewCreated(view, savedInstanceState);
        mediaManager = MediaSessionControllerManager.getInstance(requireContext());

        binding.tvTitle.setSelected(true);
        binding.btnGrantListener.setOnClickListener(v -> openNotificationListenerSettings());
        binding.btnPrev.setOnClickListener(v -> mediaManager.skipToPrevious());
        binding.btnPlayPause.setOnClickListener(v -> mediaManager.playPause());
        binding.btnNext.setOnClickListener(v -> mediaManager.skipToNext());
        binding.btnOpenMusicApp.setOnClickListener(v -> openMusicApp());

        binding.btnVolDown.setOnClickListener(v -> {
            mediaManager.adjustMusicVolume(AudioManager.ADJUST_LOWER);
            syncVolumeBar();
        });
        binding.btnVolUp.setOnClickListener(v -> {
            mediaManager.adjustMusicVolume(AudioManager.ADJUST_RAISE);
            syncVolumeBar();
        });

        binding.seekVolume.setMax(mediaManager.getMusicMaxVolume());
        syncVolumeBar();
        binding.seekVolume.setOnSeekBarChangeListener(new SeekBar.OnSeekBarChangeListener() {
            @Override
            public void onProgressChanged(SeekBar seekBar, int progress, boolean fromUser) {
                if (fromUser) {
                    mediaManager.setMusicVolume(progress);
                }
            }

            @Override
            public void onStartTrackingTouch(SeekBar seekBar) {}

            @Override
            public void onStopTrackingTouch(SeekBar seekBar) {}
        });

        binding.seekProgress.setOnSeekBarChangeListener(new SeekBar.OnSeekBarChangeListener() {
            @Override
            public void onProgressChanged(SeekBar seekBar, int progress, boolean fromUser) {
                if (fromUser && latestState.durationMs > 0) {
                    binding.tvPosTime.setText(formatMmSs(progress));
                }
            }

            @Override
            public void onStartTrackingTouch(SeekBar seekBar) {
                userSeeking = true;
            }

            @Override
            public void onStopTrackingTouch(SeekBar seekBar) {
                userSeeking = false;
                if (latestState.canSeek && latestState.durationMs > 0) {
                    mediaManager.seekTo(seekBar.getProgress());
                }
            }
        });

        binding.switchSmartPrev.setChecked(mediaManager.isSmartPreviousEnabled());
        binding.switchSmartPrev.setOnCheckedChangeListener((b, checked) ->
                mediaManager.setSmartPreviousEnabled(checked));

        binding.switchMirrorNotif.setChecked(mediaManager.isMirrorNotificationEnabled());
        binding.switchMirrorNotif.setOnCheckedChangeListener((b, checked) ->
                mediaManager.setMirrorNotificationEnabled(checked));

        updatePreferredAppButton();
        binding.btnPreferredApp.setOnClickListener(v -> showPreferredAppDialog());

        binding.chipAudioRoute.setOnClickListener(v ->
                Navigation.findNavController(v).navigate(R.id.action_music_to_bluetooth));
        binding.btnBluetoothAudio.setOnClickListener(v ->
                Navigation.findNavController(v).navigate(R.id.action_music_to_bluetooth));

        mediaManager.observeState().observe(getViewLifecycleOwner(), this::renderState);
    }

    @Override
    public void onResume() {
        super.onResume();
        mediaManager.refreshSessions();
        syncVolumeBar();
        requireContext().registerReceiver(volumeReceiver,
                new IntentFilter("android.media.VOLUME_CHANGED_ACTION"));
    }

    @Override
    public void onPause() {
        super.onPause();
        progressHandler.removeCallbacks(progressTick);
        try {
            requireContext().unregisterReceiver(volumeReceiver);
        } catch (Exception ignored) {
        }
    }

    private void renderState(MusicUiState s) {
        if (binding == null || s == null) return;
        latestState = s;

        binding.cardAccessBanner.setVisibility(
                BuildConfig.HAS_NOTIFICATION_LISTENER && s.status == MusicUiState.Status.ACCESS_NEEDED
                        ? View.VISIBLE : View.GONE);

        binding.chipAudioRoute.setText(s.audioRouteLabel);
        binding.chipSourceApp.setText(s.appLabel.isEmpty() ? "No active app" : s.appLabel);

        switch (s.status) {
            case PLAYING:
                binding.tvPlaybackStatus.setText("PLAYING");
                binding.btnPlayPause.setText("Pause");
                break;
            case BUFFERING:
                binding.tvPlaybackStatus.setText("BUFFERING…");
                binding.btnPlayPause.setText("Pause");
                break;
            case PAUSED:
                binding.tvPlaybackStatus.setText("PAUSED");
                binding.btnPlayPause.setText("Play");
                break;
            case STOPPED:
                binding.tvPlaybackStatus.setText("STOPPED");
                binding.btnPlayPause.setText("Play");
                break;
            case ACCESS_NEEDED:
                binding.tvPlaybackStatus.setText("ACCESS NEEDED");
                binding.btnPlayPause.setText("Play");
                break;
            default:
                binding.tvPlaybackStatus.setText(s.isUsingLastKnownCache ? "LAST TRACK (BASIC MODE)" : "NO SESSION");
                binding.btnPlayPause.setText("Play");
                break;
        }

        if (s.title.isEmpty()) {
            binding.tvTitle.setText(R.string.dash_music_none);
            binding.tvArtist.setText(R.string.dash_music_subtitle);
            binding.tvAlbum.setText("");
        } else {
            binding.tvTitle.setText(s.title);
            binding.tvArtist.setText(s.artist.isEmpty() ? s.appLabel : s.artist);
            binding.tvAlbum.setText(s.album);
        }

        if (s.artwork != null) {
            binding.ivArtwork.setImageBitmap(s.artwork);
        } else {
            binding.ivArtwork.setImageResource(R.drawable.ic_music);
        }

        boolean hasSession = s.status != MusicUiState.Status.NO_SESSION
                && s.status != MusicUiState.Status.ACCESS_NEEDED;

        // Previous Track is always visible & large; show reason if current app disables skip
        binding.btnPrev.setAlpha(!hasSession || s.canSkipPrevious ? 1.0f : 0.45f);
        binding.btnNext.setAlpha(!hasSession || s.canSkipNext ? 1.0f : 0.45f);

        if (hasSession && (!s.canSkipPrevious || !s.canSkipNext)) {
            binding.tvControlsNote.setVisibility(View.VISIBLE);
            binding.tvControlsNote.setText("Skip not available right now in this app");
        } else if (!hasSession) {
            binding.tvControlsNote.setVisibility(View.VISIBLE);
            binding.tvControlsNote.setText("Basic mode: buttons send headset media keys");
        } else {
            binding.tvControlsNote.setVisibility(View.GONE);
        }

        binding.seekProgress.setEnabled(s.canSeek && s.durationMs > 0);
        updateProgressViews(s);

        progressHandler.removeCallbacks(progressTick);
        if (s.status == MusicUiState.Status.PLAYING) {
            progressHandler.postDelayed(progressTick, 500L);
        }
    }

    private void updateProgressViews(MusicUiState s) {
        if (s.durationMs > 0) {
            binding.seekProgress.setIndeterminate(false);
            binding.seekProgress.setMax((int) s.durationMs);
            long pos = s.getCurrentPositionMs();
            binding.seekProgress.setProgress((int) pos);
            binding.tvPosTime.setText(formatMmSs(pos));
            binding.tvTotalTime.setVisibility(View.VISIBLE);
            binding.tvTotalTime.setText(formatMmSs(s.durationMs));
        } else {
            binding.seekProgress.setIndeterminate(s.status == MusicUiState.Status.PLAYING);
            binding.tvPosTime.setText("00:00");
            binding.tvTotalTime.setVisibility(View.GONE);
        }
    }

    private void syncVolumeBar() {
        if (binding != null && mediaManager != null) {
            binding.seekVolume.setProgress(mediaManager.getMusicVolume());
        }
    }

    private void updatePreferredAppButton() {
        String pkg = mediaManager.getPreferredApp();
        String label = pkg.isEmpty() ? "Auto" : KnownMusicApps.getDisplayName(pkg);
        binding.btnPreferredApp.setText("Preferred music app: " + label);
    }

    private void showPreferredAppDialog() {
        Map<String, String> known = KnownMusicApps.getKnownApps();
        List<String> labels = new ArrayList<>();
        List<String> pkgs = new ArrayList<>();
        labels.add("Auto (currently playing)");
        pkgs.add("");
        for (Map.Entry<String, String> entry : known.entrySet()) {
            labels.add(entry.getValue());
            pkgs.add(entry.getKey());
        }

        new MaterialAlertDialogBuilder(requireContext())
                .setTitle("Preferred Music App")
                .setItems(labels.toArray(new String[0]), (d, which) -> {
                    mediaManager.setPreferredApp(pkgs.get(which));
                    updatePreferredAppButton();
                })
                .show();
    }

    private void openNotificationListenerSettings() {
        try {
            startActivity(new Intent(Settings.ACTION_NOTIFICATION_LISTENER_SETTINGS));
        } catch (Exception e) {
            Toast.makeText(requireContext(), "Open Settings > Apps > Special access > Notification access", Toast.LENGTH_LONG).show();
        }
    }

    private void openMusicApp() {
        String preferred = mediaManager.getPreferredApp();
        if (!preferred.isEmpty()) {
            Intent launch = requireContext().getPackageManager().getLaunchIntentForPackage(preferred);
            if (launch != null) {
                startActivity(launch);
                return;
            }
        }
        try {
            startActivity(Intent.makeMainSelectorActivity(Intent.ACTION_MAIN, Intent.CATEGORY_APP_MUSIC));
        } catch (Exception e) {
            Toast.makeText(requireContext(), "No music app found", Toast.LENGTH_SHORT).show();
        }
    }

    private static String formatMmSs(long ms) {
        long sec = Math.max(0L, ms / 1000L);
        return String.format(Locale.getDefault(), "%02d:%02d", sec / 60L, sec % 60L);
    }

    @Override
    public void onDestroyView() {
        super.onDestroyView();
        progressHandler.removeCallbacks(progressTick);
        binding = null;
    }
}
