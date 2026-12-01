package com.achudh.hnesscompanion.service;

import android.app.Notification;
import android.content.Context;
import android.content.SharedPreferences;
import android.service.notification.NotificationListenerService;
import android.service.notification.StatusBarNotification;

import androidx.lifecycle.LiveData;
import androidx.lifecycle.MutableLiveData;

import com.achudh.hnesscompanion.media.MediaSessionControllerManager;

/**
 * NotificationListenerService required by Android for MediaSessionManager.getActiveSessions().
 * Ignores all non-media notifications except system dialer incoming-call notifications when opted in.
 */
public class MediaNotificationListenerService extends NotificationListenerService {

    public static final String PREFS_CALL = "call_notif_prefs";
    public static final String KEY_SHOW_CALL_INFO = "show_call_info";

    public static final class CallInfo {
        public final boolean active;
        public final String callerText;

        public CallInfo(boolean active, String callerText) {
            this.active = active;
            this.callerText = callerText;
        }
    }

    private static final MutableLiveData<CallInfo> liveCallInfo =
            new MutableLiveData<>(new CallInfo(false, ""));

    public static LiveData<CallInfo> observeCallInfo() {
        return liveCallInfo;
    }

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
        if (sbn == null || sbn.getNotification() == null) return;
        SharedPreferences prefs = getSharedPreferences(PREFS_CALL, Context.MODE_PRIVATE);
        if (!prefs.getBoolean(KEY_SHOW_CALL_INFO, false)) return;

        if (Notification.CATEGORY_CALL.equals(sbn.getNotification().category)) {
            CharSequence title = sbn.getNotification().extras.getCharSequence(Notification.EXTRA_TITLE);
            String caller = (title != null && title.length() > 0) ? title.toString() : "Incoming call";
            liveCallInfo.postValue(new CallInfo(true, caller));
        }
    }

    @Override
    public void onNotificationRemoved(StatusBarNotification sbn) {
        if (sbn != null && sbn.getNotification() != null
                && Notification.CATEGORY_CALL.equals(sbn.getNotification().category)) {
            liveCallInfo.postValue(new CallInfo(false, ""));
        }
    }
}
