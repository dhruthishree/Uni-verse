package com.universe.api;

import java.util.List;
import java.util.Map;

import retrofit2.Call;
import retrofit2.http.Body;
import retrofit2.http.GET;
import retrofit2.http.Header;
import retrofit2.http.POST;
import retrofit2.http.Url;

public interface ChatApiService {
    @GET
    Call<QuoteResponse> getRandomQuote(@Url String url);

    @POST
    Call<List<List<HuggingFaceResponse>>> getSentiment(
            @Url String url,
            @Header("Authorization") String token,
            @Body Map<String, Object> body
    );

    @POST
    Call<List<Map<String, String>>> generateResponse(
            @Url String url,
            @Header("Authorization") String token,
            @Body Map<String, Object> body
    );

    @POST("https://openrouter.ai/api/v1/chat/completions")
    Call<OpenRouterResponse> getOpenRouterResponse(
            @Header("Authorization") String token,
            @Header("Referer") String referer,
            @Header("X-Title") String title,
            @Body Map<String, Object> body
    );
}
