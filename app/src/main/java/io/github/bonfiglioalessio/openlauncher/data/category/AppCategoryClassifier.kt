package io.github.bonfiglioalessio.openlauncher.data.category

/**
 * Rule-based classifier that maps an installed app (package name + visible label)
 * to one of [AppCategory]s.
 *
 * Order of evaluation:
 *  1. exact package rules ([PACKAGE_RULES]);
 *  2. package/label substring rules ([KEYWORD_RULES]);
 *  3. [AppCategory.OTHER] when nothing matches.
 *
 * Never throws: blank or odd input simply falls through to [AppCategory.OTHER].
 */
object AppCategoryClassifier {

    private val PACKAGE_RULES: Map<String, AppCategory> = buildMap {
        fun put(category: AppCategory, vararg packages: String) {
            packages.forEach { put(it, category) }
        }

        // AI assistants
        put(
            AppCategory.AI,
            "com.openai.chatgpt",
            "com.anthropic.claude",
            "com.google.android.apps.bard",
            "com.google.android.apps.labs.language.tailwind",
            "com.deepseek.chat",
            "ai.perplexity.app.android",
            "com.perplexity.app.android",
            "ai.x.grok",
            "com.microsoft.copilot",
            "com.github.android",
            "com.pri.aimemory",
            "com.pri.aitext",
            "com.pri.chatagent",
        )

        // Browsers and the web
        put(
            AppCategory.INTERNET,
            "com.android.chrome",
            "com.brave.browser",
            "org.mozilla.firefox",
            "org.mozilla.firefox_beta",
            "com.opera.browser",
            "com.opera.mini.native",
            "com.yandex.browser",
            "com.microsoft.emmx",
            "com.duckduckgo.mobile.android",
            "mark.via",
            "mark.via.gp",
            "com.google.android.googlequicksearchbox",
            "com.agaruppa.mynews",
            "com.google.android.apps.magazines",
        )

        // Messengers
        put(
            AppCategory.MESSENGERS,
            "com.whatsapp",
            "com.whatsapp.w4b",
            "org.telegram.messenger",
            "org.telegram.messenger.web",
            "org.thoughtcrime.securesms",
            "com.viber.voip",
            "com.discord",
            "com.Slack",
            "com.microsoft.teams",
            "com.google.android.apps.messaging",
            "com.google.android.apps.tachyon",
            "com.google.android.apps.dynamite",
            "com.facebook.orca",
            "com.instagram.android.messenger",
        )

        // Social networks
        put(
            AppCategory.SOCIAL,
            "com.instagram.android",
            "com.facebook.katana",
            "com.facebook.lite",
            "com.twitter.android",
            "com.zhiliaoapp.musically",
            "com.ss.android.ugc.trill",
            "com.reddit.frontpage",
            "com.vkontakte.android",
            "com.linkedin.android",
            "com.snapchat.android",
            "com.pinterest",
            "flipboard.app",
            "com.threads.app",
            "org.joinmastodon.android",
        )

        // Mail
        put(
            AppCategory.MAIL,
            "com.google.android.gm",
            "com.microsoft.office.outlook",
            "ch.protonmail.android",
            "me.proton.android.mail",
            "org.mozilla.thunderbird",
            "com.yandex.mail",
            "ru.mail.mailapp",
            "com.samsung.android.email.provider",
        )

        // Banks and finance
        put(
            AppCategory.BANKS,
            "ru.sberbankmobile",
            "com.idamob.tinkoff.android",
            "ru.tinkoff.invest",
            "com.revolut.revolut",
            "com.transferwise.android",
            "com.paypal.android.p2pmobile",
            "com.google.android.apps.nbu.paisa.user",
            "com.alfa.bank.android.app",
            "ua.com.monobank",
            "com.bbva.nxt",
            "com.bankofamerica.cashpromobile",
            "com.chase.sig.android",
        )

        // Photo and camera
        put(
            AppCategory.PHOTO,
            "com.google.android.apps.photos",
            "com.niksoftware.snapseed",
            "com.mediatek.camera",
            "com.flir.myflir.s62",
            "com.endoscope.otgcamera",
            "com.vidure.fitcamx",
            "com.android.camera",
            "com.android.camera2",
            "com.sec.android.gallery3d",
            "com.oneplus.camera",
            "com.miui.gallery",
        )

        // Music and audio
        put(
            AppCategory.MUSIC,
            "com.google.android.apps.youtube.music",
            "com.android.fmradio",
            "tunein.player",
            "tv.plex.labs.plexamp",
            "com.spotify.music",
            "com.soundcloud.android",
            "com.amazon.mp3",
            "com.deezer.android.app",
            "com.apple.android.music",
        )

        // Video
        put(
            AppCategory.VIDEO,
            "com.google.android.youtube",
            "com.google.android.videos",
            "tv.pluto.android",
            "com.google.android.apps.subscriptions.red",
            "com.netflix.mediaclient",
            "com.plexapp.android",
            "org.videolan.vlc",
            "com.twitch.android.app",
            "com.disney.disneyplus",
        )

        // Maps and navigation
        put(
            AppCategory.MAPS,
            "com.google.android.apps.maps",
            "app.organicmaps",
            "com.google.earth",
            "ru.yandex.yandexmaps",
            "com.mapbox.mapbox",
            "com.here.app.maps",
        )

        // Shopping and stores
        put(
            AppCategory.SHOPPING,
            "com.android.vending",
            "com.amazon.mShop.android.shopping",
            "com.ebay.mobile",
            "ru.ozon.app.android",
            "com.wildberries.ru",
            "com.alibaba.aliexpresshd",
            "com.google.android.apps.books",
            "com.fdroid.fdroid",
            "org.fdroid.fdroid",
        )

        // Files, cloud storage and transfers
        put(
            AppCategory.FILES,
            "com.google.android.apps.nbu.files",
            "com.google.android.apps.docs",
            "com.google.android.apps.docs.editors.docs",
            "com.google.android.apps.docs.editors.sheets",
            "com.google.android.apps.docs.editors.slides",
            "com.tachibana.downloader",
            "dk.tacit.android.foldersync.lite",
            "com.pri.clonedata",
            "com.dropbox.android",
            "com.google.android.apps.docs.drive",
            "org.kiwix.kiwixmobile.standalone",
        )

        // Games
        put(
            AppCategory.GAMES,
            "com.pri.gamespace",
            "com.android.vending.games",
            "com.supercell.clashofclans",
            "com.roblox.client",
        )

        // Utilities and system tools
        put(
            AppCategory.UTILITIES,
            "com.android.deskclock",
            "com.android.settings",
            "com.android.soundrecorder",
            "com.android.pri.calculator",
            "com.android.stk",
            "com.anker.charging",
            "com.arjunarora.pix_you_cornflower_dark_icons",
            "com.arlosoft.macrodroid",
            "com.corfix.mobile",
            "com.dobest.onekeyclean",
            "com.dobest.securitycenter",
            "com.dobest.themecenter",
            "com.easycontrol.customercenter",
            "com.github.catfriend1.syncthingfork",
            "com.google.android.apps.adm",
            "com.google.android.apps.safetyhub",
            "com.google.android.apps.credentialmanager",
            "com.google.android.calendar",
            "com.google.android.contacts",
            "com.google.android.dialer",
            "com.google.android.keep",
            "com.google.android.apps.translate",
            "com.google.audio.hearing.visualization.accessibility.scribe",
            "com.minis.sysline",
            "com.openminis.app",
            "com.oceanwing.battery.cam",
            "com.oceanwing.soundcore",
            "com.gotron.remotecontrol",
            "com.pri.bluetoothspeak",
            "com.pri.childrenspace",
            "com.pri.compass",
            "com.pri.icebox",
            "com.pri.monitor",
            "com.pri.pedometer",
            "com.pri.recordai",
            "com.pri.toolbox",
            "com.srtc.source",
            "com.tailscale.ipn",
            "com.termux",
            "com.termux.boot",
            "com.vrem.wifianalyzer",
            "dev.imranr.obtainium",
            "ginlemon.iconpackstudio",
            "in.sunilpaulmathew.ashell",
            "io.github.samolego.canta",
            "io.heckel.ntfy",
            "moe.shizuku.privileged.api",
            "md.obsidian",
            "bitpit.launcher",
            "com.samsara.driver",
        )

        // Known "everything else"
        put(
            AppCategory.OTHER,
            "com.ubnt.usurvey",
        )
    }

    /** Checked in order; the first match wins. */
    private val KEYWORD_RULES: List<Pair<AppCategory, List<String>>> = listOf(
        AppCategory.AI to listOf(
            "chatgpt", "openai", "anthropic", "claude", "gemini", "bard", "perplexity",
            "deepseek", "copilot", "grok", "aimemory", "aitext", "chatagent", "нейросет",
        ),
        AppCategory.MESSENGERS to listOf(
            "whatsapp", "telegram", "signal", "viber", "discord", "slack", "teams",
            "messag", "tachyon", "dynamite", "мессендж",
        ),
        AppCategory.SOCIAL to listOf(
            "instagram", "facebook", "twitter", "tiktok", "musically", "reddit", "linkedin",
            "vkontakte", "snapchat", "pinterest", "mastodon", "flipboard", "threads",
        ),
        AppCategory.MAIL to listOf("gmail", "outlook", "protonmail", "thunderbird", "почта"),
        AppCategory.BANKS to listOf(
            "bank", "sberbank", "tinkoff", "revolut", "wise.android", "paypal", "monobank",
            "finans", "банк",
        ),
        AppCategory.PHOTO to listOf(
            "camera", "gallery", "photo", "snapseed", "selfie", "scanner", "фото",
        ),
        AppCategory.MUSIC to listOf(
            "music", "spotify", "soundcloud", "deezer", "fmradio", "podcast", "plexamp",
            "tunein", "аудио", "музык",
        ),
        AppCategory.VIDEO to listOf(
            "youtube", "video", "netflix", "plex", "vlc", "pluto", "twitch", "movie",
            "видео", "кино",
        ),
        AppCategory.MAPS to listOf(
            "maps", "organicmaps", "earth", "navigator", "yandexmaps", "карт", "навигац",
        ),
        AppCategory.SHOPPING to listOf(
            "shop", "store", "market", "amazon", "ebay", "ozon", "wildberries",
            "aliexpress", "vending", "покуп", "магазин",
        ),
        AppCategory.FILES to listOf(
            "file", "download", "foldersync", "drive", "dropbox", "cloud", "kiwix",
            "файл", "проводник",
        ),
        AppCategory.GAMES to listOf("game", "gamespace", "arcade", "puzzle", "игр"),
        AppCategory.INTERNET to listOf(
            "browser", "chrome", "firefox", "opera", "browser", "duckduckgo", "webapk",
            "webview", "internet", "searchbox", "браузер",
        ),
        AppCategory.UTILITIES to listOf(
            "settings", "deskclock", "clock", "calculator", "recorder", "cleaner", "security",
            "toolbox", "compass", "terminal", "termux", "launcher", "iconpack", "vpn",
            "proxy", "shizuku", "wifianalyzer", "bluetooth", "charging", "pedometer",
            "monitor", "keyboard", "translate", "calendar", "contacts", "dialer",
            "ashell", "obtainium", "fdroid", "ntfy", "sysline", "macrodroid", "syncthing",
        ),
    )

    /** Short tokens that only count as whole words (e.g. "ai" must not match "mail"). */
    private val WHOLE_WORD_AI = Regex("(^|[^a-z])ai([^a-z]|$)")

    /** Classifies an app; never throws, unknown apps land in [AppCategory.OTHER]. */
    fun classify(packageName: String?, label: String? = null): AppCategory {
        val pkg = packageName?.trim().orEmpty()
        if (pkg.isEmpty() && label.isNullOrBlank()) return AppCategory.OTHER

        PACKAGE_RULES[pkg]?.let { return it }

        val pkgLower = pkg.lowercase()
        val labelLower = label?.trim()?.lowercase().orEmpty()

        for ((category, keywords) in KEYWORD_RULES) {
            for (keyword in keywords) {
                if (pkgLower.contains(keyword) || labelLower.contains(keyword)) return category
            }
        }

        if (WHOLE_WORD_AI.containsMatchIn(pkgLower) || WHOLE_WORD_AI.containsMatchIn(labelLower)) {
            return AppCategory.AI
        }
        return AppCategory.OTHER
    }
}
