package com.streamix;

import android.content.Context;
import android.graphics.Bitmap;
import android.graphics.BitmapFactory;
import android.media.MediaMetadataRetriever;
import android.view.LayoutInflater;
import android.view.View;
import android.view.ViewGroup;
import android.widget.ImageView;
import android.widget.PopupMenu;
import android.widget.TextView;
import android.widget.Toast;
import androidx.annotation.NonNull;
import androidx.recyclerview.widget.RecyclerView;
import com.bumptech.glide.Glide;
import java.util.List;

public class SongAdapter extends RecyclerView.Adapter<SongAdapter.SongViewHolder> {

    private List<SongModel> songList;
    private OnSongClickListener listener;
    private boolean showDownloadOption; // Flag to control Download option visibility

    public interface OnSongClickListener {
        void onSongClick(SongModel song);
    }

    // Constructor with download option control flag (default true)
    public SongAdapter(List<SongModel> songList, OnSongClickListener listener, boolean showDownloadOption) {
        this.songList = songList;
        this.listener = listener;
        this.showDownloadOption = showDownloadOption;
    }

    // Alternative constructor defaulting to true if flag not passed
    public SongAdapter(List<SongModel> songList, OnSongClickListener listener) {
        this.songList = songList;
        this.listener = listener;
        this.showDownloadOption = true;
    }

    @NonNull
    @Override
    public SongViewHolder onCreateViewHolder(@NonNull ViewGroup parent, int viewType) {
        View view = LayoutInflater.from(parent.getContext()).inflate(R.layout.item_song, parent, false);
        return new SongViewHolder(view);
    }

    @Override
    public void onBindViewHolder(@NonNull SongViewHolder holder, int position) {
        SongModel song = songList.get(position);
        Context context = holder.itemView.getContext();

        holder.titleTv.setText(song.getTitle());
        holder.artistTv.setText(song.getArtist());

        String imageUrl = song.getImageUrl();
        String path = song.getDataUrl();

        // Reset thumbnail to prevent recycling artifacts/glitches
        holder.ivThumbnail.setImageResource(R.mipmap.ic_launcher);

        if (imageUrl != null && imageUrl.startsWith("http")) {
            // 1. Online Songs (Glide)
            Glide.with(context)
                    .load(imageUrl)
                    .placeholder(R.mipmap.ic_launcher)
                    .error(R.mipmap.ic_launcher)
                    .into(holder.ivThumbnail);
        } else if (path != null && !path.isEmpty()) {
            // 2. Local Songs: Extract embedded picture safely
            try {
                MediaMetadataRetriever retriever = new MediaMetadataRetriever();
                retriever.setDataSource(path);
                byte[] art = retriever.getEmbeddedPicture();
                retriever.release();

                if (art != null) {
                    Bitmap bitmap = BitmapFactory.decodeByteArray(art, 0, art.length);
                    if (bitmap != null) {
                        holder.ivThumbnail.setImageBitmap(bitmap);
                    }
                }
            } catch (Exception e) {
                e.printStackTrace();
            }
        }

        // Song item click
        holder.itemView.setOnClickListener(v -> listener.onSongClick(song));

        // 3-Dots Menu Click Listener
        holder.btnMenu.setOnClickListener(v -> {
            PopupMenu popup = new PopupMenu(context, v);
            
            // Show "Download Song" only if it's an online search result
            if (showDownloadOption && !song.isDownloaded()) {
                popup.getMenu().add("Download Song");
            }
            
            popup.getMenu().add(song.isFavorite() ? "Remove from Favorites" : "Add to Favorites");
            popup.getMenu().add("Add to Playlist");

            popup.setOnMenuItemClickListener(item -> {
                String menuTitle = item.getTitle().toString();

                if (menuTitle.equals("Download Song")) {
                    DownloadHelper.downloadSong(context, song);
                    return true;
                } else if (menuTitle.equals("Add to Favorites")) {
                    song.setFavorite(true);
                    if (!LibraryManager.favoriteSongs.contains(song)) {
                        LibraryManager.favoriteSongs.add(song);
                    }
                    Toast.makeText(context, "Added to Favorites", Toast.LENGTH_SHORT).show();
                    return true;
                } else if (menuTitle.equals("Remove from Favorites")) {
                    song.setFavorite(false);
                    LibraryManager.favoriteSongs.remove(song);
                    Toast.makeText(context, "Removed from Favorites", Toast.LENGTH_SHORT).show();
                    return true;
                } else if (menuTitle.equals("Add to Playlist")) {
                    showAddToPlaylistDialog(context, song);
                    return true;
                }
                return false;
            });
            popup.show();
        });
    }

        // Helper method to show playlists dialog with "Create New Playlist" option
    private void showAddToPlaylistDialog(Context context, SongModel song) {
        java.util.HashMap<String, java.util.List<SongModel>> playlistsMap = PlaylistManager.getAllPlaylists(context);
        java.util.List<String> playlistNames = new java.util.ArrayList<>(playlistsMap.keySet());

        android.app.AlertDialog.Builder builder = new android.app.AlertDialog.Builder(context);
        builder.setTitle("Add to Playlist");

        // List mein playlists ke sath "+ Create New Playlist" bhi add kar diya
        java.util.List<String> displayList = new java.util.ArrayList<>(playlistNames);
        displayList.add("+ Create New Playlist");

        String[] items = displayList.toArray(new String[0]);

        builder.setItems(items, (dialog, which) -> {
            if (which == items.length - 1) {
                // User ne "+ Create New Playlist" select kiya
                showCreateNewPlaylistDialog(context, song);
            } else {
                // User ne existing playlist select ki
                String selectedPlaylist = playlistNames.get(which);
                PlaylistManager.addSongToPlaylist(context, selectedPlaylist, song);
                Toast.makeText(context, "Added to " + selectedPlaylist, Toast.LENGTH_SHORT).show();
            }
        });
        builder.show();
    }

    // Sub-dialog to create playlist on the fly and add song to it
    private void showCreateNewPlaylistDialog(Context context, SongModel song) {
        android.app.AlertDialog.Builder builder = new android.app.AlertDialog.Builder(context);
        builder.setTitle("Create New Playlist");

        final android.widget.EditText input = new android.widget.EditText(context);
        input.setHint("Playlist Name");
        input.setPadding(50, 30, 50, 30);
        builder.setView(input);

        builder.setPositiveButton("Create & Add", (dialog, which) -> {
            String playlistName = input.getText().toString().trim();
            if (!playlistName.isEmpty()) {
                boolean created = PlaylistManager.createPlaylist(context, playlistName);
                if (created || PlaylistManager.getAllPlaylists(context).containsKey(playlistName)) {
                    PlaylistManager.addSongToPlaylist(context, playlistName, song);
                    Toast.makeText(context, "Playlist created & song added!", Toast.LENGTH_SHORT).show();
                } else {
                    Toast.makeText(context, "Error creating playlist", Toast.LENGTH_SHORT).show();
                }
            } else {
                Toast.makeText(context, "Name cannot be empty", Toast.LENGTH_SHORT).show();
            }
        });
        builder.setNegativeButton("Cancel", (dialog, which) -> dialog.cancel());
        builder.show();
    }
	
    @Override
    public int getItemCount() {
        return songList.size();
    }

    public static class SongViewHolder extends RecyclerView.ViewHolder {
        TextView titleTv, artistTv;
        ImageView ivThumbnail, btnMenu;

        public SongViewHolder(@NonNull View itemView) {
            super(itemView);
            titleTv = itemView.findViewById(R.id.tv_song_title);
            artistTv = itemView.findViewById(R.id.tv_song_artist);
            ivThumbnail = itemView.findViewById(R.id.iv_song_thumbnail);
            btnMenu = itemView.findViewById(R.id.btn_menu);
        }
    }
}
