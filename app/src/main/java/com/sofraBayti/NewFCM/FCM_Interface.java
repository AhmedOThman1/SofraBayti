package com.sofraBayti.NewFCM;

import com.google.gson.JsonObject;

import retrofit2.Call;
import retrofit2.http.Body;
import retrofit2.http.Header;
import retrofit2.http.POST;
import retrofit2.http.Url;

public interface FCM_Interface {

    @POST
    Call<JsonObject> sendNotification(
            @Url String url,
            @Header("Authorization") String auth,
            @Body JsonObject body
    );
}