package com.streamix;

import android.content.BroadcastReceiver;
import android.content.Context;
import android.content.Intent;

import androidx.media3.exoplayer.ExoPlayer;

public class NotificationActionReceiver extends BroadcastReceiver {

    @Override
    public void onReceive(Context context, Intent intent) {

        if (intent == null) return;

        String action = intent.getAction();

        if (action == null) return;

        ExoPlayer player =
                PlayerManager.getPlayer(context);

        switch (action) {

            case "PLAY_PAUSE":

                if (player.isPlaying()) {
                    player.pause();
                } else {
                    player.play();
                }

                break;

            case "NEXT":

                PlayerManager.playNext(context);

                break;

            case "PREV":

                PlayerManager.playPrev(context);

                break;
        }

        try {

            if (MusicService.getInstance() != null) {
                MusicService.getInstance().updateNotification();
            }

        } catch (Exception e) {
            e.printStackTrace();
        }
    }
}