package com.chobantonov.jsonfroms.examples.compose

import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.setValue
import androidx.compose.ui.input.key.Key
import androidx.compose.ui.semantics.SemanticsActions
import androidx.compose.ui.test.ExperimentalTestApi
import androidx.compose.ui.test.hasSetTextAction
import androidx.compose.ui.test.hasText
import androidx.compose.ui.test.onFirst
import androidx.compose.ui.test.onNodeWithContentDescription
import androidx.compose.ui.test.onNodeWithTag
import androidx.compose.ui.test.onNodeWithText
import androidx.compose.ui.test.performClick
import androidx.compose.ui.test.performKeyInput
import androidx.compose.ui.test.performSemanticsAction
import androidx.compose.ui.test.performTextReplacement
import androidx.compose.ui.test.v2.runComposeUiTest
import com.chobantonov.jsonfroms.compose.JsonForms
import com.chobantonov.jsonfroms.examples.getBuiltInExamples
import com.chobantonov.jsonfroms.extended.renderers.cupertinoExtendedRenderers
import com.chobantonov.jsonfroms.extended.renderers.materialExtendedRenderers
import kotlin.test.Test
import kotlin.test.assertEquals
import kotlin.test.assertTrue
import kotlinx.serialization.json.JsonObject
import kotlinx.serialization.json.JsonPrimitive
import kotlinx.serialization.json.jsonObject
import kotlinx.serialization.json.jsonPrimitive

@OptIn(ExperimentalTestApi::class)
class SplitLayoutFixtureUiTest {
    @Test fun materialHorizontalAndVerticalSplitters() = geometry(false)
    @Test fun cupertinoHorizontalAndVerticalSplitters() = geometry(true)
    @Test fun materialFixedBoundaryHasNoResizeAction() = fixedBoundary(false)
    @Test fun cupertinoFixedBoundaryHasNoResizeAction() = fixedBoundary(true)
    @Test fun materialAuthoredHorizontalDividerResizesWithoutDataWrite() = resize(false)
    @Test fun cupertinoAuthoredHorizontalDividerResizesWithoutDataWrite() = resize(true)
    @Test fun materialHiddenPaneTracksRuleWithoutWriting() = hiddenPane(false)
    @Test fun cupertinoHiddenPaneTracksRuleWithoutWriting() = hiddenPane(true)
    @Test fun materialThreePaneRuleUpdatesDividers() = threePanes(false)
    @Test fun cupertinoThreePaneRuleUpdatesDividers() = threePanes(true)

    private fun geometry(cupertino: Boolean) = runComposeUiTest {
        val fixture = getBuiltInExamples().first { it.name == "spec-split-layout" }
        var changes = 0
        setContent {
            JsonForms(data = fixture.data, schema = fixture.schema, uischema = fixture.uischema,
                config = fixture.config,
                renderers = if (cupertino) cupertinoExtendedRenderers else materialExtendedRenderers,
                onChange = { changes++ })
        }
        onNodeWithText("Queue").assertExists()
        onNodeWithText("Leg detail").assertExists()
        val horizontal = onNodeWithTag("split-layout-divider-0").fetchSemanticsNode().boundsInRoot
        assertTrue(horizontal.width < horizontal.height, "Expected a vertical divider: $horizontal")
        onNodeWithText("Vertical splitter").performClick()
        val first = onNodeWithTag("split-layout-pane-0").fetchSemanticsNode().boundsInRoot
        val second = onNodeWithTag("split-layout-pane-1").fetchSemanticsNode().boundsInRoot
        val vertical = onNodeWithTag("split-layout-divider-0").fetchSemanticsNode().boundsInRoot
        assertTrue(first.bottom <= vertical.top && vertical.bottom <= second.top,
            "Expected stacked panes around divider: $first, $vertical, $second")
        assertEquals(0, changes)
    }

    private fun fixedBoundary(cupertino: Boolean) = runComposeUiTest {
        val fixture = getBuiltInExamples().first { it.name == "spec-split-layout" }
        var changes = 0
        setContent {
            JsonForms(data = fixture.data, schema = fixture.schema, uischema = fixture.uischema,
                config = fixture.config,
                renderers = if (cupertino) cupertinoExtendedRenderers else materialExtendedRenderers,
                onChange = { changes++ })
        }
        onNodeWithText("Fixed boundary").performClick()
        onNodeWithTag("split-layout-divider-0").assertExists()
        onNodeWithContentDescription("Resize panes").assertDoesNotExist()
        onNodeWithText("Office closes at 18:00.").assertExists()
        assertEquals(0, changes)
    }

    private fun resize(cupertino: Boolean) = runComposeUiTest {
        val fixture = getBuiltInExamples().first { it.name == "spec-split-layout" }
        var data by mutableStateOf(fixture.data)
        var changes = 0
        setContent {
            JsonForms(data = data, schema = fixture.schema, uischema = fixture.uischema,
                config = fixture.config,
                renderers = if (cupertino) cupertinoExtendedRenderers else materialExtendedRenderers,
                onChange = { data = it.data; changes++ })
        }
        val divider = onNodeWithTag("split-layout-divider-0")
        val before = divider.fetchSemanticsNode().boundsInRoot.left
        divider.performSemanticsAction(SemanticsActions.RequestFocus) { it() }
        divider.performKeyInput { keyDown(Key.DirectionLeft); keyUp(Key.DirectionLeft) }
        val after = divider.fetchSemanticsNode().boundsInRoot.left
        assertTrue(after < before - 5f, "Expected keyboard resize from $before to $after")
        assertEquals(0, changes)
        onAllNodes(hasSetTextAction() and hasText("12 tasks waiting")).onFirst()
            .performTextReplacement("13 tasks waiting")
        assertEquals("13 tasks waiting", data.jsonObject.getValue("queue").jsonPrimitive.content)
        assertEquals(1, changes)
    }

    private fun hiddenPane(cupertino: Boolean) = runComposeUiTest {
        val fixture = getBuiltInExamples().first { it.name == "spec-split-layout" }
        var data by mutableStateOf(fixture.data)
        var changes = 0
        setContent {
            JsonForms(data = data, schema = fixture.schema, uischema = fixture.uischema,
                config = fixture.config,
                renderers = if (cupertino) cupertinoExtendedRenderers else materialExtendedRenderers,
                onChange = { data = it.data; changes++ })
        }
        onNodeWithText("Hidden pane").performClick()
        onNodeWithTag("split-layout-divider-0").assertDoesNotExist()
        onNodeWithText("Audit").assertDoesNotExist()
        runOnIdle { data = JsonObject(data.jsonObject + ("showAudit" to JsonPrimitive(true))) }
        onNodeWithTag("split-layout-divider-0").assertExists()
        onNodeWithText("Audit").assertExists()
        assertEquals(0, changes)
    }

    private fun threePanes(cupertino: Boolean) = runComposeUiTest {
        val fixture = getBuiltInExamples().first { it.name == "spec-split-layout" }
        var data by mutableStateOf(fixture.data)
        var changes = 0
        setContent {
            JsonForms(data = data, schema = fixture.schema, uischema = fixture.uischema,
                config = fixture.config,
                renderers = if (cupertino) cupertinoExtendedRenderers else materialExtendedRenderers,
                onChange = { data = it.data; changes++ })
        }
        onNodeWithText("Three panes").performClick()
        onNodeWithTag("split-layout-divider-0").assertExists()
        onNodeWithTag("split-layout-divider-1").assertExists()
        onNodeWithText("Team").assertExists()
        runOnIdle { data = JsonObject(data.jsonObject + ("showTeamPane" to JsonPrimitive(false))) }
        onNodeWithTag("split-layout-divider-0").assertExists()
        onNodeWithTag("split-layout-divider-1").assertDoesNotExist()
        onNodeWithText("Team").assertDoesNotExist()
        onNodeWithText("Booked by").assertExists()
        onNodeWithText("Approved by").assertExists()
        assertEquals(0, changes)
    }
}
