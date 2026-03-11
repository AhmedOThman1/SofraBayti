package com.sofraBayti.pojo;

import java.util.ArrayList;
import java.util.HashMap;
import java.util.List;
import java.util.Map;

public class Storefront {
    public String chefId;
    public String title;
    public String bio;
    public String serviceType;
    public List<String> gallery;
    public List<String> tags;
    public String address;
    public Double lat, lng;

    public Double rate;
    public int rateCount;

//    public Chef chef;
    public Boolean love;
    public Integer pos;

    public Storefront() {
        gallery = new ArrayList<>();
        tags = new ArrayList<>();
        rate = 0.0;
        pos = 0;
    }


    public static Map<String, Object> getMap(Storefront store) {
        Map<String, Object> updates = new HashMap<>();

        updates.put("chefId", store.chefId);
        updates.put("title", store.title);
        updates.put("bio", store.bio);
        updates.put("tags", store.tags);
        updates.put("serviceType", store.serviceType);
        updates.put("gallery", store.gallery);
        updates.put("address", store.address);
        updates.put("lat", store.lat);
        updates.put("lng", store.lng);
        updates.put("rate", store.rate);
        updates.put("rateCount", store.rateCount);

        return updates;
    }
}
