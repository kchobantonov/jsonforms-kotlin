package com.chobantonov.jsonfroms.examples.compose

import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.setValue
import androidx.compose.ui.test.ExperimentalTestApi
import androidx.compose.ui.test.onNodeWithContentDescription
import androidx.compose.ui.test.onAllNodesWithContentDescription
import androidx.compose.ui.test.onFirst
import androidx.compose.ui.test.onLast
import androidx.compose.ui.test.onNodeWithText
import androidx.compose.ui.test.performClick
import androidx.compose.ui.test.v2.runComposeUiTest
import com.chobantonov.jsonfroms.compose.JsonForms
import com.chobantonov.jsonfroms.core.models.ControlElement
import com.chobantonov.jsonfroms.core.models.JsonSchema
import com.chobantonov.jsonfroms.core.store.JsonFormsI18nState
import com.chobantonov.jsonfroms.cupertino.renderers.cupertinoRenderers
import com.chobantonov.jsonfroms.material.renderers.materialRenderers
import kotlinx.serialization.json.Json
import kotlinx.serialization.json.JsonObject
import kotlinx.serialization.json.jsonObject
import kotlin.test.Test
import kotlin.test.assertEquals

@OptIn(ExperimentalTestApi::class)
class AdditionalPropertyConfirmationPolicyUiTest {
    @Test fun materialRendererAlwaysAndElementNeverOverrideGlobalNever() = precedence(false)
    @Test fun cupertinoRendererAlwaysAndElementNeverOverrideGlobalNever() = precedence(true)
    @Test fun materialRendererNeverOverridesGlobalAlwaysForComplexValue() = rendererNever(false)
    @Test fun cupertinoRendererNeverOverridesGlobalAlwaysForComplexValue() = rendererNever(true)
    @Test fun materialComplexFallbackUsesDiscardedValue() = complexFallback(false)
    @Test fun cupertinoComplexFallbackUsesDiscardedValue() = complexFallback(true)
    @Test fun materialAdditionalPropertyDialogUsesTranslatedCatalog() = translatedDialog(false)
    @Test fun cupertinoAdditionalPropertyDialogUsesTranslatedCatalog() = translatedDialog(true)

    private fun precedence(cupertino: Boolean) = runComposeUiTest {
        val schema = JsonSchema(Json.parseToJsonElement(
            """{"type":"object","additionalProperties":true}"""
        ).jsonObject)
        val original = Json.parseToJsonElement("""{"item":0}""").jsonObject
        var data by mutableStateOf(original)
        var elementNever by mutableStateOf(false)
        var changes = 0
        val confirmation = Json.parseToJsonElement("""{
            "confirmation":{
                "default":"never",
                "renderers":{"additionalProperties":{"delete":"always"}}
            }
        }""").jsonObject
        setContent {
            JsonForms(
                data = data, schema = schema,
                uischema = ControlElement("#", options = if (elementNever) mapOf(
                    "confirmation" to Json.parseToJsonElement("""{"delete":"never"}"""),
                ) else emptyMap()),
                config = mapOf("jsonformsExtended" to confirmation),
                renderers = if (cupertino) cupertinoRenderers else materialRenderers,
                onChange = { changes++; data = it.data.jsonObject },
            )
        }

        onNodeWithContentDescription("Delete button").performClick()
        onNodeWithText("Delete this value?").assertExists()
        onNodeWithText("No").performClick()
        assertEquals(original, data)
        assertEquals(0, changes)

        runOnIdle { elementNever = true }
        onNodeWithContentDescription("Delete button").performClick()
        onNodeWithText("Delete this value?").assertDoesNotExist()
        assertEquals(JsonObject(emptyMap()), data)
        assertEquals(1, changes)
    }

    private fun rendererNever(cupertino: Boolean) = runComposeUiTest {
        val schema = JsonSchema(Json.parseToJsonElement(
            """{"type":"object","additionalProperties":{"type":"object"}}"""
        ).jsonObject)
        var data by mutableStateOf(Json.parseToJsonElement(
            """{"item":{"name":"Ada"}}""").jsonObject)
        val confirmation = Json.parseToJsonElement("""{
            "confirmation":{
                "default":"always",
                "renderers":{"additionalProperties":{"delete":"never"}}
            }
        }""").jsonObject
        setContent {
            JsonForms(
                data = data, schema = schema, uischema = ControlElement("#"),
                config = mapOf("jsonformsExtended" to confirmation),
                renderers = if (cupertino) cupertinoRenderers else materialRenderers,
                onChange = { data = it.data.jsonObject },
            )
        }

        onNodeWithContentDescription("Delete button").performClick()
        onNodeWithText("Delete this value?").assertDoesNotExist()
        assertEquals(JsonObject(emptyMap()), data)
    }

    private fun complexFallback(cupertino: Boolean) = runComposeUiTest {
        val schema = JsonSchema(Json.parseToJsonElement(
            """{"type":"object","additionalProperties":true}"""
        ).jsonObject)
        var data by mutableStateOf(Json.parseToJsonElement("""{"item":null}""").jsonObject)
        setContent {
            JsonForms(
                data = data, schema = schema, uischema = ControlElement("#"),
                renderers = if (cupertino) cupertinoRenderers else materialRenderers,
                onChange = { data = it.data.jsonObject },
            )
        }

        for (old in listOf("null", "false", "0", "\"\"", "{}", "[]")) {
            runOnIdle { data = Json.parseToJsonElement("""{"item":$old}""").jsonObject }
            onAllNodesWithContentDescription("Delete button").onFirst().performClick()
            onNodeWithText("Delete this value?").assertDoesNotExist()
            assertEquals(JsonObject(emptyMap()), data, old)
        }
        for (old in listOf("{\"nested\":null}", "[1]")) {
            val original = Json.parseToJsonElement("""{"item":$old}""").jsonObject
            runOnIdle { data = original }
            onAllNodesWithContentDescription("Delete button").onLast().performClick()
            onNodeWithText("Delete this value?").assertExists()
            onNodeWithText("No").performClick()
            assertEquals(original, data, old)
        }
    }

    private fun translatedDialog(cupertino: Boolean) = runComposeUiTest {
        val schema = JsonSchema(Json.parseToJsonElement(
            """{"type":"object","additionalProperties":{"type":"object"}}"""
        ).jsonObject)
        val original = Json.parseToJsonElement("""{"item":{"name":"Ada"}}""").jsonObject
        var data by mutableStateOf(original)
        val messages = mapOf(
            "confirm.delete.title" to "Да се изтрие ли стойността?",
            "confirm.delete.message" to "Стойността ще бъде премахната.",
            "confirm.decline" to "Не",
            "confirm.accept" to "Да",
        )
        setContent {
            JsonForms(
                data = data, schema = schema, uischema = ControlElement("#"),
                renderers = if (cupertino) cupertinoRenderers else materialRenderers,
                i18n = JsonFormsI18nState(locale = "bg", translate = { key, fallback, _ ->
                    messages[key] ?: fallback
                }),
                onChange = { data = it.data.jsonObject },
            )
        }

        onAllNodesWithContentDescription("Delete button").onLast().performClick()
        onNodeWithText("Да се изтрие ли стойността?").assertExists()
        onNodeWithText("Стойността ще бъде премахната.").assertExists()
        onNodeWithText("Не").performClick()
        assertEquals(original, data)
    }
}
