package com.chobantonov.jsonfroms.examples.compose

import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.setValue
import androidx.compose.ui.test.ExperimentalTestApi
import androidx.compose.ui.test.onNodeWithText
import androidx.compose.ui.test.v2.runComposeUiTest
import com.chobantonov.jsonfroms.compose.JsonForms
import com.chobantonov.jsonfroms.core.models.ControlElement
import com.chobantonov.jsonfroms.core.models.JsonSchema
import com.chobantonov.jsonfroms.core.store.JsonFormsI18nState
import com.chobantonov.jsonfroms.core.store.Translator
import com.chobantonov.jsonfroms.cupertino.renderers.cupertinoRenderers
import com.chobantonov.jsonfroms.material.renderers.materialRenderers
import kotlinx.serialization.json.Json
import kotlinx.serialization.json.JsonPrimitive
import kotlinx.serialization.json.jsonObject
import kotlin.test.Test
import kotlin.test.assertEquals

@OptIn(ExperimentalTestApi::class)
class ArrayEmptyStateUiTest {
    @Test fun materialExpandableLocalizesEmptyState() = scenario(false, false)
    @Test fun cupertinoExpandableLocalizesEmptyState() = scenario(true, false)
    @Test fun materialNestedArrayLocalizesEmptyState() = scenario(false, true)
    @Test fun cupertinoNestedArrayLocalizesEmptyState() = scenario(true, true)

    private fun scenario(cupertino: Boolean, nested: Boolean) = runComposeUiTest {
        val item = if (nested)
            """{"type":"object","properties":{"address":{"type":"object","properties":{"city":{"type":"string"}}}}}"""
        else """{"type":"object","properties":{"name":{"type":"string"}}}"""
        val schema = JsonSchema(Json.parseToJsonElement(
            """{"type":"object","properties":{"rows":{"type":"array","items":$item}}}"""
        ).jsonObject)
        val data = Json.parseToJsonElement("""{"rows":[]}""")
        val options = if (nested) emptyMap() else mapOf("detail" to JsonPrimitive("GENERATE"))
        var locale by mutableStateOf("en")
        var override by mutableStateOf(false)
        var writes = 0
        setContent {
            JsonForms(
                data = data, schema = schema,
                uischema = ControlElement("#/properties/rows", options = options),
                i18n = JsonFormsI18nState(locale = locale, translate = Translator { key, fallback, _ ->
                    if (override && key == "rows.noDataMessage") "Празни редове" else fallback
                }),
                renderers = if (cupertino) cupertinoRenderers else materialRenderers,
                onChange = { writes++ },
            )
        }
        onNodeWithText("No data").assertExists()
        runOnIdle { locale = "bg-BG" }
        onNodeWithText("No data").assertDoesNotExist()
        onNodeWithText("Няма данни").assertExists()
        runOnIdle { override = true }
        onNodeWithText("Няма данни").assertDoesNotExist()
        onNodeWithText("Празни редове").assertExists()
        assertEquals(0, writes)
    }
}
