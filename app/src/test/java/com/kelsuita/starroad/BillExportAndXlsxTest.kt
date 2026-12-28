package com.kelsuita.starroad

import com.kelsuita.starroad.data.db.AccountEntity
import com.kelsuita.starroad.data.db.CurrencyEntity
import com.kelsuita.starroad.data.db.DetailEntity
import com.kelsuita.starroad.domain.DetailImageCodec
import com.kelsuita.starroad.sync.bill.BillExportWriter
import com.kelsuita.starroad.sync.bill.ExternalBillImporter
import com.kelsuita.starroad.sync.bill.XlsxReader
import org.junit.Assert.assertEquals
import org.junit.Assert.assertTrue
import org.junit.Test

class BillExportAndXlsxTest {
    @Test
    fun xlsxRoundTripPreservesRows() {
        val rows = listOf(
            listOf("日期", "类型", "小类", "金额", "币种", "账户", "备注"),
            listOf("2026-01-02 08:30:00", "支出", "早餐 & 咖啡", "12.50", "CNY", "现金", "<test> \"quote\""),
            listOf("2026-01-03 09:00:00", "收入", "工资", "1000.00", "CNY", "招行", ""),
        )
        val xlsx = BillExportWriter.writeXlsx(rows)
        val parsed = XlsxReader.readFirstSheetRows(xlsx)
        assertEquals(rows, parsed)
    }

    @Test
    fun exportedCsvAndXlsxParseIntoBillRecordsWithCurrency() {
        val currencies = mapOf(
            0 to CurrencyEntity(id = 0, code = "CNY", name = "CNY", rate = 1.0),
            1 to CurrencyEntity(id = 1, code = "USD", name = "USD", rate = 7.2),
        )
        val details = listOf(
            DetailEntity(
                id = 1,
                bookId = 1,
                timeMs = java.time.LocalDateTime.of(2026, 3, 1, 10, 0)
                    .atZone(java.time.ZoneId.systemDefault()).toInstant().toEpochMilli(),
                detailType = 0,
                amountCents = 1250,
                currencyId = 0,
                currencyAmountCents = 1250,
                baseCurrencyId = 0,
                bigTypeName = "餐饮",
                smallTypeName = "早餐",
                accountId = 10,
                remark = "豆浆,油条",
            ),
            DetailEntity(
                id = 2,
                bookId = 1,
                timeMs = java.time.LocalDateTime.of(2026, 3, 2, 12, 0)
                    .atZone(java.time.ZoneId.systemDefault()).toInstant().toEpochMilli(),
                detailType = 1,
                amountCents = 720,
                currencyId = 1,
                currencyAmountCents = 100,
                baseCurrencyId = 0,
                bigTypeName = "收入",
                smallTypeName = "退款返款",
                accountId = 10,
                remark = "USD income",
            ),
            DetailEntity(
                id = 3,
                bookId = 1,
                timeMs = java.time.LocalDateTime.of(2026, 3, 3, 12, 0)
                    .atZone(java.time.ZoneId.systemDefault()).toInstant().toEpochMilli(),
                detailType = 2,
                amountCents = 500,
                currencyId = 0,
                currencyAmountCents = 500,
                baseCurrencyId = 0,
                smallTypeName = "账户互转",
                accountId = 10,
                account2Id = 11,
            ),
        )
        val rows = BillExportWriter.buildRows(
            details = details,
            bookNames = mapOf(1L to "默认账本"),
            accountNames = mapOf(10L to "现金", 11L to "银行卡"),
            currencies = currencies,
        )
        val csvText = String(BillExportWriter.writeCsv(rows), Charsets.UTF_8).removePrefix("\uFEFF")
        val fromCsv = ExternalBillImporter.parseCsv(csvText)
        assertEquals(2, fromCsv.records.size)
        assertEquals(1, fromCsv.skippedRows)
        assertEquals("CNY", fromCsv.records[1].currencyCode)
        assertEquals("USD", fromCsv.records[0].currencyCode)
        assertEquals(100L, fromCsv.records[0].amountCents)
        assertEquals(1250L, fromCsv.records[1].amountCents)

        val fromXlsx = ExternalBillImporter.parseXlsx(BillExportWriter.writeXlsx(rows))
        assertEquals(2, fromXlsx.records.size)
        assertEquals("USD", fromXlsx.records[0].currencyCode)
        assertEquals(1250L, fromXlsx.records[1].amountCents)
        assertTrue(fromXlsx.records[1].categoryName.contains("早餐"))
    }

    @Test
    fun detailImageCodecHandlesJsonAndCommaFormats() {
        assertEquals(listOf("/storage/a.jpg", "b.png"), DetailImageCodec.parse("""{"s":["/storage/a.jpg","b.png"]}"""))
        assertEquals(listOf("bill_images/a.jpg", "bill_images/b.jpg"), DetailImageCodec.parse("bill_images/a.jpg,bill_images/b.jpg"))
        assertTrue(DetailImageCodec.parse("").isEmpty())
        assertEquals("a,b", DetailImageCodec.encode(listOf("a", "b")))
    }
}
