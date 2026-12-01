package com.achudh.hnesscompanion.ui.fuel;

import android.net.Uri;
import android.os.Bundle;
import android.text.Editable;
import android.text.TextWatcher;
import android.view.LayoutInflater;
import android.view.View;
import android.view.ViewGroup;
import android.widget.ArrayAdapter;
import android.widget.LinearLayout;
import android.widget.TextView;
import android.widget.Toast;

import androidx.activity.result.ActivityResultLauncher;
import androidx.activity.result.contract.ActivityResultContracts;
import androidx.annotation.NonNull;
import androidx.annotation.Nullable;
import androidx.appcompat.app.AlertDialog;
import androidx.core.content.ContextCompat;
import androidx.fragment.app.Fragment;
import androidx.navigation.Navigation;

import com.achudh.hnesscompanion.R;
import com.achudh.hnesscompanion.data.entity.FuelRecord;
import com.achudh.hnesscompanion.data.repository.FuelRepository;
import com.achudh.hnesscompanion.data.repository.SettingsRepository;
import com.achudh.hnesscompanion.databinding.DialogAddFuelBinding;
import com.achudh.hnesscompanion.databinding.FragmentFuelBinding;
import com.achudh.hnesscompanion.fuel.FuelMileageCalculator;
import com.achudh.hnesscompanion.util.OdometerValidator;
import com.achudh.hnesscompanion.util.UnitConverter;
import com.github.mikephil.charting.data.Entry;
import com.github.mikephil.charting.data.LineData;
import com.github.mikephil.charting.data.LineDataSet;
import com.google.android.material.card.MaterialCardView;
import com.google.android.material.dialog.MaterialAlertDialogBuilder;

import java.io.OutputStream;
import java.nio.charset.StandardCharsets;
import java.text.DateFormat;
import java.util.ArrayList;
import java.util.Collections;
import java.util.Date;
import java.util.List;
import java.util.Locale;

/**
 * Module H: Fuel Management (full-to-full mileage, linked Petrol expense, CSV export).
 */
public class FuelFragment extends Fragment {

    private FragmentFuelBinding binding;
    private FuelRepository fuelRepo;
    private List<FuelRecord> ascRecords = new ArrayList<>();
    private FuelMileageCalculator.Summary summary = new FuelMileageCalculator.Summary();
    private String currencySymbol = "₹";
    private String distanceUnit = UnitConverter.DIST_KM;

    private final ActivityResultLauncher<String> exportCsvLauncher =
            registerForActivityResult(new ActivityResultContracts.CreateDocument("text/csv"), uri -> {
                if (uri != null) writeCsv(uri);
            });

    @Nullable
    @Override
    public View onCreateView(@NonNull LayoutInflater inflater, @Nullable ViewGroup container,
                             @Nullable Bundle savedInstanceState) {
        binding = FragmentFuelBinding.inflate(inflater, container, false);
        return binding.getRoot();
    }

    @Override
    public void onViewCreated(@NonNull View view, @Nullable Bundle savedInstanceState) {
        super.onViewCreated(view, savedInstanceState);
        fuelRepo = new FuelRepository(requireContext());

        binding.btnBack.setOnClickListener(v -> Navigation.findNavController(v).navigateUp());
        binding.btnAddFuel.setOnClickListener(v -> showAddFuelDialog(null));
        binding.btnExportFuelCsv.setOnClickListener(v -> exportCsvLauncher.launch("fuel_log.csv"));

        new SettingsRepository(requireContext()).observeSettings().observe(getViewLifecycleOwner(), s -> {
            if (s != null) {
                currencySymbol = s.currencySymbol;
                distanceUnit = s.distanceUnit;
                renderAll();
            }
        });

        fuelRepo.observeAllAsc().observe(getViewLifecycleOwner(), list -> {
            ascRecords = list != null ? list : new ArrayList<>();
            summary = FuelMileageCalculator.calculate(ascRecords);
            renderAll();
        });
    }

    private void renderAll() {
        if (binding == null) return;
        if (summary.validMileages.isEmpty()) {
            binding.tvMileageSummary.setText(summary.unavailableReason);
        } else {
            binding.tvMileageSummary.setText(String.format(Locale.getDefault(),
                    "Distance-weighted avg: %.1f km/l\nMean of %d segments: %.1f km/l\nBest: %.1f km/l · Worst: %.1f km/l",
                    summary.weightedKmPerLitre,
                    summary.validMileages.size(),
                    summary.meanKmPerLitre,
                    summary.bestKmPerLitre,
                    summary.worstKmPerLitre));
        }

        List<Entry> entries = new ArrayList<>();
        for (int i = 0; i < summary.validMileages.size(); i++) {
            entries.add(new Entry(i + 1, summary.validMileages.get(i).floatValue()));
        }
        int textColor = ContextCompat.getColor(requireContext(), R.color.dark_on_surface_variant);
        LineDataSet set = new LineDataSet(entries, "km/l");
        set.setColor(ContextCompat.getColor(requireContext(), R.color.honda_red_light));
        set.setValueTextColor(textColor);
        set.setLineWidth(2f);
        binding.chartMileage.setData(entries.isEmpty() ? null : new LineData(set));
        binding.chartMileage.getDescription().setEnabled(false);
        binding.chartMileage.getAxisRight().setEnabled(false);
        binding.chartMileage.getAxisLeft().setTextColor(textColor);
        binding.chartMileage.getXAxis().setTextColor(textColor);
        binding.chartMileage.getLegend().setTextColor(textColor);
        binding.chartMileage.invalidate();

        binding.fuelHistoryContainer.removeAllViews();
        binding.tvFuelEmpty.setVisibility(ascRecords.isEmpty() ? View.VISIBLE : View.GONE);
        List<FuelRecord> desc = new ArrayList<>(ascRecords);
        Collections.reverse(desc);
        DateFormat df = DateFormat.getDateInstance(DateFormat.MEDIUM);

        for (FuelRecord rec : desc) {
            MaterialCardView card = new MaterialCardView(requireContext());
            LinearLayout.LayoutParams lp = new LinearLayout.LayoutParams(
                    ViewGroup.LayoutParams.MATCH_PARENT, ViewGroup.LayoutParams.WRAP_CONTENT);
            lp.bottomMargin = 16;
            card.setLayoutParams(lp);
            card.setRadius(24f);

            LinearLayout box = new LinearLayout(requireContext());
            box.setOrientation(LinearLayout.VERTICAL);
            box.setPadding(28, 22, 28, 22);

            TextView title = new TextView(requireContext());
            title.setText(String.format(Locale.getDefault(), "%.2f L · %s%s",
                    rec.litresMilli / 1000.0,
                    UnitConverter.formatCurrency(rec.totalCostPaise, currencySymbol),
                    rec.isFullTank ? " (Full)" : " (Partial)"));
            title.setTextSize(15f);
            box.addView(title);

            FuelMileageCalculator.SegmentResult seg = summary.perRecord.get(rec.id);
            String mileageNote = "";
            if (seg != null) {
                mileageNote = seg.valid
                        ? String.format(Locale.getDefault(), " · %.1f km/l", seg.mileageKmPerLitre)
                        : " · " + seg.reason;
            }
            TextView sub = new TextView(requireContext());
            sub.setText(df.format(new Date(rec.timestampMillis))
                    + " · " + UnitConverter.formatOdometerTenths(rec.odometerTenthsKm, distanceUnit)
                    + mileageNote);
            box.addView(sub);

            card.setOnClickListener(v -> showAddFuelDialog(rec));
            card.setOnLongClickListener(v -> {
                new MaterialAlertDialogBuilder(requireContext())
                        .setTitle("Delete Fuel Entry?")
                        .setMessage("This will recalculate mileage and remove the linked Petrol expense.")
                        .setNegativeButton(android.R.string.cancel, null)
                        .setPositiveButton("Delete", (d, w) -> fuelRepo.deleteFuelRecord(rec.id, null))
                        .show();
                return true;
            });

            card.addView(box);
            binding.fuelHistoryContainer.addView(card);
        }
    }

    private void showAddFuelDialog(@Nullable FuelRecord existing) {
        DialogAddFuelBinding dBinding = DialogAddFuelBinding.inflate(getLayoutInflater());
        fuelRepo.getRecentStations(stations -> {
            if (isAdded() && stations != null && !stations.isEmpty()) {
                dBinding.etFuelStation.setAdapter(new ArrayAdapter<>(
                        requireContext(), android.R.layout.simple_dropdown_item_1line, stations));
            }
        });

        TextWatcher autoTotal = new TextWatcher() {
            @Override public void beforeTextChanged(CharSequence s, int start, int count, int after) {}
            @Override public void onTextChanged(CharSequence s, int start, int before, int count) {}
            @Override public void afterTextChanged(Editable s) {
                try {
                    double l = Double.parseDouble(dBinding.etFuelLitres.getText().toString().trim());
                    double p = Double.parseDouble(dBinding.etFuelPrice.getText().toString().trim());
                    dBinding.etFuelTotal.setText(String.format(Locale.US, "%.2f", l * p));
                } catch (Exception ignored) {
                }
            }
        };
        dBinding.etFuelLitres.addTextChangedListener(autoTotal);
        dBinding.etFuelPrice.addTextChangedListener(autoTotal);

        if (existing != null) {
            dBinding.etFuelOdo.setText(String.format(Locale.US, "%.1f", existing.odometerTenthsKm / 10.0));
            dBinding.etFuelLitres.setText(String.format(Locale.US, "%.2f", existing.litresMilli / 1000.0));
            dBinding.etFuelPrice.setText(String.format(Locale.US, "%.2f", existing.pricePerLitrePaise / 100.0));
            dBinding.etFuelTotal.setText(String.format(Locale.US, "%.2f", existing.totalCostPaise / 100.0));
            dBinding.etFuelStation.setText(existing.station);
            dBinding.switchFullTank.setChecked(existing.isFullTank);
        }

        AlertDialog dialog = new MaterialAlertDialogBuilder(requireContext())
                .setTitle(existing == null ? "Add Fuel Fill-up" : "Edit Fuel Fill-up")
                .setView(dBinding.getRoot())
                .setNegativeButton(android.R.string.cancel, null)
                .setPositiveButton("Save", null)
                .create();

        dialog.setOnShowListener(d -> dialog.getButton(AlertDialog.BUTTON_POSITIVE).setOnClickListener(v -> {
            long odo = OdometerValidator.parseKmToTenths(
                    dBinding.etFuelOdo.getText() != null ? dBinding.etFuelOdo.getText().toString() : "");
            if (odo <= 0) {
                dBinding.tilFuelOdo.setError("Enter valid odometer");
                return;
            }
            double litres;
            double price;
            try {
                litres = Double.parseDouble(dBinding.etFuelLitres.getText().toString().trim());
                price = Double.parseDouble(dBinding.etFuelPrice.getText().toString().trim());
            } catch (Exception e) {
                dBinding.tilFuelLitres.setError("Enter litres & price");
                return;
            }
            if (litres <= 0 || price <= 0) {
                dBinding.tilFuelLitres.setError("Must be > 0");
                return;
            }
            double total = litres * price;
            try {
                total = Double.parseDouble(dBinding.etFuelTotal.getText().toString().trim());
            } catch (Exception ignored) {
            }

            FuelRecord rec = existing != null ? existing : new FuelRecord();
            if (existing == null) rec.timestampMillis = System.currentTimeMillis();
            rec.odometerTenthsKm = odo;
            rec.litresMilli = Math.round(litres * 1000.0);
            rec.pricePerLitrePaise = UnitConverter.rupeesToPaise(price);
            rec.totalCostPaise = UnitConverter.rupeesToPaise(total);
            rec.station = dBinding.etFuelStation.getText() != null ? dBinding.etFuelStation.getText().toString().trim() : "";
            rec.isFullTank = dBinding.switchFullTank.isChecked();

            fuelRepo.saveFuelRecord(rec, null);
            dialog.dismiss();
        }));
        dialog.show();
    }

    private void writeCsv(Uri uri) {
        StringBuilder sb = new StringBuilder("timestamp_ms,odometer_km,litres,price_per_litre,total_cost,full_tank,station\n");
        for (FuelRecord r : ascRecords) {
            sb.append(r.timestampMillis).append(',')
                    .append(String.format(Locale.US, "%.1f", r.odometerTenthsKm / 10.0)).append(',')
                    .append(String.format(Locale.US, "%.3f", r.litresMilli / 1000.0)).append(',')
                    .append(String.format(Locale.US, "%.2f", r.pricePerLitrePaise / 100.0)).append(',')
                    .append(String.format(Locale.US, "%.2f", r.totalCostPaise / 100.0)).append(',')
                    .append(r.isFullTank).append(',')
                    .append(r.station.replace(",", " ")).append('\n');
        }
        try (OutputStream os = requireContext().getContentResolver().openOutputStream(uri)) {
            if (os != null) {
                os.write(sb.toString().getBytes(StandardCharsets.UTF_8));
                Toast.makeText(requireContext(), "Fuel CSV exported", Toast.LENGTH_SHORT).show();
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
