package com.sofraBayti.pojo;

public class CartHeader implements CartRow {
    public String chefId;
    public String chefName;
    public int count;
    public String serviceType;
    public String selectedType; // what user chose

    public CartHeader(String chefId, String chefName, int count, String serviceType) {
        this.chefId = chefId;
        this.chefName = chefName;
        this.count = count;
        this.serviceType = serviceType;
    }
}
