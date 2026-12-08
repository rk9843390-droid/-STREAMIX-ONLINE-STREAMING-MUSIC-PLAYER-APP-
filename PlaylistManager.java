package com.streamix;

import android.content.Context;
import android.content.SharedPreferences;
import com.google.gson.Gson;
import com.google.gson.reflect.TypeToken;
import java.lang.reflect.Type;
import java.util.ArrayList;
import java.util.HashMap;
import java.util.List;
import java.util.Map;

public class PlaylistManager {
    private static final String PREF_NAME = "StreamixPlaylists";
    private static final String KEY_PLAYLISTS = "playlists_map";

    // Get all playlists (Playlist Name -> List of Songs)
    public static HashMap<String, List<SongModel>> getAllPlaylists(Context context) {
        SharedPreferences prefs = context.getSharedPreferences(PREF_NAME, Context.MODE_PRIVATE);
        String json = prefs.getString(KEY_PLAYLISTS, null);
        if (json == null) {
            return new HashMap<>();
        }
        Gson gson = new Gson();
        Type type = new TypeToken<HashMap<String, List<SongModel>>>() {}.getType();
        return gson.fromJson(json, type);
    }

    // Save all playlists
    private static void saveAllPlaylists(Context context, HashMap<String, List<SongModel>> playlists) {
        SharedPreferences prefs = context.getSharedPreferences(PREF_NAME, Context.MODE_PRIVATE);
        SharedPreferences.Editor editor = prefs.edit();
        Gson gson = new Gson();
        String json = gson.toJson(playlists);
        editor.putString(KEY_PLAYLISTS, json);
        editor.apply();
    }

    // Create a new playlist
    public static boolean createPlaylist(Context context, String playlistName) {
        HashMap<String, List<SongModel>> playlists = getAllPlaylists(context);
        if (!playlists.containsKey(playlistName)) {
            playlists.put(playlistName, new ArrayList<>());
            saveAllPlaylists(context, playlists);
            return true;
        }
        return false; // Already exists
    }

    // Add song to a specific playlist
    public static void addSongToPlaylist(Context context, String playlistName, SongModel song) {
        HashMap<String, List<SongModel>> playlists = getAllPlaylists(context);
        List<SongModel> songs = playlists.get(playlistName);
        if (songs != null) {
            // Check if song already exists in playlist
            boolean exists = false;
            for (SongModel s : songs) {
                if (s.getDataUrl().equals(song.getDataUrl())) {
                    exists = true;
                    break;
                }
            }
            if (!exists) {
                songs.add(song);
                playlists.put(playlistName, songs);
                saveAllPlaylists(context, playlists);
            }
        }
    }
}
