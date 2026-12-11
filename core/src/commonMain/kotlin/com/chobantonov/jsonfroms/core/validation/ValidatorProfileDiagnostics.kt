package com.chobantonov.jsonfroms.core.validation

import com.chobantonov.jsonfroms.core.diagnostics.UiDiagnostic
import com.chobantonov.jsonfroms.core.diagnostics.UiDiagnosticSeverity
import com.chobantonov.jsonfroms.core.models.JsonSchema
import com.chobantonov.jsonfroms.core.util.JsonPointer
import kotlinx.serialization.json.JsonArray
import kotlinx.serialization.json.JsonElement
import kotlinx.serialization.json.JsonObject

private val dataReferenceKeywords = setOf(
    "maximum", "minimum", "exclusiveMaximum", "exclusiveMinimum", "multipleOf",
    "maxLength", "minLength", "pattern", "format", "maxItems", "minItems",
    "uniqueItems", "maxProperties", "minProperties", "required", "const", "enum",
)

/** Reports authored Ajv extensions that the portable validator leaves untouched. */
fun validatorProfileDiagnostics(schema: JsonSchema): List<UiDiagnostic> {
    val diagnostics = mutableListOf<UiDiagnostic>()
    fun visit(element: JsonElement, path: String) {
        val objectSchema = element as? JsonObject ?: return
        for (keyword in listOf("transform", "dynamicDefaults")) {
            if (keyword in objectSchema) diagnostics += UiDiagnostic(
                code = "validator.unsupportedKeyword",
                severity = UiDiagnosticSeverity.Warning,
                message = "The Kotlin validator does not apply the $keyword schema keyword.",
                details = mapOf("keyword" to keyword, "schemaPath" to "$path/$keyword"),
            )
        }
        for (keyword in dataReferenceKeywords) {
            val value = objectSchema[keyword] as? JsonObject ?: continue
            if ("\$data" in value) diagnostics += UiDiagnostic(
                code = "validator.unsupportedKeyword",
                severity = UiDiagnosticSeverity.Warning,
                message = "The Kotlin validator does not resolve \$data for the $keyword schema keyword.",
                details = mapOf("keyword" to "\$data", "schemaPath" to "$path/$keyword/\$data"),
            )
        }
        for (key in listOf("items", "additionalItems", "additionalProperties", "unevaluatedItems",
            "unevaluatedProperties", "contains", "propertyNames", "not", "if", "then", "else")) {
            when (val child = objectSchema[key]) {
                is JsonObject -> visit(child, "$path/$key")
                is JsonArray -> child.forEachIndexed { index, value -> visit(value, "$path/$key/$index") }
                else -> Unit
            }
        }
        for (key in listOf("prefixItems", "allOf", "anyOf", "oneOf")) {
            (objectSchema[key] as? JsonArray)?.forEachIndexed { index, child ->
                visit(child, "$path/$key/$index")
            }
        }
        for (key in listOf("properties", "patternProperties", "definitions", "\$defs",
            "dependentSchemas", "dependencies")) {
            (objectSchema[key] as? JsonObject)?.forEach { (name, child) ->
                visit(child, "$path/$key/${JsonPointer.encode(name)}")
            }
        }
    }
    visit(schema.toJsonObject(), "")
    return diagnostics
}
