package com.demo.coffee.service;

import com.demo.coffee.model.ChatRequest;
import com.demo.coffee.model.ChatResponse;
import com.demo.coffee.model.CoffeeRecommendation;
import com.demo.coffee.model.CoffeeRequest;
import com.demo.coffee.model.MenuSpecial;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;
import org.springframework.ai.chat.client.ChatClient;
import org.springframework.beans.factory.ObjectProvider;
import org.springframework.beans.factory.annotation.Value;
import org.springframework.stereotype.Service;

import java.util.List;
import java.util.Locale;
import java.util.stream.Collectors;

@Service
public class BaristaService {

    private static final Logger log = LoggerFactory.getLogger(BaristaService.class);
    private static final String PLACEHOLDER_KEY = "demo-key-placeholder";

    private final ChatClient chatClient;
    private final boolean hasConfiguredApiKey;

    public BaristaService(
            ObjectProvider<ChatClient.Builder> builderProvider,
            @Value("${spring.ai.google.genai.api-key:}") String apiKey) {
        ChatClient.Builder builder = builderProvider.getIfAvailable();
        this.chatClient = (builder != null) ? builder.build() : null;
        this.hasConfiguredApiKey = apiKey != null
                && !apiKey.isBlank()
                && !PLACEHOLDER_KEY.equals(apiKey.trim());
    }

    public boolean isLiveAiAvailable() {
        return chatClient != null && hasConfiguredApiKey;
    }

    public List<MenuSpecial> getMenuSpecials() {
        return List.of(
                new MenuSpecial(
                        "mylapore-tonic",
                        "Mylapore Iced Filter Tonic",
                        "Yercaud dark roast decoction layered over chilled tonic & orange peel.",
                        "cold",
                        "filter-kaapi",
                        "black",
                        "energetic",
                        "sunny",
                        "₹240",
                        "Chennai Favorite"
                ),
                new MenuSpecial(
                        "kodaikanal-cortado",
                        "Kodaikanal Cinnamon Cortado",
                        "Velvety micro-foam kissed with Ceylon cinnamon & a karupatti rim.",
                        "hot",
                        "double",
                        "oat",
                        "focused",
                        "rainy",
                        "₹220",
                        "Monsoon Pick"
                ),
                new MenuSpecial(
                        "madurai-coldbrew",
                        "Madurai Jigarthanda Cold Brew",
                        "18-hour slow steep with nannari caramel & silky almond-cream swirl.",
                        "cold",
                        "balanced",
                        "whole",
                        "happy",
                        "weekend",
                        "₹260",
                        "Slow Steeped"
                ),
                new MenuSpecial(
                        "kumbakonam-kaapi",
                        "Kumbakonam Degree Kaapi",
                        "Classic brass-davarah frothy degree filter coffee with crushed green elaichi.",
                        "hot",
                        "filter-kaapi",
                        "whole",
                        "sleepy",
                        "cozy",
                        "₹180",
                        "TN Heritage"
                ),
                new MenuSpecial(
                        "marina-fizz",
                        "Marina Sunset Espresso Fizz",
                        "Bright single-origin shot shaken with kokum, honey & crushed ice.",
                        "cold",
                        "mild",
                        "almond",
                        "bored",
                        "late-night",
                        "₹250",
                        "Barista Twist"
                ),
                new MenuSpecial(
                        "chettinad-mocha",
                        "Chettinad Spiced Mocha",
                        "70% Nilgiri dark chocolate melted into espresso with nutmeg & sukku warmth.",
                        "hot",
                        "balanced",
                        "oat",
                        "stressed",
                        "rainy",
                        "₹245",
                        "Comfort Cup"
                )
        );
    }

    public String recommendText(String mood, String temperature) {
        CoffeeRecommendation rec = brewCustomCoffee(
                new CoffeeRequest(mood, temperature, "balanced", "whole", "cozy", "")
        );
        return """
                ☕ %s — "%s"

                Ingredients:
                %s

                Why it matches your mood:
                %s

                Preparation:
                %s

                Pairing: %s
                Barista note: %s
                """.formatted(
                rec.name(),
                rec.tagline(),
                rec.ingredients().stream().map(i -> "• " + i).collect(Collectors.joining("\n")),
                rec.moodMatch(),
                rec.steps().stream().map(s -> "→ " + s).collect(Collectors.joining("\n")),
                rec.pairingSnack(),
                rec.baristaQuip()
        );
    }

    public CoffeeRecommendation brewCustomCoffee(CoffeeRequest request) {
        if (isLiveAiAvailable()) {
            try {
                AiRecipePayload payload = chatClient.prompt()
                        .system("""
                                You are Arjun, a warm, witty, creative Tamil Nadu specialty coffee barista at 'Kaapi & Cloud Café' in Mylapore, Chennai.
                                Greet with 'Vanakkam' vibe and craft ONE unique coffee recipe inspired by Tamil Nadu coffee culture (Kumbakonam Degree Kaapi, Yercaud, Kodaikanal, Nilgiris, Marina breeze, Madurai, Chettinad) tailored to the customer's mood, temperature, roast strength, milk/dietary choice, café vibe, and custom craving.
                                Keep ingredients practical (3-5 items), preparation steps crisp (3-4 short steps), and include a delicious Tamil Nadu / café snack pairing (like Ooty Varkey, Madurai Butter Bun, Almond Croissant) and a funny local Tamil Nadu quip (Mount Road traffic, Marina Beach breeze, Chennai monsoon, Degree Kaapi pride, etc.).
                                Choose temperatureServed as either "Hot" or "Cold" (never "Any").
                                Choose cupColor as a rich hex color representing the drink's hue (e.g. #5c3317, #c68b59, #3b2314, #8b5a2b).
                                """)
                        .user("""
                                Customer mood: %s
                                Temperature preference: %s
                                Strength / Style: %s
                                Milk / Dietary preference: %s
                                Café vibe / weather: %s
                                Extra craving or note: %s
                                """.formatted(
                                request.mood(),
                                request.temperature(),
                                request.strength(),
                                request.milk(),
                                request.vibe(),
                                request.notes().isBlank() ? "None" : request.notes()
                        ))
                        .call()
                        .entity(AiRecipePayload.class);

                if (payload != null && payload.name() != null && !payload.name().isBlank()) {
                    return new CoffeeRecommendation(
                            payload.name(),
                            nonBlank(payload.tagline(), "Freshly dialed in at Kaapi & Cloud, Chennai"),
                            nonEmptyList(payload.ingredients(), List.of("Freshly pulled Yercaud espresso", "Steamed milk", "A pinch of magic")),
                            nonEmptyList(payload.steps(), List.of("Pull a rich shot", "Texture milk until glossy", "Pour & enjoy warm")),
                            nonBlank(payload.moodMatch(), "Tailored just for your current headspace."),
                            nonBlank(payload.brewTime(), "4 mins"),
                            nonBlank(payload.caffeineLevel(), mapCaffeineLevel(request.strength())),
                            normalizeServedTemp(payload.temperatureServed(), request.temperature()),
                            nonBlank(payload.pairingSnack(), "Warm Butter Bun & Ooty Varkey"),
                            nonBlank(payload.baristaQuip(), "Wakes you up faster than the first morning breeze on Marina Beach!"),
                            nonBlank(payload.cupColor(), "#6b3e26"),
                            true
                    );
                }
            } catch (Exception ex) {
                log.warn("Gemini call failed, falling back to local barista recipe: {}", ex.getMessage());
            }
        }

        return buildLocalBaristaRecipe(request);
    }

    public ChatResponse chatWithBarista(ChatRequest request) {
        String userMessage = (request == null || request.message() == null) ? "" : request.message().trim();
        if (userMessage.isBlank()) {
            return new ChatResponse(
                    "Vanakkam! Pull up a stool at the counter—ask me about Yercaud or Nilgiri beans, Kumbakonam degree kaapi tips, snack pairings, or tweaking your drink.",
                    "welcoming",
                    false
            );
        }

        if (isLiveAiAvailable()) {
            try {
                String historyBlock = (request.history() == null || request.history().isEmpty())
                        ? "No previous messages."
                        : request.history().stream()
                        .skip(Math.max(0, request.history().size() - 6))
                        .map(t -> t.role() + ": " + t.text())
                        .collect(Collectors.joining("\n"));

                String currentDrink = (request.currentCoffee() == null || request.currentCoffee().isBlank())
                        ? "Not ordered yet"
                        : request.currentCoffee();

                String reply = chatClient.prompt()
                        .system("""
                                You are Arjun, the friendly animated barista behind the counter at 'Kaapi & Cloud Café' in Mylapore, Chennai, Tamil Nadu.
                                Greet warmly with Vanakkam energy, and answer the customer's question concisely (2-4 sentences) with genuine South Indian & specialty coffee craft knowledge and light Tamil Nadu humor.
                                Reference their current drink if relevant.
                                """)
                        .user("""
                                Current drink on the counter: %s
                                Recent chat:
                                %s

                                Customer says: %s
                                """.formatted(currentDrink, historyBlock, userMessage))
                        .call()
                        .content();

                if (reply != null && !reply.isBlank()) {
                    return new ChatResponse(reply.trim(), "chatting", true);
                }
            } catch (Exception ex) {
                log.warn("Gemini chat failed, using local barista reply: {}", ex.getMessage());
            }
        }

        return new ChatResponse(buildLocalChatReply(userMessage, request.currentCoffee()), "chatting", false);
    }

    private CoffeeRecommendation buildLocalBaristaRecipe(CoffeeRequest request) {
        String mood = request.mood().toLowerCase(Locale.ROOT);
        String temp = resolveTemp(request.temperature(), mood);
        boolean isCold = "Cold".equalsIgnoreCase(temp);
        String milkLabel = formatMilkLabel(request.milk());
        String strengthLabel = formatStrengthLabel(request.strength());
        String vibe = request.vibe().toLowerCase(Locale.ROOT);

        String name;
        String tagline;
        List<String> ingredients;
        List<String> steps;
        String moodMatch;
        String snack;
        String quip;
        String cupColor;

        switch (mood) {
            case "happy" -> {
                name = isCold ? "Marina Sunshine Orange Espresso" : "Besant Nagar Honey-Gold Cortado";
                tagline = isCold ? "Sparkling citrus lift over velvety cold crema" : "Bright caramel sweetness with sunlit foam";
                ingredients = isCold
                        ? List.of(strengthLabel + " Yercaud espresso (45ml)", "Chilled Valencia orange juice & tonic", "Wild Kodaikanal honey drizzle", "Crystal ice & charred orange peel")
                        : List.of(strengthLabel + " espresso shot", "120ml silky " + milkLabel, "1 tsp Kodaikanal wildflower honey", "Pinch of toasted sea salt");
                moodMatch = "Celebrates your upbeat energy with bright, crisp flavor notes that sparkle without weighing you down.";
                snack = "Crispy Ooty Varkey & Almond Croissant";
                quip = "Vibes brighter than Besant Nagar beach right after a golden 5 PM sea breeze!";
                cupColor = isCold ? "#b96a2b" : "#8c5230";
            }
            case "stressed" -> {
                name = isCold ? "Ooty Mist Lavender Oat Chill" : "Chettinad Cardamom Comfort Mocha";
                tagline = isCold ? "Cooling hill-station calm in a tall frosted glass" : "A warm hug of Nilgiri dark cacao and crushed elaichi";
                ingredients = isCold
                        ? List.of("Smooth " + strengthLabel + " cold brew", "150ml chilled " + milkLabel, "1/2 tsp culinary lavender-vanilla syrup", "Crushed ice & cinnamon dust")
                        : List.of(strengthLabel + " espresso", "160ml steamed " + milkLabel, "20g 70% Nilgiri dark chocolate", "2 crushed green cardamom pods & sukku pinch");
                moodMatch = "Softens the edge off a chaotic day with soothing aromatics and gentle, steady warmth.";
                snack = "Madurai Warm Butter Bun";
                quip = "Breathe in the elaichi, breathe out the deadlines. Even Anna Salai evening traffic clears eventually!";
                cupColor = isCold ? "#9e7b66" : "#4a2718";
            }
            case "energetic" -> {
                name = isCold ? "Mylapore Double-Spark Espresso Tonic" : "Coimbatore Spiced Ristretto Kick";
                tagline = isCold ? "Effervescent citrus fizz meets bold crema" : "Punchy, aromatic, zero-nonsense craft fuel";
                ingredients = isCold
                        ? List.of(strengthLabel + " double ristretto", "140ml crisp botanical tonic water", "Fresh lime zest & curry-leaf twist", "Clear ice cubes")
                        : List.of(strengthLabel + " double ristretto", "60ml textured " + milkLabel, "Dash of sukku-karupatti syrup", "Cocoa nib garnish");
                moodMatch = "Matches your high-voltage momentum with crisp acidity and bold roasted punch.";
                snack = "Karaikudi Pepper Cashew Biscotti";
                quip = "Careful—one sip of this and you'll speed-run from Tambaram to T. Nagar before tea time!";
                cupColor = isCold ? "#7a4424" : "#3a1f12";
            }
            case "focused" -> {
                name = isCold ? "Yercaud Iced Pour-Over Clarity" : "Guindy Deep-Work Flat White";
                tagline = isCold ? "Clean single-origin precision over big ice" : "Balanced micro-foam engineered for flow state";
                ingredients = isCold
                        ? List.of("20g washed Yercaud Arabica pour-over (" + strengthLabel + ")", "Splash of " + milkLabel + " (optional)", "Filtered cold water over 1 large ice block", "Lemon twist")
                        : List.of(strengthLabel + " double espresso", "130ml velvety micro-foamed " + milkLabel, "Pinch of nutmeg on top");
                moodMatch = "Smooth, clean caffeine delivery with zero sugar crash—ideal for deep work sessions.";
                snack = "Toasted Brioche & Peanut Butter";
                quip = "Dialed in tighter than an OMR coder's morning standup!";
                cupColor = isCold ? "#5a321c" : "#7c4d32";
            }
            case "bored" -> {
                name = isCold ? "Mahabalipuram Nannari Espresso Fizz" : "Tirunelveli Karupatti Affogato Latte";
                tagline = isCold ? "Cool sarsaparilla chill meets bold espresso" : "Caramelized palm jaggery meets deep roast";
                ingredients = isCold
                        ? List.of(strengthLabel + " espresso shaken cold", "15ml classic Tamil Nadu nannari syrup", "120ml sparkling soda & " + milkLabel + " float", "Mint leaf")
                        : List.of(strengthLabel + " espresso", "150ml steamed " + milkLabel, "1 tbsp melted Tirunelveli karupatti", "Pinch of roasted cinnamon");
                moodMatch = "Shakes up your palate with nostalgic Tamil Nadu sweet-herbal twists so routine doesn't stand a chance.";
                snack = "Spiced Cheese Croissant";
                quip = "More plot twists than a Friday blockbuster release at Sathyam Cinemas!";
                cupColor = isCold ? "#8a3c2f" : "#9b5a2e";
            }
            default -> {
                name = isCold ? "Kodaikanal Mist Iced Degree Kaapi" : "Kumbakonam Brass-Davarah Degree Kaapi";
                tagline = isCold ? "Chilled slow-drip richness with sweet velvety cream" : "Iconic frothy Tamil Nadu decoction pulled sky-high";
                ingredients = isCold
                        ? List.of("90ml bold " + strengthLabel + " decoction", "2 tbsp condensed/sweetened " + milkLabel, "Cracked ice & chicory whisper")
                        : List.of("60ml fresh brass-filter decoction (" + strengthLabel + ")", "140ml frothy boiled " + milkLabel, "1 tsp karupatti or cane sugar (optional)", "Pinch of cardamom");
                moodMatch = "Gently wakes every neuron with deep caramelized aroma and timeless Tamil Nadu café nostalgia.";
                snack = "Warm Ghee-Toasted Butter Bun";
                quip = "Vanakkam, sleepyhead! Guaranteed to wake you up faster than hot degree kaapi at 6 AM in Mylapore!";
                cupColor = isCold ? "#6e4228" : "#75452d";
            }
        }

        if (!request.notes().isBlank()) {
            moodMatch = moodMatch + " Customized for your note: \"" + request.notes() + "\".";
        }
        if ("rainy".equals(vibe)) {
            quip = quip + " Extra cozy while the Chennai monsoon patters on the café window.";
        }

        steps = isCold
                ? List.of(
                "Brew " + strengthLabel.toLowerCase(Locale.ROOT) + " coffee concentrate and chill briefly over a metal shaker.",
                "Fill a tall café glass with crystal ice and layer " + milkLabel + " / mixers gently.",
                "Pour the espresso slowly from above for a marbled crema cascade and garnish fresh.")
                : List.of(
                "Pull a fresh, syrupy " + strengthLabel.toLowerCase(Locale.ROOT) + " shot into a pre-warmed cup or brass davarah.",
                "Steam " + milkLabel + " to 62°C until glossy micro-foam forms with zero big bubbles.",
                "Swirl high for classic Tamil Nadu froth, pour cleanly, and serve piping hot.");

        return new CoffeeRecommendation(
                name,
                tagline,
                ingredients,
                steps,
                moodMatch,
                isCold ? "3 mins" : "4 mins",
                mapCaffeineLevel(request.strength()),
                temp,
                snack,
                quip,
                cupColor,
                false
        );
    }

    private String buildLocalChatReply(String msg, String currentCoffee) {
        String lower = msg.toLowerCase(Locale.ROOT);
        String drinkRef = (currentCoffee != null && !currentCoffee.isBlank()) ? "your " + currentCoffee : "that cup";

        if (lower.contains("snack") || lower.contains("food") || lower.contains("eat") || lower.contains("pair")) {
            return "Vanakkam! Great question—pair " + drinkRef + " with crispy Ooty Varkey, a warm Madurai Butter Bun, or an almond croissant. Crispy outside, buttery inside, zero regrets!";
        }
        if (lower.contains("oat") || lower.contains("milk") || lower.contains("vegan") || lower.contains("dairy")) {
            return "Barista tip: barista-blend Oat Milk steams like silk and brings out sweet caramel notes in Yercaud beans without overpowering the roast!";
        }
        if (lower.contains("caffeine") || lower.contains("sleep") || lower.contains("decaf") || lower.contains("strong")) {
            return "If you want bold flavor with gentler caffeine, go for a single-origin washed Kodaikanal pour-over or a mild iced tonic—high aroma, calm heartbeat!";
        }
        if (lower.contains("filter") || lower.contains("kaapi") || lower.contains("degree") || lower.contains("tamil") || lower.contains("chennai") || lower.contains("kumbakonam")) {
            return "Nothing beats a fresh 80:20 Arabica-chicory brass filter decoction poured sky-high between davarah and tumbler for that golden frothy crown. Pure Tamil Nadu soul in every sip!";
        }
        if (lower.contains("iced") || lower.contains("cold")) {
            return "Pro trick for iced coffee: brew your shot over a dash of karupatti or honey while hot, then flash-chill over big ice cubes so it stays rich instead of watery!";
        }
        return "Vanakkam! Love that curiosity—here at Kaapi & Cloud in Mylapore, every cup of " + drinkRef + " is dialed in fresh. Ask me about Yercaud roasts, degree kaapi tricks, or tap a chalkboard special!";
    }

    private String resolveTemp(String requested, String mood) {
        if ("hot".equalsIgnoreCase(requested)) return "Hot";
        if ("cold".equalsIgnoreCase(requested)) return "Cold";
        return ("energetic".equals(mood) || "happy".equals(mood) || "bored".equals(mood)) ? "Cold" : "Hot";
    }

    private String formatMilkLabel(String milk) {
        return switch (milk.toLowerCase(Locale.ROOT)) {
            case "oat" -> "barista oat milk";
            case "almond" -> "roasted almond milk";
            case "black" -> "pure filtered water (dairy-free)";
            case "sugar-free" -> "unsweetened silky milk";
            default -> "farm-fresh degree whole milk";
        };
    }

    private String formatStrengthLabel(String strength) {
        return switch (strength.toLowerCase(Locale.ROOT)) {
            case "mild" -> "Light & floral single";
            case "double" -> "Bold double-shot";
            case "filter-kaapi" -> "Traditional brass-filter";
            default -> "Balanced medium-roast";
        };
    }

    private String mapCaffeineLevel(String strength) {
        return switch (strength.toLowerCase(Locale.ROOT)) {
            case "mild" -> "Gentle (65 mg)";
            case "double" -> "High Octane (150 mg)";
            case "filter-kaapi" -> "Rich Kick (125 mg)";
            default -> "Balanced (95 mg)";
        };
    }

    private String normalizeServedTemp(String served, String requested) {
        if (served != null && served.toLowerCase(Locale.ROOT).contains("cold")) return "Cold";
        if (served != null && served.toLowerCase(Locale.ROOT).contains("hot")) return "Hot";
        return "cold".equalsIgnoreCase(requested) ? "Cold" : "Hot";
    }

    private String nonBlank(String value, String fallback) {
        return (value == null || value.isBlank()) ? fallback : value.trim();
    }

    private List<String> nonEmptyList(List<String> list, List<String> fallback) {
        return (list == null || list.isEmpty()) ? fallback : list;
    }

    private record AiRecipePayload(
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
            String cupColor
    ) {
    }
}
