package com.chobantonov.jsonfroms.core.i18n

import kotlinx.serialization.json.JsonObject
import kotlinx.serialization.json.JsonPrimitive
import com.chobantonov.jsonfroms.core.store.JsonFormsI18nState

/** Built-in fallbacks for array action tooltips and accessible names. */
val arrayActionLocaleBundles: Map<String, JsonObject> = mapOf(
    "bg" to JsonObject(mapOf(
        "arrayAction.addTooltip" to JsonPrimitive("Добави елемент"),
        "arrayAction.addAriaLabel" to JsonPrimitive("Добави елемент"),
        "arrayAction.up" to JsonPrimitive("Премести нагоре"),
        "arrayAction.upAriaLabel" to JsonPrimitive("Премести нагоре"),
        "arrayAction.down" to JsonPrimitive("Премести надолу"),
        "arrayAction.downAriaLabel" to JsonPrimitive("Премести надолу"),
        "arrayAction.removeTooltip" to JsonPrimitive("Изтрий"),
        "arrayAction.removeAriaLabel" to JsonPrimitive("Изтрий елемент"),
        "arrayAction.expandTooltip" to JsonPrimitive("Разгъни елемент"),
        "arrayAction.expandAriaLabel" to JsonPrimitive("Разгъни елемент"),
        "arrayAction.collapseTooltip" to JsonPrimitive("Свий елемент"),
        "arrayAction.collapseAriaLabel" to JsonPrimitive("Свий елемент"),
        "arrayAction.noDataMessage" to JsonPrimitive("Няма данни"),
        "arrayAction.noSelectionMessage" to JsonPrimitive("Няма избран елемент"),
        "arrayAction.resizeAriaLabel" to JsonPrimitive("Промени размера на списъка и панела с подробности"),
    )),
)

/** Localized array empty states, with the control's scoped key taking precedence. */
fun translateArrayEmptyState(
    i18n: JsonFormsI18nState,
    i18nKeyPrefix: String?,
    selectionPrompt: Boolean = false,
    values: Map<String, Any?> = emptyMap(),
): String {
    val key = if (selectionPrompt) "noSelectionMessage" else "noDataMessage"
    val fallback = if (selectionPrompt) "No selection" else "No data"
    return translateRendererText(
        i18n.translate, i18n.locale, key, fallback, arrayActionLocaleBundles,
        values, i18nKeyPrefix, bundleKey = "arrayAction.$key",
    )
}

fun translateListDetailResizeLabel(
    i18n: JsonFormsI18nState,
    i18nKeyPrefix: String?,
    values: Map<String, Any?> = emptyMap(),
): String = translateRendererText(
    i18n.translate, i18n.locale, "resizeAriaLabel", "Resize list and detail panes",
    arrayActionLocaleBundles, values, i18nKeyPrefix, bundleKey = "arrayAction.resizeAriaLabel",
)
