package com.achudh.hnesscompanion.ui.bluetooth;

import android.Manifest;
import android.annotation.SuppressLint;
import android.bluetooth.BluetoothA2dp;
import android.bluetooth.BluetoothAdapter;
import android.bluetooth.BluetoothDevice;
import android.bluetooth.BluetoothHeadset;
import android.bluetooth.BluetoothManager;
import android.bluetooth.BluetoothProfile;
import android.content.BroadcastReceiver;
import android.content.Context;
import android.content.Intent;
import android.content.IntentFilter;
import android.content.pm.PackageManager;
import android.media.AudioDeviceCallback;
import android.media.AudioDeviceInfo;
import android.media.AudioManager;
import android.media.ToneGenerator;
import android.os.Build;
import android.os.Bundle;
import android.os.Handler;
import android.os.Looper;
import android.provider.Settings;
import android.view.LayoutInflater;
import android.view.View;
import android.view.ViewGroup;
import android.widget.Toast;

import androidx.activity.result.ActivityResultLauncher;
import androidx.activity.result.contract.ActivityResultContracts;
import androidx.annotation.NonNull;
import androidx.annotation.Nullable;
import androidx.core.content.ContextCompat;
import androidx.fragment.app.Fragment;
import androidx.navigation.Navigation;

import com.achudh.hnesscompanion.databinding.FragmentBluetoothManagerBinding;
import com.achudh.hnesscompanion.media.MediaSessionControllerManager;
import com.google.android.material.dialog.MaterialAlertDialogBuilder;

import java.util.ArrayList;
import java.util.List;

/**
 * Module J: Phone Bluetooth & Audio Device Manager.
 */
public class BluetoothManagerFragment extends Fragment {

    private FragmentBluetoothManagerBinding binding;
    private BluetoothAdapter bluetoothAdapter;
    private BluetoothProfile a2dpProxy;
    private BluetoothProfile headsetProxy;
    private AudioManager audioManager;
    private final Handler mainHandler = new Handler(Looper.getMainLooper());

    private final ActivityResultLauncher<String> btPermLauncher =
            registerForActivityResult(new ActivityResultContracts.RequestPermission(), granted -> refreshState());

    private final BroadcastReceiver btReceiver = new BroadcastReceiver() {
        @Override
        public void onReceive(Context context, Intent intent) {
            refreshState();
        }
    };

    private final AudioDeviceCallback audioCallback = new AudioDeviceCallback() {
        @Override
        public void onAudioDevicesAdded(AudioDeviceInfo[] addedDevices) {
            refreshState();
        }

        @Override
        public void onAudioDevicesRemoved(AudioDeviceInfo[] removedDevices) {
            refreshState();
        }
    };

    private final BluetoothProfile.ServiceListener profileListener = new BluetoothProfile.ServiceListener() {
        @Override
        public void onServiceConnected(int profile, BluetoothProfile proxy) {
            if (profile == BluetoothProfile.A2DP) a2dpProxy = proxy;
            if (profile == BluetoothProfile.HEADSET) headsetProxy = proxy;
            refreshState();
        }

        @Override
        public void onServiceDisconnected(int profile) {
            if (profile == BluetoothProfile.A2DP) a2dpProxy = null;
            if (profile == BluetoothProfile.HEADSET) headsetProxy = null;
            refreshState();
        }
    };

    @Nullable
    @Override
    public View onCreateView(@NonNull LayoutInflater inflater, @Nullable ViewGroup container,
                             @Nullable Bundle savedInstanceState) {
        binding = FragmentBluetoothManagerBinding.inflate(inflater, container, false);
        return binding.getRoot();
    }

    @Override
    public void onViewCreated(@NonNull View view, @Nullable Bundle savedInstanceState) {
        super.onViewCreated(view, savedInstanceState);
        Context ctx = requireContext();
        BluetoothManager bm = (BluetoothManager) ctx.getSystemService(Context.BLUETOOTH_SERVICE);
        bluetoothAdapter = bm != null ? bm.getAdapter() : null;
        audioManager = (AudioManager) ctx.getSystemService(Context.AUDIO_SERVICE);

        binding.btnBack.setOnClickListener(v -> Navigation.findNavController(v).navigateUp());
        binding.btnOpenBtSettings.setOnClickListener(v -> {
            try {
                startActivity(new Intent(Settings.ACTION_BLUETOOTH_SETTINGS));
            } catch (Exception ignored) {
            }
        });

        binding.btnBtPermission.setOnClickListener(v -> {
            if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.S) {
                btPermLauncher.launch(Manifest.permission.BLUETOOTH_CONNECT);
            }
        });

        binding.btnPlayTest.setOnClickListener(v -> playTestTone());
        binding.btnHeardYes.setOnClickListener(v -> {
            binding.testFeedbackRow.setVisibility(View.GONE);
            Toast.makeText(requireContext(), "Audio output is working!", Toast.LENGTH_SHORT).show();
        });
        binding.btnHeardNo.setOnClickListener(v -> {
            binding.testFeedbackRow.setVisibility(View.GONE);
            new MaterialAlertDialogBuilder(requireContext())
                    .setTitle("Audio Troubleshooting")
                    .setMessage("1. Check that media volume is turned up.\n2. Confirm your headset is selected as the media output in Android's volume panel.\n3. Ensure the headset isn't connected to another device.")
                    .setPositiveButton(android.R.string.ok, null)
                    .show();
        });
    }

    @Override
    public void onResume() {
        super.onResume();
        Context ctx = requireContext();
        IntentFilter filter = new IntentFilter();
        filter.addAction(BluetoothAdapter.ACTION_STATE_CHANGED);
        filter.addAction(BluetoothDevice.ACTION_ACL_CONNECTED);
        filter.addAction(BluetoothDevice.ACTION_ACL_DISCONNECTED);
        filter.addAction(BluetoothA2dp.ACTION_CONNECTION_STATE_CHANGED);
        filter.addAction(BluetoothHeadset.ACTION_CONNECTION_STATE_CHANGED);
        ctx.registerReceiver(btReceiver, filter);

        if (audioManager != null) {
            audioManager.registerAudioDeviceCallback(audioCallback, mainHandler);
        }
        if (bluetoothAdapter != null && hasBtPermission()) {
            bluetoothAdapter.getProfileProxy(ctx, profileListener, BluetoothProfile.A2DP);
            bluetoothAdapter.getProfileProxy(ctx, profileListener, BluetoothProfile.HEADSET);
        }
        refreshState();
    }

    @Override
    public void onPause() {
        super.onPause();
        Context ctx = requireContext();
        try {
            ctx.unregisterReceiver(btReceiver);
        } catch (Exception ignored) {
        }
        if (audioManager != null) {
            audioManager.unregisterAudioDeviceCallback(audioCallback);
        }
        if (bluetoothAdapter != null) {
            if (a2dpProxy != null) bluetoothAdapter.closeProfileProxy(BluetoothProfile.A2DP, a2dpProxy);
            if (headsetProxy != null) bluetoothAdapter.closeProfileProxy(BluetoothProfile.HEADSET, headsetProxy);
        }
    }

    private boolean hasBtPermission() {
        return Build.VERSION.SDK_INT < Build.VERSION_CODES.S
                || ContextCompat.checkSelfPermission(requireContext(), Manifest.permission.BLUETOOTH_CONNECT)
                == PackageManager.PERMISSION_GRANTED;
    }

    @SuppressLint("MissingPermission")
    private void refreshState() {
        if (binding == null) return;
        String route = MediaSessionControllerManager.getInstance(requireContext()).resolveAudioRouteLabel();
        binding.tvAudioRoute.setText("Active audio route: " + route);
        binding.tvTestInfo.setText("Plays a short tone on the media stream (" + route + ").");

        if (bluetoothAdapter == null) {
            binding.tvBtStatus.setText("Bluetooth is not supported on this device.");
            binding.btnBtPermission.setVisibility(View.GONE);
            binding.tvConnectedDevices.setText("No Bluetooth adapter.");
            return;
        }

        if (!hasBtPermission()) {
            binding.tvBtStatus.setText("Bluetooth Connect permission is needed to read connected audio devices.");
            binding.btnBtPermission.setVisibility(View.VISIBLE);
            binding.tvConnectedDevices.setText("Grant permission to list connected devices.");
            return;
        }

        binding.btnBtPermission.setVisibility(View.GONE);
        if (!bluetoothAdapter.isEnabled()) {
            binding.tvBtStatus.setText("Phone Bluetooth is OFF");
            binding.tvConnectedDevices.setText("Turn on Bluetooth to connect a headset.");
            return;
        }

        binding.tvBtStatus.setText("Phone Bluetooth is ON");
        List<String> lines = new ArrayList<>();
        if (a2dpProxy != null) {
            for (BluetoothDevice d : a2dpProxy.getConnectedDevices()) {
                lines.add("• " + safeName(d) + " (Media / A2DP)");
            }
        }
        if (headsetProxy != null) {
            for (BluetoothDevice d : headsetProxy.getConnectedDevices()) {
                lines.add("• " + safeName(d) + " (Calls / HFP)");
            }
        }
        if (lines.isEmpty()) {
            binding.tvConnectedDevices.setText("No Bluetooth audio device currently connected.");
        } else {
            StringBuilder sb = new StringBuilder();
            for (int i = 0; i < lines.size(); i++) {
                if (i > 0) sb.append("\n");
                sb.append(lines.get(i));
            }
            binding.tvConnectedDevices.setText(sb.toString());
        }
    }

    @SuppressLint("MissingPermission")
    private static String safeName(BluetoothDevice d) {
        String name = d.getName();
        return (name != null && !name.isEmpty()) ? name : "Bluetooth Device";
    }

    private void playTestTone() {
        try {
            ToneGenerator tg = new ToneGenerator(AudioManager.STREAM_MUSIC, 80);
            tg.startTone(ToneGenerator.TONE_PROP_BEEP2, 400);
            mainHandler.postDelayed(tg::release, 500L);
            binding.testFeedbackRow.setVisibility(View.VISIBLE);
        } catch (Exception e) {
            Toast.makeText(requireContext(), "Unable to play test tone", Toast.LENGTH_SHORT).show();
        }
    }

    @Override
    public void onDestroyView() {
        super.onDestroyView();
        binding = null;
    }
}
