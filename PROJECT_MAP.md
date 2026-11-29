# PROJECT MAP — карта проекта Cooking

> **Карта проекта — единственный источник правды о клиентском приложении.**
> **Правило для ИИ-агента: ЛЮБУЮ задачу начинай с этого файла.** Здесь собраны все механики, архитектура, карта файлов и грабли — читай нужный раздел ЗДЕСЬ, а не перечитывай кодовую базу. В код ныряй точечно, по ссылкам `файл:строка` из раздела.
>
> - **Актуально на:** 29.11.2026, версия v1.9.0-rc (`versionCode 10900`), ветка `production`.
> - **Как обновлять:** изменил механику — обнови соответствующий раздел здесь в той же задаче (правило «код ⇒ доки»).
>
> **Другие документы проекта:**
>
> | Документ | Назначение |
> |---|---|
> | [`README.md`](README.md) | публичное описание для GitHub (EN): фичи, стек, сборка |
> | [`AGENTS.md`](AGENTS.md) | правила работы ИИ-агента: сборка, грабли кодинга, дизайн-система |
> | [`CLIENT_API_REFERENCE.md`](CLIENT_API_REFERENCE.md) | справочник бэкенд-API `v1`. **Канон — в репо воркера `D:\cloudflare_project\cooking`, клиентская копия синхронизируется оттуда** |
> | `legal/privacy-policy.md`, `legal/terms-of-service.md` | юридические тексты (для релизов) |
>
> **Бэкенд (не в этом репо):** Cloudflare Worker, репо `D:\cloudflare_project\cooking` (`src/` + миграции D1 + админ-панель). Деплой: `wrangler deploy`, миграции: `wrangler d1 execute`.
>
> Ссылки на код даются в формате `файл:строка` (корень — `app/src/main/java/com/aetnox/cooking/`). Кода в документе минимум — только логика.

---

## Оглавление

0. [Карта файлов проекта](#0-карта-файлов-проекта)
1. [Общая архитектура](#1-общая-архитектура)
2. [Слой данных (Room)](#2-слой-данных-room)
3. [Сетевой слой и бэкенд-API](#3-сетевой-слой-и-бэкенд-api)
4. [Сессия, квоты и авторизация](#4-сессия-квоты-и-авторизация)
5. [Старт приложения](#5-старт-приложения)
6. [Облачные рецепты и каталог](#6-облачные-рецепты-и-каталог)
7. [Облачный бэкап (бэкенд)](#7-облачный-бэкап-бэкенд)
8. [Google Drive: ZIP-бэкапы и выборочное восстановление](#8-google-drive-zip-бэкапы-и-выборочное-восстановление)
9. [Дельта-синхронизация с Google Диском](#9-дельта-синхронизация-с-google-диском)
10. [ИИ-оцифровка рецептов](#10-ии-оцифровка-рецептов)
11. [Прямой канал Gemini](#11-прямой-канал-gemini)
12. [Кухонный ассистент (агентный режим)](#12-кухонный-ассистент-агентный-режим)
13. [Су-шеф «Разбор полётов» (ProposedUpdate)](#13-су-шеф-разбор-полётов-proposedupdate)
14. [Двухфазный ИИ-поиск](#14-двухфазный-ии-поиск)
15. [Режим готовки и таймеры](#15-режим-готовки-и-таймеры)
16. [Голосовой Hands-Free ассистент](#16-голосовой-hands-free-ассистент)
17. [Печать рецепта](#17-печать-рецепта)
18. [Редактор рецептов и парсинг](#18-редактор-рецептов-и-парсинг)
19. [Токены шагов и таймер-токены](#19-токены-шагов-и-таймер-токены)
20. [Конвертер единиц и плотностей](#20-конвертер-единиц-и-плотностей)
21. [Экспорт / импорт и шэринг](#21-экспорт--импорт-и-шэринг)
22. [Список покупок (корзина)](#22-список-покупок-корзина)
23. [Навигация и глубокие ссылки](#23-навигация-и-глубокие-ссылки)
24. [Темы, шрифты и иконки](#24-темы-шрифты-и-иконки)
25. [Локализация](#25-локализация)
26. [Онбординг](#26-онбординг)
27. [Настройки (BackupScreen как единый экран настроек)](#27-настройки-backupscreen-как-единый-экран-настроек)
28. [Соц-слой V4: авторы, публичные подборки, рейтинги](#28-соц-слой-v4-авторы-публичные-подборки-рейтинги)
29. [Покрытие юнит-тестами](#29-покрытие-юнит-тестами)
30. [Замечания и точки внимания](#30-замечания-и-точки-внимания)
31. [Сводный smoke-чек-лист приёмки](#31-сводный-smoke-чек-лист-приёмки)

---

## 0. Карта файлов проекта

Корень репо: документация (`AGENTS.md`, `PROJECT_MAP.md`, `README.md`, `CLIENT_API_REFERENCE.md`) + папка `legal/` (юридические тексты: `privacy-policy.md`, `terms-of-service.md`), gradle-файлы (`settings.gradle.kts`, `gradle/libs.versions.toml` — каталог версий). Сервисные каталоги `.gradle/`, `.kotlin/`, `.idea/`, `.artifacts/`, `.zcode/`, `build/` — артефакты инструментов, в git не ходят.

**`app/build.gradle.kts`:** versionCode/versionName (10900 / «v1.9.0-rc»), minSdk 30, targetSdk 36, compileSdk 37, KSP (Room), BuildConfig `GOOGLE_WEB_CLIENT_ID` захардкожен (:19/26/31 — публичный OAuth Client ID). Часть версий зависимостей (OkHttp, Media3) живёт в build.gradle.kts, остальное — в `gradle/libs.versions.toml`. release: R8 `minifyEnabled` + `shrinkResources`, keep-правила в `app/src/main/keepRules/rules.keep` (AGP комбинирует каталог автоматически).

Ниже — `app/src/main/java/com/aetnox/cooking/` (в скобках — раздел карты с подробностями).

```
MainActivity.kt                — единственная Activity: тема, deep-link onNewIntent, 4 activity-alias иконок (§5, §23, §24)

data/dao/                      — Room DAO: RecipeDao (основной + FTS-запросы), FavoriteAuthorDao,
                                 LocalCollectionDao, SyncTombstoneDao (§2)
data/database/                 — AppDatabase (v9, миграции + страховочный дамп), SampleData (демо-рецепт),
                                 ServerNotificationDao (центр серверных уведомлений) (§2.1)
data/entity/                   — RecipeEntity (два ID: локальный id + recipe_id rcp_*), Ingredient/Step/TagEntity,
                                 RecipeTagCrossRef, RecipeFtsEntity (FTS4), LocalCollectionEntity + CrossRef,
                                 FavoriteAuthorEntity, ServerNotificationEntity, SyncTombstoneEntity,
                                 RecipeContentHasher (content_hash для дельта-синка) (§2)
data/relation/                 — RecipeWithDetails (агрегат рецепт+ингредиенты+шаги+теги)
data/local/                    — AppSettingsManager (DataStore-настройки), BackupArchiveManager (ZIP-архив),
                                 DriveBackupService (квоты/ротация Диска), DriveSyncManager (дельта-синк),
                                 TagTranslationCache (§8, §9)
data/remote/                   — BackendClient (OkHttp+DoH-стек), CookingApiService (Retrofit-контракт),
                                 BackendRepository (единая точка вызовов + maintenanceGuard + обработка ошибок),
                                 SessionManager (DataStore-сессия, квоты), AppStartupManager (старт, /app/config,
                                 тех.работы), ErrorLocalizationManager, NetworkObserver, NetworkDiagnostics,
                                 DeviceUtils (бренд устройства), GoogleAuthHelper (Credential Manager OAuth) (§3, §4, §5)
data/remote/drive/             — GoogleDriveManager (REST-доступ к Диску) (§8)
data/remote/model/             — ApiModels.kt: все DTO запросов/ответов (+ ApiErrorResponse читает error|message)
data/repository/               — RecipeRepository: фасад над DAO + мост в сеть (§2.9)

domain/ai/                     — GeminiApiService (прямой канал), GeminiSettingsManager (ключ/thinking/эксперименты),
                                 CookAssistantTools (инструменты ассистента при готовке) (§10–§12)
domain/converter/              — UnitConverter (единицы/плотности), IngredientCategoryMapper (§20)
domain/exporter/               — RecipeExporter (JSON-бэкап), ShoppingListExporter (§21, §22)
domain/net/                    — ExperimentalNetwork (DoH-эксперименты)
domain/parser/                 — RecipeImportParser (импорт текста), StepTokenParser (токены @[ ]/#[ ]), AiPromptTemplates (§18, §19)
domain/timer/                  — TimerParser
domain/translation/            — TranslationManager/RecipeTranslator/MlKitLanguageManager (ML Kit, перевод облака) (§6)

ui/navigation/                 — CookingNavHost (8 роутов, глобальные диалоги, LocalCookinFlightHidden-транспорт,
                                 скрим полёта), MotionNavigation (гейт навигации: только видимый экран может
                                 навигировать; клики уходящего экрана не пают) (§23)
ui/screen/                     — RecipeListScreen (главный, ~4400 строк: плавающая шапка, вкладки, карточки),
                                 RecipeEditScreen, CookModeScreen (готовка), BackupScreen + SettingsSections
                                 (настройки: 10 категорий, аккордеон/2-pane + бэкапы), SettingsTab (вкладка настроек),
                                 CloudHubScreen (облако), AuthorProfileScreen, FavoriteAuthorsScreen,
                                 CollectionDetailScreen (§15, §27, §28)
ui/component/                  — NDKit (Nothing-компоненты: NDCard/NDPill/NDTag/NDBottomNav/CookinNavRail...), Components (общие),
                                 SystemStatusComponents (глобальные индикаторы), ActiveCookingTicker, CookAssistant,
                                 AiGenerationProgressBox, DotRatingBar, CloudRatingCard, CloudRecipePreviewDialog,
                                 CloudSectionDialog, AddToCollectionDialog, ChefSheetCard, TimerEditorDialog,
                                 CulinaryConverterDialog, NotificationHistorySheet, OnboardingDialog,
                                 CookingAppLogo, SpotlightWalkthrough (не подключён) (§30.4)
ui/theme/                      — Theme/Palettes/Color/Type (10 тем, 3 типографики), NdTokens (токены NDKit),
                                 AdaptiveLayout (CookinWindowLayout / currentWindowAdaptiveInfoV2 / Tabletop-петля /
                                 CookinCenteredContent / @CookinFormFactorPreviews),
                                 CookinMotion (shared-transition полёта карточки, expressivePress, RollingNumberText,
                                 LocalCookinFlightHidden), RecipeChromeMotion (z-order хрома при полёте),
                                 CookinTabTransition (направленный слайд вкладок: горизонтальный и вертикальный для rail), CookinVisibility
                                 (cookinExpandIn/cookinCollapseOut), ExpressiveInteractions (M3E-обёртки
                                 Button/Switch/Checkbox... + CookinSpring) (§23, §24)
ui/util/                       — AppLocaleManager (tr() — вся кириллица UI только через него), ActiveCookingManager
                                 (сессии готовки/тики), TimerNotificationManager + NotificationActionReceiver
                                 (уведомления таймеров), CookingVoiceAssistant (hands-free), CartManager,
                                 AppIconManager + LogoManager (иконки/лого), OnboardingManager, ViewModeManager,
                                 FormatUtils, ModifierUtils, MediaViewerUtils, RecipePrintHelper (A4-печать),
                                 AppLogger (§15, §16, §17, §25)
ui/viewmodel/                  — RecipeListViewModel, RecipeEditViewModel, CookModeViewModel, BackupViewModel
                                 (вход Google, облако, бэкапы) (§4, §7, §14)
```

**Тесты:** `app/src/test/` — 16 юнит-файлов (парсеры, конвертер, экспортеры, DTO/сеть, ошибки, тема, локаль, CloudHub, GoogleAuth; `CyrillicScanTest` — кириллический гард, см. AGENTS.md), `app/src/androidTest/` — 6 файлов: 5 содержательных (`MotionInterruptionTest`, `RecipeContainerMotionTest`, `RecipeNavigationInterruptionTest`, `CookingControlsRegressionTest`, `CookModeAdaptiveLayoutTest`) + `ExampleInstrumentedTest` (шаблон).

**res/:** `values/` + `values-en/` + `values-ru/` (строки), `xml/` (file_paths для FileProvider), `drawable/`, `mipmap-*/` (4 варианта иконок через activity-alias). Манифест: `allowBackup="false"`; разрешения: INTERNET, ACCESS_NETWORK_STATE, VIBRATE, POST_NOTIFICATIONS, RECORD_AUDIO (голосовой ассистент).

---

## 1. Общая архитектура

**Стек:** Kotlin, Jetpack Compose, Room (KSP), Navigation-Compose, Retrofit + OkHttp (kotlinx.serialization), Coil, Media3, WorkManager, Credential Manager, DataStore.

**Слои (пакет `com.aetnox.cooking`):**

| Слой | Где | Ответственность |
|---|---|---|
| `data.entity` / `data.dao` / `data.database` | Room | 11 сущностей, 5 DAO, БД версии 11 |
| `data.repository` | RecipeRepository | фасад над DAO + мост в сеть |
| `data.remote` | BackendClient / BackendRepository / SessionManager / AppStartupManager / ErrorLocalizationManager / NetworkDiagnostics / DeviceUtils / NetworkObserver | HTTP-стек, сессия, квоты, старт, ошибки |
| `data.remote.drive` + `data.local` | GoogleDriveManager / DriveBackupService / DriveSyncManager / BackupArchiveManager / AppSettingsManager | Google Drive, ZIP-архивы, дельта-синк, настройки приложения |
| `domain.ai` | GeminiApiService / GeminiSettingsManager / CookAssistantTools | прямой ИИ-канал, инструменты ассистента |
| `domain.parser` / `domain.converter` / `domain.exporter` | парсеры, конвертеры, экспортеры | чистая логика без Android-зависимостей (кроме tr()) |
| `ui.viewmodel` | 4 ViewModel | состояние экранов |
| `ui.screen` / `ui.component` / `ui.theme` / `ui.util` | Compose | UI, NDKit-стиль, утилиты-менеджеры |

**Ключевой принцип данных:** у каждого рецепта два идентификатора — локальный числовой `id` (Room PK) и глобальный строковый `recipe_id` вида `rcp_xxxxxxxxxxxx` (генерируется из cloudId для скачанных рецептов, иначе случайный; уникальный индекс). Именно `recipe_id` — сквозной ключ бэкапов, синка и diff'ов.

**Проверка штатности слоя:** сборка зелёная, 16 юнит-файлов покрывают парсеры, экспортеры, DTO, ошибки, тему, локализацию (см. раздел 29).

---

## 2. Слой данных (Room)

### 2.1 База данных и миграции

**Файлы:** `data/database/AppDatabase.kt`, `data/dao/RecipeDao.kt`, `data/dao/LocalCollectionDao.kt`, `data/dao/FavoriteAuthorDao.kt`, `data/dao/SyncTombstoneDao.kt`, `data/database/ServerNotificationDao.kt` (не в `dao/`).

- **Версия БД: 11**, `exportSchema = false`. Сущности (11): `recipes`, `ingredients`, `steps`, `tags`, `recipe_tag_cross_ref`, `recipes_fts` (FTS4), `favorite_authors`, `local_collections`, `local_collection_recipe_cross_ref`, `sync_tombstones`, `server_notifications` (AppDatabase.kt:31-43; `version` — :44). DAO (5): recipeDao, favoriteAuthorDao, localCollectionDao, syncTombstoneDao, serverNotificationDao (AppDatabase.kt:49-53).
- **Миграции** (поимённо, все явные, цепочка 3→11; подключены в addMigrations, AppDatabase.kt:197):
  - `MIGRATION_3_4`: + `is_favorite`;
  - `MIGRATION_4_5`: + `cloudId`, `cloudAccessCode`;
  - `MIGRATION_5_6`: + `is_in_cart`;
  - `MIGRATION_6_7`: + `recipe_id` (с заполнением по существующим строкам через `RecipeEntity.generateRecipeId(cloudId)`) + `content_hash`, уникальный индекс на `recipe_id`, создание FTS4-таблицы `recipes_fts`, создание `favorite_authors`;
  - `MIGRATION_7_8`: создание `local_collections` и `local_collection_recipe_cross_ref`;
  - `MIGRATION_8_9`: + `coverUri`, `isCloud` в коллекции;
  - `MIGRATION_9_10` (AppDatabase.kt:138-172): создание `sync_tombstones` (recipe_id PK, deleted_at); + `last_synced_hash` в recipes; **пересборка `local_collection_recipe_cross_ref`** — старые записи с числовым локальным id конвертируются в глобальные `rcp_*` (COALESCE через recipes.id→recipe_id; неразрешённые остаются как были), таблица пересоздаётся (важно для §2.7 и дельта-синка);
  - `MIGRATION_10_11` (AppDatabase.kt:174-188): создание `server_notifications` (id PK, title, body, type, receivedAt, isRead).
- **Страховка при деструктивной миграции:** `fallbackToDestructiveMigration()` включён (AppDatabase.kt:198), но в колбэке `onDestructiveMigration` (:214-219) перед стиранием делается схемо-независимый дамп всех таблиц (`SELECT *` с именами колонок) в JSON `filesDir/destructive_migration_backup.json` (`dumpAllTablesToFile`, :231-261). Данные при внезапной смене схемы без миграции не исчезают бесследно.
- **`onCreate`:** в свежую БД асинхронно вставляется один демо-рецепт (`SampleData.createSampleRecipeData()` — «🍫 Шоколадный Брауни с вишней (Образец)») через `saveFullRecipe` (AppDatabase.kt:200-212).
- Сингл-тон `getInstance` с двойной проверкой и `@Volatile`.

**Проверка:**
- [ ] Обновление с любой предыдущей версии не теряет рецепты (миграции 3→11 не деструктивны).
- [ ] При первой установке в книге ровно 1 демо-рецепт «Шоколадный Брауни с вишней (Образец)» с тегами Образец/Обучение/Выпечка/Десерты/Шоколад.
- [ ] Файл `destructive_migration_backup.json` появляется только при форс-мажоре смены схемы (не при штатных обновлениях).

### 2.2 Сущность рецепта и глобальные идентификаторы

**Файл:** `data/entity/RecipeEntity.kt`.

- Ключевые поля: `id` (локальный PK), `recipeId` (глобальный строковый, дефолт генерируется при создании), `title`, `prep/cookTimeMinutes`, `servingsEnabled`, `baseServings`, `yieldUnit`, `status` (`PLANNED` / `VERIFIED` / `NEEDS_WORK` / `ARCHIVED`), `isFavorite`, `rating` (0–5), `postCookNote`, «шпаргалка шефа» (`chefHeatingType`, `chefTemperature`, `chefTiming`, `chefReadinessSign`), `notes`, `rawNotes` (черновик), `sourceUrl`, `imageUrisJson` (список URI в JSON), КБЖУ, `cloudId`, `cloudAccessCode`, `isInCart`, `createdAt/updatedAt`, `contentHash`, `lastSyncedHash` (для конфликт-детекции дельта-синка, §9).
- `generateRecipeId(cloudId)`: для облачного происхождения — `rcp_<чистый cloudId>`; иначе `rcp_` + 12 случайных символов UUID (RecipeEntity.kt:66-72). Благодаря этому повторное скачивание одного облачного рецепта детерминированно мапится на тот же `recipe_id`.

### 2.3 ContentHash — контроль версий рецепта

**Файл:** `data/entity/RecipeContentHasher.kt`.

- SHA-256 от нормализованного текста: title (trim+lowercase), порции/единица, ингредиенты (имя:количество:единица, сортировка по `orderIndex`), шаги (по `stepNumber`), `notes` и `chef:` (шпаргалка шефа + postCookNote) — добавляются только если не пустые (RecipeContentHasher.kt:11-51).
- **Не входит в хеш:** `isFavorite`, `isInCart`, `rating`, `status`, prep/cookTimeMinutes, servingsEnabled, изображения, sourceUrl, `selectedUnit` ингредиентов. `postCookNote` входит (конкатенируется в `chefNotes` при saveFullRecipe, RecipeDao.kt:165). «Содержание» и «мета-состояние» разделены корректно.
- Хеш пересчитывается при **каждом** `saveFullRecipe` (RecipeDao.kt:158-166) — база всегда готова к diff-сравнению с бэкапами и синком.

**Проверка:**
- [ ] Изменение любого ингредиента/шага меняет `contentHash`; смена статуса/рейтинга — нет.

### 2.4 FTS4-полнотекстовый поиск

**Файлы:** `RecipeFtsEntity.kt`, `RecipeDao.kt:45-61` (поиск), `RecipeDao.kt:88-95` (insert/delete), `RecipeRepository.kt:31-35` (экранирование).

- Таблица `recipes_fts` индексирует: `title`, `ingredients` (имена через пробел), `chefNotes` (шпаргалка + notes + rawNotes + postCookNote), `tags`. `rowid` = локальный `id` рецепта.
- Синхронизация индекса: **вручную** внутри `saveFullRecipe` (INSERT OR REPLACE по rowid, RecipeDao.kt:210-224) и при полной очистке.
- Поиск: `searchRecipesFts` — JOIN `recipes`↔`recipes_fts` по `rowid = id` с MATCH и префиксным запросом `*query*`; вход экранируется от символов `*"’` (RecipeRepository.kt:31-35). Пустой запрос → полный список.
- **Удаление рецепта** идёт через единый `RecipeRepository.deleteRecipe` (RecipeRepository.kt:269-279) → `deleteRecipeWithFts` (RecipeDao.kt:79-86: FTS + ингредиенты + шаги + крест-рефы + рецепт) + запись tombstone (§2.10). «Призрачных» FTS-строк не остаётся; полная чистка также через `replaceAllData`/`clearAllData` (импорт бэкапа).

**Проверка:**
- [ ] Поиск по названию/ингредиенту/тегу находит рецепт сразу после сохранения.
- [ ] Поиск находит и по частичному слову (префикс), регистронезависимо.
- [ ] Удалённый рецепт не появляется в поиске (JOIN отсекает призрачные записи).

### 2.5 `saveFullRecipe` — центральная транзакция записи

**Файл:** `RecipeDao.kt:148-227` (@Transaction).

Поток:
1. Гарантируется `recipeId` (генерация при пустом) и пересчитывается `contentHash` (:157-166).
2. `updatedAt` = теперь (или сохраняется из dto, если `preserveUpdatedAt=true` — важно для синка, чтобы не «омолаживать» скачанные версии, :168).
3. Если `id=0` → INSERT, иначе UPDATE (:176-181).
4. Ингредиенты: полное удаление по `recipeId` → вставка нового списка с пересчётом `orderIndex` и привязкой к локальному id (:184-188).
5. Шаги: аналогично, `stepNumber` = индекс+1 (перенумерация гарантирована, :191-195).
6. Теги: старые связи удаляются; для каждого имени — `getTagByName`, при отсутствии создаётся тег (`IGNORE` при гонке), затем крест-реф (:198-208).
7. Обновляется FTS-строка (:210-224).

**Краевые случаи:** пустые теги фильтруются и тримятся; сохранение с одинаковым `recipeId` в другой строке невозможно (уникальный индекс + REPLACE-семантика вставки); полная перезапись дочерних таблиц даёт идемпотентность повторного сохранения.

### 2.6 Полная очистка и замена базы

- `replaceAllData(items)`: `clearAllDataIncludingTags()` (все таблицы, включая теги и FTS) → цикл `saveFullRecipe` (RecipeDao.kt:238-249; clearAllDataIncludingTags :251-259). Используется при импорте полного бэкапа JSON и восстановлении облачного бэкапа. Транзакция: либо всё, либо ничего.
- `clearAllData()` — очистка контента без тегов (:229-236; основной путь — с тегами).

### 2.7 Локальные подборки

**Файлы:** `LocalCollectionEntity.kt`, `LocalCollectionRecipeCrossRef.kt`, `LocalCollectionDao.kt`.

- Коллекция: `collectionId` (`col_...`), title, description, coverUri, `isCloud` (создана из облачной подборки), slug/isPublic/accessCode (для зеркал облачных), timestamps.
- Связи: составной PK (collectionId, recipeId) + `orderIndex` — порядок рецептов сохраняется.
- `saveCollectionWithRecipes`: REPLACE коллекции → удаление старых связей → вставка новых с orderIndex (транзакция, LocalCollectionDao.kt:48-65). Полная перезапись состава — идемпотентно.
- `deleteCollection`: сначала связи, потом сама коллекция (транзакция) — не остаётся висящих крест-рефов.
- Хранение `recipeId` в связях: строка, **формат — глобальные `rcp_*` везде**. `RecipeRepository.toggleRecipeInCollection` (RecipeRepository.kt:521-542) конвертирует числовой id в глобальный `recipeId` перед записью (и удаляет оба варианта при снятии); импорт бэкапов хранит `rcp_*` из бэкапа; миграция 9_10 нормализовала все старые числовые записи. Чтение — `getRecipeByAnyId` (RecipeRepository.kt:67-78: числовой → глобальный → rcp_-префикс → cloudId) сохраняет совместимость с legacy-строками.

**Проверка:**
- [ ] Создание/переименование/удаление подборки не оставляет висящих связей.
- [ ] Порядок рецептов в подборке сохраняется (orderIndex).
- [ ] Добавление/снятие рецепта из подборки идемпотентно (повторный клик toggles).
- [ ] После импорта бэкапа подборки восстанавливаются вместе с составом.

### 2.8 Любимые авторы

**Файлы:** `FavoriteAuthorEntity.kt`, `FavoriteAuthorDao.kt`, `RecipeRepository.kt:80-102`.

- Локальный список без серверных подписок: PK `authorSlug`, displayName, addedAt, lastCheckedAt.
- `toggleFavoriteAuthor` возвращает новое состояние (true = добавлен).
- Синхронизируется в Drive-синке и ZIP-бэкапах (authors.json).

### 2.9 RecipeRepository — фасад

- Наблюдает `allRecipes` (Flow со всеми деталями) и `allTags`.
- Операции статуса/меты: `updateRecipeFavorite` (:144-147), `updateRecipeCartStatus` (:226-229), `clearCartRecipes` (:231-234), `updateRecipeCloudInfo` (:236-238), `updateIngredientSelectedUnit` (:256-262) — точечные, хеш не пересчитывают. **Нюанс:** `updateRecipeStatusAndRating` (:240-254) грузит рецепт, делает `copy(status, rating, postCookNote, updatedAt=now)` и полный `updateRecipe` — меняет контент (postCookNote влияет на хеш), но хеш не пересчитывает; дельта-синк компенсирует — `DriveSyncManager` при пустом/несовпадающем хеше пересчитывает фактический (DriveSyncManager.kt:331-339).
- Экспорт/импорт: `exportFullBackupJson`, `importFullBackupJson` (транзакционная замена + коллекции + авторы), `importSingleRecipeJson` (:281-366).
- Облачный бэкап (legacy, §7): `uploadCloudBackup` с лимитом 500 рецептов (:368-380), `restoreCloudBackup` (:382-395), `getCloudBackupStatus` (:397-404).
- `applyProposedPatch` (:406-481) — механика «Разбора полётов» (см. раздел 13).
- **Удаление рецепта — только через** `RecipeRepository.deleteRecipe` (:269-279): пишет tombstone (§2.10) → `deleteRecipeWithFts`.
- Мосты соц-слоя V4 (профили, подборки, рейтинги) с защитой «бэкенд не инициализирован» (:558-827).

### 2.10 Sync-tombstones, last_synced_hash и серверные уведомления

- **`sync_tombstones`** (`SyncTombstoneEntity/Dao`) — маркеры удалений, чтобы Drive-дельта-синк не «воскрешал» удалённые рецепты. Пишут: `RecipeRepository.deleteRecipe` (tombstone по `recipeId` и, если есть, по `cloudId`); `DriveSyncManager` при облачном удалении (2C). Читают: фазы 2A/2B синка (§9). Чистят: `removeTombstonesForRecipe` (RecipeRepository.kt:264-267) после успешной синхронизации удаления.
- **`last_synced_hash`** (поле RecipeEntity) — база детекции офлайн-конфликта двух устройств: пишется после «актуален»/выгрузки/скачивания; конфликт = `localHash != lastSyncedHash && cloudHash != lastSyncedHash && localHash != cloudHash` (DriveSyncManager.kt:515-521) → скачанная копия сохраняется **отдельным рецептом «… (конфликт)»** с новым recipeId (:543-545), локальная не трогается. Без него конфликт молча разрешался бы по updatedAt.
- **`server_notifications`** (`ServerNotificationEntity` + `ServerNotificationDao` в data/database) — центр серверных сообщений и техработ. Вставки идут из `AppStartupManager` (`applyAppConfig`, а также при живом `503 MAINTENANCE` через `BackendRepository.parseError` → `reportGlobalMaintenance` / `reportModuleMaintenance`): инциденты техработ дедуплицируются по окну активности (`cooking_prefs/maint_active_msg_<scope>` → при новом инциденте или смене текста пишется `maint_<scope>_<ts>`, при восстановлении ключ сбрасывается), а **анонсы** `config.announcement` (с `created_at` и фильтром `min/maxAppVersion`) сохраняются до ранних возвратов, переоткрываются при обновлении текста/типа (`upsertNotification`) и помечают `showAnnouncementDialog`. Чтение и управление: общий `NotificationBellButton` (шапка главного экрана и `CloudHubScreen` со счётчиком `1..9+`) → `NotificationHistorySheet` (живой блок активных техработ, фильтры «Все / Техработы / Объявления», обновление конфига, поштучное удаление `deleteById` и `deleteAll`).

---

## 3. Сетевой слой и бэкенд-API

### 3.1 BackendClient — сборка HTTP-стека

**Файл:** `data/remote/BackendClient.kt`.

- **Base URL:** `https://cooking.aetnox.workers.dev/api/v1/` (BackendClient.kt:26, Cloudflare Worker).
- **Json:** `ignoreUnknownKeys + encodeDefaults + explicitNulls = false` — сервер может добавлять новые поля без поломки старых клиентов (BackendClient.kt:28-32).
- **Таймауты:** connect 30с, read/write 60с (:141-143).
- **Interceptors:**
  - `AuthInterceptor` (:45-59) — Bearer-токен на все пути, кроме публичных `app/config` и `auth/google`; без токена запрос идёт без Authorization (никакой тихой перевыдачи);
  - `VersionBlockInterceptor` (:61-70) — при устаревшей версии приложения (после `minVersionCode`) блокирует все запросы, кроме `app/config`;
  - `VersionInterceptor` (:72-81) — `X-App-Version` на каждый запрос (сервер решает, требуется ли обновление);
  - `DetailedLoggingInterceptor` (:100-122) — компактное логирование запросов/ответов в Logcat (тег `CookingNetwork`, тела обрезаются до 800/1000 символов).
- Автоматического тихого перевыпуска сессии нет (RetryInterceptor/Authenticator в коде отсутствуют): при 401 ошибка отдаётся пользователю, вход — только через Google (кнопка в Настройках).
- **DoH/экспериментальный DNS:** `ExperimentalSettingsManager.getSettings` → `AppOkHttp.createDns` (DoH Cloudflare/Google/Quad9/свой URL с IP-литералами и bootstrap-хостами против «bootstrap-петли»; ExperimentalNetwork.kt:152-178). Клиент API кэшируется и пересоздаётся только при смене DNS-настроек (ключ `dnsMode|customDnsUrl`, BackendClient.kt:151-183, ключ :159). **Тот же DNS-механизм применяется и к Gemini-клиенту** (ExperimentalNetwork.kt:194-209) — ИИ-трафик идёт через тот же DoH.

**Проверка:**
- [ ] 401 на защищённом эндпоинте показывает локализованную ошибку, повторов запроса нет (в Logcat один вызов).
- [ ] При `minVersionCode` выше текущей версии все запросы, кроме `app/config`, блокируются локально (VersionBlockInterceptor).
- [ ] Смена DoH-режима реально пересоздаёт клиент (запросы идут через выбранный DNS).

### 3.2 Контракт API (`CookingApiService`) — полный список эндпоинтов

`GET app/config` · `POST auth/google` · `POST auth/transfer/create` · `POST auth/transfer/claim` · `GET user/status` · `POST user/activate-key` · `POST recipe/parse` · `POST assistant/step` · `POST recipes/upload` · `POST recipes/visibility` · `GET recipes/{id}` · `GET recipes` · `DELETE recipes/{recipeId}` · `POST auth/logout` · `GET recipes/public` · `GET recipes/search` (q, page, relaxed) · `POST recipes/ai-search` · `POST recipes/ai-search/plan` · `POST recipes/ai-search/finish` · `GET authors` (список авторов для подписок) · `GET collections/public` (публичные подборки) · `GET recipes/access/{code}` · `POST feedback` · `GET u/{slug}` · `GET u/{slug}/c/{collectionSlug}` · `GET/POST collections` · `GET/DELETE collections/{id}` · `GET collections/access/{code}` · `POST recipes/{id}/rate` · `DELETE recipes/{id}/rate` (отзыв своей оценки).

**⚠️ Legacy-эндпоинт:** `POST/GET recipes/backup` (CookingApiService.kt:106-112) — **сервер удалил его 21.11.2026** (миграция 013 воркера, таблица `recipe_backups` сброшена) и отвечает **404**. Клиентский код сохранён (§7), 404 обрабатывается как обычная ошибка: кнопки «серверный облачный бэкап» в Настройках фактически нерабочие против прод-сервера, generic-ошибка без деградации UI. Не вызывать в новых фичах; канон — см. примечание об удалении в `CLIENT_API_REFERENCE.md` §11.

### 3.3 BackendRepository — единая точка вызовов и обработка ошибок

**Файл:** `data/remote/BackendRepository.kt`.

- Все вызовы через `runCall` (BackendRepository.kt:445-464): успех → `Result.success`; неуспех → `parseError` → `ApiException(httpCode, errorCode, localizedMessage)`; сетевой сбой → `ApiException(-1, null, форматированный текст от NetworkDiagnostics)`.
- **parseError** (:470-503) читает тело ошибки, парсит `{error, message, error_code, module}` (глобальные техработы приходят с телом только из `message`); при 503/MAINTENANCE с полем `module` дополнительно вызывает `AppStartupManager.reportModuleMaintenance` (фолбэк-обновление карты техработ, :481-485) и передаёт в ErrorLocalizationManager endpoint URL (:488-495) — сообщение различается по эндпоинту. Локализация через `ErrorLocalizationManager` + `AppLocaleManager.isEnglish`.
- **Квоты после ИИ-вызовов:** ответы `parseRecipeFromText` (:144-146), `parseRecipeFromImage` (:154-157, + `getUserStatus(forceRefresh=true)`), `assistantStep` (:169-171), `aiSearch` (:258-260), `aiSearchFinish` (:293-295) содержат `remaining_month` — клиент сразу обновляет `SessionManager.updateAiRequestsRemaining` (поля `usedThisMonth` пересчитываются как `limit - remaining`). `aiSearchPlan` квоту **не** списывает и не обновляет (:265-276).
- **Клиентские валидации до сети:** текст парса ≤ 4000 символов (:140-142); поиск ≥ 2 символа (:231-234); код доступа не пустой (:301-304); feedback не пустой (:342-345).
- `getUserStatus` кэшируется 5 секунд в памяти + всегда пишется в DataStore (:85-110); **без токена в сеть вообще не ходит** (:87-98).
- `authWithGoogle(idToken, email, evictOldest)` (:50-73): запрос `{id_token, evict_oldest?}` на `POST auth/google`; с 27.11.2026 сервер вытесняет старейшую сессию автоматически (`evict_oldest` принимается, но игнорируется), флаг остаётся как fallback для старых серверов (см. 4.4).
- `logout`: серверный вызов + локальная очистка DataStore и кэша токена (:333-340; локальная сессия сбрасывается даже при техработах модуля `auth`).
- **MlKit-гейт:** перед `uploadRecipe`/`saveCollection` проверяется `MLKIT_PACK_REQUIRED` (BackendRepository.kt:199-202, 390-394) — если офлайн-пакет перевода не загружен, запрос блокируется с понятной ошибкой.
- **Локальный перехват техработ:** `maintenanceGuard(module)` в начале всех облачных методов — при глобальных техработах или обслуживании модуля (`auth`, `cloud_catalog`, `cloud_publish`, `cloud_rating`, `ai_parse`, `ai_search`, `ai_assistant`) запрос НЕ отправляется на сервер, а сразу возвращает `ApiException(503, MAINTENANCE, message)` с текстом сервера.
- **Диагностика сети** (`NetworkDiagnostics.kt:20-103`): классификация сбоев — нет сети; UnknownHost → «заблокирован провайдером, включите VPN/DoH»; SocketTimeout (30с); ConnectException; SSLException; спец-ветки ApiException (503/MAINTENANCE, QUOTA_*, FREE_TIER_QUARANTINE, 5xx). Статус сети — `NetworkObserver` (NetworkObserver.kt:13-50: `isOnline` + `observeNetwork(): Flow<Boolean>`, ConnectivityManager). Серверный **426 UPGRADE_REQUIRED** триггерит диалог обновления (ApiModels.kt:635, ErrorLocalizationManager.kt:68-71, AppStartupManager.kt:368).

**Проверка:**
- [ ] Любая серверная ошибка показывается пользователю человекочитаемым локализованным текстом (не JSON).
- [ ] После ИИ-запроса счётчик «витаминов ИИ» в UI уменьшается без перезагрузки экрана.

---

## 4. Сессия, квоты и авторизация

### 4.1 SessionManager (DataStore `backend_session`)

**Файл:** `data/remote/SessionManager.kt`.

- Хранит: токен, accountId, признак Google-аккаунта (email + флаг `isGoogleAccount`; fallback-эвристика `accountId.startsWith("google_")`, :125, :177), `authorSlug` (сохраняется из `AuthResponse.authorSlug` и `UserStatusResponse.authorSlug`, а `googleLinked`/`email` также подтягиваются в `saveUserStatus` :197-258), план/подписку/карантин (planName, subscriptionActive, monthlyResetsAt; хелпер `isSelfAuthor()`, :17-58), **все квоты** (ИИ месяц, рецепты день, итерации ассистента день, фото месяц, облако всего), фичи (`allowPhotos`, `maxAgentDepth`) и **таблицу цен ai_costs** (assistant/parse/parsePhoto/searchSinglePer60/searchFinish/searchPlan).
- Двойной доступ: `getTokenBlocking()` — кэш в памяти (`cachedToken`, :109-110) для OkHttp-интерсептора (без корутин), suspend/Flow-версии для UI (:112-121).
- `saveUserStatus` полностью обновляет квоты, `author_slug` и профиль из `UserStatusResponse`; `updateAiRequestsRemaining` (:273-281) точечно правит остаток после ИИ-ответа. `BackupViewModel.uploadRecipeToCloud` после успешной публикации тоже обновляет `getUserStatus(forceRefresh = true)` (чтобы подтянуть свежий `author_slug` и облачную квоту).
- **ai_costs**: записываются из `user/status` (:249-256) и из `app/config` (`saveAppConfig`, :260-271); дефолты в `getSessionFlow` (:155-162): assistant=1, parse=1, parsePhoto=2, searchSinglePer60=1, searchFinish=1, searchPlan=0.
- `clear()` — очистка при logout (и кэша в памяти, :290-293).

**Проверка:**
- [ ] Убить процесс → открыть приложение: сессия восстановлена из DataStore без повторного входа.

### 4.2 DeviceUtils — определение бренда устройства

- `isNothingDevice` (:7-14) — `Build.MANUFACTURER / Build.BRAND / Build.MODEL` содержат «Nothing» (влияет на дефолтную тему и иконку). Фингерпринт устройства и salt-авторизация полностью удалены из клиента (2026-11-27): единственный способ входа — Google-аккаунт.

### 4.3 Вход в приложение (без сессии)

- Токена нет при старте — молчаливая авторизация не выполняется: в Настройках показывается кнопка «Войти через Google» (гейт `googleAuthEnabled` из `app/config`; если конфиг не долетел при старте — `refreshAppConfig` подтягивает его при открытии настроек/облака). Ошибки `SESSION_NOT_FOUND/ACCOUNT_NOT_FOUND/404` при наличии токена поднимают флаг `accountNotFound` с диалогом «сессия сброшена — войдите через Google заново» (AppStartupManager.resetDeletedAccount).

### 4.4 Google-авторизация (OAuth через Credential Manager)

**Файлы:** `GoogleAuthHelper.kt`, `BackupViewModel.kt:517-578` (signInWithGoogle), `BackendRepository.kt:50-73`.

- `GoogleAuthHelper.signInWithGoogle` (:59-67): Credential Manager + `GetGoogleIdOption`; Web Client ID из `BuildConfig.GOOGLE_WEB_CLIENT_ID` (захардкожен в build.gradle.kts:19/26/31 — public client ID, **настройка OAuth завершена**), fallback — константа в коде (:108, :114-118). Возвращает `idToken` (JWT) + email + displayName.
- Поток: помощник → `repo.authWithGoogle(idToken, email)` (:60-72) → контракт `AuthResponse` → сессия сохраняется с флагом Google → `getUserStatus(forceRefresh=true)`.
- **Лимит устройств (макс. 2 на Google-аккаунт, с 27.11.2026 автовытеснение):** третий вход проходит автоматически — сервер сам сбрасывает старейшую сессию, ошибки `DEVICE_LIMIT_REACHED` больше нет. Клиентский диалог «выслать старейшее устройство?» (BackupViewModel.kt:547, `confirmEvictOldestAndSignIn`:581) остаётся как страховка на случай старого сервера — не удалять.
- Отмена в системном диалоге (`GetCredentialCancellationException`) тихо сбрасывает состояние без ошибки (GoogleAuthHelper.kt:89-91; BackupViewModel.kt:566-568).
- Ошибки Google-цепочки (`GOOGLE_AUTH_NOT_CONFIGURED`, `INVALID_GOOGLE_TOKEN`, `GOOGLE_TOKEN_EXPIRED`, `GOOGLE_AUDIENCE_REJECTED`, `GOOGLE_ALREADY_LINKED`, `GOOGLE_UNAVAILABLE`) локализованы в ErrorLocalizationManager.kt:285-308 и покрыты тестами.

**Проверка:**
- [ ] Вход через Google на свежем устройстве: сессия Google, email отображается в профиле.
- [ ] Вход на 3-м устройстве: проходит автоматически (старейшая сессия вытесняется сервером без диалога).
- [ ] Отмена системного шита Google — без сообщения об ошибке.
- [ ] Повторный вход тем же Google-аккаунтом поднимает существующий аккаунт сервера (google_sub), а не создаёт новый.

### 4.5 Перенос подписки

- `createTransferCode` → код + `expiresInSeconds`; `claimTransferCode(code)` → обновление плана в сессии + `getUserStatus(forceRefresh)`. Ошибки: `TRANSFER_*` (нет подписки, неверный код, тот же девайс, `TRANSFER_SOURCE_NOT_FOUND` — «исходный аккаунт не найден» :240-243, истёкший источник, кулдаун 7 дней, лимит 2) — все локализованы (ErrorLocalizationManager.kt:230-263) и проксируются в UI с расшифровкой по HTTP-кодам (400/403/429, BackupViewModel.kt:173-230, расшифровка :216-221).

### 4.6 Квоты и «витамины ИИ»

- Цены ИИ-операций приходят с сервера (`ai_costs` в `app/config` и `user/status`) и хранятся в DataStore (§4.1).
- Прогноз стоимости поиска перед запросом: `getSingleSearchCostForecast` = ceil(кол-во рецептов / 60) × цена за 60; `getTwoPhaseSearchCostForecast` = plan+finish (RecipeListViewModel.kt:129-137).
- Форматирование «N витамин ИИ / витамина ИИ / витаминов ИИ» — `FormatUtils.formatVitaminAi` с русской плюрализацией + EN-вариант и компактный режим «вит. ИИ» (FormatUtils.kt:13-43; тесты FormatUtilsTest).
- Исчерпание → сервер `QUOTA_EXCEEDED`; ErrorLocalizationManager подставляет серверный текст, если он «витаминный», иначе свой текст (ErrorLocalizationManager.kt:73-79).

---

## 5. Старт приложения

**Файлы:** `MainActivity.kt`, `AppStartupManager.kt`, `CookingNavHost.kt`.

Последовательность:
1. `MainActivity.attachBaseContext` — локаль из `cooking_prefs/app_language` (ru по умолчанию) до super.onCreate (MainActivity.kt:25-34).
2. `onCreate`: init менеджеров (ThemeManager, ViewModeManager, LogoManager, AppIconManager, AppLocaleManager, **ActiveCookingManager** — восстановление таймеров), edge-to-edge, запрос POST_NOTIFICATIONS на API 33+, разбор deep-link интента (`OPEN_RECIPE_ID`/`OPEN_STEP_INDEX` от таймер-уведомлений).
3. `CookingNavHost` → `LaunchedEffect`: `AppStartupManager.checkAppLaunch`:
   - Нет сети → тихо выйти из проверки (offline-режим, всё локальное работает);
   - `GET app/config` → флаги фич (`parseEnabled/assistantEnabled/aiSearchEnabled/feedbackEnabled/googleAuthEnabled`, дефолты true кроме googleAuthEnabled=false, AppStartupManager.kt) + `aiCosts` + `maintenance_message`;
   - **анонсы** `config.announcement` (обрабатываются ДО ранних возвратов при техработах/форс-апдейте, с фильтром по `min/maxAppVersion`, временем `created_at`, сохранением в `server_notifications` и показом `AnnouncementDialog` + `ServerStatusBanner` до прочтения);
   - техработы: `maintenance.global`/503 → `MaintenanceDialog` (`showMaintenanceDialog`, закрытие диалога через `dismissMaintenance` не снимает локальную блокировку `isMaintenance`/`isModuleDown`) + запись нового инцидента в центр сообщений (`maint_<scope>_<ts>`) + живой `ServerStatusBanner`; модульные флаги `maintenance.modules` и живые `503 MAINTENANCE` из `BackendRepository.parseError` также записываются в центр сообщений и блокируют свои разделы (включая плашку в настройках аккаунта при `auth`); `VERSION_CODE < minVersionCode` → `ForcedUpdateDialog` (`updateUrl`); ошибки 503/426/MAINTENANCE/UPGRADE_REQUIRED мапятся на те же состояния;
   - прочие ошибки → диалог «Сервер недоступен» (локальные функции продолжают работать);
   - сессия: нет токена → без авторизации (кнопка входа в Настройках); есть → `getUserStatus`; `ACCOUNT_NOT_FOUND` → диалог сброса сессии (AppStartupManager.kt).
4. Универсальный предгейт перед любым ИИ-вызовом: `AppStartupManager.canUseNetworkAi(context, isAssistant/isSearch)` — проверяет онлайн, техработы своего модуля (`maintenanceBlockReason`) и выключенные фичи **до** отправки запроса; облачные (не-ИИ) вызовы перехватывает `BackendRepository.maintenanceGuard`. Ручная проверка статуса и переход в центр сообщений доступны также из раздела настроек `ABOUT_FEEDBACK` («Сообщения и статус сервера»).

**Проверка:**
- [ ] Полётный режим: приложение открывается, локальные рецепты/готовка/таймеры работают, ИИ-кнопки дают понятное «нет сети».
- [ ] Техработы (503): диалог при старте + уведомление в колокольчике, ИИ/облачные запросы блокируются локально (в Logcat нет исходящих вызовов), локальные рецепты/готовка работают.
- [ ] Старая версия: форс-обновление с работающей кнопкой перехода.
- [ ] Аккаунт удалён на сервере: диалог сбрасывает сессию, повторный вход через Google восстанавливает облако без потери локальных данных.

---

## 6. Облачные рецепты и каталог

**Файл:** `ui/viewmodel/RecipeListViewModel.kt` (вкладка CLOUD), `BackendRepository`.

- **Каталог:** две категории — «Открытые рецепты» (`GET recipes/public`) и «Мои загрузки» (`GET recipes`); ленивая загрузка при первом открытии категории (RecipeListViewModel.kt:521-541, 583-609).
- **Поиск по облаку:** `GET recipes/search?q=...` — минимум 2 символа, пустой результат → сообщение «Ничего не найдено».
- **Загрузка на облако:** рецепт сериализуется `exportSingleRecipeJson` → `POST recipes/upload`; в качестве облачного ID отправляется `cloudId` рецепта, а при его отсутствии — глобальный `recipeId` (`rcp_*`) (RecipeListViewModel.kt:828-860); при успехе локальному рецепту прописываются `cloudId` + `accessCode` из ответа. 404 от сервера → `handleRecipe404(cloudId)` (локальная зачистка битой облачной ссылки). Видимость переключается `POST recipes/visibility`, удаление `DELETE recipes/{id}`.
- **Скачивание по ID или коду доступа:** умное разрешение ввода (RecipeListViewModel.kt:850-900):
  1. Ввод не в формате `cloud-...` и длиной 6–16 → сначала пробуем как код доступа (`GET recipes/access/{code}`);
  2. Иначе — как ID (`GET recipes/{id}`);
  3. Если ID не нашёлся и формат был неоднозначный — фолбэк-попытка по коду.
  После успеха: `importSingleRecipeJson(payloadJson)` → `updateRecipeCloudInfo(localId, recipeId, code)`.
- **Дефолты при скачивании** (серверный санитайзер вырезает личные поля; клиент задаёт `status="PLANNED"`, `isFavorite=false`, `rating=0`, `postCookNote=""` — политику сервера поддерживает маппинг в `RecipeExporter.exportableToRecipeWithDetails`, RecipeExporter.kt:279-333).

**Проверка:**
- [ ] Публичный рецепт виден у другого пользователя в каталоге и скачивается; личные поля у скачанной копии чистые.
- [ ] Код доступа работает и как `XXXX-код`, и как ID; неверный код — понятная ошибка `INVALID_ACCESS_CODE`.
- [ ] Скачанный рецепт получает `cloudId` исходника → повторное скачивание не плодит дубликаты (тот же `recipe_id`).

---

## 7. Облачный бэкап (бэкенд) — ⚠️ LEGACY, эндпоинт удалён с сервера

> **21.11.2026 сервер УДАЛИЛ эндпоинт `recipes/backup`** (миграция 013 воркера, таблица `recipe_backups` сброшена) — отвечает **404**. Клиентский код сохранён (см. ниже) и обрабатывает 404 как обычную ошибку: кнопки «Серверный облачный бэкап» в Настройках (SettingsSections.kt:1562-1610) фактически **нерабочие против прод-сервера** — generic-ошибка без деградации UI. Актуальные бэкапы — Google Drive ZIP (§8) и локальный JSON (§21). Код не удалять молча: сначала убрать UI-секцию, потом репозиторий, потом DTO (проверить `rules.keep`).

**Файлы (клиентский код жив):** `RecipeRepository.kt:368-404`, `RecipeExporter.kt:335-439`, `CookingApiService.kt:106-112`.

- **Выгрузка:** лимит 500 рецептов (проверка до запроса, RecipeRepository.kt:370-373). Каждый рецепт превращается в `BackupRecipeDto` (`recipeToBackupDto`, RecipeExporter.kt:335+) со **строгими ограничениями полей** (защита от отклонения на сервере): title ≤200 («Рецепт» при пустом), prep/cook ≤ 10080, порции 0.1–999, yieldUnit ≤30, rating 0–5, notes/postCookNote ≤2000, шпаргалка ≤100/≤20, КБЖУ coerce ≤100000, cloudId ≤120, accessCode ≤20. Статус валидируется в белом списке (иначе PLANNED).
- **Восстановление:** `GET recipes/backup` → `exists?` → маппинг `backupDtoToRecipeWithDetails` → `replaceAllData` (транзакционная **полная замена** базы). Отсутствие бэкапа — явная ошибка «Облачный бэкап отсутствует».
- **Статус-запрос** (`refreshCloudBackupStatus`) показывает пользователю, есть ли облако и сколько рецептов.
- Тесты: `CloudBackupAndAiSearchV2Test.testBackupDtoRoundtrip` (roundtrip DTO↔модель), `testBackupDtoLimitsAndClamping` (лимиты не режут корректные данные), `testFullDatabaseBackupExportImportWithCollectionsAndAuthors` (полный JSON roundtrip с подборками и авторами).

**Проверка:**
- [ ] Выгрузка 500+ рецептов даёт сообщение о лимите без сетевого запроса.
- [ ] Выгрузка → удаление приложения → восстановление: все рецепты 1:1 (статусы, избранное, порции, теги, шаги).
- [ ] Восстановление при пустом облаке — понятная ошибка, база не тронута.

---

## 8. Google Drive: ZIP-бэкапы и выборочное восстановление

**Файлы:** `data/remote/drive/GoogleDriveManager.kt`, `data/local/DriveBackupService.kt`, `data/local/BackupArchiveManager.kt`, `ui/viewmodel/BackupViewModel.kt:646-1062`.

### 8.1 Доступ к Диску

- Скоуп строго `drive.appdata` (скрытая папка приложения, не занимает видимое место пользователя).
- Токен через Identity Authorization Client; хранится в prefs с окном валидности 50 минут (токен Google живёт ~1 час) (GoogleDriveManager.kt:51-60). Истёк → `requestDriveAccess` (может вернуть PendingIntent для системного диалога).
- CRUD: `listFiles` (appDataFolder, до 100 файлов, с appProperties), `uploadFile` (multipart, метаданные + файл), `downloadFile` (alt=media), `deleteFile` (404 считается успехом). Спец-ошибка `DriveStorageQuotaExceededException` на 403 storageQuotaExceeded.

### 8.2 Архив ZIP (`BackupArchiveManager.createBackupZip`)

Структура архива (порядок критичен):
1. **`manifest.json` — всегда первая запись** (version, createdAt, backupName, mediaPreset, список `{recipeId, title, updatedAt, contentHash}`) — читается без полной распаковки (BackupArchiveManager.kt:259-266, 423-437);
2. `recipes.json` — полные DTO всех рецептов (URI картинок заменены на `media/<sha256-16>.ext`);
3. `collections.json`, `authors.json`, `settings.json` — если непустые;
4. `media/*` — дедуплицированные изображения (hash от байтов).

- **Пресеты медиа** (`MediaBackupPreset`): `NO_MEDIA` (только текст), `ECO` (WebP 720p, 65%), `BALANCE` (WebP 1080p, 80%, дефолт), `ORIGINAL` (без сжатия). Сжатие с масштабированием (scaleDown по большей стороне) (BackupArchiveManager.kt:686-737).
- `estimateBackupSize` — предрасчёт размера для предупреждения пользователя (эвристики 900 Б/рецепт текст, 65/170/500 КБ на картинку по пресету).
- Максимальное сжатие ZIP (`Deflater.BEST_COMPRESSION`), прогресс-колбеки по этапам.

### 8.3 Квоты и ротация (`DriveBackupService.uploadBackupToDrive`)

Три сценария, каждый со своим алертом (`QuotaAlert`/`QuotaException`, DriveBackupService.kt:9-25):
- **A**: суммарный вес существующих бэкапов + новый > лимита (`maxBackupStorageMb`, дефолт 200) → если `autoRotate` — удаляются старейшие копии до влезания; иначе ошибка с «использовано X из Y МБ»;
- **B**: сам архив больше выделенного лимита — ошибка с подсказкой увеличить лимит/снизить качество;
- **C**: Google Диск реально переполнен (storageQuotaExceeded) — ошибка «освободите место на Диске».

- Файлы бэкапов помечаются `appProperties: isBackup=true, backupName, mediaPreset, sizeBytes`; имена `backup_<timestamp>.zip`. Список бэкапов фильтрует служебные файлы синка (sync_index, settings.json.gz) (DriveBackupService.kt:32-43).
- `deleteDriveBackup` + автообновление списка.

### 8.4 Превью, diff и выборочное восстановление

Поток (`BackupViewModel.previewDriveBackup/previewLocalZip → executeSelectiveRestore`):
1. Скачать ZIP (или скопировать локальный URI) во временный файл;
2. `readManifestOnly` — только manifest.json;
3. `diffWithLocalDatabase`: по `recipeId` сопоставить с локальной базой; по `contentHash` классифицировать **NEW / CHANGED / UP_TO_DATE** (BackupArchiveManager.kt:442-490);
4. По умолчанию выделены NEW+CHANGED; пользователь может переключать чекбоксы, «выбрать всё»/«снять всё»;
5. `restoreSelectedRecipes` (4 прохода): (а) чтение recipes.json с фильтром по выбранным id и сбор нужных media; (б) извлечение **только нужных** картинок в `filesDir/recipe_images`; (в) сохранение рецептов через `saveFullRecipe` (существующий `recipe_id` → UPDATE, новый → INSERT — восстановление не плодит дубликаты); (г) восстановление подборок и авторов;
6. Временный файл удаляется; отмена превью тоже чистит.

**Проверка:**
- [ ] Создание бэкапа NO_MEDIA/ECO/BALANCE/ORIGINAL: размеры соответствуют ожиданиям, картинки в архиве дедуплицированы.
- [ ] Превью корректно показывает три группы (новые/изменённые/актуальные) на известном сценарии.
- [ ] Выборочное восстановление 1 рецепта из бэкапа на 100 не трогает остальные.
- [ ] Повторное восстановление того же рецепта обновляет его, а не дублирует (recipe_id → UPDATE).
- [ ] Сценарии квот A/B/C дают разные, правильные сообщения; ротация удаляет именно старейшие.
- [ ] Синхронизационные файлы не попадают в список бэкапов.

---

## 9. Дельта-синхронизация с Google Диском

**Файл:** `data/local/DriveSyncManager.kt` (+ `DriveSyncWorker` для WorkManager).

Формат: отдельные gzip-файлы в appDataFolder — `sync_index.json.gz` (индекс всех рецептов: recipeId, title, updatedAt, contentHash), `settings.json.gz`, `collections.json.gz`, `authors.json.gz`, карточки рецептов `sync_rcp_<recipeId>.json.gz`.

**Режимы (`SyncMode`):** `SETTINGS_ONLY`, `RECIPES_ONLY`, `ALL`.

Поток `performSync` (DriveSyncManager.kt:201+):
1. Проверки: syncEnabled в настройках; Drive авторизован. Иначе — мягкий отказ с сообщением.
2. **Настройки:** если облачный файл новее сохранённого `modifiedTime` → скачать и применить (тема, лимиты бэкапов, пресет, голос); если файла нет → выгрузить локальные; иначе — актуально.
3. **Рецепты (дельта в обе стороны, с учётом tombstones — §2.10):**
   - *Локальное → облако (2A, :341-357):* для каждого локального рецепта сравнить `contentHash` с индексом: нет в индексе → выгрузка; хеши равны → пропуск; локальный `updatedAt ≥ облачному` → выгрузка; иначе пропуск (облако новее). **Tombstone новее облачной записи → файл `sync_rcp_<id>.json.gz` удаляется с Диска, индекс помечается `isDeleted=true`.** Перед выгрузкой старая карточка-файл удаляется (replace).
   - *Tombstones → облако (2B, :482-497):* отдельный проход по всем tombstones — удаление облачных файлов/маркеров удалённых рецептов.
   - *Облако → локальное (2C, :499-516):* облачный `isDeleted` → tombstone с `deletedAt = cloudItem.updatedAt` + локальное удаление; отсутствует локально → скачать; хеши разные И облачный `updatedAt` больше → скачать и сохранить с `preserveUpdatedAt=true`.
   - **Конфликт-детекция (:515-528):** `localHash != lastSyncedHash && cloudHash != lastSyncedHash && localHash != cloudHash` (обе стороны правили независимо) → скачанная копия сохраняется **отдельным рецептом «… (конфликт)»** с новым recipeId (:543-545), локальная строка не трогается (её `lastSyncedHash` возвращается на место, :618). После скачивания пишется `lastSyncedHash = dto.contentHash` (:578, :614), после успешной синхронизации удаления — `removeTombstonesForRecipe` (:616).
   - Индекс перезаписывается, если были выгрузки (или индекса не было).
4. **Подборки:** облако новее по `updatedAt` → применить; локальный список всегда выгружается поверх (replace-семантика).
5. **Авторы:** слияние без удаления (cloud → local по отсутствующим slug), затем выгрузка объединённого списка.
6. Итоговое сообщение: «выгружено X, скачано Y, подборки/авторы: да/нет».

`DriveSyncWorker` (CoroutineWorker): пересобирает репозиторий из синглтона БД и вызывает `performSync`; `Result.retry()` при ошибке.

**Проверка:**
- [ ] Правка рецепта на устройстве A → синк → синк на устройстве B: правка приехала (хеш/updatedAt решают).
- [ ] Одновременные правки одного рецепта: побеждает более свежий `updatedAt` (конфликт решается детерминированно, без дублей).
- [ ] Режим SETTINGS_ONLY не трогает рецепты; RECIPES_ONLY не трогает тему.
- [ ] Выключенный синк: кнопка/воркер показывают «Синхронизация выключена», а не падают.

---

## 10. ИИ-оцифровка рецептов

**Файлы:** `RecipeEditViewModel.generateWithGemini` (RecipeEditViewModel.kt:269-333), `AiGenerationProgressBox.kt`, `RecipeImportParser`, `AiPromptTemplates`.

Двухуровневая схема с фолбэком:

1. **Предгейт** `canUseNetworkAi(context)` (нет сети / техработы модуля ai_parse / функция выключена сервером; RecipeEditViewModel.kt:279) — ошибка до запроса.
2. **Приоритет — бэкенд** (`POST recipe/parse`): текст (≤4000 симв., валидируется и на сервере) или фото (base64 + mime, требует тарифной опции `allowPhotos`). Ответ `RecipeJsonDto` → `toParsedRecipe()` (ApiModels.kt:707+: amount парсится через `parseSafeAmount`, т.е. строка «200 г» → 200 + юнит).
3. **Квоты:** `remaining_month` обновляется; ошибки квот — терминальные, фолбэка на прямой Gemini **нет** (чтобы не обходить лимиты): `PHOTO_QUOTA_EXCEEDED` (:307-310) и `QUOTA_EXCEEDED`/`PHOTO_RESTRICTED`/`FREE_TIER_QUARANTINE`/`ACCOUNT_BANNED` (:311-314).
4. **Фолбэк — прямой Gemini** (личный ключ пользователя, раздел 11) при сетевых/серверных ошибках бэкенда (:322-327).
5. **Результат:** `populateFromParsedRecipe` (:226-265) заполняет форму редактора (включая группы ингредиентов, шпаргалку шефа, теги) и триггерит анимацию ИИ-заполнения (`aiFillAnimationTrigger`, :265); пользователь сохраняет сам — ИИ никогда не пишет в БД без пользователя.
6. **Прогресс-бокс** (`AiGenerationProgressBox`): 5 стадий (0–25 подключение, 25–55 анализ, 55–80 шаги/таймеры, 80–95 финализация, 100 готово) с гарантией читаемости каждой стадии (задержки 800–1000 мс) и ротацией кулинарных советов каждые 3.5 с; завершение по флагу `isCompleted`.

**Проверка:**
- [ ] Вставка сырого текста рецепта → ИИ-кнопка → поля редактора заполнились, группы ингредиентов выделены, шаги перенумерованы.
- [ ] Фото рецепта на тарифе без photo: понятная ошибка PHOTO_RESTRICTED; при исчерпанном лимите — PHOTO_QUOTA_EXCEEDED.
- [ ] При недоступном бэкенде (но валидном ключе Gemini) оцифровка всё равно работает через прямой канал.
- [ ] Отмена/закрытие экрана во время запроса не пишет в БД.

---

## 11. Прямой канал Gemini

**Файл:** `domain/ai/GeminiApiService.kt`, `domain/ai/GeminiSettingsManager.kt`.

- **Настройки** (`cooking_prefs`): API-ключ (**дефолтный ключ — пустая константа** `DEFAULT_API_KEY = ""`, GeminiSettingsManager.kt:19; ключ вводится пользователем в Настройках, никакого захардкоженного ключа нет), модель (дефолт `gemini-3.8-flash`; пресеты 3.7/3.5/3.3/3.1-flash; старые имена gemini-1.5/2.0/2.0-lite авто-мигрируют на дефолт, :63-73), кастомный Base URL (валидация схемы http/https; дефолт `https://generativelanguage.googleapis.com`). Доступен список «Шеф-Флеш» моделей + динамическая загрузка моделей провайдера.
- **`generateRecipe`** (JSON-режим, :95-166): системный промпт `AiPromptTemplates.AI_RECIPE_JSON_PROMPT` (строгий JSON-формат, требование секций groupName, токены `@[Ингредиент (Секция)]`, шпаргалка шефа) + запрос пользователя + опциональное фото; `temperature 0.2` + `responseMimeType application/json` (:125). Фото читается с безопасным сэмплингом (сначала bounds, потом inSampleSize до макс. 1600px, :416-423) — защита от OOM. Ответ: склейка всех parts **без `thought=true`** (thinking-модель не смешивает рассуждения с ответом, :166), чистка markdown-заборов, парсинг `RecipeImportParser.parse`.
- **`generateAssistantReply`** (свободный текст для ассистента, :315-374): temperature 0.3 (:331); `thinkingBudget` из экспериментальных настроек (OFF/512/2048); `maxOutputTokens = budget + 1024` (:334); thinking-части отфильтрованы (:374), при «пустом ответе» берутся любые текстовые части.
- **`testConnection` (:178) / `fetchAvailableModels` (:236):** GET модели / списка моделей с дружелюбными ошибками (неверный ключ → подсказка aistudio.google.com; 403 → блокировка).
- **Жёсткий выключатель:** `ExperimentalSettingsManager.isAiDisabled` — проверяется во всех 4 точках входа (:101, :180, :238, :316), все ИИ-вызовы падают сразу с понятной ошибкой (экспериментальная настройка, без UI-тумблера).
- Сетевые настройки (DoH) применяются через общий `AppOkHttp` — ИИ-клиент собирается с тем же DNS-механизмом, что и бэкенд (ExperimentalNetwork.kt:194-209).

**Проверка:**
- [ ] Неверный ключ: тест соединения даёт осмысленный ответ, а не «HTTP 400».
- [ ] Кастомный URL-провайдер (прокси): генерация работает, невалидный URL отсекается при сохранении.
- [ ] Thinking OFF/512/2048 реально меняет промпт (в Logcat тела запросов видно `thinkingConfig`).
- [ ] Ответ с markdown-обёрткой ```json успешно парсится.

---

## 12. Кухонный ассистент (агентный режим)

**Файлы:** `domain/ai/CookAssistantTools.kt`, `ui/viewmodel/CookModeViewModel.kt:333-526`, `ui/component/CookAssistant.kt`.

**Идея:** модели не отдаётся весь рецепт — только краткий индекс (название, порции, шаг N из M, последние 12 сообщений диалога). Модель получает протокол инструментов; если данных не хватает — отвечает строкой `TOOL: имя | аргумент`, приложение локально выполняет инструмент и подкладывает результат обратно. Токены тратятся только на реально нужные данные.

**Двухуровневый цикл (`askAssistant`, CookModeViewModel.kt:380+):**
1. **Служебные фразы-команды:** «сделай это / примени / применить / подтверждаю / обнови / да / сделай» (:386-388) → немедленное применение последнего неподтверждённого ProposedUpdate (:390-398).
2. **Уровень 1 — бэкенд** (`POST assistant/step` с `allow_recipe_updates=true`): цикл до `MAX_TOOL_ITERATIONS=3` (константа в CookAssistantTools; цикл :442-453):
   - ответ `tool_call` (или строка `TOOL:`) → парсинг (`parseToolCall` — устойчив к алиасам: `steps`→`get_all_steps`, `kbzhu`→`get_nutrition`, `next_step`→`go_to_step`, embedded-цифры `go_to_step_3` → имя+аргумент, CookAssistantTools.kt:65-88) → локальное выполнение → в чат добавляется служебное сообщение «🔧 инструмент (аргумент)» → результат подмешивается в сообщения → следующая итерация;
   - ответ `text` → финальный ответ (при пустом content берётся `proposed_update.summary`).
3. **Уровень 2 — фолбэк на прямой Gemini** (личный ключ) с тем же инструментным протоколом (:504-506), если бэкенд недоступен/не ответил.
4. **Инструменты (9, CookAssistantTools.kt:37-45):** `get_step N`, `get_all_steps`, `get_ingredients` (с пересчётом под текущие порции и выбранные юниты!), `get_notes`, `get_raw_notes`, `get_chef_sheet`, `get_nutrition`, `go_to_step N|next|prev` (листает экран), `suggest_timer «время | подпись»` (парсинг «10 минут»/«90 сек» → кнопка запуска таймера в чате).
5. **UI:** чат с пузырями; сообщения-инструменты отображаются служебно; таймер-подсказка — кнопка (`startTimerFromSuggestion` :553: если таймер шага уже есть — **добавляет** время, а не перезапускает); история FIFO 12 сообщений (:423, константа :631; служебные «🔧» не попадают в промпт).

**Краевые случаи:** отсутствие рецепта в момент вопроса → «рецепт ещё загружается»; исчерпание итераций без финального ответа → «не удалось собрать ответ, переформулируйте»; таймер с нераспознанным временем → сообщение модели об ошибке формата.

**Проверка:**
- [ ] «Сколько сахара на 6 порций?» — ответ с пересчётом (инструмент get_ingredients учитывает масштаб порций).
- [ ] «Перейди к шагу 3» — экран листается; «следующий шаг» через ассистента тоже.
- [ ] «Поставь таймер 10 минут варить бульон» — появляется кнопка таймера; второй раз — время добавляется к существующему.
- [ ] «Разбор полётов» + «сделай это» — правка применяется без повторного вопроса.
- [ ] При выключенном бэкенде ассистент отвечает через личный ключ Gemini.

---

## 13. Су-шеф «Разбор полётов» (ProposedUpdate)

**Файлы:** `ApiModels.kt:273-292` (ProposedUpdateDto), `RecipeRepository.applyProposedPatch` (RecipeRepository.kt:406-481), `CookModeViewModel.applyProposedUpdate` (CookModeViewModel.kt:575-615, dismissProposedUpdate :617+), `CookAssistant.kt:342+` (ProposedUpdateCard).

- Сервер (или фолбэк-модель) в `assistant/step` может вернуть `proposed_update: {summary, patch}`. Patch: title, notes, postCookNote, chefHeatingType/Temperature/Timing, suggested_status, ingredient_amounts[{name, new_amount}], change_summary.
- **Diff-карточка** в чате ассистента показывает, что именно изменится; кнопки «Применить» / «Отклонить» (`isApplied`/`isDismissed` флаги — повторное применение исключено).
- **Защита от «мусорных» заметок:** `isSummaryText` (RecipeRepository.kt:415-424) — если сервер прислал в notes/postCookNote фразу-описание изменения («изменил…», «обновил…», «по запросу…» и т.п. или точный текст change_summary), поле **не** затирается (:425-426).
- **Патч ингредиентов:** нечёткое сопоставление по имени (`contains` в обе стороны); `parseAmountAndUnit` понимает абсолютные («250 г») и относительные («на 50 меньше/больше» — от текущего количества, :449+); неверное количество → остаётся старое; примечания: «очистил/без описания» в summary → note очищается, иначе новая пометка дописывается через «; ».
- Сохранение — через `saveFullRecipe` (пересчёт хеша, FTS, перезапись шагов без изменений).
- **Best-effort облачный синк:** если у рецепта есть `cloudId`, обновлённый JSON сразу выгружается `POST recipes/upload`; ошибка синка не откатывает локальное применение (runCatching) (CookModeViewModel.kt:545-552).
- Toast-обратная связь об успехе/ошибке.

**Проверка:**
- [ ] Просьба «уменьши сахар на 30 г» → карточка diff с корректным новым числом → «Применить» → ингредиент обновлён, карточка закрыта для повторного применения.
- [ ] Notes рецепта не затираются фразой «обновил рецепт…» (isSummaryText).
- [ ] «Очисти описание муки» → note ингредиента действительно очищается.
- [ ] Облачный рецепт после применения патча обновляется и в облаке (проверить с другого устройства).
- [ ] Отклонённая карточка не применяется ни по кнопке, ни по фразе «сделай это».

---

## 14. Двухфазный ИИ-поиск

**Файл:** `ui/viewmodel/RecipeListViewModel.kt` (блок ИИ-поиска ~:1120-1300; + `CloudBackupAndAiSearchV2Test`).

**Режимы:** `auto` (двухфазный при >60 локальных рецептах, иначе одиночный, :1158), `two_phase`, `single` — выбор пользователя. Область (`scope`): `all` / `local` / `cloud`. Интент: `search` / `menu` (к запросу автоматически добавляется инструкция собрать меню из 4 категорий с распределением КБЖУ).

**Поток двухфазного поиска:**
1. Предгейт `canUseNetworkAi(isSearch=true)`. Сообщение пользователя капится до 600 символов, история тоже (:1126-1129).
2. **Фаза plan** (`POST recipes/ai-search/plan`, квоту **не** списывает): сервер возвращает `search_token` (TTL 600 с) + план `{keywords[], ingredients[], min/max_minutes}` + `cloud_found`. Клиенту передаются `cloud_ids` уже установленных облачных рецептов — чтобы не предлагать скачанное повторно.
3. **Локальный фильтр** (`filterLocalRecipesForPlan`, companion-функция :1278): по min/max времени; по ключевым словам (title/notes/tags/ingredients, contains; пустое ключевое слово — «совпадение»); по обязательным ингредиентам (все должны быть). Берутся **до 30 matches** (:1174, повторно после re-plan :1202).
4. **Фаза finish** (`POST recipes/ai-search/finish` со searchToken + localMatches, **списывает квоту**). Ответ: `reply` (текст-комментарий ИИ) + `results[]` ({source: local|cloud|hint, id, title, tags, minutes, reason}).
5. **Авторетрай при истёкшей сессии:** если finish упал с `SEARCH_SESSION_EXPIRED` (410) / `SEARCH_SESSION_NOT_FOUND` (404) **или старыми** `SESSION_EXPIRED` / `SESSION_NOT_FOUND` (совместимость со старыми серверами, :1188-1191) — один полный re-plan и один повторный finish с новым токеном.
6. **Защита от двойного списания квоты:** `processedFinishTokens` (synchronized set, :182) — повторный finish с тем же токеном невозможен.
7. **Дедупликация результатов** (`deduplicateAiSearchResults`): по id и нормализованному title; облачный результат, совпавший с локальной копией (по cloudId или точному названию), **переписывается как локальный** с локальным id — пользователь откроет свой рецепт, а не будет качать дубль.
8. **Рендер результатов** (RecipeListScreen.kt:~4100): тег «Локальный»/«Облако»/«Гарнир / Напиток» (:4109-4110; hint-результаты и гарнирные теги некликабельны); клик по локальному → обзор рецепта, по облачному → диалог скачивания. Кнопка «Сохранить в подборку» создаёт подборку из локальных результатов («ИИ-меню (dd.MM)»).
9. **Фолбэк на одиночный поиск** (`POST recipes/ai-search`): если plan/finish провалились (или режим single) — один запрос, в котором для scope≠cloud передаётся каталогизатор локальных рецептов: **до 240** компактных DTO (id, title, tags, minutes, ингредиенты строкой, status, cloudId) (:1234).

**Прогноз квоты** показывается до запроса (раздел 4.6).

**Проверка:**
- [ ] >60 рецептов + режим auto → двухфазный протокол (в Logcat два вызова plan/finish), квота списывается один раз.
- [ ] Прерывание между plan и finish (например, смена сети) → повторный запрос запускает новый plan; старый токен не переиспользуется.
- [ ] Симуляция 410 от finish → автоматический re-plan + finish без действий пользователя.
- [ ] Рецепт, уже скачанный из облака, приходит в результатах с тегом «Локальный» и открывает локальную копию.
- [ ] Интент «меню» возвращает набор с гарниром/напитком (hint-элементы не кликабельны).
- [ ] «Сохранить в подборку» создаёт подборку из локальных результатов.

---

## 15. Режим готовки и таймеры

**Файлы:** `CookModeViewModel.kt`, `ui/screen/CookModeScreen.kt`, `ui/util/ActiveCookingManager.kt`, `ui/util/TimerNotificationManager.kt`, `ui/util/NotificationActionReceiver.kt`.

### 15.1 Экран готовки

- Две вкладки: **STEP_BY_STEP** (пейджер шагов с шпаргалкой шефа и чек-листами) и **OVERVIEW** (весь рецепт скроллом). Таб задается навигацией (`initialTab`) — из списка, из таймер-уведомления, из подборки.
- **Адаптивность экрана и петли (`CookModeScreen`):**
  - **Разделение «Подготовка» (`activeStepIndex == 0`) ↔ «Активная готовка» (`>= 1`) в `STEP_BY_STEP`:**
    - *Подготовка (`0`):* на `isMediumOrWider` (`>= 600.dp`) и `Expanded` — две колонки: слева (`(widthDp * 0.36f).coerceIn(260.dp, 360.dp)`, CookModeScreen.kt:1191) порции и сгруппированный чек-лист, справа — «Всё готово к старту» + закреплённая внизу кнопка «Начать готовку ->»; на `Compact` — единая вертикальная колонка с закреплённой кнопкой внизу.
    - *Активная готовка (`>= 1`):* левая колонка плавно схлопывается через `AnimatedVisibility` (пружины `MaterialTheme.motionScheme`); контейнер шага центрируется по экрану с `widthIn(max = 720.dp).fillMaxWidth()` (важно: `widthIn` ДО `fillMaxWidth`!), на Medium/Expanded крупный шрифт (`21.sp`/`30.sp`) и внутренние отступы карточки `24–28.dp`, короткий контент центрируется по вертикали (`BoxWithConstraints` + `heightIn(min)`), а панель `Назад / Вперёд` (`54.dp`, `widthIn(max = 720.dp)`) закреплена внизу с `navigationBarsPadding()`.
    - *Быстрый доступ к ингредиентам при скрытой панели:* чип `Ингредиенты` (с бейджем порций) в `CookStepTopBar` открывает `ModalBottomSheet` на `Compact`/`Medium` и правый overlay side-sheet (`340..420.dp`, с `BackHandler` и скримом) на `Expanded`, **не сбрасывая текущий шаг и запущенные таймеры**; клик по пилюле `Подготовка` возвращает левую колонку.
  - **Вкладка `OVERVIEW`:** ингредиенты не схлопываются; при `isTwoPane || isVerticalBookSplit` (`>= 700.dp` или Book Mode) — две колонки (`(widthDp * 0.35f).coerceIn(260..360.dp)` слева: фото/плейсхолдер, теги, порции, ингредиенты; `weight(1f)` с `widthIn(max = 760.dp)` справа: нумерованные шаги, шпаргалка шефа, заметки и КБЖУ, CookModeScreen.kt:1663-1707), на более узких экранах — единый `LazyColumn` в `CookinCenteredScreenBox(maxWidth = 760.dp)`.
  - **Раскладушки (Tabletop и Book Mode):**
    - *Tabletop (`isTabletop && horizontalHingeBounds != null`):* `Column` строго разделён с зазором по `[hingeTopPx, hingeBottomPx]` — верхняя половина: крупный текст шага, inline-чипы и шапка прогресса (без карточки таймера); нижняя половина: переключатель шагов, быстрые кнопки `Ингредиенты` и `Озвучить шаг` (`voiceAssistant.speakStepText()`), активный `StepTimerCard` (или любой запущенный/завершённый таймер) и крупные кнопки `Назад / Вперёд`.
    - *Book Mode (`isBookMode || isSeparatingFold` + `verticalHingeBounds != null`):* в двухколоночных состояниях (`Подготовка`, `Обзор`) и при активной готовке с разделительной петлёй (`isSeparatingFold`) панели выравниваются строго по `hingeLeftPx` и `hingeRightPx` (текст шага слева от сгиба, таймер/озвучка/навигация справа).
  - **Сохранность состояния:** `activeTab`, диалоги, `showIngredientsSheetInStepMode`, `showAssistant`, `isHandsFreeEnabled` перенесены в `rememberSaveable`; позиция и `playWhenReady` видео-плеера (`ExoPlayer` в `MediaViewerUtils.kt`) сохраняются через `rememberSaveable(uriStr)` и `LifecycleStartEffect`.
- `keepScreenOn` (дефолт вкл.) через `FLAG_KEEP_SCREEN_ON` — экран не гаснет во время готовки; тумблер в шапке.
- Порции: +/- с шагом 1 (мин 0.5), кастомный ввод; все ингредиенты пересчитываются (`scaleAndFormatAmount`).
- Чек-листы: ингредиенты подготовки (`prepCheckedIngredients` — Set<Long>) и токены ингредиентов внутри шагов (`stepCheckedTokens` — «шаг_ингредиент»); всё персистится в сессии готовки.
- Таймеры шагов: inline-чипы из `#[]`-токенов и ручной запуск; несколько таймеров одновременно (по одному на шаг).
- Finish Card → `PostCookDialog` (CookModeScreen.kt:2573-2650): статус (VERIFIED/NEEDS_WORK/ARCHIVED), рейтинг (**StarRatingBar** — звёзды 1–5, повторный тап = 0; Components.kt:210-236), заметка после готовки → `updateRecipeStatusAndRating`. Finиш-карточка содержит кнопку «Завершить готовку» (:616-651); чипы VERIFIED/NEEDS_WORK живут на карточках рецептов списка (Components.kt:86-142). DotRatingBar — отдельный компонент для списков/облака (RecipeListScreen, CloudRatingCard, CollectionDetailScreen).
- Меню: редактирование рецепта, печать (Eco/обычная), избранное, корзина.

### 15.2 ActiveCookingManager — сессии готовки и тики

**Ключевые решения:**
- Сессии хранятся **по recipeId** (Map<Long, ActiveCookingSession>, :88-90) — можно готовить несколько блюд одновременно; `activeSession` = последняя по timestamp.
- Персист в prefs как JSON-карта; **сохраняются только сессии с запущенными таймерами** (:164-174, :472-490) — плашка «Продолжить готовку» автоматически исчезает после холодного старта, если таймеров нет.
- **Тики:** coroutine-джоб на каждый таймер (delay 1000), запись состояния в память каждый тик, персист на диск **раз в 10 тиков** (:409-460).
- **Догон после убийства процесса:** `lastTickEpochMs` — при `init()` для каждого запущенного таймера вычисляется реальное прошедшее время (:136-162); если истёк пока приложения не было → таймер завершён и **постится уведомление о завершении**.
- Пауза/старт: `startOrPauseTimer` — завершённый таймер при повторном старте идёт заново (`totalSeconds`), остановленный — с остатка (:273); `toggleTimerState` (:294-334) — пауза/продолжить (кнопка в уведомлении, action `TOGGLE_TIMER` NotificationActionReceiver:37-41).
- `addSecondsToTimer` (:344-380) — добавление времени без смены состояния (кнопка «+1 мин» в уведомлении и в UI); при работающем таймере обновляет ongoing-уведомление; `ensureTimer` (:336-342) создаёт таймер без запуска, если «+1 мин» пришёл к несуществующему таймеру.
- `resetTimer` — остаток = полный, состояние стоп; отмена уведомления и джобы (:382-403).
- `clearSession(recipeId?)` — при выходе из экрана готовки (:492-507).
- **Глобальная плашка активной готовки** — `ActiveCookingTicker` (ui/component): плавает над списками главного экрана, показывает активное блюдо/таймеры и возвращает в готовку (путь открытия без карточки-источника → сброс `recipeTransitionSource(null)`).

### 15.4 Три парсера таймеров (не путать)

- **`domain/timer/TimerParser.kt`** — модель `RecipeTimer/TimerPhase` (`timeMinutes`), `parseTimers`/`formatTimer`/`migrateOldTextTimer`; используется при старте таймера шага (CookModeViewModel.kt:291), чипами редактора (RecipeEditScreen.kt:893, :906, :1378-1379, TimerEditorDialog) и **миграцией старых текстовых таймеров «15 минут» → `#[15min]` при загрузке** (RecipeRepository.kt:54). Модель дублирует TimerPhase из StepTokenParser (timeMinutes vs durationSeconds) — при правках синхронизировать.
- **`domain/parser/StepTokenParser`** — канон для токенов `#[...]` в тексте шагов (§19).
- **`StepTimerParser` (внутри CookModeViewModel.kt:33-58)** — ручной запуск таймера (`parseDurationInSeconds`, `formatTime` M:SS).

### 15.3 Уведомления таймеров

- Канал `cooking_timer_channel` (IMPORTANCE_HIGH, вибро-паттерн 0/400/200/400, TimerNotificationManager.kt:25-43).
- **Ongoing** во время отсчёта: PRIORITY_LOW, `setOngoing(true)`, `setOnlyAlertOnce` (:147-155); contentText «⏸ Пауза • Осталось: M:SS» (+ следующая фаза), subText «Блюдо «X» • Шаг N» (:133-159); кнопки **три**: «+1 мин» (код `id*10+1`), **«Пауза/Продолжить»** (`id*10+3`), «Сбросить» (`id*10+2`) через `NotificationActionReceiver` (broadcast → `addSecondsToTimer`/`toggleTimerState`/`resetTimer`), тап → deep link на рецепт+шаг (`OPEN_RECIPE_ID`, :70-74).
- **Завершение:** PRIORITY_HIGH, автокэнсел, звук (notification→alarm fallback) + отдельный audio-alert через RingtoneManager и вибро-волна (:260-282, :292-312); если разрешение на уведомления не выдано — звук и вибрация всё равно играют (:179-188).
- ID уведомления детерминированный: `(recipeId.hashCode()*31 + step).abs()` (:68, :190) — один и тот же таймер обновляется, а не плодит уведомления.
- На API 33+ перед показом проверяется POST_NOTIFICATIONS (с «тихим» выходом).
- `CookModeViewModel.observeActiveTimers` — **snapshotFlow** по `activeSessionsMap` (CookModeViewModel.kt:121-131): реактивная подписка без поллинга, запись в state только при изменении.

**Проверка:**
- [ ] Таймер 1 мин: идёт отсчёт, ongoing-уведомление обновляется каждую секунду, при нуле — завершающее уведомление со звуком и вибрацией.
- [ ] «+1 мин» из уведомления добавляет время; «Сбросить» — обнуляет и убирает уведомление.
- [ ] Свернуть приложение (не убивать) — отсчёт продолжается, уведомление завершения приходит.
- [ ] Убить процесс с работающим таймером → запустить через 3 мин: таймер показывает 0/завершён и приходит уведомление о завершении (догон по lastTickEpochMs).
- [ ] Тап по уведомлению открывает рецепт на нужном шаге.
- [ ] Несколько таймеров (шаг 3 и шаг 5) идут независимо.
- [ ] Пауза → старт продолжается с остатка; старт завершённого — сначала полный период.
- [ ] Без разрешённых уведомлений: звук/вибрация при завершении всё равно срабатывают.

---

## 16. Голосовой Hands-Free ассистент

**Файл:** `ui/util/CookingVoiceAssistant.kt`, интеграция в `CookModeScreen.kt:321-383` (состояние :321, ассистент :328-364, DisposableEffect :368-376).

- Wake-word «Cookin/Кукин/Кукинг/Cooking» (+ вариант «кук ин» через пробел, CookingVoiceAssistant.kt:184-185) + команда: **дальше/назад** (листание шага), **озвучь/прочитай/скажи** (TTS текущего шага, токены `@[]`/`#[]` вычищаются, :154), **таймер/старт**, **стоп/пауза** (останавливает озвучку); EN-варианты команд (:184-216).
- Распознавание: системный `SpeechRecognizer` (ru-RU/en-US по локали, :123), **непрерывный цикл**: ошибка/конец фразы → рестарт через 500 мс (:133-139), пока `shouldKeepListening`; partial results обрабатываются на лету (:103-108).
- TTS: локаль по языку приложения (:56); готовность TTS проверяется; `stopSpeaking` при стоп-команде.
- Включается **тумблером в меню экрана готовки** (`rememberSaveable`-состояние + runtime-запрос RECORD_AUDIO, CookModeScreen.kt:321-326, :508-548); настройка `handsFreeVoiceEnabled` существует в AppSettingsManager (:57, :71) и в Настройках, но экраном готовки не читается — НЕ считать её выключателем.
- Команды мапятся в колбеки на экране (NEXT/BACK → пейджер; TIMER → запуск таймера активного шага).

**Проверка:**
- [ ] «Кукин, дальше» листает шаг; «Кукин, назад» возвращает; «Кукин, озвучь» читает шаг вслух без служебных токенов.
- [ ] После каждой команды микрофон сам возобновляет прослушивание.
- [ ] Переключение языка приложения меняет язык распознавания/озвучки.

---

## 17. Печать рецепта

**Файл:** `ui/util/RecipePrintHelper.kt`, вызовы из CookModeScreen.kt:542, 552, 1545.

- Через PrintManager + WebView: HTML A4-портрет (поля 12–15 мм), шапка (название, prep/cook, порции), ингредиенты в **2 колонки** с чекбоксами ☐ и точечными лидерами, шаги с чекбоксами и нумерацией, заметка шефа.
- Служебные токены `@[...]`/`#{...}` вычищаются в человекочитаемый текст; HTML-эскейпинг всех пользовательских строк (XSS-safe печать).
- **Eco-режим (Ч/Б, Zero-Ink):** чёрный текст, белая заливка, рамка заметки пунктиром; обычный режим — лёгкие заливки.
- Масштаб ингредиентов под выбранное количество порций.

**Проверка:**
- [ ] Печать открывает системный диалог печати с A4-превью; токены в тексте не видны.
- [ ] Eco-режим — без цветных заливок.

---

## 18. Редактор рецептов и парсинг

**Файлы:** `RecipeEditViewModel.kt`, `ui/screen/RecipeEditScreen.kt`, `domain/parser/RecipeImportParser.kt`.

### 18.1 Форма и сохранение

- Состояние — plain-строки (amountStr и т.п.); парсинг чисел только при сохранении (`parseSafeAmount`; невалидное → 0 + хвост в note ингредиента).
- Быстрый черновик (**UI-флаг `isQuickDraft` в RecipeEditViewModel, не поле БД**; :46, :138, :174): пустой title при сохранении → «Быстрая заметка NNNN» (:555, `currentTimeMillis() % 10000`); черновик определяется и по наличию rawNotes при пустом title. Роут-параметр `draft` — только проброс в экран.
- Ингредиенты: группы (groupName — секции «Для теста» и т.д.), перемещение вверх/вниз и удаление (:368-402; переименование группы НЕ реализовано — `renameGroup` в коде нет).
- Шаги: перенумерация при любом удалении/перемещении; картинки шага отдельным списком (JSON в `imageUrisJson`).
- Теги: свободный ввод + чипы из существующих (`allTags` Flow).
- КБЖУ-блок скрываемый; фотографии рецепта без дубликатов.
- **Адаптивный редактор (`RecipeEditScreen`):** быстрый черновик центрирован в `CookinCenteredScreenBox(maxWidth = 760.dp)` (с компактной высотой `rawNotes` при `isCompactHeight`); визуальный редактор на `isTwoPane` раскладывается в две независимые скролл-колонки (`0.46f` мета+теги+ингредиенты / `0.54f` шаги+КБЖУ+шпаргалка+медиа+заметки), на однопанельном широком экране — центрируется (`760.dp`); UI-состояния диалогов и свёрнутых групп — в `rememberSaveable`; `ChefEditorDialog` ограничивает высоту под `windowLayout.heightDp`.
- Сохранение: всегда через `repository.saveRecipe` → `saveFullRecipe` (перенумерация, хеш, FTS). Пустые имена ингредиентов получают «Ингредиент N»; пустые юниты — «г».

### 18.2 Парсер импорта (`RecipeImportParser.parse`)

- **JSON-режим** (строка начинается с `{`): устойчивая модель с алиасами (`title|name`, `prepTimeMinutes|prepTime`, `steps|instructions`, `groupName|group_name|group|section|category|…`). Amount может быть числом ИЛИ строкой — через `JsonElement`.
- **Текстовый режим** — конечный автомат по секциям: заголовки-маркеры («Ингредиенты/Состав/Продукты/Нужно…», «Шаги/Приготовление/Инструкция…», «Теги/Метки», «Заметки/Советы»); первая строка → title (если нет `# ` или «Название:»); группы внутри ингредиентов — строки, заканчивающиеся `:` / начинающиеся с `📌` / «Для …» / «соус» (< 35 симв. без тире, RecipeImportParser.kt:208-209).
- Строка ингредиента: `Название — количество единица (примечание)` (regex), фолбэк — первое число в строке, иначе «по вкусу» в note.
- **`parseSafeAmount`:** диапазоны «2-3» → среднее + исходная строка в note; смешанные дроби «1 1/2» → 1.5; простые дроби «3/4»; числа с юнитом «210 мл»; нечисловое → (0.0, строка в note).
- **`parseAmountAndUnit`** (для патчей и формы): относительные «на 50 меньше/больше» от `baseAmount`; абсолютные с юнитом.
- Импорт из буфера обмена: `importFromClipboardText` заполняет форму без записи в БД (превью-подход).

**Проверка:**
- [ ] Вставка типового рецепта из интернета (нумерованные списки, «Для теста:», «— 200 г») корректно разбивается на секции/группы/ингредиенты.
- [ ] «Мука — 1 1/2 стакана (просеянная)» → amount 1.5, юнит «стакана», note «просеянная».
- [ ] «Соль и перец по вкусу» без числа → note «по вкусу», amount 0 (не падает).
- [ ] JSON от ИИ с группами snake_case импортируется корректно.

---

## 19. Токены шагов и таймер-токены

**Файл:** `domain/parser/StepTokenParser.kt` (рендер — `StepTextWithBadges`, CookModeScreen.kt:1360+; тесты StepTokenParserTest).

- Форматы: `@[Ингредиент]`, `@[Ингредиент (Секция)]`, `@[Ингредиент|мета]`, `@{Ингредиент}`, `#[таймер-спецификация]`.
- `parseSegments` → последовательность Text / IngredientToken / TimerToken сегментов — на её основе рендерятся кликабельные бейджи ингредиентов и таймер-чипы в режиме готовки.
- `insertToken` — вставка в позицию курсора с сохранением каретки (edit-экран, RecipeEditViewModel.kt:471); `insertTimerToken` — **мёртвый код, call-site нет**.
- **Таймер-токены** `#[10 мин/5 мин|Замес]` — **многофазные**: фазы через `/`, каждая `время|подпись`; парсинг длительностей ru/en (`ч/час`, `м/мин`, `с/сек`, голое число → минуты). Каждая фаза — отдельная кнопка запуска таймера.
- `parseDurationSeconds` (:116-154) — комбинирует часы+минуты+секунды («1 ч 5 мин» → 3900).
- Рендер в готовке — `StepTextWithBadges` (CookModeScreen.kt:2022, использования :866/:1105/:1444/:1632/:3122).

**Проверка:**
- [ ] Вставка токена ингредиента в середину текста не портит каретку.
- [ ] Многофазный токен показывает отдельные кнопки для каждой фазы с подписями.
- [ ] Рендер в готовке кликабелен и чекается (stepCheckedTokens).

---

## 20. Конвертер единиц и плотностей

**Файлы:** `domain/converter/UnitConverter.kt`, `CulinaryConverterDialog.kt` (диалог-калькулятор), тесты `UnitConverterTest`.

- **Канонические юниты:** г, кг, мл, л, ст. л., ч. л., стакан, шт (+ англ. алиасы g/kg/ml/l/tbsp/tsp/cup/pc и русские склонения в `normalizeUnit`).
- **Таблица плотностей** для муки, сахара, соли, крахмалов, масел, воды, молока (г на ст.л./ч.л./стакан) — масс↔объём конверсии для конкретных ингредиентов.
- **Правила безопасности (`canConvert`):** масса↔масса и объём↔объём всегда; масс↔объём — только при известной плотности или кастомном `gramsPerUnit` (у ингредиента); `шт`↔что-либо — только при кастомном факторе. При невозможности — `scaleAndFormatAmount` возвращает исходный юнит, а не мусорное число.
- **Масштабирование порций:** multiplier = текущие/базовые порции; конверсия; форматирование.
- **Форматирование:** г/мл — целые; остальные — 1 знак после запятой (0.5 вместо 0.50).
- Кастомный `gramsPerUnit` ингредиента имеет высший приоритет над плотностями; ч.л. = /3 от ст.л.; стакан дефолт 250.

**Проверка:**
- [ ] «200 г муки → ст. л.» в конвертере: ≈13.3 (130 г/стакан, 15 г/ст.л.).
- [ ] Смена порций с 4 на 6 → «200 г» → «300 г»; дробные порции (0.5) не ломают расчёт.
- [ ] «2 шт яйца → г» без gramsPerUnit: остаётся «шт» (безопасный отказ).
- [ ] Английский UI: юниты переводятся (г→g, ст. л.→tbsp).

---

## 21. Экспорт / импорт и шэринг

**Файл:** `domain/exporter/RecipeExporter.kt`.

- **Одиночный рецепт JSON** (`ExportableRecipe`, RecipeExporter.kt:12-48): компактный JSON **без облачных ссылок, локальных id, избранного, корзины и фото** (isFavorite/isInCart/imageUrisJson в модель не входят!); шаги — упорядоченный список строк, теги, группы, `gramsPerUnit`. Импорт — строгая валидация, ошибки дают понятное сообщение (не креш). isFavorite есть только в серверном `BackupRecipeDto` (:353).
- **Полный бэкап JSON** (`FullDatabaseExport` v1, :73-88): recipes + collections (с `recipeIds`) + authors, pretty-print. Импорт: `replaceAllData` (транзакция) + коллекции через `saveCollectionWithRecipes` + авторы (RecipeRepository.kt:325, :341, :390). Roundtrip покрыт тестом (`testFullDatabaseBackupExportImportWithCollectionsAndAuthors`, `testExportAndImportDatabaseRoundtrip`). **Ограничение: избранное/корзина/фото не переживают JSON-экспорт** — для полного переноса с медиа используйте Drive ZIP (§8).
- **Шэринг:** файл в кэш (`cacheDir/recipes|backups`, :181-215) → FileProvider (`${packageName}.fileprovider`, пути в `file_paths.xml`) → системный шит; имя файла санируется (:185-188). Есть **человекочитаемый текст** для шэринга (`formatHumanReadableText` :96-174: эмодзи-разметка, группы, пересчёт под порции; вычищаются только `@[...]`-токены — таймерные `#[...]` остаются, :158).
- Импорт из файла: интент-фильтры манифеста принимают `application/json` и VIEW/SEND любого контента (манифест:26-40).

**Проверка:**
- [ ] Экспорт → очистка → импорт: контент 1:1 (статусы, группы, теги; **избранное/корзина/фото в JSON-модель не входят** — по ним 1:1 не обещать).
- [ ] Импорт битого JSON: понятная ошибка, база не меняется (транзакция).
- [ ] Шэринг JSON-файла в другое устройство открывается приложением.

---

## 22. Список покупок (корзина)

**Файлы:** `RecipeEntity.isInCart` (в БД), `ui/util/CartManager.kt`, `domain/exporter/ShoppingListExporter.kt`, `ShoppingListTab` (вызов RecipeListScreen.kt:1259, определение :1628), `IngredientCategoryMapper.kt`.

- **Корзина рецептов:** флаг `is_in_cart` в БД (RecipeEntity.kt:45-46; чип корзины на карточке/в готовке; `clearAllCartRecipes` RecipeDao.kt:100-104 сбрасывает все).
- **Консолидация ингредиентов:** все рецепты корзины → `ShoppingListExporter.consolidateIngredients`: масштабирование под персональные порции (`CartManager.recipeServings` — на рецепт), ключ = `имя_lower_юнит`, суммирование количеств одного продукта, сбор уникальных заметок.
- **Умные категории** (`IngredientCategoryMapper.kt:83-91`): **8 категорий по ключевым словам + фолбэк «🛍️ Прочее» = 9 итоговых секций** (🥬 овощи, 🥛 молочка, 🥩 мясо, 🐟 рыба, 🍞 хлеб, 🌾 бакалея, 🧂 специи, 🍫 сладости и напитки — чай/кофе/сок/вода там же); пользовательская группа ингредиента (не «Общие продукты») уважается (:73-78).
- **Чек-лист:** `CartManager.checkedKeys` (prefs), свои пункты (`CustomCartItem`), счётчики прогресса; текстовый экспорт списка (с `[v]/[ ]` маркерами и разделами) для шэринга.
- **Адаптивность `ShoppingListTab`:** на `isTwoPane` — двухпанельная раскладка (`0.42f` сводка/действия/порции/ввод + `0.58f` чек-лист по категориям), иначе центрирование `CookinCenteredScreenBox(maxWidth = 760.dp)`; нижний отступ учитывает `useNavRail`, ввод `customInput` в `rememberSaveable`.
- Всё персистится в prefs (`cooking_cart_prefs`), восстановление при старте (`CartManager.init`).

**Проверка:**
- [ ] Два рецепта с «мукой» в корзине → в списке одна строка с суммой.
- [ ] Изменение порций рецепта в корзине пересчитывает его ингредиенты.
- [ ] Отметка купленного сдвигает пункт в «куплено», счётчик обновляется; после очистки корзины — всё сбрасывается.
- [ ] Категории раскладываются логично; кастомные группы уважаются.

---

## 23. Навигация и глубокие ссылки

**Файлы:** `ui/navigation/CookingNavHost.kt`, `MainActivity.kt`.

**Роуты:**

| Роут | Аргументы | Назначение |
|---|---|---|
| `recipe_list` | — | главный экран (стартовый) |
| `recipe_edit?recipeId={}&draft={}` | recipeId (Long, -1), draft (Bool) | редактор/создание |
| `cook_mode/{recipeId}?stepIndex={}&initialTab={}&title={}` | recipeId, stepIndex (-1), initialTab (STEP_BY_STEP/OVERVIEW), title (nullable, из списка) | режим готовки |
| `backup` | — | настройки/бэкапы/профиль |
| `cloud_hub` | — | облачный хаб (каталог/мои загрузки) |
| `author_profile/{slug}` | slug | профиль автора (соц-слой) |
| `favorite_authors` | — | любимые авторы |
| `collection_detail/{collectionId}?accessCode={}` | collectionId, accessCode | публичная подборка |

**Анимации переходов (актуально на 29.11):**
- Межэкранные: направленные слайды (влево вперёд, вправо назад), NavHost-дефолт (CookingNavHost.kt:128-143); **исключение — `recipe_edit` переопределяет на вертикальные слайды** (:228-237).
- **Container-transform карточки рецепта (z-order):** карточка летит через `Modifier.sharedRecipeCard` (overlay SharedTransitionScope, `zIndexInOverlay = 1`, CookinMotion.kt:140). Хром главного экрана — topBar Surface, плавающая шапка, `AdaptiveBottomNav`/`CookinNavRail` (`useNavRail`), FAB — ОБЯЗАНЫ нести `.recipeChromeMotion()` + `.cookinSharedOverlay(zIndexInOverlay = 2f)` (карточка «прячется» под них; порядок: `cookinSharedOverlay` ПЕРВЫМ, затем `recipeChromeMotion`; RecipeListScreen.kt:559, 632, 1297). ~~Скрим между списком и карточкой~~ **скрим `cookinListScrim` УДАЛЁН из кода** (29.11; в CookingNavHost остался только осиротевший импорт — можно подчистить; не возвращать без явного запроса).
- **Скрытие хрома — сигнал ИЗ СОСТОЯНИЯ НАВИГАЦИИ:** в CookingNavHost `currentBackStackEntryAsState()` → лямбда `cookinFlightHidden` (:113-116), инстанс создаётся ОДИН РАЗ (`remember(currentEntryState) { { ... route != RECIPE_LIST } }`, захват State-объекта, не Boolean) и стабилен навсегда; вниз через `LocalCookinFlightHidden` (CookinMotion.kt:116). Нестабильная лямбда = сталые композиции рекомпозируют посреди полёта = призрачные дубль-слои на девайсе. RecipeListScreen параметра `flightHidden` НЕ имеет — читает CompositionLocal (:295); параметр `flightHidden` остался у `recipeChromeMotion` (alpha promoted-поддерева).
- **Плавающая шапка главного экрана:** вкладки+чипы сворачиваемые, поиск закреплён (ограничен `widthIn(max = 960.dp)`); `headerNestedScrollConnection` + `headerCollapseFraction` (0..1); отступ контента = `currentHeaderHeightPx * (1 - fraction)`, считается отложенно в фазе layout (`Modifier.layout` с `constraints.copy(minHeight = 0, ...)`, НЕ читать fraction в композиции — лаги при скролле). Сворачивание шапки заморожено на время полёта (`remember(flightHidden)`, ранний return в `onPreScroll`/`onPreFling`). Чипы/поиск — `AnimatedVisibility(cookinExpandIn/cookinCollapseOut)` по под-вкладке; вкладки «Рецепты/Подборки» — `AnimatedContent` (spec'и в `val` ДО AnimatedContent). Сетки рецептов и подборок используют `GridCells.Adaptive` (`recipeGridMinSize` / `listGridMinSize`) с сохранёнными `LazyGridState`/`LazyListState` и `rememberSaveable` UI-состояниями; `AiSearchTab` центрирован (`maxWidth = 760.dp`).
- **Гейт навигации (`MotionNavigation.kt`):** новый forward-навигация разрешена только «устаканившемуся» видимому экрану (`navigateWithMotion`); клик с уходящего экрана не может попнуть чужой back-stack entry (`popWithMotion(owner)`).
- Пути открытия рецепта БЕЗ карточки-источника (сэмпл, тикер, ИИ-поиск) обязаны сбрасывать `recipeTransitionSource(null)`.
- НЕ полагаться на composition `targetState`/`transition.animateFloat` EnterExitState для скрытия хрома: при `ExitTransition.None` дети не ретаргетятся.
- **Deep-link из уведомлений:** `OPEN_RECIPE_ID`+`OPEN_STEP_INDEX` → `cook_mode/{id}?stepIndex=N&initialTab=STEP_BY_STEP`; обрабатывается и на холодном, и на тёплом старте (`onNewIntent`); после навигации флаги сбрасываются (защита от повторной навигации при рекомпозиции).
- Открытие рецепта из `collection_detail`: числовой id → сразу cook_mode; строковый (rcp_...) → разрешение через `getRecipeByAnyId` в корутине.
- Глобальные диалоги поверх NavHost (`StartupStatusDialogs`, CookingNavHost.kt:471-575): форс-обновление `ForcedUpdateDialog`, мягкое обновление `SoftUpdateDialog` (:480-486), «сервер недоступен», техработы `MaintenanceDialog` (:488-508), «аккаунт не найден».

**Проверка:**
- [ ] Тап по завершённому таймеру открывает нужный рецепт на нужном шаге (и после убийства процесса).
- [ ] Back-стек: из готовки назад → список; из редактора после сохранения → список.
- [ ] Все 8 роутов достижимы и не крешат при отсутствии аргументов (дефолты заданы).

---

## 24. Темы, шрифты и иконки

**Файлы:** `ui/theme/Theme.kt`, `Palettes.kt`, `Type.kt`, `NdTokens.kt`, `ui/component/NDKit.kt`, `ui/theme/AdaptiveLayout.kt`, `ui/util/AppIconManager.kt`, `data/local/AppSettingsManager.kt`.

- **10 тем `AppTheme`:** SYSTEM (Material You dynamic), NOTHING (всегда тёмная), HERBAL, BAKERY, GARDEN, OCEAN, NIGHT_CHEF (тёмная), CHOCOLATE (тёмная), NEON (тёмная), CUSTOM (свой primary/secondary, 8 пресетов, сохранение в prefs). Тёмные темы помечены `alwaysDark`.
- **Стиль (`AppThemeStyle`):** NOTHING ↔ MATERIAL3. **Дефолт по устройству:** бренд/производитель Nothing → NOTHING-стиль, остальные → MATERIAL3 (`getDefaultThemeStyle`). Смена темы через `ThemeManager.setTheme` синхронно обновляет `currentStyle` и асинхронно пишет в DataStore (один источник для обоих механизмов). Выбор темы NOTHING автоматически ставит иконку NOTHING.
- **Типографика:** NOTHING → `TypographyNothing` (NDot-шрифты); тёплые темы (BAKERY/GARDEN) → `TypographyPlayful` (разряженные трекинги); ночные (NIGHT_CHEF/CHOCOLATE/NEON) → `TypographyNight` (плотные). Пользовательский шрифт (`AppFont`: SYSTEM/NOTHING_DOT/MONOSPACE/SERIF/CURSIVE) переопределяет семейство на всех стилях Typography; опция `useCustomRecipeFont` — отдельно для текста рецепта.
- **Статус-бар/навбар:** светлые/тёмные иконки по теме (SideEffect).
- **Иконки (4 варианта)** через `activity-alias` (MainActivityAliasDefault/Neon/NightChef/Nothing): `setComponentEnabledSetting` — активен ровно один алиас; MainActivity всегда enabled (страховка от «серой кнопки Run»-проблемы); дефолт по `isNothingDevice`. Изменение персистится. Тест `testAppIconVariantAliases` (ThemeTest.kt:42-46) сверяет **2 из 4** алиасов (DEFAULT, NOTHING) — NEON/NIGHT_CHEF не покрыты.
- **NDKit** (dot-matrix дизайн-система, ui/component/NDKit.kt): NDCard, NDSectionTitle (пунктир-лидер), NDPill, NDSquareIcon, NDTag, NDCheckbox, NDStatRow, NDStepCounter, **CookinBottomNav** (:555) с обёрткой `AdaptiveBottomNav` (:727) — у пунктов (`NDNavItem`) нет бейджа «красной точки» (красный — только акцент индикатора Nothing-темы), **CookinNavRail** (боковая навигация для landscape/планшетов: `76.dp` компакт / `88.dp` обычный, подписи в Nothing `8.5–9sp`, :761/:885), NDDottedLine, NDProgressBar; токены в `NdTokens.kt`.
- **Адаптивный каркас (`ui/theme/AdaptiveLayout.kt` + `adaptive:1.3.0`):** `CookinWindowLayout` вычисляется через `currentWindowAdaptiveInfoV2()` + `WindowInfoTracker.windowLayoutInfo(activity)` (`collectAsStateWithLifecycle`) и передаётся вниз через `LocalCookinWindowLayout` в `CookingTheme`: брейкпоинты ширины (`COMPACT < 600dp`, `MEDIUM 600..839dp`, `EXPANDED >= 840dp`), `isCompactHeight` (`< 480dp`), `useNavRail`, `isMediumOrWider`, `isTwoPane` (`EXPANDED` или `MEDIUM >= 700dp`), `isTabletop`, `isBookMode`, `isSeparatingFold`, `horizontalHingeBounds` / `verticalHingeBounds`, адаптивный расчёт минимума колонок (`recipeGridMinSize` с учётом `fontScale`, `listGridMinSize`), `CookinCenteredContent`/`CookinCenteredScreenBox` (`widthIn(max = maxWidth).fillMaxWidth()`) и `@CookinFormFactorPreviews`. Переключение разделов при вертикальной боковой панели навигации (`CookinNavRail` на главном экране и левый рельс в Настройках) использует `CookinTabTransition(..., vertical = true)` с анимацией вверх-вниз. Диалоги и bottom sheets (`CloudRecipePreviewDialog` 600dp, `OnboardingDialog` 520dp, `CookAssistantSheet` в CookAssistant.kt, `CulinaryConverterSheet` в CulinaryConverterDialog.kt, `AddToCollectionDialog` 520dp) ограничивают ширину (520–600dp) и высоту под `windowLayout.heightDp` / `isCompactHeight`; `AndroidManifest.xml` не блокирует поворот/ресайз (нет `configChanges`/`screenOrientation`).
- **Expressive-отклик M3E (28.11, `ExpressiveInteractions.kt`):** `CookinSpring` (токены пружин), `rememberPressProgress`, `rememberExpressivePress` (сжатие + stretch/squash), `Modifier.cookinTogglePop`, `Modifier.cookinDialogEntrance`; собственные обёртки `Button / FilledTonalButton / OutlinedButton / TextButton / IconButton / Switch / Checkbox / RadioButton` затеняют material3 при импорте из `ui.theme` — проверять, какая кнопка в файле. Правила сжатия (не плодить scale-слои): карточки — ТОЛЬКО `expressivePress(0.95f)` с гейтом tapTimeout; NDPill/NDSquareIcon — мгновенный 0.92; чипы (`mechanicalClickable`) — 0.93; `NDCard` своего scale НЕ имеет. Nothing-тема: ripple и expressivePress-хаптика выключены гейтом `isNothingTheme` — отклик рамкой/фоном (tween 120), вибрация на отпускании из `clickable`. Спиннеры — M3E `LoadingIndicator`; 4 оставшихся `CircularProgressIndicator` — фолбэк Nothing, не «чинить». Цифровые счётчики — `RollingNumberText` (CookinMotion.kt). Все press-эффекты уважают `ANIMATOR_DURATION_SCALE`.

**Проверка:**
- [ ] Смена темы мгновенная (без рестарта), сохраняется после перезапуска.
- [ ] На Nothing-устройстве дефолт — NOTHING-стиль и Nothing-иконка; на прочих — Material.
- [ ] Смена иконки лаунчера применяется (после обновления лаунчера) и переживает перезапуск.
- [ ] Пользовательский шрифт применяется ко всем уровням типографики, включая NOTHING-тему.

---

## 25. Локализация

**Файлы:** `ui/util/AppLocaleManager.kt`, `values/`, `values-en/`, `values-ru/`, тест `CyrillicScanTest`.

- Языки: **ru / en**. Хранится в `cooking_prefs/app_language`; применяется на трёх уровнях: `attachBaseContext` (Activity-контекст до создания UI), `applyLocale` (ресурсы), `Locale.setDefault` (для форматирования). Смена языка → `Activity.recreate()`.
- **Двойной механизм строк:** системные ресурсы (strings.xml) + функция `tr(ru, en)` в коде (большинство строк UI), `trPlural` (русская плюрализация 1/2-4/5-20-11-14), `trFormat` (String.format с US-локалью для английского).
- `isEnglish` — гейт для всех веток (в т.ч. ErrorLocalizationManager, FormatUtils, экспортеры).
- **Тест-гард:** `CyrillicScanTest.scanForUntranslatedCyrillicStringsInUi` сканирует исходники `ui/` на голые кириллические литералы вне `tr(...)` — регрессия локализации невозможна без падающего теста.

**Перевод рецептов (ML Kit, on-device):** `domain/translation/` — `RecipeTranslator` (MLKit-перевод с **маскированием `@[]`/`#[]`-токенов** и обратной подстановкой, translateStep :49-132), `TranslationManager` (загрузка/удаление on-device моделей), `MlKitLanguageManager` (`checkUploadLanguageReady` + `downloadModel`). Поток: `CookModeViewModel.translateRecipe` (:312-329) → `repository.translateAndSaveLocalRecipe` — перевод сохраняется как локальная копия. Язык чтения/перевода выбирается в онбординге/Настройках (`AppSettingsManager.setReadingLanguage`); кэш переведённых тегов — `TagTranslationCache` (data/local, `filesDir/tag_translations.json`, en→{lang:tag}). Скачивание облачных рецептов требует загруженного офлайн-пакета (гейт `MLKIT_PACK_REQUIRED`, §3.3).

**Проверка:**
- [ ] Переключение ru↔en меняет весь UI немедленно (recreate) и переживает перезапуск.
- [ ] Плюрализация: 1 рецепт / 2 рецепта / 5 рецептов / 21 рецепт; 1 vitamin / 2 vitamins.
- [ ] Тест кириллицы зелёный после любых правок UI.

---

## 26. Онбординг

**Файлы:** `ui/component/OnboardingDialog.kt`, `ui/util/OnboardingManager.kt`, `RecipeListViewModel.checkOnboardingOnLaunch`, `RecipeListScreen.kt`, `SettingsTab.kt`, `BackupScreen.kt`, `SettingsSections.kt`.

- **Двухчастный сценарий + финал (9 шагов, `CookinTabTransition` на токенах `MaterialTheme.motionScheme`):**
  1. **Часть 1 — Первоначальная настройка (Initial Setup, изменения применяются на лету и пишутся в DataStore/prefs, любой шаг можно пропустить):**
     - **Язык и перевод рецептов:** переключение интерфейса `ru`/`en` через `AppLocaleManager.setLanguage` (`rememberSaveable` сохраняет текущий шаг при `recreate()`), выбор языка чтения/перевода (`"system"` или полный список ML Kit через `AppSettingsManager.setReadingLanguage`) + опциональная фоновая загрузка языкового пакета `MlKitLanguageManager.downloadModel`.
     - **Оформление (тема, стиль и шрифт):** авто-предвыбор `Nothing OS` / `Material 3` по `DeviceUtils.isNothingDevice()`, быстрый выбор цветового пресета (`AppTheme` + primary-цвета для `CUSTOM`), основного шрифта (`AppFont` + `useCustomRecipeFont`) и **мгновенное живое превью** мини-карточки рецепта прямо на экране.
     - **Вход в аккаунт (Offline-First):** описание пользы (облачные бэкапы, дельта-синк Google Диска в `appDataFolder`, публикации и оценки в Хабе); кнопка входа раскрывает выбор **«Войти»** и **«Создать аккаунт»** (оба ведут на Google Sign-In через Credential Manager / `BackupViewModel.signInWithGoogle` с fallback-диалогом лимита устройств); снизу выделен отдельный слот `AuthProvidersSlot` под будущие провайдеры (сейчас активен только Google); обязательная кнопка **«Пропустить / Продолжить без аккаунта»**. Если пользователь уже авторизован (повторный запуск из настроек) — вместо входа отображается статус текущего аккаунта (`googleEmail`, тариф, квота).
  2. **Часть 2 — Тур по актуальным возможностям v1.8.5+ (5 интерактивных слайдов):**
     - **Книга рецептов, поиск и организация:** Room + FTS5-поиск, 5 статусов (интерактивные чипы), подборки, быстрый черновик, импорт и печать A4/Eco.
     - **Режим готовки и Hands-Free:** пошаговый режим и обзор, inline-чипы с интерактивным пересчётом порций и конвертером плотностей, мульти-таймеры с догоном, голос («Кукин, дальше / озвучь / таймер / стоп»), планшеты и раскладушки (Tabletop).
     - **ИИ-инструменты и су-шеф:** ИИ-оцифровка, двухфазный ИИ-поиск (локально + облако, подбор меню), кухонный ассистент, «Разбор полётов» (автоправка рецепта) и прямой ключ Gemini API.
     - **Облачный хаб, подборки и авторы:** каталог сообщества, публикация и 10-значный код доступа к подборкам, локальные подписки на авторов без спама, интерактивный матричный рейтинг из 5 точек.
     - **Корзина покупок и бэкапы:** умная корзина с автосуммированием по категориям, дельта-синк и выборочное восстановление ZIP через Google Диск, серверный бэкап и локальный JSON.
  3. **Часть 3 — Финал и навигация:** итоговая сводка выбранной конфигурации, карточка демо-рецепта и раздельные кнопки **«Начать работу»** (`dismissOnboarding`) и **«Открыть демо-рецепт»** (`getOrCreateSampleRecipeId` без дублей → `CookMode` в `OVERVIEW`). В шапке всегда доступна кнопка **«Пропустить»** (`is_onboarding_completed = true`).
- **Реактивный запуск и повторное открытие:** `OnboardingManager.onboardingCompletedFlow` (`StateFlow<Boolean?>`) + `onRestartOnboarding` в `SettingsTab`/`BackupScreen`/`SettingsSections` гарантируют мгновенное открытие онбординга из «Справка и отзыв» без необходимости перезапускать приложение.
- **Адаптивность:** на `COMPACT` (портрет) — полноэкранный пошаговый экран с системными инсетами, прогрессом и кнопками внизу; на `MEDIUM`/`EXPANDED` и `isCompactHeight` — центрированное окно `CookinCenteredScreenBox(maxWidth = 720.dp)` без растягивания на весь экран.

**Проверка:**
- [ ] Первый запуск → онбординг; «Пропустить» / «Начать работу» помечают `is_onboarding_completed = true`.
- [ ] Переключение языка, темы, шрифта и ML Kit-пакета на Части 1 применяется мгновенно и переживает перезапуск.
- [ ] Если аккаунт уже подключён — на шаге 3 показан статус аккаунта; без входа — работают «Войти», «Создать аккаунт», слот провайдеров и «Продолжить без аккаунта».
- [ ] «Открыть демо-рецепт» открывает готовку обзором без дубликатов; «Пройти обучение заново» в Настройках открывает онбординг сразу.
- [ ] На планшете/раскладушке онбординг центрирован в карточке до `720.dp`.

---

## 27. Настройки (BackupScreen + SettingsSections)

**Файлы:** `ui/screen/BackupScreen.kt`, `ui/screen/SettingsSections.kt` (+ `SettingsTab.kt` — тонкая обёртка, вызывающая BackupScreen без back-кнопки из нижней навигации).

Экран разбит на **10 сгруппированных категорий** (`SettingsSection`, 4 группы: Аккаунт и тариф / Оформление и язык / Готовка, данные и ИИ / Система и помощь):
- **Аккаунт и вход:** профиль (`accountId`), вход/выход через Google (с fallback-диалогом лимита устройств), предупреждение о карантине.
- **Подписка и квоты:** текущий тариф, прогресс-бары квот (витамины ИИ, фото, облако), расценки действий, активация лицензионного ключа, перенос подписки (`createTransferCode` / `claimTransferCode`).
- **Тема, цвета и иконка:** стиль (`Nothing OS` / `Material 3`), 8 цветовых пресетов + выбор primary/secondary палитры для `CUSTOM`, стиль/акцент логотипа (`LogoManager`), иконка лаунчера (`AppIconManager`).
- **Шрифты и вид:** основной шрифт (`AppFont`), шрифт в рецептах, режим списка (Сетка/Карточки), стартовый раздел (`Рецепты`/`Подборки`).
- **Язык и перевод:** язык интерфейса (`ru`/`en`), язык чтения рецептов и скачивание/удаление офлайн-пакетов ML Kit.
- **Готовка и подсказки:** тумблеры голосового Hands-Free помощника, су-шефа в готовке (`cookAssistantEnabled`) и подсказок плотности (`densityHintsEnabled`).
- **Облако и JSON:** скачивание облачного рецепта по коду доступа или ID, серверный облачный бэкап v1 (**⚠️ legacy: эндпоинт снят с сервера 21.11, §7** — карточка в UI активна (SettingsSections.kt:1560-1605), при 404 `refreshCloudBackupStatus` молча глотает ошибку (BackupViewModel.kt:482-493) и статус навсегда «Облачный бэкап ещё не создан…», выгрузка/восстановление дают generic-ошибку), экспорт/импорт JSON-бэкапа и одиночного рецепта, рецепт-образец.
- **Google Диск и синк:** ZIP-бэкапы в `appDataFolder` с пресетами и выборочным восстановлением, SAF ZIP экспорт/импорт, лимиты архивов (`maxBackupCount`/`maxBackupStorageMb`/`defaultMediaPreset`), дельта-синк (`SyncMode`, ручной запуск).
- **ИИ и сеть (лаб.):** отключение ИИ (`aiDisabled`), прямой Gemini API (ключ, выбор/загрузка моделей `fetchModels`, уровень Thinking, тест связи), DNS-over-HTTPS (`DnsMode`, custom DoH URL, тест DNS `DnsTester`).
- **Справка и отзыв:** обратная связь (`POST /feedback`), перезапуск онбординга, версия приложения.

**Адаптивная раскладка:**
- **Обычный экран (`!isMediumOrWider`):** компактный список сгруппированных пунктов (`LazyColumn`), при нажатии на пункт он плавно разворачивается на месте (`AnimatedVisibility(cookinExpandIn/cookinCollapseOut)`, один активный аккордеон — не раздувает ленту прокрутки); каждый пункт показывает 1-строчное живое резюме текущего значения.
- **Большой экран (`isMediumOrWider`):** левый вертикальный рельс со списком всех 10 категорий (`236–284.dp`) + `AdaptiveDivider` + правая панель (`CookinCenteredScreenBox(maxWidth = 760.dp)`) с **вертикальным** слайдом `CookinTabTransition(..., vertical = true)`. Состояния полей, выбранной категории и развёрнутого пункта синхронизированы и переживают поворот через `rememberSaveable`.

Состояние операций — один `BackupUiState` (независимые статусы загрузки и сообщения по каждой секции).

**Проверка:**
- [ ] Каждая операция показывает свой статус и не сбрасывает состояние соседних секций.
- [ ] Настройки применяются мгновенно и переживают перезапуск (DataStore).
- [ ] На компактном экране пункты разворачиваются/сворачиваются по тапу; на широком экране переключение по левому списку анимируется вверх-вниз.

---

## 28. Соц-слой V4: авторы, публичные подборки, рейтинги

**Файлы:** `ApiModels.kt:783-891` (соц-DTO: AuthorsResponse…RateRecipeResponse), `RecipeRepository.kt:544-630` (соц-методы), `AuthorProfileScreen.kt`, `CollectionDetailScreen.kt`, `FavoriteAuthorsScreen.kt`, `CloudSectionDialog.kt` (тонкая обёртка с MutableTransitionState), `CloudHubScreen.kt` (**4 таба: Каталог / Подборки / Авторы / Моё**, :259-264; «Любимые авторы» — сегмент «Избранные» внутри таба «Авторы», :901-927 + отдельный роут `favorite_authors`).

- **Профиль автора** (`GET u/{slug}`): recipes + collections; карточки рецептов с рейтингом (avg/count); подписка на автора — локальная (favorite_authors).
- **Публичная подборка** (`GET u/{slug}/c/{collectionSlug}?code=`): с кодом доступа или без; `GET collections/{id}` и `GET collections/access/{code}` — по id/коду; создание/редактирование `POST collections` (recipes — список id), удаление `DELETE collections/{id}`.
- **Рейтинг облачного рецепта** (`POST recipes/{id}/rate`, score coerce 1–5) — из диалога DotRatingBar; ответ с новым avg/count.
- Экраны принимают `repository` напрямую (без ViewModel) — запросы в coroutine scope экрана; состояния загрузки/ошибок/пустых данных обработаны.
- **Плашка автора/статуса в `CloudHubScreen`** (`indicator_601`, :213-225): приоритет `@authorSlug` → `googleEmail` → «Аккаунт Google» (если авторизован через Google, но `author_slug` ещё не выдан) → «Гость» только при отсутствии Google-сессии. Загрузка «Моё» реагирует на `LaunchedEffect(isSignedIn)` после чтения DataStore (:145).
- **Центр уведомлений:** общий колокольчик `NotificationBellButton` (NotificationHistorySheet.kt) в шапках главного экрана (RecipeListScreen.kt) и `CloudHubScreen` со счётчиком непрочитанных `getUnreadCount()` (`1..9+`) открывает `NotificationHistorySheet` — отображает живую карточку активных техработ, фильтры («Все / Техработы / Объявления»), кнопку ручного обновления `AppStartupManager.refreshAppConfig`, поштучное удаление (`deleteById`) и «Очистить всё» (`deleteAll()`), помечая просмотренные прочитанными. Живой кликабельный баннер `ServerStatusBanner` (SystemStatusComponents.kt) также выводится на главном экране и в `CloudHubScreen`. Записи пишутся из `AppStartupManager` (техработы по конфигу и живым 503 + анонсы, §2.10, §5).
- **Адаптивность облака и соц-экранов:** `CloudHubScreen` (`1120.dp`), `AuthorProfileScreen` (`1080.dp`), `CollectionDetailScreen` (`1040.dp`) и `FavoriteAuthorsScreen` (`1040.dp`) используют `CookinCenteredScreenBox` и на `isMediumOrWider` переключают списки в `LazyVerticalGrid(GridCells.Adaptive(...))` (в `CloudHubScreen` заголовки/разделители/пагинация занимают `GridItemSpan(maxLineSpan)`, а `cookinAnimateItem` пробрасывается в общие карточки через `itemModifier`). Поисковые запросы, диалоги и скролл-позиции (`rememberLazyGridState`/`rememberLazyListState`) сохраняются через `rememberSaveable`.

**Проверка:**
- [ ] Профиль автора открывается из результатов ИИ-поиска/каталога; автор добавляется в любимые.
- [ ] Публичная подборка с кодом: без кода — ошибка ACCESS_RESTRICTED, с кодом — открывается.
- [ ] Создание облачной подборки из локальных рецептов; полученный accessCode шарится.
- [ ] Оценка рецепта 1–5 обновляет средний рейтинг в UI.

---

## 29. Покрытие юнит-тестами

| Тест-файл | Что защищает |
|---|---|
| `CloudBackupAndAiSearchV2Test` | roundtrip облачного DTO; лимиты/clamping DTO; фильтр плана двухфазного поиска; ai_costs и cost в ответах; сериализация ProposedPatch; fallback `summary` при пустом content; константы кодов ошибок; прогноз стоимости поиска; кап сообщений 600; FIFO-окно истории ассистента (12); `parseAmountAndUnit` с юнитами; парсинг TOOL-call и алиасы; полный JSON roundtrip бэкапа с подборками и авторами |
| `BackendRepositoryTest` | парсинг всех ключевых DTO (config, user/status c квотами и подпиской, списки, поиск c relaxed/pagination, access-code, ошибки, upload c accessCode, теги-строки); маппинг RecipeJsonDto; TOOL-call парсинг; умное определение cloudId vs accessCode |
| `ErrorLocalizationManagerTest` | Таблица A (ru/en), различение SESSION_EXPIRED по эндпоинту, Таблица B, SEARCH_SESSION-коды, ИИ-каскад, валидация/переносы, Google-коды |
| `RecipeImportParserTest` | дроби/диапазоны/смешанные; «по вкусу»; текст с группами и синонимами заголовков; JSON-импорт; шведские булочки (реальный кейс); числовые amount и алиасы групп; непустой промпт |
| `RecipeExporterTest` | roundtrip полной базы; человекочитаемый текст |
| `ShoppingListExporterTest` | консолидация, масштабирование порций + чек-стейт, свои пункты |
| `UnitConverterTest` | плотности (мука/сахар/крахмал), масштабирование и округления, canConvert-безопасность, перевод юнитов |
| `StepTokenParserTest` | вставка токенов, сегменты, парсинг SampleData |
| `GeminiApiServiceTest` | дефолтные настройки, парсинг ответа Gemini (thinking-части), TOOL suggest_timer |
| `ThemeTest` | палитра NOTHING (чёрный/красный/поверхности), свойства темы, алиасы иконок, isNothingDevice-дефолт |
| `AppLocaleManagerTest` | tr ru/en, плюрализация ru/en, trFormat |
| `FormatUtilsTest` | плюрализация «витаминов ИИ» (полная/компактная/en) |
| `CyrillicScanTest` | гард untranslated-кириллицы в ui/ |
| `GoogleAuthModelsTest` | сериализация AuthGoogleRequest (`id_token`+`evict_oldest`, без device-полей), флаг googleAuth в config, контракт AuthResponse, парсинг вложенной карты техработ и 503-тел без поля `error`, дефолт Web Client ID |
| `CloudHubAndCollectionsTest` | десериализация облачных DTO соц-модуля: CloudRecipeResponse (author_slug/my_rating/rating_avg/access_code), AuthorsResponse и PublicCollectionsResponse (пагинация), RateRecipeResponse (null my_rating); `RecipeEntity.generateRecipeId` — `rcp_`-префикс из cloudId (идемпотентно, случайный при null); гибкий `is_public` в RecipeMeta (bool и int 0/1); частичная сериализация CollectionSaveRequest (explicitNulls=false — без title/recipes) |
| `ExampleUnitTest` | шаблон Android Studio, не несёт покрытия (кандидат на удаление) |

**Регламент:** перед каждым коммитом — `:app:compileDebugKotlin` + `:app:testDebugUnitTest` (оба зелёные на момент разбора).

---

## 30. Замечания и точки внимания

Нижеследующее — не ошибки, а наблюдения аудита; каждое осознанное или требует решения.

1. ~~Захардкоженный DEFAULT_API_KEY~~ — **УСТРАНЕНО:** `DEFAULT_API_KEY = ""` (GeminiSettingsManager.kt:19), ключ вводится пользователем в Настройках.
2. ~~Разный формат cloudId при загрузке~~ — **УСТРАНЕНО:** оба ViewModel-пути отправляют `cloudId ?? recipeId` (`rcp_*`), генерация `cloud-<id>-<millis>` удалена.
3. ~~FTS-строки не удаляются~~ — **УСТРАНЕНО:** `RecipeRepository.deleteRecipe` → `deleteRecipeWithFts` (RecipeDao.kt:79-86) чистит FTS вместе с рецептом.
4. **Мёртвый/малоиспользуемый код:** `SpotlightWalkthrough` (тутор-подсветка не подключена; в RecipeListScreen.kt:225 висит мёртвый import), `MediaViewerUtils`, `DnsMode`-UI жив только через экран диагностики. `cookAssistantEnabled`/`densityHintsEnabled` теперь имеют UI в Настройках (SettingsSections.kt:200-253) — не «мёртвые». При чистке не забыть про `rules.keep`.
5. **`RecipeListScreen` ~4400 строк** (4432), `SettingsSections` 2435, `CookModeScreen` 3673 (`BackupScreen` 1039 после выноса секций): логика и вёрстка смешаны; при следующем рефакторинге имеет смысл выносить бизнес-логику из composables.
6. **`fallbackToDestructiveMigration` остаётся включён** (AppDatabase.kt:198) — страховка дампом есть (2.1), но после стабилизации схемы v11 его можно убрать, чтобы миграция падала явно на тестах, а не стирала данные.
7. ~~`onNavigateToRecipe` no-op~~ — **РЕАЛИЗОВАНО:** открытие рецепта автора работает (CookingNavHost.kt:404-408 → `cook_mode/<id>?initialTab=OVERVIEW`).
8. **Кэш сессии `getUserStatus` 5 секунд** (BackendRepository.kt:100) — при быстрых ИИ-операциях подряд счётчик в UI может отставать максимум на 5 с; точечные `updateAiRequestsRemaining` компенсируют это для витаминов.
9. **Rate-запрос coerce 1–5** (BackendRepository.kt:431) — клика в 0 звёзд не отправляется (диалог DotRatingBar физически не даёт 0).
10. **GOOGLE_WEB_CLIENT_ID захардкожен в build.gradle.kts:19/26/31** — публичный OAuth Client ID (не секрет), но при ротации придётся править три места; при желании вынести в BuildConfig-поле из local.properties.

---

## 31. Сводный smoke-чек-лист приёмки

Минимальный набор сценариев на эмуляторе/устройстве после любых изменений (порядок имитирует реальный первый запуск):

**Холодный старт и данные**
1. Чистая установка → онбординг → демо-рецепт на месте, сессия создана, тема по бренду.
2. Поиск по названию/ингредиенту/тегу (FTS), фильтры (статус/время/избранное/КБЖУ/теги/подборка), все 5 сортировок, GRID/LIST переключение с persist.

**Контент**
3. Создание рецепта вручную (группы, шаги с токенами `@[ ]` и `#[10 мин]`, теги, фото, КБЖУ) → сохранение → открытие в готовке.
4. Быстрый черновик → «Быстрая заметка NNNN».
5. Импорт текста из буфера → превью → сохранение.

**Готовка**
6. Старт таймеров двух шагов, сворачивание, завершение с уведомлением; +1 мин; сброс; тап по уведомлению открывает нужный шаг.
7. Убийство процесса с таймером → догон времени + уведомление о завершении.
8. Голос: «Кукин, дальше / озвучь / таймер / стоп».
9. Finish Card: статус VERIFIED, рейтинг, заметка после готовки → видно в списке (фильтр по статусу).
10. Печать (Eco) — превью A4 без токенов.

**ИИ**
11. Оцифровка текста → форма заполнилась → сохранение.
12. ИИ-поиск: одиночный (мало рецептов), двухфазный (>60), интент «меню», теги Локальный/Облако, скачивание облачного результата, «сохранить в подборку».
13. Ассистент в готовке: вопрос про порции (инструмент), «перейди к шагу N», «таймер 5 минут варить», «разбор полётов» + «сделай это» → патч применён, облачная копия обновлена.

**Данные и облако**
14. Облако: загрузка рецепта → виден в «Мои загрузки» у другого аккаунта → скачивание по ID и по коду → личные поля у копии чистые.
15. **[LEGACY]** Серверный облачный бэкап v1: эндпоинт снят с сервера 21.11 → кнопки в Настройках дают generic-ошибку 404 (§7); рабочий сценарий замены — JSON: экспорт полной базы (§21) → импорт на чистом устройстве → 1:1 (включая подборки и авторы).
16. Google Drive: ZIP-бэкап BALANCE → превью с diff (NEW/CHANGED/UP_TO_DATE) → выборочное восстановление одного рецепта; сценарии квот; ротация.
17. Дельта-синк: правка на A → синк A → синк B → правка приехала; SETTINGS_ONLY/RECIPES_ONLY изоляция.
18. Локальный JSON: экспорт → импорт (включая подборки и авторов) → битый JSON не рушит базу.

**Аккаунт**
19. Вход Google (лимит 2 устройств: третье устройство входит автоматически — автовытеснение), logout → карточка сессии снова показывает кнопку «Войти через Google», локальные данные на месте.
20. Активация ключа → квоты тарифа обновились; перенос подписки кодом.

**Оформление и локаль**
21. Смена темы/шрифта/языка → мгновенное применение + переживание перезапуска; иконка лаунчера меняется.
22. `:app:compileDebugKotlin` + `:app:testDebugUnitTest` — зелёные (кириллический гард включён).

---

*Карта проекта (бывший MECHANICS_AUDIT). Актуально на 29.11.2026; при изменении механик обновляйте соответствующие разделы в той же задаче (правило «код ⇒ доки»).*
