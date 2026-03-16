package com.sofraBayti.NewFCM;

import android.content.Context;
import android.util.Log;

import com.google.gson.JsonObject;

import retrofit2.Response;

public class NotificationSender {

    public static void sendNotification(
            Context context,
            String token,
            String title,
            String message
    ) {

        Log.w("token",""+token);
        Log.w("title",""+title);
        Log.w("message",""+message);

        new Thread(() -> {

            try {

                String accessToken =
                        FCMTokenGenerator.getAccessToken(context);

                JsonObject notification = new JsonObject();
                notification.addProperty("title", title);
                notification.addProperty("body", message);

                JsonObject data = new JsonObject();
                data.addProperty("title", title);
                data.addProperty("message", message);

                JsonObject messageObj = new JsonObject();
                messageObj.addProperty("token", token);
                messageObj.add("notification", notification);
                messageObj.add("data", data);

                JsonObject body = new JsonObject();
                body.add("message", messageObj);

                String url = "v1/projects/sofra-bayti/messages:send";

                Response<JsonObject> response =
                        FCM_ApiClient.getApi()
                                .sendNotification(
                                        url,
                                        "Bearer " + accessToken,
                                        body
                                )
                                .execute();

                if (response.isSuccessful()) {

                    System.out.println("FCM Sent: " + response.body());

                } else {

                    if (response.errorBody() != null) {
                        System.out.println("FCM Error: " + response.errorBody().string());
                    } else {
                        System.out.println("FCM Error: Unknown error");
                    }

                }

            } catch (Exception e) {
                e.printStackTrace();
            }

        }).start();
    }
}