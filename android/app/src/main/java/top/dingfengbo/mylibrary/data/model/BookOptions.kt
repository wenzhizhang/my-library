package top.dingfengbo.mylibrary.data.model

private val DefaultBindingTypes = listOf("精装", "平装", "盒装", "线装")
private val DefaultPaperTypes = listOf("铜版纸", "胶版纸", "宣纸", "轻型纸", "纯质纸", "书写纸", "雅致纸", "特种纸")
private val DefaultLanguages = listOf("中文", "繁体中文", "英文", "中文/英文", "日文")
private val DefaultComposeTypes = listOf("横排", "竖排")

/** Field options shared with the web client, defaulting to the backend's built-in lists. */
data class BookOptions(
    val bindingTypes: List<String> = DefaultBindingTypes,
    val paperTypes: List<String> = DefaultPaperTypes,
    val languages: List<String> = DefaultLanguages,
    val composeTypes: List<String> = DefaultComposeTypes,
)
