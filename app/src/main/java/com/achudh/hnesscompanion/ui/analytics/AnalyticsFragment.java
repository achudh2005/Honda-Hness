package com.achudh.hnesscompanion.ui.analytics;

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
import androidx.fragment.app.Fragment;
import androidx.navigation.Navigation;

import com.achudh.hnesscompanion.R;
import com.achudh.hnesscompanion.analytics.AnalyticsCalculator;
import com.achudh.hnesscompanion.data.db.AppDatabase;
import com.achudh.hnesscompanion.data.entity.MotorcycleProfile;
import com.achudh.hnesscompanion.data.entity.UserSettings;
import com.achudh.hnesscompanion.databinding.FragmentAnalyticsBinding;
import com.achudh.hnesscompanion.util.AppExecutors;
import com.achudh.hnesscompanion.util.UnitConverter;

import java.io.OutputStream;
import java.nio.charset.StandardCharsets;
import java.util.Locale;

/**
 * Module N: Analytics & Reports (N1-N14).
 */
public class AnalyticsFragment extends Fragment {

    private FragmentAnalyticsBinding binding;
    private AnalyticsCalculator.Report report;
    private String distUnit = UnitConverter.DIST_KM;
    private String currencySymbol = "₹";

    private final ActivityResultLauncher<String> exportCsvLauncher =
            registerForActivityResult(new ActivityResultContracts.CreateDocument("text/csv"), uri -> {
                if (uri != null && report != null) writeCsv(uri);
            });

    @Nullable
    @Override
    public View onCreateView(@NonNull LayoutInflater inflater, @Nullable ViewGroup container,
                             @Nullable Bundle savedInstanceState) {
        binding = FragmentAnalyticsBinding.inflate(inflater, container, false);
        return binding.getRoot();
    }

    @Override
    public void onViewCreated(@NonNull View view, @Nullable Bundle savedInstanceState) {
        super.onViewCreated(view, savedInstanceState);
        binding.btnBack.setOnClickListener(v -> Navigation.findNavController(v).navigateUp());
        binding.btnExportAnalyticsCsv.setOnClickListener(v -> exportCsvLauncher.launch("hness_analytics.csv"));
        loadReport();
    }

    private void loadReport() {
        AppExecutors.getInstance().diskIO().execute(() -> {
            AppDatabase db = AppDatabase.getInstance(requireContext());
            UserSettings s = db.userSettingsDao().getSettingsSync();
            MotorcycleProfile p = db.motorcycleProfileDao().getProfileSync();
            if (s != null) {
                distUnit = s.distanceUnit;
                currencySymbol = s.currencySymbol;
            }
            AnalyticsCalculator.Report r = AnalyticsCalculator.compute(
                    db.rideDao().getCompletedRidesSync(),
                    db.fuelDao().getAllAscSync(),
                    db.expenseDao().getAllSync(),
                    System.currentTimeMillis()
            );
            long manualOdo = p != null ? p.currentOdometerTenthsKm : 0L;

            AppExecutors.getInstance().mainThread().execute(() -> {
                if (binding == null) return;
                report = r;
                binding.progressAnalytics.setVisibility(View.GONE);

                if (r.totalRides == 0) {
                    binding.tvRideAnalytics.setText("No completed GPS rides yet.\nManually entered odometer: "
                            + (manualOdo > 0 ? UnitConverter.formatOdometerTenths(manualOdo, distUnit) : "Not set"));
                } else {
                    binding.tvRideAnalytics.setText(String.format(Locale.getDefault(),
                            "Total rides: %d\nTotal GPS-recorded distance: %s\nAverage ride distance: %s\nLongest ride: %s\nAverage ride duration: %s\nManually entered odometer (separate): %s",
                            r.totalRides,
                            UnitConverter.formatDistance(r.totalGpsDistanceMetres, distUnit),
                            UnitConverter.formatDistance(r.avgRideDistanceMetres, distUnit),
                            UnitConverter.formatDistance(r.longestRideMetres, distUnit),
                            UnitConverter.formatDuration(r.avgRideDurationMillis),
                            manualOdo > 0 ? UnitConverter.formatOdometerTenths(manualOdo, distUnit) : "Not set"));
                }

                String mileageStr = r.avgMileageKmPerLitre > 0
                        ? String.format(Locale.getDefault(), "%.1f km/l", r.avgMileageKmPerLitre)
                        : "Not enough data";
                binding.tvExpenseAnalytics.setText(String.format(Locale.getDefault(),
                        "Fuel expenses: %s\nMaintenance expenses: %s\nTotal motorcycle expenses (de-duplicated): %s\nAverage recorded mileage: %s",
                        UnitConverter.formatCurrency(r.fuelExpensesPaise, currencySymbol),
                        UnitConverter.formatCurrency(r.maintenanceExpensesPaise, currencySymbol),
                        UnitConverter.formatCurrency(r.totalExpensesPaise, currencySymbol),
                        mileageStr));

                binding.tvMonthlyComparisons.setText(String.format(Locale.getDefault(),
                        "GPS Distance this month: %s (%s)\nSpend this month: %s (%s)",
                        UnitConverter.formatDistance(r.thisMonthDistanceMetres, distUnit),
                        AnalyticsCalculator.formatPercentChange(r.thisMonthDistanceMetres, r.lastMonthDistanceMetres),
                        UnitConverter.formatCurrency(r.thisMonthSpendPaise, currencySymbol),
                        AnalyticsCalculator.formatPercentChange(r.thisMonthSpendPaise, r.lastMonthSpendPaise)));
            });
        });
    }

    private void writeCsv(Uri uri) {
        String csv = "metric,value\n"
                + "total_rides," + report.totalRides + "\n"
                + "total_gps_distance_m," + report.totalGpsDistanceMetres + "\n"
                + "avg_ride_distance_m," + report.avgRideDistanceMetres + "\n"
                + "longest_ride_m," + report.longestRideMetres + "\n"
                + "fuel_expenses_paise," + report.fuelExpensesPaise + "\n"
                + "maintenance_expenses_paise," + report.maintenanceExpensesPaise + "\n"
                + "total_expenses_paise," + report.totalExpensesPaise + "\n"
                + "avg_mileage_kml," + String.format(Locale.US, "%.2f", report.avgMileageKmPerLitre) + "\n";
        try (OutputStream os = requireContext().getContentResolver().openOutputStream(uri)) {
            if (os != null) {
                os.write(csv.getBytes(StandardCharsets.UTF_8));
                Toast.makeText(requireContext(), "Analytics CSV exported", Toast.LENGTH_SHORT).show();
            }
        } catch (Exception e) {
            Toast.makeText(requireContext(), R.string.state_error_generic, Toast.LENGTH_SHORT).show();
        }
    }

    @Override
    public void onDestroyView() {
        super.onDestroyView();
        binding = null;
    }
}
