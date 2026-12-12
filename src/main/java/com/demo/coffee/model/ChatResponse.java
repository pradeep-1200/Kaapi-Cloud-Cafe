package com.demo.coffee.model;

public record ChatResponse(
        String reply,
        String moodHint,
        boolean aiPowered
) {
}
