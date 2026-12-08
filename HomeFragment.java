package com.streamix;

import android.content.Intent;
import android.os.Bundle;
import android.os.Handler;
import android.os.Looper;
import android.text.Editable;
import android.text.TextWatcher;
import android.view.LayoutInflater;
import android.view.View;
import android.view.ViewGroup;
import android.widget.Button;
import android.widget.EditText;
import android.widget.ImageView;
import android.widget.Toast;
import androidx.annotation.NonNull;
import androidx.annotation.Nullable;
import androidx.fragment.app.Fragment;
import androidx.recyclerview.widget.LinearLayoutManager;
import androidx.recyclerview.widget.RecyclerView;

import java.util.ArrayList;
import java.util.List;
import java.util.concurrent.ExecutorService;
import java.util.concurrent.Executors;

public class HomeFragment extends Fragment {

    private EditText etHomeSearch;
    private RecyclerView rvHomeSongs;
    private SongAdapter songAdapter;
    private Button btnAll, btnFavs, btnDownloads, btnLists;
    
    private List<SongModel> allSongsList = new ArrayList<>();
    private List<SongModel> displayedSongsList = new ArrayList<>();
    
    private String currentTab = "ALL"; // Tracks active tab
    private final ExecutorService executorService = Executors.newSingleThreadExecutor();
    private final Handler mainHandler = new Handler(Looper.getMainLooper());

    @Nullable
    @Override
    public View onCreateView(@NonNull LayoutInflater inflater, @Nullable ViewGroup container, @Nullable Bundle savedInstanceState) {
        View view = inflater.inflate(R.layout.fragment_home, container, false);

        etHomeSearch = view.findViewById(R.id.et_home_search);
        rvHomeSongs = view.findViewById(R.id.rv_home_songs);
        rvHomeSongs.setLayoutManager(new LinearLayoutManager(requireContext()));

        btnAll = view.findViewById(R.id.btn_filter_all);
        btnFavs = view.findViewById(R.id.btn_filter_favs);
        btnDownloads = view.findViewById(R.id.btn_filter_downloads);
        btnLists = view.findViewById(R.id.btn_filter_lists);

        // Sidebar Menu Click Listener to open Navigation Drawer from Right Side
        ImageView btnSidebar = view.findViewById(R.id.btn_sidebar_menu);
        if (btnSidebar != null) {
            btnSidebar.setOnClickListener(v -> {
                androidx.drawerlayout.widget.DrawerLayout drawerLayout = requireActivity().findViewById(R.id.drawer_layout);
                if (drawerLayout != null) {
                    drawerLayout.openDrawer(androidx.core.view.GravityCompat.END);
                }
            });
        }

        // Setup Adapter with showDownloadOption = false for local/offline tabs and instant auto-play
        songAdapter = new SongAdapter(displayedSongsList, song -> {
            if (song.getDataUrl() != null && !song.getDataUrl().isEmpty()) {
                int index = displayedSongsList.indexOf(song);
                PlayerManager.setPlaylist(displayedSongsList, index);
                
                // Play song via PlayerManager
                PlayerManager.play(requireContext(), song.getDataUrl(), song.getTitle());
                
                // Force-play trigger with setPlayWhenReady to ensure instant playback without pause state
                androidx.media3.exoplayer.ExoPlayer player = PlayerManager.getPlayer(requireContext());
                if (player != null) {
                    player.setPlayWhenReady(true);
                    player.play();
                }

                Toast.makeText(requireContext(), "Playing: " + song.getTitle(), Toast.LENGTH_SHORT).show();

                // Launch NowPlayingActivity instantly
                Intent intent = new Intent(requireContext(), NowPlayingActivity.class);
                intent.putExtra("SONG_TITLE", song.getTitle());
                intent.putExtra("SONG_PATH", song.getDataUrl());
                intent.putExtra("SONG_IMAGE_URL", song.getImageUrl());
                startActivity(intent);
            } else {
                Toast.makeText(requireContext(), "File path not available", Toast.LENGTH_SHORT).show();
            }
        }, false);
        
        rvHomeSongs.setAdapter(songAdapter);

        // Scan device songs in background
        executorService.execute(() -> {
            List<SongModel> scannedSongs = MusicScanner.scanDeviceSongs(requireContext());
            mainHandler.post(() -> {
                allSongsList.clear();
                allSongsList.addAll(scannedSongs);
                updateCurrentTabList("");
            });
        });

        // Tab Click Listeners
        btnAll.setOnClickListener(v -> switchTab("ALL"));
        btnFavs.setOnClickListener(v -> switchTab("FAVS"));
        btnDownloads.setOnClickListener(v -> switchTab("DOWNLOADS"));
        btnLists.setOnClickListener(v -> switchTab("LISTS"));

        // Real-time search filter
        etHomeSearch.addTextChangedListener(new TextWatcher() {
            @Override public void beforeTextChanged(CharSequence s, int start, int count, int after) {}
            @Override public void onTextChanged(CharSequence s, int start, int before, int count) {}
            @Override
            public void afterTextChanged(Editable s) {
                updateCurrentTabList(s.toString().trim());
            }
        });

        return view;
    }

    private void switchTab(String tabName) {
        currentTab = tabName;
        
        int activeColor = 0xFF009688; // Teal/Green
        int inactiveColor = 0xFF212121; // Dark Gray

        btnAll.setBackgroundColor(tabName.equals("ALL") ? activeColor : inactiveColor);
        btnFavs.setBackgroundColor(tabName.equals("FAVS") ? activeColor : inactiveColor);
        btnDownloads.setBackgroundColor(tabName.equals("DOWNLOADS") ? activeColor : inactiveColor);
        btnLists.setBackgroundColor(tabName.equals("LISTS") ? activeColor : inactiveColor);

        if (tabName.equals("LISTS")) {
            Toast.makeText(requireContext(), "Custom playlists feature coming soon!", Toast.LENGTH_SHORT).show();
        }

        updateCurrentTabList(etHomeSearch.getText().toString().trim());
    }

    private void updateCurrentTabList(String query) {
        displayedSongsList.clear();
        List<SongModel> sourceList;

        if (currentTab.equals("FAVS")) {
            sourceList = LibraryManager.favoriteSongs;
        } else if (currentTab.equals("DOWNLOADS")) {
            sourceList = LibraryManager.downloadedSongs;
        } else {
            sourceList = allSongsList; // ALL songs
        }

        if (query.isEmpty()) {
            displayedSongsList.addAll(sourceList);
        } else {
            String lowerQuery = query.toLowerCase();
            for (SongModel song : sourceList) {
                if (song.getTitle().toLowerCase().contains(lowerQuery) || 
                    (song.getArtist() != null && song.getArtist().toLowerCase().contains(lowerQuery))) {
                    displayedSongsList.add(song);
                }
            }
        }
        songAdapter.notifyDataSetChanged();
    }
}
