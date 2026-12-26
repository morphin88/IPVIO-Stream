"""Test catalogue for the mock IPTV server (mock_iptv.py): live channels, movies, series and a TV guide.

Everything is generated from a fixed seed, so every run serves exactly the same data. Names are invented (no real
broadcaster or film brands), except sports team names, which the Sports hub needs to match live games from ESPN.

What the data is built to exercise (screen or feature -> data):
- Live TV genre rows: groups and names with Sports / News / Kids / Movies / Music / Documentaries words.
- Quality bundling: the same channel as HD, FHD and 4K.
- Sports hub: one channel per NHL / NBA / NFL team ("NHL VANCOUVER CANUCKS - LIVE"), event channels that name both teams,
  replay channels that must NOT match, and a guide with "Team A vs Team B" shows.
- Language filter: EN / DE / FR / AR / HI / TR groups, names in Arabic, Devanagari and Turkish letters.
- Parental control: an adult group for live, movies and series.
- Catch-up: news and sports channels with an archive (tv_archive / catchup-days).
- Dead links: three channels whose stream fails (404, 503, never sends data).
- Parser edge cases: very long names, emoji, quotes and commas, exact duplicates, empty group.
- Movies: 13 categories, ratings, plots, cast, the same film in 4K and FHD, the same film in EN and FR groups,
  a family of "Night Guardian" titles for search, "added" dates spread over 120 days for "Recently added".
- Series: 46 series, 1 to 12 seasons, specials (season 0), one series with an episode gap.
- Scale: config "live_extra" adds N filler channels in 80 groups (10,000+ channel lists).
- Provider size: config "profile": "large" adds build_large() on top: ~5,200 channels in 68 groups, ~40,000 movies in
  36 categories, ~45,000 series in 54 categories ("ENGLISH | TV SHOWS" alone 15,844), titles in several scripts.
"""
import random

SEED = 20261116

NHL = ["Anaheim Ducks", "Boston Bruins", "Buffalo Sabres", "Calgary Flames", "Carolina Hurricanes", "Chicago Blackhawks",
       "Colorado Avalanche", "Columbus Blue Jackets", "Dallas Stars", "Detroit Red Wings", "Edmonton Oilers", "Florida Panthers",
       "Los Angeles Kings", "Minnesota Wild", "Montreal Canadiens", "Nashville Predators", "New Jersey Devils",
       "New York Islanders", "New York Rangers", "Ottawa Senators", "Philadelphia Flyers", "Pittsburgh Penguins",
       "San Jose Sharks", "Seattle Kraken", "St. Louis Blues", "Tampa Bay Lightning", "Toronto Maple Leafs", "Utah Mammoth",
       "Vancouver Canucks", "Vegas Golden Knights", "Washington Capitals", "Winnipeg Jets"]
NBA = ["Atlanta Hawks", "Boston Celtics", "Brooklyn Nets", "Charlotte Hornets", "Chicago Bulls", "Cleveland Cavaliers",
       "Dallas Mavericks", "Denver Nuggets", "Detroit Pistons", "Golden State Warriors", "Houston Rockets", "Indiana Pacers",
       "LA Clippers", "Los Angeles Lakers", "Memphis Grizzlies", "Miami Heat", "Milwaukee Bucks", "Minnesota Timberwolves",
       "New Orleans Pelicans", "New York Knicks", "Oklahoma City Thunder", "Orlando Magic", "Philadelphia 76ers",
       "Phoenix Suns", "Portland Trail Blazers", "Sacramento Kings", "San Antonio Spurs", "Toronto Raptors", "Utah Jazz",
       "Washington Wizards"]
NFL = ["Arizona Cardinals", "Atlanta Falcons", "Baltimore Ravens", "Buffalo Bills", "Carolina Panthers", "Chicago Bears",
       "Cincinnati Bengals", "Cleveland Browns", "Dallas Cowboys", "Denver Broncos", "Detroit Lions", "Green Bay Packers",
       "Houston Texans", "Indianapolis Colts", "Jacksonville Jaguars", "Kansas City Chiefs", "Las Vegas Raiders",
       "Los Angeles Chargers", "Los Angeles Rams", "Miami Dolphins", "Minnesota Vikings", "New England Patriots",
       "New Orleans Saints", "New York Giants", "New York Jets", "Philadelphia Eagles", "Pittsburgh Steelers",
       "San Francisco 49ers", "Seattle Seahawks", "Tampa Bay Buccaneers", "Tennessee Titans", "Washington Commanders"]
SOCCER = ["Arsenal", "Aston Villa", "Brighton", "Chelsea", "Everton", "Liverpool", "Manchester City", "Manchester United",
          "Newcastle United", "Tottenham Hotspur", "West Ham United", "Real Madrid", "FC Barcelona", "Bayern Munich",
          "Borussia Dortmund", "Paris Saint-Germain", "Juventus", "Inter Milan"]


class Channel:
    def __init__(self, cid, name, group, epg=None, archive=0, dead=None, logo=True, kind="generic", quality=None):
        self.id, self.name, self.group, self.epg = cid, name, group, epg
        self.archive, self.dead, self.logo, self.kind, self.quality = archive, dead, logo, kind, quality


class Movie:
    def __init__(self, mid, title, year, group, genre, rating, plot, director, cast, minutes, added, video, ext="mp4", poster=True, adult=False):
        self.id, self.title, self.year, self.group, self.genre = mid, title, year, group, genre
        self.rating, self.plot, self.director, self.cast, self.minutes = rating, plot, director, cast, minutes
        self.added, self.video, self.ext, self.poster, self.adult = added, video, ext, poster, adult


class Series:
    def __init__(self, sid, title, group, genre, rating, plot, seasons, year, adult=False):
        self.id, self.title, self.group, self.genre, self.rating = sid, title, group, genre, rating
        self.plot, self._seasons, self.year, self.adult = plot, seasons, year, adult
        self.lazy = seasons is None   # large catalogue: episodes made on demand, left out of the plain M3U

    @property
    def seasons(self):
        """{season: [episode numbers]}. Series of the large catalogue get theirs on first use (made from the id)."""
        if self._seasons is None:
            r = random.Random(self.id)
            self._seasons = {s: list(range(1, r.choice([4, 6, 8, 10, 13, 22]) + 1)) for s in range(1, r.choice([1, 1, 1, 2, 3, 5, 8]) + 1)}
        return self._seasons


ADJ = ["Silent", "Last", "Broken", "Golden", "Hidden", "Crimson", "Frozen", "Endless", "Electric", "Distant", "Burning",
       "Lonely", "Midnight", "Savage", "Velvet", "Wild", "Hollow", "Iron", "Paper", "Scarlet", "Northern", "Shattered"]
NOUN = ["Harbor", "Echo", "Kingdom", "Signal", "Orchard", "Frontier", "Mirror", "Voyage", "Protocol", "Garden", "Empire",
        "Witness", "Horizon", "Lantern", "Canyon", "Promise", "Circuit", "Tide", "Verdict", "Compass", "Summit", "Archive"]
FIRST = ["Ava", "Liam", "Noah", "Mia", "Elena", "Omar", "Priya", "Jonas", "Chloé", "Mateo", "Hana", "Kofi", "Ingrid",
         "Ravi", "Sofia", "Lucas", "Amara", "Yusuf", "Freya", "Diego"]
LAST = ["Hart", "Novak", "Okafor", "Lindqvist", "Moreau", "Kapoor", "Silva", "Brennan", "Yilmaz", "Fischer", "Tanaka",
        "Dubois", "Mensah", "Costa", "Weber", "Larsen", "Haddad", "Romano", "Ivanova", "Quinn"]
GENRE_PLOT = {
    "Action": "A retired agent is pulled back for one last job when an old enemy resurfaces.",
    "Comedy": "Two rival wedding planners are forced to organise the same chaotic weekend.",
    "Drama": "A family gathers for the first time in ten years and old secrets come to light.",
    "Horror": "A night shift at an abandoned hospital turns into a fight to see the morning.",
    "Sci-Fi": "The crew of a deep-space station receives a signal from a ship lost a century ago.",
    "Family": "A girl and her talking dog set out to find the town's missing lighthouse keeper.",
    "Documentary": "A year with the rangers who protect one of the last wild river valleys.",
    "Thriller": "A juror begins to suspect that the case she is deciding was staged from the start.",
    "Romance": "A translator and a chef keep meeting by accident in the same Lisbon tram.",
    "Animation": "A paper lantern comes to life and travels across the city before the festival ends.",
}


def _person(r):
    return r.choice(FIRST) + " " + r.choice(LAST)


def build(live_extra=0, profile="small"):
    """The catalogue: (channels, movies, series). [profile] "large" adds a provider-sized catalogue on top (see build_large)."""
    ch, mv, se = build_small(live_extra)
    if profile == "large":
        build_large(ch, mv, se)
    return ch, mv, se


def build_small(live_extra=0):
    r = random.Random(SEED)
    ch, cid = [], [1000]

    def add(name, group, kind="generic", epg=True, archive=0, dead=None, logo=True, quality=None):
        cid[0] += 1
        c = Channel(cid[0], name, group, ("ch%d.mock" % cid[0]) if epg else None, archive, dead, logo, kind, quality)
        ch.append(c)
        return c

    # Bundled qualities: the same channel as HD, FHD and 4K
    for base, grp, kind in [("SPORT ARENA 1", "SPORTS | SOCCER", "sport"), ("SPORT ARENA 2", "SPORTS | SOCCER", "sport"),
                            ("WORLD NEWS 24", "NEWS", "news"), ("NATURE WILD", "DOCUMENTARIES", "doc"),
                            ("CINEMA ONE", "MOVIES 24/7", "movies")]:
        for q in ["HD", "FHD", "4K"]:
            add("%s %s" % (base, q), grp, kind, archive=3 if kind in ("sport", "news") else 0, quality=q)
    for n in range(1, 9):
        add("FOOTBALL PLUS %d HD" % n, "SPORTS | SOCCER", "sport", archive=2)
    # Event channels name both teams (match only on the day the game really is on)
    for a, b in [("Arsenal", "Tottenham Hotspur"), ("Liverpool", "Manchester City"), ("Real Madrid", "FC Barcelona")]:
        add("EVENT 1: %s vs %s" % (a, b), "SPORTS | EVENTS", "sport")
    for t in NHL:
        add("NHL %s - LIVE" % t.upper(), "SPORTS | HOCKEY", "team:" + t)
    for n in range(1, 6):
        add("NHL REPLAY %d" % n, "SPORTS | HOCKEY", "sport")
    add("NHL CENTRE ICE FULL PACKAGE", "SPORTS | HOCKEY", "sport")
    add("AHL ABBOTSFORD CANUCKS", "SPORTS | HOCKEY", "sport")   # names "Canucks" but not "Vancouver Canucks": must not match
    for t in NBA:
        add("NBA | %s - LIVE" % t.upper(), "SPORTS | BASKETBALL", "team:" + t)
    for t in NFL:
        add("NFL %s" % t.upper(), "SPORTS | FOOTBALL", "team:" + t)
    for n in range(1, 4):
        add("CRICKET LIVE %d" % n, "SPORTS | CRICKET", "sport", archive=2)
    for n in ["MOTOR SPORT TV", "TENNIS CENTRE COURT", "GOLF CHANNEL PLUS", "FIGHT NIGHT TV", "SPORTS NEWS NOW"]:
        add(n, "SPORTS | OTHER", "sport")

    for n in ["BUSINESS NEWS", "WEATHER NOW", "GLOBAL REPORT", "PARLIAMENT LIVE", "CITY NEWS 7", "BREAKING 24"]:
        add(n, "NEWS", "news", archive=7)
    for n in ["CARTOON FUN", "KIDS PLANET", "JUNIOR TV", "TOON TOWN", "BABY TV CLASSIC", "TEEN ZONE"]:
        add(n, "KIDS", "kids")
    for n in ["HITS MUSIC HD", "ROCK STAGE", "CLASSIC FM TV", "LATINO BEATS", "DANCE FLOOR 4K"]:
        add(n, "MUSIC", "music")
    for n in ["HISTORY VAULT", "SCIENCE LAB", "OCEAN DEEP", "TRAVEL & FOOD"]:
        add(n, "DOCUMENTARIES", "doc")
    for n in ["ACTION MOVIES 24/7", "COMEDY MOVIES 24/7", "HORROR MOVIES 24/7", "FAMILY MOVIES 24/7"]:
        add(n, "MOVIES 24/7", "movies")
    for city in ["NEW YORK", "LOS ANGELES", "CHICAGO", "HOUSTON", "MIAMI", "SEATTLE", "DENVER", "BOSTON"]:
        add("CITY 7 %s" % city, "ENGLISH | USA")
        add("CHANNEL 4 %s" % city, "ENGLISH | USA")
    for city in ["LONDON", "MANCHESTER", "GLASGOW", "CARDIFF", "BELFAST"]:
        add("REGIONAL ONE %s" % city, "ENGLISH | UK")
    for city in ["TORONTO", "VANCOUVER", "MONTREAL", "CALGARY", "OTTAWA"]:
        add("NORTH TV %s" % city, "ENGLISH | CANADA")
    for n in ["DAS ERSTE MOCK", "ZWEI TV", "SPORT DEUTSCHLAND", "NACHRICHTEN 24", "KINDERKANAL", "KRIMI KANAL"]:
        add("DE: " + n, "DE | DEUTSCHLAND")
    for n in ["FRANCE UNE", "INFO CONTINU", "SPORT FRANCE", "CINÉ CLUB", "JEUNESSE TV"]:
        add("FR: " + n, "FR | FRANCE")
    for n in ["قناة الأخبار", "الرياضية HD", "أطفال TV", "دراما العرب", "AE NEWS FHD"]:
        add(n, "AR | ARABIC")
    for n in ["समाचार 24", "बॉलीवुड हिट्स", "क्रिकेट लाइव", "STAR GOLD MOCK HD", "JAI HIND MOCK"]:
        add(n, "HI | HINDI")
    for n in ["HABER TÜRK MOCK", "SPOR ŞAMPİYON", "ÇOCUK KANALI", "DİZİ TV", "MÜZİK GÜNEŞ"]:
        add(n, "TR | TÜRKİYE")
    for n in range(1, 4):
        add("ADULT CHANNEL %d" % n, "XXX | ADULT", "adult", epg=False, logo=False)
    # Parser and UI edge cases
    add("ULTRA LONG CHANNEL NAME THAT KEEPS GOING TO TEST ELLIPSIS AND WRAPPING IN EVERY LIST AND CARD OF THE APP HD", "TEST | EDGE CASES")
    add("🎬 CINEMA CLUB", "TEST | EDGE CASES", "movies")
    add('NEWS, WEATHER & "TRAFFIC"', "TEST | EDGE CASES", "news")
    add("DUPLICATE NAME", "TEST | EDGE CASES")
    add("DUPLICATE NAME", "TEST | EDGE CASES")
    add("NO LOGO NO GUIDE", "TEST | EDGE CASES", epg=False, logo=False)
    add("NO GROUP CHANNEL", "")
    add("DEAD LINK 404", "TEST | DEAD LINKS", dead=404)
    add("DEAD LINK 503", "TEST | DEAD LINKS", dead=503)
    add("DEAD LINK STALL", "TEST | DEAD LINKS", dead="stall")

    for n in range(1, live_extra + 1):
        cid[0] += 1
        ch.append(Channel(cid[0], "FILLER CHANNEL %05d" % n, "FILLER | G%02d" % (1 + n % 80), None, 0, None, False))

    # Movies
    movies, mid = [], [5000]
    now = 1794880000   # 2026-11-16, fixed so "added" stays stable

    def movie(title, year, group, genre, video="fhd", ext="mp4", poster=True, adult=False, added=None):
        mid[0] += 1
        m = Movie(mid[0], title, year, group, genre, round(r.uniform(4.2, 8.9), 1), GENRE_PLOT.get(genre, GENRE_PLOT["Drama"]),
                  _person(r), [_person(r) for _ in range(5)], r.choice([84, 92, 101, 109, 118, 126, 142]),
                  added if added is not None else now - r.randint(0, 120) * 86400 - r.randint(0, 86399), video, ext, poster, adult)
        movies.append(m)
        return m

    cats = [("EN | ACTION", "Action"), ("EN | COMEDY", "Comedy"), ("EN | DRAMA", "Drama"), ("EN | HORROR", "Horror"),
            ("EN | SCI-FI", "Sci-Fi"), ("EN | KIDS & FAMILY", "Family"), ("EN | DOCUMENTARY", "Documentary"),
            ("EN | THRILLER", "Thriller"), ("EN | ROMANCE", "Romance"), ("EN | ANIMATION", "Animation")]
    used = set()
    for grp, genre in cats:
        for _ in range(24):
            while True:
                t = "The %s %s" % (r.choice(ADJ), r.choice(NOUN))
                if t not in used:
                    used.add(t); break
            movie(t, r.randint(1985, 2026), grp, genre, video=r.choice(["fhd", "fhd", "hd", "wide"]),
                  ext=r.choice(["mp4", "mp4", "mp4", "mkv"]), poster=r.random() > 0.05)
    # The same 12 films in 4K (cinema-wide, cropped: 3828x1596) and in FHD; and in EN and FR groups
    picks = [m for m in movies[:120:10]]
    for m in picks:
        movie(m.title, m.year, "4K | UHD MOVIES", m.genre, video="uhd_crop")
        movie(m.title, m.year, "FR | FILMS", m.genre)
    for t in ["Night Guardian", "Night Guardian Returns", "Night Guardian: Origins", "The Night Guardian Files", "Lego Night Guardian"]:
        movie(t, r.randint(1995, 2025), "EN | ACTION", "Action")
    for n in range(1, 6):
        movie("Mock Bollywood Hit %d" % n, 2020 + n, "HI | BOLLYWOOD", "Drama")
        movie("Der Mock Film %d" % n, 2018 + n, "DE | FILME", "Thriller")
    for n in range(1, 4):
        movie("Adult Movie %d" % n, 2024, "XXX | ADULT MOVIES", "Adult", adult=True, poster=False)
    # Latest: added in the last days, newest last in the provider's order (the app sorts by "added")
    for n in range(1, 13):
        movie("Fresh Release %02d" % n, 2026, "EN | LATEST", r.choice(list(GENRE_PLOT)), added=now - (13 - n) * 3600 * 7)

    # T-531: one movie in categories that write the language out, one with the subtitle language behind it, one with a short tag
    for grp in ["URDU | MOVIES", "MALAYALAM | LATEST", "BANGLA | MOVIES", "PUNJABI | ENG SUBTITLE", "HI | BOLLYWOOD"]:
        movie("Four Rivers", 2022, grp, "Drama")

    # Series
    series, sid = [], [8000]

    def show(title, group, genre, seasons, adult=False):
        sid[0] += 1
        series.append(Series(sid[0], title, group, genre, round(r.uniform(5.5, 9.4), 1), GENRE_PLOT.get(genre, GENRE_PLOT["Drama"]),
                             seasons, r.randint(2005, 2026), adult))

    for grp, genre, n in [("EN | DRAMA SERIES", "Drama", 10), ("EN | COMEDY SERIES", "Comedy", 8), ("EN | KIDS SERIES", "Animation", 6),
                          ("EN | DOCUSERIES", "Documentary", 5), ("DE | SERIEN", "Thriller", 4), ("HI | WEB SERIES", "Drama", 4)]:
        for _ in range(n):
            while True:
                t = "%s %s" % (r.choice(ADJ), r.choice(NOUN))
                if t not in used:
                    used.add(t); break
            seasons = {s: list(range(1, r.choice([6, 8, 10, 13, 22]) + 1)) for s in range(1, r.choice([1, 1, 2, 3, 5]) + 1)}
            show(t, grp, genre, seasons)
    show("The Long Saga", "EN | DRAMA SERIES", "Drama", {s: list(range(1, 11)) for s in range(1, 13)})        # 12 seasons
    show("Specials Included", "EN | COMEDY SERIES", "Comedy", {0: [1, 2], 1: list(range(1, 9)), 2: list(range(1, 9))})
    show("Episode Gap", "EN | DRAMA SERIES", "Drama", {1: [1, 2, 3, 5, 6, 9]})                                 # missing 4, 7, 8
    show("Single Pilot", "EN | DRAMA SERIES", "Drama", {1: [1]})
    show("Night Guardian: The Series", "EN | DRAMA SERIES", "Action", {1: list(range(1, 11)), 2: list(range(1, 11))})
    show("Adult Series", "XXX | ADULT SERIES", "Adult", {1: [1, 2]}, adult=True)
    # T-530: a movie and a series in several languages, each an entry of its own; the English movie also in 4K
    for grp in ["EN | ACTION", "DE | FILME", "FR | FILMS", "HI | BOLLYWOOD", "TR | FILMLER", "ES | PELICULAS"]:
        movie("Seven Tongues", 2021, grp, "Action")
    movie("Seven Tongues", 2021, "EN | ACTION", "Action", video="uhd_crop")
    for grp, last in [("EN | DRAMA SERIES", 8), ("DE | SERIEN", 8), ("FR | SERIES", 4)]:
        show("Border Radio", grp, "Drama", {1: list(range(1, last + 1))})
        series[-1].year = 2022
    return ch, movies, series


# Large catalogue ------------------------------------------------------------------------------------------------------
# Shaped like a big Stalker/Xtream provider: category names in "LANGUAGE | KIND" style, a few huge categories and many
# small ones, the same show in more than one category, titles in several scripts. Sizes of the first series categories
# follow a real portal seen in testing (December 2026); all titles are invented.
LARGE_SERIES = [("ENGLISH | TV SHOWS", 15844), ("ENGLISH | K-DRAMAS", 108), ("DOCUMENTARIES | SERIES", 1638),
                ("DOCUMENTARIES | MOVIES", 7145), ("KIDS | TV SHOWS", 1146), ("ANIME | SERIES", 671),
                ("HINDI | TV SHOWS", 1417), ("HINDI | WEB SERIES", 2072), ("HINDI | WEB SERIES (18+)", 743),
                ("HINDI DUB | ENG SERIES", 764), ("HINDI DUB | KOREAN SERIES", 322), ("HINDI DUB | TURKISH SERIES", 94)]
LARGE_SERIES_MORE = ["ARABIC | SERIES", "ARABIC | RAMADAN", "TURKISH | DIZI", "SPANISH | SERIES", "LATINO | NOVELAS",
                     "FRENCH | SÉRIES", "GERMAN | SERIEN", "ITALIAN | SERIE TV", "PORTUGUESE | SÉRIES", "POLISH | SERIALE",
                     "RUSSIAN | СЕРИАЛЫ", "GREEK | ΣΕΙΡΕΣ", "PUNJABI | WEB SERIES", "TAMIL | WEB SERIES", "TELUGU | WEB SERIES",
                     "MALAYALAM | WEB SERIES", "URDU | DRAMAS", "PAKISTANI | DRAMAS", "BANGLA | WEB SERIES",
                     "KOREAN | DRAMAS", "CHINESE | DRAMAS", "JAPANESE | DRAMAS", "FILIPINO | SERIES", "PERSIAN | SERIES",
                     "KURDISH | SERIES", "ALBANIAN | SERIES", "EX-YU | SERIJE", "ROMANIAN | SERIALE", "HUNGARIAN | SOROZATOK",
                     "DUTCH | SERIES", "NORDIC | SERIES", "AFRICAN | SERIES", "CARIBBEAN | SERIES", "ENGLISH | REALITY TV",
                     "ENGLISH | SITCOMS", "ENGLISH | CLASSIC TV", "ENGLISH | MINISERIES", "ENGLISH | CRIME SERIES",
                     "ENGLISH | SCI-FI SERIES", "ENGLISH | TALK SHOWS", "SPORTS | DOCUSERIES", "4K | SERIES"]
LARGE_MOVIES = [("ENGLISH | MOVIES", 12480), ("ENGLISH | 4K MOVIES", 2310), ("ENGLISH | NEW RELEASES", 214),
                ("HINDI | MOVIES", 6532), ("HINDI DUB | ENG MOVIES", 1890), ("DOCUMENTARIES | MOVIES", 845),
                ("KIDS | MOVIES", 1322), ("ANIME | MOVIES", 402)]
LARGE_MOVIES_MORE = ["ARABIC | MOVIES", "TURKISH | FILMLER", "SPANISH | PELÍCULAS", "FRENCH | FILMS", "GERMAN | FILME",
                     "ITALIAN | FILM", "PORTUGUESE | FILMES", "PUNJABI | MOVIES", "TAMIL | MOVIES", "TELUGU | MOVIES",
                     "MALAYALAM | MOVIES", "KANNADA | MOVIES", "MARATHI | MOVIES", "BANGLA | MOVIES", "URDU | MOVIES",
                     "KOREAN | MOVIES", "CHINESE | MOVIES", "JAPANESE | MOVIES", "PERSIAN | MOVIES", "RUSSIAN | ФИЛЬМЫ",
                     "ENGLISH | CHRISTMAS", "ENGLISH | HORROR", "ENGLISH | COMEDY", "ENGLISH | ACTION", "ENGLISH | CLASSICS",
                     "ENGLISH | WESTERN", "ENGLISH | STAND-UP", "XXX | ADULT MOVIES (LARGE)"]
LARGE_LIVE = ["UK | ENTERTAINMENT", "UK | SPORTS", "UK | NEWS", "UK | KIDS", "UK | MOVIES", "UK | DOCUMENTARIES",
              "US | ENTERTAINMENT", "US | SPORTS", "US | NEWS", "US | LOCALS", "US | MOVIES", "CA | ENTERTAINMENT",
              "CA | SPORTS", "CA | NEWS", "IN | HINDI", "IN | PUNJABI", "IN | TAMIL", "IN | TELUGU", "IN | MALAYALAM",
              "IN | SPORTS", "IN | NEWS", "PK | ENTERTAINMENT", "PK | NEWS", "AR | MBC STYLE", "AR | NEWS", "AR | SPORTS",
              "AR | KIDS", "TR | ULUSAL", "TR | SPOR", "DE | VOLLPROGRAMM", "DE | SPORT", "FR | GÉNÉRALISTES", "FR | SPORT",
              "ES | GENERALISTAS", "ES | DEPORTES", "IT | GENERALISTI", "PT | GENERALISTAS", "NL | ALGEMEEN", "PL | OGÓLNE",
              "RO | GENERALE", "EX-YU | KANALI", "GR | ΓΕΝΙΚΑ", "RU | ОБЩИЕ", "KR | DRAMA", "CN | 综合", "JP | 総合",
              "PH | ENTERTAINMENT", "AF | ENTERTAINMENT", "CARIBBEAN | CHANNELS", "LATINO | CANALES",
              "SPORTS | NFL GAME PASS", "SPORTS | NBA LEAGUE PASS", "SPORTS | NHL CENTRE ICE", "SPORTS | MLB EXTRA",
              "SPORTS | PPV EVENTS", "SPORTS | CRICKET", "SPORTS | RUGBY", "SPORTS | MOTORSPORT", "SPORTS | BOXING & UFC",
              "SPORTS | TENNIS", "SPORTS | GOLF", "MUSIC | 24/7", "RADIO | STATIONS", "RELIGIOUS | CHANNELS",
              "24/7 | SERIES", "24/7 | MOVIES", "4K | UHD CHANNELS", "XXX | ADULT LIVE"]
LIVE_KIND = {"SPORT": "sport", "NEWS": "news", "KIDS": "kids", "MOVIES": "movies", "DOCUMENT": "doc", "MUSIC": "music",
             "XXX": "adult"}
SUFFIX = ["Chronicles", "Files", "Diaries", "Nights", "Stories", "Club", "Academy", "Project", "Legacy", "Hospital",
          "Detectives", "Kitchen", "Island", "Station", "Brothers", "Sisters", "Family", "Squad", "Agency", "Hotel", ""]
SCRIPT_TITLES = {"ARABIC": ["الحارة", "باب الشمس", "ليالي الصيف"], "HINDI": ["सपनों का घर", "रिश्ते", "नई सुबह"],
                 "RUSSIAN": ["Тихая гавань", "Северный ветер"], "GREEK": ["Το σπίτι", "Καλοκαίρι"],
                 "KOREAN": ["봄날의 약속", "푸른 바다"], "CHINESE": ["长安之夜", "春风"], "JAPANESE": ["夏の終わり", "東京物語"],
                 "PERSIAN": ["خانه ما"], "URDU": ["محبت", "نئی راہ"], "TURKISH": ["Gönül Dağı", "Yalı Çapkını Mock"]}


def _sizes(r, names, total_rest):
    """Sizes for [names]: a long tail (most small, a few in the hundreds) adding up to about [total_rest]."""
    w = [r.paretovariate(1.3) for _ in names]
    s = sum(w)
    return [max(3, int(total_rest * x / s)) for x in w]


def build_large(ch, mv, se):
    """Adds the provider-sized catalogue to the small one: ~5,200 channels, ~40,000 movies, ~45,000 series."""
    r = random.Random(SEED + 1)
    now = 1794880000

    def title(lang_group, n):
        lang = lang_group.split(" |")[0].split(" ")[0]
        if lang in SCRIPT_TITLES and n % 3 == 0:
            return "%s %d" % (r.choice(SCRIPT_TITLES[lang]), n)
        t = "%s %s %s" % (r.choice(ADJ), r.choice(NOUN), r.choice(SUFFIX))
        return t.strip() + ("" if n % 7 else " (%d)" % r.randint(1960, 2026))

    # Live: 68 groups, 40-110 channels each, some with HD/FHD/4K variants, guide ids for about a third
    cid = 60000
    for g in LARGE_LIVE:
        kind = next((v for k, v in LIVE_KIND.items() if k in g), "generic")
        for n in range(r.randint(40, 110)):
            cid += 1
            base = "%s %s %d" % (g.split(" | ")[0], r.choice(NOUN).upper(), n + 1)
            q = r.choice([None, None, "HD", "FHD", "4K"]) if kind != "adult" else None
            ch.append(Channel(cid, base + (" " + q if q else ""), g, ("l%d.mock" % cid) if n % 3 == 0 and kind != "adult" else None,
                              r.choice([0, 0, 0, 2, 7]) if kind in ("sport", "news") else 0, None, n % 9 != 0, kind, q))

    # Movies: the fixed big categories, then a long tail
    mid = 100000
    named = LARGE_MOVIES + list(zip(LARGE_MOVIES_MORE, _sizes(r, LARGE_MOVIES_MORE, 14000)))
    genres = list(GENRE_PLOT)
    for g, size in named:
        adult = g.startswith("XXX")
        for n in range(size):
            mid += 1
            genre = "Adult" if adult else r.choice(genres)
            mv.append(Movie(mid, title(g, n), r.randint(1950, 2026), g, genre, round(r.uniform(2.5, 9.3), 1),
                            GENRE_PLOT.get(genre, GENRE_PLOT["Drama"]), _person(r), [_person(r) for _ in range(3)],
                            r.choice([84, 92, 101, 109, 118, 126, 142, 171]), now - r.randint(0, 3650) * 86400,
                            r.choice(["fhd", "fhd", "hd", "wide"]) if "4K" not in g else "uhd_crop",
                            r.choice(["mp4", "mp4", "mkv"]), r.random() > 0.08, adult))

    # Series: the portal's 12 categories, then 42 more; 1 in 25 shows also sits in a second category (same title)
    sid = 20000
    named = LARGE_SERIES + list(zip(LARGE_SERIES_MORE, _sizes(r, LARGE_SERIES_MORE, 13000)))
    for g, size in named:
        adult = "18+" in g
        for n in range(size):
            sid += 1
            genre = r.choice(genres)
            se.append(Series(sid, title(g, n), g, genre, round(r.uniform(3.0, 9.5), 1), GENRE_PLOT.get(genre, GENRE_PLOT["Drama"]),
                             None, r.randint(1970, 2026), adult))
    first = [s for s in se if s.group == "ENGLISH | TV SHOWS"]
    for s in first[::25][:400]:
        sid += 1
        se.append(Series(sid, s.title, "HINDI DUB | ENG SERIES", s.genre, s.rating, s.plot, None, s.year))


# TV guide -------------------------------------------------------------------------------------------------------------
SHOWS = {
    "news": ["Morning Briefing", "World Today", "Market Watch", "Weather Update", "Evening News", "Late Edition", "Headlines"],
    "kids": ["Bunny Builders", "Space Pups", "The Tiny Explorers", "Puzzle Patrol", "Cartoon Morning", "Ocean Friends"],
    "music": ["Top 40 Countdown", "Unplugged Session", "Throwback Hits", "Live from the Arena", "Night Mix"],
    "doc": ["Planet Seasons", "Engineering Giants", "Ancient Cities", "Life in the Deep", "Wild Kitchens"],
    "movies": ["Feature Film: The Silent Harbor", "Feature Film: Iron Promise", "Classic Cinema", "Movie Marathon"],
    "sport": ["Matchday Live", "Sports Centre", "Highlights Show", "Pre-Game Analysis", "Classic Matches", "Studio Talk"],
    "generic": ["Talk of the Town", "Home Makeover", "Quiz Night", "Crime Files", "Cooking Duel", "Late Show"],
}


def guide(c, start, end):
    """Shows of channel [c] between unix times [start] and [end]: list of (start, stop, title, description, category)."""
    r = random.Random(c.id * 7919 + start // 86400)
    t = start - start % 1800
    out = []
    team = c.kind[5:] if c.kind.startswith("team:") else None
    pool = SHOWS.get(c.kind, SHOWS["generic"]) if not team else None
    league = NHL if team in NHL else NBA if team in NBA else NFL
    while t < end:
        dur = r.choice([1800, 3600, 3600, 5400, 7200])
        if team:
            hour = (t // 3600) % 24
            if hour in (0, 1, 2, 3, 23):
                opp = r.choice([x for x in league if x != team])
                title, cat, dur = "%s vs %s" % (team, opp), "Sports", 10800
                desc = "Live: %s host the %s." % (team, opp)
            else:
                title, cat = r.choice(["%s Pre-Game" % team, "%s Classics" % team, "%s Magazine" % team]), "Sports"
                desc = "Everything about the %s." % team
        else:
            title = r.choice(pool)
            cat = {"news": "News", "kids": "Kids", "music": "Music", "doc": "Documentary", "movies": "Movie", "sport": "Sports"}.get(c.kind, "Entertainment")
            desc = "%s on %s." % (title, c.name)
        out.append((t, t + dur, title, desc, cat))
        t += dur
    return out
