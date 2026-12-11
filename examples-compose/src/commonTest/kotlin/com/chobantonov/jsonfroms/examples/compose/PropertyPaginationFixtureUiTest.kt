package com.chobantonov.jsonfroms.examples.compose

import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.setValue
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.verticalScroll
import androidx.compose.ui.Modifier
import androidx.compose.ui.test.ExperimentalTestApi
import androidx.compose.ui.test.assertIsEnabled
import androidx.compose.ui.test.hasSetTextAction
import androidx.compose.ui.test.hasText
import androidx.compose.ui.test.onAllNodesWithText
import androidx.compose.ui.test.onAllNodesWithContentDescription
import androidx.compose.ui.test.onFirst
import androidx.compose.ui.test.onLast
import androidx.compose.ui.test.onNodeWithContentDescription
import androidx.compose.ui.test.onNodeWithText
import androidx.compose.ui.test.performClick
import androidx.compose.ui.test.performScrollTo
import androidx.compose.ui.test.performTextReplacement
import androidx.compose.ui.test.v2.runComposeUiTest
import com.chobantonov.jsonfroms.compose.JsonForms
import com.chobantonov.jsonfroms.cupertino.renderers.cupertinoRenderers
import com.chobantonov.jsonfroms.examples.getBuiltInExamples
import com.chobantonov.jsonfroms.material.renderers.materialRenderers
import kotlin.test.Test
import kotlin.test.assertEquals
import kotlinx.serialization.json.jsonObject
import kotlinx.serialization.json.jsonPrimitive
import kotlinx.serialization.json.JsonObject

@OptIn(ExperimentalTestApi::class)
class PropertyPaginationFixtureUiTest {
    @Test fun materialImportedBookingPagesAndEditsOriginalKey() = pages(false)
    @Test fun cupertinoImportedBookingPagesAndEditsOriginalKey() = pages(true)
    @Test fun materialImportedPageSizeShowsTenReferences() = pageSize(false)
    @Test fun cupertinoImportedPageSizeShowsTenReferences() = pageSize(true)
    @Test fun materialAddedReferenceStaysOnItsPage() = addReference(false)
    @Test fun cupertinoAddedReferenceStaysOnItsPage() = addReference(true)
    @Test fun materialRenameAndDeleteClampLastPage() = renameAndDelete(false)
    @Test fun cupertinoRenameAndDeleteClampLastPage() = renameAndDelete(true)
    @Test fun materialHostReplacementClampsPageWithoutWriting() = hostReplacement(false)
    @Test fun cupertinoHostReplacementClampsPageWithoutWriting() = hostReplacement(true)

    private fun pages(cupertino: Boolean) = runComposeUiTest {
        val fixture = getBuiltInExamples().first { it.name == "spec-property-pagination" }
        var data by mutableStateOf(fixture.data)
        var changes = 0
        setContent {
            JsonForms(data = data, schema = fixture.schema, uischema = fixture.uischema,
                config = fixture.config,
                renderers = if (cupertino) cupertinoRenderers else materialRenderers,
                onChange = { data = it.data; changes++ })
        }
        onNodeWithText("guest-01").assertExists()
        onNodeWithText("guest-05").assertExists()
        onNodeWithText("guest-06").assertDoesNotExist()
        onNodeWithContentDescription("Next page").performClick()
        onNodeWithText("guest-01").assertDoesNotExist()
        onNodeWithText("guest-06").assertExists()
        onNodeWithText("guest-10").assertExists()
        onNodeWithContentDescription("Next page").performClick()
        onNodeWithText("guest-11").assertExists()
        onNodeWithText("guest-12").assertExists()
        onNodeWithText("guest-10").assertDoesNotExist()
        assertEquals(0, changes)
        onAllNodes(hasSetTextAction() and hasText("REF-111")).onFirst()
            .performTextReplacement("REF-111-UPDATED")
        assertEquals("REF-111-UPDATED", data.jsonObject.getValue("references")
            .jsonObject.getValue("guest-12").jsonPrimitive.content)
        assertEquals("CONF-2026-104", data.jsonObject.getValue("bookingReference").jsonPrimitive.content)
        assertEquals(1, changes)
    }

    private fun pageSize(cupertino: Boolean) = runComposeUiTest {
        val fixture = getBuiltInExamples().first { it.name == "spec-property-pagination" }
        var changes = 0
        setContent {
            Column(Modifier.verticalScroll(rememberScrollState())) {
                JsonForms(data = fixture.data, schema = fixture.schema, uischema = fixture.uischema,
                    config = fixture.config,
                    renderers = if (cupertino) cupertinoRenderers else materialRenderers,
                    onChange = { changes++ })
            }
        }
        onNodeWithContentDescription("Page size").performClick()
        onAllNodesWithText("10", useUnmergedTree = true).onLast().performClick()
        waitForIdle()
        onNodeWithText("1 of 2").assertExists()
        onNodeWithText("guest-10").assertExists()
        onNodeWithText("guest-11").assertDoesNotExist()
        onNodeWithContentDescription("Next page").assertIsEnabled()
        onNodeWithContentDescription("Next page").performScrollTo().performClick()
        onNodeWithText("2 of 2").assertExists()
        onNodeWithText("guest-11").assertExists()
        onNodeWithText("guest-01").assertDoesNotExist()
        assertEquals(0, changes)
    }

    private fun addReference(cupertino: Boolean) = runComposeUiTest {
        val fixture = getBuiltInExamples().first { it.name == "spec-property-pagination" }
        var data by mutableStateOf(fixture.data)
        var changes = 0
        setContent {
            JsonForms(data = data, schema = fixture.schema, uischema = fixture.uischema,
                config = fixture.config,
                renderers = if (cupertino) cupertinoRenderers else materialRenderers,
                onChange = { data = it.data; changes++ })
        }
        onAllNodes(hasSetTextAction()).get(1).performTextReplacement("guest-13")
        onNodeWithContentDescription("Add button").performClick()
        waitForIdle()
        onNodeWithText("3 of 3").assertExists()
        onNodeWithText("guest-13").assertExists()
        onNodeWithText("guest-01").assertDoesNotExist()
        assertEquals("", data.jsonObject.getValue("references")
            .jsonObject.getValue("guest-13").jsonPrimitive.content)
        assertEquals("CONF-2026-104", data.jsonObject.getValue("bookingReference").jsonPrimitive.content)
        assertEquals(1, changes)
    }

    private fun renameAndDelete(cupertino: Boolean) = runComposeUiTest {
        val fixture = getBuiltInExamples().first { it.name == "spec-property-pagination" }
        var data by mutableStateOf(fixture.data)
        var changes = 0
        setContent {
            JsonForms(data = data, schema = fixture.schema, uischema = fixture.uischema,
                config = fixture.config,
                renderers = if (cupertino) cupertinoRenderers else materialRenderers,
                onChange = { data = it.data; changes++ })
        }
        onNodeWithContentDescription("Next page").performClick()
        onNodeWithContentDescription("Next page").performClick()
        onAllNodesWithContentDescription("Rename button").onLast().performClick()
        onAllNodes(hasSetTextAction() and hasText("guest-12")).onFirst()
            .performTextReplacement("guest-final")
        onNodeWithContentDescription("Save button").performClick()
        waitForIdle()
        onNodeWithText("guest-final").assertExists()
        onNodeWithText("guest-12").assertDoesNotExist()
        assertEquals("REF-111", data.jsonObject.getValue("references")
            .jsonObject.getValue("guest-final").jsonPrimitive.content)
        assertEquals(1, changes)
        onAllNodesWithContentDescription("Delete button").onLast().performClick()
        waitForIdle()
        onNodeWithText("guest-final").assertDoesNotExist()
        onNodeWithText("guest-11").assertExists()
        assertEquals(2, changes)
        onAllNodesWithContentDescription("Delete button").onLast().performClick()
        waitForIdle()
        onNodeWithText("2 of 2").assertExists()
        onNodeWithText("guest-10").assertExists()
        onNodeWithText("guest-11").assertDoesNotExist()
        assertEquals("CONF-2026-104", data.jsonObject.getValue("bookingReference").jsonPrimitive.content)
        assertEquals(3, changes)
    }

    private fun hostReplacement(cupertino: Boolean) = runComposeUiTest {
        val fixture = getBuiltInExamples().first { it.name == "spec-property-pagination" }
        var data by mutableStateOf(fixture.data)
        var changes = 0
        setContent {
            JsonForms(data = data, schema = fixture.schema, uischema = fixture.uischema,
                config = fixture.config,
                renderers = if (cupertino) cupertinoRenderers else materialRenderers,
                onChange = { data = it.data; changes++ })
        }
        onNodeWithContentDescription("Next page").performClick()
        onNodeWithContentDescription("Next page").performClick()
        onNodeWithText("3 of 3").assertExists()
        runOnIdle {
            val original = data.jsonObject
            val references = original.getValue("references").jsonObject
            data = JsonObject(original + ("references" to JsonObject(
                references.entries.take(3).associate { it.toPair() },
            )))
        }
        waitForIdle()
        onNodeWithText("3 of 3").assertDoesNotExist()
        onNodeWithText("guest-01").assertExists()
        onNodeWithText("guest-11").assertDoesNotExist()
        assertEquals(0, changes)
        runOnIdle { data = fixture.data }
        waitForIdle()
        onNodeWithText("1 of 3").assertExists()
        onNodeWithText("guest-01").assertExists()
        onNodeWithText("guest-11").assertDoesNotExist()
        assertEquals(0, changes)
    }
}
