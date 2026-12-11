package com.chobantonov.jsonfroms.examples.compose

import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.setValue
import androidx.compose.ui.semantics.SemanticsProperties
import androidx.compose.ui.test.ExperimentalTestApi
import androidx.compose.ui.test.onNodeWithContentDescription
import androidx.compose.ui.test.onNodeWithText
import androidx.compose.ui.test.v2.runComposeUiTest
import com.chobantonov.jsonfroms.compose.JsonForms
import com.chobantonov.jsonfroms.core.models.ControlElement
import com.chobantonov.jsonfroms.core.models.JsonSchema
import com.chobantonov.jsonfroms.core.store.JsonFormsI18nState
import com.chobantonov.jsonfroms.cupertino.renderers.cupertinoRenderers
import com.chobantonov.jsonfroms.material.renderers.materialRenderers
import kotlinx.serialization.json.Json
import kotlinx.serialization.json.JsonPrimitive
import kotlinx.serialization.json.jsonObject
import kotlin.test.Test
import kotlin.test.assertEquals

@OptIn(ExperimentalTestApi::class)
class RequiredArrayLayoutConfigUiTest {
    @Test fun materialArrayHeaderUsesStrictLocalThenGlobalRequiredMarker() = scenario(false)
    @Test fun cupertinoArrayHeaderUsesStrictLocalThenGlobalRequiredMarker() = scenario(true)

    private fun scenario(cupertino: Boolean) = runComposeUiTest {
        val schema = JsonSchema(Json.parseToJsonElement(
            """{"type":"object","properties":{"rows":{"title":"Rows","type":"array","items":{"type":"object","properties":{"name":{"type":"string"}}}}},"required":["rows"]}"""
        ).jsonObject)
        var globalHide by mutableStateOf(JsonPrimitive(true))
        var localHide by mutableStateOf<JsonPrimitive?>(null)
        var locale by mutableStateOf("en")
        var writes = 0
        setContent {
            JsonForms(
                data = Json.parseToJsonElement("""{"rows":[{"name":"Ada"}]}"""), schema = schema,
                uischema = ControlElement("#/properties/rows", options =
                    mapOf("detail" to Json.parseToJsonElement(
                        """{"type":"Control","scope":"#/properties/name"}"""
                    )) + (localHide?.let { mapOf("hideRequiredAsterisk" to it) } ?: emptyMap())),
                config = mapOf("hideRequiredAsterisk" to globalHide),
                i18n = JsonFormsI18nState(locale = locale),
                renderers = if (cupertino) cupertinoRenderers else materialRenderers,
                onChange = { writes++ },
            )
        }
        onNodeWithText("Rows*").assertDoesNotExist()
        onNodeWithContentDescription("Add item").assertExists()
        assertEquals("Required field", onNodeWithContentDescription("Add item")
            .fetchSemanticsNode().config[SemanticsProperties.StateDescription])
        runOnIdle { locale = "bg-BG" }
        onNodeWithContentDescription("Add item").assertDoesNotExist()
        assertEquals("Задължително поле", onNodeWithContentDescription("Добави елемент")
            .fetchSemanticsNode().config[SemanticsProperties.StateDescription])
        runOnIdle { localHide = JsonPrimitive(false) }
        onNodeWithText("Rows*").assertExists()
        runOnIdle { localHide = JsonPrimitive(true); globalHide = JsonPrimitive(false) }
        onNodeWithText("Rows*").assertDoesNotExist()
        runOnIdle { localHide = null }
        onNodeWithText("Rows*").assertExists()
        assertEquals(0, writes)
    }
}
