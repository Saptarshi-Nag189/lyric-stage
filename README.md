# LyricStage

LyricStage shows word-synced lyrics for whatever is playing on your Android phone. It works with Spotify, YouTube Music, Apple Music and any other player that publishes a media session. Each line is set in large type and animated word by word in time with the song.

![LyricStage showing lyrics in four layouts](docs/screenshots/hero.png)

**[Download LyricStage](https://github.com/Saptarshi-Nag189/lyric-stage/releases/latest/download/LyricStage.apk)** (APK, Android 10 or later). This link always gives the newest version; past versions are on the [releases page](https://github.com/Saptarshi-Nag189/lyric-stage/releases).

## Features

- Follows the active player through Android's media sessions. No account and no player integration needed.
- Nine layouts: Stack, Slide, Zoom, Letters, Scatter, Graph, Flow, Stamp and Spotlight. The app picks one per line from how fast it is sung, how long it is and whether it repeats as a chorus, and never uses the same one twice in a row. In Settings, leave it on Auto or pick any layouts: one plays alone, more rotate. One line hands over to the next with a plain fade: nothing slides, nothing flashes.
- Words fill from left to right while they are sung. Notes held longer than usual lift, grow slightly and glow, then settle back. One to three words per line are highlighted: emotionally loaded words, held notes, line endings and the song's hooks, coloured from the album art.
- Lyrics come from [LRCLIB](https://lrclib.net), NetEase Cloud Music, Musixmatch and Kugou, in that order of trust: Musixmatch is asked first, then NetEase; Kugou is asked only when both had nothing; LRCLIB is the last resort for the lyrics themselves, but its line timings start at the same moment, because word timings made for a different release of the song are moved onto them. Lyrics are cached on the phone and fetched in the background as songs change, along with the next two songs in the player's queue.
- Without word timings, the app estimates them from syllables (aksharas for every Indic script), holding line endings longer. An optional audio sync setting nudges those estimates towards the vocal onsets it hears in the playing audio.
- Shows a romanised line under Japanese, Hindi or Bengali lyrics when the lyrics file includes one.
- The colours come from the album art: the background is its top colour exactly as it comes, near-black covers included; the ripples are the next top colours, pushed apart in lightness until they stand off; the lyrics are a white-added shade of the cover's most saturated colour - yellow on olive, light grey on grey, light greens on dark green - and never below 3:1 against the stage, carried by the shadow under them. A black-and-white cover stays black-and-white. On Android 13 and later the background is the artwork's own colours in a soft, slowly drifting wash - as smooth as a blur, with no refraction or fringes - with a fine ripple in its own colour from each sung word, and on the beat (or at a gentle pace) when nothing is being sung. Older phones get an animated gradient. Artwork blur and a plain colour are also available. Colours are fixed per album, so songs from one album share them.
- Sliders for how far the colour wash reaches and how strong the ripples are, with a live preview in Settings. Glass lyrics turns the sung words into glass drawn the way Apple draws a liquid glass material: the rim of every letter bends the background behind it and the middle is clear, a light catches the top of the rim and the underside sits in shade, and frost milks the body. On the liquid background (Android 13 and later) this is a real shader that refracts the moving field, ripples and all; elsewhere the letters are drawn as glass within the drawing itself.
- Song scenes: some songs get a background of their own, a designed and animated scene inspired by the song, its video or its album: the Rickroll as a night alley with a dancer in silhouette on tape, a night F1 race with start lights, a mirror-ball disco, a sunset beach, a moonlit graveyard, cricket and football stadiums under lights, flags for anthems, an aurora for India, and more. The cover can also become a flowing field of its own colours. Everything is drawn by the app; no footage, logos or likeness. On by default, with a switch in Look.
- Artwork background: the cover blurred, or as a record turning on a turntable.
- While the controls are open, the line fades back behind them; with glass on it stays glass and frosts a little instead.
- Glass controls, a toggle in Look: the controls card and the queue become panes of the liquid field behind them - the same moving colours, frosted by the Frost slider, their rim bending what is behind and lit from above. Off, or without the liquid background, they are the quiet dark card as before.
- One typeface everywhere: Bricolage Grotesque for the lyrics and every screen, set at real weights. Lyrics in the nine Indic scripts are set in Anek automatically, detected from the text; Japanese and Korean use the phone's own CJK typeface.
- Every line is fitted to the screen before it is shown, so words are never cut off, in portrait or landscape.
- A reduce motion setting replaces the animation with fades. It turns on by itself when system animations are off.
- Battery saver mode: pure black background (OLED pixels off), simple fades, and drawing only when a word changes. Nothing is drawn while music is paused.
- Link Spotify to save lyrics for your Liked Songs and playlists ahead of time, once a day on Wi-Fi or on demand.
- Works offline with cached lyrics. Background fetching saves lyrics for each song you play and the next two in the queue (Wi-Fi only by default), so playlists played once online keep working offline.
- Nothing is drawn while the screen is off or the app is in the background, but the player is still followed: switch songs in your player and come back, and the stage is already on the new song, its lyrics, colours and cover art looked up and waiting. The last eight covers are kept in memory, and covers that arrive as a file are decoded away from the main thread.

## Supported songs

These songs get their own animated background (Settings, Look, Song scenes, Supported songs shows the same list in the app). Titles match in any version (remastered, live, featuring); the artist has to match too, except for anthems and patriotic songs, which match by title alone. Switch scenes off under Look, Song scenes.

- **Racing**: Lose My Mind (Don Toliver), Tokyo Drift (Teriyaki Boyz), Life Is a Highway (Rascal Flatts), See You Again (Wiz Khalifa), Gasolina (Daddy Yankee). Also: albums with F1 in the name.
- **80s**: Wake Me Up Before You Go-Go (Wham!), Africa (Toto), Girls Just Want to Have Fun (Cyndi Lauper), Every Breath You Take (The Police), Don't You (Forget About Me) (Simple Minds), Sweet Dreams (Are Made of This) (Eurythmics), Livin' on a Prayer (Bon Jovi), Jump (Van Halen), Video Killed the Radio Star (The Buggles), Running Up That Hill (A Deal with God) (Kate Bush), Beat It (Michael Jackson), Footloose (Kenny Loggins)
- **Synthwave**: Blinding Lights (The Weeknd), Save Your Tears (The Weeknd), Starboy (The Weeknd), Nightcall (Kavinsky), Midnight City (M83), Physical (Dua Lipa). Also: synthwave and retrowave albums; titles with neon or midnight.
- **Rain**: Umbrella (Rihanna), Purple Rain (Prince), November Rain (Guns N' Roses), Rain on Me (Lady Gaga), Riders on the Storm (The Doors). Also: titles with rain or storm.
- **Snow**: All I Want for Christmas Is You (Mariah Carey), Last Christmas (Wham!), Let It Go (Idina Menzel), Snowman (Sia), Santa Tell Me (Ariana Grande), Jingle Bell Rock (Bobby Helms). Also: Christmas and holiday albums; titles with snow, winter or frozen.
- **Blossom**: Flowers (Miley Cyrus), Kiss from a Rose (Seal). Also: titles with petals, blossom, sakura or roses.
- **Fireflies**: Fireflies (Owl City), Golden Hour (JVKE). Also: titles with firefly.
- **Gems**: Sapphire (Ed Sheeran), Diamonds (Rihanna), Lucy in the Sky with Diamonds (The Beatles), Shine On You Crazy Diamond (Pink Floyd). Also: titles with diamond, crystal or jewel.
- **Space**: A Sky Full of Stars (Coldplay), Yellow (Coldplay), Counting Stars (OneRepublic), Fly Me to the Moon (Frank Sinatra), Starman (David Bowie), Space Oddity (David Bowie), Rocket Man (Elton John). Also: titles with star, galaxy or cosmic.
- **Bonfire**: Set Fire to the Rain (Adele), Girl on Fire (Alicia Keys), Firework (Katy Perry), We Didn't Start the Fire (Billy Joel), Light My Fire (The Doors). Also: titles with fire, flame or burn.
- **Disco**: Levitating (Dua Lipa), Dance the Night (Dua Lipa), Don't Start Now (Dua Lipa), Get Lucky (Daft Punk), Dancing Queen (ABBA), APT. (ROSÉ), Uptown Funk (Mark Ronson), Gangnam Style (PSY), Stayin' Alive (Bee Gees), September (Earth, Wind & Fire), Espresso (Sabrina Carpenter), Murder on the Dancefloor (Sophie Ellis-Bextor), Dynamite (BTS). Also: titles with disco or dance floor.
- **Beach**: Ocean Eyes (Billie Eilish), Waves (Mr. Probz), Despacito (Luis Fonsi), Kokomo (The Beach Boys). Also: titles with ocean, sea or waves.
- **Graveyard**: Thriller (Michael Jackson), Dracula (Tame Impala), Disturbia (Rihanna), Ghostbusters (Ray Parker Jr.)
- **Album art**: Shape of You (Ed Sheeran), Perfect (Ed Sheeran)
- **Sketch**: Take On Me (a-ha)
- **Light-up floor**: Billie Jean (Michael Jackson), Shut Up and Dance (WALK THE MOON), Can't Stop the Feeling! (Justin Timberlake)
- **Lightbox**: Hotline Bling (Drake), Lights (Ellie Goulding)
- **Stage**: Bohemian Rhapsody (Queen), We Will Rock You (Queen), Don't Stop Me Now (Queen), Smells Like Teen Spirit (Nirvana), Bad Romance (Lady Gaga), Thunderstruck (AC/DC), Enter Sandman (Metallica). Also: titles with spotlight.
- **Birds**: Birds of a Feather (Billie Eilish), Free Bird (Lynyrd Skynyrd), Blackbird (The Beatles), Three Little Birds (Bob Marley), Feeling Good (Nina Simone). Also: titles with bird, wings or flock.
- **Sunrise**: Here Comes the Sun (The Beatles), Walking on Sunshine (Katrina and the Waves), Sunflower (Post Malone). Also: titles with sun, sunshine or sunrise.
- **Flag**: United States: The Star-Spangled Banner, United Kingdom: God Save the King, France: La Marseillaise, Germany: Das Lied der Deutschen, Italy: Il Canto degli Italiani, Ireland: Amhrán na bhFiann, Japan: Kimigayo, Bangladesh: Amar Sonar Bangla, Canada: O Canada, Indonesia: Indonesia Raya, Netherlands: Het Wilhelmus, Ukraine: Shche ne vmerla Ukrainy, Russia: State Anthem of the Russian Federation, Mexico: Himno Nacional Mexicano, Argentina: Himno Nacional Argentino. Also: "National Anthem" with the country's name in the title or album.
- **India**: Jana Gana Mana, Vande Mataram, Saare Jahan Se Achha, Maa Tujhe Salaam, Teri Mitti, Ae Mere Watan Ke Logon, Ae Watan, Sandese Aate Hain, Mere Desh Ki Dharti, Yeh Desh Hai Veer Jawanon Ka, Rang De Basanti, Chak De India, Kar Chale Hum Fida, Desh Rangila, Lehra Do, I Love My India, Hindustan Meri Jaan, Kandhon Se Milte Hain Kandhe, Hum Honge Kaamyaab, Suno Gaur Se Duniya Walo, Kadam Kadam Badhaye Ja, Dhana Dhanya Pushpa Bhara, Desh Mere, Mere Watan, Jai Hind, Bharat Humko Jaan Se Pyara Hai, Made in India, Ae Watan Tere Liye. Also: independence Day, Republic Day and patriotic albums; "National Anthem of India" in the title.
- **Rickroll**: Never Gonna Give You Up (Rick Astley)
- **Cricket**: De Ghuma Ke, Dil Jashn Bole, Jeetega Jeetega India, Korbo Lorbo Jeetbo. Also: albums or titles with cricket, IPL or T20.
- **Football**: Seven Nation Army (The White Stripes), Waka Waka (This Time for Africa) (Shakira), Wavin' Flag (K'naan), La Copa de la Vida (Ricky Martin), We Are One (Ole Ola) (Pitbull), Hayya Hayya (Better Together) (Trinidad Cardona), Dreamers (Jung Kook), Live It Up (Nicky Jam), Tukoh Taka (Nicki Minaj), Three Lions (The Lightning Seeds), Freed from Desire (Gala). Also: albums or titles with World Cup, FIFA, football or soccer.

## Screenshots

| Stack | Zoom | Graph |
|:---:|:---:|:---:|
| ![Stack layout](docs/screenshots/stage-stack.png) | ![Zoom layout](docs/screenshots/stage-zoom.png) | ![Graph layout with Hindi lyrics](docs/screenshots/stage-graph.png) |
| **Flow** | **Letters** | **Scatter** |
| ![Flow layout with Japanese lyrics and a romanised line](docs/screenshots/stage-flow.png) | ![Letters layout with Bengali lyrics](docs/screenshots/stage-letters.png) | ![Scatter layout](docs/screenshots/stage-scatter.png) |
| **Stamp** | **Spotlight** | |
| ![Stamp layout: each word lands big and tilted, then settles](docs/screenshots/stage-stamp.png) | ![Spotlight layout: a soft light moves from word to word](docs/screenshots/stage-spotlight.png) | |

| Controls | Settings |
|:---:|:---:|
| <img src="docs/screenshots/controls.png" width="300" alt="Controls over the stage: song and layout pills at the top, seek bar and playback buttons in a card at the bottom"> | <img src="docs/screenshots/settings.png" width="300" alt="Settings with the playing song's card, sync buttons, layout and background choices and switches"> |

Tap the stage to show the controls for five seconds: the queue and Settings buttons at the top, and a player card at the bottom with the cover, the song, the seek bar, and shuffle, previous, play, next and repeat. Choose the layout at the top of Settings: lock one, or leave it on Auto and pick the layouts Auto rotates through. The queue button opens the player's own queue, with the song playing marked - tap a song to jump to it. With glass on, the lyrics stay glass and frost a little while the controls are open; with glass off they fade back behind the controls. The buttons and switches take their colour from the album art, and with glass controls on the card and the queue are cut from the same liquid field as the background, frosted by the Frost slider. On tablets and other wide screens the controls sit in a centred column and the queue opens as a panel at the side.

The images above are drawn by the app's own layout engine (`core`) with the bundled fonts. The background is an approximation of the shader, run through the shader's own tone map. The lyric lines are short excerpts quoted to show the layouts: Rick Astley, "Never Gonna Give You Up"; Arijit Singh, "Tum Hi Ho"; Kenshi Yonezu, "Lemon"; Rabindranath Tagore, "Ekla Chalo Re"; Eminem, "Lose Yourself". `tools/screenshots/render.sh` regenerates them. The colour rules are proved on the four colours every shade rule disagrees about - pure red, green, blue and yellow - and on a black-and-white cover that must stay grey end to end, in [`docs/screenshots/primaries.png`](docs/screenshots/primaries.png).

## Install

1. Download [LyricStage.apk](https://github.com/Saptarshi-Nag189/lyric-stage/releases/latest/download/LyricStage.apk) and open it on your phone.
2. Open LyricStage and tap "Open notification access". Turn LyricStage on in the list and go back.
3. Play a song in any music app.

Google Play Protect may block the install with "App blocked to protect your device". It does this for any app installed from outside the Play Store that asks for notification access. LyricStage needs that access because it is the only way Android lets an app see what other players are playing. The app only reads media sessions and never reads your notifications.

To install anyway, open the Play Store, tap your profile picture, then Play Protect, then the settings gear, and turn off "Scan apps with Play Protect". Install the APK, then turn scanning back on. Installing over USB or wireless debugging with `adb install` also works.

Releases are currently signed with a temporary key, so uninstall the previous version before installing a new one.

## Using it

- Tap the stage to show or hide the controls. The ⋮ button in the top right opens Settings.
- Choose the layout at the top of Settings: Auto, or pick any layouts. One picked plays alone, more rotate. There are no long-press or swipe gestures on the stage.
- If the words run early or late, open Settings and use the sync buttons under "This song". Each tap moves the lyrics by 250 ms and is saved for that song. Reset puts it back to 0.
- If no source has lyrics for a song, use "Import" on the stage or under "This song" in Settings to pick an .lrc file from the phone. It is saved for that song.
- Songs with lyrics but no timings show a short "No synced lyrics" notice by default; turn on "Show unsynced lyrics" in Settings to scroll the whole text with the song instead.
- The About screen (from Settings) lists the version, licences, credits and links.
- Settings also has the layout choice right at the top (a locked layout, or Auto with the layouts it rotates through), background style, wash, ripple strength, glass (one switch for the lyrics and every screen, off by itself with the phone's high-contrast text) and frost, the light on the glass following the phone's tilt, the lyric typeface (Bricolage by default, with Unbounded, Big Shoulders, Syne and Darker Grotesque to pick instead; Indic scripts always use Anek and CJK the phone's own font), a Bluetooth delay, ripples on sung words or on the beat, unsynced lyrics, text size, highlight strength, battery saver, reduce motion, background fetching, Wi-Fi-only look-ahead, audio sync, and the lyrics cache size with a Delete cache button. Debug screens there show the player's raw and smoothed position and the fetched lyrics. The app's own screens always use Bricolage.

## Privacy

The app makes lyrics lookups only: lrclib.net, music.163.com (NetEase), apic.musixmatch.com and lyrics.kugou.com, sending the song title, artist, album and length. With background fetching on, this happens for each new song you play and the next two in the queue, even when LyricStage is closed. NetEase, Musixmatch and Kugou are reached through unofficial endpoints, so they may stop working at any time; LRCLIB still answers when they do.

Linking Spotify is optional. Sign-in happens on Spotify's own page (PKCE, no password reaches the app), and the app asks only for read access to Liked Songs and playlists. The tokens are encrypted on the phone with a key from the Android Keystore. The song list is used only to look up lyrics as above; Unlink in Settings deletes the tokens.

Audio sync is off by default. Turning it on asks for the microphone permission, which Android requires for reading the phone's audio output. The audio is analysed on the phone and never stored or sent.

There are no accounts, analytics or ads. Lyrics and sync settings are stored on the phone and excluded from backups.

## Building

You need JDK 17 or later and the Android SDK with platform 36.

```
./gradlew assembleDebug          # app/build/outputs/apk/debug/app-debug.apk
./gradlew -PcoreOnly :core:test  # core module only; no Android SDK needed
```

Every push runs the core tests, a debug build and Android lint on GitHub Actions. Lint errors fail the build. Each run attaches the debug APK as the `lyricstage-debug-apk` artifact.

## Project layout

```
core/   Plain Kotlin, unit tested on the JVM
  lyrics/   LRC parsing, word timing estimates, LRCLIB, NetEase, Musixmatch and Kugou clients, source ranking and alignment
  clock/    Playback clock: extrapolates between position reports, eases drift under 300 ms, snaps on seeks
  palette/  Colour maths: dark base, vivid accents, text contrast of at least 3:1
  stage/    Layout geometry and motion for the nine layouts, FitEngine, layout chooser, highlights
  text/     Script detection, grapheme clusters (Indic conjuncts kept whole), tokenizer
app/    Android app (Kotlin, Jetpack Compose)
  media/      Notification listener, active session tracking, background lyrics prefetch
  audio/      Opt-in audio sync: vocal onset detection and word alignment
  lyrics/     Repository with Room cache, retries and .lrc import
  stage/      Stage composable, frame loop, renderer, fonts
  background/ Liquid glass AGSL shader, ripples and fallbacks
  ui/         Stage screen, controls, settings, onboarding, debug screens
tools/screenshots/  Renders the README images with the core layout engine
```

Layout and timing live in `core` so they can be tested without a device. `FitCheckTest` lays out every sample line in every layout at four screen sizes and three text sizes, about 9,400 layouts, and fails if any word leaves the safe area.

The stage runs one frame loop that reads the clock once per frame. Two canvas passes draw the line: one for settled words, and one for fast-moving words under a blur layer on Android 12 and later. Text layouts are measured once when lyrics load or the screen size changes, so nothing recomposes per frame. Entrances use a closed-form spring evaluated from elapsed time, so seeking redraws the right frame, and settled text is drawn at exactly scale 1 with no blur.

## Releases

To publish a release, change the number in `VERSION`, add a matching section to `CHANGELOG.md` and push. `.github/workflows/release.yml` then builds a release APK and publishes it as a GitHub Release tagged `vX.Y.Z`, with `SHA256SUMS.txt` and that changelog section as the notes.

The workflow signs with your own key when these repository secrets are set: `LYRICSTAGE_KEYSTORE_BASE64`, `LYRICSTAGE_KEYSTORE_PASSWORD`, `LYRICSTAGE_KEY_ALIAS` and `LYRICSTAGE_KEY_PASSWORD`. Without them it falls back to a temporary key.

## Credits

The layout set, layout chooser, word timing estimates, clock smoothing and the liquid glass background are based on ideas from [LyricalStudio](https://github.com/arijit-debug/LyricalStudio) (MIT). LyricStage is a separate Kotlin implementation; see `ref/CREDITS.md` for the licence.

Lyrics come from [LRCLIB](https://lrclib.net). Bricolage Grotesque and the Anek families for the nine Indic scripts are bundled under the SIL Open Font License 1.1 (`app/src/main/assets/licences/OFL.txt`). Japanese and Korean lyrics are set in the phone's own CJK typeface.
