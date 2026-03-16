package com.sofraBayti.pojo;

import java.util.HashMap;
import java.util.Map;

public class CartItem implements CartRow {
    public String menuItemId;
    public String chefId;
    public String chefName;
    public String name;
    public String category;       // e.g. Desserts, Main Dish
    public double price;
    public double discountPercent; // 0 if no discount
    public int quantity;
    public String imageUrl;

    public boolean done;
    public Map<String, Note> notes;

    public Map<String, Object> map;

    public CartItem() {
        notes = new HashMap<>();
    }

    public CartItem(String menuItemId, String chefId, String chefName, String name, String category,
                    Double discountPercent, double price, int quantity, String imageUrl) {

        this.menuItemId = menuItemId;
        this.chefId = chefId;
        this.category = category;
        this.chefName = chefName;
        this.name = name;
        this.discountPercent = discountPercent;
        this.price = price;
        this.quantity = quantity;
        this.imageUrl = imageUrl;
        notes = new HashMap<>();
    }

    public Map<String, Object> getMap() {
        return new HashMap<String, Object>() {
            {
                put("menuItemId", menuItemId);
                put("chefId", chefId);
                put("chefName", chefName);
                put("name", name);
                put("category", category);
                put("price", price);
                put("discountPercent", discountPercent);
                put("quantity", quantity);
                put("imageUrl", imageUrl);
            }
        };
    }

}
