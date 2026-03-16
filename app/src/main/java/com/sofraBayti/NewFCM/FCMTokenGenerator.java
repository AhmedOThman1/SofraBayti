package com.sofraBayti.NewFCM;

import android.content.Context;

import com.google.auth.oauth2.GoogleCredentials;

import java.io.InputStream;
import java.util.Collections;

public class FCMTokenGenerator {

    public static String getAccessToken(Context context) {

        try {

            InputStream serviceAccount =
                    context.getAssets().open("service_account.json");

            GoogleCredentials googleCredentials =
                    GoogleCredentials.fromStream(serviceAccount)
                            .createScoped(Collections.singleton(
                                    "https://www.googleapis.com/auth/firebase.messaging"));

            googleCredentials.refreshIfExpired();

            return googleCredentials.getAccessToken().getTokenValue();

        } catch (Exception e) {
            e.printStackTrace();
        }

        return null;
    }

}