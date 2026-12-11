package com.chobantonov.jsonfroms.examples.compose

import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.setValue
import androidx.compose.ui.test.ExperimentalTestApi
import androidx.compose.ui.test.hasSetTextAction
import androidx.compose.ui.test.hasText
import androidx.compose.ui.test.onFirst
import androidx.compose.ui.test.onAllNodesWithText
import androidx.compose.ui.test.onNodeWithText
import androidx.compose.ui.test.performClick
import androidx.compose.ui.test.performScrollTo
import androidx.compose.ui.test.performTextReplacement
import androidx.compose.ui.test.v2.runComposeUiTest
import com.chobantonov.jsonfroms.compose.JsonForms
import com.chobantonov.jsonfroms.core.models.ControlElement
import com.chobantonov.jsonfroms.cupertino.renderers.cupertinoRenderers
import com.chobantonov.jsonfroms.examples.getBuiltInExamples
import com.chobantonov.jsonfroms.material.renderers.materialRenderers
import kotlin.test.Test
import kotlin.test.assertEquals
import kotlin.test.assertFalse
import kotlinx.serialization.json.JsonNull
import kotlinx.serialization.json.JsonPrimitive
import kotlinx.serialization.json.jsonObject

@OptIn(ExperimentalTestApi::class)
class MixedControlFixtureUiTest {
    @Test fun materialImportedScalarTypeAndValue() = scalarTypeAndValue(false)
    @Test fun cupertinoImportedScalarTypeAndValue() = scalarTypeAndValue(true)
    @Test fun materialImportedNumericEditorIntent() = numericEditorIntent(false)
    @Test fun cupertinoImportedNumericEditorIntent() = numericEditorIntent(true)
    @Test fun materialImportedMissingAndExplicitNull() = missingAndExplicitNull(false)
    @Test fun cupertinoImportedMissingAndExplicitNull() = missingAndExplicitNull(true)
    @Test fun materialImportedInvalidTypeRequiresExplicitChange() = invalidType(false)
    @Test fun cupertinoImportedInvalidTypeRequiresExplicitChange() = invalidType(true)
    @Test fun materialImportedStructuredCategoryEditsSharedPayload() = structuredCategory(false)
    @Test fun cupertinoImportedStructuredCategoryEditsSharedPayload() = structuredCategory(true)

    private fun scalarTypeAndValue(cupertino: Boolean) = runComposeUiTest {
        val fixture = getBuiltInExamples().first { it.name == "spec-mixed-control" }
        var data by mutableStateOf(fixture.data)
        var changes = 0
        setContent {
            JsonForms(data = data, schema = fixture.schema,
                uischema = ControlElement("#/properties/label"), config = fixture.config,
                renderers = if (cupertino) cupertinoRenderers else materialRenderers,
                onChange = { data = it.data; changes++ })
        }
        onNodeWithText("String").assertExists()
        assertEquals(JsonPrimitive("Priority handling"), data.jsonObject["label"])
        assertEquals(0, changes)
        onAllNodes(hasSetTextAction()).onFirst().performTextReplacement("Priority ready")
        assertEquals(JsonPrimitive("Priority ready"), data.jsonObject["label"])
        assertEquals(1, changes)
        onNodeWithText("String").performClick()
        onNodeWithText("Boolean").performClick()
        if (onAllNodes(hasText("Change this type?")).fetchSemanticsNodes().isNotEmpty()) {
            onNodeWithText("Yes").performClick()
        }
        assertEquals(JsonPrimitive(false), data.jsonObject["label"])
        assertEquals(2, changes)
    }

    private fun numericEditorIntent(cupertino: Boolean) = runComposeUiTest {
        val fixture = getBuiltInExamples().first { it.name == "spec-mixed-control" }
        var data by mutableStateOf(fixture.data)
        var changes = 0
        setContent {
            JsonForms(data = data, schema = fixture.schema,
                uischema = ControlElement("#/properties/quantity"), config = fixture.config,
                renderers = if (cupertino) cupertinoRenderers else materialRenderers,
                onChange = { data = it.data; changes++ })
        }
        onNodeWithText("Integer").assertExists()
        assertEquals(JsonPrimitive(2), data.jsonObject["quantity"])
        onNodeWithText("Integer").performClick()
        onNodeWithText("Number").performClick()
        onNodeWithText("Change this type?").assertDoesNotExist()
        assertEquals(JsonPrimitive(2), data.jsonObject["quantity"])
        assertEquals(0, changes)
        onAllNodes(hasSetTextAction()).onFirst().performTextReplacement("2.5")
        assertEquals(JsonPrimitive(2.5), data.jsonObject["quantity"])
        assertEquals(1, changes)
    }

    private fun missingAndExplicitNull(cupertino: Boolean) = runComposeUiTest {
        val fixture = getBuiltInExamples().first { it.name == "spec-mixed-control" }
        var data by mutableStateOf(fixture.data)
        var changes = 0
        var scope by mutableStateOf("#/properties/surcharge")
        setContent {
            JsonForms(data = data, schema = fixture.schema,
                uischema = ControlElement(scope), config = fixture.config,
                renderers = if (cupertino) cupertinoRenderers else materialRenderers,
                onChange = { data = it.data; changes++ })
        }
        onNodeWithText("Null").assertExists()
        assertEquals(JsonNull, data.jsonObject["surcharge"])
        assertFalse("reference" in data.jsonObject)
        assertEquals(0, changes)
        runOnIdle { scope = "#/properties/reference" }
        onNodeWithText("Select a type").performClick()
        onNodeWithText("Null").performClick()
        assertEquals(JsonNull, data.jsonObject["reference"])
        assertEquals(JsonNull, data.jsonObject["surcharge"])
        assertEquals(1, changes)
    }

    private fun invalidType(cupertino: Boolean) = runComposeUiTest {
        val fixture = getBuiltInExamples().first { it.name == "spec-mixed-control" }
        var data by mutableStateOf(fixture.data)
        var changes = 0
        setContent {
            JsonForms(data = data, schema = fixture.schema,
                uischema = ControlElement("#/properties/priority"), config = fixture.config,
                renderers = if (cupertino) cupertinoRenderers else materialRenderers,
                onChange = { data = it.data; changes++ })
        }
        onNodeWithText("String").assertExists()
        assertEquals(JsonPrimitive(true), data.jsonObject["priority"])
        assertEquals(0, changes)
        onNodeWithText("String").performClick()
        onNodeWithText("Number").performClick()
        if (onAllNodes(hasText("Change this type?")).fetchSemanticsNodes().isNotEmpty()) {
            onNodeWithText("Yes").performClick()
        }
        assertEquals(JsonPrimitive(0), data.jsonObject["priority"])
        assertEquals(1, changes)
    }

    private fun structuredCategory(cupertino: Boolean) = runComposeUiTest {
        val fixture = getBuiltInExamples().first { it.name == "spec-mixed-control" }
        var data by mutableStateOf(fixture.data)
        var changes = 0
        setContent {
            JsonForms(data = data, schema = fixture.schema, uischema = fixture.uischema,
                config = fixture.config,
                renderers = if (cupertino) cupertinoRenderers else materialRenderers,
                onChange = { data = it.data; changes++ })
        }
        val category = onNodeWithText("Structured values")
        if (cupertino) category.performScrollTo()
        category.performClick()
        onAllNodesWithText("Nested fields").onFirst().assertExists()
        onAllNodesWithText("Tree navigation").onFirst().assertExists()
        onAllNodesWithText("JSON code").onFirst().assertExists()
        assertEquals(JsonPrimitive("Cascade Supplies"),
            data.jsonObject.getValue("payload").jsonObject["supplier"])
        assertEquals(0, changes)
        onAllNodes(hasSetTextAction() and hasText("Cascade Supplies")).onFirst()
            .performTextReplacement("Cascade Logistics")
        assertEquals(JsonPrimitive("Cascade Logistics"),
            data.jsonObject.getValue("payload").jsonObject["supplier"])
        assertEquals(1, changes)
    }
}
