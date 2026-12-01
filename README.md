<div align="center">
  
# КП6 (Варіант 13): Система освітлення з IoT

[![Stand With Ukraine](https://raw.githubusercontent.com/vshymanskyy/StandWithUkraine/main/badges/StandWithUkraine.svg)](https://vshymanskyy.github.io/StandWithUkraine/)

</div>

Навчальний Android-застосунок `ua.kpi.iot_lighting.prac6` (minSdk 30, targetSdk 37), який продовжує КП5. Практичні заняття 21–27: анімації, CSV і JSON, фото й документи, PDF-звіти, тести й покриття, моніторинг ресурсів, релізна збірка.

## Реалізовані можливості (ПЗ21–ПЗ27)

- **ПЗ21 (анімації).** `AnimatedNumber` підтягує значення сенсорів через `animateFloatAsState`, тому цифри не мерехтять на частоті датчика. `AnimatedVisibility` показує банери, `animateContentSize` розкриває картку сенсора з осями й межами, `Crossfade` перемикає режим графіка, `animateY` запускається лише на новому наборі даних. Список світильників отримав `animateItem`. Власні Canvas-компоненти приймають колір і масштаб.
- **ПЗ22 (CSV і JSON).** `CsvCodec` розбирає текст вручну: лапки, коми в назвах, переноси рядків, BOM. `JsonCodec` працює через дерево Gson і повертає зрозумілі помилки. Експорт пише у `filesDir/exports`, імпорт копіює вибраний через SAF файл у `filesDir/imports`. Імпортований набір перераховується в `EnergySummary` і показується тими самими графіками MPAndroidChart.
- **ПЗ23 (фото й документи).** Photo Picker для фото, SAF для PDF і DOCX. Файли копіюються у `filesDir/attachments`, метадані лежать у Room (таблиця `device_attachment`, схема БД версія 3). Coil показує фото, `PdfRenderer` малює мініатюру першої сторінки PDF. Працюють фільтр за типом, сортування, перейменування й видалення.
- **ПЗ24 (PDF-звіти).** Багатосторінковий звіт на `android.graphics.pdf.PdfDocument`: титул, зведення, таблиця вузлів, стовпчиковий графік, журнал подій, вкладення. Користувач вибирає період і секції, генерація асинхронна, файл відкривається через FileProvider. Розкладка й пагінація винесені в чисті функції `PdfLayout`.
- **ПЗ25 (тести).** 307 юніт-тестів, 38 інструментальних тестів, JaCoCo-звіт. Покриття `domain/logic` 98,6 %, `domain/model` 97,8 %, `ui/viewmodel` 90,7 %.
- **ПЗ26 (ресурси й теми).** CPU застосунку (`/proc/self/stat`), частоти ядер, пам'ять, батарея, сховище й мережа оновлюються кожні 1,5 с у фоновому потоці. Світла, темна та системна тема зберігаються в `SharedPreferences`.
- **ПЗ27 (реліз).** Підписаний APK, App Bundle, R8 з `shrinkResources`, варіанти `demo` і `full`, версія 6.0 (versionCode 6). Деталі в [RELEASE.md](RELEASE.md).

Екрани КП4 і КП5 лишилися робочими. Навігація переведена на Navigation Compose: п'ять вкладок і окремі маршрути для файлів, вкладень і сторінки «Про застосунок».

## Скріншоти

| | |
|---|---|
| ![Ресурси](docs/screenshots/14_resources_top.png) | ![Файли](docs/screenshots/08_files.png) |
| ![Вкладення](docs/screenshots/10_media.png) | ![PDF-звіт](docs/screenshots/11_pdf_page1.png) |
| ![Імпортований набір](docs/screenshots/09_dataset.png) | ![Темна тема](docs/screenshots/17_dark_devices.png) |

Повний комплект (18 кадрів) лежить у `docs/screenshots`.

## Технологічний стек

| Складова | Версія / рішення |
|---|---|
| Мова | Kotlin 2.2.10 |
| UI | Jetpack Compose (BOM 2026.02.01), Material 3, світла й темна схеми |
| Навігація | Navigation Compose 2.9.6 |
| Стан | Lifecycle ViewModel 2.11.0, StateFlow, combine кількох потоків |
| Дані | Room 2.8.5, KSP 2.2.10-2.0.2, схема версії 3 |
| Файли | SAF, Photo Picker, FileProvider, ContentResolver |
| Медіа | Coil 3.3.0, PdfRenderer |
| Документи | `android.graphics.pdf.PdfDocument` |
| Графіки | MPAndroidChart v3.1.0 (JitPack) |
| Мережа | Retrofit 3.0.0, Gson (успадковано з КП3–КП5) |
| Мапа | Google Maps maps-compose 6.2.1 (успадковано з КП4) |
| Збірка | AGP 9.4.1, Gradle 9.6.0, minSdk 30, compileSdk і targetSdk 37 |
| Тести | JUnit4, kotlinx-coroutines-test, Compose UI Test, instrumentation, JaCoCo 0.8.13 |

## Структура пакетів

```
app/src/main/java/ua/kpi/iot_lighting/prac6/
├── MainActivity.kt, Prac6Application.kt
├── data/      Room, Retrofit, сенсори, сповіщення, files, media, pdf, system, prefs
├── domain/    моделі, репозиторії, CsvCodec, JsonCodec, PdfLayout, ResourceMath
├── di/        AppContainer (без Hilt)
├── ui/        navigation, екрани, компоненти, viewmodel
└── tools/     mock_server.py для порту 8083
```

## Запуск

```bat
:: 1. mock-сервер на порту 8083 (25 вузлів, Bearer-токен, режими збоїв)
run_server.bat

:: 2. прокинути порт на телефон (USB або Wi-Fi debugging)
adb reverse tcp:8083 tcp:8083
```

Для Google Maps додайте у `local.properties` (файл у `.gitignore`):

```properties
MAPS_API_KEY=ваш_ключ
```

Без ключа застосунок працює на запасній OSM-мапі, решта функцій не змінюється.

Дозволи на сховище не потрібні: Photo Picker і SAF працюють через системні посередники, а копії файлів лежать у приватній теці застосунку. Android 13+ запитає дозвіл на сповіщення після входу.

### Демо-акаунти

- **Адміністратор** (додавання, видалення, режим збоїв): `admin@light.io` / `admin123`
- **Користувач** (перегляд, фільтри, живлення): `user@light.io` / `user123`

## Збірка й тести

```bat
gradlew.bat assembleFullDebug
gradlew.bat testFullDebugUnitTest
gradlew.bat jacocoTestReport
```

307 модульних тестів перевіряють кодеки, експорт та імпорт, аналітику, правила вкладень, розкладку PDF, розрахунки ресурсів, пороги, енергетику, ViewModel-і та Room DAO. 38 інструментальних тестів виконуються на пристрої: реальні сенсори, канали сповіщень, DAO, файловий репозиторій, генерація PDF і Compose UI-тести екранів.

Запуск інструментальних тестів без Gradle-оркестрації (надійніше на HyperOS):

```bat
gradlew.bat assembleFullDebugAndroidTest
adb install -r app\build\outputs\apk\androidTest\full\debug\app-full-debug-androidTest.apk
adb shell am instrument -w ua.kpi.iot_lighting.prac6.test/androidx.test.runner.AndroidJUnitRunner
```

## Обмеження

- CPU показується для власного процесу застосунку: системний `/proc/stat` на Android 11+ закритий. Це підписано на екрані ресурсів.
- Енергоспоживання рахується детермінованою моделлю від потужності вузлів, а не серверною історією.
- PDF-звіт малюється вручну на Canvas, тому складні таблиці з об'єднаними комірками не підтримуються.
- HyperOS згортає дії сповіщення до розгортання картки; самі дії присутні (три `PendingIntent`).
- Роль перевіряється на клієнті: mock-сервер валідує лише формат і термін дії Bearer-токена.
- Демо-адреси Кривого Рогу підготовлені вручну й перевірені геокодером.

## Автор

Недяк Олександр Сергійович, група ТВ-32, НТУУ «КПІ ім. І. Сікорського», 2026.
Репозиторій: https://github.com/Bileneret/RPZMP_prac6
