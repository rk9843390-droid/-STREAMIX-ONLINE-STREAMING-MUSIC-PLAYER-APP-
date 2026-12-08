package com.streamix;

import android.app.Notification;
import android.app.NotificationChannel;
import android.app.NotificationManager;
import android.app.PendingIntent;
import android.app.Service;
import android.content.Intent;
import android.content.pm.ServiceInfo;
import android.graphics.Bitmap;
import android.graphics.BitmapFactory;
import android.media.MediaMetadataRetriever;
import android.os.Build;
import android.os.IBinder;
import androidx.annotation.Nullable;
import androidx.core.app.NotificationCompat;
import androidx.media3.exoplayer.ExoPlayer;
import androidx.media3.session.MediaSession;

public class MusicService extends Service {

    private static final String CHANNEL_ID = "streamix_media_channel";
    private static final int NOTIFICATION_ID = 1;
    
    private static MusicService instance;
    private MediaSession mediaSession;

    public static MusicService getInstance() {
        return instance;
    }

    @Override
    public void onCreate() {
        super.onCreate();
        instance = this;
        createNotificationChannel();

        ExoPlayer player = PlayerManager.getPlayer(this);
        
        // 💡 Simple & Clean MediaSession Builder (No compilation errors)
        if (player != null) {
            mediaSession = new MediaSession.Builder(this, player).build();
        }
    }

    @Override
    public int onStartCommand(Intent intent, int flags, int startId) {
        String title = intent != null ? intent.getStringExtra("TITLE") : null;
        String artist = intent != null ? intent.getStringExtra("ARTIST") : null;
        
        SongModel currentSong = PlayerManager.getCurrentSong();
        if (title == null && currentSong != null) title = currentSong.getTitle();
        if (artist == null && currentSong != null) artist = currentSong.getArtist();

        if (title == null) title = "Streamix Music";
        if (artist == null) artist = "Now Playing";

        Notification notification = createNotification(title, artist);

        if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.Q) {
            startForeground(NOTIFICATION_ID, notification, ServiceInfo.FOREGROUND_SERVICE_TYPE_MEDIA_PLAYBACK);
        } else {
            startForeground(NOTIFICATION_ID, notification);
        }
        
        return START_NOT_STICKY;
    }

    public void updateNotification() {
        SongModel currentSong = PlayerManager.getCurrentSong();
        String title = currentSong != null ? currentSong.getTitle() : "Streamix Music";
        String artist = currentSong != null ? currentSong.getArtist() : "Now Playing";
        
        Notification notification = createNotification(title, artist);
        NotificationManager manager = getSystemService(NotificationManager.class);
        if (manager != null) {
            manager.notify(NOTIFICATION_ID, notification);
        }
    }

    private Notification createNotification(String title, String artist) {
        Intent intent = new Intent(this, MainActivity.class);
        PendingIntent pendingIntent = PendingIntent.getActivity(
                this, 0, intent, PendingIntent.FLAG_UPDATE_CURRENT | PendingIntent.FLAG_IMMUTABLE
        );

        Intent prevIntent = new Intent(this, NotificationActionReceiver.class).setAction("PREV");
        PendingIntent prevPendingIntent = PendingIntent.getBroadcast(this, 0, prevIntent, PendingIntent.FLAG_IMMUTABLE);

        Intent playPauseIntent = new Intent(this, NotificationActionReceiver.class).setAction("PLAY_PAUSE");
        PendingIntent playPausePendingIntent = PendingIntent.getBroadcast(this, 0, playPauseIntent, PendingIntent.FLAG_IMMUTABLE);

        Intent nextIntent = new Intent(this, NotificationActionReceiver.class).setAction("NEXT");
        PendingIntent nextPendingIntent = PendingIntent.getBroadcast(this, 0, nextIntent, PendingIntent.FLAG_IMMUTABLE);

        ExoPlayer player = PlayerManager.getPlayer(this);
        boolean isPlaying = player != null && player.isPlaying();
        
        int playPauseIcon = isPlaying ? android.R.drawable.ic_media_pause : android.R.drawable.ic_media_play;
        String playPauseTitle = isPlaying ? "Pause" : "Play";

        // Load Song Thumbnail
        Bitmap albumArtBitmap = null;
        SongModel currentSong = PlayerManager.getCurrentSong();
        if (currentSong != null) {
            String path = currentSong.getDataUrl();
            if (path != null && !path.startsWith("http")) {
                try {
                    MediaMetadataRetriever retriever = new MediaMetadataRetriever();
                    retriever.setDataSource(path);
                    byte[] art = retriever.getEmbeddedPicture();
                    if (art != null) {
                        albumArtBitmap = BitmapFactory.decodeByteArray(art, 0, art.length);
                    }
                    retriever.release();
                } catch (Exception e) {
                    e.printStackTrace();
                }
            }
        }
        
        if (albumArtBitmap == null) {
            albumArtBitmap = BitmapFactory.decodeResource(getResources(), R.mipmap.ic_launcher);
        }

                NotificationCompat.Builder builder = new NotificationCompat.Builder(this, CHANNEL_ID)
                .setSmallIcon(R.drawable.ic_notification) // 💡 Yahan ic_notification set karein
                .setContentTitle(title)
                .setContentText(artist)
                .setLargeIcon(albumArtBitmap)
                .setContentIntent(pendingIntent)
                .setOnlyAlertOnce(true)
                .setOngoing(isPlaying)
                .addAction(android.R.drawable.ic_media_previous, "Previous", prevPendingIntent)
                .addAction(playPauseIcon, playPauseTitle, playPausePendingIntent)
                .addAction(android.R.drawable.ic_media_next, "Next", nextPendingIntent)
                .setStyle(new androidx.media.app.NotificationCompat.MediaStyle()
                        .setMediaSession(mediaSession != null ? mediaSession.getSessionCompatToken() : null)
                        .setShowActionsInCompactView(0, 1, 2))
                .setPriority(NotificationCompat.PRIORITY_HIGH);

        return builder.build();
    }

    private void createNotificationChannel() {
        if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.O) {
            NotificationChannel serviceChannel = new NotificationChannel(
                    CHANNEL_ID,
                    "Streamix Media Playback",
                    NotificationManager.IMPORTANCE_LOW
            );
            serviceChannel.setDescription("Streamix music playback controls");
            NotificationManager manager = getSystemService(NotificationManager.class);
            if (manager != null) {
                manager.createNotificationChannel(serviceChannel);
            }
        }
    }

    @Override
    public void onTaskRemoved(Intent rootIntent) {
        super.onTaskRemoved(rootIntent);
        try {
            if (PlayerManager.getPlayer(this) != null) {
                PlayerManager.getPlayer(this).pause();
            }
        } catch (Exception e) {
            e.printStackTrace();
        }
        stopForeground(true);
        stopSelf();
    }

    @Override
    public void onDestroy() {
        super.onDestroy();
        instance = null;
        if (mediaSession != null) {
            mediaSession.release();
            mediaSession = null;
        }
        stopForeground(true);
    }

    @Nullable
    @Override
    public IBinder onBind(Intent intent) {
        return null;
    }
}
