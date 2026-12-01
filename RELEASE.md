# Реліз КП6 (ПЗ27)

Документ описує підпис, оптимізацію, варіанти збірки й перевірку release-артефактів.

## Ключ підпису

- Файл: `release.jks` у корені проєкту, формат PKCS12, RSA 2048, термін дії 10 000 днів.
- Alias: `iot_lighting`.
- Пароль і шлях зберігаються в `keystore.properties`. Обидва файли перелічені в `.gitignore` і не потрапляють у репозиторій.
- Якщо `keystore.properties` відсутній, release збирається без підпису. Це дозволяє клонувати репозиторій без ключа.

## Підпис і R8

`app/build.gradle.kts` читає `keystore.properties`, створює `signingConfigs.release` і підключає його до `buildTypes.release`. Для release увімкнені `optimization.enable` (R8) і `isShrinkResources`.

Правила в `app/proguard-rules.pro` зберігають:

- DTO і доменні моделі, які Gson читає за назвами полів;
- згенеровані Room DAO і сутності;
- інтерфейси й анотації Retrofit;
- класи Coil, MPAndroidChart, Google Maps і `AlertReminderWorker`.

Без цих правил застосунок падає під час десеріалізації або створення Worker.

## Варіанти збірки

| Варіант | applicationId | Призначення |
|---|---|---|
| `demo` | `ua.kpi.iot_lighting.prac6.demo` | демонстрація з тими самими даними, можна ставити поруч із повною версією |
| `full` | `ua.kpi.iot_lighting.prac6` | основна збірка |

Обидва варіанти мають `BuildConfig.DEMO_EDITION` для майбутніх обмежень демо-режиму. Версія 6.0, versionCode 6.

## Команди

```bat
gradlew.bat assembleFullRelease
gradlew.bat bundleFullRelease
gradlew.bat assembleDemoRelease
```

Артефакти:

- `app/build/outputs/apk/full/release/app-full-release.apk` (4,7 МБ)
- `app/build/outputs/bundle/fullRelease/app-full-release.aab` (5,9 МБ)
- `app/build/outputs/apk/demo/release/app-demo-release.apk` (4,7 МБ)

## Перевірка підпису

```bat
apksigner verify --print-certs app\build\outputs\apk\full\release\app-full-release.apk
```

Очікуваний відпечаток SHA-256 ключа `iot_lighting` і сертифікат `CN=Oleksandr Nediak, OU=TV-32`.

## Перевірка на пристрої

1. Видалити debug-збірку, бо підпис інший: `adb uninstall ua.kpi.iot_lighting.prac6`.
2. Встановити release APK: `adb install -r app\build\outputs\apk\full\release\app-full-release.apk`.
3. Перевірити вхід, список 25 вузлів, аналітику, ресурси й перемикання теми.

На POCO 24122RKC7G (Android 16) перевірено: вхід із демо-акаунтом, синхронізація з mock-сервером на 8083, аналітика MPAndroidChart, екран ресурсів і теми. R8 не зламав Gson, Room, Retrofit і WorkManager.

## Метадані для публікації

- Назва: IoT Lighting.
- Короткий опис: моніторинг міських світильників, сенсори телефона, аналітика, файли, PDF-звіти й ресурси пристрою.
- Категорія: Tools.
- Скріншоти: `docs/screenshots` (18 кадрів, 1080×2400).
- Політика конфіденційності: застосунок не збирає персональні дані, не надсилає їх на сервер і зберігає файли лише у приватній теці.
- Публікація не виконувалася: немає акаунта Google Play Console. AAB готовий до завантаження.
