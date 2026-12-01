package com.lyricstage.core.stage

import com.lyricstage.core.lyrics.Matching
import com.lyricstage.core.lyrics.TitleCleaner

/**
 * Special backgrounds for some songs: each a designed, animated scene of the app's own,
 * inspired by a song, its video or its album - never footage, never a person's likeness.
 * Each has its own shader, chosen by name, not by position.
 */
enum class Scene(val label: String) {
    /** A night circuit from behind an F1 car, with start lights and a marshal's flag. */
    RACING("Racing"),
    /** Memphis shapes, a cassette and a neon floor: 80s videos. */
    VHS_80S("80s"),
    /** A banded sun behind neon mountains and a rolling grid. */
    SYNTHWAVE("Synthwave"),
    /** Rain on a window over out-of-focus city lights. */
    RAIN("Rain"),
    /** A snowy village at night. */
    SNOW("Snow"),
    /** A cherry branch shedding blossom. */
    PETALS("Blossom"),
    /** A meadow at dusk with fireflies. */
    FIREFLIES("Fireflies"),
    /** One great cut gem turning on velvet. */
    GEMS("Gems"),
    /** A nebula, a ringed planet, shooting stars. */
    STARFIELD("Space"),
    /** A bonfire in the woods. */
    EMBERS("Bonfire"),
    /** A mirror ball, beams and a lit dance floor. */
    DISCO("Disco"),
    /** A beach at sunset with palms. */
    WAVES("Beach"),
    /** A moonlit graveyard with mist and bats. */
    FOG("Graveyard"),
    /** A flowing field derived from the cover's colours and layout. */
    ALBUM_ART("Album art"),
    /** Pencil on toned paper, redrawn frame by frame ("Take On Me"). */
    SKETCH("Sketch"),
    /** Pavement slabs lighting under each step ("Billie Jean"). */
    TILES("Light-up floor"),
    /** Stepped light boxes in shifting colour ("Hotline Bling"). */
    LIGHTBOX("Lightbox"),
    /** A rock stage: truss, moving heads, a jumping crowd. */
    SPOTLIGHTS("Stage"),
    /** A murmuration over the marsh at sunset. */
    BIRDS("Birds"),
    /** Sunrise over ridges of hills. */
    SUNRAYS("Sunrise"),
    /** A country's flag on a pole: anthems and patriotic songs. */
    FLAG("Flag"),
    /** An aurora in saffron and green over a navy night. */
    INDIA("India"),
    /** "Never Gonna Give You Up": the alley, the coat, the dance, on tape. */
    RICKROLL("Rickroll"),
    /** A cricket ground under lights. */
    CRICKET("Cricket"),
    /** A football stadium under lights. */
    FOOTBALL("Football"),
}

/** How a flag is laid out; the shader reads the ordinal. */
enum class FlagLayout { BANDS_H, BANDS_V, STARS_STRIPES, UNION }

/** The device on a flag; the shader reads the ordinal. */
enum class Emblem { NONE, DISC, CHAKRA, LEAF }

/**
 * A national flag, simplified to bands and one emblem. [colours] are the bands in order
 * (top to bottom, or hoist to fly), as 0xRRGGBB.
 */
class Flag(
    val country: String,
    val layout: FlagLayout,
    val colours: List<Int>,
    val emblem: Emblem = Emblem.NONE,
    val emblemColour: Int = 0xFFFFFF,
    /** The emblem's centre across the flag, 0 to 1. */
    val emblemX: Float = 0.5f,
)

/** One scene's entry in the list of supported songs: songs by name, then the wider rules. */
class SceneSongs(val scene: Scene, val songs: List<String>, val rules: List<String>)

/** The scene for a song, and its flag for [Scene.FLAG]. */
data class SceneMatch(val scene: Scene, val flag: Flag? = null)

/** Which songs get a scene. Most songs get none and keep the plain liquid background. */
object SongScenes {
    private class Entry(val title: String, val artist: String, val scene: Scene)

    private class Country(val flag: Flag, val names: List<String>, val songs: List<String>)

    /** Famous videos and charts, matched on the exact cleaned title and an artist. */
    private val SONGS = listOf(
        // 80s videos
        Entry("Never Gonna Give You Up", "Rick Astley", Scene.RICKROLL),
        Entry("Wake Me Up Before You Go-Go", "Wham!", Scene.VHS_80S),
        Entry("Africa", "Toto", Scene.VHS_80S),
        Entry("Girls Just Want to Have Fun", "Cyndi Lauper", Scene.VHS_80S),
        Entry("Every Breath You Take", "The Police", Scene.VHS_80S),
        Entry("Don't You (Forget About Me)", "Simple Minds", Scene.VHS_80S),
        Entry("Sweet Dreams (Are Made of This)", "Eurythmics", Scene.VHS_80S),
        Entry("Livin' on a Prayer", "Bon Jovi", Scene.VHS_80S),
        Entry("Jump", "Van Halen", Scene.VHS_80S),
        Entry("Video Killed the Radio Star", "The Buggles", Scene.VHS_80S),
        Entry("Running Up That Hill (A Deal with God)", "Kate Bush", Scene.VHS_80S),
        Entry("Beat It", "Michael Jackson", Scene.VHS_80S),
        Entry("Footloose", "Kenny Loggins", Scene.VHS_80S),
        Entry("Take On Me", "a-ha", Scene.SKETCH),
        Entry("Billie Jean", "Michael Jackson", Scene.TILES),
        Entry("Shut Up and Dance", "WALK THE MOON", Scene.TILES),
        Entry("Can't Stop the Feeling!", "Justin Timberlake", Scene.TILES),
        Entry("Hotline Bling", "Drake", Scene.LIGHTBOX),
        Entry("Lights", "Ellie Goulding", Scene.LIGHTBOX),
        // stage and concert videos
        Entry("Bohemian Rhapsody", "Queen", Scene.SPOTLIGHTS),
        Entry("We Will Rock You", "Queen", Scene.SPOTLIGHTS),
        Entry("Don't Stop Me Now", "Queen", Scene.SPOTLIGHTS),
        Entry("Smells Like Teen Spirit", "Nirvana", Scene.SPOTLIGHTS),
        Entry("Seven Nation Army", "The White Stripes", Scene.FOOTBALL),
        Entry("Bad Romance", "Lady Gaga", Scene.SPOTLIGHTS),
        Entry("Thunderstruck", "AC/DC", Scene.SPOTLIGHTS),
        Entry("Enter Sandman", "Metallica", Scene.SPOTLIGHTS),
        Entry("Thriller", "Michael Jackson", Scene.FOG),
        Entry("Dracula", "Tame Impala", Scene.FOG),
        Entry("Disturbia", "Rihanna", Scene.FOG),
        Entry("Ghostbusters", "Ray Parker Jr.", Scene.FOG),
        Entry("Blinding Lights", "The Weeknd", Scene.SYNTHWAVE),
        Entry("Save Your Tears", "The Weeknd", Scene.SYNTHWAVE),
        Entry("Starboy", "The Weeknd", Scene.SYNTHWAVE),
        Entry("Nightcall", "Kavinsky", Scene.SYNTHWAVE),
        Entry("Midnight City", "M83", Scene.SYNTHWAVE),
        Entry("Physical", "Dua Lipa", Scene.SYNTHWAVE),
        Entry("Sapphire", "Ed Sheeran", Scene.GEMS),
        Entry("Diamonds", "Rihanna", Scene.GEMS),
        Entry("Lucy in the Sky with Diamonds", "The Beatles", Scene.GEMS),
        Entry("Shine On You Crazy Diamond", "Pink Floyd", Scene.GEMS),
        Entry("A Sky Full of Stars", "Coldplay", Scene.STARFIELD),
        Entry("Yellow", "Coldplay", Scene.STARFIELD),
        Entry("Counting Stars", "OneRepublic", Scene.STARFIELD),
        Entry("Fly Me to the Moon", "Frank Sinatra", Scene.STARFIELD),
        Entry("Starman", "David Bowie", Scene.STARFIELD),
        Entry("Space Oddity", "David Bowie", Scene.STARFIELD),
        Entry("Rocket Man", "Elton John", Scene.STARFIELD),
        Entry("Set Fire to the Rain", "Adele", Scene.EMBERS),
        Entry("Girl on Fire", "Alicia Keys", Scene.EMBERS),
        Entry("Firework", "Katy Perry", Scene.EMBERS),
        Entry("We Didn't Start the Fire", "Billy Joel", Scene.EMBERS),
        Entry("Light My Fire", "The Doors", Scene.EMBERS),
        Entry("Umbrella", "Rihanna", Scene.RAIN),
        Entry("Purple Rain", "Prince", Scene.RAIN),
        Entry("November Rain", "Guns N' Roses", Scene.RAIN),
        Entry("Rain on Me", "Lady Gaga", Scene.RAIN),
        Entry("Riders on the Storm", "The Doors", Scene.RAIN),
        Entry("All I Want for Christmas Is You", "Mariah Carey", Scene.SNOW),
        Entry("Last Christmas", "Wham!", Scene.SNOW),
        Entry("Let It Go", "Idina Menzel", Scene.SNOW),
        Entry("Snowman", "Sia", Scene.SNOW),
        Entry("Santa Tell Me", "Ariana Grande", Scene.SNOW),
        Entry("Jingle Bell Rock", "Bobby Helms", Scene.SNOW),
        Entry("Fireflies", "Owl City", Scene.FIREFLIES),
        Entry("Golden Hour", "JVKE", Scene.FIREFLIES),
        Entry("Levitating", "Dua Lipa", Scene.DISCO),
        Entry("Dance the Night", "Dua Lipa", Scene.DISCO),
        Entry("Don't Start Now", "Dua Lipa", Scene.DISCO),
        Entry("Get Lucky", "Daft Punk", Scene.DISCO),
        Entry("Dancing Queen", "ABBA", Scene.DISCO),
        Entry("APT.", "ROSÉ", Scene.DISCO),
        Entry("Uptown Funk", "Mark Ronson", Scene.DISCO),
        Entry("Gangnam Style", "PSY", Scene.DISCO),
        Entry("Stayin' Alive", "Bee Gees", Scene.DISCO),
        Entry("September", "Earth, Wind & Fire", Scene.DISCO),
        Entry("Espresso", "Sabrina Carpenter", Scene.DISCO),
        Entry("Murder on the Dancefloor", "Sophie Ellis-Bextor", Scene.DISCO),
        Entry("Dynamite", "BTS", Scene.DISCO),
        Entry("Flowers", "Miley Cyrus", Scene.PETALS),
        Entry("Kiss from a Rose", "Seal", Scene.PETALS),
        Entry("Ocean Eyes", "Billie Eilish", Scene.WAVES),
        Entry("Waves", "Mr. Probz", Scene.WAVES),
        Entry("Despacito", "Luis Fonsi", Scene.WAVES),
        Entry("Kokomo", "The Beach Boys", Scene.WAVES),
        Entry("Birds of a Feather", "Billie Eilish", Scene.BIRDS),
        Entry("Free Bird", "Lynyrd Skynyrd", Scene.BIRDS),
        Entry("Blackbird", "The Beatles", Scene.BIRDS),
        Entry("Three Little Birds", "Bob Marley", Scene.BIRDS),
        Entry("Feeling Good", "Nina Simone", Scene.BIRDS),
        Entry("Here Comes the Sun", "The Beatles", Scene.SUNRAYS),
        Entry("Walking on Sunshine", "Katrina and the Waves", Scene.SUNRAYS),
        Entry("Sunflower", "Post Malone", Scene.SUNRAYS),
        Entry("Lose My Mind", "Don Toliver", Scene.RACING),
        Entry("Tokyo Drift", "Teriyaki Boyz", Scene.RACING),
        Entry("Life Is a Highway", "Rascal Flatts", Scene.RACING),
        Entry("See You Again", "Wiz Khalifa", Scene.RACING),
        Entry("Gasolina", "Daddy Yankee", Scene.RACING),
        Entry("Shape of You", "Ed Sheeran", Scene.ALBUM_ART),
        Entry("Perfect", "Ed Sheeran", Scene.ALBUM_ART),
        // football's tournament songs and terrace anthems
        Entry("Waka Waka (This Time for Africa)", "Shakira", Scene.FOOTBALL),
        Entry("Waka Waka", "Shakira", Scene.FOOTBALL),
        Entry("Wavin' Flag", "K'naan", Scene.FOOTBALL),
        Entry("La Copa de la Vida", "Ricky Martin", Scene.FOOTBALL),
        Entry("The Cup of Life", "Ricky Martin", Scene.FOOTBALL),
        Entry("We Are One (Ole Ola)", "Pitbull", Scene.FOOTBALL),
        Entry("Hayya Hayya (Better Together)", "Trinidad Cardona", Scene.FOOTBALL),
        Entry("Dreamers", "Jung Kook", Scene.FOOTBALL),
        Entry("Live It Up", "Nicky Jam", Scene.FOOTBALL),
        Entry("Tukoh Taka", "Nicki Minaj", Scene.FOOTBALL),
        Entry("Three Lions", "The Lightning Seeds", Scene.FOOTBALL),
        Entry("Freed from Desire", "Gala", Scene.FOOTBALL),
    )

    /** India's anthem, national song and best-known patriotic songs, by title alone (they
     *  are sung by many artists), with the common spellings and the scripts they are in. */
    private val INDIA_SONGS = listOf(
        "Jana Gana Mana", "जन गण मन", "জনগণমন", "জন গণ মন",
        "Vande Mataram", "Bande Mataram", "वन्दे मातरम्", "वंदे मातरम", "বন্দে মাতরম",
        "Saare Jahan Se Achha", "Sare Jahan Se Accha", "Saare Jahan Se Accha", "Sare Jahan Se Achha",
        "Saare Jahaan Se Achha", "सारे जहाँ से अच्छा",
        "Maa Tujhe Salaam", "Teri Mitti", "Ae Watan", "Ae Mere Watan Ke Logon", "Ai Mere Watan Ke Logo",
        "ऐ मेरे वतन के लोगों", "Sandese Aate Hai", "Sandese Aate Hain", "Mere Desh Ki Dharti",
        "Yeh Desh Hai Veer Jawanon Ka", "Rang De Basanti", "Chak De India", "Chak De! India",
        "Kar Chale Hum Fida", "Desh Rangila", "Lehra Do", "I Love My India", "Hindustan Meri Jaan",
        "Kandhon Se Milte Hain Kandhe", "Hum Honge Kaamyaab", "Suno Gaur Se Duniya Walo",
        "Kadam Kadam Badhaye Ja", "Dhana Dhanya Pushpa Bhara", "Desh Mere", "Mere Watan",
        "Jai Hind", "Bharat Humko Jaan Se Pyara Hai", "Made in India", "Ae Watan Tere Liye",
    ).map { Matching.norm(it) }

    /** Cricket's tournament and league songs, by title alone: many artists record them. */
    private val CRICKET_SONGS = listOf(
        "De Ghuma Ke", "Dil Jashn Bole", "Jeetega Jeetega", "Jeetega Jeetega India", "Korbo Lorbo Jeetbo",
    ).map { Matching.norm(it) }

    /** Albums and titles about the games themselves. */
    private val CRICKET_RE = Regex("""\b(cricket|ipl|t20)\b""", RegexOption.IGNORE_CASE)
    private val FOOTBALL_RE = Regex("""\b(world cup|fifa|football|soccer|euro 20\d\d)\b""", RegexOption.IGNORE_CASE)

    /** Albums of patriotic songs; "patriotic" alone goes to India too. */
    private val INDIA_ALBUM = Regex(
        """\b(independence day|republic day|desh ?bhakti|15 august|26 january|swatantrata|tiranga|patriotic)\b""",
        RegexOption.IGNORE_CASE,
    )

    val INDIA_FLAG = Flag("India", FlagLayout.BANDS_H, listOf(0xFF9933, 0xFFFFFF, 0x138808), Emblem.CHAKRA, 0x000080)

    /** Other countries, by their anthem and a few patriotic songs, or by name next to "national anthem". */
    private val COUNTRY_LIST = listOf(
        Country(Flag("United States", FlagLayout.STARS_STRIPES, listOf(0xB22234, 0xFFFFFF, 0x3C3B6E)),
            listOf("united states", "usa", "america"),
            listOf("The Star-Spangled Banner", "Star Spangled Banner", "God Bless America", "America the Beautiful",
                "My Country, 'Tis of Thee", "God Bless the U.S.A.", "Proud to Be an American")),
        Country(Flag("United Kingdom", FlagLayout.UNION, listOf(0x012169, 0xFFFFFF, 0xC8102E)),
            listOf("united kingdom", "uk", "britain", "great britain", "england"),
            listOf("God Save the King", "God Save the Queen", "Rule, Britannia!", "Rule Britannia", "Jerusalem",
                "Land of Hope and Glory")),
        Country(Flag("France", FlagLayout.BANDS_V, listOf(0x0055A4, 0xFFFFFF, 0xEF4135)),
            listOf("france"), listOf("La Marseillaise")),
        Country(Flag("Germany", FlagLayout.BANDS_H, listOf(0x000000, 0xDD0000, 0xFFCE00)),
            listOf("germany", "deutschland"), listOf("Das Lied der Deutschen", "Deutschlandlied", "Einigkeit und Recht und Freiheit")),
        Country(Flag("Italy", FlagLayout.BANDS_V, listOf(0x009246, 0xFFFFFF, 0xCE2B37)),
            listOf("italy", "italia"), listOf("Il Canto degli Italiani", "Fratelli d'Italia")),
        Country(Flag("Ireland", FlagLayout.BANDS_V, listOf(0x169B62, 0xFFFFFF, 0xFF883E)),
            listOf("ireland"), listOf("Amhrán na bhFiann", "Amhran na bhFiann", "The Soldier's Song", "Ireland's Call")),
        Country(Flag("Japan", FlagLayout.BANDS_H, listOf(0xFFFFFF), Emblem.DISC, 0xBC002D),
            listOf("japan", "nippon"), listOf("Kimigayo", "君が代")),
        Country(Flag("Bangladesh", FlagLayout.BANDS_H, listOf(0x006A4E), Emblem.DISC, 0xF42A41, 0.45f),
            listOf("bangladesh"), listOf("Amar Sonar Bangla", "আমার সোনার বাংলা")),
        Country(Flag("Canada", FlagLayout.BANDS_V, listOf(0xD80621, 0xFFFFFF, 0xD80621), Emblem.LEAF, 0xD80621),
            listOf("canada"), listOf("O Canada")),
        Country(Flag("Indonesia", FlagLayout.BANDS_H, listOf(0xCE1126, 0xFFFFFF)),
            listOf("indonesia"), listOf("Indonesia Raya")),
        Country(Flag("Netherlands", FlagLayout.BANDS_H, listOf(0xAE1C28, 0xFFFFFF, 0x21468B)),
            listOf("netherlands", "holland"), listOf("Het Wilhelmus", "Wilhelmus")),
        Country(Flag("Ukraine", FlagLayout.BANDS_H, listOf(0x0057B7, 0xFFD700)),
            listOf("ukraine"), listOf("Shche ne vmerla Ukrainy")),
        Country(Flag("Russia", FlagLayout.BANDS_H, listOf(0xFFFFFF, 0x0039A6, 0xD52B1E)),
            listOf("russia"), listOf("State Anthem of the Russian Federation")),
        Country(Flag("Mexico", FlagLayout.BANDS_V, listOf(0x006847, 0xFFFFFF, 0xCE1126)),
            listOf("mexico"), listOf("Himno Nacional Mexicano")),
        Country(Flag("Argentina", FlagLayout.BANDS_H, listOf(0x74ACDF, 0xFFFFFF, 0x74ACDF), Emblem.DISC, 0xF6B40E),
            listOf("argentina"), listOf("Himno Nacional Argentino")),
    )

    private val COUNTRIES = COUNTRY_LIST.map { c -> Triple(c.flag, c.names.map { Matching.norm(it) }, c.songs.map { Matching.norm(it) }) }

    private val COUNTRY_SHOWN = COUNTRY_LIST.map { "${it.flag.country}: ${it.songs.first()}" }

    /** Every flag, India first: for the Developer preview. */
    val FLAGS: List<Flag> = listOf(INDIA_FLAG) + COUNTRIES.map { it.first }

    /** Whole albums and soundtracks with a theme of their own. */
    private val ALBUMS = listOf(
        Regex("""\bF1\b""", RegexOption.IGNORE_CASE) to Scene.RACING,
        Regex("""\b(christmas|xmas|holiday)\b""", RegexOption.IGNORE_CASE) to Scene.SNOW,
        Regex("""\b(synthwave|outrun|retrowave)\b""", RegexOption.IGNORE_CASE) to Scene.SYNTHWAVE,
    )

    /** A few strong words in a title. Checked last, on whole words only. */
    private val KEYWORDS = listOf(
        Regex("""\b(rain|rainy|raining|storm)\b""") to Scene.RAIN,
        Regex("""\b(snow|snowfall|winter|frozen)\b""") to Scene.SNOW,
        Regex("""\b(fire|flames?|burn|burning|embers?)\b""") to Scene.EMBERS,
        Regex("""\b(stars?|starlight|galaxy|cosmic)\b""") to Scene.STARFIELD,
        Regex("""\b(diamonds?|sapphire|crystals?|jewel)\b""") to Scene.GEMS,
        Regex("""\b(ocean|sea|waves?|tide)\b""") to Scene.WAVES,
        Regex("""\b(neon|nightdrive|night drive|midnight)\b""") to Scene.SYNTHWAVE,
        Regex("""\b(disco|dance floor|dancefloor)\b""") to Scene.DISCO,
        Regex("""\b(petals?|blossoms?|sakura|cherry blossom|roses)\b""") to Scene.PETALS,
        Regex("""\b(fireflies|firefly)\b""") to Scene.FIREFLIES,
        Regex("""\b(birds?|wings|flock)\b""") to Scene.BIRDS,
        Regex("""\b(sunshine|sunrise|sunlight|sun)\b""") to Scene.SUNRAYS,
        Regex("""\b(spotlight|stage lights)\b""") to Scene.SPOTLIGHTS,
    )

    private val ANTHEM = Regex("""\b(national anthem|anthem of|rashtriya gaan|rashtra gaan)\b""")

    /** Plain words for the album and title rules, per scene, for the list in Settings. */
    private val RULES = mapOf(
        Scene.RACING to listOf("Albums with F1 in the name"),
        Scene.SNOW to listOf("Christmas and holiday albums", "Titles with snow, winter or frozen"),
        Scene.SYNTHWAVE to listOf("Synthwave and retrowave albums", "Titles with neon or midnight"),
        Scene.RAIN to listOf("Titles with rain or storm"),
        Scene.EMBERS to listOf("Titles with fire, flame or burn"),
        Scene.STARFIELD to listOf("Titles with star, galaxy or cosmic"),
        Scene.GEMS to listOf("Titles with diamond, crystal or jewel"),
        Scene.WAVES to listOf("Titles with ocean, sea or waves"),
        Scene.DISCO to listOf("Titles with disco or dance floor"),
        Scene.PETALS to listOf("Titles with petals, blossom, sakura or roses"),
        Scene.FIREFLIES to listOf("Titles with firefly"),
        Scene.BIRDS to listOf("Titles with bird, wings or flock"),
        Scene.SUNRAYS to listOf("Titles with sun, sunshine or sunrise"),
        Scene.SPOTLIGHTS to listOf("Titles with spotlight"),
        Scene.CRICKET to listOf("Albums or titles with cricket, IPL or T20"),
        Scene.FOOTBALL to listOf("Albums or titles with World Cup, FIFA, football or soccer"),
        Scene.INDIA to listOf("Independence Day, Republic Day and patriotic albums", "\"National Anthem of India\" in the title"),
        Scene.FLAG to listOf("\"National Anthem\" with the country's name in the title or album"),
    )

    private val CRICKET_SHOWN = listOf("De Ghuma Ke", "Dil Jashn Bole", "Jeetega Jeetega India", "Korbo Lorbo Jeetbo")

    /** India's songs as the list shows them: one spelling each. */
    private val INDIA_SHOWN = listOf(
        "Jana Gana Mana", "Vande Mataram", "Saare Jahan Se Achha", "Maa Tujhe Salaam", "Teri Mitti",
        "Ae Mere Watan Ke Logon", "Ae Watan", "Sandese Aate Hain", "Mere Desh Ki Dharti",
        "Yeh Desh Hai Veer Jawanon Ka", "Rang De Basanti", "Chak De India", "Kar Chale Hum Fida",
        "Desh Rangila", "Lehra Do", "I Love My India", "Hindustan Meri Jaan", "Kandhon Se Milte Hain Kandhe",
        "Hum Honge Kaamyaab", "Suno Gaur Se Duniya Walo", "Kadam Kadam Badhaye Ja", "Dhana Dhanya Pushpa Bhara",
        "Desh Mere", "Mere Watan", "Jai Hind", "Bharat Humko Jaan Se Pyara Hai", "Made in India", "Ae Watan Tere Liye",
    )

    /** Every scene with the songs and rules that bring it up, in the order of [Scene]. */
    fun catalogue(): List<SceneSongs> = Scene.entries.map { sc ->
        val songs = when (sc) {
            Scene.INDIA -> INDIA_SHOWN
            Scene.FLAG -> COUNTRY_SHOWN
            Scene.CRICKET -> CRICKET_SHOWN
            else -> SONGS.filter { it.scene == sc }.map { "${it.title} - ${it.artist}" }
        }
        SceneSongs(sc, songs, RULES[sc].orEmpty())
    }

    /** The scene for a song, or null for the plain background. */
    fun match(title: String, artist: String, album: String?): SceneMatch? {
        val t = Matching.norm(TitleCleaner.cleanTitle(title))
        if (t.isEmpty()) return null
        val artists = artist.split(ARTIST_SPLIT).map { Matching.norm(it) }.filter { it.isNotEmpty() }
        for (e in SONGS) {
            if (Matching.norm(TitleCleaner.cleanTitle(e.title)) != t) continue
            val a = Matching.norm(e.artist)
            if (artists.any { it == a || it.contains(a) || a.contains(it) }) return SceneMatch(e.scene)
        }
        if (CRICKET_SONGS.any { has(t, it) }) return SceneMatch(Scene.CRICKET)
        anthem(t, Matching.norm(title), Matching.norm(album.orEmpty()), album)?.let { return it }
        val both = title + " " + album.orEmpty()
        if (CRICKET_RE.containsMatchIn(both)) return SceneMatch(Scene.CRICKET)
        if (FOOTBALL_RE.containsMatchIn(both)) return SceneMatch(Scene.FOOTBALL)
        if (!album.isNullOrBlank()) for ((re, scene) in ALBUMS) if (re.containsMatchIn(album)) return SceneMatch(scene)
        for ((re, scene) in KEYWORDS) if (re.containsMatchIn(t)) return SceneMatch(scene)
        return null
    }

    /** Anthems and patriotic songs: India's own scene, or another country's flag. */
    private fun anthem(t: String, rawTitle: String, alb: String, album: String?): SceneMatch? {
        if (INDIA_SONGS.any { has(t, it) }) return SceneMatch(Scene.INDIA)
        for ((flag, _, songs) in COUNTRIES) if (songs.any { it == t }) return SceneMatch(Scene.FLAG, flag)
        // "National Anthem of Japan", "Japan National Anthem", or an anthem album
        val text = "$rawTitle $alb"
        if (ANTHEM.containsMatchIn(text)) {
            if (has(text, "india") || has(text, "bharat")) return SceneMatch(Scene.INDIA)
            for ((flag, names, _) in COUNTRIES) if (names.any { has(text, it) }) return SceneMatch(Scene.FLAG, flag)
        }
        if (!album.isNullOrBlank() && INDIA_ALBUM.containsMatchIn(album)) return SceneMatch(Scene.INDIA)
        return null
    }

    /** [phrase] in [text] as whole words. */
    private fun has(text: String, phrase: String): Boolean =
        phrase.isNotEmpty() && " $text ".contains(" $phrase ")

    private val ARTIST_SPLIT = Regex("""\s*(?:,|&|\sx\s|\sfeat\.?\s|\sft\.?\s|\sand\s|\swith\s)\s*""", RegexOption.IGNORE_CASE)
}
