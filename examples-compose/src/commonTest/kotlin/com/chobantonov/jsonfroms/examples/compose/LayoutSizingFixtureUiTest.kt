package com.chobantonov.jsonfroms.examples.compose

import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.width
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.setValue
import androidx.compose.ui.Modifier
import androidx.compose.ui.test.ExperimentalTestApi
import androidx.compose.ui.test.assertCountEquals
import androidx.compose.ui.test.hasSetTextAction
import androidx.compose.ui.test.hasText
import androidx.compose.ui.test.onFirst
import androidx.compose.ui.test.onLast
import androidx.compose.ui.test.onAllNodesWithTag
import androidx.compose.ui.test.onNodeWithText
import androidx.compose.ui.test.performClick
import androidx.compose.ui.test.performScrollTo
import androidx.compose.ui.test.performTextReplacement
import androidx.compose.ui.test.v2.runComposeUiTest
import androidx.compose.ui.unit.dp
import com.chobantonov.jsonfroms.compose.JsonForms
import com.chobantonov.jsonfroms.cupertino.renderers.cupertinoRenderers
import com.chobantonov.jsonfroms.examples.getBuiltInExamples
import com.chobantonov.jsonfroms.material.renderers.materialRenderers
import kotlin.math.abs
import kotlin.test.Test
import kotlin.test.assertEquals
import kotlin.test.assertTrue
import kotlinx.serialization.json.JsonObject
import kotlinx.serialization.json.JsonPrimitive
import kotlinx.serialization.json.jsonObject

@OptIn(ExperimentalTestApi::class)
class LayoutSizingFixtureUiTest {
    @Test fun materialImportedSpanAndWeightGeometry() = spanAndWeight(false)
    @Test fun cupertinoImportedSpanAndWeightGeometry() = spanAndWeight(true)
    @Test fun materialImportedHiddenAndConditionalChildren() = hiddenAndConditional(false)
    @Test fun cupertinoImportedHiddenAndConditionalChildren() = hiddenAndConditional(true)

    private fun spanAndWeight(cupertino: Boolean) = runComposeUiTest {
        val fixture = getBuiltInExamples().first { it.name == "spec-layout-sizing" }
        var writes = 0
        setContent {
            Box(Modifier.width(960.dp)) {
                JsonForms(data = fixture.data, schema = fixture.schema, uischema = fixture.uischema,
                    config = fixture.config,
                    renderers = if (cupertino) cupertinoRenderers else materialRenderers,
                    onChange = { writes++ })
            }
        }
        val spanWidths = (0..2).map { onAllNodesWithTag("layout-child--$it").onLast()
            .fetchSemanticsNode().boundsInRoot.width }
        assertTrue(abs(spanWidths[0] - spanWidths[2]) < 6f, "Expected equal 4-column fields: $spanWidths")
        assertTrue(spanWidths[1] > spanWidths[0] * 1.7f, "Expected an 8-column middle field: $spanWidths")
        val weight = onNodeWithText("Weight")
        if (cupertino) weight.performScrollTo()
        weight.performClick()
        val weightWidths = (0..2).map { onAllNodesWithTag("layout-child--$it").onLast()
            .fetchSemanticsNode().boundsInRoot.width }
        assertTrue(abs(weightWidths[0] - weightWidths[1]) < 6f,
            "Expected equal first two weighted fields: $weightWidths")
        assertTrue(weightWidths[0] > weightWidths[2] * 1.7f,
            "Expected last field to have half the weight: $weightWidths")
        assertEquals(0, writes)
    }

    private fun hiddenAndConditional(cupertino: Boolean) = runComposeUiTest {
        val fixture = getBuiltInExamples().first { it.name == "spec-layout-sizing" }
        var data by mutableStateOf(fixture.data)
        var writes = 0
        setContent {
            JsonForms(data = data, schema = fixture.schema, uischema = fixture.uischema,
                config = fixture.config,
                renderers = if (cupertino) cupertinoRenderers else materialRenderers,
                onChange = { data = it.data; writes++ })
        }
        val hidden = onNodeWithText("Hidden children")
        if (cupertino) hidden.performScrollTo()
        hidden.performClick()
        onNodeWithText("Approval code").assertDoesNotExist()
        runOnIdle { data = JsonObject(data.jsonObject + ("needsApproval" to JsonPrimitive(true))) }
        onNodeWithText("Approval code").assertExists()
        onAllNodes(hasSetTextAction()).onFirst().performTextReplacement("AP-42")
        assertEquals(JsonPrimitive("AP-42"), data.jsonObject["approvalCode"])
        assertEquals(1, writes)

        val conditional = onNodeWithText("Conditional columns")
        if (cupertino) conditional.performScrollTo()
        conditional.performClick()
        onAllNodes(hasText("Team", substring = false)).assertCountEquals(2)
        runOnIdle { data = JsonObject(data.jsonObject + ("showTeam" to JsonPrimitive(false))) }
        onAllNodes(hasText("Team", substring = false)).assertCountEquals(0)
        assertEquals(1, writes)
    }
}
