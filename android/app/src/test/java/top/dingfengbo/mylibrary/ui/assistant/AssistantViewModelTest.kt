package top.dingfengbo.mylibrary.ui.assistant

import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.test.advanceUntilIdle
import kotlinx.coroutines.test.runTest
import kotlinx.coroutines.withContext
import kotlinx.serialization.json.Json
import kotlinx.serialization.json.JsonNull
import kotlinx.serialization.json.JsonObject
import kotlinx.serialization.json.jsonArray
import kotlinx.serialization.json.jsonObject
import kotlinx.serialization.json.jsonPrimitive
import okhttp3.OkHttpClient
import okhttp3.mockwebserver.MockResponse
import okhttp3.mockwebserver.MockWebServer
import org.junit.After
import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertNotNull
import org.junit.Assert.assertNull
import org.junit.Assert.assertTrue
import org.junit.Before
import org.junit.Rule
import org.junit.Test
import top.dingfengbo.mylibrary.MainDispatcherRule
import top.dingfengbo.mylibrary.R
import top.dingfengbo.mylibrary.api.infrastructure.ApiClient
import top.dingfengbo.mylibrary.data.AssistantRepository
import top.dingfengbo.mylibrary.data.LibraryEvents
import top.dingfengbo.mylibrary.data.model.AssistantMessage
import top.dingfengbo.mylibrary.data.model.AssistantPageContext
import top.dingfengbo.mylibrary.data.model.AssistantRole
import top.dingfengbo.mylibrary.data.model.LocalizedText
import top.dingfengbo.mylibrary.data.model.RagTurnDto
import top.dingfengbo.mylibrary.data.net.AssistantService
import top.dingfengbo.mylibrary.data.net.apiConverterFactories

class AssistantViewModelTest {
    @get:Rule
    val mainDispatcherRule = MainDispatcherRule()

    private lateinit var server: MockWebServer

    @Before
    fun setUp() {
        server = MockWebServer()
        server.start()
    }

    @After
    fun tearDown() {
        server.shutdown()
    }

    private fun viewModel(
        events: LibraryEvents = LibraryEvents(),
        pageContext: AssistantPageContext? = null,
    ): AssistantViewModel {
        val client =
            ApiClient(
                baseUrl = server.url("/").toString(),
                okHttpClientBuilder = OkHttpClient.Builder(),
                converterFactories = apiConverterFactories,
            )
        return AssistantViewModel(
            repository = AssistantRepository(client.createService(AssistantService::class.java)),
            libraryEvents = events,
            pageContext = pageContext,
        )
    }

    private fun json(body: String, code: Int = 200) {
        server.enqueue(
            MockResponse()
                .setResponseCode(code)
                .setHeader("Content-Type", "application/json")
                .setBody(body)
        )
    }

    private suspend fun kotlinx.coroutines.test.TestScope.awaitState(
        viewModel: AssistantViewModel,
        predicate: (AssistantUiState) -> Boolean,
    ) {
        repeat(300) {
            advanceUntilIdle()
            if (predicate(viewModel.ui.value)) return
            withContext(Dispatchers.IO) { Thread.sleep(25) }
        }
        error("state never satisfied, last was ${viewModel.ui.value}")
    }

    private fun takeJsonRequest(): Pair<String, JsonObject> {
        val request = server.takeRequest()
        val body = Json.parseToJsonElement(request.body.readUtf8()).jsonObject
        return request.path.orEmpty() to body
    }

    private val createDraft =
        """
        {
          "action": "create_book",
          "isbn": "9787506365437",
          "fields": {"title_cn": "沙陀往事", "author_names": ["张三"], "publisher_name": "某出版社"},
          "current": {},
          "sources": {"title_cn": "douban"},
          "missing": [],
          "conflicts": {},
          "diff": [],
          "lookup_failed": false
        }
        """.trimIndent()

    @Test
    fun `rag answer maps books, rewritten query and stats table`() =
        runTest(mainDispatcherRule.dispatcher) {
            json(
                """
                {
                  "query": "沙陀往事讲了什么",
                  "answer": "这本书讲了沙陀的历史。",
                  "sources": [{"book_id":1,"title":"Old","title_cn":"沙陀往事","authors":["张三"],"thumb_image":"/c/1.jpg"}],
                  "no_answer": false,
                  "rewritten_query": "沙陀往事 内容",
                  "more": [],
                  "has_more": true,
                  "reason": "",
                  "stats": {"table":{"columns":["分类","数量"],"rows":[["唐史","2"]]}}
                }
                """
            )
            val events = LibraryEvents()
            val vm = viewModel(events)

            vm.onInputChange("沙陀往事讲了什么")
            vm.submit()
            awaitState(vm) { it.messages.size == 2 && !it.loading }

            val (path, body) = takeJsonRequest()
            assertEquals("/api/rag/answer", path)
            assertEquals("沙陀往事讲了什么", body["query"]?.jsonPrimitive?.content)
            assertEquals("5", body["top_k"].toString())
            assertEquals(0, events.revision.value)

            val state = vm.ui.value
            assertEquals(AssistantRole.User, state.messages[0].role)
            assertEquals("沙陀往事讲了什么", state.messages[0].text)
            val answer = state.messages[1]
            assertEquals(AssistantRole.Assistant, answer.role)
            assertEquals("这本书讲了沙陀的历史。", answer.text)
            assertEquals("沙陀往事", answer.books.single().displayTitle)
            assertEquals("沙陀往事 内容", answer.rewritten)
            assertTrue(answer.hasMore)
            assertFalse(answer.focused)
            assertEquals(listOf(listOf("唐史", "2")), answer.statsTable?.rows)
        }

    @Test
    fun `action-like query creates a draft and opens the sheet`() =
        runTest(mainDispatcherRule.dispatcher) {
            json(
                """
                {
                  "intent": "create_book",
                  "draft": $createDraft,
                  "candidates": [],
                  "message": "已生成草稿，请确认。"
                }
                """
            )
            val vm = viewModel()

            vm.onInputChange("录入 9787506365437")
            vm.submit()
            awaitState(vm) { it.draft != null && !it.loading }

            val (path, body) = takeJsonRequest()
            assertEquals("/api/assistant/actions", path)
            assertEquals("录入 9787506365437", body["message"]?.jsonPrimitive?.content)
            assertTrue(
                "no quoted book means no focus_book_id",
                body["focus_book_id"] == null || body["focus_book_id"] is JsonNull,
            )

            val state = vm.ui.value
            assertEquals("沙陀往事", state.draft?.displayTitle)
            assertTrue(state.draftSheetOpen)
            assertEquals(AssistantRole.User, state.messages[0].role)
            assertEquals("录入 9787506365437", state.messages[0].text)
            assertTrue(state.messages[0].action)
            assertEquals("已生成草稿，请确认。", state.messages[1].text)
        }

    @Test
    fun `a draft routes every follow-up to actions as revise_draft`() =
        runTest(mainDispatcherRule.dispatcher) {
            json("""{"intent":"create_book","draft":$createDraft,"candidates":[],"message":""}""")
            json(
                """
                {
                  "intent": "revise_draft",
                  "draft": {
                    "action": "create_book",
                    "isbn": "9787506365437",
                    "fields": {"title_cn": "沙陀往事", "author_names": ["李四"]},
                    "current": {},
                    "missing": [],
                    "conflicts": {},
                    "diff": []
                  },
                  "candidates": [],
                  "message": ""
                }
                """
            )
            val vm = viewModel()

            vm.onInputChange("录入 9787506365437")
            vm.submit()
            awaitState(vm) { it.draft != null && !it.loading }
            takeJsonRequest()

            vm.onInputChange("改成李四")
            vm.submit()
            awaitState(vm) { it.messages.size == 3 && !it.loading }

            val (path, body) = takeJsonRequest()
            assertEquals("/api/assistant/actions", path)
            assertEquals("改成李四", body["message"]?.jsonPrimitive?.content)
            assertEquals("9787506365437", body["draft"]?.jsonObject?.get("isbn")?.jsonPrimitive?.content)

            val state = vm.ui.value
            assertEquals("李四", state.draft?.fieldText("author_names"))
            val notice = state.messages.last()
            assertEquals(R.string.assistant_draft_updated, notice.localText?.res)
            assertTrue(notice.action)
            assertTrue(state.messages[1].action)
        }

    @Test
    fun `batch drafts are confirmed one by one and bump the library`() =
        runTest(mainDispatcherRule.dispatcher) {
            val draft2 =
                """
                {
                  "action": "create_book",
                  "isbn": "9787506365438",
                  "fields": {"title_cn": "第二本", "author_names": ["王五"]},
                  "current": {},
                  "missing": [],
                  "conflicts": {},
                  "diff": []
                }
                """.trimIndent()
            json(
                """
                {
                  "intent": "create_book",
                  "drafts": [$createDraft, $draft2],
                  "candidates": [],
                  "message": ""
                }
                """
            )
            val events = LibraryEvents()
            val vm = viewModel(events)

            vm.onInputChange("录入 9787506365437 9787506365438")
            vm.submit()
            awaitState(vm) { it.draft != null && !it.loading }

            val state = vm.ui.value
            assertEquals("9787506365437", state.draft?.isbn)
            assertEquals(listOf("9787506365438"), state.draftQueue.map { it.isbn })
            val batchNotice =
                state.messages.first { it.localText?.res == R.string.assistant_batch_drafts }
            assertEquals(listOf(2), batchNotice.localText?.args)
            takeJsonRequest()

            json("""{"status":"created","book_id":11}""")
            vm.commitDraft()
            awaitState(vm) { it.draft?.isbn == "9787506365438" && !it.committing }

            val (path, body) = takeJsonRequest()
            assertEquals("/api/assistant/commit", path)
            assertEquals("9787506365437", body["draft"]?.jsonObject?.get("isbn")?.jsonPrimitive?.content)
            assertNull(body["duplicate_choice"])

            val after = vm.ui.value
            assertTrue(after.draftQueue.isEmpty())
            assertTrue(after.draftSheetOpen)
            assertEquals(1, events.revision.value)
            val created = after.messages.first { it.localText?.res == R.string.assistant_book_created }
            assertEquals(listOf<Any>("沙陀往事"), created.localText?.args)
            val progress = after.messages.last()
            assertEquals(R.string.assistant_batch_progress, progress.localText?.res)
            assertEquals(listOf<Any>("沙陀往事", 1), progress.localText?.args)
        }

    @Test
    fun `page context is sent only with the first question`() =
        runTest(mainDispatcherRule.dispatcher) {
            json(
                """{"query":"讲了什么","answer":"第一答","sources":[],"more":[],"no_answer":false,"has_more":false,"rewritten_query":"","reason":""}"""
            )
            json(
                """{"query":"作者是谁","answer":"第二答","sources":[],"more":[],"no_answer":false,"has_more":false,"rewritten_query":"","reason":""}"""
            )
            val vm = viewModel(pageContext = AssistantPageContext("book", 5))
            assertTrue(vm.ui.value.pageContextPending)

            vm.onInputChange("讲了什么")
            vm.submit()
            awaitState(vm) { it.messages.size == 2 && !it.loading }
            assertFalse(vm.ui.value.pageContextPending)
            val (firstPath, firstBody) = takeJsonRequest()
            assertEquals("/api/rag/answer", firstPath)
            val context = firstBody["page_context"]?.jsonObject
            assertEquals("book", context?.get("kind")?.jsonPrimitive?.content)
            assertEquals("5", context?.get("id").toString())

            vm.onInputChange("作者是谁")
            vm.submit()
            awaitState(vm) { it.messages.size == 4 && !it.loading }
            val (_, secondBody) = takeJsonRequest()
            val secondContext = secondBody["page_context"]
            assertTrue(
                "second question must not carry page_context",
                secondContext == null || secondContext is JsonNull,
            )
        }

    @Test
    fun `new page context resets the first-question window`() =
        runTest(mainDispatcherRule.dispatcher) {
            json(
                """{"query":"作者是谁","answer":"第一答","sources":[],"more":[],"no_answer":false,"has_more":false,"rewritten_query":"","reason":""}"""
            )
            json(
                """{"query":"讲了什么","answer":"第二答","sources":[],"more":[],"no_answer":false,"has_more":false,"rewritten_query":"","reason":""}"""
            )
            val vm = viewModel(pageContext = AssistantPageContext("author", 7))

            vm.onInputChange("作者是谁")
            vm.submit()
            awaitState(vm) { it.messages.size == 2 && !it.loading }
            val (_, firstBody) = takeJsonRequest()
            val firstContext = firstBody["page_context"]?.jsonObject
            assertEquals("author", firstContext?.get("kind")?.jsonPrimitive?.content)
            assertEquals("7", firstContext?.get("id").toString())

            vm.updatePageContext(AssistantPageContext("book", 9))
            assertTrue(vm.ui.value.pageContextPending)

            vm.onInputChange("讲了什么")
            vm.submit()
            awaitState(vm) { it.messages.size == 4 && !it.loading }
            val (_, secondBody) = takeJsonRequest()
            val secondContext = secondBody["page_context"]?.jsonObject
            assertEquals("book", secondContext?.get("kind")?.jsonPrimitive?.content)
            assertEquals("9", secondContext?.get("id").toString())

            vm.updatePageContext(null)
            assertNull(vm.ui.value.pageContext)
            assertFalse(vm.ui.value.pageContextPending)
        }

    @Test
    fun `duplicate ISBN commit keeps the draft and reports the server message`() =
        runTest(mainDispatcherRule.dispatcher) {
            json("""{"intent":"create_book","draft":$createDraft,"candidates":[],"message":""}""")
            json(
                """{"detail":{"message":"书库里已有同 ISBN 的书","existing":{"book_id":7,"title_cn":"旧书"}}}""",
                code = 409,
            )
            val events = LibraryEvents()
            val vm = viewModel(events)

            vm.onInputChange("录入 9787506365437")
            vm.submit()
            awaitState(vm) { it.draft != null && !it.loading }
            takeJsonRequest()

            vm.commitDraft()
            awaitState(vm) { !it.committing && it.messages.lastOrNull()?.error == true }

            val state = vm.ui.value
            assertNotNull(state.draft)
            assertEquals("书库里已有同 ISBN 的书", state.messages.last().text)
            assertTrue(state.draftSheetOpen)
            assertEquals(0, events.revision.value)
        }

    @Test
    fun `stale update refreshes the draft from the server`() =
        runTest(mainDispatcherRule.dispatcher) {
            val updateDraft =
                """
                {
                  "action": "update_book",
                  "book_id": 5,
                  "isbn": "9787506365437",
                  "fields": {"title_cn": "新名"},
                  "current": {"title_cn": "旧名"},
                  "missing": [],
                  "conflicts": {},
                  "diff": [{"field": "title_cn", "current": "旧名", "value": "新名"}]
                }
                """.trimIndent()
            val refreshedDraft =
                """
                {
                  "action": "update_book",
                  "book_id": 5,
                  "isbn": "9787506365437",
                  "fields": {"title_cn": "最新名"},
                  "current": {"title_cn": "别人改过的名字"},
                  "missing": [],
                  "conflicts": {},
                  "diff": [{"field": "title_cn", "current": "别人改过的名字", "value": "最新名"}]
                }
                """.trimIndent()
            json("""{"intent":"update_book","draft":$updateDraft,"candidates":[],"message":""}""")
            json("""{"detail":"Book changed since the draft was built"}""", code = 409)
            json("""{"intent":"update_book","draft":$refreshedDraft,"candidates":[],"message":""}""")
            val vm = viewModel()

            vm.onInputChange("修改《旧名》")
            vm.submit()
            awaitState(vm) { it.draft != null && !it.loading }
            takeJsonRequest()

            vm.commitDraft()
            awaitState(vm) { it.draft?.displayTitle == "最新名" && !it.committing }

            val (commitPath, commitBody) = takeJsonRequest()
            assertEquals("/api/assistant/commit", commitPath)
            assertEquals("update_book", commitBody["draft"]?.jsonObject?.get("action")?.jsonPrimitive?.content)

            val (refreshPath, refreshBody) = takeJsonRequest()
            assertEquals("/api/assistant/actions", refreshPath)
            assertEquals("refresh_draft", refreshBody["action"]?.jsonPrimitive?.content)
            assertEquals("5", refreshBody["focus_book_id"].toString())
            assertNotNull(refreshBody["draft"])

            val state = vm.ui.value
            assertEquals("最新名", state.draft?.fieldText("title_cn"))
            val notice = state.messages.last()
            assertEquals(R.string.assistant_draft_refreshed, notice.localText?.res)
            assertTrue(notice.action)
        }

    @Test
    fun `candidate selection loads the chosen book as a draft`() =
        runTest(mainDispatcherRule.dispatcher) {
            val loadedDraft =
                createDraft.trim().dropLast(1) + ""","message":"已载入"}"""
            json(
                """
                {
                  "intent": "update_book",
                  "draft": null,
                  "candidates": [{"book_id":3,"title_cn":"备选一","title":"A","authors":[]},{"book_id":4,"title_cn":"备选二","title":"B","authors":[]}],
                  "message": "找到多本，请选择："
                }
                """
            )
            json(
                """{"intent":"update_book","draft":$loadedDraft,"candidates":[],"message":""}"""
            )
            val vm = viewModel()

            vm.onInputChange("修改《沙陀往事》")
            vm.submit()
            awaitState(vm) { it.candidates.size == 2 && !it.loading }

            var state = vm.ui.value
            assertNull(state.draft)
            assertFalse(state.draftSheetOpen)
            assertEquals(listOf("备选一", "备选二"), state.candidates.map { it.displayTitle })
            assertEquals("找到多本，请选择：", state.messages.last().text)
            takeJsonRequest()

            vm.chooseCandidate(3)
            awaitState(vm) { it.draft != null && it.messages.lastOrNull()?.text == "已载入" && !it.loading }

            val (path, body) = takeJsonRequest()
            assertEquals("/api/assistant/actions", path)
            assertEquals("edit_book", body["action"]?.jsonPrimitive?.content)
            assertEquals("3", body["focus_book_id"].toString())

            state = vm.ui.value
            assertTrue(state.draftSheetOpen)
            assertEquals("已载入", state.messages.last().text)
            assertTrue(state.messages.last().action)
        }

    @Test
    fun `history skips action turns and drops failed or empty answers with their question`() {
        val messages =
            listOf(
                AssistantMessage(role = AssistantRole.User, text = "录入 978...", action = true),
                AssistantMessage(role = AssistantRole.Assistant, text = "草稿已生成", action = true),
                AssistantMessage(role = AssistantRole.User, text = "会失败的问题"),
                AssistantMessage(role = AssistantRole.Assistant, error = true),
                AssistantMessage(role = AssistantRole.User, text = "没有答案的问题"),
                AssistantMessage(role = AssistantRole.Assistant, noAnswer = true),
                AssistantMessage(role = AssistantRole.User, text = "正常问题"),
                AssistantMessage(role = AssistantRole.Assistant, text = "正常答案"),
                AssistantMessage(role = AssistantRole.User, text = "空回答的问题"),
                AssistantMessage(role = AssistantRole.Assistant, text = ""),
            )

        val history = buildAssistantHistory(messages)

        assertEquals(
            listOf(RagTurnDto("user", "正常问题"), RagTurnDto("assistant", "正常答案")),
            history,
        )
    }

    @Test
    fun `history keeps the latest 40 messages and caps turn length`() {
        val long = "字".repeat(5000)
        val messages =
            (1..25).flatMap { index ->
                listOf(
                    AssistantMessage(role = AssistantRole.User, text = if (index == 25) long else "问$index"),
                    AssistantMessage(role = AssistantRole.Assistant, text = "答$index"),
                )
            }

        val history = buildAssistantHistory(messages)

        assertEquals(40, history.size)
        assertEquals("user", history.first().role)
        assertEquals("问6", history.first().content)
        assertEquals(4000, history[38].content.length)
        assertEquals("答25", history.last().content)
    }
}
