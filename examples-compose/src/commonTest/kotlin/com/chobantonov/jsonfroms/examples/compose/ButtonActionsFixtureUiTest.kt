package com.chobantonov.jsonfroms.examples.compose

import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.verticalScroll
import androidx.compose.ui.Modifier
import androidx.compose.ui.test.ExperimentalTestApi
import androidx.compose.ui.test.assertIsEnabled
import androidx.compose.ui.test.assertIsNotEnabled
import androidx.compose.ui.test.onNodeWithText
import androidx.compose.ui.test.performClick
import androidx.compose.ui.test.performScrollTo
import androidx.compose.ui.test.v2.runComposeUiTest
import com.chobantonov.jsonfroms.compose.JsonForms
import com.chobantonov.jsonfroms.extended.renderers.ExtendedActionEvent
import com.chobantonov.jsonfroms.extended.renderers.ExtendedActionEventHandler
import com.chobantonov.jsonfroms.extended.renderers.ExtendedActionEventHandlerConfigKey
import com.chobantonov.jsonfroms.extended.renderers.ExtendedScriptHandler
import com.chobantonov.jsonfroms.extended.renderers.ExtendedScriptHandlerConfigKey
import com.chobantonov.jsonfroms.extended.renderers.cupertinoExtendedRenderers
import com.chobantonov.jsonfroms.extended.renderers.materialExtendedRenderers
import com.chobantonov.jsonfroms.examples.getBuiltInExamples
import kotlin.test.Test
import kotlin.test.assertEquals
import kotlinx.coroutines.CompletableDeferred
import kotlinx.serialization.json.jsonPrimitive

@OptIn(ExperimentalTestApi::class)
class ButtonActionsFixtureUiTest {
    @Test fun materialImportedActionsPassParametersAndDataToHost() = actions(false)
    @Test fun cupertinoImportedActionsPassParametersAndDataToHost() = actions(true)
    @Test fun materialImportedScriptAndActionPrecedence() = script(false)
    @Test fun cupertinoImportedScriptAndActionPrecedence() = script(true)
    @Test fun materialImportedSlowActionDisablesUntilCompletion() = slow(false)
    @Test fun cupertinoImportedSlowActionDisablesUntilCompletion() = slow(true)

    private fun actions(cupertino: Boolean) = runComposeUiTest {
        val fixture = getBuiltInExamples().first { it.name == "spec-button-actions" }
        val events = mutableListOf<ExtendedActionEvent>()
        var changes = 0
        setContent {
            Column(Modifier.verticalScroll(rememberScrollState())) {
                JsonForms(data = fixture.data, schema = fixture.schema, uischema = fixture.uischema,
                    config = fixture.config + mapOf(ExtendedActionEventHandlerConfigKey to
                        ExtendedActionEventHandler(events::add)),
                    renderers = if (cupertino) cupertinoExtendedRenderers else materialExtendedRenderers,
                    onChange = { changes++ })
            }
        }
        onNodeWithText("Unavailable").assertIsNotEnabled()
        for (label in listOf("Български", "English", "Submit", "Reset", "Discard", "Declares neither")) {
            onNodeWithText(label).assertIsEnabled()
            onNodeWithText(label).performScrollTo().performClick()
            waitForIdle()
        }
        waitUntil(timeoutMillis = 3_000) { events.size == 6 }
        assertEquals(listOf("setLocale", "setLocale", "submit", "reset", "discard", ""),
            events.map { it.action })
        assertEquals("bg", events[0].params.getValue("locale").jsonPrimitive.content)
        assertEquals("en", events[1].params.getValue("locale").jsonPrimitive.content)
        assertEquals(events.map { fixture.data }, events.map { it.context.data })
        assertEquals(0, changes)
    }

    private fun script(cupertino: Boolean) = runComposeUiTest {
        val fixture = getBuiltInExamples().first { it.name == "spec-button-actions" }
        val actions = mutableListOf<String>()
        val scripts = mutableListOf<String>()
        var changes = 0
        setContent {
            Column(Modifier.verticalScroll(rememberScrollState())) {
                JsonForms(data = fixture.data, schema = fixture.schema, uischema = fixture.uischema,
                    config = fixture.config + mapOf(
                        ExtendedActionEventHandlerConfigKey to ExtendedActionEventHandler { actions += it.action },
                        ExtendedScriptHandlerConfigKey to ExtendedScriptHandler { source, _ -> scripts += source },
                    ),
                    renderers = if (cupertino) cupertinoExtendedRenderers else materialExtendedRenderers,
                    onChange = { changes++ })
            }
        }
        onNodeWithText("Script").performScrollTo().performClick()
        onNodeWithText("Log the form data").performScrollTo().performClick()
        waitForIdle()
        assertEquals(listOf("console.log(this.context.core.data);"), scripts)
        assertEquals(emptyList(), actions)
        onNodeWithText("Declares both").performScrollTo().performClick()
        waitForIdle()
        assertEquals(listOf("submit"), actions)
        assertEquals(1, scripts.size)
        assertEquals(0, changes)
    }

    private fun slow(cupertino: Boolean) = runComposeUiTest {
        val fixture = getBuiltInExamples().first { it.name == "spec-button-actions" }
        val gate = CompletableDeferred<Unit>()
        val actions = mutableListOf<String>()
        var changes = 0
        setContent {
            Column(Modifier.verticalScroll(rememberScrollState())) {
                JsonForms(data = fixture.data, schema = fixture.schema, uischema = fixture.uischema,
                    config = fixture.config + mapOf(ExtendedActionEventHandlerConfigKey to
                        ExtendedActionEventHandler { event ->
                            actions += event.action
                            if (event.action == "slowExample") gate.await()
                        }),
                    renderers = if (cupertino) cupertinoExtendedRenderers else materialExtendedRenderers,
                    onChange = { changes++ })
            }
        }
        val button = onNodeWithText("Submit slowly")
        button.performScrollTo()
        mainClock.autoAdvance = false
        button.performClick()
        mainClock.advanceTimeBy(100)
        button.assertIsNotEnabled()
        assertEquals(listOf("slowExample"), actions)
        runOnIdle { gate.complete(Unit) }
        mainClock.advanceTimeBy(100)
        mainClock.autoAdvance = true
        button.assertIsEnabled()
        assertEquals(0, changes)
    }
}
