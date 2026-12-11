package com.chobantonov.jsonfroms.examples.compose

import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.setValue
import androidx.compose.ui.test.ExperimentalTestApi
import androidx.compose.ui.test.assert
import androidx.compose.ui.test.hasSetTextAction
import androidx.compose.ui.test.hasText
import androidx.compose.ui.test.onFirst
import androidx.compose.ui.test.onNodeWithContentDescription
import androidx.compose.ui.test.onNodeWithTag
import androidx.compose.ui.test.onNodeWithText
import androidx.compose.ui.test.performClick
import androidx.compose.ui.test.performTextReplacement
import androidx.compose.ui.test.v2.runComposeUiTest
import com.chobantonov.jsonfroms.compose.JsonForms
import com.chobantonov.jsonfroms.examples.StateProps
import com.chobantonov.jsonfroms.examples.getBuiltInExamples
import com.chobantonov.jsonfroms.extended.renderers.cupertinoExtendedRenderers
import com.chobantonov.jsonfroms.extended.renderers.materialExtendedRenderers
import com.russhwolf.settings.MapSettings
import kotlinx.serialization.json.Json
import kotlinx.serialization.json.JsonPrimitive
import kotlinx.serialization.json.JsonArray
import kotlinx.serialization.json.JsonNull
import kotlinx.serialization.json.jsonArray
import kotlinx.serialization.json.jsonObject
import kotlin.test.Test
import kotlin.test.assertEquals
import kotlin.test.assertFalse
import kotlin.test.assertNull

@OptIn(ExperimentalTestApi::class)
class JsonInferenceFixtureUiTest {
    @Test fun materialDemoDataEditorAppliesInferredObject() = demoDataEditor(false)
    @Test fun cupertinoDemoDataEditorAppliesInferredObject() = demoDataEditor(true)
    @Test fun materialAppliedObjectUsesInferredFormWithoutAuthoredSchema() = inferredObject(false)
    @Test fun cupertinoAppliedObjectUsesInferredFormWithoutAuthoredSchema() = inferredObject(true)
    @Test fun materialRootReplacementKeepsInferenceTransient() = rootReplacement(false)
    @Test fun cupertinoRootReplacementKeepsInferenceTransient() = rootReplacement(true)
    @Test fun materialExplicitEmptySchemaKeepsAllTypeChoices() = explicitEmptySchema(false)
    @Test fun cupertinoExplicitEmptySchemaKeepsAllTypeChoices() = explicitEmptySchema(true)
    @Test fun materialEmptySchemaSelectsEveryJsonType() = allJsonTypes(false)
    @Test fun cupertinoEmptySchemaSelectsEveryJsonType() = allJsonTypes(true)
    @Test fun materialEmptySchemaEditsNestedObjectWithoutShiftingSiblings() = nestedObject(false)
    @Test fun cupertinoEmptySchemaEditsNestedObjectWithoutShiftingSiblings() = nestedObject(true)
    @Test fun materialEmptySchemaEditsNestedArrayAtOriginalIndex() = nestedArray(false)
    @Test fun cupertinoEmptySchemaEditsNestedArrayAtOriginalIndex() = nestedArray(true)
    @Test fun materialHeterogeneousArrayEditsOriginalIndex() = heterogeneousArray(false)
    @Test fun cupertinoHeterogeneousArrayEditsOriginalIndex() = heterogeneousArray(true)

    private fun demoDataEditor(cupertino: Boolean) = runComposeUiTest {
        val fixture = getBuiltInExamples().first { it.name == "spec-json-inference" }
        var view by mutableStateOf(DemoUrlViewState(drawer = false, activePane = DemoPane.Data))
        val store = MapSettings()
        DemoPreferences(store).save(DemoSettings(
            uiStyle = if (cupertino) DemoUiStyle.Cupertino else DemoUiStyle.Material))
        setContent { ExamplesComposeApp(examples = listOf(fixture), settingsStore = store,
            browserViewState = view, onBrowserViewStateChange = { view = it }) }

        onAllNodes(hasSetTextAction()).onFirst()
            .performTextReplacement("""{"name":"Sample","active":true}""")
        onNodeWithContentDescription("Apply Data").performClick()
        runOnIdle { view = view.copy(activePane = DemoPane.Demo) }
        onAllNodes(hasSetTextAction() and hasText("Sample")).onFirst()
            .performTextReplacement("Updated")
        runOnIdle { view = view.copy(activePane = DemoPane.Data) }
        onAllNodes(hasSetTextAction() and hasText("Updated", substring = true)).onFirst()
            .assertExists()
        runOnIdle { view = view.copy(activePane = DemoPane.Schema) }
        onAllNodes(hasSetTextAction()).onFirst().assert(hasText(""))
    }

    private fun inferredObject(cupertino: Boolean) = runComposeUiTest {
        val fixture = getBuiltInExamples().first { it.name == "spec-json-inference" }
        var state by mutableStateOf(StateProps(
            data = fixture.data, dataProvided = fixture.dataProvided,
            schema = fixture.schema, uischema = fixture.uischema,
        ))
        var changes = 0
        assertNull(state.schema)
        assertFalse(state.dataProvided)
        assertEquals("", editorText(DemoPane.Schema, state))
        assertEquals("", editorText(DemoPane.Data, state))
        setContent {
            JsonForms(data = state.data, dataProvided = state.dataProvided,
                schema = state.schema, uischema = state.uischema,
                renderers = if (cupertino) cupertinoExtendedRenderers else materialExtendedRenderers,
                onChange = { state = state.copy(data = it.data, dataProvided = it.dataProvided); changes++ })
        }
        runOnIdle {
            state = applyEditorDraft(DemoPane.Data,
                """{"name":"Sample","active":true,"count":2}""", state).getOrThrow()
        }
        onAllNodes(hasSetTextAction() and hasText("Sample")).onFirst()
            .performTextReplacement("Updated")
        assertEquals(JsonPrimitive("Updated"), state.data.jsonObject["name"])
        assertEquals(JsonPrimitive(true), state.data.jsonObject["active"])
        assertEquals(JsonPrimitive(2), state.data.jsonObject["count"])
        assertNull(state.schema)
        assertEquals("", editorText(DemoPane.Schema, state))
        assertEquals(1, changes)
    }

    private fun rootReplacement(cupertino: Boolean) = runComposeUiTest {
        val fixture = getBuiltInExamples().first { it.name == "spec-json-inference" }
        var state by mutableStateOf(StateProps(
            data = fixture.data, dataProvided = fixture.dataProvided,
            schema = fixture.schema, uischema = fixture.uischema,
        ))
        var changes = 0
        setContent {
            JsonForms(data = state.data, dataProvided = state.dataProvided,
                schema = state.schema, uischema = state.uischema,
                renderers = if (cupertino) cupertinoExtendedRenderers else materialExtendedRenderers,
                onChange = { state = state.copy(data = it.data, dataProvided = it.dataProvided); changes++ })
        }
        runOnIdle { state = applyEditorDraft(DemoPane.Data, "42", state).getOrThrow() }
        onAllNodes(hasSetTextAction() and hasText("42")).onFirst().assertExists()
        assertEquals(JsonPrimitive(42), state.data)
        assertEquals("", editorText(DemoPane.Schema, state))
        runOnIdle { state = applyEditorDraft(DemoPane.Data, "\"hello\"", state).getOrThrow() }
        onAllNodes(hasSetTextAction() and hasText("hello")).onFirst()
            .performTextReplacement("world")
        assertEquals(JsonPrimitive("world"), state.data)
        assertEquals(1, changes)
        runOnIdle { state = applyEditorDraft(DemoPane.Data, "false", state).getOrThrow() }
        assertEquals(JsonPrimitive(false), state.data)
        assertEquals("", editorText(DemoPane.Schema, state))
        runOnIdle { state = applyEditorDraft(DemoPane.Data, "null", state).getOrThrow() }
        onNodeWithText("Set to null").assertExists()
        assertEquals("null", editorText(DemoPane.Data, state).trim())
        assertEquals("", editorText(DemoPane.Schema, state))
        runOnIdle { state = applyEditorDraft(DemoPane.Data, "", state).getOrThrow() }
        assertFalse(state.dataProvided)
        assertEquals("", editorText(DemoPane.Data, state))
        assertEquals("", editorText(DemoPane.Schema, state))
        assertEquals(1, changes)
    }

    private fun explicitEmptySchema(cupertino: Boolean) = runComposeUiTest {
        val fixture = getBuiltInExamples().first { it.name == "spec-json-editor" }
        var state by mutableStateOf(StateProps(
            data = fixture.data, dataProvided = fixture.dataProvided,
            schema = fixture.schema, uischema = fixture.uischema,
        ))
        var changes = 0
        assertFalse(state.dataProvided)
        assertEquals("{}", editorText(DemoPane.Schema, state).trim())
        setContent {
            JsonForms(data = state.data, dataProvided = state.dataProvided,
                schema = state.schema, uischema = state.uischema,
                renderers = if (cupertino) cupertinoExtendedRenderers else materialExtendedRenderers,
                onChange = { state = state.copy(data = it.data, dataProvided = it.dataProvided); changes++ })
        }
        onNodeWithText("Select a type").assertExists()
        onNodeWithText("Select a type").performClick()
        onNodeWithText("Array").performClick()
        assertEquals(JsonArray(emptyList()), state.data)
        assertEquals(1, changes)
        runOnIdle { state = applyEditorDraft(DemoPane.Data, """{"name":"Sample"}""", state).getOrThrow() }
        onNodeWithText("Object").assertExists()
        assertEquals("{}", editorText(DemoPane.Schema, state).trim())
        runOnIdle { state = applyEditorDraft(DemoPane.Data, "true", state).getOrThrow() }
        onNodeWithText("Boolean").assertExists()
        assertEquals("{}", editorText(DemoPane.Schema, state).trim())
        assertEquals(1, changes)
    }

    private fun allJsonTypes(cupertino: Boolean) = runComposeUiTest {
        val fixture = getBuiltInExamples().first { it.name == "spec-json-editor" }
        var state by mutableStateOf(StateProps(
            data = fixture.data, dataProvided = fixture.dataProvided,
            schema = fixture.schema, uischema = fixture.uischema,
        ))
        var changes = 0
        setContent {
            JsonForms(data = state.data, dataProvided = state.dataProvided,
                schema = state.schema, uischema = state.uischema,
                renderers = if (cupertino) cupertinoExtendedRenderers else materialExtendedRenderers,
                onChange = { state = state.copy(data = it.data, dataProvided = it.dataProvided); changes++ })
        }
        var selected = "Select a type"
        val choices = listOf(
            "String" to JsonPrimitive(""),
            "Integer" to JsonPrimitive(0),
            "Boolean" to JsonPrimitive(false),
            "Number" to JsonPrimitive(0),
            "Array" to JsonArray(emptyList()),
            "Object" to Json.parseToJsonElement("{}"),
            "Null" to JsonNull,
        )
        choices.forEachIndexed { index, (label, expected) ->
            onNodeWithText(selected).performClick()
            onNodeWithText(label).performClick()
            if (onAllNodes(hasText("Change this type?")).fetchSemanticsNodes().isNotEmpty()) {
                onNodeWithText("Yes").performClick()
            }
            assertEquals(expected, state.data, "Selecting $label must store its JSON default")
            assertEquals(index + 1, changes, "Selecting $label must dispatch once")
            assertEquals("{}", editorText(DemoPane.Schema, state).trim())
            onNodeWithText(label).assertExists()
            selected = label
        }
    }

    private fun nestedObject(cupertino: Boolean) = runComposeUiTest {
        val fixture = getBuiltInExamples().first { it.name == "spec-json-editor" }
        var state by mutableStateOf(StateProps(
            data = fixture.data, dataProvided = fixture.dataProvided,
            schema = fixture.schema, uischema = fixture.uischema,
        ))
        var changes = 0
        setContent {
            JsonForms(data = state.data, dataProvided = state.dataProvided,
                schema = state.schema, uischema = state.uischema,
                renderers = if (cupertino) cupertinoExtendedRenderers else materialExtendedRenderers,
                onChange = { state = state.copy(data = it.data, dataProvided = it.dataProvided); changes++ })
        }
        runOnIdle { state = applyEditorDraft(DemoPane.Data,
            """{"outer":{"name":"Ada","count":2},"flag":true}""", state).getOrThrow() }
        onNodeWithTag("mixed-tree-row-outer").performClick()
        onAllNodes(hasSetTextAction() and hasText("Ada")).onFirst()
            .performTextReplacement("Grace")
        assertEquals(Json.parseToJsonElement(
            """{"outer":{"name":"Grace","count":2},"flag":true}"""), state.data)
        assertEquals(1, changes)
        assertEquals("{}", editorText(DemoPane.Schema, state).trim())
    }

    private fun nestedArray(cupertino: Boolean) = runComposeUiTest {
        val fixture = getBuiltInExamples().first { it.name == "spec-json-editor" }
        var state by mutableStateOf(StateProps(
            data = fixture.data, dataProvided = fixture.dataProvided,
            schema = fixture.schema, uischema = fixture.uischema,
        ))
        var changes = 0
        setContent {
            JsonForms(data = state.data, dataProvided = state.dataProvided,
                schema = state.schema, uischema = state.uischema,
                renderers = if (cupertino) cupertinoExtendedRenderers else materialExtendedRenderers,
                onChange = { state = state.copy(data = it.data, dataProvided = it.dataProvided); changes++ })
        }
        runOnIdle { state = applyEditorDraft(DemoPane.Data,
            """{"outer":[1,"two",false,null],"flag":true}""", state).getOrThrow() }
        onNodeWithTag("mixed-tree-row-outer").performClick()
        onNodeWithText("Item 2", substring = true).performClick()
        onAllNodes(hasSetTextAction() and hasText("two")).onFirst()
            .performTextReplacement("second")
        assertEquals(Json.parseToJsonElement(
            """{"outer":[1,"second",false,null],"flag":true}"""), state.data)
        assertEquals(1, changes)
        assertEquals("{}", editorText(DemoPane.Schema, state).trim())
    }

    private fun heterogeneousArray(cupertino: Boolean) = runComposeUiTest {
        val fixture = getBuiltInExamples().first { it.name == "spec-json-inference" }
        var state by mutableStateOf(StateProps(
            data = fixture.data, dataProvided = fixture.dataProvided,
            schema = fixture.schema, uischema = fixture.uischema,
        ))
        var changes = 0
        setContent {
            JsonForms(data = state.data, dataProvided = state.dataProvided,
                schema = state.schema, uischema = state.uischema,
                renderers = if (cupertino) cupertinoExtendedRenderers else materialExtendedRenderers,
                onChange = { state = state.copy(data = it.data, dataProvided = it.dataProvided); changes++ })
        }
        runOnIdle { state = applyEditorDraft(DemoPane.Data,
            """[1,"two",false,null]""", state).getOrThrow() }
        onNodeWithText("Item 2", substring = true).performClick()
        onAllNodes(hasSetTextAction() and hasText("two")).onFirst().performTextReplacement("second")
        assertEquals(JsonArray(listOf(JsonPrimitive(1), JsonPrimitive("second"),
            JsonPrimitive(false), JsonNull)), state.data.jsonArray)
        assertEquals("", editorText(DemoPane.Schema, state))
        assertEquals(1, changes)
    }
}
