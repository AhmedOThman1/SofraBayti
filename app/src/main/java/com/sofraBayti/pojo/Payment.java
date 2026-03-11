package com.sofraBayti.pojo;

import java.util.ArrayList;

public class Payment {
    public String id;
    public String clientId;
    public String chefId;
    public ArrayList<CartItem> products;
    public Double totalPrice;
    public Double moneyThatManagerEarned;
    public Long date;
    public Boolean ignore;
    public Integer type;
    //
    public Client client;
    public Chef chef;
    public Payment() {
        products = new ArrayList<>();
    }

}
