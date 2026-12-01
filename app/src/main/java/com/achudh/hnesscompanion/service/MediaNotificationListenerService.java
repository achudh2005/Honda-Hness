package com.achudh.hnesscompanion.service;

import android.service.notification.NotificationListenerService;
import android.service.notification.StatusBarNotification;

import com.achudh.hnesscompanion.media.MediaSessionControllerManager;

/**
 * Minimal NotificationListenerService required by Android to access MediaSessionManager.getActiveSessions().
 * Ignores all non-media notification content.
 */
public class MediaNotificationListenerService extends NotificationListenerService {

    @Override
    public void onListenerConnected() {
        super.onListenerConnected();
        MediaSessionControllerManager.getInstance(this).refreshSessions();
    }

    @Override
    public void onListenerDisconnected() {
        super.onListenerDisconnected();
        MediaSessionControllerManager.getInstance(this).refreshSessions();
    }

    @Override
    public void onNotificationPosted(StatusBarNotification sbn) {
        // Intentionally ignored: only media playback sessions are read via MediaSessionManager.
    }

    @Override
    public void onNotificationRemoved(StatusBarNotification sbn) {
        // Intentionally ignored.
    }
}
