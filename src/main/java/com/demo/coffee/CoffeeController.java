package com.demo.coffee;

import com.demo.coffee.model.ChatRequest;
import com.demo.coffee.model.ChatResponse;
import com.demo.coffee.model.CoffeeRecommendation;
import com.demo.coffee.model.CoffeeRequest;
import com.demo.coffee.model.MenuSpecial;
import com.demo.coffee.service.BaristaService;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.RequestBody;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RequestParam;
import org.springframework.web.bind.annotation.RestController;

import java.util.List;
import java.util.Map;

@RestController
@RequestMapping("/coffee")
public class CoffeeController {

    private final BaristaService baristaService;

    public CoffeeController(BaristaService baristaService) {
        this.baristaService = baristaService;
    }

    @GetMapping
    public String recommend(
            @RequestParam(defaultValue = "sleepy") String mood,
            @RequestParam(defaultValue = "any") String temperature) {
        return baristaService.recommendText(mood, temperature);
    }

    @PostMapping("/brew")
    public CoffeeRecommendation brew(@RequestBody CoffeeRequest request) {
        return baristaService.brewCustomCoffee(request);
    }

    @PostMapping("/chat")
    public ChatResponse chat(@RequestBody ChatRequest request) {
        return baristaService.chatWithBarista(request);
    }

    @GetMapping("/menu")
    public List<MenuSpecial> menu() {
        return baristaService.getMenuSpecials();
    }

    @GetMapping("/status")
    public Map<String, Object> status() {
        return Map.of(
                "shopName", "Kaapi & Cloud Café",
                "barista", "Arjun",
                "aiConnected", baristaService.isLiveAiAvailable()
        );
    }
}
