package com.streamix;

import android.graphics.Bitmap;
import android.graphics.BitmapFactory;
import android.os.Bundle;
import android.os.Handler;
import android.os.Looper;
import android.view.WindowManager;
import android.widget.ImageView;
import android.widget.SeekBar;
import android.widget.TextView;
import android.widget.Toast;
import androidx.appcompat.app.AlertDialog;
import androidx.appcompat.app.AppCompatActivity;
import androidx.media3.common.PlaybackParameters;
import androidx.media3.exoplayer.ExoPlayer;
import com.bumptech.glide.Glide;

public class NowPlayingActivity extends AppCompatActivity {

    private ImageView btnClose, btnPlayPauseFull, btnNext, btnPrev, btnShuffle, btnRepeat, ivAlbumArt, btnSleepTimer;
    private TextView tvSongTitle, tvArtistName, tvCurrentTime, tvTotalDuration, tvPlaybackSpeed, tvAudioEqualizer;
    private SeekBar playerSeekbar;
    private Handler handler = new Handler(Looper.getMainLooper());
    private Runnable updateSeekBarRunnable;
    private Runnable stateSyncRunnable;
    private float currentSpeed = 1.0f;
    private boolean isShuffleOn = false;
    private boolean isRepeatOn = false;

    @Override
    protected void onCreate(Bundle savedInstanceState) {
        super.onCreate(savedInstanceState);
        setContentView(R.layout.activity_now_playing);

        if (getSupportActionBar() != null) {
            getSupportActionBar().hide();
        }

        // Initialize Views
        btnClose = findViewById(R.id.btn_close);
        btnPlayPauseFull = findViewById(R.id.btn_play_pause_full);
        btnNext = findViewById(R.id.btn_next);
        btnPrev = findViewById(R.id.btn_prev);
        btnShuffle = findViewById(R.id.btn_shuffle);
        btnRepeat = findViewById(R.id.btn_repeat);
        ivAlbumArt = findViewById(R.id.iv_album_art);
        
        // Sleep Timer View
        btnSleepTimer = findViewById(R.id.btn_sleep_timer); 
        
        // Equalizer View
        tvAudioEqualizer = findViewById(R.id.tv_audio_equalizer);
        
        tvSongTitle = findViewById(R.id.tv_song_title);
        tvArtistName = findViewById(R.id.tv_artist_name);
        tvCurrentTime = findViewById(R.id.tv_current_time);
        tvTotalDuration = findViewById(R.id.tv_total_duration);
        playerSeekbar = findViewById(R.id.player_seekbar);
        tvPlaybackSpeed = findViewById(R.id.tv_playback_speed);

        loadCurrentSongDetails();

        // Auto-play trigger: Activity khulte hi song automatically play ho jayega
        ExoPlayer player = PlayerManager.getPlayer(this);
        if (player != null && !player.isPlaying()) {
            player.play();
        }

        btnClose.setOnClickListener(v -> finish());

        // Sleep Timer Dialog Trigger
        if (btnSleepTimer != null) {
            btnSleepTimer.setOnClickListener(v -> showSleepTimerDialog());
        }

        // Equalizer Dialog Trigger
        if (tvAudioEqualizer != null) {
            tvAudioEqualizer.setOnClickListener(v -> showEqualizerDialog());
        }

        // Play / Pause without unnecessary service triggers (Crash-free)
        btnPlayPauseFull.setOnClickListener(v -> {
            ExoPlayer p = PlayerManager.getPlayer(this);
            if (p.isPlaying()) {
                p.pause();
            } else {
                p.play();
            }
			// 💡 Play/Pause dabate hi notification icon turant update ho jayega
            if (MusicService.getInstance() != null) {
                MusicService.getInstance().updateNotification();
            }
        });

        // Next Button
        btnNext.setOnClickListener(v -> {
            PlayerManager.playNext(this);
            loadCurrentSongDetails();
        });

        // Previous Button
        btnPrev.setOnClickListener(v -> {
            PlayerManager.playPrev(this);
            loadCurrentSongDetails();
        });

        // Shuffle Toggle
        btnShuffle.setOnClickListener(v -> {
            isShuffleOn = !isShuffleOn;
            Toast.makeText(this, "Shuffle: " + (isShuffleOn ? "On" : "Off"), Toast.LENGTH_SHORT).show();
            btnShuffle.setColorFilter(isShuffleOn ? 0xFFFF9800 : 0xFFFFFFFF);
        });

        // Repeat Toggle
        btnRepeat.setOnClickListener(v -> {
            isRepeatOn = !isRepeatOn;
            Toast.makeText(this, "Repeat: " + (isRepeatOn ? "On" : "Off"), Toast.LENGTH_SHORT).show();
            btnRepeat.setColorFilter(isRepeatOn ? 0xFFFF9800 : 0xFFFFFFFF);
        });

        // Playback Speed Toggle
        tvPlaybackSpeed.setOnClickListener(v -> {
            ExoPlayer p = PlayerManager.getPlayer(this);
            if (currentSpeed == 1.0f) currentSpeed = 1.5f;
            else if (currentSpeed == 1.5f) currentSpeed = 2.0f;
            else if (currentSpeed == 2.0f) currentSpeed = 0.5f;
            else currentSpeed = 1.0f;

            p.setPlaybackParameters(new PlaybackParameters(currentSpeed));
            tvPlaybackSpeed.setText(currentSpeed + "x");
            Toast.makeText(this, "Speed: " + currentSpeed + "x", Toast.LENGTH_SHORT).show();
        });

        setupPlayerProgress();
        setupAutoPlayNext();
        setupPlayerStateListener();
    }

    // Sleep Timer Dialog implementation with Background Dim Effect
        private void showSleepTimerDialog() {
        String[] options = {"10 Minutes", "15 Minutes", "30 Minutes", "45 Minutes", "1 Hour", "Cancel Timer"};
        int[] minutesValues = {10, 15, 30, 45, 60, 0};

        AlertDialog.Builder builder = new AlertDialog.Builder(this);
        builder.setTitle("Set Sleep Timer");
        builder.setItems(options, (dialog, which) -> {
            int selectedMinutes = minutesValues[which];
            PlayerManager.setSleepTimer(this, selectedMinutes);
        });
        
        AlertDialog dialog = builder.create();
       if (dialog.getWindow() != null) {
       // Background drawable jo upar semi-transparent banaya hai wo set karein
       dialog.getWindow().setBackgroundDrawableResource(R.drawable.bg_dialog_rounded);
    
      // Window ko blur / dim effect dene ke liye
      dialog.getWindow().setDimAmount(0.6f); 
      dialog.getWindow().addFlags(android.view.WindowManager.LayoutParams.FLAG_DIM_BEHIND);
    }   
     dialog.show();
    }

    private void showEqualizerDialog() {
        PlayerManager.initEqualizer(this);
        
        String[] options;
        short numPresets = PlayerManager.getNumberOfPresets();
        
        if (numPresets > 0) {
            options = new String[numPresets + 1];
            options[0] = "Normal State";
            for (short i = 0; i < numPresets; i++) {
                options[i + 1] = PlayerManager.getPresetName(i) + " Preset";
            }
        } else {
            options = new String[]{"Normal State", "Bass Boost Active", "Classical Preset", "Pop Preset", "Rock Preset"};
        }

        AlertDialog.Builder builder = new AlertDialog.Builder(this);
        builder.setTitle("Audio FX Equalizer");
        builder.setItems(options, (dialog, which) -> {
            if (which == 0) {
                PlayerManager.disableEqualizer();
                Toast.makeText(this, "Equalizer: Normal State", Toast.LENGTH_SHORT).show();
            } else {
                PlayerManager.enableEqualizer();
                short presetIndex = (short) (which - 1);
                if (presetIndex < numPresets) {
                    PlayerManager.usePreset(presetIndex);
                    Toast.makeText(this, "Preset: " + options[which], Toast.LENGTH_SHORT).show();
                } else {
                    Toast.makeText(this, "Applied: " + options[which], Toast.LENGTH_SHORT).show();
                }
            }
        });
        
        AlertDialog dialog = builder.create();
      if (dialog.getWindow() != null) {
    // Background drawable jo upar semi-transparent banaya hai wo set karein
    dialog.getWindow().setBackgroundDrawableResource(R.drawable.bg_dialog_rounded);
    
    // Window ko blur / dim effect dene ke liye
    dialog.getWindow().setDimAmount(0.6f); 
    dialog.getWindow().addFlags(android.view.WindowManager.LayoutParams.FLAG_DIM_BEHIND);
}
dialog.show();
    }

    @Override
    protected void onResume() {
        super.onResume();
        updatePlayPauseButtonIcon();
    }

    private void updatePlayPauseButtonIcon() {
        ExoPlayer player = PlayerManager.getPlayer(this);
        if (player != null && player.isPlaying()) {
            btnPlayPauseFull.setImageResource(android.R.drawable.ic_media_pause);
        } else {
            btnPlayPauseFull.setImageResource(android.R.drawable.ic_media_play);
        }
    }

    private void setupPlayerStateListener() {
        stateSyncRunnable = new Runnable() {
            @Override
            public void run() {
                ExoPlayer player = PlayerManager.getPlayer(NowPlayingActivity.this);
                if (player != null && btnPlayPauseFull != null) {
                    if (player.isPlaying()) {
                        btnPlayPauseFull.setImageResource(android.R.drawable.ic_media_pause);
                    } else {
                        btnPlayPauseFull.setImageResource(android.R.drawable.ic_media_play);
                    }
                }
                handler.postDelayed(this, 500);
            }
        };
        handler.post(stateSyncRunnable);
    }

    private void loadCurrentSongDetails() {
        SongModel currentSong = PlayerManager.getCurrentSong();
        String title = getIntent().getStringExtra("SONG_TITLE");
        String path = getIntent().getStringExtra("SONG_PATH");
        String imageUrlIntent = getIntent().getStringExtra("SONG_IMAGE_URL");

        if (currentSong != null) {
            tvSongTitle.setText(currentSong.getTitle());
            tvArtistName.setText(currentSong.getArtist() != null ? currentSong.getArtist() + " • Streamix" : "Streamix Music");
            
            String imageUrl = currentSong.getImageUrl();
            if (imageUrl != null && !imageUrl.isEmpty()) {
                Glide.with(this)
                        .load(imageUrl)
                        .placeholder(R.mipmap.ic_launcher)
                        .error(R.mipmap.ic_launcher)
                        .into(ivAlbumArt);
            } else {
                loadThumbnail(currentSong.getDataUrl());
            }
        } else if (title != null) {
            tvSongTitle.setText(title);
            tvArtistName.setText("Streamix Music");
            
            if (imageUrlIntent != null && !imageUrlIntent.isEmpty()) {
                Glide.with(this)
                        .load(imageUrlIntent)
                        .placeholder(R.mipmap.ic_launcher)
                        .error(R.mipmap.ic_launcher)
                        .into(ivAlbumArt);
            } else {
                loadThumbnail(path);
            }
        }
    }

    private void loadThumbnail(String path) {
        if (path != null && !path.isEmpty() && !path.startsWith("http")) {
            try {
                android.media.MediaMetadataRetriever retriever = new android.media.MediaMetadataRetriever();
                retriever.setDataSource(path);
                byte[] art = retriever.getEmbeddedPicture();
                if (art != null) {
                    Bitmap bitmap = BitmapFactory.decodeByteArray(art, 0, art.length);
                    ivAlbumArt.setImageBitmap(bitmap);
                } else {
                    ivAlbumArt.setImageResource(R.mipmap.ic_launcher);
                }
                retriever.release();
            } catch (Exception e) {
                ivAlbumArt.setImageResource(R.mipmap.ic_launcher);
            }
        } else {
            ivAlbumArt.setImageResource(R.mipmap.ic_launcher);
        }
    }

    private void setupPlayerProgress() {
        ExoPlayer player = PlayerManager.getPlayer(this);
        if (player == null) return;

        updateSeekBarRunnable = new Runnable() {
            @Override
            public void run() {
                if (player != null && player.isPlaying()) {
                    long duration = player.getDuration();
                    if (duration > 0) {
                        playerSeekbar.setMax((int) duration);
                        tvTotalDuration.setText(formatDuration(duration));
                    }
                    int currentPosition = (int) player.getCurrentPosition();
                    playerSeekbar.setProgress(currentPosition);
                    tvCurrentTime.setText(formatDuration(currentPosition));
                }
                handler.postDelayed(this, 1000);
            }
        };
        handler.post(updateSeekBarRunnable);

        playerSeekbar.setOnSeekBarChangeListener(new SeekBar.OnSeekBarChangeListener() {
            @Override
            public void onProgressChanged(SeekBar seekBar, int progress, boolean fromUser) {
                if (fromUser) {
                    player.seekTo(progress);
                }
            }
            @Override public void onStartTrackingTouch(SeekBar seekBar) {}
            @Override public void onStopTrackingTouch(SeekBar seekBar) {}
        });
    }

    private void setupAutoPlayNext() {
        ExoPlayer player = PlayerManager.getPlayer(this);
        player.addListener(new androidx.media3.common.Player.Listener() {
            @Override
            public void onPlaybackStateChanged(int playbackState) {
                if (playbackState == androidx.media3.common.Player.STATE_ENDED) {
                    if (isRepeatOn) {
                        player.seekTo(0);
                        player.play();
                    } else {
                        PlayerManager.playNext(NowPlayingActivity.this);
                        loadCurrentSongDetails();
                    }
                }
            }
        });
    }

    String formatDuration(long durationMillis) {
        if (durationMillis < 0) return "00:00";
        long seconds = (durationMillis / 1000) % 60;
        long minutes = (durationMillis / (1000 * 60)) % 60;
        return String.format("%02d:%02d", minutes, seconds);
    }

    @Override
    protected void onDestroy() {
        super.onDestroy();
        handler.removeCallbacks(updateSeekBarRunnable);
        if (stateSyncRunnable != null) {
            handler.removeCallbacks(stateSyncRunnable);
        }
    }
}
