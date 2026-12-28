package top.dingfengbo.mylibrary.data.model

import kotlinx.serialization.json.Json
import kotlinx.serialization.json.JsonArray
import kotlinx.serialization.json.JsonObject
import kotlinx.serialization.json.jsonObject
import kotlinx.serialization.json.jsonPrimitive
import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertNotNull
import org.junit.Assert.assertNull
import org.junit.Assert.assertTrue
import org.junit.Test

class AssistantModelsTest {

    private fun obj(text: String): JsonObject = Json.parseToJsonElement(text).jsonObject

    @Test
    fun `parseAssistantDraft reads fields, sources, existing and diff`() {
        val draft =
            parseAssistantDraft(
                obj(
                    """
                    {
                      "action": "update_book",
                      "book_id": 42,
                      "isbn": "9787506365437",
                      "fields": {"title_cn": "沙陀往事", "author_names": ["张三", "李四"]},
                      "current": {"title_cn": "沙陀往事旧版", "pages": 300},
                      "sources": {"title_cn": "douban", "author_names": "user"},
                      "missing": ["publisher_name"],
                      "conflicts": {"pages": {"douban": 300, "dangdang": 320}},
                      "existing": {"book_id": 42, "title_cn": "沙陀往事旧版"},
                      "diff": [{"field": "title_cn", "current": "沙陀往事旧版", "value": "沙陀往事"}],
                      "lookup_failed": true,
                      "message": "请确认修改"
                    }
                    """
                )
            )

        assertTrue(draft.isUpdate)
        assertEquals(42, draft.bookId)
        assertEquals("9787506365437", draft.isbn)
        assertEquals("沙陀往事", draft.displayTitle)
        assertEquals("沙陀往事", draft.fieldText("title_cn"))
        assertEquals("张三、李四", draft.fieldText("author_names"))
        assertEquals("douban", draft.sources["title_cn"])
        assertEquals(listOf("publisher_name"), draft.missing)
        assertEquals(listOf("pages"), draft.conflicts)
        assertEquals(42, draft.existing?.bookId)
        assertEquals("沙陀往事旧版", draft.existing?.displayTitle)
        assertEquals(1, draft.diff.size)
        assertEquals("沙陀往事旧版", draft.diff.first().current)
        assertEquals("沙陀往事", draft.diff.first().value)
        assertTrue(draft.lookupFailed)
        assertEquals("请确认修改", draft.message)
        assertTrue(draft.canCommit)
        assertEquals("沙陀往事", draft.fieldInputValue("title_cn"))
        assertEquals("300", draft.fieldInputValue("pages"))
    }

    @Test
    fun `create draft canCommit only when a title is present`() {
        val draft =
            parseAssistantDraft(
                obj("""{"action":"create_book","isbn":"9787506365437","fields":{"author_names":["张三"]}}""")
            )

        assertFalse(draft.isUpdate)
        assertFalse(draft.hasTitle)
        assertFalse(draft.canCommit)
        assertEquals("9787506365437", draft.displayTitle)
    }

    @Test
    fun `editField splits authors, drops empty fields and recomputes missing and diff`() {
        val draft =
            parseAssistantDraft(
                obj(
                    """
                    {
                      "action": "create_book",
                      "isbn": "9787506365437",
                      "fields": {"title_cn": "沙陀往事", "author_names": ["张三"]},
                      "current": {},
                      "missing": ["isbn", "publisher_name"],
                      "custom": "kept"
                    }
                    """
                )
            )

        val withAuthors = draft.editField("author_names", "甲、乙/丙,丁")
        assertEquals(
            listOf("甲", "乙", "丙", "丁"),
            (withAuthors.raw["fields"]!!.jsonObject["author_names"] as JsonArray).map {
                it.jsonPrimitive.content
            },
        )
        assertEquals("甲、乙、丙、丁", withAuthors.fieldText("author_names"))
        assertEquals(listOf("isbn", "publisher_name"), withAuthors.missing)
        assertEquals("kept", withAuthors.raw["custom"]?.jsonPrimitive?.content)

        val withIsbn = withAuthors.editField("isbn", "9787506365437")
        assertEquals(listOf("publisher_name"), withIsbn.missing)
        val isbnDiff = withIsbn.diff.first { it.field == "isbn" }
        assertEquals("", isbnDiff.current)
        assertEquals("9787506365437", isbnDiff.value)

        val clearedTitle = withIsbn.editField("title_cn", "")
        assertNull(clearedTitle.fields["title_cn"])
        assertTrue(clearedTitle.missing.contains("title_cn"))
        assertFalse(clearedTitle.canCommit)

        val clearedAuthors = withIsbn.editField("author_names", " 、 ")
        assertNull(clearedAuthors.fields["author_names"])
        assertTrue(clearedAuthors.missing.contains("author_names"))
    }

    @Test
    fun `update draft edit keeps current values in diff`() {
        val draft =
            parseAssistantDraft(
                obj(
                    """
                    {
                      "action": "update_book",
                      "book_id": 7,
                      "current": {"title_cn": "旧名", "pages": 200},
                      "fields": {"pages": 300},
                      "missing": [],
                      "diff": [{"field": "pages", "current": 200, "value": 300}]
                    }
                    """
                )
            )

        assertEquals("旧名", draft.fieldInputValue("title_cn"))
        assertEquals("300", draft.fieldInputValue("pages"))

        val edited = draft.editField("pages", "200")
        val row = edited.diff.first { it.field == "pages" }
        assertEquals("200", row.current)
        assertEquals("200", row.value)
        assertEquals("旧名", edited.fieldInputValue("title_cn"))
    }

    @Test
    fun `parseStatsTable reads columns and stringifies numeric cells`() {
        val table =
            parseStatsTable(
                obj("""{"table":{"columns":["分类","数量"],"rows":[["唐史","3"],["宋史",2]]}}""")
            )

        assertNotNull(table)
        assertEquals(listOf("分类", "数量"), table!!.columns)
        assertEquals(listOf(listOf("唐史", "3"), listOf("宋史", "2")), table.rows)
        assertNull(parseStatsTable(null))
        assertNull(parseStatsTable(obj("{}")))
        assertNull(parseStatsTable(obj("""{"table":{"columns":[],"rows":[]}}""")))
    }

    @Test
    fun `looksLikeAction mirrors the web routing rules`() {
        assertTrue(looksLikeAction("录入 9787506365437", null))
        assertTrue(looksLikeAction("添加《沙陀往事》", null))
        assertTrue(looksLikeAction("把这本书加入书库", null))
        assertTrue(looksLikeAction("修改一下《沙陀往事》", null))
        assertTrue(looksLikeAction("更新 万历十五年", null))
        assertTrue(looksLikeAction("改成张三", 5))
        assertTrue(looksLikeAction("补全省略信息", 5))

        assertFalse(looksLikeAction("有哪些讲唐史的书", null))
        assertFalse(looksLikeAction("介绍一下《沙陀往事》", null))
        assertFalse(looksLikeAction("这本书讲了什么", null))
        assertFalse(looksLikeAction("讲了什么", 5))
    }
}
