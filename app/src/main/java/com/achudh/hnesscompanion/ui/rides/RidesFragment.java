package com.achudh.hnesscompanion.ui.rides;

import android.Manifest;
import android.content.Context;
import android.content.Intent;
import android.content.pm.PackageManager;
import android.location.LocationManager;
import android.os.Bundle;
import android.provider.Settings;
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
import com.achudh.hnesscompanion.data.entity.RideHistory;
import com.achudh.hnesscompanion.data.repository.RideRepository;
import com.achudh.hnesscompanion.data.repository.SettingsRepository;
import com.achudh.hnesscompanion.databinding.FragmentRidesBinding;
import com.achudh.hnesscompanion.databinding.ItemRideHistoryBinding;
import com.achudh.hnesscompanion.service.RideTrackingService;
import com.achudh.hnesscompanion.util.UnitConverter;
import com.github.mikephil.charting.components.XAxis;
import com.github.mikephil.charting.data.BarData;
import com.github.mikephil.charting.data.BarDataSet;
import com.github.mikephil.charting.data.BarEntry;
import com.github.mikephil.charting.formatter.IndexAxisValueFormatter;
import com.google.android.material.dialog.MaterialAlertDialogBuilder;

import java.text.DateFormat;
import java.text.SimpleDateFormat;
import java.util.ArrayList;
import java.util.Calendar;
import java.util.Collections;
import java.util.Date;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Locale;
import java.util.Map;

public class RidesFragment extends Fragment {

    private FragmentRidesBinding binding;
    private RideRepository rideRepository;
    private SettingsRepository settingsRepository;

    private String distanceUnit = UnitConverter.DIST_KM;
    private List<RideHistory> completedRides = new ArrayList<>();
    private RideTrackingService.LiveRideState currentLiveState = new RideTrackingService.LiveRideState();
    private boolean checkedInterrupted = false;

    private final ActivityResultLauncher<String[]> locationPermLauncher =
            registerForActivityResult(new ActivityResultContracts.RequestMultiplePermissions(), res -> {
                if (hasLocationPermission()) {
                    tryStartRide();
                }
            });

    @Nullable
    @Override
    public View onCreateView(@NonNull LayoutInflater inflater, @Nullable ViewGroup container,
                             @Nullable Bundle savedInstanceState) {
        binding = FragmentRidesBinding.inflate(inflater, container, false);
        return binding.getRoot();
    }

    @Override
    public void onViewCreated(@NonNull View view, @Nullable Bundle savedInstanceState) {
        super.onViewCreated(view, savedInstanceState);
        rideRepository = new RideRepository(requireContext());
        settingsRepository = new SettingsRepository(requireContext());

        binding.btnTripPlanner.setOnClickListener(v ->
                Navigation.findNavController(v).navigate(R.id.action_rides_to_trips));

        binding.btnStartRide.setOnClickListener(v -> tryStartRide());
        binding.btnPauseResume.setOnClickListener(v -> {
            if (currentLiveState.state == RideTrackingService.State.PAUSED) {
                RideTrackingService.sendCommand(requireContext(), RideTrackingService.ACTION_RESUME);
            } else {
                RideTrackingService.sendCommand(requireContext(), RideTrackingService.ACTION_PAUSE);
            }
        });
        binding.btnStopRide.setOnClickListener(v -> confirmStopRide());

        binding.togglePeriod.addOnButtonCheckedListener((group, checkedId, isChecked) -> {
            if (isChecked) renderPeriodStats();
        });

        settingsRepository.observeSettings().observe(getViewLifecycleOwner(), s -> {
            if (s != null) {
                distanceUnit = s.distanceUnit;
                renderLiveState(currentLiveState);
                renderPeriodStats();
                renderHistory();
            }
        });

        RideTrackingService.observeLiveState().observe(getViewLifecycleOwner(), state -> {
            if (state != null) {
                currentLiveState = state;
                renderLiveState(state);
                if (!checkedInterrupted && state.state == RideTrackingService.State.IDLE) {
                    checkedInterrupted = true;
                    checkInterruptedRide();
                }
            }
        });

        rideRepository.observeCompletedRides().observe(getViewLifecycleOwner(), rides -> {
            completedRides = rides != null ? rides : new ArrayList<>();
            renderPeriodStats();
            renderHistory();
        });
    }

    private void checkInterruptedRide() {
        rideRepository.checkInterruptedRide(interrupted -> {
            if (interrupted == null || !isAdded()) return;
            rideRepository.getLastLocationTime(interrupted.id, lastTs -> {
                if (!isAdded()) return;
                long ts = lastTs > 0 ? lastTs : interrupted.startTimeMillis;
                String timeStr = DateFormat.getTimeInstance(DateFormat.SHORT).format(new Date(ts));
                new MaterialAlertDialogBuilder(requireContext())
                        .setTitle("Interrupted Ride Found")
                        .setMessage("Your ride was interrupted. Last saved point at " + timeStr + ". Save partial ride or discard?")
                        .setNegativeButton("Discard", (d, w) -> rideRepository.discardRide(interrupted.id, null))
                        .setPositiveButton("Save Partial", (d, w) -> rideRepository.savePartialInterruptedRide(interrupted.id, null))
                        .show();
            });
        });
    }

    private boolean hasLocationPermission() {
        return ContextCompat.checkSelfPermission(requireContext(), Manifest.permission.ACCESS_FINE_LOCATION)
                == PackageManager.PERMISSION_GRANTED;
    }

    private void tryStartRide() {
        if (!hasLocationPermission()) {
            new MaterialAlertDialogBuilder(requireContext())
                    .setTitle("Location Permission Needed")
                    .setMessage(R.string.perm_location_reason)
                    .setNegativeButton(android.R.string.cancel, null)
                    .setPositiveButton(R.string.perm_action_grant, (d, w) ->
                            locationPermLauncher.launch(new String[]{
                                    Manifest.permission.ACCESS_FINE_LOCATION,
                                    Manifest.permission.ACCESS_COARSE_LOCATION
                            }))
                    .show();
            return;
        }
        LocationManager lm = (LocationManager) requireContext().getSystemService(Context.LOCATION_SERVICE);
        if (lm == null || !lm.isLocationEnabled()) {
            new MaterialAlertDialogBuilder(requireContext())
                    .setTitle("Location Services Off")
                    .setMessage("Enable GPS / Location services before starting a ride.")
                    .setNegativeButton(android.R.string.cancel, null)
                    .setPositiveButton(R.string.perm_action_settings, (d, w) ->
                            startActivity(new Intent(Settings.ACTION_LOCATION_SOURCE_SETTINGS)))
                    .show();
            return;
        }
        RideTrackingService.sendCommand(requireContext(), RideTrackingService.ACTION_START);
    }

    private void confirmStopRide() {
        if (currentLiveState.distanceMetres < 100L) {
            new MaterialAlertDialogBuilder(requireContext())
                    .setTitle("Short Ride (< 100 m)")
                    .setMessage("This ride is shorter than 100 m. Save it or discard?")
                    .setNeutralButton("Keep Riding", null)
                    .setNegativeButton("Discard", (d, w) -> {
                        long id = currentLiveState.rideId;
                        RideTrackingService.sendCommand(requireContext(), RideTrackingService.ACTION_STOP);
                        if (id > 0) rideRepository.discardRide(id, null);
                    })
                    .setPositiveButton("Save", (d, w) ->
                            RideTrackingService.sendCommand(requireContext(), RideTrackingService.ACTION_STOP))
                    .show();
            return;
        }
        new MaterialAlertDialogBuilder(requireContext())
                .setTitle("Stop Ride?")
                .setMessage("Finish and save this GPS-recorded ride?")
                .setNegativeButton(android.R.string.cancel, null)
                .setPositiveButton("Stop & Save", (d, w) ->
                        RideTrackingService.sendCommand(requireContext(), RideTrackingService.ACTION_STOP))
                .show();
    }

    private void renderLiveState(RideTrackingService.LiveRideState s) {
        if (binding == null) return;
        boolean active = s.state == RideTrackingService.State.RECORDING || s.state == RideTrackingService.State.PAUSED;

        binding.btnStartRide.setVisibility(active ? View.GONE : View.VISIBLE);
        binding.btnPauseResume.setVisibility(active ? View.VISIBLE : View.GONE);
        binding.btnStopRide.setVisibility(active ? View.VISIBLE : View.GONE);
        binding.liveRoutePreview.setVisibility(active && s.recentPoints.size() >= 2 ? View.VISIBLE : View.GONE);

        if (s.state == RideTrackingService.State.RECORDING) {
            binding.tvRideState.setText("Recording (GPS-based)");
            binding.btnPauseResume.setText("Pause");
        } else if (s.state == RideTrackingService.State.PAUSED) {
            binding.tvRideState.setText("Paused (GPS-based)");
            binding.btnPauseResume.setText("Resume");
        } else {
            binding.tvRideState.setText("Ready (GPS-based)");
        }

        if (s.lastAccuracyMetres > 0) {
            binding.tvGpsAccuracy.setText(String.format(Locale.getDefault(), "GPS ±%.0f m", s.lastAccuracyMetres));
        } else {
            binding.tvGpsAccuracy.setText("");
        }

        binding.tvLiveDistance.setText(UnitConverter.formatDistance(s.distanceMetres, distanceUnit));
        binding.tvLiveDuration.setText(UnitConverter.formatDuration(s.durationMillis));

        double factor = UnitConverter.DIST_MILES.equals(distanceUnit) ? 2.23694 : 3.6;
        String speedUnit = UnitConverter.DIST_MILES.equals(distanceUnit) ? "mph" : "km/h";
        binding.tvLiveSpeeds.setText(String.format(Locale.getDefault(),
                "GPS Avg: %.1f %s · Max: %.1f %s",
                s.avgSpeedMps * factor, speedUnit, s.maxSpeedMps * factor, speedUnit));

        if (active && s.recentPoints.size() >= 2) {
            binding.liveRoutePreview.setPoints(s.recentPoints);
        }
    }

    private void renderPeriodStats() {
        if (binding == null) return;
        int checkedId = binding.togglePeriod.getCheckedButtonId();
        String pattern;
        if (checkedId == R.id.btn_period_day) {
            pattern = "dd MMM";
        } else if (checkedId == R.id.btn_period_month) {
            pattern = "MMM yy";
        } else if (checkedId == R.id.btn_period_year) {
            pattern = "yyyy";
        } else {
            pattern = "'W'w";
        }

        SimpleDateFormat fmt = new SimpleDateFormat(pattern, Locale.getDefault());
        Map<String, Float> buckets = new LinkedHashMap<>();
        long totalDist = 0L;
        for (RideHistory r : completedRides) {
            totalDist += r.distanceMetres;
            String key = fmt.format(new Date(r.startTimeMillis));
            float val = (float) UnitConverter.metresToDisplayDistance(r.distanceMetres, distanceUnit);
            buckets.put(key, (buckets.containsKey(key) ? buckets.get(key) : 0f) + val);
        }

        binding.tvPeriodSummary.setText(String.format(Locale.getDefault(),
                "%d completed rides · Total GPS distance: %s",
                completedRides.size(), UnitConverter.formatDistance(totalDist, distanceUnit)));

        List<String> labels = new ArrayList<>(buckets.keySet());
        Collections.reverse(labels);
        if (labels.size() > 7) {
            labels = labels.subList(labels.size() - 7, labels.size());
        }
        List<BarEntry> entries = new ArrayList<>();
        for (int i = 0; i < labels.size(); i++) {
            entries.add(new BarEntry(i, buckets.get(labels.get(i))));
        }

        int textColor = ContextCompat.getColor(requireContext(), R.color.dark_on_surface_variant);
        int barColor = ContextCompat.getColor(requireContext(), R.color.honda_red_light);
        BarDataSet set = new BarDataSet(entries, distanceUnit);
        set.setColor(barColor);
        set.setValueTextColor(textColor);

        BarData data = new BarData(set);
        binding.chartRides.setData(data);
        binding.chartRides.getDescription().setEnabled(false);
        binding.chartRides.getLegend().setEnabled(false);
        binding.chartRides.getAxisRight().setEnabled(false);
        binding.chartRides.getAxisLeft().setTextColor(textColor);
        XAxis xAxis = binding.chartRides.getXAxis();
        xAxis.setPosition(XAxis.XAxisPosition.BOTTOM);
        xAxis.setGranularity(1f);
        xAxis.setTextColor(textColor);
        xAxis.setValueFormatter(new IndexAxisValueFormatter(labels));
        binding.chartRides.invalidate();
    }

    private void renderHistory() {
        if (binding == null) return;
        binding.ridesListContainer.removeAllViews();
        if (completedRides.isEmpty()) {
            binding.tvRidesEmpty.setVisibility(View.VISIBLE);
            return;
        }
        binding.tvRidesEmpty.setVisibility(View.GONE);
        DateFormat df = DateFormat.getDateTimeInstance(DateFormat.MEDIUM, DateFormat.SHORT);
        for (RideHistory ride : completedRides) {
            ItemRideHistoryBinding item = ItemRideHistoryBinding.inflate(
                    getLayoutInflater(), binding.ridesListContainer, false);
            item.tvRideName.setText(ride.name.isEmpty() ? df.format(new Date(ride.startTimeMillis)) : ride.name);
            item.tvRideStats.setText(UnitConverter.formatDistance(ride.distanceMetres, distanceUnit)
                    + " · " + UnitConverter.formatDuration(ride.durationMillis));
            item.getRoot().setOnClickListener(v -> {
                Bundle args = new Bundle();
                args.putLong("rideId", ride.id);
                Navigation.findNavController(v).navigate(R.id.action_rides_to_detail, args);
            });
            binding.ridesListContainer.addView(item.getRoot());
        }
    }

    @Override
    public void onDestroyView() {
        super.onDestroyView();
        binding = null;
    }
}
