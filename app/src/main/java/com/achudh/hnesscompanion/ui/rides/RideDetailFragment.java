package com.achudh.hnesscompanion.ui.rides;

import android.content.Intent;
import android.net.Uri;
import android.os.Bundle;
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

import com.achudh.hnesscompanion.R;
import com.achudh.hnesscompanion.data.entity.RideHistory;
import com.achudh.hnesscompanion.data.entity.RideLocation;
import com.achudh.hnesscompanion.data.repository.RideRepository;
import com.achudh.hnesscompanion.data.repository.SettingsRepository;
import com.achudh.hnesscompanion.databinding.FragmentRideDetailBinding;
import com.achudh.hnesscompanion.export.RideExportHelper;
import com.achudh.hnesscompanion.util.UnitConverter;
import com.github.mikephil.charting.data.Entry;
import com.github.mikephil.charting.data.LineData;
import com.github.mikephil.charting.data.LineDataSet;
import com.google.android.material.dialog.MaterialAlertDialogBuilder;

import java.io.OutputStream;
import java.nio.charset.StandardCharsets;
import java.text.DateFormat;
import java.util.ArrayList;
import java.util.Date;
import java.util.List;
import java.util.Locale;

public class RideDetailFragment extends Fragment {

    private FragmentRideDetailBinding binding;
    private RideRepository rideRepository;
    private long rideId = -1L;
    private RideHistory currentRide;
    private List<RideLocation> currentPoints = new ArrayList<>();
    private String distanceUnit = UnitConverter.DIST_KM;
    private boolean initializedInputs = false;

    private final ActivityResultLauncher<String> exportCsvLauncher =
            registerForActivityResult(new ActivityResultContracts.CreateDocument("text/csv"), uri -> {
                if (uri != null) writeTextToUri(uri, RideExportHelper.buildPointsCsv(currentPoints));
            });

    private final ActivityResultLauncher<String> exportGpxLauncher =
            registerForActivityResult(new ActivityResultContracts.CreateDocument("application/gpx+xml"), uri -> {
                if (uri != null) writeTextToUri(uri, RideExportHelper.buildRideGpx(currentRide, currentPoints));
            });

    @Nullable
    @Override
    public View onCreateView(@NonNull LayoutInflater inflater, @Nullable ViewGroup container,
                             @Nullable Bundle savedInstanceState) {
        binding = FragmentRideDetailBinding.inflate(inflater, container, false);
        return binding.getRoot();
    }

    @Override
    public void onViewCreated(@NonNull View view, @Nullable Bundle savedInstanceState) {
        super.onViewCreated(view, savedInstanceState);
        rideId = getArguments() != null ? getArguments().getLong("rideId", -1L) : -1L;
        rideRepository = new RideRepository(requireContext());

        binding.btnBack.setOnClickListener(v -> Navigation.findNavController(v).navigateUp());
        binding.btnSaveNotes.setOnClickListener(v -> {
            String name = binding.etRideName.getText() != null ? binding.etRideName.getText().toString() : "";
            String notes = binding.etRideNotes.getText() != null ? binding.etRideNotes.getText().toString() : "";
            rideRepository.updateRideMetadata(rideId, name, notes, () -> {
                if (isAdded()) Toast.makeText(requireContext(), "Ride updated", Toast.LENGTH_SHORT).show();
            });
        });

        binding.btnExportCsv.setOnClickListener(v -> exportCsvLauncher.launch("ride_" + rideId + ".csv"));
        binding.btnExportGpx.setOnClickListener(v -> exportGpxLauncher.launch("ride_" + rideId + ".gpx"));
        binding.btnShareSummary.setOnClickListener(v -> shareSummary());
        binding.btnDeleteRide.setOnClickListener(v -> confirmDelete());

        new SettingsRepository(requireContext()).observeSettings().observe(getViewLifecycleOwner(), s -> {
            if (s != null) {
                distanceUnit = s.distanceUnit;
                renderRideStats();
            }
        });

        rideRepository.observeRide(rideId).observe(getViewLifecycleOwner(), ride -> {
            currentRide = ride;
            if (ride != null && !initializedInputs && binding != null) {
                initializedInputs = true;
                binding.etRideName.setText(ride.name);
                binding.etRideNotes.setText(ride.notes);
            }
            renderRideStats();
        });

        rideRepository.observeLocations(rideId).observe(getViewLifecycleOwner(), pts -> {
            currentPoints = pts != null ? pts : new ArrayList<>();
            if (binding != null) {
                binding.routePreview.setPoints(currentPoints);
                renderSpeedChart();
            }
        });
    }

    private void renderRideStats() {
        if (binding == null || currentRide == null) return;
        DateFormat df = DateFormat.getDateTimeInstance(DateFormat.MEDIUM, DateFormat.SHORT);
        double factor = UnitConverter.DIST_MILES.equals(distanceUnit) ? 2.23694 : 3.6;
        String speedUnit = UnitConverter.DIST_MILES.equals(distanceUnit) ? "mph" : "km/h";

        String text = String.format(Locale.getDefault(),
                "Start: %s\nEnd: %s\nGPS-recorded distance: %s\nDuration (excl. pauses): %s\nGPS Avg speed: %.1f %s\nGPS Max speed: %.1f %s\nPauses: %d · Points: %d",
                df.format(new Date(currentRide.startTimeMillis)),
                currentRide.endTimeMillis > 0 ? df.format(new Date(currentRide.endTimeMillis)) : "—",
                UnitConverter.formatDistance(currentRide.distanceMetres, distanceUnit),
                UnitConverter.formatDuration(currentRide.durationMillis),
                currentRide.avgSpeedMps * factor, speedUnit,
                currentRide.maxSpeedMps * factor, speedUnit,
                currentRide.pauseCount,
                currentPoints.size());
        binding.tvDetailStats.setText(text);
    }

    private void renderSpeedChart() {
        if (binding == null || currentPoints.isEmpty()) return;
        double factor = UnitConverter.DIST_MILES.equals(distanceUnit) ? 2.23694 : 3.6;
        List<Entry> entries = new ArrayList<>();
        long t0 = currentPoints.get(0).timestampMillis;
        for (RideLocation p : currentPoints) {
            float mins = (p.timestampMillis - t0) / 60000f;
            entries.add(new Entry(mins, (float) (p.speedMps * factor)));
        }
        int textColor = ContextCompat.getColor(requireContext(), R.color.dark_on_surface_variant);
        LineDataSet set = new LineDataSet(entries, "GPS Speed");
        set.setColor(ContextCompat.getColor(requireContext(), R.color.honda_red_light));
        set.setDrawCircles(false);
        set.setDrawValues(false);
        set.setLineWidth(2f);

        binding.chartSpeed.setData(new LineData(set));
        binding.chartSpeed.getDescription().setEnabled(false);
        binding.chartSpeed.getLegend().setTextColor(textColor);
        binding.chartSpeed.getAxisRight().setEnabled(false);
        binding.chartSpeed.getAxisLeft().setTextColor(textColor);
        binding.chartSpeed.getXAxis().setTextColor(textColor);
        binding.chartSpeed.invalidate();
    }

    private void writeTextToUri(Uri uri, String content) {
        try (OutputStream os = requireContext().getContentResolver().openOutputStream(uri)) {
            if (os != null) {
                os.write(content.getBytes(StandardCharsets.UTF_8));
                Toast.makeText(requireContext(), "Exported successfully", Toast.LENGTH_SHORT).show();
            }
        } catch (Exception e) {
            Toast.makeText(requireContext(), R.string.state_error_generic, Toast.LENGTH_SHORT).show();
        }
    }

    private void shareSummary() {
        if (currentRide == null) return;
        String summary = currentRide.name + "\n" + binding.tvDetailStats.getText().toString();
        Intent share = new Intent(Intent.ACTION_SEND);
        share.setType("text/plain");
        share.putExtra(Intent.EXTRA_TEXT, summary);
        startActivity(Intent.createChooser(share, "Share Ride Summary"));
    }

    private void confirmDelete() {
        new MaterialAlertDialogBuilder(requireContext())
                .setTitle("Delete Ride?")
                .setMessage("This will permanently delete this ride and all its GPS track points.")
                .setNegativeButton(android.R.string.cancel, null)
                .setPositiveButton("Delete", (d, w) -> rideRepository.discardRide(rideId, () -> {
                    if (getView() != null) Navigation.findNavController(getView()).navigateUp();
                }))
                .show();
    }

    @Override
    public void onDestroyView() {
        super.onDestroyView();
        binding = null;
    }
}
