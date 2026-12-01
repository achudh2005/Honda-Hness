package com.achudh.hnesscompanion.bluetooth;

import android.Manifest;
import android.annotation.SuppressLint;
import android.bluetooth.BluetoothA2dp;
import android.bluetooth.BluetoothAdapter;
import android.bluetooth.BluetoothDevice;
import android.bluetooth.BluetoothHeadset;
import android.bluetooth.BluetoothManager;
import android.bluetooth.BluetoothProfile;
import android.content.BroadcastReceiver;
import android.content.Context;
import android.content.Intent;
import android.content.IntentFilter;
import android.content.SharedPreferences;
import android.content.pm.PackageManager;
import android.media.AudioDeviceCallback;
import android.media.AudioDeviceInfo;
import android.media.AudioManager;
import android.os.Build;
import android.os.Handler;
import android.os.Looper;

import androidx.core.content.ContextCompat;
import androidx.lifecycle.LiveData;
import androidx.lifecycle.MutableLiveData;

import java.util.ArrayList;
import java.util.HashMap;
import java.util.HashSet;
import java.util.List;
import java.util.Map;
import java.util.Set;

/**
 * Single source of truth for phone Bluetooth state, dual-device roles (Bike unit + Headset),
 * and active audio output route. Uses only standard Android APIs and BLUETOOTH_CONNECT.
 */
public final class BluetoothStateManager {

    public static final String ROLE_BIKE = "BIKE";
    public static final String ROLE_HEADSET = "HEADSET";
    public static final String ROLE_OTHER = "OTHER";

    private static final String PREFS = "bt_roles_prefs";
    private static final String KEY_ROLE_PREFIX = "role_";
    private static final long DEBOUNCE_MS = 300L;

    public static final class DeviceStatus {
        public final String address;
        public final String name;
        public final String role;
        public final boolean connected;
        public final String profilesLabel;
        public final long lastChangedMillis;

        public DeviceStatus(String address, String name, String role,
                            boolean connected, String profilesLabel, long lastChangedMillis) {
            this.address = address;
            this.name = name;
            this.role = role;
            this.connected = connected;
            this.profilesLabel = profilesLabel;
            this.lastChangedMillis = lastChangedMillis;
        }
    }

    public static final class BluetoothSnapshot {
        public boolean supported = false;
        public boolean permissionGranted = false;
        public boolean enabled = false;
        public String activeAudioRoute = "Phone speaker";
        public final List<DeviceStatus> devices = new ArrayList<>();
        public DeviceStatus bikeUnit = null;
        public DeviceStatus headset = null;
    }

    private static volatile BluetoothStateManager instance;

    private final Context appContext;
    private final SharedPreferences prefs;
    private final BluetoothAdapter adapter;
    private final AudioManager audioManager;
    private final Handler mainHandler = new Handler(Looper.getMainLooper());
    private final MutableLiveData<BluetoothSnapshot> liveState = new MutableLiveData<>(new BluetoothSnapshot());

    private final Set<String> aclConnectedAddresses = new HashSet<>();
    private final Map<String, Long> lastChangedMap = new HashMap<>();

    private BluetoothProfile a2dpProxy;
    private BluetoothProfile headsetProxy;
    private boolean proxiesRequested = false;

    private final Runnable debouncedPublish = this::publishSnapshotNow;

    private final BroadcastReceiver btReceiver = new BroadcastReceiver() {
        @Override
        public void onReceive(Context context, Intent intent) {
            if (intent == null || intent.getAction() == null) return;
            String action = intent.getAction();
            BluetoothDevice dev = intent.getParcelableExtra(BluetoothDevice.EXTRA_DEVICE);
            if (dev != null) {
                String addr = dev.getAddress();
                if (BluetoothDevice.ACTION_ACL_CONNECTED.equals(action)) {
                    aclConnectedAddresses.add(addr);
                    lastChangedMap.put(addr, System.currentTimeMillis());
                } else if (BluetoothDevice.ACTION_ACL_DISCONNECTED.equals(action)) {
                    aclConnectedAddresses.remove(addr);
                    lastChangedMap.put(addr, System.currentTimeMillis());
                }
            }
            if (BluetoothAdapter.ACTION_STATE_CHANGED.equals(action)) {
                int state = intent.getIntExtra(BluetoothAdapter.EXTRA_STATE, BluetoothAdapter.ERROR);
                if (state == BluetoothAdapter.STATE_OFF || state == BluetoothAdapter.STATE_TURNING_OFF) {
                    aclConnectedAddresses.clear();
                }
            }
            scheduleRefresh();
        }
    };

    private final AudioDeviceCallback audioCallback = new AudioDeviceCallback() {
        @Override
        public void onAudioDevicesAdded(AudioDeviceInfo[] addedDevices) {
            scheduleRefresh();
        }

        @Override
        public void onAudioDevicesRemoved(AudioDeviceInfo[] removedDevices) {
            scheduleRefresh();
        }
    };

    private final BluetoothProfile.ServiceListener profileListener = new BluetoothProfile.ServiceListener() {
        @Override
        public void onServiceConnected(int profile, BluetoothProfile proxy) {
            if (profile == BluetoothProfile.A2DP) a2dpProxy = proxy;
            if (profile == BluetoothProfile.HEADSET) headsetProxy = proxy;
            scheduleRefresh();
        }

        @Override
        public void onServiceDisconnected(int profile) {
            if (profile == BluetoothProfile.A2DP) a2dpProxy = null;
            if (profile == BluetoothProfile.HEADSET) headsetProxy = null;
            scheduleRefresh();
        }
    };

    private BluetoothStateManager(Context context) {
        this.appContext = context.getApplicationContext();
        this.prefs = appContext.getSharedPreferences(PREFS, Context.MODE_PRIVATE);
        BluetoothManager bm = (BluetoothManager) appContext.getSystemService(Context.BLUETOOTH_SERVICE);
        this.adapter = bm != null ? bm.getAdapter() : null;
        this.audioManager = (AudioManager) appContext.getSystemService(Context.AUDIO_SERVICE);

        IntentFilter filter = new IntentFilter();
        filter.addAction(BluetoothAdapter.ACTION_STATE_CHANGED);
        filter.addAction(BluetoothDevice.ACTION_ACL_CONNECTED);
        filter.addAction(BluetoothDevice.ACTION_ACL_DISCONNECTED);
        filter.addAction(BluetoothDevice.ACTION_BOND_STATE_CHANGED);
        filter.addAction(BluetoothA2dp.ACTION_CONNECTION_STATE_CHANGED);
        filter.addAction(BluetoothHeadset.ACTION_CONNECTION_STATE_CHANGED);
        ContextCompat.registerReceiver(appContext, btReceiver, filter, ContextCompat.RECEIVER_EXPORTED);

        if (audioManager != null) {
            audioManager.registerAudioDeviceCallback(audioCallback, mainHandler);
        }
        refresh();
    }

    public static BluetoothStateManager getInstance(Context context) {
        if (instance == null) {
            synchronized (BluetoothStateManager.class) {
                if (instance == null) {
                    instance = new BluetoothStateManager(context);
                }
            }
        }
        return instance;
    }

    public LiveData<BluetoothSnapshot> observeState() {
        return liveState;
    }

    public boolean hasPermission() {
        return Build.VERSION.SDK_INT < Build.VERSION_CODES.S
                || ContextCompat.checkSelfPermission(appContext, Manifest.permission.BLUETOOTH_CONNECT)
                == PackageManager.PERMISSION_GRANTED;
    }

    public void setDeviceRole(String address, String role) {
        if (address == null || address.isEmpty()) return;
        prefs.edit().putString(KEY_ROLE_PREFIX + address, role).apply();
        scheduleRefresh();
    }

    public String getDeviceRole(String address) {
        if (address == null || address.isEmpty()) return ROLE_OTHER;
        return prefs.getString(KEY_ROLE_PREFIX + address, ROLE_OTHER);
    }

    public static String roleDisplayName(String role) {
        if (ROLE_BIKE.equals(role)) return "Bike unit";
        if (ROLE_HEADSET.equals(role)) return "Headset";
        return "Other";
    }

    public void refresh() {
        if (adapter != null && hasPermission() && !proxiesRequested) {
            proxiesRequested = true;
            try {
                adapter.getProfileProxy(appContext, profileListener, BluetoothProfile.A2DP);
                adapter.getProfileProxy(appContext, profileListener, BluetoothProfile.HEADSET);
            } catch (SecurityException ignored) {
            }
        }
        scheduleRefresh();
    }

    private void scheduleRefresh() {
        mainHandler.removeCallbacks(debouncedPublish);
        mainHandler.postDelayed(debouncedPublish, DEBOUNCE_MS);
    }

    @SuppressLint("MissingPermission")
    private void publishSnapshotNow() {
        BluetoothSnapshot snap = new BluetoothSnapshot();
        snap.supported = adapter != null;
        snap.permissionGranted = hasPermission();
        snap.activeAudioRoute = resolveAudioRouteLabel();

        if (!snap.supported || !snap.permissionGranted) {
            liveState.postValue(snap);
            return;
        }

        snap.enabled = adapter.isEnabled();
        if (!snap.enabled) {
            liveState.postValue(snap);
            return;
        }

        Set<String> a2dpAddrs = new HashSet<>();
        Set<String> hfpAddrs = new HashSet<>();
        try {
            if (a2dpProxy != null) {
                for (BluetoothDevice d : a2dpProxy.getConnectedDevices()) {
                    a2dpAddrs.add(d.getAddress());
                }
            }
            if (headsetProxy != null) {
                for (BluetoothDevice d : headsetProxy.getConnectedDevices()) {
                    hfpAddrs.add(d.getAddress());
                }
            }
        } catch (SecurityException ignored) {
        }

        try {
            Set<BluetoothDevice> bonded = adapter.getBondedDevices();
            if (bonded != null) {
                for (BluetoothDevice d : bonded) {
                    String addr = d.getAddress();
                    String name = (d.getName() != null && !d.getName().trim().isEmpty())
                            ? d.getName().trim() : "Bluetooth Device";
                    String role = getDeviceRole(addr);
                    boolean isA2dp = a2dpAddrs.contains(addr);
                    boolean isHfp = hfpAddrs.contains(addr);
                    boolean isAcl = aclConnectedAddresses.contains(addr);
                    boolean connected = isA2dp || isHfp || isAcl;

                    List<String> profs = new ArrayList<>();
                    if (isA2dp) profs.add("A2DP");
                    if (isHfp) profs.add("HFP");
                    if (isAcl && !isA2dp && !isHfp) profs.add("ACL / Data");
                    String profStr = profs.isEmpty() ? "Paired" : String.join(", ", profs);
                    long lastTs = lastChangedMap.containsKey(addr) ? lastChangedMap.get(addr) : 0L;

                    DeviceStatus ds = new DeviceStatus(addr, name, role, connected, profStr, lastTs);
                    snap.devices.add(ds);
                    if (ROLE_BIKE.equals(role) && (snap.bikeUnit == null || ds.connected)) {
                        snap.bikeUnit = ds;
                    } else if (ROLE_HEADSET.equals(role) && (snap.headset == null || ds.connected)) {
                        snap.headset = ds;
                    }
                }
            }
        } catch (SecurityException ignored) {
        }

        liveState.postValue(snap);
    }

    private String resolveAudioRouteLabel() {
        if (audioManager == null) return "Phone speaker";
        AudioDeviceInfo[] outputs = audioManager.getDevices(AudioManager.GET_DEVICES_OUTPUTS);
        for (AudioDeviceInfo dev : outputs) {
            int t = dev.getType();
            if (t == AudioDeviceInfo.TYPE_BLUETOOTH_A2DP
                    || t == AudioDeviceInfo.TYPE_BLE_HEADSET
                    || t == AudioDeviceInfo.TYPE_BLUETOOTH_SCO) {
                CharSequence name = dev.getProductName();
                return name != null && name.length() > 0 ? name.toString() : "Bluetooth headset";
            }
        }
        for (AudioDeviceInfo dev : outputs) {
            int t = dev.getType();
            if (t == AudioDeviceInfo.TYPE_WIRED_HEADSET
                    || t == AudioDeviceInfo.TYPE_WIRED_HEADPHONES
                    || t == AudioDeviceInfo.TYPE_USB_HEADSET) {
                return "Wired headphones";
            }
        }
        return "Phone speaker";
    }
}
