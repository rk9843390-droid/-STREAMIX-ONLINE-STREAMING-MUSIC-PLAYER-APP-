package com.streamix;

import android.content.ContentResolver;
import android.content.Context;
import android.database.Cursor;
import android.net.Uri;
import android.provider.MediaStore;
import java.util.ArrayList;
import java.util.List;

public class MusicScanner {

    public static List<SongModel> scanDeviceSongs(Context context) {
        List<SongModel> localSongsList = new ArrayList<>();
        ContentResolver contentResolver = context.getContentResolver();
        Uri uri = MediaStore.Audio.Media.EXTERNAL_CONTENT_URI;
        
        String selection = MediaStore.Audio.Media.IS_MUSIC + " != 0";
        String sortOrder = MediaStore.Audio.Media.TITLE + " ASC";

        Cursor cursor = contentResolver.query(uri, null, selection, null, sortOrder);

        if (cursor != null) {
            int idColumn = cursor.getColumnIndex(MediaStore.Audio.Media._ID);
            int titleColumn = cursor.getColumnIndex(MediaStore.Audio.Media.TITLE);
            int artistColumn = cursor.getColumnIndex(MediaStore.Audio.Media.ARTIST);
            int dataColumn = cursor.getColumnIndex(MediaStore.Audio.Media.DATA);
            int durationColumn = cursor.getColumnIndex(MediaStore.Audio.Media.DURATION);
            int albumIdColumn = cursor.getColumnIndex(MediaStore.Audio.Media.ALBUM_ID);

            while (cursor.moveToNext()) {
                String id = (idColumn != -1) ? cursor.getString(idColumn) : "";
                String title = (titleColumn != -1) ? cursor.getString(titleColumn) : "Unknown Title";
                String artist = (artistColumn != -1) ? cursor.getString(artistColumn) : "Unknown Artist";
                String dataUrl = (dataColumn != -1) ? cursor.getString(dataColumn) : "";
                String duration = (durationColumn != -1) ? cursor.getString(durationColumn) : "0";
                
                // Constructing album art URI for local songs
                String albumId = (albumIdColumn != -1) ? cursor.getString(albumIdColumn) : "";
                String artworkUri = "";
                if (!albumId.isEmpty()) {
                    Uri sArtworkUri = Uri.parse("content://media/external/audio/albumart");
                    artworkUri = Uri.withAppendedPath(sArtworkUri, albumId).toString();
                }

                // Passing artworkUri as imageUrl so Glide/Adapter can load it directly
                localSongsList.add(new SongModel(id, title, artist, dataUrl, artworkUri));
            }
            cursor.close();
        }
        return localSongsList;
    }
}
