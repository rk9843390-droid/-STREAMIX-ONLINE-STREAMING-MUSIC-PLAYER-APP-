package com.streamix;

import android.content.BroadcastReceiver;
import android.content.Context;
import android.content.Intent;
import androidx.media3.exoplayer.ExoPlayer;

public class MusicActionReceiver extends BroadcastReceiver {

    @Override
    public void onReceive(Context context, Intent intent) {
        if (intent == null) return;

        ExoPlayer player = PlayerManager.getPlayer(context);
        String action = intent.getAction();

        if ("ACTION_PLAY_PAUSE".equals(action)) {
            if (player.isPlaying()) {
                player.pause();
            } else {
                player.play();
            }
        } else if ("ACTION_NEXT".equals(action)) {
            PlayerManager.playNext(context);
        } else if ("ACTION_PREV".equals(action)) {
            PlayerManager.playPrev(context);
        }
    }
}
