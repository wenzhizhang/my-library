package top.dingfengbo.mylibrary.data

import kotlinx.coroutines.runBlocking
import kotlinx.serialization.json.Json
import kotlinx.serialization.json.jsonObject
import okhttp3.OkHttpClient
import okhttp3.mockwebserver.MockResponse
import okhttp3.mockwebserver.MockWebServer
import org.junit.After
import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertTrue
import org.junit.Before
import org.junit.Test
import top.dingfengbo.mylibrary.api.infrastructure.ApiClient
import top.dingfengbo.mylibrary.data.model.AssistantCommitOutcome
import top.dingfengbo.mylibrary.data.model.RagAnswerRequestDto
import top.dingfengbo.mylibrary.data.model.parseStatsTable
import top.dingfengbo.mylibrary.data.net.AssistantService
import top.dingfengbo.mylibrary.data.net.apiConverterFactories

class AssistantRepositoryTest {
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

    private fun repository(): AssistantRepository {
        val client =
            ApiClient(
                baseUrl = server.url("/").toString(),
                okHttpClientBuilder = OkHttpClient.Builder(),
                converterFactories = apiConverterFactories,
            )
        return AssistantRepository(client.createService(AssistantService::class.java))
    }

    private fun json(body: String, code: Int = 200) {
        server.enqueue(
            MockResponse()
                .setResponseCode(code)
                .setHeader("Content-Type", "application/json")
                .setBody(body)
        )
    }

    private val draft = Json.parseToJsonElement("""{"action":"create_book","fields":{"title_cn":"新书"}}""").jsonObject

    @Test
    fun `commit maps duplicate ISBN conflict to DuplicateIsbn`() = runBlocking {
        json(
            """{"detail":{"message":"书库里已有同 ISBN 的书","existing":{"book_id":7,"title_cn":"旧书","title":"Old"}}}""",
            code = 409,
        )

        val outcome = repository().commit(draft).getOrThrow()

        assertTrue(outcome is AssistantCommitOutcome.DuplicateIsbn)
        val duplicate = outcome as AssistantCommitOutcome.DuplicateIsbn
        assertEquals("书库里已有同 ISBN 的书", duplicate.message)
        assertEquals(7, duplicate.existing?.bookId)
        assertEquals("旧书", duplicate.existing?.displayTitle)
    }

    @Test
    fun `commit maps string conflict detail to Stale`() = runBlocking {
        json("""{"detail":"Book changed since the draft was built"}""", code = 409)

        val outcome = repository().commit(draft).getOrThrow()

        assertTrue(outcome is AssistantCommitOutcome.Stale)
        assertEquals("Book changed since the draft was built", (outcome as AssistantCommitOutcome.Stale).message)
    }

    @Test
    fun `commit decodes status and book id`() = runBlocking {
        json("""{"status":"updated","book_id":12,"book":{"id":12}}""")

        val outcome = repository().commit(draft, duplicateChoice = "update").getOrThrow()

        assertEquals(AssistantCommitOutcome.Committed("updated", 12), outcome)
        val request = server.takeRequest()
        assertEquals("/api/assistant/commit", request.path)
        val body = Json.parseToJsonElement(request.body.readUtf8()).jsonObject
        assertEquals("update", body["duplicate_choice"].toString().trim('"'))
    }

    @Test
    fun `answer decodes sources, more, stats and flags`() = runBlocking {
        json(
            """
            {
              "query": "唐史",
              "answer": "为你找到两本",
              "sources": [{"book_id":1,"title":"Old","title_cn":"沙陀往事","authors":["张三"],"thumb_image":"/c/1.jpg"}],
              "no_answer": false,
              "rewritten_query": "唐代历史",
              "more": [{"book_id":2,"title":"万历十五年","title_cn":null,"authors":[]}],
              "has_more": true,
              "reason": "",
              "scope": "author",
              "stats": {"table":{"columns":["分类","数量"],"rows":[["唐史","2"]]}}
            }
            """
        )

        val data =
            repository()
                .answer(RagAnswerRequestDto(query = "唐史", topK = 3))
                .getOrThrow()

        assertEquals("为你找到两本", data.answer)
        assertEquals("唐代历史", data.rewrittenQuery)
        assertEquals(1, data.sources.size)
        assertEquals("沙陀往事", data.sources.first().titleCn)
        assertEquals(1, data.more.size)
        assertEquals("万历十五年", data.more.first().title)
        assertTrue(data.hasMore)
        assertEquals("author", data.scope)
        assertFalse(data.noAnswer)
        val stats = parseStatsTable(data.stats)
        assertEquals(listOf("分类", "数量"), stats?.columns)
        assertEquals(listOf(listOf("唐史", "2")), stats?.rows)
        val request = server.takeRequest()
        assertEquals("/api/rag/answer", request.path)
        val body = Json.parseToJsonElement(request.body.readUtf8()).jsonObject
        assertEquals("3", body["top_k"].toString())
        assertFalse("null focus_book_id is dropped", body.containsKey("focus_book_id"))
    }
}
