# Архітектура та конструктор анімацій і звуків у FinData Gym

Цей документ описує повний принцип роботи візуального рушія, 3-рівневої аудіосистеми та формат JSON-конструктора, за яким будуються всі анімовані уроки й інтерактивні сцени в **FinData Gym**.

---

## 1. Загальний принцип роботи візуалізацій (Triple-Mode Visual Engine)

Візуальний плеєр (`app/src/main/java/com/example/ui/visuals/VisualExplainerPlayer.kt`) працює за принципом **детермінованого кадрового годинника** (схожого на Remotion / Manim): замість хаотичних незалежних таймерів уся сцена прив’язана до єдиного нормалізованого прогресу `sceneProgress` (`t ∈ [0.0f .. 1.0f]`).

### Три режими рендерингу (`VisualRenderMode`)
Користувач може перемикати режим прямо під час перегляду уроку:

1. **`INTERACTIVE_CANVAS` (Рушій №2 — Інтерактивний SVG / HTML5 Canvas):**
   * Відповідальний клас: `ArtifactWebStage.kt` + `ArtifactHtmlSanitizer.kt`.
   * Запускає повністю офлайн-ізольований WebView із векторними SVG/HTML5-сценами (`app/src/main/assets/artifacts/*.html`).
   * Якщо `WebView` недоступний або впав процес рендерингу (`onRenderProcessGone`), плеєр миттєво та без помилок переключається на `NATIVE_ACTOR_2D`.
2. **`NATIVE_ACTOR_2D` (Рушій №1 — Нативна 60fps 2D-сцена Compose):**
   * Відповідальні класи: `NativeActorStage.kt` + `CinemaMotionPrimitives.kt`.
   * Малює просторову 2D-карту акторів (`VisualActor`), анімовані квадратичні криві Безьє (`VisualEdge`) з рухомими пакетами, бар’єри блокування з ударною хвилею, живі лічильники-одометри та спливаючі підказки (`VisualCallout`).
3. **`DATA_BREAKDOWN` (Режим детального розбору):**
   * Відповідальні класи: `CinemaStageSwimlaneAndPipeline.kt`, `CinemaStageGridBarLedger.kt`.
   * Відображає структуровані доріжки (`lanes`), таблиці з підсвіткою рядків (`rows`), вузли пайплайнів (`nodes`), порівняльні бари (`bars`) та кошики розподілу сум (`buckets`) для кроків, де є legacy/v2-структура даних.

### Детермінований годинник сцени (`VisualExplainerPlayer`)
* Тривалість кожного кроку розраховується адаптивно за довжиною субтитрів (`computeSceneDurationMs`):
  `base = (4400 + caption.length * 34).coerceIn(5800, 9200)` мс, помножено на коефіцієнт швидкості (`PlaybackSpeed`: `SLOW 0.75×`, `NORMAL 1×`, `FAST 1.5×`).
* **Пауза / Продовження:** зупиняє `Animatable` точно на поточному значенні `t` і плавно продовжує з того ж кадру; перемикання кроку або повторний запуск (`sceneRestartNonce`) жорстко скидає сцену в `0f`.
* **Авто-перехід:** після досягнення `t = 1f` (і завершення озвучки TTS, якщо вона увімкнена) автоматично переходить до наступного кроку (`autoAdvance`).

---

## 2. Рушій №1: Нативна 60fps 2D-сцена (`NativeActorStage` + `CinemaMotionPrimitives`)

### Фазова хореографія (`CinemaMotionPrimitives.kt`)
Усі візуальні ефекти обчислюються чисто математично від глобального часу `t ∈ [0..1]`:
* `scenePhase(t, start, end)` — нормалізує підвікно сцени у `[0..1]`.
* `easeOutCubic(x)` / `easeInOutCubic(x)` — плавні криві прискорення та гальмування.
* `easeOutBack(x, overshoot)` — пружинний ефект появи (pop-in) карток акторів та викликів.
* `staggerPhase(t, index, start, stepDelay, duration)` — каскадна поява акторів один за одним.
* `animateOdometerText(raw, progress)` — живий «одометр», який розпізнає числа (наприклад `"1 200 000 грн"`, `"+25%"`, `"−50 000"`) та анімує їх набігання від `0` до цільового значення синхронно з кадром.

### Автокомпілятор сцен (`compileStepToActorScene`)
Кожен `VisualStep` у `NativeActorStage` проходить через `compileStepToActorScene(step)`:
* Якщо в уроці задані явні `actors` (формат v3) — рендерить їх напряму.
* Якщо задані лише класичні структури (`nodes`, `lanes`, `rows`, `bars`, `buckets`), компілятор **автоматично** розкладає їх у 2D-координати `(x, y)` зі зв’язками, іконками та пакетами, щоб **кожен без винятку урок** мав живу 2D-анімацію.

### Елементи 2D-сцени
* **Криві Безьє та потік пакетів:** `evalQuadBezier(p0, p1, p2, u)` обчислює траєкторію між акторами з вигином `edge.curved`. Уздовж кривої малюється неонове підсвічування + пунктир зі зсувом фази (`phase = -t * 140f`) + світні орби (`drawGlowOrb`), кількість яких задається `packet_count` (1..5).
* **Стиль `"blocked"` (Шокова хвиля):** орби долітають до `56%` кривої, натикаються на червону стіну з пульсуючим кільцем ударної хвилі (`Rose400`) і відскакують назад — візуальна метафора блокування або помилки.
* **Вузли акторів (`VisualActor`):** розташовуються у відносних координатах `x ∈ [0..1], y ∈ [0..1]` усередині `BoxWithConstraints` із масштабом `nodeScale`. Підтримують `crossed_out` (перекреслення елімінованих/помилкових сум), `pulse` (пульсація уваги) та `badge`.
* **Локальна пісочниця (`sandbox_modes`):** якщо урок має `sandbox_modes`, під сценою з’являються чіпи («Сюжет» + альтернативні сценарії), що миттєво підміняють активний `VisualStep`.

---

## 3. Рушій №2: Інтерактивний Canvas (`ArtifactWebStage` + `ArtifactHtmlSanitizer`)

### Вбудовані шаблони (`app/src/main/assets/artifacts/`)
Плеєр автоматично підбирає спеціалізовану інтерактивну сцену або за полем `artifact_asset`, або за ключовими словами в заголовку/підзаголовку (`resolveArtifactAssetForSpec`), із fallback на універсальне полотно:
* `vat_first_event.html` — перша подія ПДВ 20%
* `join_explosion.html` — fan-out при `LEFT JOIN` / `Merge`
* `profit_vs_cash.html` — розрив P&L vs Cash Flow / CCC
* `margin_vs_markup.html` — маржа vs націнка vs знижка
* `tov_fop_consolidation.html` — консолідація групи ТОВ + ФОП та елімінація
* `fifo_conveyor.html` — партії FIFO vs середньозважена
* `sql_pipeline_lab.html` — Query Folding / зсув дат +2000 у 1С / Зірка / Bronze-Silver-Gold
* `universal_canvas.html` — універсальний процедурний SVG-конструктор для будь-якого `VisualSpec` (включаючи всі 12 уроків Хвилі 2)

### Протокол синхронізації та безпека
* **Синхронізація з Kotlin:** `ArtifactWebStage` серіалізує `VisualSpec` (без сирого HTML) через `ArtifactHtmlSanitizer.serializeSpecForCanvas(spec)` і викликає JS-хук `window.__finStageSync(stepIndex, isPlaying, speed)` при зміні кроку, паузі чи швидкості.
* **Ізоляція (Play-безпека):**
  * `blockNetworkLoads = true`, `allowFileAccess = false`, `allowContentAccess = false`, `shouldOverrideUrlLoading = true`, жодного `addJavascriptInterface`.
  * `shouldInterceptRequest` пропускає лише main-frame `data:` URI (усі зовнішні запити отримують `403`).
  * Вшитий суворий CSP: `default-src 'none'; script-src 'unsafe-inline'; style-src 'unsafe-inline'; img-src data:; connect-src 'none'; frame-src 'none'`.
  * Скрипти санітизуються від `<iframe>`, `<object>`, `<embed>`, `<base>`, `<script src=...>`, `<link href=...>`, обмеження розміру артефакта — `180 000` байтів.

---

## 4. Масштабування екрану і Повноекранний театр (`FullscreenTheaterDialog` + `ViewportScaler`)

* **Первинне калібрування (`ViewportScaler.kt`):** під час першого старту додаток вимірює точний видимий розмір екрану в пікселях (`AndroidViewportPixelMeasurer`) для обох орієнтацій (портретної та ландшафтної) і кешує векторний масштаб у `SharedPrefsViewportProfileStorage`. Перекалібрувати вручну можна з Налаштувань.
* **Zero-Overflow Повноекранний режим (`FullscreenTheaterDialog.kt`):**
  * Окреме `Dialog`-вікно повторно застосовує `VectorScaledViewport` (користувацький масштаб UI + шрифту) та `safeDrawingPadding()`.
  * `ViewportScaleCalculator.calculateFullscreenFit(maxWidth, maxHeight)` розраховує додатковий коефіцієнт `extraVectorScale`, щоб **100% контенту** (шапка, 2D-сцена, субтитри, панель керування та кнопки перемикання кроків) повністю вміщалися без обрізання як у вертикальній, так і в горизонтальній орієнтації.

---

## 5. Конструктор JSON для візуалізацій (`VisualSpec` v3)

Модель даних описана в `app/src/main/java/com/example/data/model/Models.kt` (`@JsonClass(generateAdapter = true)` з безпечним `Moshi`).

### Допустимі значення полів:
* **`archetype`**: `"swimlane_race"`, `"grid_xray"`, `"pipeline_flow"`, `"bar_delta"`, `"ledger_split"`, `"actor_stage"`, `"artifact"`.
* **Семантичні тони (`tone` / `metric_tone`)** *(також керують кольором WCAG і звуком!)*:
  * `"sky"` (нейтральний потік, синій)
  * `"emerald"` / `"ok"` / `"good"` (успіх/рішення, зелений)
  * `"amber"` / `"warn"` (увага/ризик, бурштиновий)
  * `"rose"` / `"blocked"` / `"alert"` / `"error"` (баг/пастка/блокування, рожево-червоний)
  * `"muted"` / `"neutral"` (фоновий/вимкнений, сірий)
* **Типи іконок акторів (`kind` у `resolveActorIcon`)**:
  `client` / `group`, `company` / `tov`, `bank` / `tax` / `dps`, `warehouse` / `stock`, `truck` / `shipment`, `invoice` / `doc`, `money` / `cash`, `table` / `row`, `filter`, `fop` / `person`, `report` / `chart`, `clock` / `time`, `shield` / `ok`, `server` / `sql`, `alert` / `bug`.
* **Стилі ребер (`edge.style`)**: `"flow"` (звичайний потік), `"blocked"` (бар’єр + ударна хвиля), `"split"` (розгалуження/фан-аут, збільшені орби), `"dashed"` (пунктир).

### Мінімальний еталонний шаблон JSON (`visual_spec` для 2-крокової сцени)
```json
"visual_spec": {
  "schema_version": 3,
  "archetype": "pipeline_flow",
  "title": "Коротка назва (до 44 символів)",
  "subtitle": "Підзаголовок контексту",
  "fatigue_default_step": 0,
  "steps": [
    {
      "step_no": 1,
      "label": "Пастка ❌",
      "caption": "Короткий субтитр до 110 символів про причину бага.",
      "metric_badge": "+100% дублі!",
      "metric_tone": "rose",
      "actors": [
        {"id": "src", "kind": "table", "label": "Сира таблиця", "value": "1 000 000 грн", "x": 0.19, "y": 0.52, "tone": "sky"},
        {"id": "trap", "kind": "alert", "label": "JOIN без CTE", "value": "2 000 000 грн", "x": 0.80, "y": 0.52, "tone": "rose", "pulse": true, "crossed_out": false}
      ],
      "edges": [
        {"from_id": "src", "to_id": "trap", "label": "Fan-out x2", "packet_text": "x2", "tone": "rose", "style": "blocked", "packet_count": 3, "curved": -0.15}
      ],
      "callouts": [
        {"text": "Подія rose викликає тривожний аудіо-імпульс!", "x": 0.50, "y": 0.12, "tone": "rose"}
      ]
    },
    {
      "step_no": 2,
      "label": "Фікс ✅",
      "caption": "Агрегація у CTE перед JOIN усуває розмноження рядків.",
      "metric_badge": "Чисто 1:1 ✅",
      "metric_tone": "emerald",
      "actors": [
        {"id": "src", "kind": "server", "label": "CTE Агрегат", "value": "1 000 000 грн", "x": 0.20, "y": 0.52, "tone": "sky"},
        {"id": "ok", "kind": "shield", "label": "Точний звіт", "value": "1 000 000 грн", "x": 0.80, "y": 0.52, "tone": "emerald", "pulse": true}
      ],
      "edges": [
        {"from_id": "src", "to_id": "ok", "label": "1 → 1", "packet_text": "OK", "tone": "emerald", "style": "flow", "packet_count": 2}
      ],
      "callouts": [
        {"text": "emerald запускає акорд інсайту + спокійний мінор/мажор!", "x": 0.50, "y": 0.12, "tone": "emerald"}
      ]
    }
  ]
}
```

---

## 6. Архітектура та конструктор звуків (`FinDataAudioEngine` + `ProceduralSoundSynth`)

Аудіосистема працює **повністю офлайн** (нуль аудіофайлів в APK і нуль системних дозволів) через детермінований 16-бітний моно PCM-синтезатор (`24 000 Hz`) на базі Android `AudioTrack`.

### Три незалежні аудіо-канали (`AudioSettings`, збереження у `findata_audio_prefs`)
1. **Шар 1 — Звуки інтерфейсу (`uiSfxEnabled`, `isLessonCue = false`):**
   * Попередньо синтезуються в пам’ять (`sfxCache: ConcurrentHashMap`) при старті двигуна на фоновому потоці (`Dispatchers.Default`).
   * Відтворюються через `AudioTrack.MODE_STATIC` з `USAGE_ASSISTANCE_SONIFICATION` (<15 мс затримки).
   * Автоматично поважають беззвучний режим телефона (`RINGER_MODE_SILENT`).
2. **Шар 2 — Сигнали уваги в уроках (`lessonCuesEnabled`, `isLessonCue = true`):**
   * Прив’язані до зміни кроку у `VisualExplainerPlayer` через `audioEngine.playSceneCueForTone(activeStep.metricTone)`:
     * `"rose"` → **`ALERT_PULSE`** (пульс тривоги на багах/пастках)
     * `"emerald"` → **`INSIGHT_CHORD`** (теплий акорд розв’язання)
     * `"amber"` → **`ATTENTION_PING`** (дзвінкий акцент уваги)
     * інше (`"sky"` / `null`) → **`SCENE_SWOOSH`** (м’яке ковзання переходу)
3. **Шар 3 — Адаптивна фонова lo-fi музика (`visualMusicEnabled`):**
   * Безперервний потік `AudioTrack.MODE_STREAM` у виділеному аудіопотоці `"FinData-AmbientSynth"` (`THREAD_PRIORITY_AUDIO`) з нульовими алокаціями пам’яті в циклі (`chunk = ShortArray(1024)` ≈ 42 мс).
   * Генератор `ProceduralAmbientGenerator` синтезує **84 BPM lo-fi прогресію** (теплий суб-бас + дихаючий пед із 3 осциляторів + Rhodes-арпеджіо) з безперервними фазовими акумуляторами (без жодних клацань на межах буферів) і `tanh`-лімітером.
   * **Гармонійна адаптація (`MusicMood`):** змінюється наживо залежно від `metricTone` поточної сцени:
     * `CALM_FLOW` (`sky` / нейтраль) — фокусуючі септ/нонакорди (`Dm9 → Cmaj9 → Fmaj7 → Am7`).
     * `TENSION_ALERT` (`rose`) — напружена пульсуюча гармонія (`Dm → Bbmaj7 → Gm7 → A7sus4`) з активним ритмом арпеджіо.
     * `INSIGHT_RESOLVED` (`emerald`) — світлі розкриті акорди перемоги (`Fmaj9 → Cmaj9 → G6 → Am9`).

### Повний каталог ефектів (`AppSoundEffect`)

| Ідентифікатор | Канал | Тривалість | Ноти / Частоти (Hz) і форма хвилі | Де використовується |
| :--- | :--- | :--- | :--- | :--- |
| `UI_TAP` | UI SFX | 48 мс | `560 Hz` (`SINE` + 20% 2-ї гармоніки) | Кнопки, перемикачі, налаштування, Арена |
| `TAB_SWITCH` | UI SFX | 68 мс | `440 Hz → 587.33 Hz` (`SINE`) | Перемикання вкладок і режимів візуалізації |
| `SUCCESS_XP` | UI SFX | 290 мс | `C5 (523.25) → E5 (659.25) → G5 (783.99)` (`TRIANGLE`/`SINE`) | Правильна відповідь, зарахування XP |
| `ERROR_SOFT` | UI SFX | 210 мс | `277.18 Hz → 207.65 Hz` (`SINE`) | М’який сигнал помилки без різкого шуму |
| `STREAK_FANFARE` | UI SFX | 470 мс | `C5 → E5 → G5 → C6 (1046.50)` (`TRIANGLE`/`SINE`) | Серія (Streak), перемога над Босом, місії |
| `SCENE_SWOOSH` | Урок | 115 мс | Гладкий glide `310 Hz → 520 Hz` (дзвоноподібна огинаюча) | Звичайний перехід між сценами (`sky`/default) |
| `ATTENTION_PING` | Урок | 210 мс | `A5 (880.0) + E6 (1318.51)` (`SINE`) | Попередження/нюанс (`amber`) та тест каналу |
| `ALERT_PULSE` | Урок | 250 мс | Тритон-імпульс `B3+F4 → Bb3` (`TRIANGLE`+`SINE`) | Поява бага / пастки / блокування (`rose`) |
| `INSIGHT_CHORD` | Урок | 340 мс | Арпеджіо-акорд `F4–A4–C5–E5` (`Fmaj7`) | Сцена чистого рішення (`emerald`) |

### Захист, TTS Auto-Ducking та Lifecycle
* **Анти-клік огинаюча:** кожна нота в `ProceduralSoundSynth` має 6 мс плавну атаку, експоненційний спад `exp(-4.2 * norm)` і м’яке насичення `tanh`, тому цифрових клацань не буває.
* **Авто-дакінг під озвучку (`TextToSpeech`):** щойно вмикається голосовий диктор (`SceneNarrator`, автоматично перемикається між `uk-UA` та `en-US` згідно з `LocalAppLanguage`), `VisualExplainerPlayer` викликає `audioEngine.setTtsDucking(true)`, плавно приглушуючи фонову музику з `AMBIENT_NORMAL_GAIN (0.28f)` до `AMBIENT_DUCKED_GAIN (0.07f)` (~25% гучності) за ~90 мс; після закінчення репліки гучність так само м’яко повертається.
* **AudioFocus & Backgrounding:** музика коректно запитує `AUDIOFOCUS_GAIN_TRANSIENT_MAY_DUCK`, приглушується при сторонніх сповіщеннях, зупиняється при втраті фокусу або згортанні застосунку (`onAppBackgrounded()`), і безпечно ігнорує відсутність апаратного аудіо в середовищі тестів (`Robolectric`).

---

## 7. Чек-лист при створенні нового уроку або ефекту
1. Додаючи новий урок у JSON-пакет (`ua_lessons_v2.json` або `packs/pack_wave2_ua.json`), задайте в `visual_spec`:
   * мінімум 2 кроки (`steps`) із `label`, короткий `caption` (≤ 110 символів), `metric_tone` (`"rose"` для проблеми, `"emerald"` для фіксу, `"amber"` для акценту);
   * масиви `actors`, `edges`, `callouts` із координатами `x, y ∈ [0..1]`.
2. Синхронізація звуку з уроком відбудеться **автоматично** за `metric_tone` кроку — додатковий код у плеєрі не потрібен.
3. Щоб додати новий UI- чи урок-ефект: додайте елемент в `enum class AppSoundEffect`, опишіть ноти в `ProceduralSoundSynth.synthesizeEffect(...)`, і викликайте `LocalAudioEngine.current?.playSfx(AppSoundEffect.YOUR_EFFECT)`.
