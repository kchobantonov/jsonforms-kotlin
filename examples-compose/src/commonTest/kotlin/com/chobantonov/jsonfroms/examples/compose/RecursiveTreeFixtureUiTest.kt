package com.chobantonov.jsonfroms.examples.compose

import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.setValue
import androidx.compose.ui.test.ExperimentalTestApi
import androidx.compose.ui.test.hasSetTextAction
import androidx.compose.ui.test.hasContentDescription
import androidx.compose.ui.test.hasText
import androidx.compose.ui.test.onFirst
import androidx.compose.ui.test.onLast
import androidx.compose.ui.test.onNodeWithContentDescription
import androidx.compose.ui.test.onAllNodesWithContentDescription
import androidx.compose.ui.test.onNodeWithText
import androidx.compose.ui.test.onNodeWithTag
import androidx.compose.ui.test.performClick
import androidx.compose.ui.test.performScrollTo
import androidx.compose.ui.test.performTextReplacement
import androidx.compose.ui.test.v2.runComposeUiTest
import com.chobantonov.jsonfroms.compose.JsonForms
import com.chobantonov.jsonfroms.cupertino.renderers.cupertinoRenderers
import com.chobantonov.jsonfroms.examples.getBuiltInExamples
import com.chobantonov.jsonfroms.material.renderers.materialRenderers
import com.chobantonov.jsonfroms.core.store.ValidationMode
import com.chobantonov.jsonfroms.core.util.JsonPath
import com.chobantonov.jsonfroms.core.models.CategorizationElement
import com.chobantonov.jsonfroms.core.models.CategoryElement
import com.chobantonov.jsonfroms.core.models.ControlElement
import kotlin.test.Test
import kotlin.test.assertEquals
import kotlin.test.assertTrue
import kotlinx.serialization.json.JsonPrimitive
import kotlinx.serialization.json.JsonObject
import kotlinx.serialization.json.jsonArray
import kotlinx.serialization.json.jsonObject

@OptIn(ExperimentalTestApi::class)
class RecursiveTreeFixtureUiTest {
    @Test fun materialMalformedTreeOptionFallsBackToNestedEditor() = malformedTreeOption(false)
    @Test fun cupertinoMalformedTreeOptionFallsBackToNestedEditor() = malformedTreeOption(true)
    @Test fun materialValidationMarkersFollowSettings() = validationMarkersFollowSettings(false)
    @Test fun cupertinoValidationMarkersFollowSettings() = validationMarkersFollowSettings(true)
    @Test fun materialHostRemovalSelectsClosestParent() = hostRemovalSelectsClosestParent(false)
    @Test fun cupertinoHostRemovalSelectsClosestParent() = hostRemovalSelectsClosestParent(true)
    @Test fun materialImportedNestedEditorTabs() = nestedEditorTabs(false)
    @Test fun cupertinoImportedNestedEditorTabs() = nestedEditorTabs(true)
    @Test fun materialSelectedNodeEditorPreservesSibling() = selectedNodeEditor(false)
    @Test fun cupertinoSelectedNodeEditorPreservesSibling() = selectedNodeEditor(true)
    @Test fun materialReadOnlyTreeNavigatesWithoutMutation() = readOnlyTree(false)
    @Test fun cupertinoReadOnlyTreeNavigatesWithoutMutation() = readOnlyTree(true)
    @Test fun materialChildCollectionUsesLinks() = childCollectionUsesLinks(false)
    @Test fun cupertinoChildCollectionUsesLinks() = childCollectionUsesLinks(true)
    @Test fun materialChildLinksRetainNativeAddDelete() = childLinksRetainNativeAddDelete(false)
    @Test fun cupertinoChildLinksRetainNativeAddDelete() = childLinksRetainNativeAddDelete(true)
    @Test fun materialTreeRowActionsPreserveSiblings() = treeRowActions(false)
    @Test fun cupertinoTreeRowActionsPreserveSiblings() = treeRowActions(true)
    @Test fun materialDeletedSelectionReturnsToParent() = deletedSelectionReturnsToParent(false)
    @Test fun cupertinoDeletedSelectionReturnsToParent() = deletedSelectionReturnsToParent(true)

    private fun malformedTreeOption(cupertino: Boolean) = runComposeUiTest {
        val fixture = getBuiltInExamples().first { it.name == "spec-recursive-tree" }
        val ui = fixture.uischema as CategorizationElement
        val treeCategory = ui.elements[3] as CategoryElement
        val control = treeCategory.elements[0] as ControlElement
        val malformed = ui.copy(elements = ui.elements.toMutableList().apply {
            this[3] = treeCategory.copy(elements = listOf(control.copy(options =
                control.options + ("recursiveTree" to JsonObject(emptyMap())))))
        })
        var changes = 0
        setContent {
            JsonForms(data = fixture.data, schema = fixture.schema, uischema = malformed,
                uischemas = fixture.uischemas, config = fixture.config,
                renderers = if (cupertino) cupertinoRenderers else materialRenderers,
                onChange = { changes++ })
        }
        val tab = onNodeWithText("Tree editor")
        if (cupertino) tab.performScrollTo()
        tab.performClick()
        onNodeWithTag("recursive-tree-nodes").assertDoesNotExist()
        onAllNodes(hasSetTextAction() and hasText("Documents")).onFirst().assertExists()
        assertEquals(0, changes)
    }

    private fun hostRemovalSelectsClosestParent(cupertino: Boolean) = runComposeUiTest {
        val fixture = getBuiltInExamples().first { it.name == "spec-recursive-tree" }
        var data by mutableStateOf(fixture.data)
        var changes = 0
        val originalChild = data.jsonObject.getValue("populated").jsonObject
            .getValue("children").jsonArray[1].jsonObject.getValue("children").jsonArray[0]
        setContent {
            JsonForms(data = data, schema = fixture.schema, uischema = fixture.uischema,
                uischemas = fixture.uischemas, config = fixture.config,
                renderers = if (cupertino) cupertinoRenderers else materialRenderers,
                onChange = { changes++ })
        }
        val tab = onNodeWithText("Tree editor")
        if (cupertino) tab.performScrollTo()
        tab.performClick()
        onNodeWithTag("recursive-tree-node-populated.children.1.children.0").performClick()
        onAllNodes(hasSetTextAction() and hasText("notes.txt")).onFirst().assertExists()
        runOnIdle { data = JsonPath.set(data, "populated.children.1.children.0", null) }
        onAllNodes(hasSetTextAction() and hasText("Archive")).onFirst().assertExists()
        runOnIdle { data = JsonPath.set(data, "populated.children.1.children.0", originalChild) }
        onAllNodes(hasSetTextAction() and hasText("Archive")).onFirst().assertExists()
        assertEquals(0, changes)
    }

    private fun validationMarkersFollowSettings(cupertino: Boolean) = runComposeUiTest {
        val fixture = getBuiltInExamples().first { it.name == "spec-recursive-tree" }
        val invalidData = JsonPath.set(fixture.data, "populated.children.0.name", JsonPrimitive(""))
        var showIndicator by mutableStateOf(true)
        var showCount by mutableStateOf(false)
        var mode by mutableStateOf(ValidationMode.ValidateAndShow)
        var changes = 0
        setContent {
            JsonForms(data = invalidData, schema = fixture.schema, uischema = fixture.uischema,
                uischemas = fixture.uischemas,
                config = fixture.config + ("jsonformsExtended" to mapOf(
                    "showValidationIndicator" to showIndicator,
                    "showValidationIndicatorCount" to showCount)),
                renderers = if (cupertino) cupertinoRenderers else materialRenderers,
                validationMode = mode, onChange = { changes++ })
        }
        val tab = onNodeWithText("Tree editor")
        if (cupertino) tab.performScrollTo()
        tab.performClick()
        onNodeWithTag("recursive-tree-node-populated.children.0").performClick()
        assertTrue(onAllNodes(hasContentDescription("Contains errors")).fetchSemanticsNodes().isNotEmpty())
        runOnIdle { showCount = true }
        assertTrue(onAllNodes(hasContentDescription("error", substring = true)).fetchSemanticsNodes().isNotEmpty())
        assertTrue(onAllNodes(hasContentDescription("Contains errors")).fetchSemanticsNodes().isEmpty())
        runOnIdle { showIndicator = false }
        assertTrue(onAllNodes(hasContentDescription("error", substring = true)).fetchSemanticsNodes().isEmpty())
        runOnIdle { showIndicator = true; mode = ValidationMode.ValidateAndHide }
        assertTrue(onAllNodes(hasContentDescription("error", substring = true)).fetchSemanticsNodes().isEmpty())
        assertEquals(0, changes)
    }

    private fun deletedSelectionReturnsToParent(cupertino: Boolean) = runComposeUiTest {
        val fixture = getBuiltInExamples().first { it.name == "spec-recursive-tree" }
        var data by mutableStateOf(fixture.data)
        setContent {
            JsonForms(data = data, schema = fixture.schema, uischema = fixture.uischema,
                uischemas = fixture.uischemas, config = fixture.config,
                renderers = if (cupertino) cupertinoRenderers else materialRenderers,
                onChange = { data = it.data })
        }
        val tab = onNodeWithText("Tree editor")
        if (cupertino) tab.performScrollTo()
        tab.performClick()
        onNodeWithTag("recursive-tree-node-populated.children.1.children.0").performClick()
        onAllNodes(hasSetTextAction() and hasText("notes.txt")).onFirst().assertExists()
        onNodeWithTag("recursive-tree-delete-populated.children.1.children.0").performClick()
        onNodeWithText("Yes").performClick()
        onAllNodes(hasSetTextAction() and hasText("Archive")).onFirst().assertExists()
        assertEquals(0, data.jsonObject.getValue("populated").jsonObject
            .getValue("children").jsonArray[1].jsonObject.getValue("children").jsonArray.size)
    }

    private fun treeRowActions(cupertino: Boolean) = runComposeUiTest {
        val fixture = getBuiltInExamples().first { it.name == "spec-recursive-tree" }
        var data by mutableStateOf(fixture.data)
        setContent {
            JsonForms(data = data, schema = fixture.schema, uischema = fixture.uischema,
                uischemas = fixture.uischemas, config = fixture.config,
                renderers = if (cupertino) cupertinoRenderers else materialRenderers,
                onChange = { data = it.data })
        }
        val tab = onNodeWithText("Tree editor")
        if (cupertino) tab.performScrollTo()
        tab.performClick()
        onNodeWithTag("recursive-tree-delete-populated").assertDoesNotExist()
        onNodeWithTag("recursive-tree-rename-populated.children.0").performClick()
        onAllNodes(hasSetTextAction() and hasText("readme.txt")).onFirst()
            .performTextReplacement("renamed.txt")
        onNodeWithText("Apply").performClick()
        var children = data.jsonObject.getValue("populated").jsonObject
            .getValue("children").jsonArray
        assertEquals(JsonPrimitive("renamed.txt"), children[0].jsonObject["name"])
        assertEquals(JsonPrimitive("Archive"), children[1].jsonObject["name"])
        onNodeWithTag("recursive-tree-delete-populated.children.1").performClick()
        onNodeWithText("No").performClick()
        assertEquals(2, data.jsonObject.getValue("populated").jsonObject
            .getValue("children").jsonArray.size)
        onNodeWithTag("recursive-tree-delete-populated.children.1").performClick()
        onNodeWithText("Yes").performClick()
        children = data.jsonObject.getValue("populated").jsonObject
            .getValue("children").jsonArray
        assertEquals(1, children.size)
        assertEquals(JsonPrimitive("renamed.txt"), children[0].jsonObject["name"])
    }

    private fun childLinksRetainNativeAddDelete(cupertino: Boolean) = runComposeUiTest {
        val fixture = getBuiltInExamples().first { it.name == "spec-recursive-tree" }
        var data by mutableStateOf(fixture.data)
        var changes = 0
        setContent {
            JsonForms(data = data, schema = fixture.schema, uischema = fixture.uischema,
                uischemas = fixture.uischemas, config = fixture.config,
                renderers = if (cupertino) cupertinoRenderers else materialRenderers,
                onChange = { data = it.data; changes++ })
        }
        val tab = onNodeWithText("Tree editor")
        if (cupertino) tab.performScrollTo()
        tab.performClick()
        onNodeWithContentDescription("Add item").performClick()
        val children = data.jsonObject.getValue("populated").jsonObject
            .getValue("children").jsonArray
        assertEquals(3, children.size)
        assertEquals(JsonObject(emptyMap()), children[2])
        onNodeWithTag("recursive-tree-child-link-2").assertExists()
        onAllNodesWithContentDescription("Delete item").onLast().performClick()
        assertEquals(2, data.jsonObject.getValue("populated").jsonObject
            .getValue("children").jsonArray.size)
        assertEquals(2, changes)
    }

    private fun childCollectionUsesLinks(cupertino: Boolean) = runComposeUiTest {
        val fixture = getBuiltInExamples().first { it.name == "spec-recursive-tree" }
        var changes = 0
        setContent {
            JsonForms(data = fixture.data, schema = fixture.schema, uischema = fixture.uischema,
                uischemas = fixture.uischemas, config = fixture.config,
                renderers = if (cupertino) cupertinoRenderers else materialRenderers,
                onChange = { changes++ })
        }
        val tab = onNodeWithText("Tree editor")
        if (cupertino) tab.performScrollTo()
        tab.performClick()
        onNodeWithTag("recursive-tree-child-link-0").assertExists()
        onNodeWithText("Welcome").assertDoesNotExist()
        onNodeWithTag("recursive-tree-child-link-0").performClick()
        onNodeWithText("Welcome").assertExists()
        assertEquals(0, changes)
    }

    private fun readOnlyTree(cupertino: Boolean) = runComposeUiTest {
        val fixture = getBuiltInExamples().first { it.name == "spec-recursive-tree" }
        var changes = 0
        setContent {
            JsonForms(data = fixture.data, schema = fixture.schema, uischema = fixture.uischema,
                uischemas = fixture.uischemas, config = fixture.config, readonly = true,
                renderers = if (cupertino) cupertinoRenderers else materialRenderers,
                onChange = { changes++ })
        }
        val tab = onNodeWithText("Tree editor")
        if (cupertino) tab.performScrollTo()
        tab.performClick()
        onNodeWithTag("recursive-tree-rename-populated").assertDoesNotExist()
        onNodeWithTag("recursive-tree-delete-populated.children.0").assertDoesNotExist()
        onNodeWithText("notes.txt").performClick()
        onNodeWithText("Saved notes").assertExists()
        assertEquals(0, changes)
    }

    private fun selectedNodeEditor(cupertino: Boolean) = runComposeUiTest {
        val fixture = getBuiltInExamples().first { it.name == "spec-recursive-tree" }
        var data by mutableStateOf(fixture.data)
        setContent {
            JsonForms(data = data, schema = fixture.schema, uischema = fixture.uischema,
                uischemas = fixture.uischemas, config = fixture.config,
                renderers = if (cupertino) cupertinoRenderers else materialRenderers,
                onChange = { data = it.data })
        }
        val tab = onNodeWithText("Tree editor")
        if (cupertino) tab.performScrollTo()
        tab.performClick()
        onNodeWithTag("recursive-tree-nodes").assertExists()
        onNodeWithText("notes.txt").performClick()
        onAllNodes(hasSetTextAction() and hasText("notes.txt")).onFirst()
            .performTextReplacement("updated.txt")
        val children = data.jsonObject.getValue("populated").jsonObject
            .getValue("children").jsonArray
        assertEquals(JsonPrimitive("readme.txt"), children[0].jsonObject["name"])
        assertEquals(JsonPrimitive("updated.txt"), children[1].jsonObject
            .getValue("children").jsonArray[0].jsonObject["name"])
    }

    private fun nestedEditorTabs(cupertino: Boolean) = runComposeUiTest {
        val fixture = getBuiltInExamples().first { it.name == "spec-recursive-tree" }
        var data by mutableStateOf(fixture.data)
        var changes = 0
        setContent {
            JsonForms(data = data, schema = fixture.schema, uischema = fixture.uischema,
                uischemas = fixture.uischemas, config = fixture.config,
                renderers = if (cupertino) cupertinoRenderers else materialRenderers,
                onChange = { data = it.data; changes++ })
        }
        onAllNodes(hasSetTextAction() and hasText("Documents")).onFirst().assertExists()
        assertEquals(0, changes)
        val empty = onNodeWithText("Create children")
        if (cupertino) empty.performScrollTo()
        empty.performClick()
        onAllNodes(hasSetTextAction() and hasText("New folder")).onFirst().assertExists()
        assertEquals(JsonPrimitive("New folder"), data.jsonObject.getValue("empty").jsonObject["name"])
        onNodeWithContentDescription("Add item").performClick()
        assertEquals(1, data.jsonObject.getValue("empty").jsonObject.getValue("children").jsonArray.size)
        assertEquals(JsonObject(emptyMap()),
            data.jsonObject.getValue("empty").jsonObject.getValue("children").jsonArray[0])
        assertEquals(1, changes)
        val invalid = onNodeWithText("Nested errors")
        if (cupertino) invalid.performScrollTo()
        invalid.performClick()
        onAllNodes(hasSetTextAction() and hasText("Review")).onFirst().assertExists()
        assertEquals(1, changes)
    }
}
