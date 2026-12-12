package com.demo.coffee.model;

public record CoffeeRequest(
        String mood,
        String temperature,
        String strength,
        String milk,
        String vibe,
        String notes
) {
    public CoffeeRequest {
        mood = (mood == null || mood.isBlank()) ? "sleepy" : mood.trim();
        temperature = (temperature == null || temperature.isBlank()) ? "any" : temperature.trim();
        strength = (strength == null || strength.isBlank()) ? "balanced" : strength.trim();
        milk = (milk == null || milk.isBlank()) ? "whole" : milk.trim();
        vibe = (vibe == null || vibe.isBlank()) ? "cozy" : vibe.trim();
        notes = (notes == null) ? "" : notes.trim();
    }
}
