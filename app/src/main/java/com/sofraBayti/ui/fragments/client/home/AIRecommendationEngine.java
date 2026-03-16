package com.sofraBayti.ui.fragments.client.home;

import com.sofraBayti.pojo.CartItem;
import com.sofraBayti.pojo.MenuItem;
import com.sofraBayti.pojo.Order;

import java.util.*;

public class AIRecommendationEngine {

    public static ArrayList<MenuItem> generateRecommendations(
            List<Order> userOrders,
            List<MenuItem> menuItems,
            List<String> favorites
    ) {

        Map<String, Integer> orderedCount = new HashMap<>();

        for (Order order : userOrders) {

            if (order.items == null) continue;

            for (CartItem item : order.items.values()) {

                orderedCount.put(
                        item.menuItemId,
                        orderedCount.getOrDefault(item.menuItemId, 0)
                                + item.quantity
                );
            }
        }

        boolean hasOrders = !orderedCount.isEmpty();
        boolean hasFavorites = !favorites.isEmpty();

        for (MenuItem item : menuItems) {

            int score = 0;

            // Case 1: Based on previous orders
            if (hasOrders && orderedCount.containsKey(item.id)) {

                score += orderedCount.get(item.id) * 5;
            }

            // Case 2: Favorites
            if (hasFavorites && favorites.contains(item.id)) {

                score += 4;
            }

            // Case 3: Ratings
            if (item.rate > 0) {

                score += (int) (item.rate * 2);
            }

            // Case 4: Discount bonus
            if (item.discountPercent > 0) {

                score += 2;
            }

            item.score = score;
        }

        // Sort by score
        Collections.sort(menuItems, (a, b) -> b.score - a.score);

        // If no meaningful score → fallback
        if (!menuItems.isEmpty() && menuItems.get(0).score == 0) {

            return fallbackRecommendations(menuItems);
        }

        int limit = Math.min(10, menuItems.size());

        return new ArrayList<>(menuItems.subList(0, limit));
    }

    private static ArrayList<MenuItem> fallbackRecommendations(
            List<MenuItem> items) {

        // Try top rated
        Collections.sort(items,
                (a, b) -> Double.compare(b.rate, a.rate));

        if (items.get(0).rate > 0) {

            return new ArrayList<>(items.subList(0, Math.min(10, items.size())));
        }

        // Otherwise random
        Collections.shuffle(items);

        return new ArrayList<>(items.subList(0, Math.min(10, items.size())));
    }
}