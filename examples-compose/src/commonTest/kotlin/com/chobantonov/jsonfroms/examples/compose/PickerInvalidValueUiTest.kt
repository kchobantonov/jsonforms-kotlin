package com.chobantonov.jsonfroms.examples.compose

import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.setValue
import androidx.compose.ui.test.ExperimentalTestApi
import androidx.compose.ui.test.onNodeWithContentDescription
import androidx.compose.ui.test.onNodeWithText
import androidx.compose.ui.test.performClick
import androidx.compose.ui.test.v2.runComposeUiTest
import com.chobantonov.jsonfroms.compose.JsonForms
import com.chobantonov.jsonfroms.core.models.ControlElement
import com.chobantonov.jsonfroms.core.models.JsonSchema
import com.chobantonov.jsonfroms.extended.renderers.cupertinoExtendedRenderers
import com.chobantonov.jsonfroms.extended.renderers.materialExtendedRenderers
import kotlinx.serialization.json.Json
import kotlinx.serialization.json.JsonElement
import kotlinx.serialization.json.jsonObject
import kotlin.test.Test
import kotlin.test.assertEquals

@OptIn(ExperimentalTestApi::class)
class PickerInvalidValueUiTest {
    @Test fun materialColorClosesStalePickerOnExternalObjectReplacement() = externalReplacement(false, "color")
    @Test fun cupertinoColorClosesStalePickerOnExternalObjectReplacement() = externalReplacement(true, "color")
    @Test fun materialDurationClosesStalePickerOnExternalObjectReplacement() = externalReplacement(false, "duration")
    @Test fun cupertinoDurationClosesStalePickerOnExternalObjectReplacement() = externalReplacement(true, "duration")
    @Test fun materialCronClosesStalePickerOnExternalObjectReplacement() = externalReplacement(false, "cron")
    @Test fun cupertinoCronClosesStalePickerOnExternalObjectReplacement() = externalReplacement(true, "cron")

    private fun externalReplacement(cupertino: Boolean, format: String) = runComposeUiTest {
        val schema = JsonSchema(Json.parseToJsonElement("""{
          "type":"object","properties":{"value":{"type":"string","format":"$format"}}
        }""").jsonObject)
        var data by mutableStateOf<JsonElement>(Json.parseToJsonElement("""{"value":{"raw":true}}"""))
        var writes = 0
        setContent {
            JsonForms(
                data = data, schema = schema,
                uischema = ControlElement("#/properties/value"),
                renderers = if (cupertino) cupertinoExtendedRenderers else materialExtendedRenderers,
                onChange = { data = it.data; writes++ },
            )
        }
        val openLabel = when (format) {
            "color" -> "Choose color"
            "duration" -> "Choose duration"
            else -> "Choose schedule"
        }
        onNodeWithContentDescription(openLabel).performClick()
        if (format == "color") onNodeWithContentDescription("Saturation and brightness").assertExists()
        else onNodeWithText("Apply").assertExists()
        runOnIdle { data = Json.parseToJsonElement("""{"value":{"raw":false}}""") }
        onNodeWithText("Invalid value: {\"raw\":false}").assertExists()
        if (format == "color") onNodeWithContentDescription("Saturation and brightness").assertDoesNotExist()
        else onNodeWithText("Apply").assertDoesNotExist()
        runOnIdle { assertEquals(0, writes) }
    }

}
