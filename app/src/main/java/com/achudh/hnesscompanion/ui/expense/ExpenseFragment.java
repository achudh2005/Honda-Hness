package com.achudh.hnesscompanion.ui.expense;

import android.net.Uri;
import android.os.Bundle;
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
import com.achudh.hnesscompanion.data.entity.ExpenseRecord;
import com.achudh.hnesscompanion.data.repository.ExpenseRepository;
import com.achudh.hnesscompanion.data.repository.SettingsRepository;
import com.achudh.hnesscompanion.databinding.DialogAddExpenseBinding;
import com.achudh.hnesscompanion.databinding.FragmentExpenseBinding;
import com.achudh.hnesscompanion.export.RideExportHelper;
import com.achudh.hnesscompanion.util.UnitConverter;
import com.github.mikephil.charting.data.PieData;
import com.github.mikephil.charting.data.PieDataSet;
import com.github.mikephil.charting.data.PieEntry;
import com.github.mikephil.charting.utils.ColorTemplate;
import com.google.android.material.button.MaterialButton;
import com.google.android.material.card.MaterialCardView;
import com.google.android.material.dialog.MaterialAlertDialogBuilder;

import java.io.OutputStream;
import java.nio.charset.StandardCharsets;
import java.text.DateFormat;
import java.util.ArrayList;
import java.util.Date;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Locale;
import java.util.Map;

/**
 * Module I: Expense Manager (de-duplicated with Fuel & Maintenance via sourceType/sourceId).
 */
public class ExpenseFragment extends Fragment {

    private FragmentExpenseBinding binding;
    private ExpenseRepository expenseRepo;
    private List<ExpenseRecord> allExpenses = new ArrayList<>();
    private String selectedCategory = "All";
    private String currencySymbol = "₹";

    private final ActivityResultLauncher<String> exportCsvLauncher =
            registerForActivityResult(new ActivityResultContracts.CreateDocument("text/csv"), uri -> {
                if (uri != null) writeCsv(uri);
            });

    @Nullable
    @Override
    public View onCreateView(@NonNull LayoutInflater inflater, @Nullable ViewGroup container,
                             @Nullable Bundle savedInstanceState) {
        binding = FragmentExpenseBinding.inflate(inflater, container, false);
        return binding.getRoot();
    }

    @Override
    public void onViewCreated(@NonNull View view, @Nullable Bundle savedInstanceState) {
        super.onViewCreated(view, savedInstanceState);
        expenseRepo = new ExpenseRepository(requireContext());

        binding.btnBack.setOnClickListener(v -> Navigation.findNavController(v).navigateUp());
        binding.btnAddExpense.setOnClickListener(v -> showAddExpenseDialog(null));
        binding.btnFilterCategory.setOnClickListener(v -> showCategoryFilterDialog());
        binding.btnExportExpenseCsv.setOnClickListener(v -> exportCsvLauncher.launch("expenses.csv"));

        new SettingsRepository(requireContext()).observeSettings().observe(getViewLifecycleOwner(), s -> {
            if (s != null) {
                currencySymbol = s.currencySymbol;
                renderAll();
            }
        });

        expenseRepo.observeAll().observe(getViewLifecycleOwner(), list -> {
            allExpenses = list != null ? list : new ArrayList<>();
            renderAll();
        });
    }

    private void renderAll() {
        if (binding == null) return;
        long totalAllPaise = 0L;
        Map<String, Long> byCat = new LinkedHashMap<>();
        List<ExpenseRecord> filtered = new ArrayList<>();

        for (ExpenseRecord e : allExpenses) {
            totalAllPaise += e.amountPaise;
            byCat.put(e.category, (byCat.containsKey(e.category) ? byCat.get(e.category) : 0L) + e.amountPaise);
            if ("All".equals(selectedCategory) || selectedCategory.equals(e.category)) {
                filtered.add(e);
            }
        }

        binding.tvExpenseTotals.setText(String.format(Locale.getDefault(),
                "Total Ownership Expenses: %s (%d records)\nIncludes synced Petrol & Service records without double-counting.",
                UnitConverter.formatCurrency(totalAllPaise, currencySymbol), allExpenses.size()));

        List<PieEntry> entries = new ArrayList<>();
        for (Map.Entry<String, Long> en : byCat.entrySet()) {
            if (en.getValue() > 0) {
                entries.add(new PieEntry(en.getValue() / 100f, en.getKey()));
            }
        }
        int textColor = ContextCompat.getColor(requireContext(), R.color.dark_on_surface);
        PieDataSet set = new PieDataSet(entries, "");
        set.setColors(ColorTemplate.MATERIAL_COLORS);
        set.setValueTextColor(textColor);
        binding.chartExpenses.setData(entries.isEmpty() ? null : new PieData(set));
        binding.chartExpenses.getDescription().setEnabled(false);
        binding.chartExpenses.getLegend().setTextColor(textColor);
        binding.chartExpenses.setHoleColor(android.graphics.Color.TRANSPARENT);
        binding.chartExpenses.invalidate();

        binding.expenseListContainer.removeAllViews();
        binding.tvExpenseEmpty.setVisibility(filtered.isEmpty() ? View.VISIBLE : View.GONE);
        DateFormat df = DateFormat.getDateInstance(DateFormat.MEDIUM);

        for (ExpenseRecord e : filtered) {
            MaterialCardView card = new MaterialCardView(requireContext());
            LinearLayout.LayoutParams lp = new LinearLayout.LayoutParams(
                    ViewGroup.LayoutParams.MATCH_PARENT, ViewGroup.LayoutParams.WRAP_CONTENT);
            lp.bottomMargin = 16;
            card.setLayoutParams(lp);
            card.setRadius(24f);

            LinearLayout box = new LinearLayout(requireContext());
            box.setOrientation(LinearLayout.VERTICAL);
            box.setPadding(28, 22, 28, 22);

            boolean isLinked = !ExpenseRecord.SOURCE_MANUAL.equals(e.sourceType);
            TextView title = new TextView(requireContext());
            title.setText(e.category + " · " + UnitConverter.formatCurrency(e.amountPaise, currencySymbol)
                    + (isLinked ? " [Linked]" : ""));
            title.setTextSize(15f);
            box.addView(title);

            TextView sub = new TextView(requireContext());
            sub.setText(df.format(new Date(e.dateMillis)) + (e.notes.isEmpty() ? "" : " · " + e.notes));
            box.addView(sub);

            if (isLinked) {
                MaterialButton openSrc = new MaterialButton(requireContext(), null, com.google.android.material.R.attr.borderlessButtonStyle);
                openSrc.setText("Open source (" + e.sourceType + ")");
                openSrc.setOnClickListener(v -> {
                    if (ExpenseRecord.SOURCE_FUEL.equals(e.sourceType)) {
                        Navigation.findNavController(v).navigate(R.id.fuelFragment);
                    } else {
                        Navigation.findNavController(v).navigate(R.id.maintenanceFragment);
                    }
                });
                box.addView(openSrc);
            } else {
                card.setOnClickListener(v -> showAddExpenseDialog(e));
                card.setOnLongClickListener(v -> {
                    new MaterialAlertDialogBuilder(requireContext())
                            .setTitle("Delete Expense?")
                            .setMessage("Delete this manual expense record?")
                            .setNegativeButton(android.R.string.cancel, null)
                            .setPositiveButton("Delete", (d, w) -> expenseRepo.deleteManualExpense(e.id, null))
                            .show();
                    return true;
                });
            }

            card.addView(box);
            binding.expenseListContainer.addView(card);
        }
    }

    private void showCategoryFilterDialog() {
        List<String> opts = new ArrayList<>();
        opts.add("All");
        for (String c : ExpenseRecord.CATEGORIES) opts.add(c);
        new MaterialAlertDialogBuilder(requireContext())
                .setTitle("Filter Category")
                .setItems(opts.toArray(new String[0]), (d, which) -> {
                    selectedCategory = opts.get(which);
                    binding.btnFilterCategory.setText("Category: " + selectedCategory);
                    renderAll();
                })
                .show();
    }

    private void showAddExpenseDialog(@Nullable ExpenseRecord existing) {
        DialogAddExpenseBinding dBinding = DialogAddExpenseBinding.inflate(getLayoutInflater());
        ArrayAdapter<String> adapter = new ArrayAdapter<>(
                requireContext(), android.R.layout.simple_spinner_dropdown_item, ExpenseRecord.CATEGORIES);
        dBinding.spinnerExpCategory.setAdapter(adapter);

        if (existing != null) {
            for (int i = 0; i < ExpenseRecord.CATEGORIES.length; i++) {
                if (ExpenseRecord.CATEGORIES[i].equals(existing.category)) {
                    dBinding.spinnerExpCategory.setSelection(i);
                    break;
                }
            }
            dBinding.etExpAmount.setText(String.format(Locale.US, "%.2f", existing.amountPaise / 100.0));
            dBinding.etExpNotes.setText(existing.notes);
        }

        AlertDialog dialog = new MaterialAlertDialogBuilder(requireContext())
                .setTitle(existing == null ? "Add Expense" : "Edit Expense")
                .setView(dBinding.getRoot())
                .setNegativeButton(android.R.string.cancel, null)
                .setPositiveButton("Save", null)
                .create();

        dialog.setOnShowListener(d -> dialog.getButton(AlertDialog.BUTTON_POSITIVE).setOnClickListener(v -> {
            double amt;
            try {
                amt = Double.parseDouble(dBinding.etExpAmount.getText().toString().trim());
            } catch (Exception e) {
                dBinding.tilExpAmount.setError("Enter valid amount");
                return;
            }
            if (amt <= 0) {
                dBinding.tilExpAmount.setError("Amount must be > 0");
                return;
            }
            ExpenseRecord rec = existing != null ? existing : new ExpenseRecord();
            if (existing == null) rec.dateMillis = System.currentTimeMillis();
            rec.category = ExpenseRecord.CATEGORIES[dBinding.spinnerExpCategory.getSelectedItemPosition()];
            rec.amountPaise = UnitConverter.rupeesToPaise(amt);
            rec.notes = dBinding.etExpNotes.getText() != null ? dBinding.etExpNotes.getText().toString().trim() : "";

            expenseRepo.saveManualExpense(rec, null);
            dialog.dismiss();
        }));
        dialog.show();
    }

    private void writeCsv(Uri uri) {
        StringBuilder sb = new StringBuilder("date_ms,category,amount,source,notes\n");
        for (ExpenseRecord e : allExpenses) {
            sb.append(e.dateMillis).append(',')
                    .append(RideExportHelper.escapeCsv(e.category)).append(',')
                    .append(String.format(Locale.US, "%.2f", e.amountPaise / 100.0)).append(',')
                    .append(e.sourceType).append(',')
                    .append(RideExportHelper.escapeCsv(e.notes)).append('\n');
        }
        try (OutputStream os = requireContext().getContentResolver().openOutputStream(uri)) {
            if (os != null) {
                os.write(sb.toString().getBytes(StandardCharsets.UTF_8));
                Toast.makeText(requireContext(), "Expenses CSV exported", Toast.LENGTH_SHORT).show();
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
