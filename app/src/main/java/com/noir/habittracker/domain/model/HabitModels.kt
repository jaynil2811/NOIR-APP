package com.noir.habittracker.domain.model

import androidx.compose.runtime.Immutable
import java.time.DayOfWeek
import java.time.LocalDate
import java.time.LocalTime
import java.time.YearMonth
import java.time.ZoneId
import java.time.ZonedDateTime
import java.time.format.DateTimeFormatter

enum class HabitCategory(val displayName: String) {
    HEALTH("Health"),
    FITNESS("Fitness"),
    MINDFULNESS("Mindfulness"),
    LEARNING("Learning"),
    PRODUCTIVITY("Productivity"),
    LIFESTYLE("Lifestyle"),
    CUSTOM("Custom");

    companion object {
        fun fromKey(key: String?): HabitCategory =
            entries.firstOrNull { it.name.equals(key, ignoreCase = true) } ?: CUSTOM

        fun isBuiltIn(key: String?): Boolean =
            entries.any { it.name.equals(key, ignoreCase = true) }
    }
}

enum class SeasonEffect(val key: String, val displayName: String) {
    OFF("off", "Off"),
    WINTER("winter", "Winter"),
    SUMMER("summer", "Summer"),
    RAIN("rain", "Rain"),
    AUTUMN("autumn", "Autumn");

    companion object {
        fun fromKey(key: String?): SeasonEffect =
            entries.firstOrNull { it.key.equals(key, ignoreCase = true) } ?: currentIndiaSeason()
    }
}

/** Returns India's current meteorological season based on Asia/Kolkata date. */
fun currentIndiaSeason(date: LocalDate = ZonedDateTime.now(ZoneId.of("Asia/Kolkata")).toLocalDate()): SeasonEffect =
    when (date.monthValue) {
        12, 1, 2 -> SeasonEffect.WINTER
        3, 4, 5 -> SeasonEffect.SUMMER
        6, 7, 8, 9 -> SeasonEffect.RAIN
        else -> SeasonEffect.AUTUMN
    }

/** 14 Pinterest-inspired aesthetic card themes for the Home Today square. */
enum class HeroCardTheme(
    val key: String,
    val displayName: String,
    val subtitle: String
) {
    GLASS("glass", "Liquid Glass", "Frosted iOS sheen & soft rim"),
    MATTE_INK("matte_ink", "Matte Ink", "Stealth obsidian & hairline edge"),
    AURORA_MESH("aurora_mesh", "Aurora Mesh", "Diffused multi-tone ambient glow"),
    EDITORIAL("editorial", "Editorial", "Minimal corner ticks & soft light"),
    PRISM_RIM("prism_rim", "Prism Rim", "Iridescent gradient border"),
    BLUEPRINT("blueprint", "Dot Grid", "Clean architectural dot matrix"),
    HORIZON("horizon", "Horizon", "Warm dusk glow along bottom"),
    GLACIER("glacier", "Glacier", "Cool frosted ice highlights"),
    VELVET("velvet", "Velvet", "Muted dusty rose twilight wash"),
    SAGE_MIST("sage_mist", "Sage Mist", "Calm botanical rings & glow"),
    BRUTALIST("brutalist", "Pinstripe", "Subtle diagonal studio lines"),
    STARDUST("stardust", "Midnight", "Quiet starfield over deep indigo"),
    CYBER_HUD("cyber_hud", "Frame", "Minimal corner L-brackets"),
    SMOKED_PEARL("smoked_pearl", "Pearl", "Soft brushed silver sheen");

    companion object {
        fun fromKey(key: String?): HeroCardTheme =
            entries.firstOrNull { it.key.equals(key, ignoreCase = true) } ?: GLASS
    }
}

/** Global region/timezone presets for Clock & timestamps (defaults to India IST). */
enum class ClockRegion(
    val key: String,
    val displayName: String,
    val zoneId: String,
    val shortBadge: String
) {
    INDIA("india", "India", "Asia/Kolkata", "IST"),
    UAE("uae", "UAE", "Asia/Dubai", "GST"),
    SINGAPORE("singapore", "Singapore", "Asia/Singapore", "SGT"),
    UK("uk", "United Kingdom", "Europe/London", "UK"),
    GERMANY("germany", "Germany", "Europe/Berlin", "CET"),
    FRANCE("france", "France", "Europe/Paris", "CET"),
    US_EAST("us_east", "USA (New York)", "America/New_York", "ET"),
    US_CENTRAL("us_central", "USA (Chicago)", "America/Chicago", "CT"),
    US_WEST("us_west", "USA (Los Angeles)", "America/Los_Angeles", "PT"),
    CANADA("canada", "Canada (Toronto)", "America/Toronto", "ET"),
    JAPAN("japan", "Japan", "Asia/Tokyo", "JST"),
    AUSTRALIA("australia", "Australia (Sydney)", "Australia/Sydney", "AET"),
    SAUDI("saudi", "Saudi Arabia", "Asia/Riyadh", "AST"),
    NEPAL("nepal", "Nepal", "Asia/Kathmandu", "NPT"),
    BANGLADESH("bangladesh", "Bangladesh", "Asia/Dhaka", "BST"),
    DEVICE("device", "Device Local", "SYSTEM", "LOC");

    fun resolveZone(): ZoneId = if (zoneId == "SYSTEM") ZoneId.systemDefault() else ZoneId.of(zoneId)

    companion object {
        fun fromKey(key: String?): ClockRegion =
            entries.firstOrNull { it.key.equals(key, ignoreCase = true) } ?: INDIA
    }
}

enum class ProgressRingStyle(
    val key: String,
    val displayName: String,
    val subtitle: String
) {
    HALO("halo", "Halo", "Whisper-thin Oura glow"),
    ECLIPSE("eclipse", "Eclipse", "Gliding rim light over obsidian"),
    TWIN_ARC("twin_arc", "Twin Arc", "Paired concentric glass arcs"),
    BREATH("breath", "Breath", "Calm expanding zen aura"),
    SILK("silk", "Silk", "Liquid gradient sweep"),
    CHRONO("chrono", "Chronograph", "60 precision Swiss watch ticks"),
    STARDUST("stardust", "Stardust", "Delicate twinkling star nodes"),
    GLASS_ORB("glass_orb", "Glass Orb", "Translucent rising liquid sphere");

    companion object {
        fun fromKey(key: String?): ProgressRingStyle =
            entries.firstOrNull { it.key.equals(key, ignoreCase = true) } ?: HALO
    }
}

enum class HeroPresetMode(val key: String, val displayName: String) {
    OFF("off", "Off"),
    SPORTY("sporty", "Sporty"),
    SPECIFIC("specific", "Hero");

    companion object {
        fun fromKey(key: String?): HeroPresetMode =
            entries.firstOrNull { it.key.equals(key, ignoreCase = true) } ?: SPORTY
    }
}

/** Exactly 9 curated Marvel & DC whole-app aesthetic presets. */
enum class HeroThemePreset(
    val key: String,
    val displayName: String,
    val universe: String,
    val tagline: String,
    val accentHex: Long,
    val accentSoftHex: Long,
    val auroraHex: Long,
    val bgHex: Long,
    val onAccentHex: Long,
    val cardTheme: HeroCardTheme,
    val ringStyle: ProgressRingStyle
) {
    IRON_MAN(
        key = "iron_man",
        displayName = "Iron Man",
        universe = "Marvel",
        tagline = "Mark LXXXV · Arc Reactor",
        accentHex = 0xFFFFC857,
        accentSoftHex = 0xFFFF5A5F,
        auroraHex = 0xFFB8292F,
        bgHex = 0xFF0A0404,
        onAccentHex = 0xFF1F0C04,
        cardTheme = HeroCardTheme.CYBER_HUD,
        ringStyle = ProgressRingStyle.CHRONO
    ),
    BATMAN(
        key = "batman",
        displayName = "Batman",
        universe = "DC",
        tagline = "Vengeance",
        accentHex = 0xFFE11D48,
        accentSoftHex = 0xFF94A3B8,
        auroraHex = 0xFF450A0A,
        bgHex = 0xFF030304,
        onAccentHex = 0xFFFFFFFF,
        cardTheme = HeroCardTheme.MATTE_INK,
        ringStyle = ProgressRingStyle.ECLIPSE
    ),
    SUPERMAN(
        key = "superman",
        displayName = "Superman",
        universe = "DC",
        tagline = "Metropolis · Hope",
        accentHex = 0xFF60A5FA,
        accentSoftHex = 0xFFF87171,
        auroraHex = 0xFFDC2626,
        bgHex = 0xFF040710,
        onAccentHex = 0xFF06152B,
        cardTheme = HeroCardTheme.HORIZON,
        ringStyle = ProgressRingStyle.HALO
    ),
    LOKI(
        key = "loki",
        displayName = "Loki",
        universe = "Marvel",
        tagline = "Asgard · Glorious Purpose",
        accentHex = 0xFF34D399,
        accentSoftHex = 0xFFFBBF24,
        auroraHex = 0xFF065F46,
        bgHex = 0xFF030A07,
        onAccentHex = 0xFF041C13,
        cardTheme = HeroCardTheme.SAGE_MIST,
        ringStyle = ProgressRingStyle.SILK
    ),
    VENOM(
        key = "venom",
        displayName = "Venom",
        universe = "Marvel",
        tagline = "Symbiote · Monochrome",
        accentHex = 0xFFF8FAFC,
        accentSoftHex = 0xFF94A3B8,
        auroraHex = 0xFF475569,
        bgHex = 0xFF020203,
        onAccentHex = 0xFF050506,
        cardTheme = HeroCardTheme.BRUTALIST,
        ringStyle = ProgressRingStyle.BREATH
    ),
    THOR(
        key = "thor",
        displayName = "Thor",
        universe = "Marvel",
        tagline = "Stormbreaker · Bifrost",
        accentHex = 0xFF67E8F9,
        accentSoftHex = 0xFFE2E8F0,
        auroraHex = 0xFF2563EB,
        bgHex = 0xFF030711,
        onAccentHex = 0xFF041A21,
        cardTheme = HeroCardTheme.GLACIER,
        ringStyle = ProgressRingStyle.TWIN_ARC
    ),
    DEADPOOL(
        key = "deadpool",
        displayName = "Deadpool",
        universe = "Marvel",
        tagline = "Mercenary · Maximum Effort",
        accentHex = 0xFFF43F5E,
        accentSoftHex = 0xFFE2E8F0,
        auroraHex = 0xFF881337,
        bgHex = 0xFF090406,
        onAccentHex = 0xFF1F0409,
        cardTheme = HeroCardTheme.EDITORIAL,
        ringStyle = ProgressRingStyle.CHRONO
    ),
    CAPTAIN_AMERICA(
        key = "captain_america",
        displayName = "Captain America",
        universe = "Marvel",
        tagline = "Vibranium Shield · Liberty",
        accentHex = 0xFF93C5FD,
        accentSoftHex = 0xFFFCA5A5,
        auroraHex = 0xFF1D4ED8,
        bgHex = 0xFF04070E,
        onAccentHex = 0xFF061529,
        cardTheme = HeroCardTheme.PRISM_RIM,
        ringStyle = ProgressRingStyle.TWIN_ARC
    ),
    BLACK_PANTHER(
        key = "black_panther",
        displayName = "Black Panther",
        universe = "Marvel",
        tagline = "Wakanda",
        accentHex = 0xFFC084FC,
        accentSoftHex = 0xFFE5E7EB,
        auroraHex = 0xFF6B21A8,
        bgHex = 0xFF05030A,
        onAccentHex = 0xFF1A072B,
        cardTheme = HeroCardTheme.STARDUST,
        ringStyle = ProgressRingStyle.STARDUST
    ),
    SPIDER_MAN(
        key = "spider_man",
        displayName = "Spider-Man",
        universe = "Marvel",
        tagline = "Web-Slinger",
        accentHex = 0xFFEF4444,
        accentSoftHex = 0xFF3B82F6,
        auroraHex = 0xFF1E3A8A,
        bgHex = 0xFF07040A,
        onAccentHex = 0xFFFFFFFF,
        cardTheme = HeroCardTheme.AURORA_MESH,
        ringStyle = ProgressRingStyle.TWIN_ARC
    );

    companion object {
        fun fromKey(key: String?): HeroThemePreset =
            entries.firstOrNull { it.key.equals(key, ignoreCase = true) } ?: BATMAN
    }
}

/** 12 dynamic Running animations & Strava-style route map visuals. */
enum class RunVisualStyle(
    val key: String,
    val displayName: String
) {
    STRAVA_MAP("strava_map", "Strava Map"),
    HEAT_LOOP("heat_loop", "Heat Loop"),
    PULSE_WAVE("pulse_wave", "Pulse Wave"),
    STRIDE_BARS("stride_bars", "Stride Bars"),
    GPS_RADAR("gps_radar", "GPS Radar"),
    OVAL_TRACK("oval_track", "Track Loop"),
    ECG_RHYTHM("ecg_rhythm", "Heartbeat"),
    AERO_LINES("aero_lines", "Aero Lines"),
    HORIZON_GRID("horizon_grid", "Sun Trail"),
    SPEED_RINGS("speed_rings", "Gyro Rings"),
    ELEVATION("elevation", "Ridge Line"),
    PURE_ROUTE("pure_route", "Neon Route");

    companion object {
        fun fromKey(key: String?): RunVisualStyle =
            entries.firstOrNull { it.key.equals(key, ignoreCase = true) } ?: STRAVA_MAP
    }
}

/** Run screen color & map style theme: NOIR (default) or authentic Strava Orange UI. */
enum class RunUiTheme(val key: String, val displayName: String) {
    NOIR("noir", "NOIR"),
    STRAVA("strava", "Strava");

    companion object {
        fun fromKey(key: String?): RunUiTheme =
            entries.firstOrNull { it.key.equals(key, ignoreCase = true) } ?: STRAVA
    }
}

/** Controls whether the Run/Walk timer pauses automatically when stationary (default = PAUSE). */
enum class RunTimerOnStop(val key: String, val displayName: String) {
    PAUSE("pause", "Pause"),
    CONTINUE("continue", "Continue");

    companion object {
        fun fromKey(key: String?): RunTimerOnStop =
            entries.firstOrNull { it.key.equals(key, ignoreCase = true) } ?: PAUSE
    }
}

/** Dedicated Run screen readout layout mode. */
enum class RunLayoutMode(val key: String, val displayName: String) {
    FOCUS("focus", "KM Focus"),
    ALL_IN_ONE("all_in_one", "All-In-One");

    companion object {
        fun fromKey(key: String?): RunLayoutMode =
            entries.firstOrNull { it.key.equals(key, ignoreCase = true) } ?: FOCUS
    }
}

enum class AppFontStyle(
    val key: String,
    val displayName: String,
    val subtitle: String
) {
    INTER("inter", "Inter", "SF Pro–style default"),
    PLUS_JAKARTA("plus_jakarta", "Plus Jakarta", "Crisp geometric"),
    DM_SANS("dm_sans", "DM Sans", "Clean minimal"),
    MANROPE("manrope", "Manrope", "Refined modern"),
    OUTFIT("outfit", "Outfit", "Sleek precision"),
    URBANIST("urbanist", "Urbanist", "Swiss modern"),
    SPACE_GROTESK("space_grotesk", "Space Grotesk", "Sharp technical"),
    SORA("sora", "Sora", "Futuristic glass"),
    NUNITO("nunito", "Nunito", "Soft rounded feel"),
    LORA("lora", "Lora", "Editorial serif");

    companion object {
        fun fromKey(key: String?): AppFontStyle =
            entries.firstOrNull { it.key.equals(key, ignoreCase = true) } ?: INTER
    }
}

enum class HomeHeaderMode(val key: String, val displayName: String) {
    TEXT("text", "Text Title"),
    WATCH("watch", "Digital Watch");

    companion object {
        fun fromKey(key: String?): HomeHeaderMode =
            entries.firstOrNull { it.key.equals(key, ignoreCase = true) } ?: TEXT
    }
}

enum class DigitalWatchStyle(
    val key: String,
    val displayName: String,
    val subtitle: String
) {
    MINIMAL("minimal", "Minimal", "Ultra-light time & date"),
    FLIP("flip", "Flip", "Split-flap glass cards"),
    STACKED("stacked", "Stacked", "Vertical StandBy digits"),
    NEON("neon", "Glow", "Luminous accent halo"),
    MONO_LED("mono_led", "Matrix", "Technical pill readout"),
    CAPSULE("capsule", "Capsule", "Glass bezel & live seconds"),
    WIDE_LUX("wide_lux", "Cinema", "Wide cinema digits & line"),
    SECONDS_RING("seconds_ring", "Chrono", "Seconds ring beside time"),
    EDITORIAL("editorial", "Serif", "Refined display editorial"),
    DUAL_TONE("dual_tone", "Split", "White hours & accent mins");

    companion object {
        fun fromKey(key: String?): DigitalWatchStyle =
            entries.firstOrNull { it.key.equals(key, ignoreCase = true) } ?: MINIMAL
    }
}

enum class RunnerGender(val key: String, val displayName: String) {
    MALE("male", "Male"),
    FEMALE("female", "Female");

    companion object {
        fun fromKey(key: String?): RunnerGender =
            entries.firstOrNull { it.key.equals(key, ignoreCase = true) } ?: MALE
    }
}

/**
 * Offline runner profile saved locally in DataStore (editable anytime).
 * Only actual entered weightKg is used in physics-based calorie calculation —
 * name, age & gender never guess or alter distance, pace, or stride.
 */
@Immutable
data class RunnerProfile(
    val name: String = "",
    val age: Int = 25,
    val gender: RunnerGender = RunnerGender.MALE,
    val heightCm: Int = 170,
    val weightKg: Float = 70f,
    val isConfigured: Boolean = false
)

@Immutable
data class KmSplit(
    val kmNumber: Int,
    val splitSeconds: Long
)

enum class RunMode(val key: String, val displayName: String) {
    OUTDOOR("outdoor", "Run"),
    INDOOR("indoor", "Walk");

    companion object {
        fun fromKey(key: String?): RunMode =
            entries.firstOrNull { it.key.equals(key, ignoreCase = true) } ?: OUTDOOR
    }
}

@Immutable
data class RoutePoint(
    val lat: Double,
    val lng: Double
)

@Immutable
data class RunSession(
    val id: Long = 0L,
    val mode: RunMode = RunMode.OUTDOOR,
    val startedAtMillis: Long = System.currentTimeMillis(),
    val durationSeconds: Long = 0L,
    val distanceMeters: Double = 0.0,
    val caloriesKcal: Int = 0,
    val steps: Int = 0,
    val avgPaceSecPerKm: Int = 0,
    val routePoints: List<RoutePoint> = emptyList(),
    val note: String = ""
) {
    val distanceKm: Double get() = distanceMeters / 1000.0
}

enum class HabitFrequency(val displayName: String, val subtitle: String) {
    DAILY("Every day", "Scheduled all 7 days"),
    SPECIFIC_DAYS("Specific days", "Choose weekdays"),
    WEEKLY_TARGET("Weekly target", "Flexible times per week");

    companion object {
        fun fromKey(key: String?): HabitFrequency =
            entries.firstOrNull { it.name.equals(key, ignoreCase = true) } ?: DAILY
    }
}

/** 56 crisp outlined vector icons covering every daily habit category. */
enum class HabitIcon(val key: String, val label: String) {
    // Fitness & Movement (10)
    WORKOUT("workout", "Gym"),
    RUN("run", "Run"),
    WALK("walk", "Walk"),
    BIKE("bike", "Cycle"),
    SWIM("swim", "Swim"),
    HIKE("hike", "Hike"),
    STRETCH("stretch", "Yoga"),
    SPORTS("sports", "Sports"),
    TENNIS("tennis", "Tennis"),
    MARTIAL("martial", "Boxing"),

    // Health & Nutrition (10)
    NUTRITION("nutrition", "Food"),
    WATER("water", "Water"),
    COFFEE("coffee", "Coffee"),
    APPLE("apple", "Clean Eat"),
    SLEEP("sleep", "Sleep"),
    HEART("heart", "Cardio"),
    MEDS("meds", "Vitamins"),
    NO_SMOKE("no_smoke", "Quit"),
    NO_ALCOHOL("no_alcohol", "Sober"),
    SHOWER("shower", "Cold Shower"),

    // Mind & Learning (11)
    BOOK("book", "Read"),
    SCHOOL("school", "Study"),
    CODE("code", "Code"),
    JOURNAL("journal", "Journal"),
    MEDITATE("meditate", "Meditate"),
    BRAIN("brain", "Mind"),
    LANGUAGE("language", "Language"),
    MUSIC("music", "Music"),
    ART("art", "Create"),
    CAMERA("camera", "Photo"),
    HEADPHONES("headphones", "Podcast"),

    // Productivity & Finance (11)
    WORK("work", "Work"),
    TIMER("timer", "Focus"),
    CALENDAR("calendar", "Plan"),
    TARGET("target", "Goal"),
    BOLT("bolt", "Energy"),
    WALLET("wallet", "Budget"),
    SAVINGS("savings", "Save"),
    TRENDING("trending", "Invest"),
    EMAIL("email", "Inbox"),
    CHECKLIST("checklist", "Tasks"),
    LAPTOP("laptop", "Deep Work"),

    // Lifestyle & Daily (14)
    SUN("sun", "Morning"),
    MOON("moon", "Night"),
    NO_PHONE("no_phone", "Detox"),
    HOME("home", "Home"),
    CLEAN("clean", "Tidy"),
    LAUNDRY("laundry", "Wash"),
    COOK("cook", "Cook"),
    PLANT("plant", "Nature"),
    PET("pet", "Pet"),
    CAR("car", "Drive"),
    FLIGHT("flight", "Travel"),
    FAMILY("family", "Family"),
    STAR("star", "Priority"),
    CHECK("check", "Routine"),

    // General & Milestones (24)
    TROPHY("trophy", "Trophy"),
    FIRE("fire", "Flame"),
    MEDAL("medal", "Medal"),
    CROWN("crown", "Best"),
    DIAMOND("diamond", "Value"),
    ROCKET("rocket", "Launch"),
    SHIELD("shield", "Shield"),
    COMPASS("compass", "Explore"),
    HOURGLASS("hourglass", "Patience"),
    FLAG("flag", "Milestone"),
    LIGHTBULB("lightbulb", "Idea"),
    GIFT("gift", "Reward"),
    PUZZLE("puzzle", "Solve"),
    SMILE("smile", "Mood"),
    ANCHOR("anchor", "Steady"),
    HEARING("hearing", "Listen"),
    MIC("mic", "Speak"),
    KEY("key", "Access"),
    BOOKMARK("bookmark", "Save Spot"),
    SPEED("speed", "Pace"),
    SPARKLE("sparkle", "Magic"),
    BUILD("build", "Build"),
    PALETTE("palette", "Design"),
    VOLUNTEER("volunteer", "Kindness");

    companion object {
        fun fromKey(key: String?): HabitIcon =
            entries.firstOrNull { it.key.equals(key, ignoreCase = true) || it.name.equals(key, ignoreCase = true) }
                ?: CHECK
    }
}

fun formatStreakLabel(count: Int, frequency: HabitFrequency): String = when (frequency) {
    HabitFrequency.WEEKLY_TARGET -> if (count == 1) "1 Week" else "$count Weeks"
    else -> if (count == 1) "1 Day" else "$count Days"
}

enum class AccentPalette(
    val key: String,
    val displayName: String,
    val primaryHex: Long,
    val softHex: Long,
    val onAccentHex: Long
) {
    MINT("mint", "Mint", 0xFFB7F7C2, 0xFF8DE5A5, 0xFF07190C),
    EMERALD("emerald", "Emerald", 0xFF6EE7B7, 0xFF34D399, 0xFF041D14),
    TEAL("teal", "Teal", 0xFF5EEAD4, 0xFF2DD4BF, 0xFF041F1C),
    CYAN("cyan", "Cyan", 0xFF67E8F9, 0xFF22D3EE, 0xFF041E24),
    GLACIER("glacier", "Ice", 0xFFAEE2FF, 0xFF7FC4ED, 0xFF061621),
    SKY("sky", "Sky", 0xFF7DB8FF, 0xFF4B9BFF, 0xFF051326),
    COBALT("cobalt", "Cobalt", 0xFF818CF8, 0xFF6366F1, 0xFF0D0E2B),
    LAVENDER("lavender", "Iris", 0xFFD4C4FF, 0xFFB59CF2, 0xFF140C24),
    VIOLET("violet", "Violet", 0xFFC084FC, 0xFFA855F7, 0xFF1B092B),
    ORCHID("orchid", "Orchid", 0xFFE879F9, 0xFFD946EF, 0xFF26062B),
    ROSE("rose", "Rose", 0xFFFF8FAB, 0xFFFB6F92, 0xFF290711),
    CRIMSON("crimson", "Coral Red", 0xFFFF6B6B, 0xFFEF4444, 0xFF2A0606),
    CORAL("coral", "Coral", 0xFFFFA088, 0xFFFF7F66, 0xFF290D06),
    AMBER("amber", "Amber", 0xFFFDBA74, 0xFFFB923C, 0xFF261203),
    CHAMPAGNE("champagne", "Gold", 0xFFF3D9A4, 0xFFE2BE78, 0xFF1A1305),
    CITRUS("citrus", "Lime", 0xFFE9F48E, 0xFFD3E45B, 0xFF1B1F04),
    SLATE("slate", "Silver", 0xFFCBD5E1, 0xFF94A3B8, 0xFF0F172A),
    PEARL("pearl", "Pearl", 0xFFF0F0F2, 0xFFC7C7CC, 0xFF0D0D0F);

    companion object {
        fun fromKey(key: String?): AccentPalette =
            entries.firstOrNull { it.key.equals(key, ignoreCase = true) } ?: MINT
    }
}

enum class NoirSurfaceTheme(val key: String, val displayName: String, val description: String) {
    AMOLED("amoled", "Black", "True #050505 AMOLED"),
    OBSIDIAN("obsidian", "Obsidian", "Soft dark charcoal");

    companion object {
        fun fromKey(key: String?): NoirSurfaceTheme =
            entries.firstOrNull { it.key.equals(key, ignoreCase = true) } ?: AMOLED
    }
}

val HabitColorOptions: List<Long> = listOf(
    0xFFB7F7C2, // Mint
    0xFF8DE5A5, // Sage
    0xFFAEE2FF, // Ice
    0xFF9AC5FF, // Sky
    0xFFD4C4FF, // Iris
    0xFFF3C879, // Gold
    0xFFFFB4A2, // Coral
    0xFFFF8C94, // Rose
    0xFFE5E5EA  // Silver
)

object WeekdayMask {
    const val ALL_DAYS: Int = 0b1111111

    fun bitFor(day: DayOfWeek): Int = 1 shl (day.value - 1)

    fun toMask(days: Set<DayOfWeek>): Int {
        if (days.isEmpty()) return ALL_DAYS
        var mask = 0
        for (day in days) {
            mask = mask or bitFor(day)
        }
        return mask
    }

    fun fromMask(mask: Int): Set<DayOfWeek> {
        val result = linkedSetOf<DayOfWeek>()
        for (day in DayOfWeek.entries) {
            if ((mask and bitFor(day)) != 0) {
                result.add(day)
            }
        }
        return if (result.isEmpty()) DayOfWeek.entries.toSet() else result
    }

    fun contains(mask: Int, day: DayOfWeek): Boolean = (mask and bitFor(day)) != 0

    fun formatShort(mask: Int): String {
        val days = fromMask(mask)
        if (days.size == 7) return "Every day"
        if (days == setOf(
                DayOfWeek.MONDAY,
                DayOfWeek.TUESDAY,
                DayOfWeek.WEDNESDAY,
                DayOfWeek.THURSDAY,
                DayOfWeek.FRIDAY
            )
        ) return "Weekdays"
        if (days == setOf(DayOfWeek.SATURDAY, DayOfWeek.SUNDAY)) return "Weekends"
        val shortNames = mapOf(
            DayOfWeek.MONDAY to "Mon",
            DayOfWeek.TUESDAY to "Tue",
            DayOfWeek.WEDNESDAY to "Wed",
            DayOfWeek.THURSDAY to "Thu",
            DayOfWeek.FRIDAY to "Fri",
            DayOfWeek.SATURDAY to "Sat",
            DayOfWeek.SUNDAY to "Sun"
        )
        return days.sortedBy { it.value }.joinToString(", ") { shortNames[it] ?: "" }
    }
}

@Immutable
data class Habit(
    val id: Long = 0L,
    val name: String,
    val description: String = "",
    val note: String = "",
    val icon: HabitIcon = HabitIcon.CHECK,
    val emoji: String? = null,
    val category: HabitCategory = HabitCategory.LIFESTYLE,
    val customCategory: String? = null,
    val colorHex: Long = 0xFFB7F7C2,
    val frequency: HabitFrequency = HabitFrequency.DAILY,
    val weekdaysMask: Int = WeekdayMask.ALL_DAYS,
    val weeklyTarget: Int = 7,
    val dailyTargetCount: Int = 1,
    val reminderEnabled: Boolean = false,
    val reminderHour: Int = 9,
    val reminderMinute: Int = 0,
    val archived: Boolean = false,
    val sortOrder: Int = 0,
    val createdAtEpochDay: Long = LocalDate.now().toEpochDay(),
    val endDateEpochDay: Long? = null,
    val updatedAtMillis: Long = System.currentTimeMillis()
) {
    val displayCategory: String
        get() = customCategory?.takeIf { it.isNotBlank() } ?: category.displayName

    val categoryStorageKey: String
        get() = customCategory?.takeIf { it.isNotBlank() } ?: category.name

    val reminderTime: LocalTime
        get() = LocalTime.of(reminderHour.coerceIn(0, 23), reminderMinute.coerceIn(0, 59))

    val scheduleSummary: String
        get() = when (frequency) {
            HabitFrequency.DAILY -> "Every day"
            HabitFrequency.SPECIFIC_DAYS -> WeekdayMask.formatShort(weekdaysMask)
            HabitFrequency.WEEKLY_TARGET -> "$weeklyTarget× per week"
        }

    val goalRangeSummary: String?
        get() = endDateEpochDay?.let { end ->
            val fmt = DateTimeFormatter.ofPattern("MMM d")
            "${LocalDate.ofEpochDay(createdAtEpochDay).format(fmt)} – ${LocalDate.ofEpochDay(end).format(fmt)}"
        }
}

@Immutable
data class HabitCompletion(
    val habitId: Long,
    val dateEpochDay: Long,
    val completedAtMillis: Long = System.currentTimeMillis(),
    val note: String = "",
    val count: Int = 1
)

@Immutable
data class QuickNote(
    val id: Long = 0L,
    val title: String,
    val content: String,
    val createdAtMillis: Long = System.currentTimeMillis(),
    val updatedAtMillis: Long = System.currentTimeMillis()
)

@Immutable
data class HabitStats(
    val habitId: Long,
    val currentStreak: Int,
    val longestStreak: Int,
    val totalCompletedDays: Int,
    val completionRate: Float,
    val scheduledDaysCount: Int,
    val missedDaysCount: Int,
    val completedThisWeek: Int,
    val weeklyGoal: Int,
    val lastCompletedEpochDay: Long?
)

@Immutable
data class HabitTodayItem(
    val habit: Habit,
    val isCompletedToday: Boolean,
    val todayNote: String = "",
    val todayCount: Int = 0,
    val stats: HabitStats
)

@Immutable
data class DailyActivityPoint(
    val date: LocalDate,
    val label: String,
    val completedCount: Int,
    val scheduledCount: Int
) {
    val ratio: Float
        get() = if (scheduledCount <= 0) 0f else (completedCount.toFloat() / scheduledCount).coerceIn(0f, 1f)
}

@Immutable
data class HabitInsightRow(
    val habit: Habit,
    val stats: HabitStats
)

@Immutable
data class DateCompletedEntry(
    val habit: Habit,
    val note: String
)

@Immutable
data class InsightsData(
    val totalCompletedAllTime: Int,
    val weeklyCompletionRate: Float,
    val monthlyCompletionRate: Float,
    val currentBestStreak: Int,
    val longestEverStreak: Int,
    val mostConsistentHabit: HabitInsightRow?,
    val weeklySeries: List<DailyActivityPoint>,
    val monthlySeries: List<DailyActivityPoint>,
    val heatmapDays: Map<Long, DailyActivityPoint>,
    val habitRows: List<HabitInsightRow>,
    val activeMonth: YearMonth
)

@Immutable
data class UserPreferences(
    val surfaceTheme: NoirSurfaceTheme = NoirSurfaceTheme.AMOLED,
    val accentPalette: AccentPalette = AccentPalette.MINT,
    val hapticFeedbackEnabled: Boolean = true,
    val soundsEnabled: Boolean = true,
    val remindersGlobalEnabled: Boolean = true,
    val seededInitialData: Boolean = false,
    val homeTitle: String = "My Day",
    val seasonEffect: SeasonEffect = currentIndiaSeason(),
    val progressRingStyle: ProgressRingStyle = ProgressRingStyle.HALO,
    val fontStyle: AppFontStyle = AppFontStyle.INTER,
    val homeHeaderMode: HomeHeaderMode = HomeHeaderMode.TEXT,
    val digitalWatchStyle: DigitalWatchStyle = DigitalWatchStyle.MINIMAL,
    val heroCardTheme: HeroCardTheme = HeroCardTheme.GLASS,
    val clockRegion: ClockRegion = ClockRegion.INDIA,
    val heroPresetMode: HeroPresetMode = HeroPresetMode.SPORTY,
    val heroThemePreset: HeroThemePreset = HeroThemePreset.BATMAN,
    // Separate Run App preferences
    val runLayoutMode: RunLayoutMode = RunLayoutMode.FOCUS,
    val runVisualStyle: RunVisualStyle = RunVisualStyle.STRAVA_MAP,
    val runUiTheme: RunUiTheme = RunUiTheme.STRAVA,
    val runTimerOnStop: RunTimerOnStop = RunTimerOnStop.PAUSE,
    val appIconKey: String = "mountain_sun",
    val runnerProfile: RunnerProfile = RunnerProfile(),
    val customBackupFolderUri: String? = null,
    val customBackupFolderLabel: String? = null
) {
    val activeHeroPreset: HeroThemePreset?
        get() = if (heroPresetMode == HeroPresetMode.SPECIFIC) heroThemePreset else null

    val isSportyTheme: Boolean
        get() = heroPresetMode == HeroPresetMode.SPORTY

    val displayBackupLocation: String
        get() = customBackupFolderLabel?.takeIf { it.isNotBlank() } ?: "Download/NOIR/"
}
