# ☕ Kaapi & Cloud Café — Coffee Barista (Tamil Nadu Edition)

> **Vanakkam!** Your mood. Your coffee. Powered by Spring Boot, Spring AI, Google Gemini, and an animated real-life Tamil Nadu coffee shop.

---

## 🎯 Project Overview

**Coffee Barista (`Kaapi & Cloud Café`)** is a hands-on Spring AI + Spring Boot application that brings a cozy Mylapore, Chennai coffee bar to life in your browser.

When you enter the app, frosted café doors swing open into an animated interior featuring **Barista Arjun**, a copper espresso machine, a grinder, swaying Edison lamps, an interactive wall chalkboard, and a window that toggles between **Sunlit Morning** and **Rainy Chennai Evening**.

---

## ✨ Features

### 1. Real-Life Animated Coffee Shop & Barista
- **Café Entrance Doors**: Animated 3D double glass doors welcome you into the shop on load.
- **Animated Coffee Maker ("Arjun")**: Breathes, blinks, waves when idle, and steps through choreographed states (`grinding` → `brewing` → `pouring` → `serving` → `chatting`) synced with your order.
- **Dynamic Counter Cup**: Serves either a steaming ceramic latte mug or an iced glass with bobbing ice cubes and a straw, tinted to your drink's color.
- **Atmosphere & Web Audio Ambience**: Toggle **Sunlit Morning / Rainy Evening** window lighting and optional synthesized **Café Sound** (gentle rain/café murmur + serve chime, zero external audio files).

### 2. Custom Craft Ordering & Kraft Order Tickets (`POST /coffee/brew`)
- Customize **Mood** (`sleepy`, `happy`, `stressed`, `bored`, `energetic`, `focused`), **Temperature** (`any`, `hot`, `cold`), **Roast & Strength** (`balanced`, `mild`, `double`, `filter-kaapi`), **Milk & Dietary** (`whole`, `oat`, `almond`, `black`, `sugar-free`), **Café Vibe**, and **Custom Craving Notes**.
- Uses Spring AI's `ChatClient` `.entity(...)` structured output with Google Gemini when `GOOGLE_API_KEY` is configured, and gracefully falls back to curated Tamil Nadu house recipes when running offline or without an API key.
- Prints a structured **Kraft Order Ticket** with ingredients, barista method steps, caffeine level, brew time, Tamil Nadu snack pairing, and Arjun's quip.

### 3. Live Barista Counter Chat — "Ask Arjun" (`POST /coffee/chat`)
- Chat with Arjun across the counter about Yercaud/Kodaikanal beans, Kumbakonam Degree Kaapi tips, milk textures, or snack pairings, with context awareness of the drink currently on your counter.

### 4. Chalkboard Specials, Favorites & Order History (`GET /coffee/menu`)
- Clickable Tamil Nadu specials on both the SVG wall chalkboard and the **Chalkboard Menu** tab (*Mylapore Iced Filter Tonic*, *Kodaikanal Cinnamon Cortado*, *Madurai Jigarthanda Cold Brew*, *Kumbakonam Degree Kaapi*, *Marina Sunset Espresso Fizz*, *Chettinad Spiced Mocha*).
- **Favorites & History** persisted in browser `localStorage` so you can save drinks and re-serve past orders with one click.

---

## 🧠 Application Architecture

```text
   CUSTOMER AT THE COUNTER
  (Mood, Roast, Milk, Chat)
             │
             ▼
         FRONTEND
 HTML + CSS Animations + JS + SVG
             │
             ▼
        SPRING BOOT
   CoffeeController (REST API)
             │
             ▼
       BaristaService
  Spring AI ChatClient (Gemini)
  + Tamil Nadu House Fallback
             │
             ▼
   STRUCTURED RECIPE / CHAT
   & LIVE BARISTA ANIMATION
```

---

## 🛠️ Technology Stack

| Technology | Version / Purpose |
| :--- | :--- |
| **Java** | 21 |
| **Spring Boot** | 4.2.0 (`spring-boot-starter-webmvc`) |
| **Spring AI** | 2.0.0 (`spring-ai-starter-model-google-genai`) |
| **Google Gemini** | `gemini-3.5-flash-lite` |
| **Maven** | Wrapper included (`mvnw` / `mvnw.cmd`) |
| **Frontend** | HTML5, CSS3 Keyframes, Vanilla JS, Inline SVG, Web Audio API |
| **Testing** | JUnit 5 + Spring Boot MockMvc (`spring-boot-starter-webmvc-test`) |

---

## 🔌 REST API Endpoints

| Method | Endpoint | Description |
| :--- | :--- | :--- |
| `GET` | `/coffee?mood=sleepy&temperature=any` | Plain-text coffee recommendation (backward-compatible endpoint) |
| `POST` | `/coffee/brew` | Accepts `CoffeeRequest` JSON and returns structured `CoffeeRecommendation` JSON |
| `POST` | `/coffee/chat` | Accepts `ChatRequest` JSON (`message`, `currentCoffee`, `history`) and returns `ChatResponse` |
| `GET` | `/coffee/menu` | Returns the 6 Tamil Nadu chalkboard `MenuSpecial` items |
| `GET` | `/coffee/status` | Returns café info and whether live Gemini AI (`aiConnected`) is enabled |

---

## 🚀 Getting Started

### Prerequisites
- **Java JDK 21** (or newer)
- **Google Gemini API Key** *(optional — the app runs in House Craft Mode even without a key!)*

### Step 1 — (Optional) Configure Your Gemini API Key

Get a free API key from **Google AI Studio**, then set it in your terminal before starting:

**Windows (PowerShell)**
```powershell
$env:GOOGLE_API_KEY="YOUR_GEMINI_API_KEY"
```

**macOS / Linux**
```bash
export GOOGLE_API_KEY="YOUR_GEMINI_API_KEY"
```

> **Note:** Never hardcode your API key in `src/main/resources/application.properties`. If `GOOGLE_API_KEY` is not set, `application.properties` defaults to `demo-key-placeholder` and `BaristaService` automatically runs in **House Craft Mode** without errors.

### Step 2 — Run the Tests

**Windows (PowerShell)**
```powershell
.\mvnw.cmd test
```

**macOS / Linux**
```bash
./mvnw test
```

### Step 3 — Run the Application

**Windows (PowerShell)**
```powershell
.\mvnw.cmd spring-boot:run
```

**macOS / Linux**
```bash
./mvnw spring-boot:run
```

Or run the packaged JAR after `.\mvnw.cmd package`:
```powershell
java -jar target\coffee-barista-0.0.1-SNAPSHOT.jar
```

### Step 4 — Step Inside the Café
Open your browser and visit:

**http://localhost:8080/**

---

## 📁 Project Structure

```text
coffee-barista/
├── src/
│   ├── main/
│   │   ├── java/com/demo/coffee/
│   │   │   ├── CoffeeBaristaApplication.java
│   │   │   ├── CoffeeController.java
│   │   │   ├── model/
│   │   │   │   ├── ChatRequest.java
│   │   │   │   ├── ChatResponse.java
│   │   │   │   ├── CoffeeRecommendation.java
│   │   │   │   ├── CoffeeRequest.java
│   │   │   │   └── MenuSpecial.java
│   │   │   └── service/
│   │   │       └── BaristaService.java
│   │   └── resources/
│   │       ├── application.properties
│   │       └── static/
│   │           ├── index.html
│   │           ├── css/cafe.css
│   │           └── js/cafe.js
│   └── test/
│       └── java/com/demo/coffee/
│           └── CoffeeBaristaApplicationTests.java
├── pom.xml
├── mvnw
├── mvnw.cmd
└── README.md
```

---

## 🔍 Explore Spring AI in the Code

Open [`BaristaService.java`](src/main/java/com/demo/coffee/service/BaristaService.java) to see how Spring AI's `ChatClient` works:

- **`ChatClient.Builder`**: Builds the `ChatClient` cleanly via `ObjectProvider<ChatClient.Builder>`.
- **`.system(...)` & `.user(...)`**: Shapes Barista Arjun's Tamil Nadu persona and passes dynamic customer inputs.
- **`.call().entity(AiRecipePayload.class)`**: Requests structured JSON directly mapped into a Java `record` for the Kraft Order Ticket.
- **`.call().content()`**: Generates conversational replies for the counter chat.

---

**Vanakkam & Happy Brewing! ☕**
