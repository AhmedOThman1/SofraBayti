package com.sofraBayti.pojo;

import java.util.Map;

public class Order {
    public String id;
    public String clientId;
    public String chefId;
    public String paymentId;
    public OrderStatus status;       // Pending, Preparing, Ready, Completed, Cancelled
    public long createdAt;
    public Map<String, CartItem> items;
    public double totalPrice;

    public String serviceType;  // Delivery / Pickup
    public String address;      // only for delivery
    public double lat;
    public double lng;

    public Boolean evaluated;
    public Double review;
    public String reviewBody;
    public Long reviewDate;


    public Client client;
    public Chef chef;

    public Order() {
        // empty constructor for Firebase
    }

    public enum OrderStatus {
        Pending, Preparing, Ready, OutForDelivery, Completed, Cancelled, Rejected
    }

}
