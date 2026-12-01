package com.achudh.hnesscompanion.media;

import android.content.BroadcastReceiver;
import android.content.Context;
import android.content.Intent;

/**
 * Handles Prev / Play-Pause / Next actions from the optional MediaStyle mirror notification.
 */
public class MediaActionReceiver extends BroadcastReceiver {

    public static final String ACTION_PREV = "com.achudh.hnesscompanion.media.PREV";
    public static final String ACTION_PLAY_PAUSE = "com.achudh.hnesscompanion.media.PLAY_PAUSE";
    public static final String ACTION_NEXT = "com.achudh.hnesscompanion.media.NEXT";

    @Override
    public void onReceive(Context context, Intent intent) {
        if (intent == null || intent.getAction() == null) return;
        MediaSessionControllerManager mgr = MediaSessionControllerManager.getInstance(context);
        switch (intent.getAction()) {
            case ACTION_PREV:
                mgr.skipToPrevious();
                break;
            case ACTION_PLAY_PAUSE:
                mgr.playPause();
                break;
            case ACTION_NEXT:
                mgr.skipToNext();
                break;
        }
    }
}
