package com.streamix;

import android.content.Intent;
import android.graphics.Bitmap;
import android.graphics.BitmapFactory;
import android.media.MediaMetadataRetriever;
import android.os.Bundle;
import android.view.MenuItem;
import android.widget.ImageView;
import android.widget.LinearLayout;
import android.widget.TextView;
import androidx.annotation.NonNull;
import androidx.appcompat.app.AppCompatActivity;
import androidx.appcompat.app.AppCompatDelegate;
import androidx.drawerlayout.widget.DrawerLayout;
import androidx.fragment.app.Fragment;
import com.bumptech.glide.Glide;
import com.google.android.material.bottomnavigation.BottomNavigationView;
import com.google.android.material.navigation.NavigationView;
import androidx.media3.exoplayer.ExoPlayer;

public class MainActivity extends AppCompatActivity {

    private ImageView btnPlayPause, ivMiniThumbnail;
    private TextView tvPlayerTitle;
    private LinearLayout bottomPlayerBar;
    private String currentSongPath = "";
    private String currentImageUrl = "";
    private DrawerLayout drawerLayout;

    @Override
    protected void onCreate(Bundle savedInstanceState) {
        // Lock app permanently to Pure AMOLED Dark Mode
        AppCompatDelegate.setDefaultNightMode(AppCompatDelegate.MODE_NIGHT_YES);

        super.onCreate(savedInstanceState);

        // Hide default action bar if present
        if (getSupportActionBar() != null) {
            getSupportActionBar().hide();
        }

        setContentView(R.layout.activity_main);

        // Check & Request Notification Permission for Android 13+
        if (android.os.Build.VERSION.SDK_INT >= android.os.Build.VERSION_CODES.TIRAMISU) {
            if (checkSelfPermission(android.Manifest.permission.POST_NOTIFICATIONS) != android.content.pm.PackageManager.PERMISSION_GRANTED) {
                requestPermissions(new String[]{android.Manifest.permission.POST_NOTIFICATIONS}, 101);
            }
        }

        drawerLayout = findViewById(R.id.drawer_layout);

        // Persistent Bottom Player Views
        btnPlayPause = findViewById(R.id.btn_play_pause);
        tvPlayerTitle = findViewById(R.id.tv_player_title);
        bottomPlayerBar = findViewById(R.id.bottom_player_bar);
        ivMiniThumbnail = findViewById(R.id.iv_mini_thumbnail);

        // Bottom Player Bar Click -> Open NowPlayingActivity with Title, Path & Image URL
        if (bottomPlayerBar != null) {
            bottomPlayerBar.setOnClickListener(v -> {
                Intent intent = new Intent(MainActivity.this, NowPlayingActivity.class);
                intent.putExtra("SONG_TITLE", tvPlayerTitle.getText().toString());
                intent.putExtra("SONG_PATH", currentSongPath);
                intent.putExtra("SONG_IMAGE_URL", currentImageUrl);
                startActivity(intent);
            });
        }

        // Navigation Drawer (Sidebar) Item Selection Listener
        NavigationView navView = findViewById(R.id.nav_view);
        if (navView != null) {
            navView.setNavigationItemSelectedListener(item -> {
                Fragment selectedFragment = null;
                int id = item.getItemId();

                if (id == R.id.nav_drawer_settings) {
                    selectedFragment = new SettingsFragment();
                } else if (id == R.id.nav_drawer_home) {
                    selectedFragment = new HomeFragment();
                }

                if (selectedFragment != null) {
                    getSupportFragmentManager().beginTransaction()
                            .replace(R.id.fragment_container, selectedFragment)
                            .commit();
                }

                // Close drawer after selection from right side
                if (drawerLayout != null) {
                    drawerLayout.closeDrawer(androidx.core.view.GravityCompat.END);
                }
                return true;
            });
        }

        // Bottom Navigation Setup
        BottomNavigationView bottomNav = findViewById(R.id.bottom_navigation);
        
        if (bottomNav != null) {
            bottomNav.setOnNavigationItemSelectedListener(new BottomNavigationView.OnNavigationItemSelectedListener() {
                @Override
                public boolean onNavigationItemSelected(@NonNull MenuItem item) {
                    Fragment selectedFragment = null;
                    int itemId = item.getItemId();

                    if (itemId == R.id.nav_home) {
                        selectedFragment = new HomeFragment();
                    } else if (itemId == R.id.nav_search) {
                        selectedFragment = new SearchFragment();
                    } else if (itemId == R.id.nav_library) {
                        selectedFragment = new LibraryFragment();
                    } else if (itemId == R.id.nav_settings) {
                        selectedFragment = new SettingsFragment();
                    }

                    if (selectedFragment != null) {
                        getSupportFragmentManager().beginTransaction()
                                .replace(R.id.fragment_container, selectedFragment)
                                .commit();
                        return true;
                    }
                    return false;
                }
            });

            // Load Home fragment by default on startup
            if (savedInstanceState == null) {
                bottomNav.setSelectedItemId(R.id.nav_home);
            }
        }

        // Bottom Player Play/Pause Click Listener
        btnPlayPause.setOnClickListener(v -> {
            ExoPlayer player = PlayerManager.getPlayer(this);
            if (player.isPlaying()) {
                player.pause();
                btnPlayPause.setImageResource(android.R.drawable.ic_media_play);
            } else {
                player.setPlayWhenReady(true);
                player.play();
                btnPlayPause.setImageResource(android.R.drawable.ic_media_pause);
            }
        });
    }

    @Override
    protected void onResume() {
        super.onResume();
        // Sync Mini Player UI state dynamically whenever MainActivity comes back to foreground
        ExoPlayer player = PlayerManager.getPlayer(this);
        if (player != null && btnPlayPause != null) {
            if (player.isPlaying()) {
                btnPlayPause.setImageResource(android.R.drawable.ic_media_pause);
            } else {
                btnPlayPause.setImageResource(android.R.drawable.ic_media_play);
            }
        }
        
        // Ensure current playing song title syncs if available from PlayerManager
        SongModel currentSong = PlayerManager.getCurrentSong();
        if (currentSong != null && tvPlayerTitle != null) {
            tvPlayerTitle.setText(currentSong.getTitle());
            currentSongPath = currentSong.getDataUrl();
            currentImageUrl = currentSong.getImageUrl();
            loadMiniThumbnail(currentSongPath, currentImageUrl);
        }
    }

    public void updatePlayerUI(String songTitle) {
        if (tvPlayerTitle != null) {
            tvPlayerTitle.setText(songTitle);
        }
        if (btnPlayPause != null) {
            btnPlayPause.setImageResource(android.R.drawable.ic_media_pause);
        }
    }

    public void updatePlayerUI(String songTitle, String songPath) {
        if (tvPlayerTitle != null) {
            tvPlayerTitle.setText(songTitle);
        }
        if (songPath != null) {
            currentSongPath = songPath;
        }
        if (btnPlayPause != null) {
            btnPlayPause.setImageResource(android.R.drawable.ic_media_pause);
        }
        loadMiniThumbnail(songPath, "");
    }

    public void updatePlayerUI(String songTitle, String songPath, String imageUrl) {
        if (tvPlayerTitle != null) {
            tvPlayerTitle.setText(songTitle);
        }
        if (songPath != null) {
            currentSongPath = songPath;
        }
        if (imageUrl != null) {
            currentImageUrl = imageUrl;
        }
        if (btnPlayPause != null) {
            btnPlayPause.setImageResource(android.R.drawable.ic_media_pause);
        }
        loadMiniThumbnail(songPath, imageUrl);
    }

    private void loadMiniThumbnail(String path, String imageUrl) {
        if (ivMiniThumbnail == null) return;

        if (imageUrl != null && !imageUrl.isEmpty() && imageUrl.startsWith("http")) {
            Glide.with(this)
                    .load(imageUrl)
                    .placeholder(R.mipmap.ic_launcher)
                    .error(R.mipmap.ic_launcher)
                    .into(ivMiniThumbnail);
        } else if (path != null && !path.isEmpty() && !path.startsWith("http")) {
            try {
                MediaMetadataRetriever retriever = new MediaMetadataRetriever();
                retriever.setDataSource(path);
                byte[] art = retriever.getEmbeddedPicture();
                if (art != null) {
                    Bitmap bitmap = BitmapFactory.decodeByteArray(art, 0, art.length);
                    ivMiniThumbnail.setImageBitmap(bitmap);
                } else {
                    ivMiniThumbnail.setImageResource(R.mipmap.ic_launcher);
                }
            } catch (Exception e) {
                ivMiniThumbnail.setImageResource(R.mipmap.ic_launcher);
            }
        } else {
            ivMiniThumbnail.setImageResource(R.mipmap.ic_launcher);
        }
    }
}
