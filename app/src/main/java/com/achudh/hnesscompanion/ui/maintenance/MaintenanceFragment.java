package com.achudh.hnesscompanion.ui.maintenance;

import android.os.Bundle;
import android.view.LayoutInflater;
import android.view.View;
import android.view.ViewGroup;
import android.widget.LinearLayout;
import android.widget.TextView;
import android.widget.Toast;

import androidx.annotation.NonNull;
import androidx.annotation.Nullable;
import androidx.appcompat.app.AlertDialog;
import androidx.core.content.ContextCompat;
import androidx.fragment.app.Fragment;
import androidx.navigation.Navigation;

import com.achudh.hnesscompanion.R;
import com.achudh.hnesscompanion.data.entity.MaintenanceRecord;
import com.achudh.hnesscompanion.data.entity.MaintenanceReminder;
import com.achudh.hnesscompanion.data.entity.MotorcycleProfile;
import com.achudh.hnesscompanion.data.repository.MaintenanceRepository;
import com.achudh.hnesscompanion.data.repository.MotorcycleRepository;
import com.achudh.hnesscompanion.data.repository.SettingsRepository;
import com.achudh.hnesscompanion.databinding.DialogAddServiceBinding;
import com.achudh.hnesscompanion.databinding.FragmentMaintenanceBinding;
import com.achudh.hnesscompanion.maintenance.ReminderStatusHelper;
import com.achudh.hnesscompanion.notifications.MaintenanceCheckWorker;
import com.achudh.hnesscompanion.util.OdometerValidator;
import com.achudh.hnesscompanion.util.UnitConverter;
import com.google.android.material.button.MaterialButton;
import com.google.android.material.card.MaterialCardView;
import com.google.android.material.dialog.MaterialAlertDialogBuilder;

import java.text.DateFormat;
import java.util.ArrayList;
import java.util.Date;
import java.util.List;
import java.util.Locale;
import java.util.concurrent.TimeUnit;

/**
 * Module G: Maintenance Manager (reminders, WorkManager check, service history).
 */
public class MaintenanceFragment extends Fragment {

    private FragmentMaintenanceBinding binding;
    private MaintenanceRepository maintRepo;
    private MotorcycleProfile currentProfile = new MotorcycleProfile();
    private String currencySymbol = "₹";
    private String distanceUnit = UnitConverter.DIST_KM;
    private List<MaintenanceReminder> reminders = new ArrayList<>();
    private List<MaintenanceRecord> records = new ArrayList<>();

    @Nullable
    @Override
    public View onCreateView(@NonNull LayoutInflater inflater, @Nullable ViewGroup container,
                             @Nullable Bundle savedInstanceState) {
        binding = FragmentMaintenanceBinding.inflate(inflater, container, false);
        return binding.getRoot();
    }

    @Override
    public void onViewCreated(@NonNull View view, @Nullable Bundle savedInstanceState) {
        super.onViewCreated(view, savedInstanceState);
        maintRepo = new MaintenanceRepository(requireContext());
        maintRepo.ensureDefaultReminders();

        binding.btnBack.setOnClickListener(v -> Navigation.findNavController(v).navigateUp());
        binding.btnAddService.setOnClickListener(v -> showAddServiceDialog(null));
        binding.btnAddReminder.setOnClickListener(v -> showAddCustomReminderDialog());
        binding.btnRunCheckNow.setOnClickListener(v -> {
            MaintenanceCheckWorker.runNow(requireContext());
            Toast.makeText(requireContext(), "Maintenance check triggered", Toast.LENGTH_SHORT).show();
        });

        new SettingsRepository(requireContext()).observeSettings().observe(getViewLifecycleOwner(), s -> {
            if (s != null) {
                currencySymbol = s.currencySymbol;
                distanceUnit = s.distanceUnit;
                renderReminders();
                renderRecords();
            }
        });

        new MotorcycleRepository(requireContext()).observeProfile().observe(getViewLifecycleOwner(), p -> {
            if (p != null) {
                currentProfile = p;
                renderReminders();
            }
        });

        maintRepo.observeAllReminders().observe(getViewLifecycleOwner(), list -> {
            reminders = list != null ? list : new ArrayList<>();
            renderReminders();
        });

        maintRepo.observeAllRecords().observe(getViewLifecycleOwner(), list -> {
            records = list != null ? list : new ArrayList<>();
            renderRecords();
        });
    }

    private void renderReminders() {
        if (binding == null) return;
        binding.remindersContainer.removeAllViews();
        long now = System.currentTimeMillis();
        long odo = currentProfile.currentOdometerTenthsKm;

        for (MaintenanceReminder r : reminders) {
            ReminderStatusHelper.Evaluation eval = ReminderStatusHelper.evaluate(r, odo, now);

            MaterialCardView card = new MaterialCardView(requireContext());
            LinearLayout.LayoutParams lp = new LinearLayout.LayoutParams(
                    ViewGroup.LayoutParams.MATCH_PARENT, ViewGroup.LayoutParams.WRAP_CONTENT);
            lp.bottomMargin = 18;
            card.setLayoutParams(lp);
            card.setRadius(24f);

            LinearLayout box = new LinearLayout(requireContext());
            box.setOrientation(LinearLayout.VERTICAL);
            box.setPadding(28, 24, 28, 24);

            TextView title = new TextView(requireContext());
            title.setText(r.title);
            title.setTextSize(16f);
            title.setTextColor(ContextCompat.getColor(requireContext(), R.color.dark_on_surface));
            box.addView(title);

            TextView status = new TextView(requireContext());
            status.setText(eval.summary + " · Every " + r.intervalKm + " km / " + r.intervalDays + " d");
            if (eval.status == ReminderStatusHelper.Status.OVERDUE) {
                status.setTextColor(ContextCompat.getColor(requireContext(), R.color.status_error_light));
            } else if (eval.status == ReminderStatusHelper.Status.DUE_SOON) {
                status.setTextColor(ContextCompat.getColor(requireContext(), R.color.status_warning_light));
            } else {
                status.setTextColor(ContextCompat.getColor(requireContext(), R.color.status_ok_light));
            }
            box.addView(status);

            LinearLayout actions = new LinearLayout(requireContext());
            actions.setOrientation(LinearLayout.HORIZONTAL);
            MaterialButton btnDone = new MaterialButton(requireContext(), null, com.google.android.material.R.attr.materialButtonOutlinedStyle);
            btnDone.setText("Mark Done");
            btnDone.setOnClickListener(v -> {
                maintRepo.markReminderDone(r.id, odo, 0L, "", null);
                Toast.makeText(requireContext(), r.title + " logged & rescheduled", Toast.LENGTH_SHORT).show();
            });
            actions.addView(btnDone);

            MaterialButton btnSnooze = new MaterialButton(requireContext(), null, com.google.android.material.R.attr.borderlessButtonStyle);
            btnSnooze.setText("Snooze 1d");
            btnSnooze.setOnClickListener(v -> maintRepo.snoozeReminderOneDay(r.id));
            actions.addView(btnSnooze);

            box.addView(actions);
            card.addView(box);
            binding.remindersContainer.addView(card);
        }
    }

    private void renderRecords() {
        if (binding == null) return;
        binding.serviceHistoryContainer.removeAllViews();
        binding.tvServiceEmpty.setVisibility(records.isEmpty() ? View.VISIBLE : View.GONE);
        DateFormat df = DateFormat.getDateInstance(DateFormat.MEDIUM);

        for (MaintenanceRecord rec : records) {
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
            title.setText(rec.typesCsv + " · " + UnitConverter.formatCurrency(rec.totalCostPaise, currencySymbol));
            title.setTextSize(15f);
            box.addView(title);

            TextView sub = new TextView(requireContext());
            String odoStr = rec.odometerTenthsKm > 0
                    ? " · " + UnitConverter.formatOdometerTenths(rec.odometerTenthsKm, distanceUnit) : "";
            sub.setText(df.format(new Date(rec.dateMillis)) + odoStr
                    + (rec.serviceCentre.isEmpty() ? "" : " · " + rec.serviceCentre));
            box.addView(sub);

            card.setOnClickListener(v -> showAddServiceDialog(rec));
            card.setOnLongClickListener(v -> {
                new MaterialAlertDialogBuilder(requireContext())
                        .setTitle("Delete Service Record?")
                        .setMessage("This will also remove its linked expense.")
                        .setNegativeButton(android.R.string.cancel, null)
                        .setPositiveButton("Delete", (d, w) -> maintRepo.deleteRecord(rec.id, null))
                        .show();
                return true;
            });

            card.addView(box);
            binding.serviceHistoryContainer.addView(card);
        }
    }

    private void showAddServiceDialog(@Nullable MaintenanceRecord existing) {
        DialogAddServiceBinding dBinding = DialogAddServiceBinding.inflate(getLayoutInflater());
        if (existing != null) {
            dBinding.etSvcType.setText(existing.typesCsv);
            dBinding.etSvcCentre.setText(existing.serviceCentre);
            if (existing.odometerTenthsKm > 0) {
                dBinding.etSvcOdo.setText(String.format(Locale.US, "%.1f", existing.odometerTenthsKm / 10.0));
            }
            if (existing.totalCostPaise > 0) {
                dBinding.etSvcCost.setText(String.format(Locale.US, "%.2f", existing.totalCostPaise / 100.0));
            }
            dBinding.etSvcNotes.setText(existing.notes);
        }

        AlertDialog dialog = new MaterialAlertDialogBuilder(requireContext())
                .setTitle(existing == null ? "Add Service Record" : "Edit Service Record")
                .setView(dBinding.getRoot())
                .setNegativeButton(android.R.string.cancel, null)
                .setPositiveButton("Save", null)
                .create();

        dialog.setOnShowListener(d -> dialog.getButton(AlertDialog.BUTTON_POSITIVE).setOnClickListener(v -> {
            String type = dBinding.etSvcType.getText() != null ? dBinding.etSvcType.getText().toString().trim() : "";
            if (type.isEmpty()) {
                dBinding.tilSvcType.setError("Service type is required");
                return;
            }
            MaintenanceRecord rec = existing != null ? existing : new MaintenanceRecord();
            if (existing == null) rec.dateMillis = System.currentTimeMillis();
            rec.typesCsv = type;
            rec.serviceCentre = dBinding.etSvcCentre.getText() != null ? dBinding.etSvcCentre.getText().toString().trim() : "";
            rec.notes = dBinding.etSvcNotes.getText() != null ? dBinding.etSvcNotes.getText().toString().trim() : "";

            String odoStr = dBinding.etSvcOdo.getText() != null ? dBinding.etSvcOdo.getText().toString().trim() : "";
            long parsedOdo = OdometerValidator.parseKmToTenths(odoStr);
            rec.odometerTenthsKm = Math.max(0L, parsedOdo);

            String costStr = dBinding.etSvcCost.getText() != null ? dBinding.etSvcCost.getText().toString().trim() : "";
            if (!costStr.isEmpty()) {
                try {
                    rec.totalCostPaise = UnitConverter.rupeesToPaise(Double.parseDouble(costStr));
                } catch (NumberFormatException ignored) {
                }
            } else {
                rec.totalCostPaise = 0L;
            }

            maintRepo.saveRecord(rec, null);
            dialog.dismiss();
        }));
        dialog.show();
    }

    private void showAddCustomReminderDialog() {
        android.widget.EditText etTitle = new android.widget.EditText(requireContext());
        etTitle.setHint("Reminder title (e.g., Fork oil change)");
        new MaterialAlertDialogBuilder(requireContext())
                .setTitle("New Custom Reminder (90d / 3000 km)")
                .setView(etTitle)
                .setNegativeButton(android.R.string.cancel, null)
                .setPositiveButton("Add", (d, w) -> {
                    String title = etTitle.getText() != null ? etTitle.getText().toString().trim() : "";
                    if (title.isEmpty()) return;
                    MaintenanceReminder r = new MaintenanceReminder();
                    r.title = title;
                    r.typeKey = "custom";
                    r.intervalDays = 90;
                    r.intervalKm = 3000;
                    long now = System.currentTimeMillis();
                    r.lastDoneDateMillis = now;
                    r.nextDueDateMillis = now + TimeUnit.DAYS.toMillis(90);
                    maintRepo.saveReminder(r, null);
                })
                .show();
    }

    @Override
    public void onDestroyView() {
        super.onDestroyView();
        binding = null;
    }
}
