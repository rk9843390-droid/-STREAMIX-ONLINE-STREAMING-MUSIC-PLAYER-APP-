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
import android.widget.EditText;
import android.widget.Toast;
import androidx.annotation.NonNull;
import androidx.annotation.Nullable;
import androidx.fragment.app.Fragment;
import androidx.recyclerview.widget.LinearLayoutManager;
import androidx.recyclerview.widget.RecyclerView;

import com.google.gson.JsonArray;
import com.google.gson.JsonObject;

import java.util.ArrayList;
import java.util.List;

import retrofit2.Call;
import retrofit2.Callback;
import retrofit2.Response;

public class SearchFragment extends Fragment {

    private EditText etSearchQuery;  
    private RecyclerView recyclerView;  
    private SongAdapter songAdapter;  
    private List<SongModel> searchResultsList = new ArrayList<>();  
      
    private final Handler searchHandler = new Handler(Looper.getMainLooper());  
    private Runnable searchRunnable;  

    @Nullable  
    @Override  
    public View onCreateView(@NonNull LayoutInflater inflater, @Nullable ViewGroup container, @Nullable Bundle savedInstanceState) {  
        View view = inflater.inflate(R.layout.fragment_search, container, false);  

        etSearchQuery = view.findViewById(R.id.et_search_query);  
        recyclerView = view.findViewById(R.id.recycler_view_search);  
        recyclerView.setLayoutManager(new LinearLayoutManager(requireContext()));  

        // Adapter setup with true flag so Download option appears in search results  
        songAdapter = new SongAdapter(searchResultsList, song -> {  
            if (song.getDataUrl() != null && !song.getDataUrl().isEmpty()) {  
                int index = searchResultsList.indexOf(song);  
                PlayerManager.setPlaylist(searchResultsList, index);  
                PlayerManager.play(requireContext(), song.getDataUrl(), song.getTitle());  
                
                // Force-play trigger added here to ensure instant playback without pause state
                androidx.media3.exoplayer.ExoPlayer player = PlayerManager.getPlayer(requireContext());
                if (player != null) {
                    player.setPlayWhenReady(true);
                    player.play();
                }

                Toast.makeText(requireContext(), "Playing: " + song.getTitle(), Toast.LENGTH_SHORT).show();  

                Intent intent = new Intent(requireContext(), NowPlayingActivity.class);  
                intent.putExtra("SONG_TITLE", song.getTitle());  
                intent.putExtra("SONG_PATH", song.getDataUrl());  
                intent.putExtra("SONG_IMAGE_URL", song.getImageUrl());  
                startActivity(intent);  

            } else {  
                Toast.makeText(requireContext(), "Streaming link not available", Toast.LENGTH_SHORT).show();  
            }  
        }, true);  
          
        recyclerView.setAdapter(songAdapter);  

        // TextWatcher with proper annotations  
        etSearchQuery.addTextChangedListener(new TextWatcher() {  
            @Override  
            public void beforeTextChanged(CharSequence s, int start, int count, int after) {}  

            @Override  
            public void onTextChanged(CharSequence s, int start, int before, int count) {  
                if (searchRunnable != null) {  
                    searchHandler.removeCallbacks(searchRunnable);  
                }  
            }  

            @Override  
            public void afterTextChanged(Editable s) {  
                String query = s.toString().trim();  
                if (query.length() > 2) {  
                    searchRunnable = () -> searchOnlineSongs(query);  
                    searchHandler.postDelayed(searchRunnable, 500);  
                } else if (query.isEmpty()) {  
                    searchResultsList.clear();  
                    songAdapter.notifyDataSetChanged();  
                }  
            }  
        });  

        return view;  
    }  

    private void searchOnlineSongs(String query) {  
        ApiClient.getApiService().searchSongs(query, "music").enqueue(new Callback<JsonObject>() {  
            @Override  
            public void onResponse(Call<JsonObject> call, Response<JsonObject> response) {  
                if (response.isSuccessful() && response.body() != null) {  
                    try {  
                        searchResultsList.clear();  
                        JsonObject jsonObject = response.body();  
                          
                        if (jsonObject.has("results")) {  
                            JsonArray resultsArray = jsonObject.getAsJsonArray("results");  
                              
                            for (int i = 0; i < resultsArray.size(); i++) {  
                                JsonObject songObj = resultsArray.get(i).getAsJsonObject();  
                                  
                                String id = songObj.has("trackId") ? songObj.get("trackId").getAsString() : "";  
                                String title = songObj.has("trackName") ? songObj.get("trackName").getAsString() : "Unknown Title";  
                                String artist = songObj.has("artistName") ? songObj.get("artistName").getAsString() : "Unknown Artist";  
                                String streamingUrl = songObj.has("previewUrl") ? songObj.get("previewUrl").getAsString() : "";  
                                  
                                String imageUrl = "";  
                                if (songObj.has("artworkUrl100")) {  
                                    imageUrl = songObj.get("artworkUrl100").getAsString();  
                                    imageUrl = imageUrl.replace("100x100", "600x600");  
                                }  

                                searchResultsList.add(new SongModel(id, title, artist, streamingUrl, imageUrl));  
                            }  
                              
                            songAdapter.notifyDataSetChanged();  
                        }  
                    } catch (Exception e) {  
                        e.printStackTrace();  
                    }  
                }  
            }  

            @Override  
            public void onFailure(Call<JsonObject> call, Throwable t) {  
                // Handle failure silently or via toast if needed  
            }  
        });  
    }
}
