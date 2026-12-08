package com.streamix;

import android.app.DownloadManager;
import android.content.Context;
import android.net.Uri;
import android.os.Environment;
import android.widget.Toast;
import java.io.File;

public class DownloadHelper {

    public static void downloadSong(Context context, SongModel song) {
        try {
            DownloadManager downloadManager = (DownloadManager) context.getSystemService(Context.DOWNLOAD_SERVICE);
            
            // Fallback: Agar online URL nahi hai toh dataUrl use karein
            String downloadUrl = song.getOnlineUrl() != null && !song.getOnlineUrl().isEmpty() 
                    ? song.getOnlineUrl() 
                    : song.getDataUrl();

            if (downloadUrl == null || downloadUrl.isEmpty()) {
                Toast.makeText(context, "Download link not available", Toast.LENGTH_SHORT).show();
                return;
            }

            Uri uri = Uri.parse(downloadUrl);
            DownloadManager.Request request = new DownloadManager.Request(uri);
            request.setTitle(song.getTitle());
            request.setDescription("Downloading song from Streamix...");
            request.setNotificationVisibility(DownloadManager.Request.VISIBILITY_VISIBLE_NOTIFY_COMPLETED);
            
            // Save to Music directory inside Streamix folder
            String fileName = song.getTitle().replaceAll("[^a-zA-Z0-9]", "_") + ".mp3";
            request.setDestinationInExternalPublicDir(Environment.DIRECTORY_MUSIC, "Streamix/" + fileName);

            if (downloadManager != null) {
                downloadManager.enqueue(request);
                Toast.makeText(context, "Downloading " + song.getTitle() + "...", Toast.LENGTH_SHORT).show();
                
                // Update song status and local path
                song.setDownloaded(true);
                File file = new File(Environment.getExternalStoragePublicDirectory(Environment.DIRECTORY_MUSIC), "Streamix/" + fileName);
                song.setLocalPath(file.getAbsolutePath());

                // Add to Downloaded Library List safely so it appears instantly under DOWN tab
                if (!LibraryManager.downloadedSongs.contains(song)) {
                    LibraryManager.downloadedSongs.add(song);
                }
            }
        } catch (Exception e) {
            e.printStackTrace();
            Toast.makeText(context, "Download failed: " + e.getMessage(), Toast.LENGTH_SHORT).show();
        }
    }
}
