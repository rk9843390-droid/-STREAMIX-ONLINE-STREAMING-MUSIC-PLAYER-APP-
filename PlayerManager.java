package com.streamix;

import android.content.Context;
import android.content.Intent;
import android.media.AudioManager;
import android.media.audiofx.AudioEffect;
import android.media.audiofx.Equalizer;
import android.os.Build;
import android.os.Handler;
import android.os.Looper;
import android.widget.Toast;

import androidx.media3.common.MediaItem;
import androidx.media3.common.Player;
import androidx.media3.exoplayer.ExoPlayer;

import java.util.ArrayList;
import java.util.List;

public class PlayerManager {

    private static ExoPlayer player;
    private static List<SongModel> playlist = new ArrayList<>();
    private static int currentIndex = 0;

    private static AudioManager audioManager;
    private static boolean playOnFocusGain = false;

    private static final Handler sleepHandler =
            new Handler(Looper.getMainLooper());

    private static Runnable sleepRunnable;

    private static Equalizer equalizer;

    private static final AudioManager.OnAudioFocusChangeListener focusChangeListener =
            focusChange -> {

                if (player == null) return;

                switch (focusChange) {

                    case AudioManager.AUDIOFOCUS_LOSS:
                        if (player.isPlaying()) {
                            player.pause();
                            playOnFocusGain = false;
                        }
                        break;

                    case AudioManager.AUDIOFOCUS_LOSS_TRANSIENT:
                        if (player.isPlaying()) {
                            player.pause();
                            playOnFocusGain = true;
                        }
                        break;

                    case AudioManager.AUDIOFOCUS_LOSS_TRANSIENT_CAN_DUCK:
                        player.setVolume(0.3f);
                        break;

                    case AudioManager.AUDIOFOCUS_GAIN:
                        player.setVolume(1.0f);

                        if (playOnFocusGain) {
                            player.setPlayWhenReady(true);
                            player.play();
                            playOnFocusGain = false;
                        }
                        break;
                }
            };

    public static ExoPlayer getPlayer(Context context) {

        if (player == null) {

            player = new ExoPlayer.Builder(
                    context.getApplicationContext()
            ).build();

            player.addListener(new Player.Listener() {

                @Override
                public void onMediaItemTransition(
                        MediaItem mediaItem,
                        int reason
                ) {

                    int index = player.getCurrentMediaItemIndex();

                    if (index >= 0 && index < playlist.size()) {
                        currentIndex = index;

                        try {
                            if (MusicService.getInstance() != null) {
                                MusicService.getInstance().updateNotification();
                            }
                        } catch (Exception e) {
                            e.printStackTrace();
                        }
                    }
                }

                @Override
                public void onIsPlayingChanged(boolean isPlaying) {

                    try {
                        if (MusicService.getInstance() != null) {
                            MusicService.getInstance().updateNotification();
                        }
                    } catch (Exception e) {
                        e.printStackTrace();
                    }
                }
            });
        }

        return player;
    }

    public static void setPlaylist(
            List<SongModel> newPlaylist,
            int startIndex
    ) {

        if (newPlaylist == null) {
            playlist = new ArrayList<>();
            currentIndex = 0;
            return;
        }

        playlist = new ArrayList<>(newPlaylist);

        if (playlist.isEmpty()) {
            currentIndex = 0;
            return;
        }

        if (startIndex < 0) {
            startIndex = 0;
        }

        if (startIndex >= playlist.size()) {
            startIndex = playlist.size() - 1;
        }

        currentIndex = startIndex;
    }

    public static void play(
            Context context,
            String url,
            String title
    ) {

        if (url == null || url.trim().isEmpty()) {
            return;
        }

        if (audioManager == null) {

            audioManager = (AudioManager)
                    context.getApplicationContext()
                            .getSystemService(Context.AUDIO_SERVICE);
        }

        int result = audioManager.requestAudioFocus(
                focusChangeListener,
                AudioManager.STREAM_MUSIC,
                AudioManager.AUDIOFOCUS_GAIN
        );

        if (result != AudioManager.AUDIOFOCUS_REQUEST_GRANTED) {
            return;
        }

        ExoPlayer exoPlayer = getPlayer(context);

        /*
         * Find the selected song inside our playlist.
         */
        int selectedIndex = findSongIndex(url);

        if (selectedIndex >= 0) {
            currentIndex = selectedIndex;
        }

        /*
         * If playlist exists, give the COMPLETE playlist
         * to ExoPlayer.
         */
        if (playlist != null && !playlist.isEmpty()) {

            List<MediaItem> mediaItems = new ArrayList<>();

            for (SongModel song : playlist) {

                if (song != null &&
                        song.getDataUrl() != null &&
                        !song.getDataUrl().trim().isEmpty()) {

                    mediaItems.add(
                            MediaItem.fromUri(song.getDataUrl())
                    );
                }
            }

            if (!mediaItems.isEmpty()) {

                if (currentIndex >= mediaItems.size()) {
                    currentIndex = mediaItems.size() - 1;
                }

                exoPlayer.setMediaItems(
                        mediaItems,
                        currentIndex,
                        0
                );

                exoPlayer.prepare();
                exoPlayer.setPlayWhenReady(true);
                exoPlayer.play();

            } else {

                playSingleSong(exoPlayer, url);
            }

        } else {

            playSingleSong(exoPlayer, url);
        }

        initEqualizer(context);

        /*
         * Start foreground music service.
         */
        Intent serviceIntent = new Intent(
                context.getApplicationContext(),
                MusicService.class
        );

        SongModel currentSong = getCurrentSong();

        if (currentSong != null) {

            serviceIntent.putExtra(
                    "TITLE",
                    currentSong.getTitle()
            );

            serviceIntent.putExtra(
                    "ARTIST",
                    currentSong.getArtist()
            );

        } else {

            serviceIntent.putExtra(
                    "TITLE",
                    title
            );

            serviceIntent.putExtra(
                    "ARTIST",
                    "Streamix Music"
            );
        }

        if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.O) {

            context.startForegroundService(serviceIntent);

        } else {

            context.startService(serviceIntent);
        }

        /*
         * Update MainActivity UI.
         */
        if (context instanceof MainActivity) {

            try {

                if (currentSong != null) {

                    ((MainActivity) context).updatePlayerUI(
                            currentSong.getTitle(),
                            currentSong.getDataUrl(),
                            currentSong.getImageUrl()
                    );

                } else {

                    ((MainActivity) context).updatePlayerUI(
                            title,
                            url,
                            ""
                    );
                }

            } catch (Exception e) {
                e.printStackTrace();
            }
        }
    }

    private static void playSingleSong(
            ExoPlayer exoPlayer,
            String url
    ) {

        exoPlayer.setMediaItem(
                MediaItem.fromUri(url)
        );

        exoPlayer.prepare();
        exoPlayer.setPlayWhenReady(true);
        exoPlayer.play();
    }

    private static int findSongIndex(String url) {

        if (playlist == null || playlist.isEmpty()) {
            return -1;
        }

        for (int i = 0; i < playlist.size(); i++) {

            SongModel song = playlist.get(i);

            if (song != null &&
                    song.getDataUrl() != null &&
                    song.getDataUrl().equals(url)) {

                return i;
            }
        }

        return -1;
    }

    public static SongModel getCurrentSong() {

        if (playlist != null &&
                !playlist.isEmpty() &&
                currentIndex >= 0 &&
                currentIndex < playlist.size()) {

            return playlist.get(currentIndex);
        }

        return null;
    }

    public static void playNext(Context context) {

        ExoPlayer exoPlayer = getPlayer(context);

        if (exoPlayer.getMediaItemCount() > 1 &&
                exoPlayer.hasNextMediaItem()) {

            exoPlayer.seekToNextMediaItem();
            exoPlayer.play();

            return;
        }

        /*
         * Fallback if ExoPlayer playlist isn't available.
         */
        if (playlist != null &&
                !playlist.isEmpty()) {

            currentIndex =
                    (currentIndex + 1) % playlist.size();

            SongModel song =
                    playlist.get(currentIndex);

            if (song != null) {

                play(
                        context,
                        song.getDataUrl(),
                        song.getTitle()
                );
            }
        }
    }

    public static void playPrev(Context context) {

        ExoPlayer exoPlayer = getPlayer(context);

        /*
         * IMPORTANT:
         * seekToPreviousMediaItem() is used instead of
         * seekToPrevious().
         *
         * This prevents the current song from simply
         * restarting.
         */
        if (exoPlayer.getMediaItemCount() > 1 &&
                exoPlayer.hasPreviousMediaItem()) {

            exoPlayer.seekToPreviousMediaItem();
            exoPlayer.play();

            return;
        }

        /*
         * Fallback if ExoPlayer playlist isn't available.
         */
        if (playlist != null &&
                !playlist.isEmpty()) {

            currentIndex =
                    (currentIndex - 1 + playlist.size())
                            % playlist.size();

            SongModel song =
                    playlist.get(currentIndex);

            if (song != null) {

                play(
                        context,
                        song.getDataUrl(),
                        song.getTitle()
                );
            }
        }
    }

    // =========================
    // EQUALIZER
    // =========================

    public static void initEqualizer(Context context) {

        try {

            if (player != null) {

                int audioSessionId =
                        player.getAudioSessionId();

                if (audioSessionId !=
                        AudioEffect.ERROR_BAD_VALUE &&
                        audioSessionId != 0) {

                    if (equalizer != null) {
                        equalizer.release();
                    }

                    equalizer =
                            new Equalizer(
                                    0,
                                    audioSessionId
                            );

                    equalizer.setEnabled(true);
                }
            }

        } catch (Exception e) {

            e.printStackTrace();
            equalizer = null;
        }
    }

    public static short getNumberOfPresets() {

        if (equalizer != null) {

            try {
                return equalizer.getNumberOfPresets();

            } catch (Exception e) {
                e.printStackTrace();
            }
        }

        return 0;
    }

    public static String getPresetName(short preset) {

        if (equalizer != null) {

            try {
                return equalizer.getPresetName(preset);

            } catch (Exception e) {
                e.printStackTrace();
            }
        }

        return "";
    }

    public static void usePreset(short preset) {

        if (equalizer != null) {

            try {
                equalizer.usePreset(preset);

            } catch (Exception e) {
                e.printStackTrace();
            }
        }
    }

    public static void disableEqualizer() {

        if (equalizer != null) {

            try {
                equalizer.setEnabled(false);

            } catch (Exception e) {
                e.printStackTrace();
            }
        }
    }

    public static void enableEqualizer() {

        if (equalizer != null) {

            try {
                equalizer.setEnabled(true);

            } catch (Exception e) {
                e.printStackTrace();
            }
        }
    }

    // =========================
    // SLEEP TIMER
    // =========================

    public static void setSleepTimer(
            Context context,
            int minutes
    ) {

        cancelSleepTimer();

        if (minutes <= 0) {

            Toast.makeText(
                    context,
                    "Sleep timer cancelled",
                    Toast.LENGTH_SHORT
            ).show();

            return;
        }

        long millis =
                minutes * 60 * 1000L;

        sleepRunnable = () -> {

            if (player != null &&
                    player.isPlaying()) {

                player.pause();
            }

            Intent serviceIntent =
                    new Intent(
                            context.getApplicationContext(),
                            MusicService.class
                    );

            context.getApplicationContext()
                    .stopService(serviceIntent);

            Toast.makeText(
                    context,
                    "Sleep timer ended. Music paused.",
                    Toast.LENGTH_SHORT
            ).show();
        };

        sleepHandler.postDelayed(
                sleepRunnable,
                millis
        );

        Toast.makeText(
                context,
                "Sleep timer set for " +
                        minutes +
                        " minutes",
                Toast.LENGTH_SHORT
        ).show();
    }

    public static void cancelSleepTimer() {

        if (sleepRunnable != null) {

            sleepHandler.removeCallbacks(
                    sleepRunnable
            );

            sleepRunnable = null;
        }
    }
}