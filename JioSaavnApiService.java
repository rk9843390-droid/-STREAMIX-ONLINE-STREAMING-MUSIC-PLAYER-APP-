package com.streamix;

import com.google.gson.JsonObject;
import retrofit2.Call;
import retrofit2.http.GET;
import retrofit2.http.Query;

public interface JioSaavnApiService {

    @GET("search")
    Call<JsonObject> searchSongs(@Query("term") String query, @Query("media") String mediaType);

}
