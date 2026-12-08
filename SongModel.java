package com.streamix;

public class SongModel {
    private String id;
    private String title;
    private String artist;
    private String dataUrl; 
    private String imageUrl;
    private boolean isFavorite;
    private boolean isDownloaded;
    private String localPath;

    // Constructor with 5 arguments (Used in SearchFragment & MusicScanner)
    public SongModel(String id, String title, String artist, String dataUrl, String imageUrl) {
        this.id = id;
        this.title = title;
        this.artist = artist;
        this.dataUrl = dataUrl;
        this.imageUrl = imageUrl;
        this.isFavorite = false;
        this.isDownloaded = false;
        this.localPath = "";
    }

    // Constructor with 4 arguments (Fallback/Alternative)
    public SongModel(String title, String artist, String dataUrl, String imageUrl) {
        this.id = "";
        this.title = title;
        this.artist = artist;
        this.dataUrl = dataUrl;
        this.imageUrl = imageUrl;
        this.isFavorite = false;
        this.isDownloaded = false;
        this.localPath = "";
    }

    // Getters and Setters
    public String getId() { return id; }
    public String getTitle() { return title; }
    public String getArtist() { return artist; }
    public String getDataUrl() { return isDownloaded && localPath != null && !localPath.isEmpty() ? localPath : dataUrl; }
    public String getOnlineUrl() { return dataUrl; }
    public String getImageUrl() { return imageUrl; }
    
    public boolean isFavorite() { return isFavorite; }
    public void setFavorite(boolean favorite) { isFavorite = favorite; }

    public boolean isDownloaded() { return isDownloaded; }
    public void setDownloaded(boolean downloaded) { isDownloaded = downloaded; }

    public String getLocalPath() { return localPath; }
    public void setLocalPath(String localPath) { this.localPath = localPath; }
}
