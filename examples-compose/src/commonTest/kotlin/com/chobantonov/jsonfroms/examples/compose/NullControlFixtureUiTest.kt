package com.chobantonov.jsonfroms.examples.compose

import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.setValue
import androidx.compose.ui.test.ExperimentalTestApi
import androidx.compose.ui.test.hasClickAction
import androidx.compose.ui.test.onLast
import androidx.compose.ui.test.onNodeWithText
import androidx.compose.ui.test.performClick
import androidx.compose.ui.test.v2.runComposeUiTest
import com.chobantonov.jsonfroms.compose.JsonForms
import com.chobantonov.jsonfroms.examples.getBuiltInExamples
import com.chobantonov.jsonfroms.extended.renderers.cupertinoExtendedRenderers
import com.chobantonov.jsonfroms.extended.renderers.materialExtendedRenderers
import kotlin.test.Test
import kotlin.test.assertEquals
import kotlin.test.assertFalse
import kotlinx.serialization.json.JsonNull
import kotlinx.serialization.json.JsonPrimitive
import kotlinx.serialization.json.jsonObject

@OptIn(ExperimentalTestApi::class)
class NullControlFixtureUiTest {
    @Test fun materialImportedNullStatesAndRequiredRepair() = importedNullStates(false)
    @Test fun cupertinoImportedNullStatesAndRequiredRepair() = importedNullStates(true)

    private fun importedNullStates(cupertino: Boolean) = runComposeUiTest {
        val fixture = getBuiltInExamples().first { it.name == "spec-null-control" }
        var data by mutableStateOf(fixture.data)
        var changes = 0
        setContent {
            JsonForms(data = data, schema = fixture.schema, uischema = fixture.uischema,
                config = fixture.config,
                renderers = if (cupertino) cupertinoExtendedRenderers else materialExtendedRenderers,
                onChange = { data = it.data; changes++ })
        }

        onNodeWithText("Explicit null").performClick()
        onNodeWithText("No surcharge applies").assertExists()
        onNodeWithText("No exceptions declared*").assertExists()
        onNodeWithText("Additional approval not required").assertExists()
        onNodeWithText("Invalid value: \"n/a\"").assertExists()
        assertEquals(JsonNull, data.jsonObject["noSurcharge"])
        assertFalse("exceptionsChecked" in data.jsonObject)
        assertEquals(JsonPrimitive("n/a"), data.jsonObject["legacyApproval"])
        assertEquals(0, changes)

        onAllNodes(hasClickAction()).onLast().performClick()
        assertEquals(JsonNull, data.jsonObject["legacyApproval"])
        assertEquals(1, changes)
        onNodeWithText("Invalid value: \"n/a\"").assertDoesNotExist()

        val clickCount = onAllNodes(hasClickAction()).fetchSemanticsNodes().size
        onAllNodes(hasClickAction())[clickCount - 2].performClick()
        assertEquals(JsonNull, data.jsonObject["exceptionsChecked"])
        assertEquals(2, changes)

        onNodeWithText("Other empty values").performClick()
        onNodeWithText("Review note").assertExists()
        onNodeWithText("Reference number").assertExists()
        onNodeWithText("Inspection remark").assertExists()
        assertEquals(JsonPrimitive(""), data.jsonObject["reviewNote"])
        assertFalse("referenceNumber" in data.jsonObject)
        assertEquals(JsonNull, data.jsonObject["inspectionRemark"])
        assertEquals(2, changes)
    }
}
