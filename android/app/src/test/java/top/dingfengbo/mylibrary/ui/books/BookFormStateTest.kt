package top.dingfengbo.mylibrary.ui.books

import java.math.BigDecimal
import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertNull
import org.junit.Assert.assertTrue
import org.junit.Test
import top.dingfengbo.mylibrary.api.models.IsbnLookupResponse
import top.dingfengbo.mylibrary.data.model.BookOptions

/**
 * The form's conversion rules. Every one of these is a silent-wrong-data risk: a price that becomes
 * null, tags that stay glued together, or a lookup that overwrites what the user already typed.
 */
class BookFormStateTest {

    private fun lookup(
        title: String = "琴学门径",
        titleCn: String = "琴學門徑",
        authorIds: List<Int> = listOf(226),
        authorNames: List<String> = listOf("张子盛"),
        publisherId: Int? = 5,
        publisherName: String = "中国书店",
        tags: List<String> = listOf("古琴", "音乐"),
    ) = IsbnLookupResponse(
        isbn = "9787806631744",
        title = title,
        titleCn = titleCn,
        authorIds = authorIds,
        authorNames = authorNames,
        publisherId = publisherId,
        publisherName = publisherName,
        tagNames = tags,
        source = "douban",
    )

    @Test
    fun `lookup fills empty fields`() {
        val filled = BookFormState().mergedWith(lookup())

        assertEquals("琴学门径", filled.title)
        assertEquals("琴學門徑", filled.titleCn)
        assertEquals(listOf(RefChoice(226, "张子盛")), filled.authors)
        assertEquals(5, filled.publisher?.id)
        assertEquals("古琴, 音乐", filled.tags)
    }

    @Test
    fun `lookup never overwrites what the user typed`() {
        val typed = BookFormState(
            title = "我自己写的书名",
            publisher = RefChoice(9, "手工出版社"),
            tags = "我的标签",
        )

        val filled = typed.mergedWith(lookup())

        assertEquals("我自己写的书名", filled.title)
        assertEquals(RefChoice(9, "手工出版社"), filled.publisher)
        assertEquals("我的标签", filled.tags)
        assertEquals("琴學門徑", filled.titleCn) // still empty before the lookup, so it gets filled
    }

    @Test
    fun `submit needs an isbn and at least one title form`() {
        assertFalse(BookFormState(title = "x").canSubmit)
        assertFalse(BookFormState(isbn = "9787806631744").canSubmit)
        assertTrue(BookFormState(isbn = "9787806631744", title = "x").canSubmit)
        assertTrue(BookFormState(isbn = "9787806631744", titleCn = "中文名").canSubmit)
    }

    @Test
    fun `creation maps text fields to typed values and blanks to null`() {
        val state = BookFormState(
            isbn = " 9787806631744 ",
            title = " 琴学门径 ",
            titleCn = "琴學門徑",
            authors = listOf(RefChoice(226, "张子盛")),
            publisher = RefChoice(5, "中国书店"),
            pages = "231",
            price = "48.0",
            doubanScore = "8.1",
            tags = "古琴, 音乐，弦歌",
            readState = "reading",
            inWish = true,
            summary = "   ",
        )

        val created = state.toCreation()

        assertEquals("9787806631744", created.isbn)
        assertEquals("琴学门径", created.title)
        assertEquals(231, created.pages)
        assertEquals(BigDecimal("48.0"), created.price)
        assertEquals(listOf(226), created.authorIds)
        assertEquals(5, created.publisherId)
        assertEquals(listOf("古琴", "音乐", "弦歌"), created.tags)
        assertEquals("reading", created.readState)
        assertEquals(true, created.inWish)
        assertNull("a whitespace-only summary is not a value", created.summary)
        assertNull(created.introduction)
    }

    @Test
    fun `unparseable numbers become null instead of throwing`() {
        val created = BookFormState(
            isbn = "1",
            title = "t",
            pages = "十二页",
            price = "约五十元",
            printedNumber = "",
        ).toCreation()

        assertNull(created.pages)
        assertNull(created.price)
        assertNull(created.printedNumber)
    }

    @Test
    fun `update carries the link field that creation cannot send`() {
        val state = BookFormState(isbn = "1", title = "t", link = "https://example.com/book")

        assertEquals("https://example.com/book", state.toUpdate().link)
    }

    @Test
    fun `a lookup that reports ids without names leaves no unlabelled picker behind`() {
        // The user-database branch of the lookup answers 品牌/丛书/分类 as ids with no names.
        val filled = BookFormState().mergedWith(
            IsbnLookupResponse(
                isbn = "9787806631744",
                title = "琴学门径",
                authorIds = listOf(226),
                authorNames = listOf(""),
                publisherId = 5,
                publisherName = "",
                brandId = 31,
                brandName = null,
                bookSeriesId = 44,
                bookSeriesName = "",
                categoryId = 12,
                categoryPath = null,
            )
        )

        assertNull(filled.publisher)
        assertNull(filled.brand)
        assertNull(filled.series)
        assertNull(filled.category)
        assertEquals(emptyList<RefChoice>(), filled.authors)
        // The rest of the lookup still lands: only the label-less choices are dropped.
        assertEquals("琴学门径", filled.title)
    }

    @Test
    fun `scanned lookup dates are normalized before they reach the form`() {
        val filled = BookFormState().mergedWith(
            lookup().copy(
                publishDate = "2024-5",
                bindingType = "平装",
                language = "中文",
                composeType = "横排",
            )
        )

        assertEquals("2024-05-01", filled.publishDate)
        assertEquals("平装", filled.bindingType)
        assertEquals("中文", filled.language)
        assertEquals("横排", filled.composeType)
    }

    @Test
    fun `create normalizes dates and drops unparseable ones`() {
        val created = BookFormState(
            isbn = "1",
            title = "t",
            publishDate = "Sep 6, 2018",
            purchaseDate = "2024年9月",
        ).toCreation()

        assertEquals("2018-09-06", created.publishDate)
        assertEquals("2024-09-01", created.purchaseDate)

        val invalid = BookFormState(
            isbn = "1",
            title = "t",
            publishDate = "not a date",
            purchaseDate = "2024-13-40",
        ).toCreation()

        assertNull(invalid.publishDate)
        assertNull(invalid.purchaseDate)
    }

    @Test
    fun `update keeps unparseable legacy dates instead of clearing them`() {
        val updated = BookFormState(
            isbn = "1",
            title = "t",
            publishDate = "not a date",
            purchaseDate = "2024-13-40",
            link = "",
        ).toUpdate()

        assertEquals("not a date", updated.publishDate)
        assertEquals("2024-13-40", updated.purchaseDate)
    }

    @Test
    fun `book dates from the API are shown as date-only values`() {
        val form = BookFormState.from(
            top.dingfengbo.mylibrary.api.models.BookResponse(
                id = 7,
                isbn = "9787806631744",
                title = "琴学门径",
                publishDate = "2018-09-06T00:00:00",
                purchaseDate = "2024-05-01 00:00:00",
            )
        )

        assertEquals("2018-09-06", form.publishDate)
        assertEquals("2024-05-01", form.purchaseDate)
    }

    @Test
    fun `default book options match the shared web metadata lists`() {
        val options = BookOptions()
        assertEquals(listOf("精装", "平装", "盒装", "线装"), options.bindingTypes)
        assertEquals(
            listOf("铜版纸", "胶版纸", "宣纸", "轻型纸", "纯质纸", "书写纸", "雅致纸", "特种纸"),
            options.paperTypes,
        )
        assertEquals(listOf("中文", "繁体中文", "英文", "中文/英文", "日文"), options.languages)
        assertEquals(listOf("横排", "竖排"), options.composeTypes)
    }

    @Test
    fun `an existing book round-trips into the form and back`() {
        val form = BookFormState.from(
            top.dingfengbo.mylibrary.api.models.BookResponse(
                id = 7,
                isbn = "9787806631744",
                title = "琴学门径",
                titleCn = "琴學門徑",
                pages = 231,
                price = BigDecimal("48.0"),
                tags = listOf("古琴"),
                readState = "在读",
                inWish = false,
            )
        )

        assertEquals("琴学门径", form.title)
        assertEquals("231", form.pages)
        assertEquals("48.0", form.price)
        assertEquals("古琴", form.tags)
        // A value outside the four the web client writes must survive an edit untouched.
        assertEquals("在读", form.readState)
        assertNull(ReadState.labelResFor("在读"))
        assertEquals(231, form.toUpdate().pages)
    }
}
