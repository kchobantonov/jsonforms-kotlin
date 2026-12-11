package com.chobantonov.jsonfroms.examples.compose

import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.setValue
import androidx.compose.ui.test.ExperimentalTestApi
import androidx.compose.ui.test.hasSetTextAction
import androidx.compose.ui.test.hasText
import androidx.compose.ui.test.onFirst
import androidx.compose.ui.test.onNodeWithText
import androidx.compose.ui.test.performTextReplacement
import androidx.compose.ui.test.v2.runComposeUiTest
import com.chobantonov.jsonfroms.compose.JsonForms
import com.chobantonov.jsonfroms.core.models.Layout
import com.chobantonov.jsonfroms.cupertino.renderers.cupertinoRenderers
import com.chobantonov.jsonfroms.examples.getBuiltInExamples
import com.chobantonov.jsonfroms.material.renderers.materialRenderers
import kotlin.test.Test
import kotlin.test.assertEquals
import kotlinx.serialization.json.jsonArray
import kotlinx.serialization.json.jsonObject
import kotlinx.serialization.json.jsonPrimitive

@OptIn(ExperimentalTestApi::class)
class ArrayDetailModesFixtureUiTest {
    @Test fun materialImportedGeneratedAndRegisteredModePrecedence() = modes(false)
    @Test fun cupertinoImportedGeneratedAndRegisteredModePrecedence() = modes(true)
    @Test fun materialImportedInlineDetailUsesItemRelativeScopes() = inline(false)
    @Test fun cupertinoImportedInlineDetailUsesItemRelativeScopes() = inline(true)

    private fun modes(cupertino: Boolean) = runComposeUiTest {
        val fixture = getBuiltInExamples().first { it.name == "spec-array-detail-modes" }
        val controls = (fixture.uischema as Layout).elements
        var mode by mutableIntStateOf(0)
        var changes = 0
        setContent {
            JsonForms(data = fixture.data, schema = fixture.schema,
                uischema = controls[mode], uischemas = fixture.uischemas,
                renderers = if (cupertino) cupertinoRenderers else materialRenderers,
                onChange = { changes++ })
        }
        assertEquals(2, onAllNodes(hasSetTextAction()).fetchSemanticsNodes().size)
        onNodeWithText("Registered name").assertDoesNotExist()

        runOnIdle { mode = 1 } // GENERATE bypasses the matching registry entry.
        assertEquals(2, onAllNodes(hasSetTextAction()).fetchSemanticsNodes().size)
        onNodeWithText("Registered name").assertDoesNotExist()

        runOnIdle { mode = 2 } // REGISTERED selects the one-field registry detail.
        onNodeWithText("Registered name").assertExists()
        assertEquals(1, onAllNodes(hasSetTextAction()).fetchSemanticsNodes().size)

        runOnIdle { mode = 3 } // Registry tester excludes fallback's schema path.
        onNodeWithText("Registered name").assertDoesNotExist()
        assertEquals(2, onAllNodes(hasSetTextAction()).fetchSemanticsNodes().size)

        runOnIdle { mode = 5 } // GENERATED is registry-first, unlike GENERATE.
        onNodeWithText("Registered name").assertExists()
        assertEquals(1, onAllNodes(hasSetTextAction()).fetchSemanticsNodes().size)
        assertEquals(0, changes)
    }

    private fun inline(cupertino: Boolean) = runComposeUiTest {
        val fixture = getBuiltInExamples().first { it.name == "spec-array-detail-modes" }
        val control = (fixture.uischema as Layout).elements[4]
        var data by mutableStateOf(fixture.data)
        var changes = 0
        setContent {
            JsonForms(data = data, schema = fixture.schema,
                uischema = control, uischemas = fixture.uischemas,
                renderers = if (cupertino) cupertinoRenderers else materialRenderers,
                onChange = { data = it.data; changes++ })
        }
        onNodeWithText("Inline note").assertExists()
        onNodeWithText("Inline name").assertExists()
        onNodeWithText("Registered name").assertDoesNotExist()
        onAllNodes(hasSetTextAction() and hasText("Visible in generated layouts")).onFirst()
            .performTextReplacement("Reviewed inline note")
        assertEquals("Reviewed inline note", data.jsonObject.getValue("inline")
            .jsonArray[0].jsonObject.getValue("note").jsonPrimitive.content)
        assertEquals("Ada", data.jsonObject.getValue("inline")
            .jsonArray[0].jsonObject.getValue("name").jsonPrimitive.content)
        assertEquals(1, changes)
    }
}
