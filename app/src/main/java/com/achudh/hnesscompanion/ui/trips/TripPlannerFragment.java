package com.achudh.hnesscompanion.ui.trips;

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
import androidx.appcompat.app.AlertDialog;
import androidx.fragment.app.Fragment;
import androidx.navigation.Navigation;
import androidx.recyclerview.widget.LinearLayoutManager;
import androidx.recyclerview.widget.RecyclerView;

import com.achudh.hnesscompanion.R;
import com.achudh.hnesscompanion.data.entity.TripPlan;
import com.achudh.hnesscompanion.data.entity.TripStop;
import com.achudh.hnesscompanion.data.repository.TripRepository;
import com.achudh.hnesscompanion.databinding.DialogEditTripBinding;
import com.achudh.hnesscompanion.databinding.FragmentTripPlannerBinding;
import com.achudh.hnesscompanion.databinding.ItemTripPlanBinding;
import com.achudh.hnesscompanion.export.RideExportHelper;
import com.google.android.material.dialog.MaterialAlertDialogBuilder;

import java.io.OutputStream;
import java.nio.charset.StandardCharsets;
import java.util.ArrayList;
import java.util.List;

/**
 * Module L: Multi-stop Trip Planner.
 */
public class TripPlannerFragment extends Fragment {

    private FragmentTripPlannerBinding binding;
    private TripRepository tripRepository;
    private final List<TripPlan> allTrips = new ArrayList<>();
    private final List<TripPlan> visibleTrips = new ArrayList<>();
    private TripAdapter adapter;
    private TripPlan pendingGpxTrip;

    private final ActivityResultLauncher<String> exportTripGpxLauncher =
            registerForActivityResult(new ActivityResultContracts.CreateDocument("application/gpx+xml"), uri -> {
                if (uri != null && pendingGpxTrip != null) {
                    TripPlan trip = pendingGpxTrip;
                    tripRepository.getStops(trip.id, stops -> {
                        String gpx = RideExportHelper.buildTripGpx(trip, stops);
                        try (OutputStream os = requireContext().getContentResolver().openOutputStream(uri)) {
                            if (os != null) {
                                os.write(gpx.getBytes(StandardCharsets.UTF_8));
                                Toast.makeText(requireContext(), "Trip GPX exported", Toast.LENGTH_SHORT).show();
                            }
                        } catch (Exception e) {
                            Toast.makeText(requireContext(), R.string.state_error_generic, Toast.LENGTH_SHORT).show();
                        }
                    });
                }
            });

    @Nullable
    @Override
    public View onCreateView(@NonNull LayoutInflater inflater, @Nullable ViewGroup container,
                             @Nullable Bundle savedInstanceState) {
        binding = FragmentTripPlannerBinding.inflate(inflater, container, false);
        return binding.getRoot();
    }

    @Override
    public void onViewCreated(@NonNull View view, @Nullable Bundle savedInstanceState) {
        super.onViewCreated(view, savedInstanceState);
        tripRepository = new TripRepository(requireContext());

        adapter = new TripAdapter();
        binding.rvTrips.setLayoutManager(new LinearLayoutManager(requireContext()));
        binding.rvTrips.setAdapter(adapter);

        binding.btnBack.setOnClickListener(v -> Navigation.findNavController(v).navigateUp());
        binding.btnNewTrip.setOnClickListener(v -> showEditTripDialog(null));
        binding.switchFavOnly.setOnCheckedChangeListener((b, checked) -> applyFilter());

        tripRepository.observeAllTrips().observe(getViewLifecycleOwner(), trips -> {
            allTrips.clear();
            if (trips != null) allTrips.addAll(trips);
            applyFilter();
        });
    }

    private void applyFilter() {
        if (binding == null) return;
        boolean favOnly = binding.switchFavOnly.isChecked();
        visibleTrips.clear();
        for (TripPlan t : allTrips) {
            if (!favOnly || t.isFavourite) {
                visibleTrips.add(t);
            }
        }
        binding.tvTripsEmpty.setVisibility(visibleTrips.isEmpty() ? View.VISIBLE : View.GONE);
        adapter.notifyDataSetChanged();
    }

    private void showEditTripDialog(@Nullable TripPlan existing) {
        DialogEditTripBinding dBinding = DialogEditTripBinding.inflate(getLayoutInflater());
        if (existing != null) {
            dBinding.etTripName.setText(existing.name);
            dBinding.etStartName.setText(existing.startName);
            dBinding.etDestName.setText(existing.destName);
            dBinding.etTripNotes.setText(existing.notes);
        }

        AlertDialog dialog = new MaterialAlertDialogBuilder(requireContext())
                .setTitle(existing == null ? "New Trip" : "Edit Trip")
                .setView(dBinding.getRoot())
                .setNegativeButton(android.R.string.cancel, null)
                .setPositiveButton("Save", null)
                .create();

        dialog.setOnShowListener(d -> dialog.getButton(AlertDialog.BUTTON_POSITIVE).setOnClickListener(v -> {
            String name = textOf(dBinding.etTripName);
            String dest = textOf(dBinding.etDestName);
            if (name.isEmpty()) {
                dBinding.tilTripName.setError("Trip name is required");
                return;
            }
            if (dest.isEmpty()) {
                dBinding.tilDestName.setError("Destination is required");
                return;
            }
            TripPlan trip = existing != null ? existing : new TripPlan();
            trip.name = name;
            trip.startName = textOf(dBinding.etStartName);
            trip.destName = dest;
            trip.notes = textOf(dBinding.etTripNotes);

            List<TripStop> stops = new ArrayList<>();
            String rawStops = textOf(dBinding.etStopsCsv);
            if (!rawStops.isEmpty()) {
                String[] parts = rawStops.split(",");
                for (int i = 0; i < parts.length && i < 8; i++) {
                    String sName = parts[i].trim();
                    if (!sName.isEmpty()) {
                        TripStop stop = new TripStop();
                        stop.name = sName;
                        stop.orderIndex = stops.size();
                        stops.add(stop);
                    }
                }
            }
            tripRepository.saveTrip(trip, stops, null);
            dialog.dismiss();
        }));
        dialog.show();
    }

    private static String textOf(android.widget.EditText et) {
        return et.getText() != null ? et.getText().toString().trim() : "";
    }

    private final class TripAdapter extends RecyclerView.Adapter<TripAdapter.TripVH> {

        @NonNull
        @Override
        public TripVH onCreateViewHolder(@NonNull ViewGroup parent, int viewType) {
            return new TripVH(ItemTripPlanBinding.inflate(
                    LayoutInflater.from(parent.getContext()), parent, false));
        }

        @Override
        public void onBindViewHolder(@NonNull TripVH holder, int position) {
            TripPlan t = visibleTrips.get(position);
            holder.binding.tvTripName.setText(t.name);
            String start = t.startName.isEmpty() ? "Current location" : t.startName;
            holder.binding.tvTripRoute.setText(start + " → " + t.destName);
            holder.binding.tvTripMeta.setText(t.notes.isEmpty() ? "Two-wheeler route" : t.notes);
            holder.binding.btnTripFav.setText(t.isFavourite ? "★" : "☆");

            holder.binding.btnTripFav.setOnClickListener(v -> tripRepository.toggleFavourite(t));
            holder.itemView.setOnClickListener(v -> showEditTripDialog(t));

            holder.binding.btnTripNav.setOnClickListener(v -> {
                try {
                    Uri uri = Uri.parse("google.navigation:q=" + Uri.encode(t.destName) + "&mode=l");
                    startActivity(new Intent(Intent.ACTION_VIEW, uri));
                } catch (Exception e) {
                    Navigation.findNavController(v).navigate(R.id.navigateFragment);
                }
            });

            holder.binding.btnTripGpx.setOnClickListener(v -> {
                pendingGpxTrip = t;
                exportTripGpxLauncher.launch(t.name.replaceAll("[^a-zA-Z0-9_-]", "_") + ".gpx");
            });

            holder.binding.btnTripShare.setOnClickListener(v -> {
                tripRepository.getStops(t.id, stops -> {
                    StringBuilder sb = new StringBuilder();
                    sb.append(t.name).append("\nFrom: ").append(start);
                    for (TripStop s : stops) {
                        sb.append("\nStop: ").append(s.name);
                    }
                    sb.append("\nTo: ").append(t.destName);
                    Intent share = new Intent(Intent.ACTION_SEND);
                    share.setType("text/plain");
                    share.putExtra(Intent.EXTRA_TEXT, sb.toString());
                    startActivity(Intent.createChooser(share, "Share Trip"));
                });
            });

            holder.binding.btnTripDelete.setOnClickListener(v ->
                    new MaterialAlertDialogBuilder(requireContext())
                            .setTitle("Delete Trip?")
                            .setMessage("Delete \"" + t.name + "\" and all its stops?")
                            .setNegativeButton(android.R.string.cancel, null)
                            .setPositiveButton("Delete", (d, w) -> tripRepository.deleteTrip(t.id, null))
                            .show());
        }

        @Override
        public int getItemCount() {
            return visibleTrips.size();
        }

        final class TripVH extends RecyclerView.ViewHolder {
            final ItemTripPlanBinding binding;
            TripVH(ItemTripPlanBinding b) { super(b.getRoot()); binding = b; }
        }
    }

    @Override
    public void onDestroyView() {
        super.onDestroyView();
        binding = null;
    }
}
