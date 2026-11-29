# Cooking — правила для ИИ-агента

Кулинарное приложение: Kotlin, Jetpack Compose, Room (KSP), Navigation, Coil, Media3, OkHttp, Retrofit.
Пакет: `com.aetnox.cooking` (`data` / `domain` / `ui`). Пользователь: Aetnox (ru). Бэкенд — Cloudflare Worker в отдельном репо `D:\cloudflare_project\cooking`.

> ⚠️ **КРИТИЧЕСКОЕ ПРАВИЛО ДЛЯ ИИ**: ОЧЕНЬ ВНИМАТЕЛЬНО ВЧИТЫВАТЬСЯ В ЗАПРОС ПОЛЬЗОВАТЕЛЯ И ВЫПОЛНЯТЬ ВСЕ ПУНКТЫ И ТОНКОСТИ БЕЗ ИСКЛЮЧЕНИЯ! Тщательно сверять изменения по чек-листу требований, не пропуская нюансы и краевые случаи.

## 📍 Карта проекта — читай её первой

- **[`PROJECT_MAP.md`](PROJECT_MAP.md) — карта проекта, ЕДИНСТВЕННЫЙ источник правды о приложении.** Любую задачу начинай с неё: там все механики (данные, сеть, ИИ, облако, готовка, UI-переходы), карта файлов с ролями, грабли и smoke-чек-листы. Нужное ищи в разделе карты — НЕ перечитывай кодовую базу целиком, в код ныряй точечно по ссылкам `файл:строка`.
- **Правило «код ⇒ доки»**: при ЛЮБОМ изменении по возможности дополняй карту проекта PROJECT_MAP.md — обнови раздел изменённой механики, а при новых/удалённых файлах и роутах ещё и §0 «Карта файлов проекта». Делай это в той же задаче, не откладывай: карта должна оставаться актуальной, иначе агент пойдёт перечитывать код.
- **API бэкенда**: [`CLIENT_API_REFERENCE.md`](CLIENT_API_REFERENCE.md). **Канон — в репо воркера `D:\cloudflare_project\cooking`; при расхождении верна та, что новее, клиентская копия синхронизируется оттуда.**
- [`README.md`](README.md) — публичное GitHub-описание (EN), не для агента.

## Лечение серой кнопки Run в IDE

- **File → Sync Project with Gradle Files** (решает 90% случаев после консольных сборок или редактирования gradle файлов).
- **File → Invalidate Caches → Invalidate and Restart** (если синхронизация не помогла).
- **Ошибка `Activity class {...MainActivityAliasDefault} does not exist` при смене иконки**: **Edit Configurations...** → **Launch** = `Specified Activity` (`com.aetnox.cooking.MainActivity`).

## Консольная сборка (Git Bash)

```bash
export JAVA_HOME="C:\Program Files\Android\Android Studio\jbr"
./gradlew.bat :app:compileDebugKotlin --console=plain   # быстрая проверка кода
./gradlew.bat :app:testDebugUnitTest --console=plain   # юнит-тесты
./gradlew.bat :app:assembleDebug --console=plain       # debug APK
./gradlew.bat :app:assembleRelease --console=plain     # release APK (R8, unsigned)
```

Любое изменение кода проверяй `:app:compileDebugKotlin`, затрагивающее логику — ещё и `:app:testDebugUnitTest` (16 юнит-файлов, включая кириллический гард `CyrillicScanTest`) и/или инструментальные регрессии (`androidTest`: MotionInterruption, RecipeContainerMotion, RecipeNavigationInterruption, CookingControlsRegression, CookModeAdaptiveLayout; `ExampleInstrumentedTest` — шаблон).

## Правила кодинга (грабли, набитые шишками)

- **Окончания строк**: CRLF. Сверять текст при замене посимвольно.
- **Кириллица в `ui/`** — только через `AppLocaleManager.tr("RU", "EN")` (CyrillicScanTest считает покрытой, если литерал в строке с `tr` или в 6 строках выше; локальная лямбда `val t = ...tr` НЕ считается).
- **Кастомный `Modifier.layout`** с урезкой `maxHeight` — ВСЕГДА `constraints.copy(minHeight = 0, ...)` (иначе IllegalArgumentException).
- **`awaitEachGesture`/`AwaitPointerEventScope`** (`@RestrictsSuspension`): произвольные suspend-вызовы ЗАПРЕЩЕНЫ (`withTimeoutOrNull` не компилируется) — таймауты поллингом `awaitPointerEvent(PointerEventPass.Final)` против дедлайна по `uptimeMillis` (канон — `expressivePress` в CookinMotion.kt). У compose `ViewConfiguration` НЕТ `tapTimeoutMillis` — только `android.view.ViewConfiguration.getTapTimeout()`.
- **`Icons.Filled.Check/Close`** — extension-свойства: только `import androidx.compose.material.icons.filled.*`, fully-qualified доступ не резолвится.
- **CookingNavHost**: импорта material3 НЕТ — только полностью квалифицированные ссылки (`androidx.compose.material3.MaterialTheme...`).
- **Кнопки из `ui.theme`** (ExpressiveInteractions) затеняют material3 — проверяй, какая именно кнопка импортирована в файле.
- **Безопасность и БД**: снапшот БД перед деструктивной миграцией, транзакционный импорт бэкапов, `allowBackup="false"`, R8 keep-правила в `app/src/main/keepRules/rules.keep` (при удалении кода проверять keep-правила). Секреты в git не хардкодить; публичный OAuth `GOOGLE_WEB_CLIENT_ID` допустимо держать в build.gradle.kts.
- **Темы**: 10 в `ui/theme/` (включая `AppTheme.NOTHING`), стиль `NOTHING ↔ MATERIAL3`.

## Критические контракты (детали — в PROJECT_MAP.md, §-ссылки там же)

- **Авторизация — ТОЛЬКО Google**: device-вход ВЫРЕЗАН из клиента полностью (ни `initAuth`, ни `TokenAuthenticator`, ни device-хэшей в коде НЕТ и быть не должно — не «восстанавливать»). Цепочка: `GoogleAuthHelper` → `BackupViewModel.signInWithGoogle` → `BackendRepository.authWithGoogle` (`POST /auth/google`). 401 отдаётся пользователю (кнопка входа в Настройках), тихой перевыдачи нет. Кнопка гейтится `googleAuthEnabled` из `/app/config` (если конфиг не долетел — `refreshAppConfig()` при открытии Настроек/Облака). Лимит 2 устройства — сервер с 27.11 автовытесняет старейшую сессию сам; клиентский диалог evictOldest остаётся как fallback для старых серверов (§4.4 карты).
- **Тех.работы**: `/app/config` несёт карту `maintenance {global, message, modules}`; глобальные — 503 с телом только `{error_code, message}` (без `error` — `ApiErrorResponse` читает оба). Показ: `MaintenanceDialog` + центр уведомлений. Локальный перехват: `maintenanceGuard(module)` в BackendRepository + `canUseNetworkAi` для ИИ — при техработах запрос не уходит на сервер (§5, §3.3 карты).
- **UI: z-order container-transform и плавающая шапка** (§23 карты; приём подтверждён юзером 28.11 — НЕ ВОРОТИТЬ): хром главного экрана несёт `.cookinSharedOverlay(zIndexInOverlay = 2f)` + `.recipeChromeMotion()`; **скрим полёта `cookinListScrim` УДАЛЁН из кода (29.11, в CookingNavHost остался осиротевший импорт) — не возвращать без явного запроса юзера**; лямбда `cookinFlightHidden` создаётся один раз через `remember` и стабильна навсегда (транспорт — `LocalCookinFlightHidden`); отступ шапки считается в фазе layout (`Modifier.layout`, `minHeight = 0`), не в композиции; сворачивание шапки заморожено на время полёта; пути открытия рецепта без карточки-источника сбрасывают `recipeTransitionSource(null)`.
- **Expressive-отклик M3E** (§24 карты): scale-слои не плодить — карточки ТОЛЬКО `expressivePress(0.95f)` (гейт tapTimeout), NDPill/NDSquareIcon 0.92, чипы `mechanicalClickable` 0.93; `NDCard` своего scale НЕ имеет и `mechanicalClickable` не зовёт. Nothing-тема: без ripple, отклик рамкой/фоном, спиннеры — M3E `LoadingIndicator` (4 оставшихся `CircularProgressIndicator` — фолбэк Nothing, не «чинить»); press-эффекты уважают `ANIMATOR_DURATION_SCALE`.
- **Сеть**: точка вызовов — `BackendRepository`/`BackendClient`; взвешенные квоты `ai_costs`; двухфазный ИИ-поиск (plan → локальный фильтр → finish, авторетрай по session-ошибкам); су-шеф «Разбор полётов» (`ProposedUpdateCard`, патч Room + best-effort синк); облачные рецепты — сервер санитизирует личные поля, клиент при скачивании задаёт дефолты (§3, §6, §13, §14 карты).
- **Эксперименты**: DoH (Cloudflare/Google/Quad9/свой URL), ИИ-ассистент при готовке (`CookAssistantTools`), thinking (OFF / 512 / 2048 токенов).

## Дизайн-система Nothing OS (Стиль Nothing)

- **Палитра (Dark Mode):** Фон `#000000`, поверхности карточек `#141414` / `#1B1B1D`, рамки `rgba(255,255,255,0.12)` (`1dp`), акцентный `Nothing Red` `#D71921` (использовать ТОЛЬКО точечно <= 5-10%).
- **Палитра (Light Mode):** Фон `#F2F2F2`, карточки `#FFFFFF`, рамки `rgba(0,0,0,0.1)`.
- **Типографика:** `NDot` шрифт — ТОЛЬКО крупные заголовки (`24-32sp`), цифры/таймеры, системные бейджи (`10-12sp`), всегда в **ALL CAPS** с трекингом `0.06em-0.1em`. `NType82` (Monospace / Grotesque) — для основного текста и табличных моноширинных цифр.
- **Геометрия:** Карточки `24dp`-`28dp`, вложенные блоки `16dp`, кнопки/переключатели — строго капсульные (`CircleShape`). Тени полностью **ЗАПРЕЩЕНЫ** (`elevation = 0dp`).
- **Иконки & Интерактивность:** Линейные монохромные иконки (`1.5-2dp`). Механика нажатий — только через систему Expressive-отклика M3E (см. выше и §24 карты), не руками: карточки `0.95` (гейт tapTimeout), мелкие кнопки `0.92`, чипы `0.93`, вспышка тапа `140ms`. Nothing-тема — без Material-ripple: рамка/фон при нажатии, без теней.
