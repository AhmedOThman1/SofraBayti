package com.sofraBayti.NewFCM;

import retrofit2.Retrofit;
import retrofit2.converter.gson.GsonConverterFactory;

public class FCM_ApiClient {

    private static Retrofit retrofit;
    private static FCM_Interface api;

    public static FCM_Interface getApi() {

        if (api == null) {

            retrofit = new Retrofit.Builder()
                    .baseUrl("https://fcm.googleapis.com/")
                    .addConverterFactory(GsonConverterFactory.create())
                    .build();

            api = retrofit.create(FCM_Interface.class);
        }

        return api;
    }
}