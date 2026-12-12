const STATE = {
    mood: "sleepy",
    temperature: "any",
    currentRecipe: null,
    currentRequest: null,
    chatHistory: [],
    favorites: loadStorage("kaapi_favorites", []),
    history: loadStorage("kaapi_history", []),
    isBrewing: false,
    weatherMode: "sunny",
    soundEnabled: false,
    audioCtx: null,
    ambienceNode: null
};

const stageEl = document.getElementById("cafeStage");
const speechTextEl = document.getElementById("baristaSpeechText");

document.addEventListener("DOMContentLoaded", () => {
    initEntranceDoors();
    initChipSelectors();
    checkServerStatus();
    loadChalkboardMenu();
    renderSavedAndHistory();
});

/* ==================== ENTRANCE DOOR ANIMATION ==================== */
function initEntranceDoors() {
    const entrance = document.getElementById("cafeEntrance");
    if (!entrance) return;

    setTimeout(() => {
        entrance.classList.add("opening");
    }, 650);

    setTimeout(() => {
        entrance.classList.add("is-open");
    }, 1850);
}

/* ==================== CHIP SELECTORS ==================== */
function initChipSelectors() {
    bindChipGroup("moodChips", (val) => {
        STATE.mood = val;
    });
    bindChipGroup("tempChips", (val) => {
        STATE.temperature = val;
    });
}

function bindChipGroup(containerId, onSelect) {
    const group = document.getElementById(containerId);
    if (!group) return;
    group.querySelectorAll(".choice-chip").forEach((btn) => {
        btn.addEventListener("click", () => {
            group.querySelectorAll(".choice-chip").forEach((b) => b.classList.remove("selected"));
            btn.classList.add("selected");
            onSelect(btn.dataset.value);
        });
    });
}

function selectChipValue(containerId, value) {
    const group = document.getElementById(containerId);
    if (!group) return;
    group.querySelectorAll(".choice-chip").forEach((btn) => {
        btn.classList.toggle("selected", btn.dataset.value === value);
    });
}

/* ==================== STATUS & CHALKBOARD MENU ==================== */
async function checkServerStatus() {
    const statusText = document.getElementById("aiStatusText");
    try {
        const res = await fetch("/coffee/status");
        if (!res.ok) throw new Error("Status unavailable");
        const data = await res.json();
        statusText.textContent = data.aiConnected
            ? "Gemini AI Barista Live"
            : "House Craft Barista Ready";
    } catch {
        statusText.textContent = "House Craft Barista Ready";
    }
}

async function loadChalkboardMenu() {
    const grid = document.getElementById("chalkboardGrid");
    if (!grid) return;
    try {
        const res = await fetch("/coffee/menu");
        if (!res.ok) throw new Error("Failed to load menu");
        const specials = await res.json();
        grid.innerHTML = "";
        specials.forEach((item) => {
            const card = document.createElement("button");
            card.type = "button";
            card.className = "special-card";
            card.onclick = () => orderSpecial(item);

            const top = document.createElement("div");
            top.className = "special-top";

            const badge = document.createElement("span");
            badge.className = "special-badge";
            badge.textContent = item.badge;

            const price = document.createElement("span");
            price.className = "special-price";
            price.textContent = item.priceTag;

            top.append(badge, price);

            const title = document.createElement("h3");
            title.className = "special-name";
            title.textContent = item.name;

            const desc = document.createElement("p");
            desc.className = "special-desc";
            desc.textContent = item.subtitle;

            card.append(top, title, desc);
            grid.appendChild(card);
        });
    } catch {
        grid.textContent = "Chalkboard specials are being refreshed!";
    }
}

function orderSpecial(special) {
    STATE.mood = special.mood;
    STATE.temperature = special.temperature;
    selectChipValue("moodChips", special.mood);
    selectChipValue("tempChips", special.temperature);
    document.getElementById("strengthSelect").value = special.strength;
    document.getElementById("milkSelect").value = special.milk;
    document.getElementById("vibeSelect").value = special.vibe;
    document.getElementById("notesInput").value = "Inspired by " + special.name;
    if (special.vibe === "rainy") {
        setWeatherMode("rainy");
    } else if (special.vibe === "sunny") {
        setWeatherMode("sunny");
    }
    brewCoffee();
}

/* ==================== BARISTA ANIMATION & BREW FLOW ==================== */
function setBaristaState(stateName, speech) {
    const allStates = ["state-idle", "state-grinding", "state-brewing", "state-pouring", "state-serving", "state-chatting"];
    stageEl.classList.remove(...allStates);
    stageEl.classList.add("state-" + stateName);
    if (speech) {
        speechTextEl.textContent = speech;
    }
}

function updateTimeline(activeStep) {
    const order = ["grinding", "brewing", "pouring", "serving"];
    const activeIdx = order.indexOf(activeStep);
    document.querySelectorAll("#brewTimeline .timeline-step").forEach((el) => {
        const idx = order.indexOf(el.dataset.step);
        el.classList.remove("active", "done");
        if (activeIdx === -1) return;
        if (idx < activeIdx) el.classList.add("done");
        else if (idx === activeIdx) el.classList.add("active");
    });
}

async function brewCoffee() {
    if (STATE.isBrewing) return;
    STATE.isBrewing = true;

    const button = document.getElementById("brewButton");
    button.disabled = true;
    button.textContent = "☕ Arjun is crafting your cup...";

    const payload = {
        mood: STATE.mood,
        temperature: STATE.temperature,
        strength: document.getElementById("strengthSelect").value,
        milk: document.getElementById("milkSelect").value,
        vibe: document.getElementById("vibeSelect").value,
        notes: document.getElementById("notesInput").value.trim()
    };
    STATE.currentRequest = payload;

    const apiPromise = fetch("/coffee/brew", {
        method: "POST",
        headers: { "Content-Type": "application/json" },
        body: JSON.stringify(payload)
    }).then(async (res) => {
        if (!res.ok) throw new Error("Brew failed");
        return res.json();
    });

    try {
        updateTimeline("grinding");
        setBaristaState("grinding", "Grinding fresh Yercaud estate beans just for your mood...");
        await delay(750);

        updateTimeline("brewing");
        setBaristaState("brewing", "Tamping tight and pulling a syrupy golden shot...");
        await delay(900);

        updateTimeline("pouring");
        setBaristaState("pouring", "Texturing silky milk & layering your custom pour...");

        const [recipe] = await Promise.all([apiPromise, delay(850)]);
        STATE.currentRecipe = recipe;

        updateCounterCupVisual(recipe);
        updateTimeline("serving");
        document.querySelector('[data-step="serving"]').classList.add("done");
        setBaristaState("serving", `Order up! Enjoy your ${recipe.name}—fresh off the bar!`);
        playServeChime();

        renderRecipeTicket(recipe);
        recordOrderHistory(recipe, payload);
        renderSavedAndHistory();
    } catch (err) {
        updateTimeline("");
        setBaristaState("idle", "Whoops! Grinder jammed for a second—give that brew button another tap!");
        renderErrorTicket("Could not reach the espresso bar right now. Please try again.");
    } finally {
        button.disabled = false;
        button.textContent = "☕ Order & Watch Barista Brew";
        STATE.isBrewing = false;
    }
}

function updateCounterCupVisual(recipe) {
    const isCold = (recipe.temperatureServed || "").toLowerCase() === "cold";
    const hotEl = document.getElementById("hotCupVisual");
    const coldEl = document.getElementById("coldCupVisual");
    const color = recipe.cupColor || "#75452d";

    if (isCold) {
        hotEl.style.display = "none";
        coldEl.style.display = "block";
        document.getElementById("cupLiquidCold").setAttribute("fill", color);
    } else {
        coldEl.style.display = "none";
        hotEl.style.display = "block";
        document.getElementById("cupLiquidHot").setAttribute("fill", color);
    }
}

/* ==================== RENDER ORDER TICKET ==================== */
function renderRecipeTicket(recipe) {
    const ticket = document.getElementById("recipeTicket");
    ticket.innerHTML = "";

    const top = document.createElement("div");
    top.className = "ticket-top";

    const titleWrap = document.createElement("div");
    const nameEl = document.createElement("h2");
    nameEl.className = "ticket-name";
    nameEl.textContent = recipe.name;

    const taglineEl = document.createElement("p");
    taglineEl.className = "ticket-tagline";
    taglineEl.textContent = recipe.tagline;

    titleWrap.append(nameEl, taglineEl);

    const isFav = STATE.favorites.some((f) => f.name === recipe.name);
    const favBtn = document.createElement("button");
    favBtn.type = "button";
    favBtn.className = "fav-btn" + (isFav ? " saved" : "");
    favBtn.textContent = isFav ? "♥ Saved" : "♡ Save";
    favBtn.onclick = () => toggleFavorite(recipe, favBtn);

    top.append(titleWrap, favBtn);

    const badges = document.createElement("div");
    badges.className = "meta-badges";
    [
        (recipe.temperatureServed === "Cold" ? "🧊 Iced" : "🔥 Hot"),
        `⏱ ${recipe.brewTime}`,
        `⚡ ${recipe.caffeineLevel}`,
        `🥐 Pairs with: ${recipe.pairingSnack}`,
        recipe.aiPowered ? "✨ Gemini Crafted" : "☕ House Recipe"
    ].forEach((label) => {
        const b = document.createElement("span");
        b.className = "meta-badge";
        b.textContent = label;
        badges.appendChild(b);
    });

    const moodTitle = document.createElement("div");
    moodTitle.className = "ticket-section-title";
    moodTitle.textContent = "Why It Fits Your Mood";
    const moodP = document.createElement("p");
    moodP.style.margin = "0";
    moodP.style.fontSize = "14px";
    moodP.style.lineHeight = "1.55";
    moodP.textContent = recipe.moodMatch;

    const ingTitle = document.createElement("div");
    ingTitle.className = "ticket-section-title";
    ingTitle.textContent = "Ingredients";
    const ingList = document.createElement("ul");
    ingList.className = "ticket-list";
    (recipe.ingredients || []).forEach((item) => {
        const li = document.createElement("li");
        li.textContent = item;
        ingList.appendChild(li);
    });

    const stepTitle = document.createElement("div");
    stepTitle.className = "ticket-section-title";
    stepTitle.textContent = "Barista Method";
    const stepList = document.createElement("ol");
    stepList.className = "ticket-list";
    (recipe.steps || []).forEach((s) => {
        const li = document.createElement("li");
        li.textContent = s;
        stepList.appendChild(li);
    });

    const noteBox = document.createElement("div");
    noteBox.className = "barista-note-box";
    const strong = document.createElement("strong");
    strong.textContent = "Arjun says: ";
    const span = document.createElement("span");
    span.textContent = recipe.baristaQuip;
    noteBox.append(strong, span);

    ticket.append(top, badges, moodTitle, moodP, ingTitle, ingList, stepTitle, stepList, noteBox);
}

function renderErrorTicket(msg) {
    const ticket = document.getElementById("recipeTicket");
    ticket.innerHTML = "";
    const p = document.createElement("p");
    p.style.margin = "0";
    p.textContent = msg;
    ticket.appendChild(p);
}

/* ==================== BARISTA CHAT COUNTER ==================== */
function sendQuickChat(text) {
    document.getElementById("chatInput").value = text;
    submitChatMessage(text);
}

function handleChatSubmit(event) {
    event.preventDefault();
    const input = document.getElementById("chatInput");
    const msg = input.value.trim();
    if (!msg) return;
    input.value = "";
    submitChatMessage(msg);
}

async function submitChatMessage(msg) {
    appendChatBubble("user", msg);
    STATE.chatHistory.push({ role: "Customer", text: msg });

    if (!STATE.isBrewing) {
        setBaristaState("chatting", "Hmm, let me think about that over the espresso bar...");
    }

    try {
        const res = await fetch("/coffee/chat", {
            method: "POST",
            headers: { "Content-Type": "application/json" },
            body: JSON.stringify({
                message: msg,
                currentCoffee: STATE.currentRecipe ? STATE.currentRecipe.name : "",
                history: STATE.chatHistory.slice(-6)
            })
        });
        if (!res.ok) throw new Error("Chat error");
        const data = await res.json();
        appendChatBubble("barista", data.reply);
        STATE.chatHistory.push({ role: "Arjun", text: data.reply });

        if (!STATE.isBrewing) {
            setBaristaState("chatting", data.reply.slice(0, 110) + (data.reply.length > 110 ? "…" : ""));
            setTimeout(() => {
                if (!STATE.isBrewing) {
                    setBaristaState("idle");
                }
            }, 3500);
        }
    } catch {
        appendChatBubble("barista", "Sorry friend, the steam wand was loud—say that again?");
        if (!STATE.isBrewing) setBaristaState("idle");
    }
}

function appendChatBubble(sender, text) {
    const feed = document.getElementById("chatFeed");
    const bubble = document.createElement("div");
    bubble.className = "chat-msg " + sender;
    bubble.textContent = text;
    feed.appendChild(bubble);
    feed.scrollTop = feed.scrollHeight;
}

/* ==================== TABS, FAVORITES & HISTORY ==================== */
function switchRightTab(tabName) {
    document.querySelectorAll(".tab-btn").forEach((btn) => {
        btn.classList.toggle("active", btn.dataset.tab === tabName);
    });
    document.querySelectorAll(".tab-pane").forEach((pane) => {
        pane.classList.toggle("active", pane.id === "tab-" + tabName);
    });
}

function toggleFavorite(recipe, btnEl) {
    const idx = STATE.favorites.findIndex((f) => f.name === recipe.name);
    if (idx >= 0) {
        STATE.favorites.splice(idx, 1);
        btnEl.classList.remove("saved");
        btnEl.textContent = "♡ Save";
    } else {
        STATE.favorites.unshift({
            name: recipe.name,
            recipe,
            request: STATE.currentRequest
        });
        STATE.favorites = STATE.favorites.slice(0, 12);
        btnEl.classList.add("saved");
        btnEl.textContent = "♥ Saved";
    }
    saveStorage("kaapi_favorites", STATE.favorites);
    renderSavedAndHistory();
}

function recordOrderHistory(recipe, request) {
    STATE.history.unshift({
        name: recipe.name,
        servedAt: new Date().toLocaleTimeString([], { hour: "2-digit", minute: "2-digit" }),
        recipe,
        request
    });
    STATE.history = STATE.history.slice(0, 10);
    saveStorage("kaapi_history", STATE.history);
}

function renderSavedAndHistory() {
    const container = document.getElementById("savedList");
    if (!container) return;
    container.innerHTML = "";

    if (STATE.favorites.length === 0 && STATE.history.length === 0) {
        const empty = document.createElement("p");
        empty.className = "panel-sub";
        empty.textContent = "No saved drinks or orders yet. Brew a coffee to start your café log!";
        container.appendChild(empty);
        return;
    }

    if (STATE.favorites.length > 0) {
        const header = document.createElement("div");
        header.className = "ticket-section-title";
        header.textContent = "Saved Favorites";
        container.appendChild(header);

        STATE.favorites.forEach((fav) => {
            container.appendChild(buildSavedItemRow(fav.name, fav.recipe.tagline, fav.recipe, fav.request, "♥"));
        });
    }

    if (STATE.history.length > 0) {
        const header = document.createElement("div");
        header.className = "ticket-section-title";
        header.textContent = "Recent Counter Orders";
        container.appendChild(header);

        STATE.history.forEach((item) => {
            container.appendChild(
                buildSavedItemRow(item.name, `Ordered at ${item.servedAt} • ${item.recipe.temperatureServed}`, item.recipe, item.request, "☕")
            );
        });
    }
}

function buildSavedItemRow(title, subtitle, recipe, req, icon) {
    const row = document.createElement("div");
    row.className = "saved-item";

    const info = document.createElement("div");
    const h4 = document.createElement("h4");
    h4.textContent = `${icon} ${title}`;
    const p = document.createElement("p");
    p.textContent = subtitle;
    info.append(h4, p);

    const btn = document.createElement("button");
    btn.type = "button";
    btn.className = "mini-btn";
    btn.textContent = "Serve Again";
    btn.onclick = () => {
        STATE.currentRecipe = recipe;
        STATE.currentRequest = req || STATE.currentRequest;
        updateCounterCupVisual(recipe);
        renderRecipeTicket(recipe);
        setBaristaState("serving", `Coming right up—another fresh ${recipe.name}!`);
        playServeChime();
    };

    row.append(info, btn);
    return row;
}

function clearCafeHistory() {
    STATE.favorites = [];
    STATE.history = [];
    saveStorage("kaapi_favorites", []);
    saveStorage("kaapi_history", []);
    renderSavedAndHistory();
}

/* ==================== WEATHER LIGHTING & AMBIENT SOUND ==================== */
function toggleWeatherMode() {
    setWeatherMode(STATE.weatherMode === "sunny" ? "rainy" : "sunny");
}

function setWeatherMode(mode) {
    STATE.weatherMode = mode;
    const btn = document.getElementById("weatherToggleBtn");
    stageEl.classList.remove("mode-sunny", "mode-rainy");
    stageEl.classList.add("mode-" + mode);

    if (mode === "rainy") {
        btn.textContent = "🌧️ Rainy Evening";
        btn.classList.add("is-active");
        if (!STATE.isBrewing) {
            speechTextEl.textContent = "Chennai rain outside, warm degree kaapi glow inside—perfect filter coffee weather!";
        }
    } else {
        btn.textContent = "☀️ Sunlit Morning";
        btn.classList.remove("is-active");
        if (!STATE.isBrewing) {
            speechTextEl.textContent = "Bright morning sunbeams hitting the counter! Ready for your next cup?";
        }
    }
}

function toggleAmbience() {
    const btn = document.getElementById("soundToggleBtn");
    STATE.soundEnabled = !STATE.soundEnabled;

    if (STATE.soundEnabled) {
        startCafeAmbience();
        btn.textContent = "🔊 Café Sound: On";
        btn.classList.add("is-active");
    } else {
        stopCafeAmbience();
        btn.textContent = "🔈 Café Sound: Off";
        btn.classList.remove("is-active");
    }
}

function startCafeAmbience() {
    try {
        const AudioContext = window.AudioContext || window.webkitAudioContext;
        if (!AudioContext) return;
        if (!STATE.audioCtx) {
            STATE.audioCtx = new AudioContext();
        }
        if (STATE.audioCtx.state === "suspended") {
            STATE.audioCtx.resume();
        }
        if (STATE.ambienceNode) return;

        // Soft filtered brown/pink cafe murmur & rain texture
        const bufferSize = STATE.audioCtx.sampleRate * 2;
        const buffer = STATE.audioCtx.createBuffer(1, bufferSize, STATE.audioCtx.sampleRate);
        const output = buffer.getChannelData(0);
        let lastOut = 0.0;
        for (let i = 0; i < bufferSize; i++) {
            const white = Math.random() * 2 - 1;
            output[i] = (lastOut + 0.02 * white) / 1.02;
            lastOut = output[i];
            output[i] *= 0.28;
        }
        const source = STATE.audioCtx.createBufferSource();
        source.buffer = buffer;
        source.loop = true;

        const filter = STATE.audioCtx.createBiquadFilter();
        filter.type = "lowpass";
        filter.frequency.value = 420;

        const gain = STATE.audioCtx.createGain();
        gain.gain.value = 0.14;

        source.connect(filter);
        filter.connect(gain);
        gain.connect(STATE.audioCtx.destination);
        source.start();
        STATE.ambienceNode = source;
    } catch {
        // Ignore audio errors on restricted environments
    }
}

function stopCafeAmbience() {
    if (STATE.ambienceNode) {
        try {
            STATE.ambienceNode.stop();
        } catch {
            // ignore
        }
        STATE.ambienceNode = null;
    }
}

function playServeChime() {
    if (!STATE.soundEnabled || !STATE.audioCtx) return;
    try {
        const now = STATE.audioCtx.currentTime;
        const osc = STATE.audioCtx.createOscillator();
        const gain = STATE.audioCtx.createGain();
        osc.type = "sine";
        osc.frequency.setValueAtTime(880, now);
        osc.frequency.exponentialRampToValueAtTime(1320, now + 0.14);
        gain.gain.setValueAtTime(0.08, now);
        gain.gain.exponentialRampToValueAtTime(0.001, now + 0.35);
        osc.connect(gain);
        gain.connect(STATE.audioCtx.destination);
        osc.start(now);
        osc.stop(now + 0.36);
    } catch {
        // ignore
    }
}

/* ==================== HELPERS ==================== */
function delay(ms) {
    return new Promise((resolve) => setTimeout(resolve, ms));
}

function loadStorage(key, fallback) {
    try {
        const raw = localStorage.getItem(key);
        return raw ? JSON.parse(raw) : fallback;
    } catch {
        return fallback;
    }
}

function saveStorage(key, value) {
    try {
        localStorage.setItem(key, JSON.stringify(value));
    } catch {
        // ignore storage quota errors
    }
}
