[English](README.md) | Русский

<p align="center">
  <img src="docs/icon.png" width="96" height="96" alt="Иконка Minis Launcher" />
</p>

<h1 align="center">Minis Launcher</h1>

<p align="center">
  Минималистичный быстрый лаунчер для Android на Kotlin и Jetpack Compose<br />
  <sub>Вертикальный список приложений · волна-рейка A–Z · ранжированный нечёткий поиск · виджеты, папки и уведомления · нижняя медиа-панель</sub>
</p>

<p align="center">
  <a href="https://github.com/agaruppa/minis-launcher/releases/latest"><img src="https://img.shields.io/github/v/release/agaruppa/minis-launcher?label=Release&color=111111" alt="Последний релиз" /></a>
  <a href="LICENSE"><img src="https://img.shields.io/badge/License-GPL--3.0-blue.svg" alt="Лицензия: GPL-3.0" /></a>
  <img src="https://img.shields.io/badge/Android-8.0%2B-3DDC84" alt="Android 8.0+" />
</p>

> **Не в официальном каталоге F-Droid**
>
> Приложения бесплатные, сделаны не для заработка — я просто хотел ими поделиться. В официальный каталог F-Droid они не попали: там требуют минимум полгода публичной разработки, а в эти игры я не играю. Подавать туда снова не буду. Приложения распространяются только из моего репозитория: кто хочет — ставит оттуда, кому не подходит — проходит мимо.
>
> Репозиторий: https://agaruppa.github.io/fdroid/

## Скачать

Подписанный APK — на странице [GitHub Releases](https://github.com/agaruppa/minis-launcher/releases/latest):

```text
https://github.com/agaruppa/minis-launcher/releases/latest
```

Ещё он есть в нашем собственном F-Droid-репозитории: <https://agaruppa.github.io/fdroid/repo>

На странице релиза указана и контрольная сумма SHA-256. Установите APK и выберите **Minis Launcher** как системный лаунчер (Настройки → Приложения → Приложения по умолчанию → Главный экран).

> [!NOTE]
> Minis Launcher ставится отдельным пакетом (`io.github.agaruppa.minislauncher`) рядом с другими лаунчерами. Настройки, избранное и папки автоматически не переносятся: экспортируйте резервную копию из старого лаунчера (Настройки → Резервная копия → Экспорт) и импортируйте её в Minis Launcher (Настройки → Резервная копия → Импорт).

> [!NOTE]
> Доступ к уведомлениям не обязателен: он нужен только для нижнего медиаплеера и счётчиков уведомлений, которые живут в памяти и никуда не пишутся (без аналитики, без записи на диск).

## Скриншоты

<table>
  <tr>
    <td align="center"><img src="docs/screenshots/home.png" width="240" alt="Главный экран: часы, погода, плашки-хабы и список категорий" /><br /><sub><b>Главный экран</b></sub></td>
    <td align="center"><img src="docs/screenshots/folder-card.png" width="240" alt="Карточка папки, открытая поверх главного экрана" /><br /><sub><b>Карточка папки</b></sub></td>
    <td align="center"><img src="docs/screenshots/settings.png" width="240" alt="Настройки" /><br /><sub><b>Настройки</b></sub></td>
  </tr>
  <tr>
    <td align="center"><img src="docs/screenshots/timeline.png" width="180" alt="Дневная лента и календарь" /><br /><sub><b>Лента дня</b></sub></td>
    <td align="center"><img src="docs/screenshots/drawer.png" width="180" alt="Список A–Z и алфавитная рейка" /><br /><sub><b>Список A–Z</b></sub></td>
    <td align="center"><img src="docs/screenshots/profiles.png" width="180" alt="Разделы «Работа» и «Личное» в списке" /><br /><sub><b>Работа и личное</b></sub></td>
    <td align="center"><img src="docs/screenshots/search.png" width="180" alt="Ранжированный нечёткий поиск" /><br /><sub><b>Нечёткий поиск</b></sub></td>
  </tr>
</table>

---

## Возможности

- **Вертикальный список и волна-рейка A–Z** — прокрутка краем экрана одной рукой: дуга-волна на GPU, пузырёк с буквой и тактильные щелчки, регулируемая высота рейки, режим для левой руки, список недавно установленных приложений и полноценная поддержка системного жеста «Назад» от края экрана.
- **Мгновенный нечёткий поиск** — префикс, инициалы и подпоследовательность с учётом диакритики, «Последний результат», «Частые запросы», ярлыки приложений, встроенный калькулятор, поиск по контактам (по желанию) и передача веб-поиска в браузер.
- **Виджеты и глэнс** — свайп-карусель виджетов Android (опционально монохромная), настраиваемые стили часов и свои шрифты `.ttf`/`.otf`, лента календаря и задач, нижняя медиа-панель.
- **Папки, избранное и ярлыки** — вертикальное избранное, папки с иконками категорий, закреплённые ярлыки приложений, свои иконки и подписи для отдельных приложений.
- **Уведомления** — необязательные счётчики-бейджи и раскрывающиеся уведомления прямо в списке; всё хранится только в памяти.
- **Иконки и темы** — встроенный минималистичный набор Outline, поддержка внешних наборов иконок (`appfilter.xml`), светлая/тёмная/системная темы.
- **Рабочий профиль и Private Space** — отдельные разделы внизу списка с монохромными бейджами; приложения Private Space нигде не сохраняются.
- **Жесты** — настраиваемые горизонтальные свайпы, свайп вверх для поиска, двойной тап для блокировки (по желанию), скрытые приложения появляются при точном совпадении в поиске. Свайп вниз на главном экране **не** открывает шторку уведомлений: системная шторка по-прежнему открывается от полосы статус-бара в самом верху экрана, а протяжка ниже неё принадлежит списку лаунчера и просто пружинит обратно.
- **Локальная резервная копия** — экспорт и восстановление настроек, избранного, папок и задач через системный выбор файлов с автоматическим переносом привязок Рабочего профиля.
- **Лёгкий, приватный и многоязычный** — APK, сжатый R8, без рекламы и аналитики, полная локализация на английский, итальянский, испанский, португальский (Бразилия) и русский.

---

## Сборка

Нужны **JDK 21** и **Android SDK** (`compileSdk = 37`, `targetSdk = 36`, `minSdk = 26`) — укажите `JAVA_HOME` на ваш JDK 21, а `ANDROID_HOME` (или `sdk.dir` в `local.properties`) — на Android SDK.

```bash
git clone https://github.com/agaruppa/minis-launcher.git
cd minis-launcher

# Юнит-тесты (JVM)
./gradlew testDebugUnitTest

# Release APK (сжатие R8, урезание ресурсов)
# Использует key.properties, если он есть, иначе локальный debug-keystore
./gradlew assembleRelease
```

Подписанный APK появится в `app/build/outputs/apk/release/`.

---

## Технологии

| Слой | Технология |
|---|---|
| UI | Jetpack Compose · Material 3 · анимации `graphicsLayer` на GPU |
| Архитектура | Single-Activity MVVM · `StateFlow` · конечный автомат `HomeViewModel` |
| Хранение | Room (избранное, история поиска, задачи, папки, ярлыки) · DataStore Preferences |
| DI | Hilt · KSP |
| Навигация | Navigation Compose (`home`, `settings`) |
| Инструменты | Kotlin · AGP · Gradle · JDK 21 (JVM target 21) |
| Тесты | JUnit 4 · MockK · Robolectric · Coroutines Test · Room Testing |

---

## Лицензия

Распространяется по [GNU General Public License v3.0](LICENSE). Уведомление о форке — в [`NOTICE`](NOTICE).

## Благодарности

- **Alessio Bonfiglio** — [OpenLauncher](https://github.com/bonfiglioalessio/openLauncher), проект под GPL-3.0, от которого этот лаунчер ответвлён.
- **Yoann Katchourine** — [yLauncher](https://github.com/ykatchou/ylauncher), основа, из которой вырос OpenLauncher.
- **agaruppa** — форк Minis Launcher: переименование пакета, вертикальный список, волна-рейка A–Z, нечёткий поиск, папки, виджеты, уведомления, наборы иконок.

Вдохновлено Niagara Launcher (только как ориентир в дизайне; проект с ним не связан).
