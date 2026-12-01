package com.achudh.hnesscompanion.ui.navigate;

import android.Manifest;
import android.annotation.SuppressLint;
import android.content.Intent;
import android.content.pm.PackageManager;
import android.location.Address;
import android.location.Geocoder;
import android.location.Location;
import android.net.Uri;
import android.os.Bundle;
import android.text.Html;
import android.view.LayoutInflater;
import android.view.View;
import android.view.ViewGroup;
import android.widget.TextView;
import android.widget.Toast;

import androidx.annotation.NonNull;
import androidx.annotation.Nullable;
import androidx.core.content.ContextCompat;
import androidx.fragment.app.Fragment;
import androidx.navigation.Navigation;

import com.achudh.hnesscompanion.BuildConfig;
import com.achudh.hnesscompanion.R;
import com.achudh.hnesscompanion.data.entity.SavedDestination;
import com.achudh.hnesscompanion.data.repository.NavigationRepository;
import com.achudh.hnesscompanion.data.repository.SettingsRepository;
import com.achudh.hnesscompanion.databinding.FragmentNavigateBinding;
import com.achudh.hnesscompanion.navigation.PolylineDecoder;
import com.achudh.hnesscompanion.navigation.RouteResult;
import com.achudh.hnesscompanion.navigation.RoutesApiClient;
import com.achudh.hnesscompanion.util.AppExecutors;
import com.achudh.hnesscompanion.util.UnitConverter;
import com.google.android.gms.location.FusedLocationProviderClient;
import com.google.android.gms.location.LocationServices;
import com.google.android.gms.maps.CameraUpdateFactory;
import com.google.android.gms.maps.GoogleMap;
import com.google.android.gms.maps.SupportMapFragment;
import com.google.android.gms.maps.model.LatLng;
import com.google.android.gms.maps.model.MapStyleOptions;
import com.google.android.gms.maps.model.MarkerOptions;
import com.google.android.gms.maps.model.PolylineOptions;
import com.google.android.material.dialog.MaterialAlertDialogBuilder;

import java.util.ArrayList;
import java.util.List;
import java.util.Locale;

/**
 * Module C: Smart Navigation (Routes API + Google Maps hand-off + Saved Places).
 */
public class NavigateFragment extends Fragment {

    private FragmentNavigateBinding binding;
    private NavigationRepository navRepo;
    private FusedLocationProviderClient fusedClient;
    private GoogleMap googleMap;

    private Location lastKnownLocation;
    private double selectedDestLat = 0;
    private double selectedDestLng = 0;
    private String selectedDestName = "";
    private String distanceUnit = UnitConverter.DIST_KM;
    private List<SavedDestination> savedDestinations = new ArrayList<>();

    @Nullable
    @Override
    public View onCreateView(@NonNull LayoutInflater inflater, @Nullable ViewGroup container,
                             @Nullable Bundle savedInstanceState) {
        binding = FragmentNavigateBinding.inflate(inflater, container, false);
        return binding.getRoot();
    }

    @Override
    public void onViewCreated(@NonNull View view, @Nullable Bundle savedInstanceState) {
        super.onViewCreated(view, savedInstanceState);
        navRepo = new NavigationRepository(requireContext());
        fusedClient = LocationServices.getFusedLocationProviderClient(requireContext());

        boolean hasMapKey = BuildConfig.MAPS_API_KEY != null && !BuildConfig.MAPS_API_KEY.trim().isEmpty();
        binding.cardMissingKey.setVisibility(hasMapKey ? View.GONE : View.VISIBLE);
        binding.mapContainer.setVisibility(hasMapKey ? View.VISIBLE : View.GONE);

        if (hasMapKey) {
            SupportMapFragment mapFrag = (SupportMapFragment) getChildFragmentManager()
                    .findFragmentById(R.id.map_container);
            if (mapFrag != null) {
                mapFrag.getMapAsync(this::onMapReady);
            }
        }

        binding.btnSearch.setOnClickListener(v -> performSearch());
        binding.chipTraffic.setOnCheckedChangeListener((b, checked) -> {
            if (googleMap != null) googleMap.setTrafficEnabled(checked);
        });
        binding.chipVoice.setOnClickListener(v ->
                Navigation.findNavController(v).navigate(R.id.action_navigate_to_voice));

        setupSpecialPlaceChip(binding.chipHome, SavedDestination.TYPE_HOME, "Home");
        setupSpecialPlaceChip(binding.chipWork, SavedDestination.TYPE_WORK, "Work");
        setupSpecialPlaceChip(binding.chipCollege, SavedDestination.TYPE_COLLEGE, "College");

        binding.btnStartGmaps.setOnClickListener(v -> launchGoogleMapsNavigation());
        binding.btnSaveFav.setOnClickListener(v -> {
            if (!selectedDestName.isEmpty()) {
                navRepo.saveSpecialPlace(SavedDestination.TYPE_FAVOURITE,
                        selectedDestName, "", selectedDestLat, selectedDestLng);
                Toast.makeText(requireContext(), "Saved to Favourites", Toast.LENGTH_SHORT).show();
            }
        });

        new SettingsRepository(requireContext()).observeSettings().observe(getViewLifecycleOwner(), s -> {
            if (s != null) distanceUnit = s.distanceUnit;
        });

        navRepo.observeAllDestinations().observe(getViewLifecycleOwner(), list -> {
            savedDestinations = list != null ? list : new ArrayList<>();
            renderSavedPlaces();
        });

        fetchCurrentLocation();
    }

    @SuppressLint("MissingPermission")
    private void onMapReady(GoogleMap map) {
        googleMap = map;
        try {
            googleMap.setMapStyle(MapStyleOptions.loadRawResourceStyle(requireContext(), R.raw.map_style_dark));
        } catch (Exception ignored) {
        }
        googleMap.getUiSettings().setCompassEnabled(true);
        googleMap.getUiSettings().setZoomControlsEnabled(false);
        if (hasLocationPerm()) {
            googleMap.setMyLocationEnabled(true);
        }
        googleMap.setOnMapLongClickListener(latLng -> {
            selectedDestLat = latLng.latitude;
            selectedDestLng = latLng.longitude;
            selectedDestName = String.format(Locale.US, "Pinned (%.4f, %.4f)", latLng.latitude, latLng.longitude);
            onDestinationSelected();
        });
        if (lastKnownLocation != null) {
            googleMap.moveCamera(CameraUpdateFactory.newLatLngZoom(
                    new LatLng(lastKnownLocation.getLatitude(), lastKnownLocation.getLongitude()), 14f));
        }
    }

    @SuppressLint("MissingPermission")
    private void fetchCurrentLocation() {
        if (!hasLocationPerm()) return;
        fusedClient.getLastLocation().addOnSuccessListener(loc -> {
            if (loc != null) {
                lastKnownLocation = loc;
                // Speed safety lock: > 10 km/h (2.78 m/s) disables typing
                boolean moving = loc.hasSpeed() && loc.getSpeed() > 2.78f;
                if (binding != null) {
                    binding.etSearch.setEnabled(!moving);
                    binding.tilSearch.setHelperText(moving ? "Stop safely to search" : null);
                }
                if (googleMap != null) {
                    googleMap.moveCamera(CameraUpdateFactory.newLatLngZoom(
                            new LatLng(loc.getLatitude(), loc.getLongitude()), 14f));
                }
            }
        });
    }

    private void performSearch() {
        String query = binding.etSearch.getText() != null ? binding.etSearch.getText().toString().trim() : "";
        if (query.isEmpty()) return;
        AppExecutors.getInstance().networkIO().execute(() -> {
            try {
                Geocoder geocoder = new Geocoder(requireContext(), Locale.getDefault());
                List<Address> results = geocoder.getFromLocationName(query, 3);
                AppExecutors.getInstance().mainThread().execute(() -> {
                    if (results == null || results.isEmpty()) {
                        Toast.makeText(requireContext(), "Place not found", Toast.LENGTH_SHORT).show();
                        return;
                    }
                    Address addr = results.get(0);
                    selectedDestLat = addr.getLatitude();
                    selectedDestLng = addr.getLongitude();
                    selectedDestName = query;
                    navRepo.saveSpecialPlace(SavedDestination.TYPE_RECENT, query,
                            addr.getAddressLine(0), selectedDestLat, selectedDestLng);
                    onDestinationSelected();
                });
            } catch (Exception e) {
                AppExecutors.getInstance().mainThread().execute(() ->
                        Toast.makeText(requireContext(), "Search unavailable offline", Toast.LENGTH_SHORT).show());
            }
        });
    }

    private void onDestinationSelected() {
        if (binding == null) return;
        binding.cardRouteSummary.setVisibility(View.VISIBLE);
        binding.tvRouteDest.setText(selectedDestName);
        binding.tvRouteEta.setText("Calculating route…");
        binding.tvRouteSteps.setText("");

        if (googleMap != null) {
            googleMap.clear();
            LatLng dest = new LatLng(selectedDestLat, selectedDestLng);
            googleMap.addMarker(new MarkerOptions().position(dest).title(selectedDestName));
            googleMap.animateCamera(CameraUpdateFactory.newLatLngZoom(dest, 13f));
        }

        if (lastKnownLocation == null) {
            binding.tvRouteEta.setText("Current GPS location unavailable — use 'Start in Google Maps'.");
            return;
        }

        RoutesApiClient.computeRoutes(
                lastKnownLocation.getLatitude(), lastKnownLocation.getLongitude(),
                selectedDestLat, selectedDestLng,
                new RoutesApiClient.RouteCallback() {
                    @Override
                    public void onSuccess(List<RouteResult> routes) {
                        if (binding == null || routes.isEmpty()) return;
                        RouteResult primary = routes.get(0);
                        binding.tvRouteEta.setText(String.format(Locale.getDefault(), "%s · %s (%s)",
                                UnitConverter.formatDistance(primary.distanceMetres, distanceUnit),
                                UnitConverter.formatDuration(primary.durationMillis),
                                primary.travelModeUsed));

                        navRepo.recordRouteHistory(selectedDestName, selectedDestLat, selectedDestLng,
                                primary.distanceMetres, primary.durationMillis);

                        if (googleMap != null) {
                            for (int i = routes.size() - 1; i >= 0; i--) {
                                PolylineOptions opts = new PolylineOptions()
                                        .width(i == 0 ? 12f : 8f)
                                        .color(i == 0 ? 0xFFEF5350 : 0x8890A4AE);
                                for (PolylineDecoder.LatLngPoint pt : routes.get(i).polyline) {
                                    opts.add(new LatLng(pt.lat, pt.lng));
                                }
                                googleMap.addPolyline(opts);
                            }
                        }

                        StringBuilder stepsText = new StringBuilder();
                        for (int i = 0; i < primary.steps.size() && i < 10; i++) {
                            RouteResult.Step st = primary.steps.get(i);
                            String clean = Html.fromHtml(st.instruction, Html.FROM_HTML_MODE_COMPACT).toString();
                            stepsText.append(i + 1).append(". ").append(clean)
                                    .append(" (").append(st.distanceMetres).append(" m)\n");
                        }
                        binding.tvRouteSteps.setText(stepsText.toString().trim());
                    }

                    @Override
                    public void onError(String readableMessage) {
                        if (binding != null) {
                            binding.tvRouteEta.setText(readableMessage);
                        }
                    }
                });
    }

    private void setupSpecialPlaceChip(View chip, String type, String label) {
        chip.setOnClickListener(v -> {
            for (SavedDestination d : savedDestinations) {
                if (type.equals(d.type)) {
                    selectedDestLat = d.latitude;
                    selectedDestLng = d.longitude;
                    selectedDestName = d.name;
                    onDestinationSelected();
                    return;
                }
            }
            Toast.makeText(requireContext(), "Long-press " + label + " to save your current location", Toast.LENGTH_SHORT).show();
        });
        chip.setOnLongClickListener(v -> {
            if (lastKnownLocation == null) {
                Toast.makeText(requireContext(), "Waiting for GPS fix to set " + label, Toast.LENGTH_SHORT).show();
                return true;
            }
            new MaterialAlertDialogBuilder(requireContext())
                    .setTitle("Set " + label)
                    .setMessage("Save current GPS location as " + label + "?")
                    .setNegativeButton(android.R.string.cancel, null)
                    .setPositiveButton("Save", (d, w) -> {
                        navRepo.saveSpecialPlace(type, label, "",
                                lastKnownLocation.getLatitude(), lastKnownLocation.getLongitude());
                        Toast.makeText(requireContext(), label + " saved", Toast.LENGTH_SHORT).show();
                    })
                    .show();
            return true;
        });
    }

    private void renderSavedPlaces() {
        if (binding == null) return;
        binding.savedPlacesContainer.removeAllViews();
        for (SavedDestination d : savedDestinations) {
            TextView tv = new TextView(requireContext());
            tv.setPadding(8, 12, 8, 12);
            tv.setText(d.type + ": " + d.name);
            tv.setOnClickListener(v -> {
                selectedDestLat = d.latitude;
                selectedDestLng = d.longitude;
                selectedDestName = d.name;
                onDestinationSelected();
            });
            binding.savedPlacesContainer.addView(tv);
        }
    }

    private void launchGoogleMapsNavigation() {
        String q = (selectedDestLat != 0 || selectedDestLng != 0)
                ? selectedDestLat + "," + selectedDestLng
                : Uri.encode(selectedDestName);
        try {
            startActivity(new Intent(Intent.ACTION_VIEW, Uri.parse("google.navigation:q=" + q + "&mode=l")));
        } catch (Exception e) {
            try {
                startActivity(new Intent(Intent.ACTION_VIEW, Uri.parse("google.navigation:q=" + q + "&mode=d")));
            } catch (Exception ex) {
                Toast.makeText(requireContext(), "Google Maps is not installed", Toast.LENGTH_SHORT).show();
            }
        }
    }

    private boolean hasLocationPerm() {
        return ContextCompat.checkSelfPermission(requireContext(), Manifest.permission.ACCESS_FINE_LOCATION)
                == PackageManager.PERMISSION_GRANTED;
    }

    @Override
    public void onDestroyView() {
        super.onDestroyView();
        binding = null;
    }
}
