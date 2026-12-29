package top.dingfengbo.mylibrary.data.model

import androidx.annotation.StringRes
import kotlinx.serialization.SerialName
import kotlinx.serialization.Serializable
import kotlinx.serialization.json.JsonArray
import kotlinx.serialization.json.JsonElement
import kotlinx.serialization.json.JsonNull
import kotlinx.serialization.json.JsonObject
import kotlinx.serialization.json.JsonPrimitive
import kotlinx.serialization.json.booleanOrNull
import kotlinx.serialization.json.contentOrNull
import kotlinx.serialization.json.intOrNull

/** The detail page the assistant's first question may be grounded in. */
@Serializable
data class AssistantPageContext(
    val kind: String,
    val id: Int,
)

/** Catalog entities that the assistant's page context endpoint understands. */
fun CatalogEntity.assistantContextKind(): String? =
    when (this) {
        CatalogEntity.Author -> "author"
        CatalogEntity.Publisher -> "publisher"
        CatalogEntity.Brand -> "brand"
        CatalogEntity.Series -> "series"
        CatalogEntity.Category, CatalogEntity.Bookshelf -> null
    }

@Serializable
data class RagTurnDto(
    val role: String,
    val content: String,
)

@Serializable
data class RagAnswerRequestDto(
    val query: String,
    @SerialName("top_k") val topK: Int = 5,
    val history: List<RagTurnDto> = emptyList(),
    @SerialName("seen_book_ids") val seenBookIds: List<Int> = emptyList(),
    @SerialName("focus_book_id") val focusBookId: Int? = null,
    @SerialName("page_context") val pageContext: AssistantPageContext? = null,
)

@Serializable
data class RagSourceDto(
    @SerialName("book_id") val bookId: Int = 0,
    val title: String? = null,
    @SerialName("title_cn") val titleCn: String? = null,
    val authors: List<String> = emptyList(),
    @SerialName("thumb_image") val thumbImage: String? = null,
) {
    fun toModel(): AssistantBook = AssistantBook(
        bookId = bookId,
        title = title.orEmpty(),
        titleCn = titleCn,
        authors = authors,
        thumbImage = thumbImage,
    )
}

@Serializable
data class RagAnswerResponseDto(
    val query: String = "",
    val answer: String = "",
    val sources: List<RagSourceDto> = emptyList(),
    @SerialName("no_answer") val noAnswer: Boolean = false,
    @SerialName("rewritten_query") val rewrittenQuery: String = "",
    val more: List<RagSourceDto> = emptyList(),
    @SerialName("has_more") val hasMore: Boolean = false,
    val reason: String = "",
    val scope: String? = null,
    val stats: JsonObject? = null,
)

@Serializable
data class AssistantActionsRequestDto(
    val message: String = "",
    val draft: JsonObject? = null,
    @SerialName("focus_book_id") val focusBookId: Int? = null,
    val action: String? = null,
    @SerialName("page_context") val pageContext: AssistantPageContext? = null,
)

@Serializable
data class AssistantCandidateDto(
    @SerialName("book_id") val bookId: Int = 0,
    @SerialName("title_cn") val titleCn: String? = null,
    val title: String? = null,
    val authors: List<String> = emptyList(),
    @SerialName("updated_at") val updatedAt: String? = null,
) {
    fun toModel(): AssistantCandidate = AssistantCandidate(
        bookId = bookId,
        title = title.orEmpty(),
        titleCn = titleCn,
    )
}

@Serializable
data class AssistantActionsResponseDto(
    val intent: String = "none",
    val draft: JsonObject? = null,
    val drafts: List<JsonObject>? = null,
    val candidates: List<AssistantCandidateDto> = emptyList(),
    val message: String = "",
)

@Serializable
data class AssistantCommitRequestDto(
    val draft: JsonObject,
    @SerialName("duplicate_choice") val duplicateChoice: String? = null,
)

@Serializable
data class AssistantCommitResponseDto(
    val status: String? = null,
    @SerialName("book_id") val bookId: Int? = null,
)

/** A book shown under an answer or carried as the quoted focus of the next question. */
data class AssistantBook(
    val bookId: Int,
    val title: String = "",
    val titleCn: String? = null,
    val authors: List<String> = emptyList(),
    val thumbImage: String? = null,
) {
    val displayTitle: String
        get() = titleCn?.takeIf { it.isNotBlank() }
            ?: title.takeIf { it.isNotBlank() }
            ?: "#$bookId"
}

data class AssistantCandidate(
    val bookId: Int,
    val title: String = "",
    val titleCn: String? = null,
) {
    val displayTitle: String
        get() = titleCn?.takeIf { it.isNotBlank() }
            ?: title.takeIf { it.isNotBlank() }
            ?: "#$bookId"
}

data class AssistantBookRef(
    val bookId: Int?,
    val title: String = "",
    val titleCn: String? = null,
) {
    val displayTitle: String
        get() = titleCn?.takeIf { it.isNotBlank() }
            ?: title.takeIf { it.isNotBlank() }
            ?: bookId?.let { "#$it" }.orEmpty()
}

data class AssistantStatsTable(
    val columns: List<String>,
    val rows: List<List<String>>,
)

data class AssistantDraftDiff(
    val field: String,
    val current: String,
    val value: String,
)

/** A proposed create/update built by the backend; never written until [raw] is committed. */
data class AssistantDraft(
    val raw: JsonObject,
    val action: String,
    val bookId: Int?,
    val isbn: String,
    val fields: Map<String, JsonElement>,
    val sources: Map<String, String>,
    val missing: List<String>,
    val conflicts: List<String>,
    val existing: AssistantBookRef?,
    val updatedAt: String?,
    val current: Map<String, JsonElement>,
    val diff: List<AssistantDraftDiff>,
    val lookupFailed: Boolean,
    val link: String,
    val message: String,
) {
    val isUpdate: Boolean get() = action == "update_book"

    val hasTitle: Boolean
        get() =
            fields["title_cn"].asText().isNotBlank() ||
                fields["title"].asText().isNotBlank() ||
                current["title_cn"].asText().isNotBlank() ||
                current["title"].asText().isNotBlank()

    val displayTitle: String
        get() {
            val fromFields = fields["title_cn"].asText().ifBlank { fields["title"].asText() }
            if (fromFields.isNotBlank()) return fromFields
            val fromCurrent = current["title_cn"].asText().ifBlank { current["title"].asText() }
            if (fromCurrent.isNotBlank()) return fromCurrent
            val fallback = fields["isbn"].asText().ifBlank { isbn }
            return fallback.ifBlank { bookId?.let { "#$it" }.orEmpty() }
        }

    val canCommit: Boolean
        get() =
            if (isUpdate) {
                fields.isNotEmpty()
            } else {
                fields["title_cn"].asText().isNotBlank() || fields["title"].asText().isNotBlank()
            }

    fun fieldText(field: String): String = fields[field].asText()

    /** Current draft value for an input: falls back to the record under edit when untouched. */
    fun fieldInputValue(field: String): String {
        fields[field]?.let { return it.asText() }
        if (isUpdate) return current[field].asText()
        return ""
    }
}

sealed interface AssistantCommitOutcome {
    /** [status] is one of `created`, `updated` or `abandoned`. */
    data class Committed(val status: String, val bookId: Int?) : AssistantCommitOutcome

    data class DuplicateIsbn(val message: String?, val existing: AssistantBookRef?) : AssistantCommitOutcome

    data class Stale(val message: String?) : AssistantCommitOutcome
}

internal fun JsonElement?.asText(): String {
    val element = this ?: return ""
    if (element is JsonNull) return ""
    return when (element) {
        is JsonPrimitive -> element.content
        is JsonArray -> element.joinToString("、") { it.asText() }
        is JsonObject -> element.toString()
    }
}

internal fun JsonObject.stringOrEmpty(key: String): String =
    (this[key] as? JsonPrimitive)?.contentOrNull.orEmpty()

internal fun JsonObject.stringOrNull(key: String): String? =
    (this[key] as? JsonPrimitive)?.contentOrNull?.takeIf { it.isNotBlank() }

internal fun JsonObject.intOrNull(key: String): Int? {
    val primitive = this[key] as? JsonPrimitive ?: return null
    return primitive.intOrNull ?: primitive.contentOrNull?.toIntOrNull()
}

internal fun JsonObject.boolOrFalse(key: String): Boolean =
    (this[key] as? JsonPrimitive)?.let { it.booleanOrNull ?: (it.contentOrNull == "true") } ?: false

private fun JsonObject.stringMap(key: String): Map<String, String> {
    val obj = this[key] as? JsonObject ?: return emptyMap()
    return obj.mapNotNull { (name, value) ->
        val text = (value as? JsonPrimitive)?.contentOrNull ?: return@mapNotNull null
        name to text
    }.toMap()
}

fun parseBookRef(obj: JsonObject): AssistantBookRef =
    AssistantBookRef(
        bookId = obj.intOrNull("book_id") ?: obj.intOrNull("id"),
        title = obj.stringOrEmpty("title"),
        titleCn = obj.stringOrNull("title_cn"),
    )

fun parseAssistantDraft(raw: JsonObject): AssistantDraft {
    val fields = (raw["fields"] as? JsonObject) ?: JsonObject(emptyMap())
    val current = (raw["current"] as? JsonObject) ?: JsonObject(emptyMap())
    val missing = (raw["missing"] as? JsonArray)
        ?.mapNotNull { (it as? JsonPrimitive)?.contentOrNull }
        ?.filter { it.isNotBlank() }
        ?: emptyList()
    val conflicts = (raw["conflicts"] as? JsonObject)?.keys?.toList() ?: emptyList()
    val existing = (raw["existing"] as? JsonObject)?.let { parseBookRef(it) }
    val diff = (raw["diff"] as? JsonArray)?.mapNotNull { element ->
        val row = element as? JsonObject ?: return@mapNotNull null
        val field = row.stringOrEmpty("field")
        if (field.isBlank()) return@mapNotNull null
        AssistantDraftDiff(
            field = field,
            current = row["current"].asText(),
            value = row["value"].asText(),
        )
    } ?: emptyList()
    return AssistantDraft(
        raw = raw,
        action = raw.stringOrEmpty("action"),
        bookId = raw.intOrNull("book_id"),
        isbn = raw.stringOrEmpty("isbn"),
        fields = fields.toMap(),
        sources = raw.stringMap("sources"),
        missing = missing,
        conflicts = conflicts,
        existing = existing,
        updatedAt = raw.stringOrNull("updated_at"),
        current = current.toMap(),
        diff = diff,
        lookupFailed = raw.boolOrFalse("lookup_failed"),
        link = raw.stringOrEmpty("link"),
        message = raw.stringOrEmpty("message"),
    )
}

/** Local edits keep the rest of the backend draft intact so commit echoes it verbatim. */
fun AssistantDraft.editField(field: String, input: String): AssistantDraft {
    val fieldsMap = (raw["fields"] as? JsonObject)?.toMutableMap() ?: mutableMapOf()
    val next: JsonElement? =
        when {
            field == "author_names" -> {
                val parts = input.split(Regex("[、,，/]")).map { it.trim() }.filter { it.isNotEmpty() }
                if (parts.isEmpty()) null else JsonArray(parts.map { JsonPrimitive(it) })
            }
            input.isEmpty() -> null
            else -> JsonPrimitive(input)
        }
    if (next == null) fieldsMap.remove(field) else fieldsMap[field] = next

    val missing =
        ((raw["missing"] as? JsonArray)?.mapNotNull { (it as? JsonPrimitive)?.contentOrNull }
            ?: emptyList())
            .filter { it != field }
            .toMutableList()
    if (field !in fieldsMap) missing.add(field)

    val currentObj = raw["current"] as? JsonObject ?: JsonObject(emptyMap())
    val diff =
        JsonArray(
            fieldsMap.map { (name, value) ->
                JsonObject(
                    mapOf(
                        "field" to JsonPrimitive(name),
                        "current" to JsonPrimitive(currentObj[name].asText()),
                        "value" to JsonPrimitive(value.asText()),
                    )
                )
            }
        )

    val nextRaw =
        JsonObject(
            raw.toMutableMap().apply {
                put("fields", JsonObject(fieldsMap))
                put("missing", JsonArray(missing.distinct().map { JsonPrimitive(it) }))
                put("diff", diff)
            }
        )
    return parseAssistantDraft(nextRaw)
}

fun parseStatsTable(stats: JsonObject?): AssistantStatsTable? {
    val table = stats?.get("table") as? JsonObject ?: return null
    val columns =
        (table["columns"] as? JsonArray)?.map { it.asText() }?.filter { it.isNotBlank() }
            ?: emptyList()
    val rows =
        (table["rows"] as? JsonArray)?.map { row ->
            (row as? JsonArray)?.map { it.asText() } ?: emptyList()
        } ?: emptyList()
    if (columns.isEmpty() && rows.isEmpty()) return null
    return AssistantStatsTable(columns = columns, rows = rows)
}

private val ActionWords = Regex("""(录入|新增|添加|加入|收录|入库|建档|修改|更正|更新|编辑|补全|完善)""")
private val FieldChange = Regex("""(改成|改为|换成|设为|修改为|更新为)""")
private val IsbnPattern = Regex("""(97[89][\d\s-]{9,17}\d|\b\d{9}[\dXx]\b)""")
private val QuotedTitle = Regex("""《[^》]+》""")
private val EditByTitle = Regex("""(修改|更正|更新|编辑)""")
private val ThisBook = Regex("""这本书|该书""")

/** Mirrors the web client's routing between `/assistant/actions` and `/rag/answer`. */
fun looksLikeAction(query: String, focusBookId: Int?): Boolean {
    if (IsbnPattern.containsMatchIn(query) && ActionWords.containsMatchIn(query)) return true
    if (focusBookId != null && (ActionWords.containsMatchIn(query) || FieldChange.containsMatchIn(query))) {
        return true
    }
    if (!ActionWords.containsMatchIn(query)) return false
    if (QuotedTitle.containsMatchIn(query)) return true
    return EditByTitle.containsMatchIn(query) || ThisBook.containsMatchIn(query)
}

/** A message as rendered in the conversation. [localText] wins over [text] for display only. */
data class LocalizedText(
    @param:StringRes val res: Int,
    val args: List<Any> = emptyList(),
)

enum class AssistantRole { User, Assistant }

data class AssistantMessage(
    val role: AssistantRole,
    val text: String = "",
    val localText: LocalizedText? = null,
    val books: List<AssistantBook> = emptyList(),
    val action: Boolean = false,
    val error: Boolean = false,
    val noAnswer: Boolean = false,
    val rewritten: String = "",
    val statsTable: AssistantStatsTable? = null,
    val isMore: Boolean = false,
    val focused: Boolean = false,
    val scope: String = "",
    val hasMore: Boolean = false,
)
