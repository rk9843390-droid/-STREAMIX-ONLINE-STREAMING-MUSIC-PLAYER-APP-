package com.streamix;

public class PlaylistModel {
    private String name;
    private String info;

    public PlaylistModel(String name, String info) {
        this.name = name;
        this.info = info;
    }

    public String getName() {
        return name;
    }

    public String getInfo() {
        return info;
    }
}
