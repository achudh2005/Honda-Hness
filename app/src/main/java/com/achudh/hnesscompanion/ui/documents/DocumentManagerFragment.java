package com.achudh.hnesscompanion.ui.documents;

import android.content.Context;
import android.content.Intent;
import android.content.SharedPreferences;
import android.graphics.Bitmap;
import android.graphics.BitmapFactory;
import android.graphics.pdf.PdfRenderer;
import android.net.Uri;
import android.os.Bundle;
import android.os.ParcelFileDescriptor;
import android.text.Editable;
import android.text.TextWatcher;
import android.view.LayoutInflater;
import android.view.View;
import android.view.ViewGroup;
import android.widget.ArrayAdapter;
import android.widget.EditText;
import android.widget.ImageView;
import android.widget.LinearLayout;
import android.widget.Spinner;
import android.widget.TextView;
import android.widget.Toast;

import androidx.activity.result.ActivityResultLauncher;
import androidx.activity.result.contract.ActivityResultContracts;
import androidx.annotation.NonNull;
import androidx.annotation.Nullable;
import androidx.biometric.BiometricManager;
import androidx.biometric.BiometricPrompt;
import androidx.core.content.ContextCompat;
import androidx.core.content.FileProvider;
import androidx.fragment.app.Fragment;
import androidx.navigation.Navigation;

import com.achudh.hnesscompanion.R;
import com.achudh.hnesscompanion.data.entity.DocumentRecord;
import com.achudh.hnesscompanion.data.repository.DocumentRepository;
import com.achudh.hnesscompanion.databinding.FragmentDocumentManagerBinding;
import com.google.android.material.button.MaterialButton;
import com.google.android.material.card.MaterialCardView;
import com.google.android.material.datepicker.MaterialDatePicker;
import com.google.android.material.dialog.MaterialAlertDialogBuilder;

import java.io.File;
import java.text.DateFormat;
import java.util.ArrayList;
import java.util.Date;
import java.util.List;
import java.util.Locale;

/**
 * Module M: Encrypted Document Manager (PDF & Image import, PdfRenderer preview, FileProvider share).
 */
public class DocumentManagerFragment extends Fragment {

    private static final String PREFS = "doc_prefs";
    private static final String KEY_LOCK = "require_lock";

    private FragmentDocumentManagerBinding binding;
    private DocumentRepository docRepo;
    private SharedPreferences prefs;
    private List<DocumentRecord> allDocs = new ArrayList<>();
    private String searchQuery = "";
    private boolean unlocked = false;

    private final ActivityResultLauncher<String[]> openDocLauncher =
            registerForActivityResult(new ActivityResultContracts.OpenDocument(), uri -> {
                if (uri != null) showImportDetailsDialog(uri);
            });

    @Nullable
    @Override
    public View onCreateView(@NonNull LayoutInflater inflater, @Nullable ViewGroup container,
                             @Nullable Bundle savedInstanceState) {
        binding = FragmentDocumentManagerBinding.inflate(inflater, container, false);
        return binding.getRoot();
    }

    @Override
    public void onViewCreated(@NonNull View view, @Nullable Bundle savedInstanceState) {
        super.onViewCreated(view, savedInstanceState);
        docRepo = new DocumentRepository(requireContext());
        docRepo.clearPreviewCache();
        prefs = requireContext().getSharedPreferences(PREFS, Context.MODE_PRIVATE);

        binding.btnBack.setOnClickListener(v -> Navigation.findNavController(v).navigateUp());
        binding.btnImportDoc.setOnClickListener(v ->
                openDocLauncher.launch(new String[]{"application/pdf", "image/jpeg", "image/png", "image/webp"}));

        boolean lockEnabled = prefs.getBoolean(KEY_LOCK, false);
        binding.switchDocLock.setChecked(lockEnabled);
        binding.switchDocLock.setOnCheckedChangeListener((b, c) -> prefs.edit().putBoolean(KEY_LOCK, c).apply());

        binding.etDocSearch.addTextChangedListener(new TextWatcher() {
            @Override public void beforeTextChanged(CharSequence s, int start, int count, int after) {}
            @Override public void onTextChanged(CharSequence s, int start, int before, int count) {}
            @Override public void afterTextChanged(Editable s) {
                searchQuery = s != null ? s.toString().trim().toLowerCase(Locale.US) : "";
                renderDocs();
            }
        });

        docRepo.observeAll().observe(getViewLifecycleOwner(), list -> {
            allDocs = list != null ? list : new ArrayList<>();
            renderDocs();
        });

        if (lockEnabled && !unlocked) {
            promptBiometricUnlock();
        } else {
            unlocked = true;
        }
    }

    private void promptBiometricUnlock() {
        BiometricManager bm = BiometricManager.from(requireContext());
        int can = bm.canAuthenticate(BiometricManager.Authenticators.BIOMETRIC_WEAK
                | BiometricManager.Authenticators.DEVICE_CREDENTIAL);
        if (can != BiometricManager.BIOMETRIC_SUCCESS) {
            unlocked = true;
            return;
        }
        BiometricPrompt prompt = new BiometricPrompt(this, ContextCompat.getMainExecutor(requireContext()),
                new BiometricPrompt.AuthenticationCallback() {
                    @Override
                    public void onAuthenticationSucceeded(@NonNull BiometricPrompt.AuthenticationResult result) {
                        unlocked = true;
                        renderDocs();
                    }

                    @Override
                    public void onAuthenticationError(int errorCode, @NonNull CharSequence errString) {
                        if (getView() != null) Navigation.findNavController(getView()).navigateUp();
                    }
                });
        BiometricPrompt.PromptInfo info = new BiometricPrompt.PromptInfo.Builder()
                .setTitle("Unlock Documents")
                .setSubtitle("Verify to access encrypted motorcycle documents")
                .setAllowedAuthenticators(BiometricManager.Authenticators.BIOMETRIC_WEAK
                        | BiometricManager.Authenticators.DEVICE_CREDENTIAL)
                .build();
        prompt.authenticate(info);
    }

    private void showImportDetailsDialog(Uri uri) {
        LinearLayout layout = new LinearLayout(requireContext());
        layout.setOrientation(LinearLayout.VERTICAL);
        layout.setPadding(48, 24, 48, 12);

        EditText etTitle = new EditText(requireContext());
        etTitle.setHint("Document Title *");
        layout.addView(etTitle);

        Spinner spCat = new Spinner(requireContext());
        spCat.setAdapter(new ArrayAdapter<>(requireContext(),
                android.R.layout.simple_spinner_dropdown_item, DocumentRecord.CATEGORIES));
        layout.addView(spCat);

        final long[] expiryMillis = {0L};
        MaterialButton btnExp = new MaterialButton(requireContext(), null, com.google.android.material.R.attr.materialButtonOutlinedStyle);
        btnExp.setText("Set Expiry Date (optional)");
        btnExp.setOnClickListener(v -> {
            MaterialDatePicker<Long> picker = MaterialDatePicker.Builder.datePicker().build();
            picker.addOnPositiveButtonClickListener(sel -> {
                expiryMillis[0] = sel;
                btnExp.setText("Expires: " + DateFormat.getDateInstance(DateFormat.MEDIUM).format(new Date(sel)));
            });
            picker.show(getParentFragmentManager(), "doc_exp");
        });
        layout.addView(btnExp);

        new MaterialAlertDialogBuilder(requireContext())
                .setTitle("Import Document")
                .setView(layout)
                .setNegativeButton(android.R.string.cancel, null)
                .setPositiveButton("Encrypt & Save", (d, w) -> {
                    String title = etTitle.getText() != null ? etTitle.getText().toString().trim() : "";
                    if (title.isEmpty()) title = DocumentRecord.CATEGORIES[spCat.getSelectedItemPosition()];
                    String cat = DocumentRecord.CATEGORIES[spCat.getSelectedItemPosition()];
                    docRepo.importDocument(uri, title, cat, expiryMillis[0], "", false,
                            () -> {
                                if (isAdded()) Toast.makeText(requireContext(), "Document encrypted & saved", Toast.LENGTH_SHORT).show();
                            },
                            () -> {
                                if (isAdded()) Toast.makeText(requireContext(), R.string.state_error_generic, Toast.LENGTH_SHORT).show();
                            });
                })
                .show();
    }

    private void renderDocs() {
        if (binding == null) return;
        binding.docsContainer.removeAllViews();
        if (!unlocked) return;

        List<DocumentRecord> filtered = new ArrayList<>();
        for (DocumentRecord d : allDocs) {
            if (searchQuery.isEmpty()
                    || d.title.toLowerCase(Locale.US).contains(searchQuery)
                    || d.category.toLowerCase(Locale.US).contains(searchQuery)) {
                filtered.add(d);
            }
        }
        binding.tvDocsEmpty.setVisibility(filtered.isEmpty() ? View.VISIBLE : View.GONE);
        DateFormat df = DateFormat.getDateInstance(DateFormat.MEDIUM);

        for (DocumentRecord rec : filtered) {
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
            title.setText(rec.title + " (" + rec.category + ")");
            title.setTextSize(15f);
            box.addView(title);

            TextView sub = new TextView(requireContext());
            String exp = rec.expiryDateMillis > 0 ? " · Expires " + df.format(new Date(rec.expiryDateMillis)) : "";
            sub.setText(String.format(Locale.getDefault(), "%.1f KB%s", rec.sizeBytes / 1024.0, exp));
            box.addView(sub);

            LinearLayout actions = new LinearLayout(requireContext());
            actions.setOrientation(LinearLayout.HORIZONTAL);

            MaterialButton btnView = new MaterialButton(requireContext(), null, com.google.android.material.R.attr.materialButtonOutlinedStyle);
            btnView.setText("View");
            btnView.setOnClickListener(v -> previewDocument(rec));
            actions.addView(btnView);

            MaterialButton btnShare = new MaterialButton(requireContext(), null, com.google.android.material.R.attr.borderlessButtonStyle);
            btnShare.setText("Share");
            btnShare.setOnClickListener(v -> confirmShare(rec));
            actions.addView(btnShare);

            MaterialButton btnDel = new MaterialButton(requireContext(), null, com.google.android.material.R.attr.borderlessButtonStyle);
            btnDel.setText("Delete");
            btnDel.setOnClickListener(v -> new MaterialAlertDialogBuilder(requireContext())
                    .setTitle("Delete Document?")
                    .setMessage("Permanently delete \"" + rec.title + "\"?")
                    .setNegativeButton(android.R.string.cancel, null)
                    .setPositiveButton("Delete", (d, w) -> docRepo.deleteDocument(rec, null))
                    .show());
            actions.addView(btnDel);

            box.addView(actions);
            card.addView(box);
            binding.docsContainer.addView(card);
        }
    }

    private void previewDocument(DocumentRecord rec) {
        docRepo.decryptToTempFile(rec, file -> {
            if (!isAdded()) return;
            ImageView iv = new ImageView(requireContext());
            iv.setAdjustViewBounds(true);
            if (rec.mimeType.contains("pdf")) {
                try (ParcelFileDescriptor pfd = ParcelFileDescriptor.open(file, ParcelFileDescriptor.MODE_READ_ONLY);
                     PdfRenderer renderer = new PdfRenderer(pfd)) {
                    if (renderer.getPageCount() > 0) {
                        PdfRenderer.Page page = renderer.openPage(0);
                        Bitmap bmp = Bitmap.createBitmap(page.getWidth(), page.getHeight(), Bitmap.Config.ARGB_8888);
                        page.render(bmp, null, null, PdfRenderer.Page.RENDER_MODE_FOR_DISPLAY);
                        page.close();
                        iv.setImageBitmap(bmp);
                    }
                } catch (Exception e) {
                    Toast.makeText(requireContext(), "Unable to render PDF", Toast.LENGTH_SHORT).show();
                    return;
                }
            } else {
                Bitmap bmp = BitmapFactory.decodeFile(file.getAbsolutePath());
                iv.setImageBitmap(bmp);
            }
            new MaterialAlertDialogBuilder(requireContext())
                    .setTitle(rec.title)
                    .setView(iv)
                    .setPositiveButton(android.R.string.ok, (d, w) -> docRepo.clearPreviewCache())
                    .show();
        }, () -> {
            if (isAdded()) Toast.makeText(requireContext(), R.string.state_error_generic, Toast.LENGTH_SHORT).show();
        });
    }

    private void confirmShare(DocumentRecord rec) {
        new MaterialAlertDialogBuilder(requireContext())
                .setTitle("Share Sensitive Document?")
                .setMessage("You are about to share \"" + rec.title + "\" with another app.")
                .setNegativeButton(android.R.string.cancel, null)
                .setPositiveButton("Share", (d, w) -> docRepo.decryptToTempFile(rec, file -> {
                    if (!isAdded()) return;
                    Uri contentUri = FileProvider.getUriForFile(
                            requireContext(), requireContext().getPackageName() + ".fileprovider", file);
                    Intent share = new Intent(Intent.ACTION_SEND);
                    share.setType(rec.mimeType);
                    share.putExtra(Intent.EXTRA_STREAM, contentUri);
                    share.addFlags(Intent.FLAG_GRANT_READ_URI_PERMISSION);
                    startActivity(Intent.createChooser(share, "Share " + rec.title));
                }, null))
                .show();
    }

    @Override
    public void onDestroyView() {
        super.onDestroyView();
        docRepo.clearPreviewCache();
        binding = null;
    }
}
