package com.example.data.sandbox

data class SandboxDatasetSpec(
    val id: String,
    val title: String,
    val description: String,
    val schemaSummary: String,
    val quickColumns: List<String>,
    val setupStatements: List<String>
)

object SqlSandboxDatasets {

    const val DATASET_UA_1C_SALES = "ua_1c_sales"
    const val DATASET_ORDERS_PAYMENTS_NULL = "orders_payments_null"
    const val DATASET_INVENTORY_FIFO = "inventory_fifo"
    const val DATASET_WINDOW_DUPLICATE_DATES = "window_duplicate_dates"

    val allDatasets: List<SandboxDatasetSpec> = listOf(
        SandboxDatasetSpec(
            id = DATASET_UA_1C_SALES,
            title = "1С/BAS Реалізація + ТОВ/ФОП + Оплати",
            description = "Реальна структура _Document142 зі зміщенням +2000 років ('4026-10-...'), чернетками, видаленими документами, внутрішнім ФОПом та частковими оплатами.",
            schemaSummary = "_YearOffset(Offset), _Document142(_IDRRef, _Date_Time, _Marked, _Posted, client_edrpou, gross_uah), dim_counterparties(edrpou, name, is_intercompany), payments(pay_id, doc_id, paid_uah)",
            quickColumns = listOf(
                "_Document142", "_IDRRef", "_Date_Time", "_Marked", "_Posted",
                "client_edrpou", "gross_uah", "dim_counterparties", "is_intercompany",
                "payments", "paid_uah", "date(_Date_Time, '-2000 years')"
            ),
            setupStatements = listOf(
                "CREATE TABLE _YearOffset (Offset INTEGER NOT NULL);",
                "INSERT INTO _YearOffset (Offset) VALUES (2000);",
                """
                CREATE TABLE dim_counterparties (
                    edrpou TEXT PRIMARY KEY,
                    name TEXT NOT NULL,
                    is_intercompany INTEGER NOT NULL
                );
                """.trimIndent(),
                "INSERT INTO dim_counterparties VALUES ('00131564', 'ТОВ Альфа-Ритейл', 0);",
                "INSERT INTO dim_counterparties VALUES ('00412890', 'ТОВ Бета-Логістика', 0);",
                "INSERT INTO dim_counterparties VALUES ('31884422', 'ФОП Власний (Група)', 1);",
                "INSERT INTO dim_counterparties VALUES ('40912011', 'ТОВ Гамма-Дистрибуція', 0);",
                """
                CREATE TABLE _Document142 (
                    _IDRRef TEXT PRIMARY KEY,
                    _Date_Time TEXT NOT NULL,
                    _Marked INTEGER NOT NULL,
                    _Posted INTEGER NOT NULL,
                    client_edrpou TEXT NOT NULL,
                    gross_uah REAL NOT NULL
                );
                """.trimIndent(),
                // Clean posted external doc on 2026-10-05: 1 200 000 gross -> 1 000 000 net (excl. 20% VAT = 1/6)
                "INSERT INTO _Document142 VALUES ('DOC_801', '4026-10-05', 0, 1, '00131564', 1200000.0);",
                // Clean posted external doc on 2026-10-12: 600 000 gross -> 500 000 net
                "INSERT INTO _Document142 VALUES ('DOC_802', '4026-10-12', 0, 1, '00412890', 600000.0);",
                // Marked for deletion (_Marked = 1) -> must be excluded!
                "INSERT INTO _Document142 VALUES ('DOC_803', '4026-10-05', 1, 1, '00131564', 1100000.0);",
                // Unposted draft (_Posted = 0) -> must be excluded!
                "INSERT INTO _Document142 VALUES ('DOC_804', '4026-10-05', 0, 0, '40912011', 600000.0);",
                // Intercompany TOV -> FOP sale (is_intercompany = 1) -> must be eliminated!
                "INSERT INTO _Document142 VALUES ('DOC_805', '4026-10-05', 0, 1, '31884422', 900000.0);",
                // Clean posted external doc on 2026-10-20: 360 000 gross -> 300 000 net
                "INSERT INTO _Document142 VALUES ('DOC_806', '4026-10-20', 0, 1, '40912011', 360000.0);",
                """
                CREATE TABLE payments (
                    pay_id INTEGER PRIMARY KEY,
                    doc_id TEXT NOT NULL,
                    paid_uah REAL NOT NULL
                );
                """.trimIndent(),
                // Partial payments for DOC_801 -> triggers LEFT JOIN fan-out if not aggregated in CTE!
                "INSERT INTO payments VALUES (1, 'DOC_801', 700000.0);",
                "INSERT INTO payments VALUES (2, 'DOC_801', 500000.0);",
                // Single partial payment for DOC_802
                "INSERT INTO payments VALUES (3, 'DOC_802', 400000.0);"
                // DOC_806 is unpaid yet (tests LEFT JOIN vs INNER JOIN)
            )
        ),
        SandboxDatasetSpec(
            id = DATASET_ORDERS_PAYMENTS_NULL,
            title = "Замовлення, часткові оплати та пастка NULL",
            description = "Класичний кейс fan-out при LEFT JOIN (2 оплати по #101) та тихого зникнення замовлення #102 зі статусом NULL при status <> 'CANCELLED'.",
            schemaSummary = "orders(order_id, client_name, order_amount, status), payments(pay_id, order_id, paid_amount)",
            quickColumns = listOf(
                "orders", "payments", "order_id", "client_name", "order_amount",
                "status", "paid_amount", "COALESCE(status, '')", "GROUP BY"
            ),
            setupStatements = listOf(
                """
                CREATE TABLE orders (
                    order_id INTEGER PRIMARY KEY,
                    client_name TEXT NOT NULL,
                    order_amount REAL NOT NULL,
                    status TEXT
                );
                """.trimIndent(),
                "INSERT INTO orders VALUES (101, 'ТОВ Альфа', 100000.0, 'PAID');",
                "INSERT INTO orders VALUES (102, 'ФОП Бойко', 50000.0, NULL);",
                "INSERT INTO orders VALUES (103, 'ТОВ Омега', 30000.0, 'CANCELLED');",
                """
                CREATE TABLE payments (
                    pay_id INTEGER PRIMARY KEY,
                    order_id INTEGER NOT NULL,
                    paid_amount REAL NOT NULL
                );
                """.trimIndent(),
                "INSERT INTO payments VALUES (1, 101, 60000.0);",
                "INSERT INTO payments VALUES (2, 101, 40000.0);"
            )
        ),
        SandboxDatasetSpec(
            id = DATASET_INVENTORY_FIFO,
            title = "Запаси: FIFO проти Середньозваженої (Інфляція)",
            description = "2 партії закупівлі (100 шт. по 400 грн та 100 шт. по 500 грн) і реалізація 120 шт. по 650 грн для перевірки паперового інфляційного прибутку.",
            schemaSummary = "receipts(batch_id, receipt_date, qty, unit_cost), sales(sale_id, sale_date, qty, unit_price)",
            quickColumns = listOf(
                "receipts", "sales", "batch_id", "qty", "unit_cost", "unit_price",
                "SUM(qty * unit_cost)", "ROUND("
            ),
            setupStatements = listOf(
                """
                CREATE TABLE receipts (
                    batch_id INTEGER PRIMARY KEY,
                    receipt_date TEXT NOT NULL,
                    qty INTEGER NOT NULL,
                    unit_cost REAL NOT NULL
                );
                """.trimIndent(),
                "INSERT INTO receipts VALUES (1, '2026-09-01', 100, 400.0);",
                "INSERT INTO receipts VALUES (2, '2026-09-15', 100, 500.0);",
                """
                CREATE TABLE sales (
                    sale_id INTEGER PRIMARY KEY,
                    sale_date TEXT NOT NULL,
                    qty INTEGER NOT NULL,
                    unit_price REAL NOT NULL
                );
                """.trimIndent(),
                "INSERT INTO sales VALUES (1, '2026-09-25', 120, 650.0);"
            )
        ),
        SandboxDatasetSpec(
            id = DATASET_WINDOW_DUPLICATE_DATES,
            title = "Віконні функції: Однакові дати + Повторні платежі (Хвиля 2)",
            description = "Банківська виписка з двома платежами в один день ('2026-11-05') для живої перевірки різниці RANGE vs ROWS BETWEEN UNBOUNDED PRECEDING AND CURRENT ROW, ROW_NUMBER() та LAG().",
            schemaSummary = "bank_ledger(txn_id, txn_date, client_name, amount_uah)",
            quickColumns = listOf(
                "bank_ledger", "txn_id", "txn_date", "client_name", "amount_uah",
                "ROWS BETWEEN UNBOUNDED PRECEDING AND CURRENT ROW",
                "ROW_NUMBER() OVER (", "LAG(amount_uah) OVER ("
            ),
            setupStatements = listOf(
                """
                CREATE TABLE bank_ledger (
                    txn_id INTEGER PRIMARY KEY,
                    txn_date TEXT NOT NULL,
                    client_name TEXT NOT NULL,
                    amount_uah REAL NOT NULL
                );
                """.trimIndent(),
                "INSERT INTO bank_ledger VALUES (1, '2026-11-01', 'ТОВ Альфа', 100000.0);",
                "INSERT INTO bank_ledger VALUES (2, '2026-11-05', 'ТОВ Бета', 150000.0);",
                "INSERT INTO bank_ledger VALUES (3, '2026-11-05', 'ФОП Коваль', 250000.0);",
                "INSERT INTO bank_ledger VALUES (4, '2026-11-10', 'ТОВ Альфа', 300000.0);"
            )
        )
    )

    fun findById(datasetId: String): SandboxDatasetSpec {
        return allDatasets.firstOrNull { it.id.equals(datasetId.trim(), ignoreCase = true) }
            ?: allDatasets.first()
    }
}
