package top.dingfengbo.mylibrary.data

import kotlinx.coroutines.runBlocking
import okhttp3.OkHttpClient
import okhttp3.mockwebserver.MockResponse
import okhttp3.mockwebserver.MockWebServer
import org.junit.After
import org.junit.Assert.assertEquals
import org.junit.Assert.assertNull
import org.junit.Assert.assertTrue
import org.junit.Before
import org.junit.Test
import top.dingfengbo.mylibrary.api.apis.BooksApi
import top.dingfengbo.mylibrary.api.apis.ISBNApi
import top.dingfengbo.mylibrary.api.infrastructure.ApiClient

class BookRepositoryDetailTest {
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

    @Test
    fun `detail decodes a book whose title_cn is null`() = runBlocking {
        server.enqueue(
            MockResponse()
                .setResponseCode(200)
                .setHeader("Content-Type", "application/json")
                .setBody(
                    """{"id":1598,"isbn":"9781509894741","title":"Childrens Classics Collection Lewis Carroll Hans","title_cn":null}"""
                )
        )
        val client =
            ApiClient(
                baseUrl = server.url("/").toString(),
                okHttpClientBuilder = OkHttpClient.Builder(),
            )
        val repository =
            BookRepository(
                api = client.createService(BooksApi::class.java),
                isbnApi = client.createService(ISBNApi::class.java),
            )

        val result = repository.detail(1598)

        assertTrue(result.isSuccess)
        val book = result.getOrThrow()
        assertNull(book.titleCn)
        assertEquals("Childrens Classics Collection Lewis Carroll Hans", book.title)
    }
}
