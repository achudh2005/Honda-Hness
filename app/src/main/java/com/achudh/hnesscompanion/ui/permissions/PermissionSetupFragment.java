package com.achudh.hnesscompanion.ui.permissions;

import android.Manifest;
import android.content.Context;
import android.content.Intent;
import android.content.pm.PackageManager;
import android.net.Uri;
import android.os.Build;
import android.os.Bundle;
import android.os.PowerManager;
import android.provider.Settings;
import android.view.LayoutInflater;
import android.view.View;
import android.view.ViewGroup;

import androidx.activity.result.ActivityResultLauncher;
import androidx.activity.result.contract.ActivityResultContracts;
import androidx.annotation.NonNull;
import androidx.annotation.Nullable;
import androidx.core.app.NotificationManagerCompat;
import androidx.core.content.ContextCompat;
import androidx.fragment.app.Fragment;
import androidx.navigation.Navigation;

import com.achudh.hnesscompanion.BuildConfig;
import com.achudh.hnesscompanion.R;
import com.achudh.hnesscompanion.databinding.FragmentPermissionSetupBinding;
import com.achudh.hnesscompanion.databinding.ItemPermissionRowBinding;

import java.util.Set;

/**
 * Permission setup & iQOO / OriginOS background reliability checklist (Section 1.2 & 1.3).
 */
public class PermissionSetupFragment extends Fragment {

    private FragmentPermissionSetupBinding binding;

    private final ActivityResultLauncher<String[]> permissionLauncher =
            registerForActivityResult(new ActivityResultContracts.RequestMultiplePermissions(), result -> refreshRows());

    @Nullable
    @Override
    public View onCreateView(@NonNull LayoutInflater inflater, @Nullable ViewGroup container,
                             @Nullable Bundle savedInstanceState) {
        binding = FragmentPermissionSetupBinding.inflate(inflater, container, false);
        return binding.getRoot();
    }

    @Override
    public void onViewCreated(@NonNull View view, @Nullable Bundle savedInstanceState) {
        super.onViewCreated(view, savedInstanceState);

        binding.btnOpenAppInfo.setOnClickListener(v -> openAppSettings());
        binding.btnContinue.setOnClickListener(v -> {
            if (Navigation.findNavController(v).getPreviousBackStackEntry() != null
                    && Navigation.findNavController(v).getPreviousBackStackEntry().getDestination().getId() == R.id.settingsFragment) {
                Navigation.findNavController(v).navigateUp();
            } else {
                Navigation.findNavController(v).navigate(R.id.action_permissions_to_home);
            }
        });
    }

    @Override
    public void onResume() {
        super.onResume();
        refreshRows();
    }

    private void refreshRows() {
        if (binding == null) {
            return;
        }
        Context ctx = requireContext();
        binding.permissionListContainer.removeAllViews();

        // 1. Location (while in use)
        boolean hasLocation = ContextCompat.checkSelfPermission(ctx, Manifest.permission.ACCESS_FINE_LOCATION) == PackageManager.PERMISSION_GRANTED
                || ContextCompat.checkSelfPermission(ctx, Manifest.permission.ACCESS_COARSE_LOCATION) == PackageManager.PERMISSION_GRANTED;
        addPermissionRow(
                R.string.perm_location_title,
                R.string.perm_location_reason,
                hasLocation,
                () -> permissionLauncher.launch(new String[]{
                        Manifest.permission.ACCESS_FINE_LOCATION,
                        Manifest.permission.ACCESS_COARSE_LOCATION
                })
        );

        // 2. Notifications (Android 13+)
        boolean hasNotifications = Build.VERSION.SDK_INT < Build.VERSION_CODES.TIRAMISU
                || ContextCompat.checkSelfPermission(ctx, Manifest.permission.POST_NOTIFICATIONS) == PackageManager.PERMISSION_GRANTED;
        if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.TIRAMISU) {
            addPermissionRow(
                    R.string.perm_notifications_title,
                    R.string.perm_notifications_reason,
                    hasNotifications,
                    () -> permissionLauncher.launch(new String[]{Manifest.permission.POST_NOTIFICATIONS})
            );
        }

        // 3. Notification Listener Access (only in full flavor)
        if (BuildConfig.HAS_NOTIFICATION_LISTENER) {
            Set<String> enabledListeners = NotificationManagerCompat.getEnabledListenerPackages(ctx);
            boolean hasListener = enabledListeners.contains(ctx.getPackageName());
            addPermissionRow(
                    R.string.perm_notification_listener_title,
                    R.string.perm_notification_listener_reason,
                    hasListener,
                    this::openNotificationListenerSettings
            );
        }

        // 4. Bluetooth Connect (Android 12+)
        if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.S) {
            boolean hasBt = ContextCompat.checkSelfPermission(ctx, Manifest.permission.BLUETOOTH_CONNECT) == PackageManager.PERMISSION_GRANTED;
            addPermissionRow(
                    R.string.perm_bluetooth_title,
                    R.string.perm_bluetooth_reason,
                    hasBt,
                    () -> permissionLauncher.launch(new String[]{Manifest.permission.BLUETOOTH_CONNECT})
            );
        }

        // 5. Microphone (user-initiated Voice Assistant)
        boolean hasMic = ContextCompat.checkSelfPermission(ctx, Manifest.permission.RECORD_AUDIO) == PackageManager.PERMISSION_GRANTED;
        addPermissionRow(
                R.string.perm_mic_title,
                R.string.perm_mic_reason,
                hasMic,
                () -> permissionLauncher.launch(new String[]{Manifest.permission.RECORD_AUDIO})
        );

        // 6. Battery Optimization Exemption (iQOO / OriginOS)
        PowerManager pm = (PowerManager) ctx.getSystemService(Context.POWER_SERVICE);
        boolean ignoringBattery = pm != null && pm.isIgnoringBatteryOptimizations(ctx.getPackageName());
        addPermissionRow(
                R.string.perm_battery_title,
                R.string.perm_battery_reason,
                ignoringBattery,
                this::requestIgnoreBatteryOptimizations
        );
    }

    private void addPermissionRow(int titleRes, int reasonRes, boolean granted, Runnable onAction) {
        ItemPermissionRowBinding row = ItemPermissionRowBinding.inflate(
                getLayoutInflater(), binding.permissionListContainer, false);
        row.tvPermTitle.setText(titleRes);
        row.tvPermReason.setText(reasonRes);

        if (granted) {
            row.tvPermStatus.setText(R.string.perm_status_granted);
            row.tvPermStatus.setTextColor(ContextCompat.getColor(requireContext(), R.color.status_ok_light));
            row.btnPermAction.setVisibility(View.GONE);
        } else {
            row.tvPermStatus.setText(R.string.perm_status_needed);
            row.tvPermStatus.setTextColor(ContextCompat.getColor(requireContext(), R.color.status_warning_light));
            row.btnPermAction.setVisibility(View.VISIBLE);
            row.btnPermAction.setOnClickListener(v -> onAction.run());
        }

        binding.permissionListContainer.addView(row.getRoot());
    }

    private void openNotificationListenerSettings() {
        try {
            startActivity(new Intent(Settings.ACTION_NOTIFICATION_LISTENER_SETTINGS));
        } catch (Exception ignored) {
            openAppSettings();
        }
    }

    private void requestIgnoreBatteryOptimizations() {
        try {
            startActivity(new Intent(Settings.ACTION_IGNORE_BATTERY_OPTIMIZATION_SETTINGS));
        } catch (Exception ignored) {
            openAppSettings();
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
        binding = null;
    }
}
