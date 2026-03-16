package com.sofraBayti.ui.fragments.chef.insights;

import com.sofraBayti.pojo.CartItem;
import com.sofraBayti.pojo.ChefInsights;
import com.sofraBayti.pojo.MenuItem;
import com.sofraBayti.pojo.Order;

import java.util.*;
import java.text.SimpleDateFormat;

public class ChefInsightEngine {

    public static ChefInsights generateInsights(List<Order> orders) {
        if(orders == null || orders.isEmpty()){

            return new ChefInsights(
                    "No data yet",
                    "No data yet",
                    0,
                    "Not enough data"
            );
        }

        Map<String, Integer> itemCount = new HashMap<>();
        Map<String, Integer> categoryCount = new HashMap<>();
        Map<Integer, Integer> hourCount = new HashMap<>();

        double totalRevenue = 0;

        for (Order order : orders) {

            totalRevenue += order.totalPrice;

            for (CartItem item : order.items.values()) {

                itemCount.put(item.menuItemId,
                        itemCount.getOrDefault(item.menuItemId, 0) + item.quantity);

                if (item.category != null)
                    categoryCount.put(item.category,
                            categoryCount.getOrDefault(item.category, 0) + item.quantity);
            }

            Calendar cal = Calendar.getInstance();
            cal.setTimeInMillis(order.createdAt);

            int hour = cal.get(Calendar.HOUR_OF_DAY);

            hourCount.put(hour,
                    hourCount.getOrDefault(hour, 0) + 1);
        }

        String mostItemId =itemCount.isEmpty()
                ? "No data yet"
                :  getMaxKey(itemCount);
        String bestCategory =categoryCount.isEmpty()
                ? "No data yet"
                :  getMaxKey(categoryCount);

        double avgOrder =  totalRevenue / orders.size();

        String peakTime = hourCount.isEmpty()
                ? "Not enough data"
                : formatPeakHour(getMaxKeyInt(hourCount));

        return new ChefInsights(
                mostItemId,
                bestCategory,
                avgOrder,
                peakTime
        );
    }

    private static String getMaxKey(Map<String, Integer> map) {

        String best = "N/A";
        int max = 0;

        for (Map.Entry<String, Integer> e : map.entrySet()) {

            if (e.getValue() > max) {

                max = e.getValue();
                best = e.getKey();
            }
        }

        return best;
    }

    private static int getMaxKeyInt(Map<Integer, Integer> map) {

        int best = 0;
        int max = 0;

        for (Map.Entry<Integer, Integer> e : map.entrySet()) {

            if (e.getValue() > max) {

                max = e.getValue();
                best = e.getKey();
            }
        }

        return best;
    }

    private static String formatPeakHour(int hour) {

        int end = hour + 2;

        return hour + "PM - " + end + "PM";
    }
}