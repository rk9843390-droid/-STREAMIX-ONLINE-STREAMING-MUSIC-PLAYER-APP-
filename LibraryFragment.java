package com.streamix;

import android.Manifest;
import android.content.Intent;
import android.content.pm.PackageManager;
import android.os.Build;
import android.os.Bundle;
import android.os.Handler;
import android.os.Looper;
import android.view.LayoutInflater;
import android.view.View;
import android.view.ViewGroup;
import android.widget.EditText;
import android.widget.TextView;
import android.widget.Toast;
import androidx.annotation.NonNull;
import androidx.annotation.Nullable;
import androidx.core.content.ContextCompat;
import androidx.fragment.app.Fragment;
import androidx.recyclerview.widget.LinearLayoutManager;
import androidx.recyclerview.widget.RecyclerView;
import java.util.ArrayList;
import java.util.HashMap;
import java.util.List;

public class LibraryFragment extends Fragment {

    private RecyclerView recyclerView;
    private SongAdapter songAdapter;
    private List<SongModel> localSongsList = new ArrayList<>();
    private static final int PERMISSION_REQ_CODE = 101;
    
    // Tab variable for Lists
    private View tabLists;

       @Nullable
    @Override
    public View onCreateView(@NonNull LayoutInflater inflater, @Nullable ViewGroup container, @Nullable Bundle savedInstanceState) {
        View view = inflater.inflate(R.layout.fragment_library, container, false);
        
        recyclerView = view.findViewById(R.id.recycler_view_library);
        recyclerView.setLayoutManager(new LinearLayoutManager(requireContext()));

        // Lists / Playlists Button click listener
        View btnOpenPlaylists = view.findViewById(R.id.btn_open_playlists);
        if (btnOpenPlaylists != null) {
            btnOpenPlaylists.setOnClickListener(v -> showCustomPlaylistsView());
        }

        checkAndLoadSongs();

        return view;
    }
	

    // Agar aapke XML mein "LISTS" tab ka ID mil gaya hai ya aap manually click par call karna chahte hain:
    public void openPlaylistsScreen() {
        showCustomPlaylistsView();
    }

    private void showCustomPlaylistsView() {
        HashMap<String, List<SongModel>> playlistsMap = PlaylistManager.getAllPlaylists(requireContext());
        List<String> playlistNames = new ArrayList<>(playlistsMap.keySet());

        android.app.AlertDialog.Builder builder = new android.app.AlertDialog.Builder(requireContext());
        builder.setTitle("Your Custom Playlists");

        List<String> displayList = new ArrayList<>(playlistNames);
        displayList.add("+ Create New Playlist");

        String[] items = displayList.toArray(new String[0]);

        builder.setItems(items, (dialog, which) -> {
            if (which == items.length - 1) {
                // Create New Playlist clicked
                showCreatePlaylistDialog();
            } else {
                // Open selected playlist songs
                String selectedPlaylist = playlistNames.get(which);
                List<SongModel> playlistSongs = playlistsMap.get(selectedPlaylist);
                showPlaylistSongsDialog(selectedPlaylist, playlistSongs);
            }
        });
        builder.show();
    }

    private void showCreatePlaylistDialog() {
        android.app.AlertDialog.Builder builder = new android.app.AlertDialog.Builder(requireContext());
        builder.setTitle("Create New Playlist");

        final EditText input = new EditText(requireContext());
        input.setHint("Playlist Name");
        input.setPadding(50, 30, 50, 30);
        builder.setView(input);

        builder.setPositiveButton("Create", (dialog, which) -> {
            String playlistName = input.getText().toString().trim();
            if (!playlistName.isEmpty()) {
                boolean created = PlaylistManager.createPlaylist(requireContext(), playlistName);
                if (created) {
                    Toast.makeText(requireContext(), "Playlist Created!", Toast.LENGTH_SHORT).show();
                    showCustomPlaylistsView();
                } else {
                    Toast.makeText(requireContext(), "Playlist already exists!", Toast.LENGTH_SHORT).show();
                }
            } else {
                Toast.makeText(requireContext(), "Name cannot be empty", Toast.LENGTH_SHORT).show();
            }
        });
        builder.setNegativeButton("Cancel", (dialog, which) -> dialog.cancel());
        builder.show();
    }

    private void showPlaylistSongsDialog(String playlistName, List<SongModel> songs) {
        android.app.AlertDialog.Builder builder = new android.app.AlertDialog.Builder(requireContext());
        builder.setTitle(playlistName + " (" + (songs != null ? songs.size() : 0) + " songs)");

        if (songs == null || songs.isEmpty()) {
            builder.setMessage("No songs in this playlist yet. Add songs using the 3-dots menu on any song!");
            builder.setPositiveButton("OK", null);
            builder.show();
        } else {
            String[] songTitles = new String[songs.size()];
            for (int i = 0; i < songs.size(); i++) {
                songTitles[i] = songs.get(i).getTitle();
            }
            builder.setItems(songTitles, (dialog, which) -> {
                SongModel chosenSong = songs.get(which);
                PlayerManager.setPlaylist(songs, which);
                PlayerManager.play(requireContext(), chosenSong.getDataUrl(), chosenSong.getTitle());

                Intent intent = new Intent(requireContext(), NowPlayingActivity.class);
                intent.putExtra("SONG_TITLE", chosenSong.getTitle());
                intent.putExtra("SONG_PATH", chosenSong.getDataUrl());
                intent.putExtra("SONG_IMAGE_URL", chosenSong.getImageUrl());
                startActivity(intent);
            });
            builder.show();
        }
    }

    private void checkAndLoadSongs() {
        String permission = Build.VERSION.SDK_INT >= Build.VERSION_CODES.TIRAMISU ? 
                Manifest.permission.READ_MEDIA_AUDIO : Manifest.permission.READ_EXTERNAL_STORAGE;

        if (ContextCompat.checkSelfPermission(requireContext(), permission) == PackageManager.PERMISSION_GRANTED) {
            loadSongs();
        } else {
            requestPermissions(new String[]{permission}, PERMISSION_REQ_CODE);
        }
    }

    private void loadSongs() {
        localSongsList = MusicScanner.scanDeviceSongs(requireContext());
        PlayerManager.setPlaylist(localSongsList, 0);

        songAdapter = new SongAdapter(localSongsList, song -> {
            if (song.getDataUrl() != null && !song.getDataUrl().isEmpty()) {
                int index = localSongsList.indexOf(song);
                PlayerManager.setPlaylist(localSongsList, index);
                PlayerManager.play(requireContext(), song.getDataUrl(), song.getTitle());

                new Handler(Looper.getMainLooper()).postDelayed(() -> {
                    Intent intent = new Intent(requireContext(), NowPlayingActivity.class);
                    intent.putExtra("SONG_TITLE", song.getTitle());
                    intent.putExtra("SONG_PATH", song.getDataUrl());
                    intent.putExtra("SONG_IMAGE_URL", song.getImageUrl());
                    startActivity(intent);
                }, 150);

            } else {
                Toast.makeText(requireContext(), "Invalid file path", Toast.LENGTH_SHORT).show();
            }
        }, false);
        
        recyclerView.setAdapter(songAdapter);
    }

    @Override
    public void onRequestPermissionsResult(int requestCode, @NonNull String[] permissions, @NonNull int[] grantResults) {
        super.onRequestPermissionsResult(requestCode, permissions, grantResults);
        if (requestCode == PERMISSION_REQ_CODE) {
            if (grantResults.length > 0 && grantResults[0] == PackageManager.PERMISSION_GRANTED) {
                loadSongs();
            } else {
                Toast.makeText(requireContext(), "Permission denied to read audio files", Toast.LENGTH_SHORT).show();
            }
        }
    }
}
