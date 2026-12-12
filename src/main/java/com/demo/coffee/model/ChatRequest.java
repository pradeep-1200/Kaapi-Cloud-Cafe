package com.demo.coffee.model;

import java.util.List;

public record ChatRequest(
        String message,
        String currentCoffee,
        List<ChatTurn> history
) {
    public record ChatTurn(String role, String text) {
    }
}
