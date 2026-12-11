package com.chobantonov.jsonfroms.examples.compose

import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.setValue
import androidx.compose.ui.test.ExperimentalTestApi
import androidx.compose.ui.test.assertIsNotEnabled
import androidx.compose.ui.test.onAllNodesWithText
import androidx.compose.ui.test.onFirst
import androidx.compose.ui.test.onLast
import androidx.compose.ui.test.onNodeWithText
import androidx.compose.ui.test.performClick
import androidx.compose.ui.test.performScrollTo
import androidx.compose.ui.test.v2.runComposeUiTest
import com.chobantonov.jsonfroms.compose.JsonForms
import com.chobantonov.jsonfroms.core.models.ControlElement
import com.chobantonov.jsonfroms.core.store.JsonFormsI18nState
import com.chobantonov.jsonfroms.examples.getBuiltInExamples
import com.chobantonov.jsonfroms.extended.renderers.ExtendedFilePickerEvents
import com.chobantonov.jsonfroms.extended.renderers.ExtendedFilePickerEventsConfigKey
import com.chobantonov.jsonfroms.extended.renderers.FilePickerEvent
import com.chobantonov.jsonfroms.extended.renderers.cupertinoExtendedCells
import com.chobantonov.jsonfroms.extended.renderers.cupertinoExtendedRenderers
import com.chobantonov.jsonfroms.extended.renderers.materialExtendedCells
import com.chobantonov.jsonfroms.extended.renderers.materialExtendedRenderers
import com.chobantonov.jsonfroms.extended.renderers.selectedFileEvent
import kotlin.test.Test
import kotlin.test.assertEquals
import kotlin.test.assertTrue
import kotlinx.serialization.json.JsonPrimitive
import kotlinx.serialization.json.jsonArray
import kotlinx.serialization.json.jsonObject

@OptIn(ExperimentalTestApi::class)
class FileControlFixtureUiTest {
    @Test fun materialImportedRestrictedAndUnrestrictedArrays() = arrayOptions(false)
    @Test fun cupertinoImportedRestrictedAndUnrestrictedArrays() = arrayOptions(true)
    @Test fun materialImportedScalarEncodings() = scalarEncodings(false)
    @Test fun cupertinoImportedScalarEncodings() = scalarEncodings(true)
    @Test fun materialImportedTableFileCellReplacesOneRow() = tableCell(false)
    @Test fun cupertinoImportedTableFileCellReplacesOneRow() = tableCell(true)

    private fun arrayOptions(cupertino: Boolean) = runComposeUiTest {
        val fixture = getBuiltInExamples().first { it.name == "spec-file-control" }
        var data by mutableStateOf(fixture.data)
        var changes = 0
        var picked = 0
        setContent {
            JsonForms(data = data, schema = fixture.schema, uischema = fixture.uischema,
                config = fixture.config + mapOf(ExtendedFilePickerEventsConfigKey to
                    ExtendedFilePickerEvents { _, _, onEvent ->
                        picked++
                        onEvent(FilePickerEvent.Selected(JsonPrimitive("file-$picked"), 1))
                    }),
                renderers = if (cupertino) cupertinoExtendedRenderers else materialExtendedRenderers,
                cells = if (cupertino) cupertinoExtendedCells else materialExtendedCells,
                i18n = JsonFormsI18nState(translateError = { error, _, _ ->
                    "ERR:${error.keyword}"
                }),
                onChange = { data = it.data; changes++ })
        }
        val category = onNodeWithText("Multiple files")
        if (cupertino) category.performScrollTo()
        category.performClick()
        onNodeWithText("Supporting files (restricted)").assertExists()
        onNodeWithText("Supporting files (validation only)").assertExists()
        assertEquals(1, data.jsonObject.getValue("documents").jsonArray.size)
        assertEquals(1, data.jsonObject.getValue("unrestrictedDocuments").jsonArray.size)
        assertEquals(0, changes)

        onAllNodesWithText("Choose file").onFirst().performClick()
        assertEquals(2, data.jsonObject.getValue("documents").jsonArray.size)
        onAllNodesWithText("Choose file").onFirst().performClick()
        assertEquals(3, data.jsonObject.getValue("documents").jsonArray.size)
        onAllNodesWithText("Choose file").onFirst().assertIsNotEnabled()
        assertEquals(2, changes)

        onAllNodesWithText("Choose file").onLast().performClick()
        onAllNodesWithText("Choose file").onLast().performClick()
        onAllNodesWithText("Choose file").onLast().performClick()
        assertEquals(4, data.jsonObject.getValue("unrestrictedDocuments").jsonArray.size)
        onNodeWithText("ERR:maxItems").assertExists()
        assertEquals(5, changes)
    }

    private fun scalarEncodings(cupertino: Boolean) = runComposeUiTest {
        val fixture = getBuiltInExamples().first { it.name == "spec-file-control" }
        var data by mutableStateOf(fixture.data)
        var changes = 0
        var scope by mutableStateOf("#/properties/contract")
        setContent {
            JsonForms(data = data, schema = fixture.schema, uischema = ControlElement(scope),
                config = fixture.config + mapOf(ExtendedFilePickerEventsConfigKey to
                    ExtendedFilePickerEvents { schema, options, onEvent ->
                        onEvent(selectedFileEvent(schema, options,
                            "New".encodeToByteArray(), "text/plain", "new.txt"))
                    }),
                renderers = if (cupertino) cupertinoExtendedRenderers else materialExtendedRenderers,
                onChange = { data = it.data; changes++ })
        }
        onNodeWithText("Choose file").performClick()
        assertEquals(JsonPrimitive("data:text/plain;filename=new.txt;base64,TmV3"),
            data.jsonObject["contract"])
        assertEquals(1, changes)

        runOnIdle { scope = "#/properties/payload" }
        onNodeWithText("Choose file").performClick()
        assertEquals(JsonPrimitive("TmV3"), data.jsonObject["payload"])
        assertEquals(2, changes)
        assertTrue(data.jsonObject.getValue("receipt") is JsonPrimitive)
    }

    private fun tableCell(cupertino: Boolean) = runComposeUiTest {
        val fixture = getBuiltInExamples().first { it.name == "spec-file-control" }
        var data by mutableStateOf(fixture.data)
        var changes = 0
        val replacement = JsonPrimitive("data:text/plain;filename=revised.txt;base64,TmV3")
        setContent {
            JsonForms(data = data, schema = fixture.schema, uischema = fixture.uischema,
                config = fixture.config + mapOf(ExtendedFilePickerEventsConfigKey to
                    ExtendedFilePickerEvents { _, _, onEvent ->
                        onEvent(FilePickerEvent.Selected(replacement, 3))
                    }),
                renderers = if (cupertino) cupertinoExtendedRenderers else materialExtendedRenderers,
                cells = if (cupertino) cupertinoExtendedCells else materialExtendedCells,
                onChange = { data = it.data; changes++ })
        }
        val category = onNodeWithText("Table cells")
        if (cupertino) category.performScrollTo()
        category.performClick()
        onAllNodesWithText("Supplier agreement").onFirst().assertExists()
        onAllNodesWithText("Payment receipt").onFirst().assertExists()
        onAllNodesWithText("agreement.txt").onFirst().assertExists()
        assertEquals(0, changes)
        onAllNodesWithText("Replace").onFirst().performClick()
        val rows = data.jsonObject.getValue("attachments").jsonArray
        assertEquals(replacement, rows[0].jsonObject["file"])
        assertEquals(JsonPrimitive("data:text/plain;filename=receipt.txt;base64,UGFpZA=="),
            rows[1].jsonObject["file"])
        assertEquals(1, changes)
    }
}
