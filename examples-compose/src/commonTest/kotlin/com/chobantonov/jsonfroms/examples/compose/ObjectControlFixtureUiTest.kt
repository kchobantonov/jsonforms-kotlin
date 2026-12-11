package com.chobantonov.jsonfroms.examples.compose

import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.setValue
import androidx.compose.ui.test.ExperimentalTestApi
import androidx.compose.ui.test.assertCountEquals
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
import com.chobantonov.jsonfroms.cupertino.renderers.cupertinoRenderers
import com.chobantonov.jsonfroms.core.store.JsonFormsI18nState
import com.chobantonov.jsonfroms.examples.getBuiltInExamples
import com.chobantonov.jsonfroms.material.renderers.materialRenderers
import kotlin.test.Test
import kotlin.test.assertEquals
import kotlin.test.assertTrue
import kotlin.math.abs
import kotlinx.serialization.json.jsonObject
import kotlinx.serialization.json.jsonPrimitive

@OptIn(ExperimentalTestApi::class)
class ObjectControlFixtureUiTest {
    @Test fun materialImportedGeneratedAndExplicitObjectDetails() = details(false)
    @Test fun cupertinoImportedGeneratedAndExplicitObjectDetails() = details(true)
    @Test fun materialImportedRegistryAndFallback() = registry(false)
    @Test fun cupertinoImportedRegistryAndFallback() = registry(true)
    @Test fun materialImportedNestedObjectGroups() = groups(false)
    @Test fun cupertinoImportedNestedObjectGroups() = groups(true)
    @Test fun materialImportedStaticAndDynamicObjectFields() = fieldModes(false)
    @Test fun cupertinoImportedStaticAndDynamicObjectFields() = fieldModes(true)
    @Test fun materialImportedObjectErrorsStayAtObjectPaths() = validation(false)
    @Test fun cupertinoImportedObjectErrorsStayAtObjectPaths() = validation(true)

    private fun details(cupertino: Boolean) = runComposeUiTest {
        val fixture = getBuiltInExamples().first { it.name == "spec-object-control" }
        var data by mutableStateOf(fixture.data)
        var changes = 0
        setContent {
            JsonForms(data = data, schema = fixture.schema, uischema = fixture.uischema,
                uischemas = fixture.uischemas, config = fixture.config,
                renderers = if (cupertino) cupertinoRenderers else materialRenderers,
                onChange = { data = it.data; changes++ })
        }
        onNodeWithText("Trading name").assertExists()
        onAllNodes(hasSetTextAction() and hasText("Cascade Supplies")).onFirst()
            .performTextReplacement("Cascade Logistics")
        assertEquals("Cascade Logistics", data.jsonObject.getValue("identity")
            .jsonObject.getValue("tradingName").jsonPrimitive.content)
        assertEquals(1, changes)

        onNodeWithText("Explicit detail").performClick()
        onNodeWithText("Phone").assertExists()
        onNodeWithText("Email").assertExists()
        onAllNodes(hasSetTextAction() and hasText("+1 503 555 0113")).onFirst()
            .performTextReplacement("+1 503 555 0188")
        assertEquals("+1 503 555 0188", data.jsonObject.getValue("contact")
            .jsonObject.getValue("phone").jsonPrimitive.content)
        assertEquals(2, changes)
        onAllNodes(hasText("Starts on")).onFirst().assertExists()
        onAllNodes(hasText("Appointment")).onFirst().performClick()
        onAllNodes(hasSetTextAction() and hasText("2026-10-04")).onFirst()
            .performTextReplacement("2026-10-05")
        assertEquals("2026-10-05", data.jsonObject.getValue("schedule")
            .jsonObject.getValue("appointment").jsonPrimitive.content)
        assertEquals(3, changes)
    }

    private fun registry(cupertino: Boolean) = runComposeUiTest {
        val fixture = getBuiltInExamples().first { it.name == "spec-object-control" }
        var data by mutableStateOf(fixture.data)
        var changes = 0
        setContent {
            JsonForms(data = data, schema = fixture.schema, uischema = fixture.uischema,
                uischemas = fixture.uischemas, config = fixture.config,
                renderers = if (cupertino) cupertinoRenderers else materialRenderers,
                onChange = { data = it.data; changes++ })
        }
        onNodeWithText("Registry and fallback").performClick()
        onNodeWithText("Street").assertExists()
        onNodeWithText("Postcode").assertExists()
        val streetTop = onAllNodes(hasSetTextAction() and hasText("1200 NW Naito Pkwy"))
            .onFirst().fetchSemanticsNode().boundsInRoot.top
        val postcodeTop = onAllNodes(hasSetTextAction() and hasText("97209"))
            .onFirst().fetchSemanticsNode().boundsInRoot.top
        assertTrue(abs(streetTop - postcodeTop) < 3f)
        onNodeWithText("Gate code").assertExists()
        onNodeWithText("Window").assertExists()
        onNodeWithText("Contact name").assertExists()
        if (!cupertino) {
            val gateTop = onAllNodes(hasSetTextAction() and hasText("4417"))
                .onFirst().fetchSemanticsNode().boundsInRoot.top
            val contactTop = onAllNodes(hasSetTextAction() and hasText("A. Ferreira"))
                .onFirst().fetchSemanticsNode().boundsInRoot.top
            assertTrue(contactTop < gateTop)
        }
        onNodeWithText("For coordinator").assertExists()
        onNodeWithText("For office").assertExists()
        onAllNodes(hasSetTextAction() and hasText("Call on arrival")).onFirst()
            .performTextReplacement("Call at gate")
        assertEquals("Call at gate", data.jsonObject.getValue("notes")
            .jsonObject.getValue("forCoordinator").jsonPrimitive.content)
        assertEquals(1, changes)
    }

    private fun groups(cupertino: Boolean) = runComposeUiTest {
        val fixture = getBuiltInExamples().first { it.name == "spec-object-control" }
        var data by mutableStateOf(fixture.data)
        var changes = 0
        setContent {
            JsonForms(data = data, schema = fixture.schema, uischema = fixture.uischema,
                uischemas = fixture.uischemas, config = fixture.config,
                renderers = if (cupertino) cupertinoRenderers else materialRenderers,
                onChange = { data = it.data; changes++ })
        }
        onNodeWithText("Group layouts").performClick()
        onNodeWithText("Object group").assertExists()
        onNodeWithText("Nested group").assertExists()
        onNodeWithText("Approval status").assertExists()
        onNodeWithText("Permit").assertExists()
        onAllNodes(hasSetTextAction() and hasText("OR-2291")).onFirst()
            .performTextReplacement("OR-2292")
        assertEquals("OR-2292", data.jsonObject.getValue("compliance")
            .jsonObject.getValue("permit").jsonPrimitive.content)
        assertEquals(1, changes)
    }

    private fun fieldModes(cupertino: Boolean) = runComposeUiTest {
        val fixture = getBuiltInExamples().first { it.name == "spec-object-control" }
        var data by mutableStateOf(fixture.data)
        var changes = 0
        setContent {
            JsonForms(data = data, schema = fixture.schema, uischema = fixture.uischema,
                uischemas = fixture.uischemas, config = fixture.config,
                renderers = if (cupertino) cupertinoRenderers else materialRenderers,
                onChange = { data = it.data; changes++ })
        }
        val staticCategory = onAllNodesWithText("Static fields").onFirst()
        if (cupertino) staticCategory.performScrollTo()
        staticCategory.performClick()
        onNodeWithText("With title").assertExists()
        onNodeWithText("Without title").assertExists()
        onAllNodes(hasSetTextAction() and hasText("REF-104")).onFirst()
            .performTextReplacement("REF-105")
        assertEquals("REF-105", data.jsonObject.getValue("staticTitled")
            .jsonObject.getValue("reference").jsonPrimitive.content)

        val dynamicCategory = onAllNodesWithText("Dynamic fields").onFirst()
        if (cupertino) dynamicCategory.performScrollTo()
        dynamicCategory.performClick()
        onAllNodes(hasSetTextAction() and hasText("Operations")).onFirst()
            .performTextReplacement("Dispatch")
        assertEquals("Dispatch", data.jsonObject.getValue("dynamicTitled")
            .jsonObject.getValue("department").jsonPrimitive.content)

        val mixedCategory = onAllNodesWithText("Static and dynamic fields").onFirst()
        if (cupertino) mixedCategory.performScrollTo()
        mixedCategory.performClick()
        onAllNodes(hasSetTextAction() and hasText("Operations")).onFirst()
            .performTextReplacement("Fulfilment")
        assertEquals("Fulfilment", data.jsonObject.getValue("mixedTitled")
            .jsonObject.getValue("department").jsonPrimitive.content)
        assertEquals("REF-104", data.jsonObject.getValue("mixedTitled")
            .jsonObject.getValue("reference").jsonPrimitive.content)
        assertEquals(3, changes)
    }

    private fun validation(cupertino: Boolean) = runComposeUiTest {
        val fixture = getBuiltInExamples().first { it.name == "spec-object-control" }
        var data by mutableStateOf(fixture.data)
        var changes = 0
        setContent {
            JsonForms(data = data, schema = fixture.schema, uischema = fixture.uischema,
                uischemas = fixture.uischemas, config = fixture.config,
                renderers = if (cupertino) cupertinoRenderers else materialRenderers,
                i18n = JsonFormsI18nState(translateError = { error, _, _ ->
                    "ERR:${error.keyword}:${error.instancePath}"
                }),
                onChange = { data = it.data; changes++ })
        }
        onNodeWithText("Object validation").performClick()
        onAllNodes(hasText("ERR:minProperties:/preferences", substring = true)).onFirst().assertExists()
        onAllNodes(hasText("ERR:additionalProperties:/routing/legacyZone", substring = true)).onFirst().assertExists()
        onAllNodes(hasText("ERR:dependencies:/billing", substring = true)).onFirst().assertExists()
        onNodeWithText("Language").assertExists()
        onAllNodes(hasSetTextAction()).onFirst().performTextReplacement("English")
        assertEquals("English", data.jsonObject.getValue("preferences")
            .jsonObject.getValue("language").jsonPrimitive.content)
        onAllNodes(hasText("ERR:minProperties:/preferences", substring = true)).assertCountEquals(0)
        onAllNodes(hasText("ERR:additionalProperties:/routing/legacyZone", substring = true)).onFirst().assertExists()
        onAllNodes(hasText("ERR:dependencies:/billing", substring = true)).onFirst().assertExists()
        assertEquals(1, changes)
    }
}
