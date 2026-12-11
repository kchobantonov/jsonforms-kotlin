package com.chobantonov.jsonfroms.examples.compose

import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.verticalScroll
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.setValue
import androidx.compose.ui.Modifier
import androidx.compose.ui.test.ExperimentalTestApi
import androidx.compose.ui.test.hasSetTextAction
import androidx.compose.ui.test.hasText
import androidx.compose.ui.test.onFirst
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
import kotlinx.serialization.json.jsonArray
import kotlinx.serialization.json.jsonObject
import kotlinx.serialization.json.jsonPrimitive
import kotlinx.serialization.json.JsonArray
import kotlinx.serialization.json.JsonObject

@OptIn(ExperimentalTestApi::class)
class AdditionalItemsPaginationFixtureUiTest {
    @Test fun materialImportedShipmentPagesAndEditsAbsoluteIndex() = paginated(false)
    @Test fun cupertinoImportedShipmentPagesAndEditsAbsoluteIndex() = paginated(true)
    @Test fun materialImportedUnpaginatedCategoryShowsAllPackages() = unpaginated(false)
    @Test fun cupertinoImportedUnpaginatedCategoryShowsAllPackages() = unpaginated(true)
    @Test fun materialAddAndDeleteTailClampLastPage() = addAndDelete(false)
    @Test fun cupertinoAddAndDeleteTailClampLastPage() = addAndDelete(true)
    @Test fun materialHostReplacementClampsTailPage() = hostReplacement(false)
    @Test fun cupertinoHostReplacementClampsTailPage() = hostReplacement(true)

    private fun paginated(cupertino: Boolean) = runComposeUiTest {
        val fixture = getBuiltInExamples().first { it.name == "spec-additional-items-pagination" }
        var data by mutableStateOf(fixture.data)
        var changes = 0
        setContent {
            Column(Modifier.verticalScroll(rememberScrollState())) {
                JsonForms(data = data, schema = fixture.schema, uischema = fixture.uischema,
                    config = fixture.config,
                    renderers = if (cupertino) cupertinoRenderers else materialRenderers,
                    onChange = { data = it.data; changes++ })
            }
        }
        onNodeWithText("SHIP-104").assertExists()
        onNodeWithText("Delete Item 6").assertExists()
        onNodeWithText("Delete Item 7").assertDoesNotExist()
        onNodeWithContentDescription("Next page").performScrollTo().performClick()
        onNodeWithText("SHIP-104").assertExists()
        onNodeWithText("Delete Item 7").assertExists()
        onNodeWithText("Delete Item 11").assertExists()
        onNodeWithText("Delete Item 12").assertDoesNotExist()
        onNodeWithContentDescription("Next page").performScrollTo().performClick()
        onNodeWithText("Delete Item 12").assertExists()
        onNodeWithText("Delete Item 13").assertExists()
        onNodeWithText("Delete Item 11").assertDoesNotExist()
        assertEquals(0, changes)
        onAllNodes(hasSetTextAction() and hasText("Package 12")).onFirst()
            .performTextReplacement("Package 12 checked")
        assertEquals("Package 12 checked", data.jsonObject.getValue("manifest")
            .jsonArray[12].jsonPrimitive.content)
        assertEquals("SHIP-104", data.jsonObject.getValue("manifest")
            .jsonArray[0].jsonPrimitive.content)
        assertEquals(1, changes)
    }

    private fun unpaginated(cupertino: Boolean) = runComposeUiTest {
        val fixture = getBuiltInExamples().first { it.name == "spec-additional-items-pagination" }
        var changes = 0
        setContent {
            Column(Modifier.verticalScroll(rememberScrollState())) {
                JsonForms(data = fixture.data, schema = fixture.schema, uischema = fixture.uischema,
                    config = fixture.config,
                    renderers = if (cupertino) cupertinoRenderers else materialRenderers,
                    onChange = { changes++ })
            }
        }
        onNodeWithText("Unpaginated items").performClick()
        onNodeWithText("SHIP-105").assertExists()
        onNodeWithText("Small crate").assertExists()
        onNodeWithText("Large crate").assertExists()
        onNodeWithContentDescription("Next page").assertDoesNotExist()
        assertEquals(0, changes)
    }

    private fun addAndDelete(cupertino: Boolean) = runComposeUiTest {
        val fixture = getBuiltInExamples().first { it.name == "spec-additional-items-pagination" }
        var data by mutableStateOf(fixture.data)
        var changes = 0
        setContent {
            Column(Modifier.verticalScroll(rememberScrollState())) {
                JsonForms(data = data, schema = fixture.schema, uischema = fixture.uischema,
                    config = fixture.config,
                    renderers = if (cupertino) cupertinoRenderers else materialRenderers,
                    onChange = { data = it.data; changes++ })
            }
        }
        onNodeWithText("Add item").performScrollTo().performClick()
        waitForIdle()
        onNodeWithText("Delete Item 14").assertExists()
        onNodeWithText("Delete Item 6").assertDoesNotExist()
        assertEquals(14, data.jsonObject.getValue("manifest").jsonArray.size)
        assertEquals("", data.jsonObject.getValue("manifest").jsonArray[13].jsonPrimitive.content)
        assertEquals("SHIP-104", data.jsonObject.getValue("manifest").jsonArray[0].jsonPrimitive.content)
        assertEquals(1, changes)
        for (position in 14 downTo 12) {
            onNodeWithText("Delete Item $position").performScrollTo().performClick()
            waitForIdle()
        }
        onNodeWithText("2 of 2").assertExists()
        onNodeWithText("Delete Item 11").assertExists()
        onNodeWithText("Delete Item 12").assertDoesNotExist()
        assertEquals(11, data.jsonObject.getValue("manifest").jsonArray.size)
        assertEquals("SHIP-104", data.jsonObject.getValue("manifest").jsonArray[0].jsonPrimitive.content)
        assertEquals(4, changes)
    }

    private fun hostReplacement(cupertino: Boolean) = runComposeUiTest {
        val fixture = getBuiltInExamples().first { it.name == "spec-additional-items-pagination" }
        var data by mutableStateOf(fixture.data)
        var changes = 0
        setContent {
            Column(Modifier.verticalScroll(rememberScrollState())) {
                JsonForms(data = data, schema = fixture.schema, uischema = fixture.uischema,
                    config = fixture.config,
                    renderers = if (cupertino) cupertinoRenderers else materialRenderers,
                    onChange = { data = it.data; changes++ })
            }
        }
        repeat(2) { onNodeWithContentDescription("Next page").performScrollTo().performClick() }
        onNodeWithText("3 of 3").assertExists()
        runOnIdle {
            val original = data.jsonObject
            data = JsonObject(original + ("manifest" to JsonArray(
                original.getValue("manifest").jsonArray.take(4),
            )))
        }
        waitForIdle()
        onNodeWithText("3 of 3").assertDoesNotExist()
        onNodeWithText("Delete Item 2").assertExists()
        onNodeWithText("Delete Item 12").assertDoesNotExist()
        assertEquals(0, changes)
        runOnIdle { data = fixture.data }
        waitForIdle()
        onNodeWithText("1 of 3").assertExists()
        onNodeWithText("Delete Item 2").assertExists()
        onNodeWithText("Delete Item 12").assertDoesNotExist()
        assertEquals(0, changes)
    }
}
