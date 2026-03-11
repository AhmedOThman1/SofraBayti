package com.sofraBayti.pojo;

import java.util.ArrayList;
import java.util.HashMap;
import java.util.Map;

public class CartItem implements CartRow{
    public String menuItemId;
    public String chefId;
    public String chefName;
    public String name;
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

    public CartItem(String menuItemId, String chefId, String chefName, String name,
                    Double discountPercent, double price, int quantity, String imageUrl) {

        this.menuItemId = menuItemId;
        this.chefId = chefId;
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
                put("price", price);
                put("discountPercent", discountPercent);
                put("quantity", quantity);
                put("imageUrl", imageUrl);
            }
        };
    }

}
