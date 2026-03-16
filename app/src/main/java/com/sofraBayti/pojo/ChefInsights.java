package com.sofraBayti.pojo;

public class ChefInsights {

    public String mostOrderedItemId;
    public String bestCategory;
    public double averageOrderValue;
    public String peakTime;

    public ChefInsights(String mostOrderedItemId, String bestCategory,
                        double averageOrderValue, String peakTime) {

        this.mostOrderedItemId = mostOrderedItemId;
        this.bestCategory = bestCategory;
        this.averageOrderValue = averageOrderValue;
        this.peakTime = peakTime;
    }
}