package com.achudh.hnesscompanion.ui.notifications;

import android.Manifest;
import android.content.Context;
import android.content.Intent;
import android.content.SharedPreferences;
import android.content.pm.PackageManager;
import android.os.Build;
import android.os.Bundle;
import android.provider.Settings;
import android.view.LayoutInflater;
import android.view.View;
import android.view.ViewGroup;
import android.widget.Toast;

import androidx.activity.result.ActivityResultLauncher;
import androidx.activity.result.contract.ActivityResultContracts;
import androidx.annotation.NonNull;
import androidx.annotation.Nullable;
import androidx.core.app.NotificationCompat;
import androidx.core.app.NotificationManagerCompat;
import androidx.core.content.ContextCompat;
import androidx.fragment.app.Fragment;
import androidx.navigation.Navigation;

import com.achudh.hnesscompanion.HnessApplication;
import com.achudh.hnesscompanion.R;
import com.achudh.hnesscompanion.databinding.FragmentNotificationSettingsBinding;
import com.achudh.hnesscompanion.service.MediaNotificationListenerService;

/**
 * Module K: Call & Notification Management.
 */
public class NotificationSettingsFragment extends Fragment {

    private FragmentNotificationSettingsBinding binding;
    private SharedPreferences prefs;

    private final ActivityResultLauncher<String> callPermLauncher =
            registerForActivityResult(new ActivityResultContracts.RequestPermission(), g -> refreshCallPerm());

    @Nullable
    @Override
    public View onCreateView(@NonNull LayoutInflater inflater, @Nullable ViewGroup container,
                             @Nullable Bundle savedInstanceState) {
        binding = FragmentNotificationSettingsBinding.inflate(inflater, container, false);
        return binding.getRoot();
    }

    @Override
    public void onViewCreated(@NonNull View view, @Nullable Bundle savedInstanceState) {
        super.onViewCreated(view, savedInstanceState);
        prefs = requireContext().getSharedPreferences(MediaNotificationListenerService.PREFS_CALL, Context.MODE_PRIVATE);

        binding.btnBack.setOnClickListener(v -> Navigation.findNavController(v).navigateUp());

        binding.switchCallInfo.setChecked(prefs.getBoolean(MediaNotificationListenerService.KEY_SHOW_CALL_INFO, false));
        binding.switchCallInfo.setOnCheckedChangeListener((b, c) ->
                prefs.edit().putBoolean(MediaNotificationListenerService.KEY_SHOW_CALL_INFO, c).apply());

        binding.switchQuietHours.setChecked(prefs.getBoolean("quiet_hours", false));
        binding.switchQuietHours.setOnCheckedChangeListener((b, c) ->
                prefs.edit().putBoolean("quiet_hours", c).apply());

        binding.btnGrantCallPerm.setOnClickListener(v -> {
            if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.O) {
                callPermLauncher.launch(Manifest.permission.ANSWER_PHONE_CALLS);
            }
        });

        binding.btnSystemNotifSettings.setOnClickListener(v -> {
            try {
                Intent intent = new Intent(Settings.ACTION_APP_NOTIFICATION_SETTINGS);
                intent.putExtra(Settings.EXTRA_APP_PACKAGE, requireContext().getPackageName());
                startActivity(intent);
            } catch (Exception ignored) {
            }
        });

        binding.btnSendTestNotif.setOnClickListener(v -> sendTestNotification());

        MediaNotificationListenerService.observeCallInfo().observe(getViewLifecycleOwner(), info -> {
            if (binding != null && info != null) {
                binding.tvCallStatus.setText(info.active ? "Incoming: " + info.callerText : "No active incoming call");
            }
        });

        refreshCallPerm();
    }

    private void refreshCallPerm() {
        if (binding == null) return;
        boolean granted = Build.VERSION.SDK_INT < Build.VERSION_CODES.O
                || ContextCompat.checkSelfPermission(requireContext(), Manifest.permission.ANSWER_PHONE_CALLS)
                == PackageManager.PERMISSION_GRANTED;
        binding.btnGrantCallPerm.setVisibility(granted ? View.GONE : View.VISIBLE);
    }

    private void sendTestNotification() {
        if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.TIRAMISU
                && ContextCompat.checkSelfPermission(requireContext(), Manifest.permission.POST_NOTIFICATIONS)
                != PackageManager.PERMISSION_GRANTED) {
            Toast.makeText(requireContext(), "Grant notification permission first", Toast.LENGTH_SHORT).show();
            return;
        }
        NotificationCompat.Builder b = new NotificationCompat.Builder(requireContext(), HnessApplication.CHANNEL_MAINTENANCE)
                .setSmallIcon(R.drawable.ic_motorcycle)
                .setContentTitle("Honda H'ness Companion")
                .setContentText("Test notification is working.")
                .setAutoCancel(true);
        NotificationManagerCompat.from(requireContext()).notify(9901, b.build());
    }

    @Override
    public void onDestroyView() {
        super.onDestroyView();
        binding = null;
    }
}
