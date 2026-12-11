package com.chobantonov.jsonfroms.examples.compose

import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.verticalScroll
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.setValue
import androidx.compose.ui.Modifier
import androidx.compose.ui.test.ExperimentalTestApi
import androidx.compose.ui.test.hasContentDescription
import androidx.compose.ui.test.hasSetTextAction
import androidx.compose.ui.test.hasText
import androidx.compose.ui.test.onAllNodesWithText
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
import kotlinx.serialization.json.jsonArray
import kotlinx.serialization.json.jsonObject
import kotlinx.serialization.json.jsonPrimitive

@OptIn(ExperimentalTestApi::class)
class CollectionPaginationFixtureUiTest {
    @Test fun materialImportedRecruitmentPagesAndEditsAbsoluteRow() = pages(false)
    @Test fun cupertinoImportedRecruitmentPagesAndEditsAbsoluteRow() = pages(true)
    @Test fun materialImportedRecruitmentPageSizeTen() = pageSize(false)
    @Test fun cupertinoImportedRecruitmentPageSizeTen() = pageSize(true)
    @Test fun materialImportedRecruitmentDeleteClampsLastPage() = deleteLastPage(false)
    @Test fun cupertinoImportedRecruitmentDeleteClampsLastPage() = deleteLastPage(true)

    private fun pages(cupertino: Boolean) = runComposeUiTest {
        val fixture = getBuiltInExamples().first { it.name == "spec-collection-pagination" }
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
        onNodeWithText("Applicant 01").assertExists()
        onNodeWithText("Applicant 05").assertExists()
        onNodeWithText("Applicant 06").assertDoesNotExist()
        onNodeWithContentDescription("Next page").performScrollTo().performClick()
        onNodeWithText("Applicant 06").assertExists()
        onNodeWithText("Applicant 10").assertExists()
        onNodeWithText("Applicant 01").assertDoesNotExist()
        onNodeWithContentDescription("Next page").performScrollTo().performClick()
        onNodeWithText("Applicant 11").assertExists()
        onNodeWithText("Applicant 12").assertExists()
        onNodeWithText("Applicant 10").assertDoesNotExist()
        assertEquals(0, changes)
        onAllNodes(hasSetTextAction() and hasText("Applicant 12")).onFirst()
            .performTextReplacement("Applicant 12 selected")
        assertEquals("Applicant 12 selected", data.jsonObject.getValue("applicants")
            .jsonArray[11].jsonObject.getValue("name").jsonPrimitive.content)
        assertEquals("applicant1@example.com", data.jsonObject.getValue("applicants")
            .jsonArray[0].jsonObject.getValue("email").jsonPrimitive.content)
        assertEquals(1, changes)
    }

    private fun pageSize(cupertino: Boolean) = runComposeUiTest {
        val fixture = getBuiltInExamples().first { it.name == "spec-collection-pagination" }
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
        onNodeWithText("1 of 2").assertExists()
        onNodeWithText("Applicant 10").assertExists()
        onNodeWithText("Applicant 11").assertDoesNotExist()
        onNodeWithContentDescription("Next page").performScrollTo().performClick()
        onNodeWithText("2 of 2").assertExists()
        onNodeWithText("Applicant 11").assertExists()
        onNodeWithText("Applicant 01").assertDoesNotExist()
        assertEquals(0, changes)
    }

    private fun deleteLastPage(cupertino: Boolean) = runComposeUiTest {
        val fixture = getBuiltInExamples().first { it.name == "spec-collection-pagination" }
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
        onNodeWithText("Applicant 12").assertExists()
        onAllNodes(hasContentDescription("Delete item")).onLast().performClick()
        onNodeWithText("Yes").performClick()
        onNodeWithText("Applicant 12").assertDoesNotExist()
        onNodeWithText("Applicant 11").assertExists()
        assertEquals(11, data.jsonObject.getValue("applicants").jsonArray.size)
        onAllNodes(hasContentDescription("Delete item")).onFirst().performClick()
        onNodeWithText("Yes").performClick()
        onNodeWithText("2 of 2").assertExists()
        onNodeWithText("Applicant 10").assertExists()
        onNodeWithText("Applicant 11").assertDoesNotExist()
        assertEquals(10, data.jsonObject.getValue("applicants").jsonArray.size)
        assertEquals(2, changes)
    }
}
