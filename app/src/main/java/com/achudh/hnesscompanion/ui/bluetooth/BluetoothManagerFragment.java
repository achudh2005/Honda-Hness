package com.achudh.hnesscompanion.ui.bluetooth;

import android.Manifest;
import android.content.Intent;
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
import android.widget.LinearLayout;
import android.widget.TextView;
import android.widget.Toast;

import androidx.activity.result.ActivityResultLauncher;
import androidx.activity.result.contract.ActivityResultContracts;
import androidx.annotation.NonNull;
import androidx.annotation.Nullable;
import androidx.core.content.ContextCompat;
import androidx.fragment.app.Fragment;
import androidx.navigation.Navigation;

import com.achudh.hnesscompanion.R;
import com.achudh.hnesscompanion.bluetooth.BluetoothStateManager;
import com.achudh.hnesscompanion.databinding.FragmentBluetoothManagerBinding;
import com.google.android.material.button.MaterialButton;
import com.google.android.material.dialog.MaterialAlertDialogBuilder;

import java.text.DateFormat;
import java.util.Date;

/**
 * Module J + Phase 11C: Dual-device Bluetooth Connections panel, Role Labelling, and Audio Test.
 */
public class BluetoothManagerFragment extends Fragment {

    private FragmentBluetoothManagerBinding binding;
    private BluetoothStateManager btManager;
    private final Handler mainHandler = new Handler(Looper.getMainLooper());

    private final ActivityResultLauncher<String> btPermLauncher =
            registerForActivityResult(new ActivityResultContracts.RequestPermission(),
                    granted -> btManager.refresh());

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
        btManager = BluetoothStateManager.getInstance(requireContext());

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

        btManager.observeState().observe(getViewLifecycleOwner(), this::renderSnapshot);
    }

    @Override
    public void onResume() {
        super.onResume();
        btManager.refresh();
    }

    private void renderSnapshot(BluetoothStateManager.BluetoothSnapshot snap) {
        if (binding == null || snap == null) return;

        binding.tvAudioRoute.setText("Active audio route: " + snap.activeAudioRoute);
        binding.tvTestInfo.setText("Plays a short tone on the media stream (" + snap.activeAudioRoute + ").");

        if (snap.bikeUnit != null) {
            binding.tvBikeUnitStatus.setText("Bike unit (" + snap.bikeUnit.name + "): "
                    + (snap.bikeUnit.connected ? "Connected to this phone" : "Disconnected"));
            binding.tvBikeUnitStatus.setTextColor(ContextCompat.getColor(requireContext(),
                    snap.bikeUnit.connected ? R.color.status_ok_light : R.color.dark_on_surface_variant));
        } else {
            binding.tvBikeUnitStatus.setText("Bike unit: Not labelled (tap a paired device below)");
            binding.tvBikeUnitStatus.setTextColor(ContextCompat.getColor(requireContext(), R.color.dark_on_surface_variant));
        }

        if (snap.headset != null) {
            binding.tvHeadsetStatus.setText("Headset (" + snap.headset.name + "): "
                    + (snap.headset.connected ? "Connected (" + snap.headset.profilesLabel + ")" : "Disconnected"));
            binding.tvHeadsetStatus.setTextColor(ContextCompat.getColor(requireContext(),
                    snap.headset.connected ? R.color.status_ok_light : R.color.dark_on_surface_variant));
        } else {
            binding.tvHeadsetStatus.setText("Headset: Not labelled (tap a paired device below)");
            binding.tvHeadsetStatus.setTextColor(ContextCompat.getColor(requireContext(), R.color.dark_on_surface_variant));
        }

        binding.bondedDevicesContainer.removeAllViews();

        if (!snap.supported) {
            binding.tvBtStatus.setText("Bluetooth is not supported on this device.");
            binding.btnBtPermission.setVisibility(View.GONE);
            binding.tvConnectedDevices.setText("No Bluetooth adapter.");
            return;
        }
        if (!snap.permissionGranted) {
            binding.tvBtStatus.setText("Bluetooth Connect permission is needed to read paired & connected devices.");
            binding.btnBtPermission.setVisibility(View.VISIBLE);
            binding.tvConnectedDevices.setText("Grant permission to see paired devices.");
            return;
        }

        binding.btnBtPermission.setVisibility(View.GONE);
        if (!snap.enabled) {
            binding.tvBtStatus.setText("Phone Bluetooth is OFF");
            binding.tvConnectedDevices.setText("Turn on Bluetooth to monitor connections.");
            return;
        }

        binding.tvBtStatus.setText("Phone Bluetooth is ON");
        if (snap.devices.isEmpty()) {
            binding.tvConnectedDevices.setText("No paired Bluetooth devices found.");
            return;
        }
        binding.tvConnectedDevices.setText("");

        DateFormat tf = DateFormat.getTimeInstance(DateFormat.SHORT);
        for (BluetoothStateManager.DeviceStatus d : snap.devices) {
            LinearLayout row = new LinearLayout(requireContext());
            row.setOrientation(LinearLayout.HORIZONTAL);
            row.setPadding(0, 10, 0, 10);

            LinearLayout info = new LinearLayout(requireContext());
            info.setOrientation(LinearLayout.VERTICAL);
            LinearLayout.LayoutParams lp = new LinearLayout.LayoutParams(0, ViewGroup.LayoutParams.WRAP_CONTENT, 1f);
            info.setLayoutParams(lp);

            TextView name = new TextView(requireContext());
            name.setText(d.name + " [" + BluetoothStateManager.roleDisplayName(d.role) + "]");
            name.setTextSize(15f);
            name.setTextColor(ContextCompat.getColor(requireContext(), R.color.dark_on_surface));
            info.addView(name);

            TextView sub = new TextView(requireContext());
            String changed = d.lastChangedMillis > 0 ? " · Changed " + tf.format(new Date(d.lastChangedMillis)) : "";
            sub.setText((d.connected ? "Connected" : "Disconnected") + " · " + d.profilesLabel + changed);
            sub.setTextColor(ContextCompat.getColor(requireContext(),
                    d.connected ? R.color.status_ok_light : R.color.dark_on_surface_variant));
            info.addView(sub);

            MaterialButton btnRole = new MaterialButton(
                    requireContext(), null, com.google.android.material.R.attr.borderlessButtonStyle);
            btnRole.setText("Set Role");
            btnRole.setOnClickListener(v -> showRolePicker(d));

            row.addView(info);
            row.addView(btnRole);
            binding.bondedDevicesContainer.addView(row);
        }
    }

    private void showRolePicker(BluetoothStateManager.DeviceStatus device) {
        String[] labels = {"Bike unit", "Headset", "Other"};
        String[] roles = {
                BluetoothStateManager.ROLE_BIKE,
                BluetoothStateManager.ROLE_HEADSET,
                BluetoothStateManager.ROLE_OTHER
        };
        new MaterialAlertDialogBuilder(requireContext())
                .setTitle("Label \"" + device.name + "\"")
                .setItems(labels, (d, which) -> btManager.setDeviceRole(device.address, roles[which]))
                .show();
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
