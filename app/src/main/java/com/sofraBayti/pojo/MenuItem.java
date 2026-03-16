package com.sofraBayti.pojo;

import java.util.ArrayList;
import java.util.HashMap;
import java.util.List;
import java.util.Map;

public class MenuItem {
    public String id;
    public String chefId;
    public String chefName;
    public String name;
    public String description;
    public double price;
    public List<String> photos;
    public String ingredients;
    public List<String> allergens;
    public String category;       // e.g. Desserts, Main Dish
    public String cuisine;        // e.g. Italian, Egyptian
    public boolean available;

    public Double rate;
    public int rateCount;

    public double discountPercent; // 0 if no discount

    public Boolean love;
    public Integer quantity;

    public Integer pos;
    public int score = 0;

    public MenuItem() {
        photos = new ArrayList<>();
        rate = 0.0;
        pos = 0;
    }

    public static Map<String, Object> getMap(MenuItem item) {
        Map<String, Object> updates = new HashMap<>();

        updates.put("id", item.id);
        updates.put("chefId", item.chefId);
        updates.put("chefName", item.chefName);
        updates.put("name", item.name);
        updates.put("description", item.description);
        updates.put("price", item.price);
        updates.put("photos", item.photos);
        updates.put("ingredients", item.ingredients);
        updates.put("allergens", item.allergens);
        updates.put("category", item.category);
        updates.put("cuisine", item.cuisine);
        updates.put("available", item.available);
        updates.put("rate", item.rate);
        updates.put("rateCount", item.rateCount);
        return updates;
    }
}
