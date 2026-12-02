package com.tarang.elite.data.content

/**
 * Release notes and the in-app guide. Plain text, kept in code so they ship with the APK.
 * Add a new [Release] at the TOP of [releases] with every version bump.
 */
data class Release(val version: String, val date: String, val title: String, val notes: List<String>)

val releases: List<Release> = listOf(
    Release(
        "4.11.0", "2 Dec 2026", "Cloud backup and online portal",
        listOf(
            "Settings → Cloud backup & portal: create an account and your data backs up automatically.",
            "Backs up a couple of minutes after you leave the app and every 6 hours; only changes upload.",
            "Restore everything onto a new or reset phone in one tap.",
            "Online portal: overview, food diary, training, body composition and mood on any computer.",
        ),
    ),
    Release(
        "4.10.1", "2 Dec 2026", "Now just Elite",
        listOf("The app is renamed Elite on your home screen and throughout. Your data and settings are unchanged."),
    ),
    Release(
        "4.10.0", "2 Dec 2026", "Help, tour and what's new",
        listOf(
            "Settings now has Help & updates: this version history, a replayable welcome tour and a how-to guide.",
            "A short welcome tour shows the first time you open the app.",
            "After each future update, a 'What's new' card appears once on Today.",
        ),
    ),
    Release(
        "4.9.1", "2 Dec 2026", "Shortcuts on Today",
        listOf("The six shortcut tiles now sit at the top of Today, visible without scrolling."),
    ),
    Release(
        "4.9.0", "2 Dec 2026", "Voice meals and a calmer welcome",
        listOf(
            "Speak a meal in Fuel: tap Speak or the mic, say what you ate, check the words, then Estimate.",
            "The welcome screen unfolds slowly and stays about nine seconds.",
            "Shortcut tiles: Add food, Speak a meal, +250 ml water, Train, Breathe, Ask coach.",
        ),
    ),
    Release(
        "4.8.0", "1 Dec 2026", "Smarter outdoor weather",
        listOf(
            "Best-time-outside now weighs rain, temperature, wind, UV and daylight.",
            "Sunrise and sunset times, plus an adjustable session length for the best window.",
        ),
    ),
    Release(
        "4.7.0", "1 Dec 2026", "Welcome, breathing and charts",
        listOf(
            "Welcome screen with a daily message.",
            "Six breathing patterns in Mind.",
            "Charts gained proper axes; hourly weather; bolder navigation.",
            "Calmer feedback messages when you log things.",
        ),
    ),
    Release(
        "4.6.0", "1 Dec 2026", "Settings and smart water",
        listOf(
            "New Settings screen (gear icon on Today).",
            "Smart water target that rises on training days.",
            "Streak explainer with one-day forgiveness; new nav icons and colour polish.",
        ),
    ),
    Release(
        "4.5.0", "29 Nov 2026", "Coach memory",
        listOf(
            "The AI coach remembers context between chats and sees a fuller picture of your day.",
            "4.5.1: one-tap pack portions (whole, half, quarter) for scanned products.",
        ),
    ),
    Release(
        "4.4.0", "29 Nov 2026", "AI coach and AI food logging",
        listOf(
            "AI coach with your API key encrypted on the phone.",
            "Log food by describing it or taking a photo; home Gujarati dishes built in.",
            "4.4.1: steps and calories come from Garmin only, so totals aren't inflated.",
        ),
    ),
    Release(
        "4.3.0", "29 Nov 2026", "Garmin detail",
        listOf("Tap any Garmin metric or workout for a detailed view."),
    ),
    Release(
        "4.2.0", "29 Nov 2026", "Food, profile and supplements",
        listOf(
            "Food logging with barcode scanning and search (Open Food Facts).",
            "Profile questionnaire that calibrates calories and protein.",
            "Supplement tracking. 4.2.1: scanner reads every barcode format.",
        ),
    ),
    Release(
        "4.1.0", "29 Nov 2026", "Reminders",
        listOf("In-app reminders with notifications for workouts, meditation and check-ins."),
    ),
    Release(
        "4.0.0", "29 Nov 2026", "The rebuild",
        listOf(
            "Editable training programme with home and gym options.",
            "Garmin duplicate-activity clean-up and a full redesign.",
        ),
    ),
    Release(
        "3.0.0", "12 Jun 2026", "Native Android",
        listOf("First native Elite build with Health Connect for Garmin data."),
    ),
)

data class GuideTopic(val title: String, val summary: String, val steps: List<String>)

val guideTopics: List<GuideTopic> = listOf(
    GuideTopic(
        "Shortcuts", "One tap to the things you do most",
        listOf(
            "The tiles on the welcome screen and at the top of Today do the same things.",
            "Add food opens search; Speak meal starts listening straight away.",
            "+250 ml logs a glass of water instantly. You stay where you are.",
            "Train, Breathe and Coach jump straight to those screens.",
        ),
    ),
    GuideTopic(
        "Today", "Your daily dashboard",
        listOf(
            "Recovery uses Garmin sleep, resting heart rate and HRV. Tap any number for detail.",
            "Check in with mood, energy and stress. It counts towards your streak.",
            "The session card shows today's planned workout; tap to start it.",
            "Tap the flame to see how the streak works: one missed day is forgiven, two resets it.",
            "The gear icon opens Settings.",
        ),
    ),
    GuideTopic(
        "Logging food", "Five ways to add a meal",
        listOf(
            "Scan: point at a barcode. If it isn't found you can type the details yourself.",
            "Search: one best match is shown first.",
            "Describe: type the meal, e.g. '2 rotli with ghee and a bowl of shaak'.",
            "Speak: tap Speak or the mic and say it. Check any misheard dish names, then Estimate.",
            "Photo: take or pick a picture. The AI suggests 'is it this?' then you choose a portion.",
            "Describe, Speak and Photo need the AI coach key (see AI coach below).",
            "Use the arrows by the Fuel title to view or fix earlier days.",
        ),
    ),
    GuideTopic(
        "Training", "Plan, log and edit workouts",
        listOf(
            "Train shows your weekly programme. Tap a day to edit it or switch home and gym.",
            "Start a workout to log sets and reps as you go.",
            "Garmin sessions sync in automatically; duplicates are merged.",
        ),
    ),
    GuideTopic(
        "Mind", "Breathing and meditation",
        listOf(
            "Choose one of six breathing patterns; the circle paces you.",
            "Tick morning and evening meditation on Today when done.",
        ),
    ),
    GuideTopic(
        "Progress", "Trends over time",
        listOf(
            "Log a body reading after each weigh-in: weight, body fat and muscle mass.",
            "Weight trend and body composition charts show the direction of travel.",
            "Mood over the last 14 days, plus your training log with Garmin sessions.",
            "The coach's assessment highlights what's working and where to focus.",
        ),
    ),
    GuideTopic(
        "AI coach", "Ask anything, any time",
        listOf(
            "Tap Ask on any tab. The coach sees a summary of that screen and your day.",
            "First time: tap the key icon in the coach and paste your Anthropic API key. It's encrypted on the phone.",
            "If the key ever stops working, replace it from the same key icon.",
        ),
    ),
    GuideTopic(
        "Garmin and Health Connect", "Getting your watch data in",
        listOf(
            "In the Garmin Connect app, turn on Health Connect syncing.",
            "On Today, grant Elite read access when asked.",
            "Data refreshes each time you open the app and in the background.",
        ),
    ),
    GuideTopic(
        "Cloud backup and portal", "Keep your data safe and see it on a computer",
        listOf(
            "Settings → Cloud backup & portal. Enter an email and a password (8+ characters), then Create account.",
            "Tap the confirmation link Supabase emails you, come back and Sign in.",
            "Backups then run by themselves. 'Back up now' forces one straight away.",
            "On a new phone: install Elite, sign in, and choose Restore when asked.",
            "Open the portal from the same screen and sign in with the same email and password.",
        ),
    ),
    GuideTopic(
        "Updating the app", "Installing a new version",
        listOf(
            "Download TarangElite.apk from the GitHub 'latest' release on the Pixel.",
            "Tap it to install over the current version. Your data stays.",
            "Check 'What's new' in Settings to see what changed.",
        ),
    ),
)
