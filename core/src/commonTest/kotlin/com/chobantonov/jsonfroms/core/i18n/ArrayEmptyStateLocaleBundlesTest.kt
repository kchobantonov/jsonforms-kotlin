package com.chobantonov.jsonfroms.core.i18n

import com.chobantonov.jsonfroms.core.store.JsonFormsI18nState
import com.chobantonov.jsonfroms.core.store.Translator
import kotlin.test.Test
import kotlin.test.assertEquals

class ArrayEmptyStateLocaleBundlesTest {
    @Test fun listDetailResizeLabelUsesLocaleAndScopedOverride() {
        val english = JsonFormsI18nState(locale = "en")
        val bulgarian = JsonFormsI18nState(locale = "bg-BG")
        assertEquals("Resize list and detail panes", translateListDetailResizeLabel(english, "rows"))
        assertEquals("Промени размера на списъка и панела с подробности",
            translateListDetailResizeLabel(bulgarian, "rows"))
        val overridden = bulgarian.copy(translate = Translator { key, fallback, _ ->
            if (key == "rows.resizeAriaLabel") {
                assertEquals("Промени размера на списъка и панела с подробности", fallback)
                "Оразмери панелите"
            } else fallback
        })
        assertEquals("Оразмери панелите", translateListDetailResizeLabel(overridden, "rows"))
    }

    @Test fun englishAndBulgarianFallbacksCoverBothEmptyStates() {
        val english = JsonFormsI18nState(locale = "en")
        val bulgarian = JsonFormsI18nState(locale = "bg-BG")

        assertEquals("No data", translateArrayEmptyState(english, "items"))
        assertEquals("No selection", translateArrayEmptyState(english, "items", selectionPrompt = true))
        assertEquals("Няма данни", translateArrayEmptyState(bulgarian, "items"))
        assertEquals("Няма избран елемент", translateArrayEmptyState(bulgarian, "items", selectionPrompt = true))
    }

    @Test fun scopedHostTranslationOverridesLocalizedDefaults() {
        val values = mapOf<String, Any?>("label" to "Tasks")
        val received = mutableListOf<Triple<String, String?, Map<String, Any?>>>()
        val i18n = JsonFormsI18nState(locale = "bg", translate = Translator { key, fallback, args ->
            received += Triple(key, fallback, args)
            if (key == "tasks.noDataMessage") "Празен списък" else fallback
        })

        assertEquals("Празен списък", translateArrayEmptyState(i18n, "tasks", values = values))
        assertEquals("Няма избран елемент", translateArrayEmptyState(i18n, "tasks", selectionPrompt = true, values = values))
        assertEquals("tasks.noDataMessage", received[0].first)
        assertEquals("Няма данни", received[0].second)
        assertEquals(values, received[0].third)
        assertEquals("tasks.noSelectionMessage", received[1].first)
    }
}
