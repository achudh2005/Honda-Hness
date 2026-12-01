package com.achudh.hnesscompanion.ui.profile;

import android.graphics.Bitmap;
import android.graphics.BitmapFactory;
import android.os.Bundle;
import android.text.TextUtils;
import android.view.LayoutInflater;
import android.view.View;
import android.view.ViewGroup;
import android.widget.Toast;

import androidx.activity.result.ActivityResultLauncher;
import androidx.activity.result.PickVisualMediaRequest;
import androidx.activity.result.contract.ActivityResultContracts;
import androidx.annotation.NonNull;
import androidx.annotation.Nullable;
import androidx.appcompat.app.AlertDialog;
import androidx.fragment.app.Fragment;
import androidx.lifecycle.ViewModelProvider;
import androidx.navigation.Navigation;

import com.achudh.hnesscompanion.R;
import com.achudh.hnesscompanion.data.entity.MotorcycleProfile;
import com.achudh.hnesscompanion.data.entity.OdometerEntry;
import com.achudh.hnesscompanion.databinding.DialogUpdateOdometerBinding;
import com.achudh.hnesscompanion.databinding.FragmentMotorcycleProfileBinding;
import com.achudh.hnesscompanion.databinding.ItemOdometerEntryBinding;
import com.achudh.hnesscompanion.util.OdometerValidator;
import com.achudh.hnesscompanion.util.UnitConverter;
import com.google.android.material.datepicker.MaterialDatePicker;
import com.google.android.material.dialog.MaterialAlertDialogBuilder;

import java.io.File;
import java.text.DateFormat;
import java.util.Date;
import java.util.List;
import java.util.Locale;

public class MotorcycleProfileFragment extends Fragment {

    private FragmentMotorcycleProfileBinding binding;
    private MotorcycleProfileViewModel viewModel;

    private MotorcycleProfile currentProfile = new MotorcycleProfile();
    private String distanceUnit = UnitConverter.DIST_KM;
    private boolean initializedForm = false;

    private long selectedPurchaseMillis = 0L;
    private long selectedInsStartMillis = 0L;
    private long selectedInsExpiryMillis = 0L;

    private final ActivityResultLauncher<PickVisualMediaRequest> pickPhotoLauncher =
            registerForActivityResult(new ActivityResultContracts.PickVisualMedia(), uri -> {
                if (uri != null) {
                    viewModel.savePhotoFromUri(uri,
                            () -> {
                                if (isAdded()) {
                                    Toast.makeText(requireContext(), "Photo updated", Toast.LENGTH_SHORT).show();
                                }
                            },
                            () -> {
                                if (isAdded()) {
                                    Toast.makeText(requireContext(), R.string.state_error_generic, Toast.LENGTH_SHORT).show();
                                }
                            });
                }
            });

    @Nullable
    @Override
    public View onCreateView(@NonNull LayoutInflater inflater, @Nullable ViewGroup container,
                             @Nullable Bundle savedInstanceState) {
        binding = FragmentMotorcycleProfileBinding.inflate(inflater, container, false);
        return binding.getRoot();
    }

    @Override
    public void onViewCreated(@NonNull View view, @Nullable Bundle savedInstanceState) {
        super.onViewCreated(view, savedInstanceState);
        viewModel = new ViewModelProvider(this).get(MotorcycleProfileViewModel.class);

        binding.btnBack.setOnClickListener(v -> Navigation.findNavController(v).navigateUp());

        binding.btnChangePhoto.setOnClickListener(v ->
                pickPhotoLauncher.launch(new PickVisualMediaRequest.Builder()
                        .setMediaType(ActivityResultContracts.PickVisualMedia.ImageOnly.INSTANCE)
                        .build()));

        binding.btnRemovePhoto.setOnClickListener(v ->
                viewModel.removePhoto(() -> {
                    if (binding != null) {
                        binding.ivBikePhoto.setImageResource(R.drawable.ic_motorcycle);
                        binding.btnRemovePhoto.setVisibility(View.GONE);
                    }
                }));

        binding.btnUpdateOdometer.setOnClickListener(v -> showUpdateOdometerDialog());

        binding.etPurchaseDate.setOnClickListener(v -> showDatePicker(selectedPurchaseMillis, millis -> {
            selectedPurchaseMillis = millis;
            binding.etPurchaseDate.setText(formatDate(millis));
            binding.tilPurchaseDate.setError(null);
        }));

        binding.etInsuranceStart.setOnClickListener(v -> showDatePicker(selectedInsStartMillis, millis -> {
            selectedInsStartMillis = millis;
            binding.etInsuranceStart.setText(formatDate(millis));
            binding.tilInsuranceExpiry.setError(null);
        }));

        binding.etInsuranceExpiry.setOnClickListener(v -> showDatePicker(selectedInsExpiryMillis, millis -> {
            selectedInsExpiryMillis = millis;
            binding.etInsuranceExpiry.setText(formatDate(millis));
            binding.tilInsuranceExpiry.setError(null);
        }));

        binding.btnSaveProfile.setOnClickListener(v -> validateAndSaveProfile());

        viewModel.observeSettings().observe(getViewLifecycleOwner(), settings -> {
            if (settings != null && binding != null) {
                distanceUnit = settings.distanceUnit;
                binding.switchMaskReg.setChecked(settings.maskRegistrationNumber);
                renderOdometerHeader();
            }
        });

        viewModel.observeProfile().observe(getViewLifecycleOwner(), profile -> {
            if (profile == null || binding == null) {
                return;
            }
            currentProfile = profile;
            renderPhoto(profile.photoPath);
            renderOdometerHeader();
            if (!initializedForm) {
                initializedForm = true;
                populateForm(profile);
            }
        });

        viewModel.observeOdometerHistory().observe(getViewLifecycleOwner(), this::renderOdometerHistory);
    }

    private void populateForm(MotorcycleProfile p) {
        binding.etNickname.setText(p.nickname);
        binding.etBrand.setText(p.brand);
        binding.etModel.setText(p.model);
        binding.etRegNumber.setText(p.registrationNumber);
        binding.etModelYear.setText(String.valueOf(p.modelYear));

        selectedPurchaseMillis = p.purchaseDateMillis;
        binding.etPurchaseDate.setText(p.purchaseDateMillis > 0 ? formatDate(p.purchaseDateMillis) : "");

        binding.etInsuranceProvider.setText(p.insuranceProvider);
        binding.etInsurancePolicy.setText(p.insurancePolicyNumber);
        selectedInsStartMillis = p.insuranceStartMillis;
        binding.etInsuranceStart.setText(p.insuranceStartMillis > 0 ? formatDate(p.insuranceStartMillis) : "");
        selectedInsExpiryMillis = p.insuranceExpiryMillis;
        binding.etInsuranceExpiry.setText(p.insuranceExpiryMillis > 0 ? formatDate(p.insuranceExpiryMillis) : "");
        if (p.insurancePremiumPaise > 0) {
            binding.etInsurancePremium.setText(String.format(Locale.getDefault(), "%.2f", p.insurancePremiumPaise / 100.0));
        }
        binding.etServiceCentre.setText(p.preferredServiceCentre);
        binding.etNotes.setText(p.notes);
    }

    private void renderPhoto(String path) {
        if (!TextUtils.isEmpty(path)) {
            File file = new File(path);
            if (file.exists()) {
                Bitmap bmp = BitmapFactory.decodeFile(file.getAbsolutePath());
                if (bmp != null) {
                    binding.ivBikePhoto.setImageBitmap(bmp);
                    binding.btnRemovePhoto.setVisibility(View.VISIBLE);
                    return;
                }
            }
        }
        binding.ivBikePhoto.setImageResource(R.drawable.ic_motorcycle);
        binding.btnRemovePhoto.setVisibility(View.GONE);
    }

    private void renderOdometerHeader() {
        if (binding == null) return;
        if (currentProfile.currentOdometerTenthsKm > 0 || currentProfile.odometerUpdatedMillis > 0) {
            binding.tvCurrentOdometer.setText(
                    UnitConverter.formatOdometerTenths(currentProfile.currentOdometerTenthsKm, distanceUnit));
            if (currentProfile.odometerUpdatedMillis > 0) {
                binding.tvOdometerUpdated.setText("Updated " + formatDate(currentProfile.odometerUpdatedMillis));
            } else {
                binding.tvOdometerUpdated.setText("");
            }
        } else {
            binding.tvCurrentOdometer.setText(R.string.profile_odometer_not_set);
            binding.tvOdometerUpdated.setText("");
        }
    }

    private void renderOdometerHistory(List<OdometerEntry> entries) {
        if (binding == null) return;
        binding.odometerHistoryContainer.removeAllViews();
        if (entries == null || entries.isEmpty()) {
            binding.tvOdometerHistoryEmpty.setVisibility(View.VISIBLE);
            return;
        }
        binding.tvOdometerHistoryEmpty.setVisibility(View.GONE);
        DateFormat df = DateFormat.getDateTimeInstance(DateFormat.MEDIUM, DateFormat.SHORT);
        for (OdometerEntry entry : entries) {
            ItemOdometerEntryBinding row = ItemOdometerEntryBinding.inflate(
                    getLayoutInflater(), binding.odometerHistoryContainer, false);
            String readingText = UnitConverter.formatOdometerTenths(entry.odometerTenthsKm, distanceUnit);
            if (entry.isCorrection) {
                readingText += " · " + getString(R.string.odometer_correction_badge);
            }
            row.tvEntryReading.setText(readingText);
            row.tvEntryDate.setText(df.format(new Date(entry.timestampMillis)));
            if (!TextUtils.isEmpty(entry.note)) {
                row.tvEntryNote.setText(entry.note);
                row.tvEntryNote.setVisibility(View.VISIBLE);
            }
            binding.odometerHistoryContainer.addView(row.getRoot());
        }
    }

    private void showUpdateOdometerDialog() {
        DialogUpdateOdometerBinding dialogBinding = DialogUpdateOdometerBinding.inflate(getLayoutInflater());
        if (currentProfile.currentOdometerTenthsKm > 0) {
            dialogBinding.etOdometerInput.setText(
                    String.format(Locale.US, "%.1f", currentProfile.currentOdometerTenthsKm / 10.0));
        }

        AlertDialog dialog = new MaterialAlertDialogBuilder(requireContext())
                .setTitle(R.string.odometer_dialog_title)
                .setView(dialogBinding.getRoot())
                .setNegativeButton(android.R.string.cancel, null)
                .setPositiveButton(android.R.string.ok, null)
                .create();

        dialog.setOnShowListener(d -> dialog.getButton(AlertDialog.BUTTON_POSITIVE).setOnClickListener(v -> {
            String raw = textOf(dialogBinding.etOdometerInput);
            long newTenths = OdometerValidator.parseKmToTenths(raw);
            if (newTenths < 0) {
                dialogBinding.tilOdometerInput.setError(getString(R.string.odometer_err_invalid));
                return;
            }
            String note = textOf(dialogBinding.etOdometerNote);
            if (OdometerValidator.requiresCorrectionConfirmation(newTenths, currentProfile.currentOdometerTenthsKm)) {
                dialog.dismiss();
                new MaterialAlertDialogBuilder(requireContext())
                        .setTitle(R.string.odometer_correction_title)
                        .setMessage(getString(R.string.odometer_correction_msg,
                                UnitConverter.formatOdometerTenths(newTenths, distanceUnit),
                                UnitConverter.formatOdometerTenths(currentProfile.currentOdometerTenthsKm, distanceUnit)))
                        .setNegativeButton(android.R.string.cancel, null)
                        .setPositiveButton(android.R.string.ok, (cd, which) ->
                                viewModel.updateOdometer(newTenths, true, note, null))
                        .show();
            } else {
                viewModel.updateOdometer(newTenths, false, note, null);
                dialog.dismiss();
            }
        }));
        dialog.show();
    }

    private void validateAndSaveProfile() {
        binding.tilNickname.setError(null);
        binding.tilModelYear.setError(null);
        binding.tilPurchaseDate.setError(null);
        binding.tilInsuranceExpiry.setError(null);

        String nickname = textOf(binding.etNickname);
        if (nickname.isEmpty()) {
            binding.tilNickname.setError(getString(R.string.profile_err_nickname));
            return;
        }

        int modelYear = 2024;
        String yearText = textOf(binding.etModelYear);
        if (!yearText.isEmpty()) {
            try {
                modelYear = Integer.parseInt(yearText);
            } catch (NumberFormatException e) {
                binding.tilModelYear.setError(getString(R.string.profile_err_year));
                return;
            }
        }
        if (!OdometerValidator.isValidModelYear(modelYear)) {
            binding.tilModelYear.setError(getString(R.string.profile_err_year));
            return;
        }

        if (!OdometerValidator.isPurchaseDateValid(selectedPurchaseMillis, System.currentTimeMillis())) {
            binding.tilPurchaseDate.setError(getString(R.string.profile_err_purchase_future));
            return;
        }

        if (!OdometerValidator.isInsuranceDatesValid(selectedInsStartMillis, selectedInsExpiryMillis)) {
            binding.tilInsuranceExpiry.setError(getString(R.string.profile_err_insurance_dates));
            return;
        }

        long premiumPaise = 0L;
        String premiumText = textOf(binding.etInsurancePremium);
        if (!premiumText.isEmpty()) {
            try {
                premiumPaise = UnitConverter.rupeesToPaise(Double.parseDouble(premiumText));
            } catch (NumberFormatException ignored) {
            }
        }

        currentProfile.nickname = nickname;
        String brand = textOf(binding.etBrand);
        currentProfile.brand = brand.isEmpty() ? "Honda" : brand;
        String model = textOf(binding.etModel);
        currentProfile.model = model.isEmpty() ? "H'ness CB350" : model;
        currentProfile.registrationNumber = textOf(binding.etRegNumber);
        currentProfile.modelYear = modelYear;
        currentProfile.purchaseDateMillis = selectedPurchaseMillis;
        currentProfile.insuranceProvider = textOf(binding.etInsuranceProvider);
        currentProfile.insurancePolicyNumber = textOf(binding.etInsurancePolicy);
        currentProfile.insuranceStartMillis = selectedInsStartMillis;
        currentProfile.insuranceExpiryMillis = selectedInsExpiryMillis;
        currentProfile.insurancePremiumPaise = premiumPaise;
        currentProfile.preferredServiceCentre = textOf(binding.etServiceCentre);
        currentProfile.notes = textOf(binding.etNotes);

        boolean maskReg = binding.switchMaskReg.isChecked();
        viewModel.saveProfile(currentProfile, maskReg, () -> {
            if (isAdded()) {
                Toast.makeText(requireContext(), R.string.profile_saved, Toast.LENGTH_SHORT).show();
            }
        });
    }

    private interface OnDatePicked {
        void onPicked(long millis);
    }

    private void showDatePicker(long initialMillis, OnDatePicked callback) {
        MaterialDatePicker<Long> picker = MaterialDatePicker.Builder.datePicker()
                .setSelection(initialMillis > 0 ? initialMillis : MaterialDatePicker.todayInUtcMilliseconds())
                .build();
        picker.addOnPositiveButtonClickListener(callback::onPicked);
        picker.show(getParentFragmentManager(), "date_picker");
    }

    private String formatDate(long millis) {
        return DateFormat.getDateInstance(DateFormat.MEDIUM).format(new Date(millis));
    }

    private static String textOf(android.widget.EditText et) {
        return et.getText() != null ? et.getText().toString().trim() : "";
    }

    @Override
    public void onDestroyView() {
        super.onDestroyView();
        binding = null;
    }
}
