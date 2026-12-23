package io.github.bonfiglioalessio.openlauncher.data.category

/**
 * Folder categories used by the automatic app organiser.
 *
 * Declaration order is the order the folders get on Home (see [displayName], the folder name).
 * Names are user-visible folder names and are kept in English.
 *
 * [legacyNames] holds the folder names earlier builds used (Russian). The organiser renames a
 * folder found under a legacy name to [displayName] instead of creating a second folder, so apps
 * already filed keep living in the same folder.
 */
enum class AppCategory(
    val displayName: String,
    val legacyNames: List<String> = emptyList(),
) {
    AI("AI"),
    INTERNET("Internet", listOf("Интернет")),
    MESSENGERS("Messengers", listOf("Мессенджеры")),
    SOCIAL("Social", listOf("Соцсети")),
    MAIL("Mail", listOf("Почта")),
    BANKS("Finance", listOf("Банки")),
    PHOTO("Photo", listOf("Фото")),
    MUSIC("Music", listOf("Музыка")),
    VIDEO("Video", listOf("Видео")),
    MAPS("Maps", listOf("Карты")),
    SHOPPING("Shopping", listOf("Покупки")),
    FILES("Files", listOf("Файлы")),
    GAMES("Games", listOf("Игры")),
    UTILITIES("Tools", listOf("Утилиты")),
    OTHER("Other", listOf("Разное")),
}
