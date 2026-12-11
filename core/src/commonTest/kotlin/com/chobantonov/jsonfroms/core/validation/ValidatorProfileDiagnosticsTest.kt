package com.chobantonov.jsonfroms.core.validation

import com.chobantonov.jsonfroms.core.diagnostics.UiDiagnosticSeverity
import com.chobantonov.jsonfroms.core.models.JsonSchema
import kotlinx.serialization.json.Json
import kotlinx.serialization.json.jsonObject
import kotlin.test.Test
import kotlin.test.assertEquals

class ValidatorProfileDiagnosticsTest {
    @Test
    fun reportsUnsupportedExtensionsAtAuthoredSchemaPathsOnly() {
        val schema = JsonSchema(Json.parseToJsonElement("""
            {"type":"object","properties":{
              "a/b":{"type":"string","transform":["trim"]},
              "transform":{"type":"string"},
              "defaults":{"type":"object","dynamicDefaults":{"today":{"func":"date"}}},
              "literal":{"const":{"transform":["trim"]}}},
              "allOf":[{"properties":{"x~y":{"type":"string","transform":["toUpperCase"]}}}]}
        """).jsonObject)
        val diagnostics = validatorProfileDiagnostics(schema)
        assertEquals(setOf(
            "/properties/a~1b/transform",
            "/properties/defaults/dynamicDefaults",
            "/allOf/0/properties/x~0y/transform",
        ), diagnostics.map { it.details["schemaPath"] }.toSet())
        assertEquals(listOf("dynamicDefaults", "transform", "transform"),
            diagnostics.map { it.details["keyword"].toString() }.sorted())
        assertEquals(listOf("validator.unsupportedKeyword"), diagnostics.map { it.code }.distinct())
        assertEquals(listOf(UiDiagnosticSeverity.Warning), diagnostics.map { it.severity }.distinct())
    }

    @Test
    fun reportsGeneralDataReferencesButNotSupportedTemporalBoundsOrPropertyNames() {
        val schema = JsonSchema(Json.parseToJsonElement("""
            {"type":"object","properties":{
              "age":{"type":"integer","minimum":{"${'$'}data":"1/minAge"}},
              "minimum":{"type":"integer"},
              "meeting":{"type":"string","format":"date",
                "formatMinimum":{"${'$'}data":"1/earliest"}},
              "literal":{"type":"object","properties":{
                "${'$'}data":{"type":"string"}}}
            },"allOf":[{"required":{"${'$'}data":"1/requiredFields"}}]}
        """).jsonObject)
        val diagnostics = validatorProfileDiagnostics(schema)
        assertEquals(setOf(
            "/properties/age/minimum/${'$'}data",
            "/allOf/0/required/${'$'}data",
        ), diagnostics.map { it.details["schemaPath"] }.toSet())
        assertEquals(setOf("${'$'}data"), diagnostics.map { it.details["keyword"] }.toSet())
    }
}
