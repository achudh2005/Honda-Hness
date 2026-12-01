package com.achudh.hnesscompanion.ui.home;

import android.content.Intent;
import android.net.Uri;
import android.os.Bundle;
import android.provider.Settings;
import android.view.LayoutInflater;
import android.view.View;
import android.view.ViewGroup;
import android.widget.Toast;

import androidx.annotation.NonNull;
import androidx.annotation.Nullable;
import androidx.fragment.app.Fragment;
import androidx.lifecycle.ViewModelProvider;
import androidx.navigation.Navigation;
import androidx.recyclerview.widget.ItemTouchHelper;
import androidx.recyclerview.widget.LinearLayoutManager;
import androidx.recyclerview.widget.RecyclerView;

import com.achudh.hnesscompanion.R;
import com.achudh.hnesscompanion.bluetooth.BluetoothStateManager;
import com.achudh.hnesscompanion.data.entity.MotorcycleProfile;
import com.achudh.hnesscompanion.data.entity.OdometerEntry;
import com.achudh.hnesscompanion.data.entity.RideHistory;
import com.achudh.hnesscompanion.data.entity.UserSettings;
import com.achudh.hnesscompanion.data.repository.RideRepository;
import com.achudh.hnesscompanion.databinding.FragmentHomeBinding;
import com.achudh.hnesscompanion.media.MediaSessionControllerManager;
import com.achudh.hnesscompanion.media.MusicUiState;
import com.achudh.hnesscompanion.service.RideTrackingService;
import com.google.android.material.dialog.MaterialAlertDialogBuilder;

import java.util.List;

public class HomeFragment extends Fragment implements DashboardAdapter.DashboardCallbacks {

    private FragmentHomeBinding binding;
    private HomeViewModel viewModel;
    private DashboardAdapter adapter;

    private UserSettings currentSettings;
    private MotorcycleProfile currentProfile;
    private List<OdometerEntry> currentOdometerList;
    private MusicUiState currentMusicState;
    private RideTrackingService.LiveRideState currentLiveRideState;
    private RideHistory latestRide;
    private BluetoothStateManager.BluetoothSnapshot currentBtSnapshot;
    private boolean editMode = false;

    private final ItemTouchHelper itemTouchHelper = new ItemTouchHelper(new ItemTouchHelper.SimpleCallback(
            ItemTouchHelper.UP | ItemTouchHelper.DOWN, 0) {
        @Override
        public boolean isLongPressDragEnabled() {
            return editMode;
        }

        @Override
        public boolean onMove(@NonNull RecyclerView recyclerView,
                              @NonNull RecyclerView.ViewHolder viewHolder,
                              @NonNull RecyclerView.ViewHolder target) {
            adapter.moveItem(viewHolder.getBindingAdapterPosition(), target.getBindingAdapterPosition());
            return true;
        }

        @Override
        public void onSwiped(@NonNull RecyclerView.ViewHolder viewHolder, int direction) {
        }
    });

    @Nullable
    @Override
    public View onCreateView(@NonNull LayoutInflater inflater, @Nullable ViewGroup container,
                             @Nullable Bundle savedInstanceState) {
        binding = FragmentHomeBinding.inflate(inflater, container, false);
        return binding.getRoot();
    }

    @Override
    public void onViewCreated(@NonNull View view, @Nullable Bundle savedInstanceState) {
        super.onViewCreated(view, savedInstanceState);
        viewModel = new ViewModelProvider(this).get(HomeViewModel.class);

        adapter = new DashboardAdapter(this);
        binding.rvDashboard.setLayoutManager(new LinearLayoutManager(requireContext()));
        binding.rvDashboard.setAdapter(adapter);
        itemTouchHelper.attachToRecyclerView(binding.rvDashboard);

        showLoadingState();

        binding.btnEditDashboard.setOnClickListener(v -> {
            editMode = !editMode;
            binding.btnEditDashboard.setText(editMode ? R.string.dash_done_editing : R.string.dash_edit);
            binding.btnRestoreDefaults.setVisibility(editMode ? View.VISIBLE : View.GONE);
            renderDashboard();
        });

        binding.btnRestoreDefaults.setOnClickListener(v -> viewModel.restoreDefaultDashboard());
        binding.btnEmptyRestore.setOnClickListener(v -> viewModel.restoreDefaultDashboard());
        binding.btnErrorRetry.setOnClickListener(v -> renderDashboard());

        viewModel.observeSettings().observe(getViewLifecycleOwner(), settings -> {
            currentSettings = settings;
            renderDashboard();
        });
        viewModel.observeProfile().observe(getViewLifecycleOwner(), profile -> {
            currentProfile = profile;
            renderDashboard();
        });
        viewModel.observeRecentOdometer().observe(getViewLifecycleOwner(), list -> {
            currentOdometerList = list;
            renderDashboard();
        });
        MediaSessionControllerManager.getInstance(requireContext()).observeState()
                .observe(getViewLifecycleOwner(), musicState -> {
                    currentMusicState = musicState;
                    renderDashboard();
                });
        RideTrackingService.observeLiveState().observe(getViewLifecycleOwner(), rideState -> {
            currentLiveRideState = rideState;
            renderDashboard();
        });
        new RideRepository(requireContext()).observeLatestCompletedRide()
                .observe(getViewLifecycleOwner(), ride -> {
                    latestRide = ride;
                    renderDashboard();
                });
        BluetoothStateManager.getInstance(requireContext()).observeState()
                .observe(getViewLifecycleOwner(), bt -> {
                    currentBtSnapshot = bt;
                    renderDashboard();
                });
    }

    @Override
    public void onResume() {
        super.onResume();
        if (currentSettings != null) {
            renderDashboard();
        }
    }

    private void showLoadingState() {
        if (binding == null) return;
        binding.progressLoading.setVisibility(View.VISIBLE);
        binding.rvDashboard.setVisibility(View.GONE);
        binding.stateEmpty.setVisibility(View.GONE);
        binding.stateError.setVisibility(View.GONE);
    }

    private void renderDashboard() {
        if (binding == null) return;
        if (currentSettings == null) {
            showLoadingState();
            return;
        }
        try {
            List<DashboardCardConfig> configs = DashboardCardConfig.fromJson(currentSettings.dashboardConfigJson);
            adapter.setData(configs, currentSettings, currentProfile, currentOdometerList,
                    currentMusicState, currentLiveRideState, latestRide, currentBtSnapshot, editMode);

            binding.progressLoading.setVisibility(View.GONE);
            binding.stateError.setVisibility(View.GONE);

            if (!editMode && adapter.getItemCount() == 0) {
                binding.rvDashboard.setVisibility(View.GONE);
                binding.stateEmpty.setVisibility(View.VISIBLE);
            } else {
                binding.stateEmpty.setVisibility(View.GONE);
                binding.rvDashboard.setVisibility(View.VISIBLE);
            }
        } catch (Exception e) {
            binding.progressLoading.setVisibility(View.GONE);
            binding.rvDashboard.setVisibility(View.GONE);
            binding.stateEmpty.setVisibility(View.GONE);
            binding.stateError.setVisibility(View.VISIBLE);
        }
    }

    @Override
    public void onOpenMotorcycleProfile() {
        if (getView() != null) {
            Navigation.findNavController(getView()).navigate(R.id.action_home_to_profile);
        }
    }

    @Override
    public void onOpenMusicTab() {
        if (getView() != null) {
            Navigation.findNavController(getView()).navigate(R.id.musicFragment);
        }
    }

    @Override
    public void onOpenMusicApp() {
        try {
            Intent intent = Intent.makeMainSelectorActivity(Intent.ACTION_MAIN, Intent.CATEGORY_APP_MUSIC);
            startActivity(intent);
        } catch (Exception e) {
            Toast.makeText(requireContext(), "No default music app found", Toast.LENGTH_SHORT).show();
        }
    }

    @Override
    public void onOpenNavigateTab() {
        if (getView() != null) {
            Navigation.findNavController(getView()).navigate(R.id.navigateFragment);
        }
    }

    @Override
    public void onNavigateLongPress() {
        String[] places = {"Home", "Work", "College"};
        new MaterialAlertDialogBuilder(requireContext())
                .setTitle("Saved Places (Phase 5)")
                .setItems(places, (d, which) -> onOpenNavigateTab())
                .show();
    }

    @Override
    public void onOpenRidesTab() {
        if (getView() != null) {
            Navigation.findNavController(getView()).navigate(R.id.ridesFragment);
        }
    }

    @Override
    public void onOpenSettingsTab() {
        if (getView() != null) {
            Navigation.findNavController(getView()).navigate(R.id.settingsFragment);
        }
    }

    @Override
    public void onOpenPermissions() {
        if (getView() != null) {
            Navigation.findNavController(getView()).navigate(R.id.action_home_to_permissions);
        }
    }

    @Override
    public void onOpenBluetoothManager() {
        if (getView() != null) {
            Navigation.findNavController(getView()).navigate(R.id.action_home_to_bluetooth);
        }
    }

    @Override
    public void onOpenVoiceAssistant() {
        if (getView() != null) {
            Navigation.findNavController(getView()).navigate(R.id.action_home_to_voice);
        }
    }

    @Override
    public void onOpenMaintenance() {
        if (getView() != null) {
            Navigation.findNavController(getView()).navigate(R.id.action_home_to_maintenance);
        }
    }

    @Override
    public void onOpenFuel() {
        if (getView() != null) {
            Navigation.findNavController(getView()).navigate(R.id.action_home_to_fuel);
        }
    }

    @Override
    public void onOpenExpenses() {
        if (getView() != null) {
            Navigation.findNavController(getView()).navigate(R.id.action_home_to_expense);
        }
    }

    @Override
    public void onOpenDocuments() {
        if (getView() != null) {
            Navigation.findNavController(getView()).navigate(R.id.action_home_to_documents);
        }
    }

    @Override
    public void onOpenLocationSettings() {
        try {
            startActivity(new Intent(Settings.ACTION_LOCATION_SOURCE_SETTINGS));
        } catch (Exception ignored) {
        }
    }

    @Override
    public void onOpenWeather() {
        try {
            Intent intent = new Intent(Intent.ACTION_VIEW, Uri.parse("https://wttr.in"));
            startActivity(intent);
        } catch (Exception ignored) {
        }
    }

    @Override
    public void onQuickActionPlaceholder(String featureName) {
        Toast.makeText(requireContext(), featureName + " coming soon", Toast.LENGTH_SHORT).show();
    }

    @Override
    public void onEditConfigChanged(List<DashboardCardConfig> updated) {
        viewModel.saveDashboardConfig(updated);
    }

    @Override
    public void onDestroyView() {
        super.onDestroyView();
        binding = null;
    }
}
