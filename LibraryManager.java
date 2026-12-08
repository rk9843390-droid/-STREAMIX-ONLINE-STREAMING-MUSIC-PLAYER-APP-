package com.streamix;

import java.util.ArrayList;
import java.util.List;

public class LibraryManager {
    public static List<SongModel> favoriteSongs = new ArrayList<>();
    public static List<SongModel> downloadedSongs = new ArrayList<>();

    public static void addDownload(SongModel song) {
        if (!downloadedSongs.contains(song)) {
            downloadedSongs.add(song);
        }
    }
}
