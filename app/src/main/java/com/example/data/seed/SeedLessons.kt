package com.example.data.seed

import com.example.data.model.AiAgentAudit
import com.example.data.model.BossAuditChallenge
import com.example.data.model.BossAuditItem
import com.example.data.model.BugHunterChallenge
import com.example.data.model.BugHunterLine
import com.example.data.model.Eli5Block
import com.example.data.model.ExerciseTypes
import com.example.data.model.FreeRecallChallenge
import com.example.data.model.Lesson
import com.example.data.model.ScenarioOption
import com.example.data.model.ScenarioQuestion
import com.example.data.model.VisualActor
import com.example.data.model.VisualBarItem
import com.example.data.model.VisualBucketItem
import com.example.data.model.VisualCallout
import com.example.data.model.VisualEdge
import com.example.data.model.VisualGridRow
import com.example.data.model.VisualLane
import com.example.data.model.VisualPipeNode
import com.example.data.model.VisualSandboxMode
import com.example.data.model.VisualSpec
import com.example.data.model.VisualStep
import com.example.data.model.VisualToken

object SeedLessons {

    val wave1Lessons: List<Lesson> = listOf(
        Lesson(
            id = "sql_003_left_join",
            title = "Чому LEFT JOIN множить рядки і подвоює суми",
            module = "MS SQL",
            wave = 1,
            orderIndex = 1,
            fatigueFriendly = true,
            cognitiveLoad = 2,
            prerequisites = emptyList(),
            tags = listOf("SQL", "JOIN", "Агрегація"),
            tldr = "Якщо у правій таблиці є хоча б 2 рядки на один ключ, LEFT JOIN розмножить лівий рядок і тихо завищить SUM у 2+ рази.",
            plainExplanation = "LEFT JOIN не гарантує, що кількість рядків залишиться такою ж, як у лівій таблиці. Він лише гарантує, що жоден лівий рядок не зникне. Коли ти з'єднуєш таблицю замовлень із таблицею оплат, а клієнт платив двома частинами, рядок замовлення дублюється. Якщо після цього взяти SUM(сума_замовлення), сума замовлення порахується двічі — і у звіті з'явиться фейкова виручка.",
            numericExample = "У таблиці Orders є 1 замовлення #105 на 100 000 грн.\nУ таблиці Payments по ньому пройшли 2 часткові оплати: 60 000 грн і 40 000 грн.\nПісля прямого LEFT JOIN отримуємо 2 рядки:\n• #105 | Замовлення: 100 000 | Оплата: 60 000\n• #105 | Замовлення: 100 000 | Оплата: 40 000\nПідсумок SUM(Orders.Amount) = 200 000 грн замість 100 000 грн!",
            codeSnippet = """-- Правильно: спершу агрегуємо праву таблицю у CTE
WITH payments_agg AS (
    SELECT
        order_id,
        SUM(paid_amount) AS total_paid
    FROM dbo.Payments
    GROUP BY order_id
)
SELECT
    o.order_id,
    o.order_amount,
    ISNULL(p.total_paid, 0) AS total_paid
FROM dbo.Orders o
LEFT JOIN payments_agg p
    ON o.order_id = p.order_id;""",
            codeLanguage = "T-SQL",
            aiAgentAudit = AiAgentAudit(
                mistakeTitle = "ШІ з'єднує дві таблиці фактів напряму без агрегації",
                mistakeDescription = "LLM майже завжди пише прямий LEFT JOIN між Orders і Payments або Shipments, не перевіряючи унікальність ключа справа. Запит виконується без помилок, але фінансові суми тихо роздуваються.",
                redFlags = listOf(
                    "У запиті є SUM() з лівої таблиці разом із JOIN до іншої таблиці операцій",
                    "Немає попереднього CTE з GROUP BY по ключу з'єднання",
                    "Не зроблено звірку COUNT(*) і SUM() до та після JOIN"
                ),
                verificationPrompt = "Перевір цей SQL-запит на ризик fan-out (множення рядків). Чи гарантована унікальність ключа JOIN у правій таблиці? Якщо ні — перепиши через CTE з попередньою агрегацією по ключу та додай контрольний запит для звірки SUM до і після JOIN."
            ),
            scenarioQuestion = ScenarioQuestion(
                prompt = "Після LEFT JOIN таблиці накладних (5 000 рядків, сума 12 млн грн) із таблицею часткових оплат SUM(сума_накладної) показала 15,4 млн грн. Що робити першим кроком?",
                options = listOf(
                    ScenarioOption(
                        id = "a",
                        text = "Додати SELECT DISTINCT, щоб прибрати зайві рядки",
                        isCorrect = false,
                        feedback = "DISTINCT не врятує: рядки відрізняються датою або сумою оплати, тому дублікат суми накладної залишиться. А якщо оплати однакові — ти випадково загубиш реальну оплату."
                    ),
                    ScenarioOption(
                        id = "b",
                        text = "Згрупувати оплати по invoice_id у CTE (GROUP BY) до JOIN",
                        isCorrect = true,
                        feedback = "Точно! Попередня агрегація зводить праву таблицю до рівня 1 рядок = 1 invoice_id, тому сума накладної не розмножується."
                    ),
                    ScenarioOption(
                        id = "c",
                        text = "Замінити LEFT JOIN на INNER JOIN",
                        isCorrect = false,
                        feedback = "INNER JOIN теж множить рядки при кількох оплатах, ще й додатково викине всі неоплачені накладні."
                    )
                )
            ),
            eli5 = Eli5Block(
                analogyTitle = "Чек і два платежі карткою",
                story = "Уяви, що друг купив у тебе піцу за 500 грн, але скинув на карту двома переказами: 300 грн і 200 грн. Якщо ти доклеїш до кожного переказу копію чека на 500 грн і потім складеш усі чеки в папці — вийде, ніби ти продав піци на 1 000 грн.",
                oneRule = "Перед JOIN двох таблиць з цифрами завжди зводь праву таблицю до 1 рядка на ключ (GROUP BY у CTE)."
            ),
            uaContextNote = "У типових вигрузках із 1С / BAS одна видаткова накладна майже завжди закривається 2–3 банківськими виписками або частковим заліком авансу. Завжди звіряй контрольний SUM(amount) до і після JOIN.",
            xpReward = 30,
            exerciseType = ExerciseTypes.BUG_HUNTER,
            bugHunterChallenge = BugHunterChallenge(
                instruction = "Тапни по рядку SQL-запиту, який тихо подвоює суму накладних у фінзвіті:",
                lines = listOf(
                    BugHunterLine(1, "SELECT o.client_id,", false),
                    BugHunterLine(2, "       SUM(o.invoice_amount) AS revenue,", false),
                    BugHunterLine(3, "       SUM(p.paid_amount) AS cash_in", false),
                    BugHunterLine(4, "FROM dbo.Invoices o", false),
                    BugHunterLine(5, "LEFT JOIN dbo.BankPayments p ON o.invoice_id = p.invoice_id", true),
                    BugHunterLine(6, "GROUP BY o.client_id;", false)
                ),
                fixExplanation = "Рядок 5 з'єднує таблицю накладних напряму з банківськими оплатами (1-до-багатьох). Через це SUM(o.invoice_amount) рахується стільки разів, скільки платежів зайшло по накладній. Виправлення: спершу агрегуй BankPayments по invoice_id у CTE."
            ),
            freeRecall = FreeRecallChallenge(
                question = "Чому прямий LEFT JOIN таблиці накладних із таблицею оплат завищує виручку, і як правильно виправити запит?",
                idealAnswer = "При часткових оплатах на одну накладну припадає кілька рядків справа, тому рядок накладної дублюється (fan-out) і SUM() рахує її суму кілька разів. Потрібно спершу згрупувати оплати по invoice_id у CTE (GROUP BY), а вже потім робити LEFT JOIN і звірити COUNT/SUM.",
                keyPoints = listOf(
                    "Згадав множення рядків (fan-out) через 1-до-багатьох",
                    "Пояснив, що DISTINCT не вирішує проблему",
                    "Запропонував попередню агрегацію у CTE з GROUP BY по ключу",
                    "Згадав контрольну звірку SUM до і після JOIN"
                )
            ),
            visualSpec = VisualSpec(
                schemaVersion = 3,
                archetype = "grid_xray",
                title = "Як LEFT JOIN малює фейкову виручку ×2",
                subtitle = "1 піца за 500 грн (100к у B2B), але оплачена двома переказами",
                fatigueDefaultStep = 1,
                artifactAsset = "artifacts/join_explosion.html",
                sandboxModes = listOf(
                    VisualSandboxMode(
                        id = "raw_join",
                        label = "❌ Сирий LEFT JOIN",
                        description = "1 замовлення множиться на 2 оплати",
                        step = VisualStep(
                            stepNo = 2,
                            label = "Сирий LEFT JOIN (×2)",
                            caption = "Без попереднього GROUP BY чек #105 клонується на кожен платіж → фейкові 200 000 грн!",
                            metricBadge = "SUM = 200 000 грн ❌",
                            metricTone = "rose",
                            actors = listOf(
                                VisualActor(id = "ord", kind = "invoice", label = "Orders #105", value = "100 000 грн", x = 0.18f, y = 0.50f, tone = "sky"),
                                VisualActor(id = "p1", kind = "alert", label = "Дубль #105 (ч.1)", value = "100 000 грн", x = 0.80f, y = 0.28f, tone = "rose", pulse = true, badge = "+60к оплата"),
                                VisualActor(id = "p2", kind = "alert", label = "Дубль #105 (ч.2)", value = "100 000 грн", x = 0.80f, y = 0.74f, tone = "rose", pulse = true, badge = "+40к оплата")
                            ),
                            edges = listOf(
                                VisualEdge(fromId = "ord", toId = "p1", tone = "rose", style = "split", packetCount = 3, curved = -0.22f),
                                VisualEdge(fromId = "ord", toId = "p2", tone = "rose", style = "split", packetCount = 3, curved = 0.22f)
                            ),
                            callouts = listOf(
                                VisualCallout(text = "ВИБУХ ×2: SUM = 200 000 грн ❌", x = 0.5f, y = 0.08f, tone = "rose")
                            )
                        )
                    ),
                    VisualSandboxMode(
                        id = "cte_fix",
                        label = "✅ CTE GROUP BY",
                        description = "Згортаємо оплати 1:1 до JOIN",
                        step = VisualStep(
                            stepNo = 4,
                            label = "Фікс через CTE 1:1",
                            caption = "Спершу згортаємо Payments у 1 рядок (SUM = 100к), а потім робимо JOIN 1:1 — сума точна!",
                            metricBadge = "Чесно = 100 000 грн ✅",
                            metricTone = "emerald",
                            actors = listOf(
                                VisualActor(id = "ord", kind = "invoice", label = "Orders #105", value = "100 000 грн", x = 0.18f, y = 0.52f, tone = "sky"),
                                VisualActor(id = "cte", kind = "filter", label = "CTE GROUP BY", value = "1 рядок (100к)", x = 0.52f, y = 0.52f, tone = "emerald"),
                                VisualActor(id = "res", kind = "shield", label = "Чистий звіт", value = "100 000 грн", x = 0.84f, y = 0.52f, tone = "emerald", pulse = true)
                            ),
                            edges = listOf(
                                VisualEdge(fromId = "ord", toId = "cte", tone = "sky", style = "flow", packetCount = 2),
                                VisualEdge(fromId = "cte", toId = "res", tone = "emerald", style = "flow", packetCount = 2)
                            ),
                            callouts = listOf(
                                VisualCallout(text = "1:1 JOIN · Жодного дубля ✅", x = 0.5f, y = 0.08f, tone = "emerald")
                            )
                        )
                    )
                ),
                steps = listOf(
                    VisualStep(
                        stepNo = 1,
                        label = "Сцена 1 · До JOIN",
                        caption = "Маємо 1 замовлення #105 на 100 000 грн (Orders) і 2 часткові оплати по 60к та 40к у таблиці Payments.",
                        metricBadge = "Чек #105 = 100 000 грн",
                        metricTone = "sky",
                        columns = listOf("Таблиця", "Запис", "Сума"),
                        rows = listOf(
                            VisualGridRow(cells = listOf("Orders", "#105", "100 000 грн"), tone = "sky", tag = "1 ЧЕК"),
                            VisualGridRow(cells = listOf("Payments", "#105 (ч.1)", "60 000 грн"), tone = "amber", tag = "ПЛАТІЖ 1"),
                            VisualGridRow(cells = listOf("Payments", "#105 (ч.2)", "40 000 грн"), tone = "amber", tag = "ПЛАТІЖ 2")
                        )
                    ),
                    VisualStep(
                        stepNo = 2,
                        label = "Сцена 2 · Пастка ❌",
                        caption = "Прямий LEFT JOIN шукає всі збіги справа: до кожного з 2 платежів приклеюється копія чека на 100 000 грн!",
                        metricBadge = "SUM = 200 000 грн (×2!)",
                        metricTone = "rose",
                        columns = listOf("Замовл.", "Сума чека", "Оплата"),
                        rows = listOf(
                            VisualGridRow(cells = listOf("#105", "100 000", "60 000"), tone = "rose", tag = "ДУБЛЬ ×1"),
                            VisualGridRow(cells = listOf("#105", "100 000", "40 000"), tone = "rose", tag = "ДУБЛЬ ×2")
                        )
                    ),
                    VisualStep(
                        stepNo = 3,
                        label = "Сцена 3 · Чому не DISTINCT",
                        caption = "SELECT DISTINCT не рятує: оплати різні (60к і 40к), тому SQL вважає обидва рядки різними й лишає 200 000!",
                        metricBadge = "DISTINCT не працює ⚠️",
                        metricTone = "amber",
                        columns = listOf("Замовл.", "Оплата", "Рішення SQL"),
                        rows = listOf(
                            VisualGridRow(cells = listOf("#105 · 100k", "60 000 ≠ 40 000", "Залишив!"), tone = "rose", tag = "+100к"),
                            VisualGridRow(cells = listOf("#105 · 100k", "40 000", "Залишив!"), tone = "rose", tag = "+100к")
                        )
                    ),
                    VisualStep(
                        stepNo = 4,
                        label = "Сцена 4 · Фікс через CTE ✅",
                        caption = "Спершу згортаємо Payments у CTE (GROUP BY order_id → 100к одним рядком), а потім робимо JOIN 1:1. Сума точна!",
                        metricBadge = "Чесно = 100 000 грн ✅",
                        metricTone = "emerald",
                        columns = listOf("Замовл.", "Сума", "Сплачено (CTE)"),
                        rows = listOf(
                            VisualGridRow(cells = listOf("#105", "100 000", "100 000 (60+40)"), tone = "emerald", tag = "1:1 OK")
                        )
                    )
                )
            )
        ),
        Lesson(
            id = "fin_001_profit_vs_cash",
            title = "Прибуток є, а грошей немає: P&L проти Cash Flow",
            module = "Фінанси та управлінський облік",
            wave = 1,
            orderIndex = 2,
            fatigueFriendly = true,
            cognitiveLoad = 1,
            prerequisites = emptyList(),
            tags = listOf("P&L", "Cash Flow", "Оборотний капітал"),
            tldr = "P&L рахує факт відвантаження (метод нарахування), а Cash Flow — реальний рух грошей по рахунках. Рост дебіторки та запасів «з'їдає» кеш навіть при високому прибутку.",
            plainExplanation = "У бізнесі легко показати гарний прибуток у звіті про прибутки та збитки (P&L) і водночас не мати чим виплатити зарплату. Причина проста: P&L фіксує дохід у день підписання акту чи відвантаження, навіть якщо клієнт заплатить через 60 днів. А витрати на товар, оренду чи податки часто треба оплатити вже сьогодні.",
            numericExample = "У жовтні компанія відвантажила товар на 1 000 000 грн із відстрочкою платежу 60 днів.\nСобівартість цього товару — 650 000 грн — оплатили постачальнику одразу.\nОпераційні витрати (зарплати, офіс) — 150 000 грн — теж сплачені у жовтні.\n• P&L за жовтень: +200 000 грн чистого прибутку (1 000k - 650k - 150k).\n• Cash Flow за жовтень: -800 000 грн на рахунку (0 зайшло, 800k вийшло).\nГроші «зависли» у дебіторській заборгованості на 1 000 000 грн.",
            codeSnippet = null,
            codeLanguage = null,
            aiAgentAudit = AiAgentAudit(
                mistakeTitle = "ШІ прирівнює чистий прибуток до вільних грошей",
                mistakeDescription = "Коли просиш ШІ проаналізувати фінансовий звіт або спрогнозувати кеш, він часто пише спрощену формулу «Гроші = Прибуток + Амортизація», повністю ігноруючи зміни в дебіторці, запасах, кредиторці та купівлю обладнання (CAPEX).",
                redFlags = listOf(
                    "У прогнозі Cash Flow немає окремих рядків зміни дебіторки, запасів і кредиторки",
                    "Виручка з P&L без коригування на відстрочку перенесена у надходження грошей",
                    "Погашення тіла кредиту або CAPEX помилково потрапили в P&L замість Cash Flow"
                ),
                verificationPrompt = "Перевір міст (bridge) між Чистим прибутком (P&L) та Операційним Cash Flow у цих даних. Окремо виділи вплив дебіторки, запасів, кредиторки та CAPEX. Поясни простою мовою, куди саме пішли гроші."
            ),
            scenarioQuestion = ScenarioQuestion(
                prompt = "Компанія за квартал зросла у виручці на 40%, показала рекордний чистий прибуток +1,2 млн грн, але залишок на рахунку впав на 500 тис. грн. Яке пояснення найімовірніше?",
                options = listOf(
                    ScenarioOption(
                        id = "a",
                        text = "Бухгалтерія неправильно порахувала амортизацію",
                        isCorrect = false,
                        feedback = "Амортизація — це негрошова витрата. Вона зменшує прибуток у P&L, але не забирає реальні гроші з рахунку."
                    ),
                    ScenarioOption(
                        id = "b",
                        text = "Швидке зростання заморозило кеш у новій дебіторці та закупівлі запасів",
                        isCorrect = true,
                        feedback = "Саме так! Це класична пастка швидкого росту: ти вже оплатив запаси під нові продажі, а гроші від клієнтів ще не дійшли."
                    ),
                    ScenarioOption(
                        id = "c",
                        text = "У компанії знизилась валова маржа",
                        isCorrect = false,
                        feedback = "Якби впала маржа, просів би сам прибуток у P&L, а за умовою він рекордний."
                    )
                )
            ),
            eli5 = Eli5Block(
                analogyTitle = "Зошит боргів проти гаманця",
                story = "P&L — це твій зошит, де ти записав: «Віддав товар на 1000 грн, заробив +200 грн». А Cash Flow — це реальні купюри в гаманці. Якщо клієнт пообіцяв занести гроші через два місяці, зошит радіє, а гаманець порожній.",
                oneRule = "Прибуток показує, чи вигідний бізнес; Cash Flow показує, чи виживе він до кінця місяця."
            ),
            uaContextNote = "В українському B2B відстрочка торгових мереж часто сягає 45–90 днів, а ПДВ за першою подією (відвантаження) і митні платежі за імпорт списуються живими грошима одразу.",
            xpReward = 35,
            exerciseType = ExerciseTypes.BOSS_AUDIT,
            bossAuditChallenge = BossAuditChallenge(
                reportTitle = "ШІ-звіт: «Вільний кеш за жовтень»",
                reportedFigure = "+1 450 000 грн на рахунку",
                items = listOf(
                    BossAuditItem(
                        id = "ba_1",
                        label = "Виручка за актами відвантаження (відстрочка 60 днів) записана як +1 000 000 грн живих грошей",
                        isSabotage = true,
                        explanation = "Саботаж! Відвантаження у кредит потрапляє в P&L та дебіторку, а не в надходження Cash Flow."
                    ),
                    BossAuditItem(
                        id = "ba_2",
                        label = "Оплата постачальнику за товар (-650 000 грн) винесена у відтік операційного кешу",
                        isSabotage = false,
                        explanation = "Коректно: реальний платіж із рахунку справді зменшує операційний Cash Flow."
                    ),
                    BossAuditItem(
                        id = "ba_3",
                        label = "Закупівля серверів CAPEX (-400 000 грн) прибрана зі звіту Cash Flow, бо «вони амортизуються 5 років»",
                        isSabotage = true,
                        explanation = "Саботаж! Амортизація розтягується в P&L, але в Cash Flow усі 400 000 грн пішли з рахунку в день оплати."
                    ),
                    BossAuditItem(
                        id = "ba_4",
                        label = "Виплата зарплати та податків із ФОП (-150 000 грн) врахована як грошовий відтік",
                        isSabotage = false,
                        explanation = "Коректно: гроші фактично списалися з рахунку у жовтні."
                    )
                ),
                trueFigureSummary = "Після прибирання 1 000k неоплаченої дебіторки та врахування 400k CAPEX реальний грошовий потік становить лише +50 000 грн замість намальованих +1 450 000 грн."
            ),
            freeRecall = FreeRecallChallenge(
                question = "Власник питає: «У P&L ми заробили +1 млн грн, куди поділися гроші з рахунку?». Назви 3 головні статті, де вони могли осісти.",
                idealAnswer = "Гроші могли осісти у: 1) зростанні дебіторської заборгованості (відвантажили з відстрочкою), 2) закупівлі запасів на склад, 3) CAPEX (купівля обладнання) або погашенні тіла кредиту та дивідендах.",
                keyPoints = listOf(
                    "Дебіторська заборгованість (клієнти ще не заплатили)",
                    "Запаси товару/сировини на складі",
                    "CAPEX або погашення тіла кредиту (не видно в P&L)"
                )
            ),
            visualSpec = VisualSpec(
                schemaVersion = 2,
                archetype = "swimlane_race",
                title = "Прибуток є (+200к), а в банку −800к: куди поділись гроші?",
                subtitle = "Зошит P&L проти реального гаманця (Cash Flow)",
                fatigueDefaultStep = 2,
                steps = listOf(
                    VisualStep(
                        stepNo = 1,
                        label = "Сцена 1 · Відвантаження в борг",
                        caption = "Віддали товар на 1 000 000 грн із відстрочкою 60 днів. P&L уже радіє (+1 млн), а в банк зайшло 0 грн!",
                        metricBadge = "Гроші: 0 грн ⚠️",
                        metricTone = "amber",
                        lanes = listOf(
                            VisualLane("pnl", "Зошит P&L (виручка)", "+1 000 000 грн", "good", listOf(VisualToken("t1", "Акт підписано", 0.86f, "emerald", "active"))),
                            VisualLane("cf", "Гаманець (Cash Flow)", "0 грн (борг 60 дн.)", "blocked", listOf(VisualToken("t2", "Чекаємо оплату", 0.22f, "rose", "blocked"))),
                            VisualLane("deb", "Дебіторка (борги клієнтів)", "+1 000 000 грн", "warn", listOf(VisualToken("t3", "Зависло в боргу", 0.60f, "amber", "active")))
                        )
                    ),
                    VisualStep(
                        stepNo = 2,
                        label = "Сцена 2 · Ми платимо живими",
                        caption = "А от закупівлю товару (−650к) і зарплати (−150к) треба сплатити з рахунку ВЖЕ СЬОГОДНІ — мінус 800 000 живих грошей.",
                        metricBadge = "Каса = −800 000 грн ❌",
                        metricTone = "rose",
                        lanes = listOf(
                            VisualLane("pnl", "Зошит P&L (прибуток)", "+200 000 грн ✅", "good", listOf(VisualToken("t1", "Прибуток +200k", 0.85f, "emerald", "active"))),
                            VisualLane("cf", "Гаманець (Cash Flow)", "−800 000 грн ❌", "blocked", listOf(VisualToken("t2", "Вийшло 800k", 0.14f, "rose", "blocked"))),
                            VisualLane("deb", "Дебіторка + CAPEX", "1 000 000 заморожено", "warn", listOf(VisualToken("t3", "Без кешу!", 0.72f, "amber", "active")))
                        )
                    ),
                    VisualStep(
                        stepNo = 3,
                        label = "Сцена 3 · Пастка ШІ та CAPEX",
                        caption = "Якщо купити сервери за 400k (CAPEX): P&L розтягне їх на 5 років, але з банку зникне вся сума одразу. Слідкуй за дебіторкою і запасами!",
                        metricBadge = "P&L ≠ Cash Flow ✅",
                        metricTone = "emerald",
                        lanes = listOf(
                            VisualLane("pnl", "P&L · чи вигідний бізнес", "Метод нарахування", "good", listOf(VisualToken("t1", "Акти + Аморт.", 0.84f, "emerald", "active"))),
                            VisualLane("cf", "Cash Flow · чи виживемо", "Живі гроші + CAPEX", "warn", listOf(VisualToken("t2", "Факт на рахунку", 0.84f, "sky", "active"))),
                            VisualLane("deb", "Де сидить кеш", "Дебіторка + Запаси", "warn", listOf(VisualToken("t3", "Місток P&L→CF", 0.65f, "amber", "active")))
                        )
                    )
                )
            )
        ),
        Lesson(
            id = "pq_002_merge_duplicates",
            title = "Пастка Merge у Power Query: роздування таблиці перед завантаженням",
            module = "Power Query",
            wave = 1,
            orderIndex = 3,
            fatigueFriendly = true,
            cognitiveLoad = 2,
            prerequisites = emptyList(),
            tags = listOf("Power Query", "JOIN", "Merge"),
            tldr = "Merge (Left Outer) у Power Query працює як SQL LEFT JOIN: дубль у довіднику непомітно множить рядки продажів у момент натискання Expand.",
            plainExplanation = "У Power Query проблема підступніша, ніж у SQL, бо попередній перегляд показує лише перші 1 000 рядків. Ти робиш Merge таблиці продажів із довідником менеджерів чи контрагентів, усе виглядає чисто, натискаєш Close & Load — і сума виручки в Excel або Power BI підскакує на 18%, бо внизу довідника хтось завів клієнта двічі (наприклад, із пробілом у кінці або двома статусами).",
            numericExample = "Таблиця Fact_Sales: 10 000 рядків, сума 25 000 000 грн.\nУ довіднику Dim_Clients (Excel-файл від відділу продажів) 120 клієнтів мають по 2 рядки (старий і новий менеджер).\nПісля Merge + Expand кількість рядків стає 11 850, а виручка у зведеній таблиці перетворюється на 29 600 000 грн (+4,6 млн грн повітря).",
            codeSnippet = """// Перед Merge очищаємо ключ і гарантуємо унікальність довідника
let
    CleanKey = Table.TransformColumns(
        Dim_Clients,
        {{"ClientCode", each Text.Trim(Text.Upper(Text.From(_))), type text}}
    ),
    UniqueClients = Table.Distinct(CleanKey, {"ClientCode"}),
    Merged = Table.NestedJoin(
        Fact_Sales, {"ClientCode"},
        UniqueClients, {"ClientCode"},
        "ClientInfo", JoinKind.LeftOuter
    )
in
    Merged""",
            codeLanguage = "Power Query M",
            aiAgentAudit = AiAgentAudit(
                mistakeTitle = "ШІ генерує Table.NestedJoin без захисту від дублів у правій таблиці",
                mistakeDescription = "Генеруючи M-код, ШІ майже завжди одразу додає Table.ExpandTableColumn, але ніколи не вставляє Text.Trim + Table.Distinct або Table.Group для правої таблиці. Також ШІ часто забуває про регістр літер (Power Query чутливий до регістру!).",
                redFlags = listOf(
                    "Table.NestedJoin напряму підтягує Excel-довідник без Table.Distinct по ключу",
                    "Немає нормалізації текстових ключів (Text.Trim / Text.Upper)",
                    "Не перевірено Table.RowCount до і після Expand"
                ),
                verificationPrompt = "Перевір цей M-код Power Query на ризик роздування рядків після Table.NestedJoin і Table.ExpandTableColumn. Додай очищення ключа (Trim/Upper) та дедуплікацію правої таблиці або поясни, як агрегувати її до Expand."
            ),
            scenarioQuestion = ScenarioQuestion(
                prompt = "Після оновлення Power Query сума продажів у Power BI несподівано виросла на 11%, хоча нові продажі не додавались. Яка найчастіша причина?",
                options = listOf(
                    ScenarioOption(
                        id = "a",
                        text = "У довіднику, який підтягується через Merge, з'явилися дублікати по ключу",
                        isCorrect = true,
                        feedback = "Бінго! Це причина #1 у корпоративних звітах, коли довідники ведуться вручну в Excel."
                    ),
                    ScenarioOption(
                        id = "b",
                        text = "Power Query автоматично змінив тип даних колонки на Currency",
                        isCorrect = false,
                        feedback = "Зміна типу даних може дати округлення на копійки або помилку Error, але не +11% до виручки."
                    ),
                    ScenarioOption(
                        id = "c",
                        text = "Увімкнено фонове оновлення попереднього перегляду",
                        isCorrect = false,
                        feedback = "Фоновий перегляд впливає лише на швидкість редактора Power Query, а не на підсумкові суми."
                    )
                )
            ),
            eli5 = Eli5Block(
                analogyTitle = "Ксерокс у папці клієнтів",
                story = "Уяви список продажів і Excel-довідник менеджерів. Якщо в довіднику менеджер записав одного клієнта двічі (з пробілом і без), Power Query у момент Expand відксерить кожен продаж цього клієнта двічі — а ти в прев'ю на 1 000 рядків цього навіть не побачиш.",
                oneRule = "Перед будь-яким Merge у Power Query роби Trim + Upper + Remove Duplicates (Table.Distinct) у довіднику."
            ),
            uaContextNote = "У ручних Excel-мапінгах (ЄДРПОУ, артикули, довідники ЦФВ) часто гуляють зайві пробіли та кирилиця замість латиниці ('А'/'A', 'С'/'C'). Нормалізуй ключі до Merge!",
            xpReward = 25,
            exerciseType = ExerciseTypes.SCENARIO_CHOICE,
            freeRecall = FreeRecallChallenge(
                question = "Які 3 захисні кроки треба зробити в Power Query перед Merge із ручним Excel-довідником?",
                idealAnswer = "1) Очистити й уніфікувати ключ (Text.Trim + Text.Upper), 2) видалити дублікати по ключу в довіднику (Table.Distinct), 3) звірити кількість рядків (Table.RowCount) до і після Expand.",
                keyPoints = listOf(
                    "Очищення ключа (Trim / Upper)",
                    "Дедуплікація правої таблиці (Table.Distinct)",
                    "Звірка кількості рядків до і після Expand"
                )
            ),
            visualSpec = VisualSpec(
                schemaVersion = 2,
                archetype = "grid_xray",
                title = "Чому Merge в Power Query множить продажі після Expand",
                subtitle = "10 000 рядків Fact_Sales + ручний Excel-довідник Dim_Clients",
                fatigueDefaultStep = 2,
                steps = listOf(
                    VisualStep(
                        stepNo = 1,
                        label = "Сцена 1 · Брудний Excel",
                        caption = "Хтось двічі вписав клієнта АТБ у ручний Excel (один рядок з пробілом у кінці), а прев'ю показує лише 1 000 рядків і мовчить!",
                        metricBadge = "120 клієнтів задвоєно ⚠️",
                        metricTone = "amber",
                        columns = listOf("Довідник", "Код клієнта", "Менеджер"),
                        rows = listOf(
                            VisualGridRow(cells = listOf("Рядок 1", "\"ATB-01\"", "Іванов"), tone = "sky", tag = "ОРИГІНАЛ"),
                            VisualGridRow(cells = listOf("Рядок 9400", "\"atb-01 \"", "Петров (новий)"), tone = "rose", tag = "ДУБЛЬ!")
                        )
                    ),
                    VisualStep(
                        stepNo = 2,
                        label = "Сцена 2 · Ксерокс Expand ❌",
                        caption = "У мить Merge + Expand Power Query ксерить продажі для обох менеджерів: рядків стає 11 850, а виручка росте на +4,6 млн повітря!",
                        metricBadge = "+4,6 млн повітря ❌",
                        metricTone = "rose",
                        columns = listOf("Клієнт", "Продаж", "Після Expand"),
                        rows = listOf(
                            VisualGridRow(cells = listOf("ATB-01", "500 000", "Іванов · 500k"), tone = "rose", tag = "КСЕРОКС ×1"),
                            VisualGridRow(cells = listOf("ATB-01", "500 000", "Петров · 500k"), tone = "rose", tag = "КСЕРОКС ×2")
                        )
                    ),
                    VisualStep(
                        stepNo = 3,
                        label = "Сцена 3 · Захист Trim + Distinct ✅",
                        caption = "Перед Merge робимо Text.Trim + Text.Upper + Table.Distinct у довіднику й перевіряємо RowCount. Тепер строго 10 000 рядків!",
                        metricBadge = "Чесні 25 000 000 грн ✅",
                        metricTone = "emerald",
                        columns = listOf("Крок M", "Дія", "Результат"),
                        rows = listOf(
                            VisualGridRow(cells = listOf("1. Clean", "Trim + Upper", "\"ATB-01\""), tone = "sky", tag = "ЧИСТО"),
                            VisualGridRow(cells = listOf("2. Distinct", "Table.Distinct", "1 клієнт = 1 рядок"), tone = "emerald", tag = "0 ДУБЛІВ ✅")
                        )
                    )
                )
            )
        ),
        Lesson(
            id = "pbi_004_star_schema",
            title = "Схема 'Зірка' проти однієї величезної таблиці",
            module = "Power BI",
            wave = 1,
            orderIndex = 4,
            fatigueFriendly = false,
            cognitiveLoad = 3,
            prerequisites = emptyList(),
            tags = listOf("Power BI", "DAX", "Модель даних"),
            tldr = "Одна плоска таблиця ламається, щойно з'являється друга таблиця фактів (наприклад, План vs Факт). Схема «Зірка» розділяє Факти й Довідники, робить DAX простим і стискає модель у 3–5 разів.",
            plainExplanation = "На старті здається простіше зліпити все в одну таблицю (як в Excel). Але щойно бізнес просить додати «План продажів» (який є по місяцях і брендах, а не по чеках) або «Витрати на маркетинг», плоска таблиця помирає: рівні деталізації не збігаються. У схемі «Зірка» в центрі лежать вузькі таблиці фактів (Fact_Sales, Fact_Budget — лише ключі й числа), а навколо — спільні довідники (Dim_Date, Dim_Product, Dim_Client), які фільтрують факти строго в один бік (1 -> *).",
            numericExample = "Плоска таблиця: 5 000 000 рядків × 38 колонок із довгими назвами клієнтів і категорій = 460 МБ у пам'яті, оновлення 9 хв, зв'язок із бюджетом через костилі.\nСхема «Зірка»: Fact_Sales (7 числових колонок) + Fact_Budget + Dim_Date + Dim_Product = 95 МБ, миттєві фільтри й одна міра Plan vs Fact без конфліктів.",
            codeSnippet = """-- У «Зірці» міра Plan vs Fact проста і надійна:
Виручка Факт = SUM(Fact_Sales[Amount])

Виручка План = SUM(Fact_Budget[BudgetAmount])

Виконання плану % =
DIVIDE(
    [Виручка Факт],
    [Виручка План]
)""",
            codeLanguage = "DAX",
            aiAgentAudit = AiAgentAudit(
                mistakeTitle = "ШІ радить двонапрямні зв'язки (Both) замість виправлення моделі",
                mistakeDescription = "Коли фільтр у Power BI не спрацьовує через криву модель, ШІ часто каже: «Просто увімкни Bidirectional cross-filtering» або генерує важкий DAX із FILTER(ALL(...)). Двонапрямні зв'язки створюють неоднозначні шляхи фільтрації і можуть непомітно спотворювати підсумки.",
                redFlags = listOf(
                    "На зв'язках у моделі стоїть напрямок Both (двонапрямний) без гострої потреби",
                    "Таблиці фактів з'єднані напряму між собою через Many-to-Many (*:*)",
                    "У DAX використовуються обхідні формули замість спільного Dim_Date"
                ),
                verificationPrompt = "Оціни цю модель даних Power BI на відповідність схемі 'Зірка'. Знайди всі двонапрямні зв'язки (Both), зв'язки many-to-many та прямі з'єднання між фактами. Запропонуй, як перевести фільтрацію на спільні довідники (1 -> *)."
            ),
            scenarioQuestion = ScenarioQuestion(
                prompt = "У тебе є Fact_Sales (по днях і SKU) та Fact_Budget (по місяцях і брендах). Як правильно побудувати зв'язки в Power BI, щоб порівняти Факт і План на одному графіку?",
                options = listOf(
                    ScenarioOption(
                        id = "a",
                        text = "З'єднати Fact_Sales і Fact_Budget напряму по полю Brand (Many-to-Many)",
                        isCorrect = false,
                        feedback = "Прямий зв'язок Many-to-Many між двома таблицями фактів призводить до помилок фільтрації по датах і дублювання підсумків."
                    ),
                    ScenarioOption(
                        id = "b",
                        text = "Зробити спільні довідники Dim_Date і Dim_Brand із однонапрямними зв'язками (1 -> *) до обох фактів",
                        isCorrect = true,
                        feedback = "Ідеально! Обидві таблиці фактів фільтруються зверху вниз зі спільних довідників — класична «Зірка»."
                    ),
                    ScenarioOption(
                        id = "c",
                        text = "Увімкнути двонапрямну фільтрацію (Both) на всіх таблицях",
                        isCorrect = false,
                        feedback = "Двонапрямна фільтрація створює конфлікти фільтрів і гальмує звіт, не вирішуючи проблему різної гранулярності."
                    )
                )
            ),
            eli5 = Eli5Block(
                analogyTitle = "Пульт від двох телевізорів",
                story = "Спільний довідник (Dim_Date, Dim_Brand) — це один пульт, яким ти одночасно перемикаєш два екрани: «Факт» і «План». Не треба скручувати дротами самі телевізори між собою — керуй обома зверху вниз із довідників.",
                oneRule = "Факти ніколи не з'єднуються напряму; довідники фільтрують факти строго в один бік (1 → *)."
            ),
            uaContextNote = "У корпоративному бюджетуванні план часто ведуть в Excel по місяцях і ЦФВ, а факт падає щодня з ERP. Спільні Dim_Date та Dim_CostCenter вирішують це без єдиного зв'язку Many-to-Many.",
            xpReward = 30,
            exerciseType = ExerciseTypes.SCENARIO_CHOICE,
            freeRecall = FreeRecallChallenge(
                question = "Як у Power BI зв'язати щоденний Fact_Sales та помісячний Fact_Budget без зв'язку Many-to-Many і двонапрямних фільтрів?",
                idealAnswer = "Створити спільні довідники (Dim_Date, Dim_Brand/Dim_Product) і провести однонапрямні зв'язки 1 → * від кожного довідника до обох таблиць фактів, а на графіку використовувати поля з довідників.",
                keyPoints = listOf(
                    "Спільний Dim_Date та спільні довідники категорій/брендів",
                    "Однонапрямні зв'язки 1 → * до обох фактів",
                    "Жодних прямих зв'язків між таблицями фактів"
                )
            ),
            visualSpec = VisualSpec(
                schemaVersion = 2,
                archetype = "pipeline_flow",
                title = "Схема «Зірка»: пульт від двох екранів",
                subtitle = "Факт по днях + Бюджет по місяцях без жодного конфлікту",
                fatigueDefaultStep = 2,
                steps = listOf(
                    VisualStep(
                        stepNo = 1,
                        label = "Сцена 1 · Плоска каша ❌",
                        caption = "Зліпили все в одну таблицю (38 колонок) або з'єднали Факт і План напряму (*:*). Модель важить 460 МБ, а фільтр по днях ламає Бюджет.",
                        metricBadge = "460 МБ · Конфлікт *:* ❌",
                        metricTone = "rose",
                        nodes = listOf(
                            VisualPipeNode("n1", "Fact_Sales (по днях + SKU)", "5M рядків", "amber", "прямий *:* (б'є суми!) →"),
                            VisualPipeNode("n2", "Fact_Budget (по місяцях + Бренд)", "Конфлікт гранул!", "rose", "двонапрямний Both →"),
                            VisualPipeNode("n3", "Звіт Power BI", "9 хв · криві цифри", "rose")
                        )
                    ),
                    VisualStep(
                        stepNo = 2,
                        label = "Сцена 2 · Один пульт (Зірка) ✅",
                        caption = "Ставимо зверху спільні довідники Dim_Date і Dim_Brand. Вони фільтрують ОБИДВІ таблиці строго вниз (1 → *), як пульт два телевізори.",
                        metricBadge = "95 МБ · 1 → * OK ✅",
                        metricTone = "emerald",
                        nodes = listOf(
                            VisualPipeNode("n1", "Пульт: Dim_Date + Dim_Brand (унікальні)", "Довідники (1)", "sky", "стрілка строго вниз 1 → * →"),
                            VisualPipeNode("n2", "Екран 1: Fact_Sales | Екран 2: Fact_Budget", "Факти (*)", "emerald", "чисте порівняння →"),
                            VisualPipeNode("n3", "DIVIDE([Факт], [План])", "Миттєво і точно ✅", "emerald")
                        )
                    )
                )
            )
        ),
        Lesson(
            id = "fin_005_margin_vs_markup",
            title = "Маржа і націнка: чому знижка 20% з'їдає половину прибутку",
            module = "Управлінський облік",
            wave = 1,
            orderIndex = 5,
            fatigueFriendly = true,
            cognitiveLoad = 2,
            prerequisites = emptyList(),
            tags = listOf("Маржа", "P&L", "Ціноутворення"),
            tldr = "Знижка віднімається з ціни, але на 100% б'є по прибутку. При маржі 40% знижка 20% ріже прибуток рівно вдвічі — щоб заробити ті самі гроші, треба продати у 2 рази більше.",
            plainExplanation = "Менеджери часто мислять націнкою: «Ми накрутили 67%, дамо клієнту знижку 20% — ще 47% лишиться». Це фатальна математична помилка. Маржа рахується від ціни продажу: (Ціна − Собівартість) / Ціна. Націнка — від собівартості: (Ціна − Собівартість) / Собівартість. Коли ти даєш знижку, собівартість не зменшується ні на гривню — вся знижка списується прямо з твоєї маржі.",
            numericExample = "Товар купуємо за 600 грн, продаємо за 1 000 грн.\n• Валовий прибуток: 400 грн.\n• Маржа (Gross Margin): 400 / 1 000 = 40%.\n• Націнка (Markup): 400 / 600 = 66,7%.\n\nДаємо знижку 20% → нова ціна 800 грн, собівартість все ще 600 грн.\n• Новий прибуток: 800 − 600 = 200 грн (упав на 50%!).\n• Щоб заробити попередні 400 грн, треба продати 2 одиниці замість 1 (+100% обсягу!).",
            codeSnippet = """-- Формула необхідного росту продажів після знижки:
Необхідний ріст обсягу (%) = Знижка / (Поточна маржа - Знижка)

-- Приклад для маржі 40% та знижки 20%:
0.20 / (0.40 - 0.20) = 1.00  -->  +100% до обсягу в штуках!""",
            codeLanguage = "Формула",
            aiAgentAudit = AiAgentAudit(
                mistakeTitle = "ШІ плутає маржу та націнку у формулах Excel / DAX",
                mistakeDescription = "У змішаних українсько-англійських запитах LLM часто ділить прибуток на собівартість, називаючи це «маржею», або рахує вплив знижки від виручки з ПДВ, занижуючи втрату прибутку.",
                redFlags = listOf(
                    "У формулі Margin % знаменником стоїть Cost (собівартість) замість Net Revenue",
                    "Знижку застосовано до ціни з ПДВ, а собівартість взята без ПДВ",
                    "Не пораховано точку беззбитковості по обсягу продажів після знижки"
                ),
                verificationPrompt = "Перевір формули маржі (Gross Margin %) та націнки (Markup %) у цьому розрахунку. Переконайся, що знаменник маржі — чиста виручка без ПДВ, і порахуй за формулою Знижка / (Маржа - Знижка), на скільки % мають зрости продажі в штуках, щоб не втратити валовий прибуток."
            ),
            scenarioQuestion = ScenarioQuestion(
                prompt = "Валова маржа категорії становить 30%. Відділ продажів хоче дати акційну знижку 10% і обіцяє, що обсяг продажів зросте на 25%. Чи заробить компанія більше валового прибутку?",
                options = listOf(
                    ScenarioOption(
                        id = "a",
                        text = "Так, адже +25% обсягу перекриває -10% знижки",
                        isCorrect = false,
                        feedback = "Знижка зменшує маржу з 30% до 20% (на третину). +25% обсягу замало, щоб перекрити втрату третини прибутку з кожної штуки."
                    ),
                    ScenarioOption(
                        id = "b",
                        text = "Ні, щоб хоча б вийти в нуль по прибутку, обсяг має зрости на 50%",
                        isCorrect = true,
                        feedback = "Точний розрахунок: 10% / (30% - 10%) = 0,50 (+50% обсягу). При рості лише на +25% компанія втратить гроші."
                    ),
                    ScenarioOption(
                        id = "c",
                        text = "Прибуток залишиться таким самим",
                        isCorrect = false,
                        feedback = "Перевіримо в цифрах: було 100 шт × 30 грн = 3 000 грн. Стало 125 шт × 20 грн = 2 500 грн (мінус 500 грн прибутку)."
                    )
                )
            ),
            eli5 = Eli5Block(
                analogyTitle = "Пиріг, де тісто не дешевшає",
                story = "Собівартість — це 600 грн, які ти вже віддав постачальнику. Твоя частка зверху — 400 грн. Коли клієнт просить знижку 200 грн, постачальник свою частку не зменшить — ти ріжеш усі 200 грн прямо зі свого шматка, втрачаючи половину прибутку.",
                oneRule = "Маржа завжди ділиться на ціну продажу, а необхідний ріст обсягу = Знижка / (Маржа − Знижка)."
            ),
            uaContextNote = "У ритейлі та дистрибуції України завжди очищай ціну продажу від 20% ПДВ та ретробонусів мереж (маркетингові договори 5–15%), інакше реальна чиста маржа виявиться нижчою за знижку.",
            xpReward = 25,
            exerciseType = ExerciseTypes.SCENARIO_CHOICE,
            freeRecall = FreeRecallChallenge(
                question = "У чому різниця формул маржі й націнки, і як швидко порахувати потрібний ріст продажів у штуках для компенсації знижки?",
                idealAnswer = "Маржа = (Ціна − Собівартість) / Ціна, Націнка = (Ціна − Собівартість) / Собівартість. Необхідний ріст обсягу = Знижка / (Поточна маржа − Знижка).",
                keyPoints = listOf(
                    "Маржа ділиться на чисту виручку (без ПДВ)",
                    "Націнка ділиться на собівартість",
                    "Формула компенсації знижки: Знижка / (Маржа − Знижка)"
                )
            ),
            visualSpec = VisualSpec(
                schemaVersion = 2,
                archetype = "bar_delta",
                title = "Чому знижка 20% з'їдає РІВНО ПОЛОВИНУ прибутку",
                subtitle = "Товар: закупка 600 грн, продаж 1 000 грн (Маржа 40%)",
                fatigueDefaultStep = 1,
                steps = listOf(
                    VisualStep(
                        stepNo = 1,
                        label = "Сцена 1 · Без знижки",
                        caption = "Продаємо за 1 000 грн. Постачальник забирає 600 грн (тісто пирога), нам лишається 400 грн маржі (= 40% від ціни).",
                        metricBadge = "Прибуток = 400 грн",
                        metricTone = "sky",
                        bars = listOf(
                            VisualBarItem("Ціна продажу (100%)", 1000f, 1000f, "1 000 грн", "sky", "Виручка"),
                            VisualBarItem("Собівартість постачальнику", 600f, 1000f, "600 грн", "muted", "Незмінна"),
                            VisualBarItem("Твій валовий прибуток", 400f, 1000f, "400 грн", "emerald", "Маржа 40%")
                        )
                    ),
                    VisualStep(
                        stepNo = 2,
                        label = "Сцена 2 · Дали знижку 20% ❌",
                        caption = "Ціна падає до 800 грн. Постачальнику ВСЕ ОДНО треба 600 грн! Усі −200 грн знижки відриваються від твого шматка: було 400, стало 200!",
                        metricBadge = "Прибуток ВПАВ НА −50% ❌",
                        metricTone = "rose",
                        bars = listOf(
                            VisualBarItem("Нова ціна (−20%)", 800f, 1000f, "800 грн", "amber", "Знижка 200₴"),
                            VisualBarItem("Собівартість (постачальнику)", 600f, 1000f, "600 грн", "muted", "Той самий чек"),
                            VisualBarItem("Твій новий прибуток", 200f, 1000f, "200 грн", "rose", "БУЛО 400 → 200!")
                        )
                    ),
                    VisualStep(
                        stepNo = 3,
                        label = "Сцена 3 · Скільки продати в нуль ✅",
                        caption = "Раніше 1 шт давала 400 грн, тепер 200 грн. Щоб лишитись при своїх 400 грн, треба продати ВДВІЧІ більше (+100%): 20% / (40% − 20%)!",
                        metricBadge = "Треба ×2 (+100% шт) ✅",
                        metricTone = "emerald",
                        bars = listOf(
                            VisualBarItem("1 шт зі знижкою", 200f, 400f, "200 грн", "amber", "−50% прибутку"),
                            VisualBarItem("2 шт зі знижкою (+100% обсягу)", 400f, 400f, "400 грн", "emerald", "ВИЙШЛИ В НУЛЬ ✅")
                        )
                    )
                )
            )
        )
    )

    val sampleImportJson: String = """[
  {
    "id": "dax_006_divide_vs_slash",
    "title": "DIVIDE проти слеша (/): як уникнути Infinity у звітах Power BI",
    "module": "Power BI",
    "wave": 2,
    "order_index": 6,
    "fatigue_friendly": true,
    "cognitive_load": 1,
    "prerequisites": ["pbi_004_star_schema"],
    "tags": ["DAX", "Power BI", "P&L"],
    "xp_reward": 30,
    "exercise_type": "scenario_choice",
    "tldr": "Завжди використовуй DIVIDE(a, b, 0) замість a / b — інакше ділення на нуль поламає картки й графіки значенням Infinity.",
    "plain_explanation": "Коли у новому регіоні ще немає продажів, знаменник дорівнює 0. Звичайний оператор '/' повертає Infinity, який спотворює візуали та експорт в Excel. Функція DIVIDE безпечно обробляє нулі та порожні значення (BLANK) і працює швидше за ручний IF.",
    "numeric_example": "План = 0 грн, Факт = 50 000 грн.\n• [Факт] / [План] -> Infinity (звіт виглядає зламаним).\n• DIVIDE([Факт], [План], BLANK()) -> чиста порожня клітинка.",
    "ua_context_note": "Коли вивантажуєш таблицю Power BI в Excel для фіндиректора, навіть одна клітинка Infinity ламає формули SUM/AVERAGE на всьому аркуші.",
    "eli5": {
      "analogy_title": "Запобіжник у щитку",
      "story": "Слеш '/' — це розетка без автомата: ділення на нуль вибиває весь звіт у Infinity. DIVIDE() — це запобіжник, який спокійно підставляє порожнє значення або 0.",
      "one_rule": "У DAX ніколи не пиши '/', завжди використовуй DIVIDE(чисельник, знаменник, BLANK())."
    },
    "visual_spec": {
      "schema_version": 3,
      "archetype": "actor_stage",
      "title": "Запобіжник DIVIDE() проти вибуху Infinity",
      "subtitle": "Коли по новому регіону План = 0, а Факт = 50 000",
      "fatigue_default_step": 1,
      "steps": [
        {
          "step_no": 1,
          "label": "Сцена 1 · Сирий слеш / ❌",
          "caption": "Оператор '/' ділить 50 000 на 0 і видає Infinity. Навіть одна така клітинка ламає SUM() при вивантаженні в Excel для CFO!",
          "metric_badge": "Excel SUM зламано ❌",
          "metric_tone": "rose",
          "actors": [
            { "id": "fact", "kind": "money", "label": "Факт філіалу", "value": "50 000 грн", "x": 0.18, "y": 0.32, "tone": "sky" },
            { "id": "plan", "kind": "alert", "label": "План (0!)", "value": "0 грн", "x": 0.18, "y": 0.72, "tone": "rose", "pulse": true },
            { "id": "boom", "kind": "alert", "label": "Звіт Excel", "value": "Infinity ❌", "x": 0.80, "y": 0.52, "tone": "rose", "pulse": true }
          ],
          "edges": [
            { "from_id": "fact", "to_id": "boom", "label": "÷ 0", "tone": "rose", "style": "blocked", "packet_count": 3 },
            { "from_id": "plan", "to_id": "boom", "label": "Ділення на 0!", "tone": "rose", "style": "blocked", "packet_count": 3 }
          ],
          "callouts": [
            { "text": "50 000 / 0 → Infinity ламає звіт!", "x": 0.5, "y": 0.08, "tone": "rose" }
          ]
        },
        {
          "step_no": 2,
          "label": "Сцена 2 · Запобіжник DIVIDE ✅",
          "caption": "DIVIDE([Факт], [План], BLANK()) спокійно ловить нуль у знаменнику і ставить акуратну порожню клітинку без сміття.",
          "metric_badge": "Чистий звіт ✅",
          "metric_tone": "emerald",
          "actors": [
            { "id": "fact", "kind": "money", "label": "Факт / План", "value": "50k ÷ 0", "x": 0.18, "y": 0.52, "tone": "sky" },
            { "id": "fuse", "kind": "filter", "label": "DIVIDE(..., BLANK)", "value": "Запобіжник", "x": 0.50, "y": 0.52, "tone": "emerald" },
            { "id": "clean", "kind": "shield", "label": "Звіт CFO", "value": "— (BLANK) ✅", "x": 0.82, "y": 0.52, "tone": "emerald", "pulse": true }
          ],
          "edges": [
            { "from_id": "fact", "to_id": "fuse", "tone": "sky", "style": "flow", "packet_count": 2 },
            { "from_id": "fuse", "to_id": "clean", "tone": "emerald", "style": "flow", "packet_count": 2 }
          ],
          "callouts": [
            { "text": "DIVIDE() безпечно обробляє 0 ✅", "x": 0.5, "y": 0.08, "tone": "emerald" }
          ]
        }
      ]
    },
    "code_snippet": "Маржа % = DIVIDE([Валовий прибуток], [Виручка], 0)",
    "code_language": "DAX",
    "ai_agent_audit": {
      "mistake_title": "ШІ пише ділення через '/' або громіздкий IF(x=0, 0, ...)",
      "mistake_description": "Модель часто генерує сирий слеш у мірах маржі чи виконання плану. На тестових даних усе працює, але в проді на новому SKU вилітає Infinity.",
      "red_flags": [
        "У мірах DAX використано символ '/' між двома мірами",
        "Не задано запасне значення (alternateResult) для ділення на нуль"
      ],
      "verification_prompt": "Перевір усі міри DAX на ділення через '/'. Заміни на безпечний DIVIDE() із коректним третім аргументом (BLANK() або 0) залежно від бізнес-логіки."
    },
    "scenario_question": {
      "prompt": "Який варіант формули найкраще підходить для розрахунку відсотка виконання плану в Power BI?",
      "options": [
        {
          "id": "a",
          "text": "[Факт] / [План]",
          "is_correct": false,
          "feedback": "Якщо план по товару не заданий (0), отримаєш Infinity."
        },
        {
          "id": "b",
          "text": "DIVIDE([Факт], [План], BLANK())",
          "is_correct": true,
          "feedback": "Правильно! DIVIDE безпечно ігнорує ділення на нуль і не засмічує таблицю нулями там, де плану не було."
        }
      ]
    }
  }
]"""
}
