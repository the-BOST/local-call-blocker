package com.localcallblocker.core.data.transfer

import com.localcallblocker.core.model.MatchType
import kotlinx.serialization.json.Json

/** Result of parsing an import file: either a document or per-line error messages. */
sealed interface ParseResult {
    data class Success(val document: ExportDocument) : ParseResult
    data class Failure(val errors: List<String>) : ParseResult
}

/** JSON (full: profiles + schedules + rules) and CSV (rules only) codecs. */
object TransferCodec {

    private val json = Json {
        prettyPrint = true
        ignoreUnknownKeys = true
        encodeDefaults = true
    }

    // --- JSON ---

    fun encodeJson(document: ExportDocument): String = json.encodeToString(ExportDocument.serializer(), document)

    fun decodeJson(text: String): ParseResult = try {
        val doc = json.decodeFromString(ExportDocument.serializer(), text)
        when {
            doc.format != TRANSFER_FORMAT ->
                ParseResult.Failure(listOf("Format inconnu : « ${doc.format} » (attendu « $TRANSFER_FORMAT »)."))
            else -> {
                val errors = validateRules(doc.rules)
                if (errors.isEmpty()) ParseResult.Success(doc) else ParseResult.Failure(errors)
            }
        }
    } catch (e: Exception) {
        ParseResult.Failure(listOf("JSON illisible : ${e.message?.substringBefore('\n')}"))
    }

    // --- CSV (rules only) ---

    const val CSV_HEADER = "label,matchType,pattern,action,channel,priority,enabled"

    fun encodeCsv(rules: List<RuleDto>): String = buildString {
        appendLine(CSV_HEADER)
        rules.forEach { r ->
            appendLine(
                listOf(
                    csvEscape(r.label), r.matchType, csvEscape(r.pattern),
                    r.action, r.channel, r.priority.toString(), r.enabled.toString(),
                ).joinToString(","),
            )
        }
    }

    fun decodeCsv(text: String): ParseResult {
        val lines = text.split(Regex("\r\n|\n|\r")).filter { it.isNotBlank() }
        if (lines.isEmpty()) return ParseResult.Failure(listOf("Fichier CSV vide."))

        val header = lines.first().trim().lowercase()
        if (header != CSV_HEADER.lowercase()) {
            return ParseResult.Failure(
                listOf("En-tête CSV invalide (ligne 1). Attendu : « $CSV_HEADER »."),
            )
        }

        val rules = ArrayList<RuleDto>()
        val errors = ArrayList<String>()
        lines.drop(1).forEachIndexed { i, raw ->
            val lineNo = i + 2 // 1-based, +1 for header
            val cols = parseCsvLine(raw)
            if (cols.size != 7) {
                errors += "Ligne $lineNo : 7 colonnes attendues, ${cols.size} trouvée(s)."
                return@forEachIndexed
            }
            val label = cols[0]; val matchType = cols[1]; val pattern = cols[2]
            val action = cols[3]; val channel = cols[4]; val priority = cols[5]; val enabled = cols[6]
            val fieldErrors = validateCsvRow(lineNo, matchType, action, channel, priority, enabled)
            if (fieldErrors.isNotEmpty()) {
                errors += fieldErrors
            } else {
                rules += RuleDto(
                    label = label,
                    matchType = matchType.uppercase(),
                    pattern = pattern,
                    action = action.uppercase(),
                    channel = channel.uppercase(),
                    priority = priority.trim().toInt(),
                    enabled = enabled.trim().toBooleanStrict(),
                )
            }
        }
        return if (errors.isEmpty()) {
            ParseResult.Success(ExportDocument(exportedAt = "", rules = rules))
        } else {
            ParseResult.Failure(errors)
        }
    }

    // --- validation helpers ---

    private fun validateRules(rules: List<RuleDto>): List<String> {
        val errors = ArrayList<String>()
        rules.forEachIndexed { i, r ->
            runCatching { r.toModel() }.onFailure {
                errors += "Règle #${i + 1} (« ${r.label} ») invalide : ${it.message?.substringBefore('\n')}"
            }
        }
        return errors
    }

    private fun validateCsvRow(
        lineNo: Int,
        matchType: String,
        action: String,
        channel: String,
        priority: String,
        enabled: String,
    ): List<String> {
        val errors = ArrayList<String>()
        if (enumNames<MatchType>().none { it == matchType.uppercase() }) {
            errors += "Ligne $lineNo : matchType inconnu « $matchType »."
        }
        if (enumNames<com.localcallblocker.core.model.Action>().none { it == action.uppercase() }) {
            errors += "Ligne $lineNo : action inconnue « $action »."
        }
        if (enumNames<com.localcallblocker.core.model.Channel>().none { it == channel.uppercase() }) {
            errors += "Ligne $lineNo : canal inconnu « $channel »."
        }
        if (priority.trim().toIntOrNull() == null) {
            errors += "Ligne $lineNo : priorité non numérique « $priority »."
        }
        if (enabled.trim().lowercase() !in setOf("true", "false")) {
            errors += "Ligne $lineNo : enabled doit être true/false (« $enabled »)."
        }
        return errors
    }

    private inline fun <reified T : Enum<T>> enumNames(): List<String> =
        enumValues<T>().map { it.name }

    private fun csvEscape(value: String): String =
        if (value.any { it == ',' || it == '"' || it == '\n' }) {
            "\"" + value.replace("\"", "\"\"") + "\""
        } else {
            value
        }

    private fun parseCsvLine(line: String): List<String> {
        val out = ArrayList<String>()
        val sb = StringBuilder()
        var inQuotes = false
        var i = 0
        while (i < line.length) {
            val c = line[i]
            when {
                inQuotes && c == '"' && i + 1 < line.length && line[i + 1] == '"' -> {
                    sb.append('"'); i++
                }
                c == '"' -> inQuotes = !inQuotes
                c == ',' && !inQuotes -> {
                    out.add(sb.toString()); sb.clear()
                }
                else -> sb.append(c)
            }
            i++
        }
        out.add(sb.toString())
        return out
    }
}
