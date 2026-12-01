package com.achudh.hnesscompanion.service;

import android.annotation.SuppressLint;
import android.app.Notification;
import android.app.PendingIntent;
import android.app.Service;
import android.content.Context;
import android.content.Intent;
import android.content.pm.ServiceInfo;
import android.location.Location;
import android.os.Build;
import android.os.Handler;
import android.os.IBinder;
import android.os.Looper;
import android.os.SystemClock;

import androidx.annotation.NonNull;
import androidx.annotation.Nullable;
import androidx.core.app.NotificationCompat;
import androidx.core.app.NotificationManagerCompat;
import androidx.lifecycle.LiveData;
import androidx.lifecycle.MutableLiveData;

import com.achudh.hnesscompanion.HnessApplication;
import com.achudh.hnesscompanion.R;
import com.achudh.hnesscompanion.data.dao.RideDao;
import com.achudh.hnesscompanion.data.db.AppDatabase;
import com.achudh.hnesscompanion.data.entity.RideHistory;
import com.achudh.hnesscompanion.data.entity.RideLocation;
import com.achudh.hnesscompanion.ui.main.MainActivity;
import com.achudh.hnesscompanion.util.AppExecutors;
import com.achudh.hnesscompanion.util.UnitConverter;
import com.google.android.gms.location.FusedLocationProviderClient;
import com.google.android.gms.location.LocationCallback;
import com.google.android.gms.location.LocationRequest;
import com.google.android.gms.location.LocationResult;
import com.google.android.gms.location.LocationServices;
import com.google.android.gms.location.Priority;

import java.text.DateFormat;
import java.util.ArrayList;
import java.util.Date;
import java.util.List;

/**
 * Foreground location service owning the live ride state machine:
 * IDLE -> RECORDING -> PAUSED -> STOPPED.
 */
public class RideTrackingService extends Service {

    public enum State {
        IDLE, RECORDING, PAUSED, STOPPED
    }

    public static final class LiveRideState {
        public State state = State.IDLE;
        public long rideId = -1L;
        public long distanceMetres = 0L;
        public long durationMillis = 0L;
        public float currentSpeedMps = 0f;
        public float avgSpeedMps = 0f;
        public float maxSpeedMps = 0f;
        public float lastAccuracyMetres = -1f;
        public int pauseCount = 0;
        public final List<RideLocation> recentPoints = new ArrayList<>();
    }

    public static final String ACTION_START = "com.achudh.hnesscompanion.ride.START";
    public static final String ACTION_PAUSE = "com.achudh.hnesscompanion.ride.PAUSE";
    public static final String ACTION_RESUME = "com.achudh.hnesscompanion.ride.RESUME";
    public static final String ACTION_STOP = "com.achudh.hnesscompanion.ride.STOP";

    private static final int NOTIFICATION_ID = 4001;
    private static final int BATCH_FLUSH_COUNT = 10;

    private static final MutableLiveData<LiveRideState> liveState = new MutableLiveData<>(new LiveRideState());

    public static LiveData<LiveRideState> observeLiveState() {
        return liveState;
    }

    private FusedLocationProviderClient fusedClient;
    private RideDao rideDao;
    private AppExecutors executors;
    private final Handler timerHandler = new Handler(Looper.getMainLooper());

    private State currentState = State.IDLE;
    private long activeRideId = -1L;
    private long startTimeMillis = 0L;
    private long activeSegmentStartElapsed = 0L;
    private long accumulatedDurationMs = 0L;
    private long totalDistanceMetres = 0L;
    private float maxSpeedMps = 0f;
    private float lastAccuracy = -1f;
    private float lastSpeedMps = 0f;
    private int pauseCount = 0;
    private int segmentIndex = 0;

    private boolean hasPrevInSegment = false;
    private double prevLat = 0.0;
    private double prevLng = 0.0;
    private long prevTsMs = 0L;

    private final List<RideLocation> pendingBatch = new ArrayList<>();
    private final List<RideLocation> sessionPoints = new ArrayList<>();

    private final Runnable timerTick = new Runnable() {
        @Override
        public void run() {
            if (currentState == State.RECORDING) {
                publishState();
                updateNotification();
                timerHandler.postDelayed(this, 1000L);
            }
        }
    };

    private final LocationCallback locationCallback = new LocationCallback() {
        @Override
        public void onLocationResult(@NonNull LocationResult result) {
            if (currentState != State.RECORDING) return;
            for (Location loc : result.getLocations()) {
                handleLocation(loc);
            }
        }
    };

    @Override
    public void onCreate() {
        super.onCreate();
        fusedClient = LocationServices.getFusedLocationProviderClient(this);
        rideDao = AppDatabase.getInstance(this).rideDao();
        executors = AppExecutors.getInstance();
    }

    @Override
    public int onStartCommand(Intent intent, int flags, int startId) {
        if (intent == null || intent.getAction() == null) {
            return START_NOT_STICKY;
        }
        switch (intent.getAction()) {
            case ACTION_START:
                startRide();
                break;
            case ACTION_PAUSE:
                pauseRide();
                break;
            case ACTION_RESUME:
                resumeRide();
                break;
            case ACTION_STOP:
                stopRide();
                break;
        }
        return START_STICKY;
    }

    @Nullable
    @Override
    public IBinder onBind(Intent intent) {
        return null;
    }

    private void startRide() {
        if (currentState == State.RECORDING || currentState == State.PAUSED) return;

        currentState = State.RECORDING;
        startTimeMillis = System.currentTimeMillis();
        activeSegmentStartElapsed = SystemClock.elapsedRealtime();
        accumulatedDurationMs = 0L;
        totalDistanceMetres = 0L;
        maxSpeedMps = 0f;
        lastAccuracy = -1f;
        lastSpeedMps = 0f;
        pauseCount = 0;
        segmentIndex = 0;
        hasPrevInSegment = false;
        pendingBatch.clear();
        sessionPoints.clear();

        startForegroundCompat(buildNotification());

        executors.diskIO().execute(() -> {
            RideHistory ride = new RideHistory();
            ride.name = "Ride · " + DateFormat.getDateTimeInstance(DateFormat.SHORT, DateFormat.SHORT)
                    .format(new Date(startTimeMillis));
            ride.startTimeMillis = startTimeMillis;
            ride.status = RideHistory.STATUS_IN_PROGRESS;
            activeRideId = rideDao.insertRide(ride);
            publishState();
        });

        requestLocationUpdates();
        timerHandler.postDelayed(timerTick, 1000L);
    }

    private void pauseRide() {
        if (currentState != State.RECORDING) return;
        currentState = State.PAUSED;
        accumulatedDurationMs += (SystemClock.elapsedRealtime() - activeSegmentStartElapsed);
        pauseCount++;
        fusedClient.removeLocationUpdates(locationCallback);
        timerHandler.removeCallbacks(timerTick);
        flushBatchToDb(false);
        publishState();
        updateNotification();
    }

    private void resumeRide() {
        if (currentState != State.PAUSED) return;
        currentState = State.RECORDING;
        segmentIndex++;
        hasPrevInSegment = false;
        activeSegmentStartElapsed = SystemClock.elapsedRealtime();
        requestLocationUpdates();
        timerHandler.postDelayed(timerTick, 1000L);
        publishState();
        updateNotification();
    }

    private void stopRide() {
        if (currentState == State.IDLE) {
            stopSelf();
            return;
        }
        if (currentState == State.RECORDING) {
            accumulatedDurationMs += (SystemClock.elapsedRealtime() - activeSegmentStartElapsed);
        }
        currentState = State.STOPPED;
        fusedClient.removeLocationUpdates(locationCallback);
        timerHandler.removeCallbacks(timerTick);

        final long finalRideId = activeRideId;
        final long finalDuration = Math.max(1000L, accumulatedDurationMs);
        final long finalDist = totalDistanceMetres;
        final float finalAvgSpeed = (float) (finalDist / (finalDuration / 1000.0));
        final float finalMaxSpeed = maxSpeedMps;
        final int finalPauses = pauseCount;

        flushBatchToDb(true);
        executors.diskIO().execute(() -> {
            if (finalRideId > 0) {
                RideHistory ride = rideDao.getRideSync(finalRideId);
                if (ride != null) {
                    ride.endTimeMillis = System.currentTimeMillis();
                    ride.durationMillis = finalDuration;
                    ride.distanceMetres = finalDist;
                    ride.avgSpeedMps = finalAvgSpeed;
                    ride.maxSpeedMps = finalMaxSpeed;
                    ride.pauseCount = finalPauses;
                    ride.status = RideHistory.STATUS_COMPLETED;
                    rideDao.updateRide(ride);
                }
            }
            currentState = State.IDLE;
            activeRideId = -1L;
            liveState.postValue(new LiveRideState());
        });

        stopForeground(STOP_FOREGROUND_REMOVE);
        stopSelf();
    }

    @SuppressLint("MissingPermission")
    private void requestLocationUpdates() {
        try {
            LocationRequest req = new LocationRequest.Builder(Priority.PRIORITY_HIGH_ACCURACY, 2500L)
                    .setMinUpdateIntervalMillis(1000L)
                    .setMinUpdateDistanceMeters(3.0f)
                    .build();
            fusedClient.requestLocationUpdates(req, locationCallback, Looper.getMainLooper());
        } catch (SecurityException ignored) {
        }
    }

    private void handleLocation(Location loc) {
        lastAccuracy = loc.hasAccuracy() ? loc.getAccuracy() : 99f;
        long ts = loc.getTime() > 0 ? loc.getTime() : System.currentTimeMillis();

        RidePointFilter.FilterResult res = RidePointFilter.evaluate(
                loc.getLatitude(),
                loc.getLongitude(),
                lastAccuracy,
                loc.getSpeed(),
                loc.hasSpeed(),
                ts,
                hasPrevInSegment,
                prevLat,
                prevLng,
                prevTsMs
        );

        if (!res.accepted) {
            publishState();
            return;
        }

        totalDistanceMetres += res.addedDistanceMetres;
        lastSpeedMps = res.sanitizedSpeedMps;
        if (lastSpeedMps > maxSpeedMps) {
            maxSpeedMps = lastSpeedMps;
        }

        hasPrevInSegment = true;
        prevLat = loc.getLatitude();
        prevLng = loc.getLongitude();
        prevTsMs = ts;

        RideLocation entity = new RideLocation();
        entity.rideId = activeRideId;
        entity.latitude = loc.getLatitude();
        entity.longitude = loc.getLongitude();
        entity.hasAltitude = loc.hasAltitude();
        entity.altitude = loc.hasAltitude() ? loc.getAltitude() : 0.0;
        entity.speedMps = lastSpeedMps;
        entity.accuracyMetres = lastAccuracy;
        entity.timestampMillis = ts;
        entity.segmentIndex = segmentIndex;

        sessionPoints.add(entity);
        if (activeRideId > 0) {
            pendingBatch.add(entity);
            if (pendingBatch.size() >= BATCH_FLUSH_COUNT) {
                flushBatchToDb(false);
            }
        }
        publishState();
    }

    private void flushBatchToDb(boolean alsoUpdateRideTotals) {
        if (activeRideId <= 0) return;
        final List<RideLocation> toWrite = new ArrayList<>(pendingBatch);
        pendingBatch.clear();
        final long rideIdSnapshot = activeRideId;
        final long distSnapshot = totalDistanceMetres;
        final long durSnapshot = getCurrentDurationMs();
        final float maxSnapshot = maxSpeedMps;

        executors.diskIO().execute(() -> {
            if (!toWrite.isEmpty()) {
                for (RideLocation rl : toWrite) {
                    rl.rideId = rideIdSnapshot;
                }
                rideDao.insertLocations(toWrite);
            }
            if (alsoUpdateRideTotals || !toWrite.isEmpty()) {
                RideHistory ride = rideDao.getRideSync(rideIdSnapshot);
                if (ride != null && RideHistory.STATUS_IN_PROGRESS.equals(ride.status)) {
                    ride.distanceMetres = distSnapshot;
                    ride.durationMillis = durSnapshot;
                    ride.maxSpeedMps = maxSnapshot;
                    rideDao.updateRide(ride);
                }
            }
        });
    }

    private long getCurrentDurationMs() {
        if (currentState == State.RECORDING) {
            return accumulatedDurationMs + (SystemClock.elapsedRealtime() - activeSegmentStartElapsed);
        }
        return accumulatedDurationMs;
    }

    private void publishState() {
        LiveRideState s = new LiveRideState();
        s.state = currentState;
        s.rideId = activeRideId;
        s.distanceMetres = totalDistanceMetres;
        s.durationMillis = getCurrentDurationMs();
        s.currentSpeedMps = lastSpeedMps;
        s.avgSpeedMps = s.durationMillis > 0 ? (float) (s.distanceMetres / (s.durationMillis / 1000.0)) : 0f;
        s.maxSpeedMps = maxSpeedMps;
        s.lastAccuracyMetres = lastAccuracy;
        s.pauseCount = pauseCount;
        s.recentPoints.addAll(sessionPoints);
        liveState.postValue(s);
    }

    private void startForegroundCompat(Notification notification) {
        if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.Q) {
            startForeground(NOTIFICATION_ID, notification, ServiceInfo.FOREGROUND_SERVICE_TYPE_LOCATION);
        } else {
            startForeground(NOTIFICATION_ID, notification);
        }
    }

    private Notification buildNotification() {
        Intent openIntent = new Intent(this, MainActivity.class);
        PendingIntent contentPi = PendingIntent.getActivity(this, 0, openIntent, PendingIntent.FLAG_IMMUTABLE);

        boolean paused = currentState == State.PAUSED;
        Intent toggleIntent = new Intent(this, RideTrackingService.class);
        toggleIntent.setAction(paused ? ACTION_RESUME : ACTION_PAUSE);
        PendingIntent togglePi = PendingIntent.getService(
                this, 1, toggleIntent, PendingIntent.FLAG_UPDATE_CURRENT | PendingIntent.FLAG_IMMUTABLE);

        Intent stopIntent = new Intent(this, RideTrackingService.class);
        stopIntent.setAction(ACTION_STOP);
        PendingIntent stopPi = PendingIntent.getService(
                this, 2, stopIntent, PendingIntent.FLAG_UPDATE_CURRENT | PendingIntent.FLAG_IMMUTABLE);

        String stats = UnitConverter.formatDistance(totalDistanceMetres, UnitConverter.DIST_KM)
                + " · " + UnitConverter.formatDuration(getCurrentDurationMs());

        return new NotificationCompat.Builder(this, HnessApplication.CHANNEL_RIDES)
                .setSmallIcon(R.drawable.ic_motorcycle)
                .setContentTitle(paused ? "Ride Paused (GPS)" : "Recording Ride (GPS)")
                .setContentText(stats)
                .setContentIntent(contentPi)
                .setOngoing(true)
                .setSilent(true)
                .addAction(0, paused ? "Resume" : "Pause", togglePi)
                .addAction(0, "Stop", stopPi)
                .build();
    }

    private void updateNotification() {
        NotificationManagerCompat.from(this).notify(NOTIFICATION_ID, buildNotification());
    }

    public static void sendCommand(Context context, String action) {
        Intent intent = new Intent(context, RideTrackingService.class);
        intent.setAction(action);
        if (ACTION_START.equals(action) && Build.VERSION.SDK_INT >= Build.VERSION_CODES.O) {
            context.startForegroundService(intent);
        } else {
            context.startService(intent);
        }
    }
}
