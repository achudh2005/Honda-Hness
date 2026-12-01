package com.achudh.hnesscompanion.ui.home;

import android.Manifest;
import android.bluetooth.BluetoothAdapter;
import android.bluetooth.BluetoothManager;
import android.content.Context;
import android.content.Intent;
import android.content.IntentFilter;
import android.content.pm.PackageManager;
import android.graphics.Bitmap;
import android.graphics.BitmapFactory;
import android.location.LocationManager;
import android.media.AudioDeviceInfo;
import android.media.AudioManager;
import android.os.BatteryManager;
import android.os.Build;
import android.text.TextUtils;
import android.view.LayoutInflater;
import android.view.View;
import android.view.ViewGroup;

import androidx.annotation.NonNull;
import androidx.core.content.ContextCompat;
import androidx.recyclerview.widget.RecyclerView;

import com.achudh.hnesscompanion.R;
import com.achudh.hnesscompanion.bluetooth.BluetoothStateManager;
import com.achudh.hnesscompanion.data.entity.MotorcycleProfile;
import com.achudh.hnesscompanion.data.entity.OdometerEntry;
import com.achudh.hnesscompanion.data.entity.RideHistory;
import com.achudh.hnesscompanion.data.entity.UserSettings;
import com.achudh.hnesscompanion.media.MediaSessionControllerManager;
import com.achudh.hnesscompanion.media.MusicUiState;
import com.achudh.hnesscompanion.service.RideTrackingService;
import com.achudh.hnesscompanion.databinding.ItemDashEditRowBinding;
import com.achudh.hnesscompanion.databinding.ItemDashInfoBinding;
import com.achudh.hnesscompanion.databinding.ItemDashMotorcycleBinding;
import com.achudh.hnesscompanion.databinding.ItemDashMusicBinding;
import com.achudh.hnesscompanion.databinding.ItemDashQuickActionsBinding;
import com.achudh.hnesscompanion.databinding.ItemDashWelcomeBinding;
import com.achudh.hnesscompanion.util.OdometerValidator;
import com.achudh.hnesscompanion.util.UnitConverter;

import java.io.File;
import java.text.DateFormat;
import java.util.ArrayList;
import java.util.Calendar;
import java.util.Collections;
import java.util.Date;
import java.util.List;

public class DashboardAdapter extends RecyclerView.Adapter<RecyclerView.ViewHolder> {

    public interface DashboardCallbacks {
        void onOpenMotorcycleProfile();
        void onOpenMusicTab();
        void onOpenMusicApp();
        void onOpenNavigateTab();
        void onNavigateLongPress();
        void onOpenRidesTab();
        void onOpenSettingsTab();
        void onOpenPermissions();
        void onOpenBluetoothManager();
        void onOpenVoiceAssistant();
        void onOpenMaintenance();
        void onOpenFuel();
        void onOpenExpenses();
        void onOpenDocuments();
        void onOpenLocationSettings();
        void onOpenWeather();
        void onQuickActionPlaceholder(String featureName);
        void onEditConfigChanged(List<DashboardCardConfig> updated);
    }

    private static final int VT_EDIT = 0;
    private static final int VT_WELCOME = 1;
    private static final int VT_MOTORCYCLE = 2;
    private static final int VT_MUSIC = 3;
    private static final int VT_QUICK_ACTIONS = 4;
    private static final int VT_INFO = 5;

    private final DashboardCallbacks callbacks;
    private final List<DashboardCardConfig> allConfigs = new ArrayList<>();
    private final List<DashboardCardConfig> displayItems = new ArrayList<>();
    private final List<OdometerEntry> recentOdometer = new ArrayList<>();

    private UserSettings settings = new UserSettings();
    private MotorcycleProfile profile = new MotorcycleProfile();
    private MusicUiState musicState = new MusicUiState();
    private RideTrackingService.LiveRideState liveRideState = new RideTrackingService.LiveRideState();
    private RideHistory latestRide = null;
    private BluetoothStateManager.BluetoothSnapshot btSnapshot = new BluetoothStateManager.BluetoothSnapshot();
    private boolean editMode = false;

    public DashboardAdapter(DashboardCallbacks callbacks) {
        this.callbacks = callbacks;
    }

    public void setData(List<DashboardCardConfig> configs, UserSettings settings,
                        MotorcycleProfile profile, List<OdometerEntry> odometerEntries,
                        MusicUiState musicState, RideTrackingService.LiveRideState liveRideState,
                        RideHistory latestRide, BluetoothStateManager.BluetoothSnapshot btSnapshot,
                        boolean editMode) {
        this.allConfigs.clear();
        this.allConfigs.addAll(configs);
        if (settings != null) this.settings = settings;
        if (profile != null) this.profile = profile;
        if (musicState != null) this.musicState = musicState;
        if (liveRideState != null) this.liveRideState = liveRideState;
        if (btSnapshot != null) this.btSnapshot = btSnapshot;
        this.latestRide = latestRide;
        this.recentOdometer.clear();
        if (odometerEntries != null) this.recentOdometer.addAll(odometerEntries);
        this.editMode = editMode;

        rebuildDisplayItems();
        notifyDataSetChanged();
    }

    public boolean isEditMode() {
        return editMode;
    }

    public void moveItem(int fromPos, int toPos) {
        if (!editMode || fromPos < 0 || toPos < 0
                || fromPos >= allConfigs.size() || toPos >= allConfigs.size()) {
            return;
        }
        Collections.swap(allConfigs, fromPos, toPos);
        Collections.swap(displayItems, fromPos, toPos);
        notifyItemMoved(fromPos, toPos);
        callbacks.onEditConfigChanged(new ArrayList<>(allConfigs));
    }

    private void rebuildDisplayItems() {
        displayItems.clear();
        for (DashboardCardConfig cfg : allConfigs) {
            if (editMode || cfg.visible) {
                displayItems.add(cfg);
            }
        }
    }

    @Override
    public int getItemViewType(int position) {
        if (editMode) return VT_EDIT;
        DashboardCardConfig.CardType type = displayItems.get(position).type;
        switch (type) {
            case WELCOME:
                return VT_WELCOME;
            case MOTORCYCLE:
                return VT_MOTORCYCLE;
            case MUSIC:
                return VT_MUSIC;
            case QUICK_ACTIONS:
                return VT_QUICK_ACTIONS;
            default:
                return VT_INFO;
        }
    }

    @NonNull
    @Override
    public RecyclerView.ViewHolder onCreateViewHolder(@NonNull ViewGroup parent, int viewType) {
        LayoutInflater inf = LayoutInflater.from(parent.getContext());
        switch (viewType) {
            case VT_EDIT:
                return new EditVH(ItemDashEditRowBinding.inflate(inf, parent, false));
            case VT_WELCOME:
                return new WelcomeVH(ItemDashWelcomeBinding.inflate(inf, parent, false));
            case VT_MOTORCYCLE:
                return new MotorcycleVH(ItemDashMotorcycleBinding.inflate(inf, parent, false));
            case VT_MUSIC:
                return new MusicVH(ItemDashMusicBinding.inflate(inf, parent, false));
            case VT_QUICK_ACTIONS:
                return new QuickActionsVH(ItemDashQuickActionsBinding.inflate(inf, parent, false));
            default:
                return new InfoVH(ItemDashInfoBinding.inflate(inf, parent, false));
        }
    }

    @Override
    public void onBindViewHolder(@NonNull RecyclerView.ViewHolder holder, int position) {
        DashboardCardConfig cfg = displayItems.get(position);
        Context ctx = holder.itemView.getContext();

        if (holder instanceof EditVH) {
            EditVH vh = (EditVH) holder;
            vh.binding.tvEditCardLabel.setText(cfg.type.label);
            vh.binding.switchEditVisible.setOnCheckedChangeListener(null);
            vh.binding.switchEditVisible.setChecked(cfg.visible);
            vh.binding.switchEditVisible.setOnCheckedChangeListener((buttonView, isChecked) -> {
                cfg.visible = isChecked;
                callbacks.onEditConfigChanged(new ArrayList<>(allConfigs));
            });
            return;
        }

        if (holder instanceof WelcomeVH) {
            WelcomeVH vh = (WelcomeVH) holder;
            vh.binding.tvWelcome.setText(buildGreeting(ctx, settings.riderName));
            return;
        }

        if (holder instanceof MotorcycleVH) {
            MotorcycleVH vh = (MotorcycleVH) holder;
            vh.binding.tvBikeName.setText(profile.nickname);
            String maskedReg = OdometerValidator.maskRegistration(profile.registrationNumber, settings.maskRegistrationNumber);
            String modelReg = profile.brand + " " + profile.model + (maskedReg.isEmpty() ? "" : " · " + maskedReg);
            vh.binding.tvBikeModelReg.setText(modelReg);
            if (profile.currentOdometerTenthsKm > 0 || profile.odometerUpdatedMillis > 0) {
                vh.binding.tvBikeOdometer.setText("Odometer (entered by you): " +
                        UnitConverter.formatOdometerTenths(profile.currentOdometerTenthsKm, settings.distanceUnit));
            } else {
                vh.binding.tvBikeOdometer.setText("Tap to set odometer & details");
            }
            bindBikeThumb(vh);
            vh.itemView.setOnClickListener(v -> callbacks.onOpenMotorcycleProfile());
            return;
        }

        if (holder instanceof MusicVH) {
            MusicVH vh = (MusicVH) holder;
            MediaSessionControllerManager mediaMgr = MediaSessionControllerManager.getInstance(ctx);
            boolean hasActiveSession = musicState.status != MusicUiState.Status.NO_SESSION
                    && musicState.status != MusicUiState.Status.ACCESS_NEEDED;

            if (musicState.title.isEmpty()) {
                vh.binding.tvSongTitle.setText(R.string.dash_music_none);
                vh.binding.tvSongArtist.setText(R.string.dash_music_subtitle);
            } else {
                vh.binding.tvSongTitle.setText(musicState.title);
                vh.binding.tvSongArtist.setText(musicState.artist.isEmpty() ? musicState.appLabel : musicState.artist);
            }

            vh.binding.btnPlayPause.setText(musicState.status == MusicUiState.Status.PLAYING ? "Pause" : "Play");
            vh.binding.btnOpenMusicApp.setVisibility(hasActiveSession ? View.GONE : View.VISIBLE);
            vh.binding.btnPrev.setOnClickListener(v -> mediaMgr.skipToPrevious());
            vh.binding.btnPlayPause.setOnClickListener(v -> mediaMgr.playPause());
            vh.binding.btnNext.setOnClickListener(v -> mediaMgr.skipToNext());
            vh.binding.btnOpenMusicApp.setOnClickListener(v -> callbacks.onOpenMusicApp());
            vh.itemView.setOnClickListener(v -> callbacks.onOpenMusicTab());
            return;
        }

        if (holder instanceof QuickActionsVH) {
            QuickActionsVH vh = (QuickActionsVH) holder;
            vh.binding.qaStartRide.setOnClickListener(v -> callbacks.onOpenRidesTab());
            vh.binding.qaBikeProfile.setOnClickListener(v -> callbacks.onOpenMotorcycleProfile());
            vh.binding.qaAddFuel.setOnClickListener(v -> callbacks.onOpenFuel());
            vh.binding.qaAddService.setOnClickListener(v -> callbacks.onOpenMaintenance());
            vh.binding.qaVoice.setOnClickListener(v -> callbacks.onOpenVoiceAssistant());
            vh.binding.qaDocuments.setOnClickListener(v -> callbacks.onOpenDocuments());
            return;
        }

        if (holder instanceof InfoVH) {
            bindInfoCard((InfoVH) holder, cfg.type, ctx);
        }
    }

    private void bindInfoCard(InfoVH vh, DashboardCardConfig.CardType type, Context ctx) {
        vh.binding.btnCardAction.setVisibility(View.GONE);
        vh.binding.tvCardBody.setTextColor(ContextCompat.getColor(ctx, R.color.dark_on_surface_variant));
        vh.itemView.setOnClickListener(null);
        vh.itemView.setOnLongClickListener(null);

        switch (type) {
            case NAVIGATION:
                vh.binding.tvCardTitle.setText(R.string.dash_nav_title);
                vh.binding.tvCardBody.setText(R.string.dash_nav_desc);
                vh.itemView.setOnClickListener(v -> callbacks.onOpenNavigateTab());
                vh.itemView.setOnLongClickListener(v -> {
                    callbacks.onNavigateLongPress();
                    return true;
                });
                break;
            case GPS_STATUS:
                bindGpsCard(vh, ctx);
                break;
            case BT_STATUS:
                bindBluetoothCard(vh, ctx);
                vh.itemView.setOnClickListener(v -> callbacks.onOpenBluetoothManager());
                break;
            case BATTERY_STATUS:
                bindBatteryCard(vh, ctx);
                break;
            case RIDE_STATUS:
                if (liveRideState.state == RideTrackingService.State.RECORDING
                        || liveRideState.state == RideTrackingService.State.PAUSED) {
                    String prefix = liveRideState.state == RideTrackingService.State.PAUSED ? "Paused" : "Riding (GPS)";
                    vh.binding.tvCardTitle.setText(prefix);
                    vh.binding.tvCardBody.setText(
                            UnitConverter.formatDistance(liveRideState.distanceMetres, settings.distanceUnit)
                                    + " · " + UnitConverter.formatDuration(liveRideState.durationMillis));
                } else {
                    vh.binding.tvCardTitle.setText(R.string.dash_ride_none);
                    vh.binding.tvCardBody.setText(R.string.dash_ride_start_hint);
                }
                vh.itemView.setOnClickListener(v -> callbacks.onOpenRidesTab());
                break;
            case RECENT_RIDE:
                vh.binding.tvCardTitle.setText("Recent Ride");
                if (latestRide == null) {
                    vh.binding.tvCardBody.setText(R.string.dash_recent_ride_empty);
                } else {
                    String dt = DateFormat.getDateInstance(DateFormat.MEDIUM).format(new Date(latestRide.startTimeMillis));
                    vh.binding.tvCardBody.setText(dt + " · "
                            + UnitConverter.formatDistance(latestRide.distanceMetres, settings.distanceUnit)
                            + " · " + UnitConverter.formatDuration(latestRide.durationMillis));
                }
                vh.itemView.setOnClickListener(v -> callbacks.onOpenRidesTab());
                break;
            case MAINTENANCE:
                vh.binding.tvCardTitle.setText("Maintenance");
                vh.binding.tvCardBody.setText("Tap to view reminders & service history");
                vh.itemView.setOnClickListener(v -> callbacks.onOpenMaintenance());
                break;
            case FUEL:
                vh.binding.tvCardTitle.setText("Fuel & Expenses");
                vh.binding.tvCardBody.setText("Tap to log fuel & view mileage");
                vh.binding.btnCardAction.setVisibility(View.VISIBLE);
                vh.binding.btnCardAction.setText("Expenses");
                vh.binding.btnCardAction.setOnClickListener(v -> callbacks.onOpenExpenses());
                vh.itemView.setOnClickListener(v -> callbacks.onOpenFuel());
                break;
            case RECENT_ACTIVITIES:
                vh.binding.tvCardTitle.setText("Recent Activities");
                if (recentOdometer.isEmpty()) {
                    vh.binding.tvCardBody.setText(R.string.dash_activities_empty);
                } else {
                    OdometerEntry latest = recentOdometer.get(0);
                    String date = DateFormat.getDateInstance(DateFormat.SHORT).format(new Date(latest.timestampMillis));
                    vh.binding.tvCardBody.setText("Odometer updated to "
                            + UnitConverter.formatOdometerTenths(latest.odometerTenthsKm, settings.distanceUnit)
                            + " on " + date);
                }
                break;
            case NOTIFICATIONS:
                vh.binding.tvCardTitle.setText("Reminders");
                vh.binding.tvCardBody.setText(R.string.dash_notifications_empty);
                break;
            case WEATHER:
                vh.binding.tvCardTitle.setText(R.string.dash_weather_title);
                vh.binding.tvCardBody.setText("Check local weather before riding");
                vh.binding.btnCardAction.setVisibility(View.VISIBLE);
                vh.binding.btnCardAction.setText(R.string.dash_weather_open);
                vh.binding.btnCardAction.setOnClickListener(v -> callbacks.onOpenWeather());
                break;
            case SETTINGS:
                vh.binding.tvCardTitle.setText(R.string.dash_settings_title);
                vh.binding.tvCardBody.setText(R.string.dash_settings_desc);
                vh.itemView.setOnClickListener(v -> callbacks.onOpenSettingsTab());
                break;
            default:
                break;
        }
    }

    private void bindGpsCard(InfoVH vh, Context ctx) {
        vh.binding.tvCardTitle.setText("GPS Status");
        boolean hasLoc = ContextCompat.checkSelfPermission(ctx, Manifest.permission.ACCESS_FINE_LOCATION) == PackageManager.PERMISSION_GRANTED
                || ContextCompat.checkSelfPermission(ctx, Manifest.permission.ACCESS_COARSE_LOCATION) == PackageManager.PERMISSION_GRANTED;
        if (!hasLoc) {
            vh.binding.tvCardBody.setText(R.string.dash_gps_perm);
            vh.itemView.setOnClickListener(v -> callbacks.onOpenPermissions());
            return;
        }
        LocationManager lm = (LocationManager) ctx.getSystemService(Context.LOCATION_SERVICE);
        boolean enabled = lm != null && lm.isLocationEnabled();
        if (enabled) {
            vh.binding.tvCardBody.setText(R.string.dash_gps_ready);
            vh.binding.tvCardBody.setTextColor(ContextCompat.getColor(ctx, R.color.status_ok_light));
        } else {
            vh.binding.tvCardBody.setText(R.string.dash_gps_off);
            vh.itemView.setOnClickListener(v -> callbacks.onOpenLocationSettings());
        }
    }

    private void bindBluetoothCard(InfoVH vh, Context ctx) {
        vh.binding.tvCardTitle.setText("Phone Bluetooth & Audio");
        if (!btSnapshot.permissionGranted) {
            vh.binding.tvCardBody.setText(R.string.dash_bt_perm);
            vh.itemView.setOnClickListener(v -> callbacks.onOpenPermissions());
            return;
        }
        if (!btSnapshot.supported || !btSnapshot.enabled) {
            vh.binding.tvCardBody.setText(R.string.dash_bt_off);
            return;
        }
        StringBuilder sb = new StringBuilder();
        if (btSnapshot.bikeUnit != null) {
            sb.append("Bike unit (").append(btSnapshot.bikeUnit.name).append("): ")
                    .append(btSnapshot.bikeUnit.connected ? "Connected" : "Disconnected");
        }
        if (btSnapshot.headset != null) {
            if (sb.length() > 0) sb.append("\n");
            sb.append("Headset (").append(btSnapshot.headset.name).append("): ")
                    .append(btSnapshot.headset.connected ? "Connected" : "Disconnected");
        }
        if (sb.length() == 0) {
            int connectedCount = 0;
            for (BluetoothStateManager.DeviceStatus d : btSnapshot.devices) {
                if (d.connected) connectedCount++;
            }
            if (connectedCount > 0) {
                sb.append(connectedCount).append(" Bluetooth device(s) connected · Tap to label Bike/Headset");
            } else {
                sb.append("Audio route: ").append(btSnapshot.activeAudioRoute).append(" · Tap to manage");
            }
        }
        vh.binding.tvCardBody.setText(sb.toString());
    }

    private void bindBatteryCard(InfoVH vh, Context ctx) {
        vh.binding.tvCardTitle.setText(R.string.dash_battery_title);
        Intent batteryStatus = ctx.registerReceiver(null, new IntentFilter(Intent.ACTION_BATTERY_CHANGED));
        int level = -1;
        boolean charging = false;
        if (batteryStatus != null) {
            int rawLevel = batteryStatus.getIntExtra(BatteryManager.EXTRA_LEVEL, -1);
            int scale = batteryStatus.getIntExtra(BatteryManager.EXTRA_SCALE, 100);
            if (rawLevel >= 0 && scale > 0) {
                level = Math.round((rawLevel * 100f) / scale);
            }
            int status = batteryStatus.getIntExtra(BatteryManager.EXTRA_STATUS, -1);
            charging = status == BatteryManager.BATTERY_STATUS_CHARGING
                    || status == BatteryManager.BATTERY_STATUS_FULL;
        }
        if (level < 0) {
            vh.binding.tvCardBody.setText("Unavailable");
            return;
        }
        vh.binding.tvCardBody.setText(ctx.getString(
                charging ? R.string.dash_battery_charging : R.string.dash_battery_discharging, level));
        if (level < 20 && !charging) {
            vh.binding.tvCardBody.setTextColor(ContextCompat.getColor(ctx, R.color.status_error_light));
        }
    }

    private void bindBikeThumb(MotorcycleVH vh) {
        if (!TextUtils.isEmpty(profile.photoPath)) {
            File file = new File(profile.photoPath);
            if (file.exists()) {
                Bitmap bmp = BitmapFactory.decodeFile(file.getAbsolutePath());
                if (bmp != null) {
                    vh.binding.ivBikeThumb.setImageBitmap(bmp);
                    return;
                }
            }
        }
        vh.binding.ivBikeThumb.setImageResource(R.drawable.ic_motorcycle);
    }

    private static String buildGreeting(Context ctx, String riderName) {
        int hour = Calendar.getInstance().get(Calendar.HOUR_OF_DAY);
        String base;
        if (hour < 12) {
            base = ctx.getString(R.string.dash_welcome_morning);
        } else if (hour < 17) {
            base = ctx.getString(R.string.dash_welcome_afternoon);
        } else {
            base = ctx.getString(R.string.dash_welcome_evening);
        }
        if (riderName != null && !riderName.trim().isEmpty()) {
            return ctx.getString(R.string.dash_welcome_named, base, riderName.trim());
        }
        return base;
    }

    @Override
    public int getItemCount() {
        return displayItems.size();
    }

    static final class EditVH extends RecyclerView.ViewHolder {
        final ItemDashEditRowBinding binding;
        EditVH(ItemDashEditRowBinding b) { super(b.getRoot()); binding = b; }
    }

    static final class WelcomeVH extends RecyclerView.ViewHolder {
        final ItemDashWelcomeBinding binding;
        WelcomeVH(ItemDashWelcomeBinding b) { super(b.getRoot()); binding = b; }
    }

    static final class MotorcycleVH extends RecyclerView.ViewHolder {
        final ItemDashMotorcycleBinding binding;
        MotorcycleVH(ItemDashMotorcycleBinding b) { super(b.getRoot()); binding = b; }
    }

    static final class MusicVH extends RecyclerView.ViewHolder {
        final ItemDashMusicBinding binding;
        MusicVH(ItemDashMusicBinding b) { super(b.getRoot()); binding = b; }
    }

    static final class QuickActionsVH extends RecyclerView.ViewHolder {
        final ItemDashQuickActionsBinding binding;
        QuickActionsVH(ItemDashQuickActionsBinding b) { super(b.getRoot()); binding = b; }
    }

    static final class InfoVH extends RecyclerView.ViewHolder {
        final ItemDashInfoBinding binding;
        InfoVH(ItemDashInfoBinding b) { super(b.getRoot()); binding = b; }
    }
}
