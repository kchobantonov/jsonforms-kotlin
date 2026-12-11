package com.chobantonov.jsonfroms.examples.compose

import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.setValue
import androidx.compose.ui.test.ExperimentalTestApi
import androidx.compose.ui.test.onNodeWithText
import androidx.compose.ui.test.performClick
import androidx.compose.ui.test.v2.runComposeUiTest
import com.chobantonov.jsonfroms.compose.JsonForms
import com.chobantonov.jsonfroms.core.diagnostics.UiDiagnostic
import com.chobantonov.jsonfroms.core.diagnostics.UiDiagnosticReporter
import com.chobantonov.jsonfroms.core.diagnostics.UiDiagnosticReporterConfigKey
import com.chobantonov.jsonfroms.core.models.ControlElement
import com.chobantonov.jsonfroms.core.models.JsonSchema
import com.chobantonov.jsonfroms.core.store.JsonFormsI18nState
import com.chobantonov.jsonfroms.core.validation.OptimumCodeJsonSchemaValidator
import com.chobantonov.jsonfroms.examples.getBuiltInExamples
import com.chobantonov.jsonfroms.extended.renderers.cupertinoExtendedRenderers
import com.chobantonov.jsonfroms.extended.renderers.materialExtendedRenderers
import kotlin.test.Test
import kotlin.test.assertEquals
import kotlinx.serialization.json.Json
import kotlinx.serialization.json.JsonElement
import kotlinx.serialization.json.jsonObject

@OptIn(ExperimentalTestApi::class)
class ValidatorProfileFixtureUiTest {
    private fun fixture() = getBuiltInExamples().first { it.name == "spec-validator-profile" }

    @Test fun importedMessagesPreserveUnderlyingKeywordAndPath() {
        val example = fixture()
        val original = example.data
        val errors = OptimumCodeJsonSchemaValidator().validate(requireNotNull(example.schema), original)
        val named = errors.associateBy { it.keyword to it.instancePath }
        assertEquals("minLength", named.getValue("minLength" to "/fullName").keyword)
        assertEquals("maximum", named.getValue("maximum" to "/seats").keyword)
        assertEquals("pattern", named.getValue("pattern" to "/reference").keyword)
        assertEquals("nicknameRequired", named.getValue("required" to "/spoken").message)
        assertEquals("tooYoung", named.getValue("minimum" to "/spoken/age").message)
        assertEquals("A postcode is four digits, like 1010.",
            named.getValue("pattern" to "/spoken/postcode").message)
        assertEquals(original, example.data)
    }

    @Test fun materialImportedMessagesTranslateOnLocaleChange() = messages(false)
    @Test fun cupertinoImportedMessagesTranslateOnLocaleChange() = messages(true)
    @Test fun materialReportsUnsupportedValidatorKeywordsWithoutWriting() = diagnostics(false)
    @Test fun cupertinoReportsUnsupportedValidatorKeywordsWithoutWriting() = diagnostics(true)
    @Test fun materialReportsUnsupportedDataReferenceWithoutWriting() = dataReference(false)
    @Test fun cupertinoReportsUnsupportedDataReferenceWithoutWriting() = dataReference(true)

    private fun dataReference(cupertino: Boolean) = runComposeUiTest {
        val schema = JsonSchema(Json.parseToJsonElement("""
            {"type":"object","properties":{"age":{"type":"integer",
              "minimum":{"${'$'}data":"1/minAge"}},"minAge":{"type":"integer"}}}
        """).jsonObject)
        val original = Json.parseToJsonElement("""{"age":17,"minAge":18}""")
        val reports = mutableListOf<UiDiagnostic>()
        var data by mutableStateOf<JsonElement>(original)
        var writes = 0
        val reporter = UiDiagnosticReporter(reports::add)
        setContent {
            JsonForms(data = data, schema = schema,
                uischema = ControlElement("#/properties/age"),
                config = mapOf(UiDiagnosticReporterConfigKey to reporter),
                renderers = if (cupertino) cupertinoExtendedRenderers else materialExtendedRenderers,
                onChange = { data = it.data; writes++ })
        }
        runOnIdle {
            val unsupported = reports.filter { it.code == "validator.unsupportedKeyword" }
            assertEquals(listOf("/properties/age/minimum/${'$'}data"),
                unsupported.map { it.details["schemaPath"] })
            assertEquals(original, data)
            assertEquals(0, writes)
        }
    }

    private fun diagnostics(cupertino: Boolean) = runComposeUiTest {
        val example = fixture()
        val reports = mutableListOf<UiDiagnostic>()
        var data by mutableStateOf<JsonElement>(example.data)
        var writes = 0
        setContent {
            JsonForms(data = data, schema = example.schema, uischema = example.uischema,
                config = example.config + (UiDiagnosticReporterConfigKey to UiDiagnosticReporter(reports::add)),
                renderers = if (cupertino) cupertinoExtendedRenderers else materialExtendedRenderers,
                onChange = { data = it.data; writes++ })
        }
        runOnIdle {
            val unsupported = reports.filter { it.code == "validator.unsupportedKeyword" }
            assertEquals(setOf(
                "/properties/tidy/properties/code/transform",
                "/properties/tidy/properties/town/transform",
                "/properties/tidy/properties/note/transform",
                "/properties/tidy/properties/level/transform",
                "/properties/defaults/dynamicDefaults",
                "/properties/request/dynamicDefaults",
                "/properties/computed/dynamicDefaults",
            ), unsupported.map { it.details["schemaPath"] }.toSet())
            assertEquals(7, unsupported.size)
            assertEquals(example.data, data)
            assertEquals(0, writes)
        }
    }

    private fun messages(cupertino: Boolean) = runComposeUiTest {
        val example = fixture()
        var locale by mutableStateOf("en")
        var data by mutableStateOf<JsonElement>(example.data)
        var changes = 0
        setContent {
            val translations = example.localizedTranslations.getValue(locale)
            JsonForms(data = data, schema = example.schema, uischema = example.uischema,
                config = example.config,
                renderers = if (cupertino) cupertinoExtendedRenderers else materialExtendedRenderers,
                i18n = JsonFormsI18nState(locale = locale,
                    translate = { key, fallback, _ -> translations[key] ?: fallback }),
                onChange = { data = it.data; changes++ })
        }
        onNodeWithText("Messages in the schema").performClick()
        onNodeWithText("Please choose a nickname.").assertExists()
        onNodeWithText("Enrolment is open from 16.").assertExists()
        onNodeWithText("A postcode is four digits, like 1010.").assertExists()
        runOnIdle { locale = "bg" }
        onNodeWithText("Моля, изберете псевдоним.").assertExists()
        onNodeWithText("Записването е от 16 години.").assertExists()
        runOnIdle {
            assertEquals(example.data, data)
            assertEquals(0, changes)
        }
    }
}
