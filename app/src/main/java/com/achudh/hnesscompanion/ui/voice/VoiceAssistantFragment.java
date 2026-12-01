package com.achudh.hnesscompanion.ui.voice;

import android.Manifest;
import android.annotation.SuppressLint;
import android.content.Context;
import android.content.Intent;
import android.content.IntentFilter;
import android.content.SharedPreferences;
import android.content.pm.PackageManager;
import android.location.Address;
import android.location.Geocoder;
import android.media.AudioAttributes;
import android.media.AudioFocusRequest;
import android.media.AudioManager;
import android.net.Uri;
import android.os.BatteryManager;
import android.os.Build;
import android.os.Bundle;
import android.provider.Settings;
import android.speech.RecognitionListener;
import android.speech.RecognizerIntent;
import android.speech.SpeechRecognizer;
import android.speech.tts.TextToSpeech;
import android.speech.tts.UtteranceProgressListener;
import android.view.LayoutInflater;
import android.view.View;
import android.view.ViewGroup;

import androidx.activity.result.ActivityResultLauncher;
import androidx.activity.result.contract.ActivityResultContracts;
import androidx.annotation.NonNull;
import androidx.annotation.Nullable;
import androidx.core.content.ContextCompat;
import androidx.fragment.app.Fragment;
import androidx.navigation.Navigation;

import com.achudh.hnesscompanion.R;
import com.achudh.hnesscompanion.data.repository.NavigationRepository;
import com.achudh.hnesscompanion.databinding.FragmentVoiceAssistantBinding;
import com.achudh.hnesscompanion.media.MediaSessionControllerManager;
import com.achudh.hnesscompanion.service.RideTrackingService;
import com.achudh.hnesscompanion.util.AppExecutors;
import com.achudh.hnesscompanion.voice.VoiceCommandParser;
import com.google.android.gms.location.FusedLocationProviderClient;
import com.google.android.gms.location.LocationServices;
import com.google.android.material.dialog.MaterialAlertDialogBuilder;

import java.util.ArrayList;
import java.util.List;
import java.util.Locale;

/**
 * Module D: User-initiated offline-first Voice Assistant with manual fallbacks.
 */
public class VoiceAssistantFragment extends Fragment {

    private static final String PREFS = "voice_prefs";
    private static final String KEY_SPEAK = "speak_replies";
    private static final String KEY_CONFIRM = "confirm_actions";

    private FragmentVoiceAssistantBinding binding;
    private SpeechRecognizer speechRecognizer;
    private TextToSpeech tts;
    private boolean ttsReady = false;
    private AudioManager audioManager;
    private AudioFocusRequest focusRequest;
    private SharedPreferences prefs;

    private final ActivityResultLauncher<String> micPermLauncher =
            registerForActivityResult(new ActivityResultContracts.RequestPermission(), granted -> {
                if (granted) {
                    startListening();
                } else {
                    new MaterialAlertDialogBuilder(requireContext())
                            .setTitle("Microphone Permission Denied")
                            .setMessage("Voice input needs microphone access. You can still use the manual command buttons below, or enable it in App Settings.")
                            .setNegativeButton(android.R.string.ok, null)
                            .setPositiveButton(R.string.open_app_info, (d, w) -> openAppSettings())
                            .show();
                }
            });

    @Nullable
    @Override
    public View onCreateView(@NonNull LayoutInflater inflater, @Nullable ViewGroup container,
                             @Nullable Bundle savedInstanceState) {
        binding = FragmentVoiceAssistantBinding.inflate(inflater, container, false);
        return binding.getRoot();
    }

    @Override
    public void onViewCreated(@NonNull View view, @Nullable Bundle savedInstanceState) {
        super.onViewCreated(view, savedInstanceState);
        prefs = requireContext().getSharedPreferences(PREFS, Context.MODE_PRIVATE);
        audioManager = (AudioManager) requireContext().getSystemService(Context.AUDIO_SERVICE);

        binding.switchSpeakReplies.setChecked(prefs.getBoolean(KEY_SPEAK, true));
        binding.switchSpeakReplies.setOnCheckedChangeListener((b, c) -> prefs.edit().putBoolean(KEY_SPEAK, c).apply());
        binding.switchConfirmActions.setChecked(prefs.getBoolean(KEY_CONFIRM, true));
        binding.switchConfirmActions.setOnCheckedChangeListener((b, c) -> prefs.edit().putBoolean(KEY_CONFIRM, c).apply());

        initTts();

        binding.btnBack.setOnClickListener(v -> Navigation.findNavController(v).navigateUp());
        binding.btnMic.setOnClickListener(v -> onMicTapped());
        binding.btnCancelListen.setOnClickListener(v -> stopListening());

        binding.cmdPrev.setOnClickListener(v -> executeCommand(new VoiceCommandParser.ParsedCommand(VoiceCommandParser.CommandType.PREVIOUS_TRACK, "")));
        binding.cmdPlayPause.setOnClickListener(v -> MediaSessionControllerManager.getInstance(requireContext()).playPause());
        binding.cmdNext.setOnClickListener(v -> executeCommand(new VoiceCommandParser.ParsedCommand(VoiceCommandParser.CommandType.NEXT_TRACK, "")));
        binding.cmdWhereAmI.setOnClickListener(v -> executeCommand(new VoiceCommandParser.ParsedCommand(VoiceCommandParser.CommandType.WHERE_AM_I, "")));
        binding.cmdNavHome.setOnClickListener(v -> executeCommand(new VoiceCommandParser.ParsedCommand(VoiceCommandParser.CommandType.NAVIGATE_HOME, "home")));
        binding.cmdBattery.setOnClickListener(v -> executeCommand(new VoiceCommandParser.ParsedCommand(VoiceCommandParser.CommandType.BATTERY_STATUS, "")));
    }

    private void initTts() {
        tts = new TextToSpeech(requireContext(), status -> {
            if (status == TextToSpeech.SUCCESS) {
                tts.setLanguage(new Locale("en", "IN"));
                tts.setAudioAttributes(new AudioAttributes.Builder()
                        .setUsage(AudioAttributes.USAGE_ASSISTANT)
                        .setContentType(AudioAttributes.CONTENT_TYPE_SPEECH)
                        .build());
                tts.setOnUtteranceProgressListener(new UtteranceProgressListener() {
                    @Override public void onStart(String utteranceId) {}
                    @Override public void onDone(String utteranceId) { abandonFocus(); }
                    @Override public void onError(String utteranceId) { abandonFocus(); }
                });
                ttsReady = true;
            }
        });
    }

    private void onMicTapped() {
        if (ContextCompat.checkSelfPermission(requireContext(), Manifest.permission.RECORD_AUDIO)
                == PackageManager.PERMISSION_GRANTED) {
            startListening();
        } else {
            new MaterialAlertDialogBuilder(requireContext())
                    .setTitle("Microphone Access")
                    .setMessage(R.string.perm_mic_reason)
                    .setNegativeButton(android.R.string.cancel, null)
                    .setPositiveButton(R.string.perm_action_grant, (d, w) ->
                            micPermLauncher.launch(Manifest.permission.RECORD_AUDIO))
                    .show();
        }
    }

    private void startListening() {
        stopListening();
        if (!SpeechRecognizer.isRecognitionAvailable(requireContext())) {
            reply("Speech recognition is not available on this device. Use the manual buttons.");
            return;
        }
        if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.S
                && SpeechRecognizer.isOnDeviceRecognitionAvailable(requireContext())) {
            speechRecognizer = SpeechRecognizer.createOnDeviceSpeechRecognizer(requireContext());
        } else {
            speechRecognizer = SpeechRecognizer.createSpeechRecognizer(requireContext());
        }

        speechRecognizer.setRecognitionListener(new RecognitionListener() {
            @Override public void onReadyForSpeech(Bundle params) {
                if (binding != null) {
                    binding.tvVoiceStatus.setText("Listening…");
                    binding.btnCancelListen.setVisibility(View.VISIBLE);
                }
            }
            @Override public void onBeginningOfSpeech() {}
            @Override public void onRmsChanged(float rmsdB) {}
            @Override public void onBufferReceived(byte[] buffer) {}
            @Override public void onEndOfSpeech() {
                if (binding != null) binding.tvVoiceStatus.setText("Processing…");
            }
            @Override public void onError(int error) {
                stopListening();
                reply(mapSpeechError(error));
            }
            @Override public void onResults(Bundle results) {
                stopListening();
                ArrayList<String> matches = results.getStringArrayList(SpeechRecognizer.RESULTS_RECOGNITION);
                String text = (matches != null && !matches.isEmpty()) ? matches.get(0) : "";
                if (binding != null) binding.tvVoiceStatus.setText("Heard: \"" + text + "\"");
                handleSpokenText(text);
            }
            @Override public void onPartialResults(Bundle partialResults) {
                ArrayList<String> partial = partialResults.getStringArrayList(SpeechRecognizer.RESULTS_RECOGNITION);
                if (binding != null && partial != null && !partial.isEmpty()) {
                    binding.tvVoiceStatus.setText("Listening: " + partial.get(0));
                }
            }
            @Override public void onEvent(int eventType, Bundle params) {}
        });

        Intent intent = new Intent(RecognizerIntent.ACTION_RECOGNIZE_SPEECH);
        intent.putExtra(RecognizerIntent.EXTRA_LANGUAGE_MODEL, RecognizerIntent.LANGUAGE_MODEL_FREE_FORM);
        intent.putExtra(RecognizerIntent.EXTRA_LANGUAGE, "en-IN");
        intent.putExtra(RecognizerIntent.EXTRA_PARTIAL_RESULTS, true);
        speechRecognizer.startListening(intent);
    }

    private void stopListening() {
        if (speechRecognizer != null) {
            try {
                speechRecognizer.destroy();
            } catch (Exception ignored) {
            }
            speechRecognizer = null;
        }
        if (binding != null) {
            binding.btnCancelListen.setVisibility(View.GONE);
        }
    }

    private void handleSpokenText(String text) {
        VoiceCommandParser.ParsedCommand cmd = VoiceCommandParser.parse(text);
        if (cmd.type == VoiceCommandParser.CommandType.UNKNOWN) {
            reply("Sorry, I didn't catch that. Try 'Play music', 'Next song', 'Where am I', or 'Battery status'.");
            return;
        }
        if (cmd.type.requiresConfirmation && binding != null && binding.switchConfirmActions.isChecked()) {
            new MaterialAlertDialogBuilder(requireContext())
                    .setTitle("Confirm Action")
                    .setMessage("Run \"" + text + "\"?")
                    .setNegativeButton("No", (d, w) -> reply("Cancelled."))
                    .setPositiveButton("Yes", (d, w) -> executeCommand(cmd))
                    .show();
        } else {
            executeCommand(cmd);
        }
    }

    private void executeCommand(VoiceCommandParser.ParsedCommand cmd) {
        MediaSessionControllerManager mediaMgr = MediaSessionControllerManager.getInstance(requireContext());
        switch (cmd.type) {
            case PLAY_MUSIC:
                mediaMgr.playPause();
                reply("Toggling music playback.");
                break;
            case PAUSE_MUSIC:
                mediaMgr.playPause();
                reply("Paused music.");
                break;
            case PREVIOUS_TRACK:
                mediaMgr.skipToPrevious();
                reply("Previous track.");
                break;
            case NEXT_TRACK:
                mediaMgr.skipToNext();
                reply("Next track.");
                break;
            case VOLUME_UP:
                mediaMgr.adjustMusicVolume(AudioManager.ADJUST_RAISE);
                reply("Volume up.");
                break;
            case VOLUME_DOWN:
                mediaMgr.adjustMusicVolume(AudioManager.ADJUST_LOWER);
                reply("Volume down.");
                break;
            case BATTERY_STATUS:
                reply(readBatteryText());
                break;
            case WHERE_AM_I:
                announceCurrentLocation();
                break;
            case START_RIDE:
                RideTrackingService.sendCommand(requireContext(), RideTrackingService.ACTION_START);
                reply("Starting GPS ride recording.");
                break;
            case STOP_RIDE:
                RideTrackingService.sendCommand(requireContext(), RideTrackingService.ACTION_STOP);
                reply("Stopping ride recording.");
                break;
            case NAVIGATE_HOME:
            case NAVIGATE_SAVED:
                new NavigationRepository(requireContext()).findDestinationByQuery(cmd.targetName, dest -> {
                    if (dest == null) {
                        reply("No saved place found for " + cmd.targetName + ".");
                    } else {
                        reply("Navigating to " + dest.name + ".");
                        try {
                            startActivity(new Intent(Intent.ACTION_VIEW,
                                    Uri.parse("google.navigation:q=" + dest.latitude + "," + dest.longitude + "&mode=l")));
                        } catch (Exception ignored) {
                        }
                    }
                });
                break;
            case OPEN_MUSIC:
                if (getView() != null) Navigation.findNavController(getView()).navigate(R.id.musicFragment);
                break;
            case OPEN_NAVIGATION:
                if (getView() != null) Navigation.findNavController(getView()).navigate(R.id.navigateFragment);
                break;
            default:
                reply("Sorry, I didn't catch that.");
                break;
        }
    }

    @SuppressLint("MissingPermission")
    private void announceCurrentLocation() {
        if (ContextCompat.checkSelfPermission(requireContext(), Manifest.permission.ACCESS_FINE_LOCATION)
                != PackageManager.PERMISSION_GRANTED) {
            reply("Location permission is needed for 'Where am I?'.");
            return;
        }
        FusedLocationProviderClient client = LocationServices.getFusedLocationProviderClient(requireContext());
        client.getLastLocation().addOnSuccessListener(loc -> {
            if (loc == null) {
                reply("Current GPS location is unavailable.");
                return;
            }
            AppExecutors.getInstance().networkIO().execute(() -> {
                String msg = String.format(Locale.US, "You are near %.4f, %.4f", loc.getLatitude(), loc.getLongitude());
                try {
                    List<Address> list = new Geocoder(requireContext(), Locale.getDefault())
                            .getFromLocation(loc.getLatitude(), loc.getLongitude(), 1);
                    if (list != null && !list.isEmpty()) {
                        Address a = list.get(0);
                        String area = a.getSubLocality() != null ? a.getSubLocality() : a.getLocality();
                        if (area != null) msg = "You are near " + area + ".";
                    }
                } catch (Exception ignored) {
                }
                final String finalMsg = msg;
                AppExecutors.getInstance().mainThread().execute(() -> reply(finalMsg));
            });
        });
    }

    private String readBatteryText() {
        Intent bs = requireContext().registerReceiver(null, new IntentFilter(Intent.ACTION_BATTERY_CHANGED));
        if (bs == null) return "Battery status unavailable.";
        int lvl = bs.getIntExtra(BatteryManager.EXTRA_LEVEL, -1);
        int scale = bs.getIntExtra(BatteryManager.EXTRA_SCALE, 100);
        int pct = (lvl >= 0 && scale > 0) ? Math.round((lvl * 100f) / scale) : -1;
        return pct >= 0 ? "Phone battery is at " + pct + " percent." : "Battery status unavailable.";
    }

    private void reply(String text) {
        if (binding != null) {
            binding.tvVoiceReply.setText(text);
        }
        if (ttsReady && binding != null && binding.switchSpeakReplies.isChecked()) {
            requestDuckingFocus();
            tts.speak(text, TextToSpeech.QUEUE_FLUSH, null, "voice_reply");
        }
    }

    private void requestDuckingFocus() {
        if (audioManager == null) return;
        if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.O) {
            focusRequest = new AudioFocusRequest.Builder(AudioManager.AUDIOFOCUS_GAIN_TRANSIENT_MAY_DUCK)
                    .setAudioAttributes(new AudioAttributes.Builder()
                            .setUsage(AudioAttributes.USAGE_ASSISTANT)
                            .setContentType(AudioAttributes.CONTENT_TYPE_SPEECH)
                            .build())
                    .build();
            audioManager.requestAudioFocus(focusRequest);
        }
    }

    private void abandonFocus() {
        if (audioManager != null && Build.VERSION.SDK_INT >= Build.VERSION_CODES.O && focusRequest != null) {
            audioManager.abandonAudioFocusRequest(focusRequest);
        }
    }

    private static String mapSpeechError(int error) {
        switch (error) {
            case SpeechRecognizer.ERROR_AUDIO: return "Audio recording error.";
            case SpeechRecognizer.ERROR_INSUFFICIENT_PERMISSIONS: return "Microphone permission is required.";
            case SpeechRecognizer.ERROR_NO_MATCH:
            case SpeechRecognizer.ERROR_SPEECH_TIMEOUT: return "Didn't catch anything. Try again.";
            case SpeechRecognizer.ERROR_RECOGNIZER_BUSY: return "Speech recogniser was busy. Try again.";
            default: return "Speech recognition unavailable right now.";
        }
    }

    private void openAppSettings() {
        try {
            Intent intent = new Intent(Settings.ACTION_APPLICATION_DETAILS_SETTINGS);
            intent.setData(Uri.parse("package:" + requireContext().getPackageName()));
            startActivity(intent);
        } catch (Exception ignored) {
        }
    }

    @Override
    public void onDestroyView() {
        super.onDestroyView();
        stopListening();
        if (tts != null) {
            tts.stop();
            tts.shutdown();
            tts = null;
        }
        abandonFocus();
        binding = null;
    }
}
