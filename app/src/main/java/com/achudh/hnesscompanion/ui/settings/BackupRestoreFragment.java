package com.achudh.hnesscompanion.ui.settings;

import android.content.Intent;
import android.net.Uri;
import android.os.Bundle;
import android.view.LayoutInflater;
import android.view.View;
import android.view.ViewGroup;
import android.widget.EditText;
import android.widget.Toast;

import androidx.activity.result.ActivityResultLauncher;
import androidx.activity.result.contract.ActivityResultContracts;
import androidx.annotation.NonNull;
import androidx.annotation.Nullable;
import androidx.fragment.app.Fragment;
import androidx.navigation.Navigation;

import com.achudh.hnesscompanion.BuildConfig;
import com.achudh.hnesscompanion.R;
import com.achudh.hnesscompanion.data.db.AppDatabase;
import com.achudh.hnesscompanion.data.repository.DocumentRepository;
import com.achudh.hnesscompanion.data.repository.RideRepository;
import com.achudh.hnesscompanion.databinding.FragmentBackupRestoreBinding;
import com.achudh.hnesscompanion.export.BackupHelper;
import com.achudh.hnesscompanion.ui.main.MainActivity;
import com.achudh.hnesscompanion.util.AppExecutors;
import com.google.android.material.dialog.MaterialAlertDialogBuilder;

import java.io.OutputStream;
import java.text.DateFormat;
import java.text.SimpleDateFormat;
import java.util.Date;
import java.util.Locale;

/**
 * Module O13/O14/O16: Zip Backup, Validated Restore (with safety backup), and Granular Delete.
 */
public class BackupRestoreFragment extends Fragment {

    private FragmentBackupRestoreBinding binding;

    private final ActivityResultLauncher<String> createBackupLauncher =
            registerForActivityResult(new ActivityResultContracts.CreateDocument("application/zip"), uri -> {
                if (uri != null) performBackup(uri);
            });

    private final ActivityResultLauncher<String[]> openRestoreLauncher =
            registerForActivityResult(new ActivityResultContracts.OpenDocument(), uri -> {
                if (uri != null) inspectAndConfirmRestore(uri);
            });

    @Nullable
    @Override
    public View onCreateView(@NonNull LayoutInflater inflater, @Nullable ViewGroup container,
                             @Nullable Bundle savedInstanceState) {
        binding = FragmentBackupRestoreBinding.inflate(inflater, container, false);
        return binding.getRoot();
    }

    @Override
    public void onViewCreated(@NonNull View view, @Nullable Bundle savedInstanceState) {
        super.onViewCreated(view, savedInstanceState);
        binding.btnBack.setOnClickListener(v -> Navigation.findNavController(v).navigateUp());

        binding.btnCreateBackup.setOnClickListener(v -> {
            String ts = new SimpleDateFormat("yyyyMMdd_HHmm", Locale.US).format(new Date());
            createBackupLauncher.launch("hness_backup_" + ts + "_v" + BuildConfig.VERSION_NAME + ".zip");
        });

        binding.btnRestoreBackup.setOnClickListener(v ->
                openRestoreLauncher.launch(new String[]{"application/zip", "application/octet-stream"}));

        binding.btnDelRides.setOnClickListener(v -> confirmTypedDelete("Delete All Rides?",
                () -> new RideRepository(requireContext()).deleteAllRides(null)));

        binding.btnDelFuel.setOnClickListener(v -> confirmTypedDelete("Delete All Fuel Records?", () ->
                AppExecutors.getInstance().diskIO().execute(() -> {
                    AppDatabase db = AppDatabase.getInstance(requireContext());
                    db.fuelDao().deleteAll();
                })));

        binding.btnDelDocs.setOnClickListener(v -> confirmTypedDelete("Delete All Encrypted Documents?",
                () -> new DocumentRepository(requireContext()).deleteAllDocuments(null)));

        binding.btnDelAll.setOnClickListener(v -> confirmTypedDelete("Delete ALL App Data?", () ->
                AppExecutors.getInstance().diskIO().execute(() -> {
                    new DocumentRepository(requireContext()).deleteAllDocuments(null);
                    AppDatabase.getInstance(requireContext()).clearAllTables();
                })));
    }

    private void performBackup(Uri uri) {
        AppExecutors.getInstance().diskIO().execute(() -> {
            try (OutputStream os = requireContext().getContentResolver().openOutputStream(uri)) {
                if (os != null) {
                    BackupHelper.createBackupToStream(requireContext(), os);
                    AppExecutors.getInstance().mainThread().execute(() -> {
                        if (isAdded()) Toast.makeText(requireContext(), "Backup created", Toast.LENGTH_SHORT).show();
                    });
                }
            } catch (Exception e) {
                AppExecutors.getInstance().mainThread().execute(() -> {
                    if (isAdded()) Toast.makeText(requireContext(), R.string.state_error_generic, Toast.LENGTH_SHORT).show();
                });
            }
        });
    }

    private void inspectAndConfirmRestore(Uri uri) {
        AppExecutors.getInstance().diskIO().execute(() -> {
            try {
                BackupHelper.BackupSummary sum = BackupHelper.inspectBackup(requireContext(), uri);
                String dateStr = sum.timestampMillis > 0
                        ? DateFormat.getDateTimeInstance().format(new Date(sum.timestampMillis)) : "Unknown";
                AppExecutors.getInstance().mainThread().execute(() -> {
                    if (!isAdded()) return;
                    new MaterialAlertDialogBuilder(requireContext())
                            .setTitle("Restore Backup?")
                            .setMessage(String.format(Locale.getDefault(),
                                    "Backup from %s (App v%s, Schema v%d).\n\nCurrent data will be replaced after an automatic safety backup. The app will restart.",
                                    dateStr, sum.appVersion, sum.schemaVersion))
                            .setNegativeButton(android.R.string.cancel, null)
                            .setPositiveButton("Restore", (d, w) -> executeRestore(uri))
                            .show();
                });
            } catch (Exception e) {
                AppExecutors.getInstance().mainThread().execute(() -> {
                    if (isAdded()) Toast.makeText(requireContext(), "Invalid or incompatible backup file", Toast.LENGTH_LONG).show();
                });
            }
        });
    }

    private void executeRestore(Uri uri) {
        AppExecutors.getInstance().diskIO().execute(() -> {
            try {
                BackupHelper.restoreBackup(requireContext(), uri);
                AppExecutors.getInstance().mainThread().execute(() -> {
                    if (!isAdded()) return;
                    Intent restart = new Intent(requireContext(), MainActivity.class);
                    restart.addFlags(Intent.FLAG_ACTIVITY_NEW_TASK | Intent.FLAG_ACTIVITY_CLEAR_TASK);
                    startActivity(restart);
                    Runtime.getRuntime().exit(0);
                });
            } catch (Exception e) {
                AppExecutors.getInstance().mainThread().execute(() -> {
                    if (isAdded()) Toast.makeText(requireContext(), "Restore failed; original data kept.", Toast.LENGTH_LONG).show();
                });
            }
        });
    }

    private void confirmTypedDelete(String title, Runnable action) {
        EditText et = new EditText(requireContext());
        et.setHint("Type DELETE to confirm");
        new MaterialAlertDialogBuilder(requireContext())
                .setTitle(title)
                .setMessage("This action cannot be undone. Consider creating a backup first.")
                .setView(et)
                .setNegativeButton(android.R.string.cancel, null)
                .setPositiveButton("Delete", (d, w) -> {
                    String txt = et.getText() != null ? et.getText().toString().trim() : "";
                    if ("DELETE".equals(txt)) {
                        action.run();
                        Toast.makeText(requireContext(), "Deleted", Toast.LENGTH_SHORT).show();
                    } else {
                        Toast.makeText(requireContext(), "Cancelled: type DELETE exactly", Toast.LENGTH_SHORT).show();
                    }
                })
                .show();
    }

    @Override
    public void onDestroyView() {
        super.onDestroyView();
        binding = null;
    }
}
