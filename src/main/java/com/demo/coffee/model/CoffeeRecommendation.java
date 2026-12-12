package com.demo.coffee.model;

import java.util.List;

public record CoffeeRecommendation(
        String name,
        String tagline,
        List<String> ingredients,
        List<String> steps,
        String moodMatch,
        String brewTime,
        String caffeineLevel,
        String temperatureServed,
        String pairingSnack,
        String baristaQuip,
        String cupColor,
        boolean aiPowered
) {
}
