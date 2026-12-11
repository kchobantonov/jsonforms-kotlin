package com.chobantonov.jsonfroms.material.renderers.complex

import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.padding
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.runtime.CompositionLocalProvider
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.compositionLocalOf
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.unit.dp
import com.chobantonov.jsonfroms.compose.ComposeJsonFormsRendererProps
import com.chobantonov.jsonfroms.compose.JsonFormsDispatchRenderer
import com.chobantonov.jsonfroms.compose.JsonFormsActionIcons
import com.chobantonov.jsonfroms.compose.useJsonForms
import com.chobantonov.jsonfroms.core.actions.UpdateAction
import com.chobantonov.jsonfroms.core.confirmation.ConfirmationOperation
import com.chobantonov.jsonfroms.core.confirmation.resolveConfirmationDecision
import com.chobantonov.jsonfroms.core.i18n.translateConfirmationText
import com.chobantonov.jsonfroms.core.i18n.translateArrayValidationIndicator
import com.chobantonov.jsonfroms.core.i18n.translateRendererText
import com.chobantonov.jsonfroms.core.mappers.StatePropsOfControl
import com.chobantonov.jsonfroms.core.mappers.resolveContainerValidationOptions
import com.chobantonov.jsonfroms.core.models.ControlElement
import com.chobantonov.jsonfroms.core.models.UiSchemaElement
import com.chobantonov.jsonfroms.core.models.toUiSchemaElement
import com.chobantonov.jsonfroms.core.util.JsonPath
import com.chobantonov.jsonfroms.material.renderers.ActionTooltip
import com.chobantonov.jsonfroms.material.renderers.layouts.ErrorIndicator
import kotlinx.serialization.json.JsonArray
import kotlinx.serialization.json.JsonElement
import kotlinx.serialization.json.JsonObject
import kotlinx.serialization.json.JsonPrimitive
import kotlinx.serialization.json.contentOrNull

private data class RecursiveTreeNode(
    val path: String,
    val label: String,
    val depth: Int,
)

private data class PendingTreeNode(val node: RecursiveTreeNode, val snapshot: JsonObject)

private val recursiveTreeLocaleBundles = mapOf(
    "en" to JsonObject(mapOf(
        "recursiveTree.rename" to JsonPrimitive("Rename node"),
        "recursiveTree.delete" to JsonPrimitive("Delete node"),
        "recursiveTree.name" to JsonPrimitive("Name"),
        "recursiveTree.apply" to JsonPrimitive("Apply"),
        "recursiveTree.cancel" to JsonPrimitive("Cancel"),
    )),
    "bg" to JsonObject(mapOf(
        "recursiveTree.rename" to JsonPrimitive("Преименуване на възел"),
        "recursiveTree.delete" to JsonPrimitive("Изтриване на възел"),
        "recursiveTree.name" to JsonPrimitive("Име"),
        "recursiveTree.apply" to JsonPrimitive("Прилагане"),
        "recursiveTree.cancel" to JsonPrimitive("Отказ"),
    )),
)

internal data class RecursiveTreeChildLinks(
    val collectionPath: String,
    val labelProperty: String,
    val select: (String) -> Unit,
)

internal val LocalRecursiveTreeChildLinks = compositionLocalOf<RecursiveTreeChildLinks?> { null }

private fun recursiveTreeNodes(
    value: JsonElement?,
    path: String,
    childrenProperty: String,
    labelProperty: String,
): List<RecursiveTreeNode> {
    val result = mutableListOf<RecursiveTreeNode>()
    fun visit(node: JsonElement?, nodePath: String, depth: Int, index: Int) {
        val objectValue = node as? JsonObject ?: return
        val label = (objectValue[labelProperty] as? JsonPrimitive)?.contentOrNull
            ?.takeIf(String::isNotBlank) ?: (index + 1).toString()
        result += RecursiveTreeNode(nodePath, label, depth)
        val children = objectValue[childrenProperty] as? JsonArray ?: return
        children.forEachIndexed { childIndex, child ->
            visit(child, "$nodePath.$childrenProperty.$childIndex", depth + 1, childIndex)
        }
    }
    visit(value, path, 0, 0)
    return result
}

/** Selected-node presentation for recursive oneOf controls. The ordinary oneOf renderer remains
 * responsible for the selected node's branch and its registered detail layout. */
@Composable
internal fun MaterialRecursiveTreeRenderer(
    props: ComposeJsonFormsRendererProps,
    controlProps: StatePropsOfControl,
    control: ControlElement,
) {
    val settings = control.options["recursiveTree"] as? JsonObject ?: return
    val childrenProperty = (settings["childrenProperty"] as? JsonPrimitive)?.contentOrNull
        ?.takeIf(String::isNotBlank) ?: return
    val labelProperty = (settings["labelProperty"] as? JsonPrimitive)?.contentOrNull
        ?.takeIf(String::isNotBlank) ?: return
    val value = JsonPath.get(props.state.jsonforms.core.data, controlProps.path)
    val nodes = recursiveTreeNodes(value, controlProps.path, childrenProperty, labelProperty)
    var requestedPath by remember(controlProps.path) { mutableStateOf(controlProps.path) }
    val selectedPath = if (nodes.any { it.path == requestedPath }) requestedPath else
        generateSequence(requestedPath.substringBeforeLast('.', "")) { candidate ->
            candidate.substringBeforeLast('.', "").takeIf(String::isNotEmpty)
        }.firstOrNull { ancestor -> nodes.any { it.path == ancestor } } ?: controlProps.path
    LaunchedEffect(selectedPath) {
        if (requestedPath != selectedPath) requestedPath = selectedPath
    }
    val errorIndex = useJsonForms().containerErrorIndex
    val validationOptions = resolveContainerValidationOptions(
        control.options, controlProps.config, defaultIndicator = true)
    val canMutate = controlProps.enabled && !controlProps.readonly &&
        !useJsonForms().controller.hasPendingOwnedWork
    var pendingRename by remember(controlProps.path) { mutableStateOf<PendingTreeNode?>(null) }
    var renameDraft by remember(controlProps.path) { mutableStateOf("") }
    var pendingDelete by remember(controlProps.path) { mutableStateOf<PendingTreeNode?>(null) }
    val i18n = props.state.jsonforms.i18n
    fun label(key: String, fallback: String): String = translateRendererText(
        i18n.translate, i18n.locale, key, fallback, recursiveTreeLocaleBundles)
    fun removeNode(pending: PendingTreeNode) {
        if (!canMutate || pending.node.path == controlProps.path) return
        val parentPath = pending.node.path.substringBeforeLast('.')
        val index = pending.node.path.substringAfterLast('.').toIntOrNull() ?: return
        props.dispatch(UpdateAction(parentPath, updater = { current ->
            val array = current as? JsonArray ?: return@UpdateAction current
            if (index !in array.indices || array[index] != pending.snapshot) current
            else JsonArray(array.filterIndexed { position, _ -> position != index })
        }))
    }
    val detail = (settings["detail"] as? JsonObject)?.toUiSchemaElement()
        ?: ControlElement(scope = "#", label = control.label)
    val safeDetail: UiSchemaElement = if (detail is ControlElement)
        detail.copy(options = detail.options - "recursiveTree") else detail

    Column(Modifier.fillMaxWidth(), verticalArrangement = Arrangement.spacedBy(8.dp)) {
        Text(controlProps.label, style = MaterialTheme.typography.titleMedium)
        if (nodes.isEmpty()) return@Column
        Row(Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.spacedBy(12.dp)) {
            Column(Modifier.weight(1f).testTag("recursive-tree-nodes")) {
                nodes.forEach { node ->
                    Row(Modifier.fillMaxWidth().padding(start = (node.depth * 16).dp)) {
                        TextButton(
                            onClick = { requestedPath = node.path },
                            modifier = Modifier.weight(1f).testTag("recursive-tree-node-${node.path}"),
                        ) {
                            Text(node.label, color = if (selectedPath == node.path)
                                MaterialTheme.colorScheme.primary else MaterialTheme.colorScheme.onSurface)
                            val errors = errorIndex.errorsAtOrBelow(node.path)
                            if (errors.isNotEmpty() && validationOptions.showIndicator) {
                                val count = errors.size.takeIf { validationOptions.showCount }
                                ErrorIndicator(errors, count,
                                    translateArrayValidationIndicator(i18n, count))
                            }
                        }
                        if (canMutate) {
                            ActionTooltip(label("recursiveTree.rename", "Rename node")) {
                                IconButton(onClick = {
                                    val snapshot = JsonPath.get(props.state.jsonforms.core.data,
                                        node.path) as? JsonObject ?: return@IconButton
                                    pendingRename = PendingTreeNode(node, snapshot)
                                    renameDraft = (snapshot[labelProperty] as? JsonPrimitive)
                                        ?.contentOrNull.orEmpty()
                                }, modifier = Modifier.testTag("recursive-tree-rename-${node.path}")) {
                                    Icon(JsonFormsActionIcons.Rename,
                                        contentDescription = label("recursiveTree.rename", "Rename node"))
                                }
                            }
                            if (node.path != controlProps.path) ActionTooltip(
                                label("recursiveTree.delete", "Delete node")) {
                                IconButton(onClick = {
                                    val snapshot = JsonPath.get(props.state.jsonforms.core.data,
                                        node.path) as? JsonObject ?: return@IconButton
                                    val pending = PendingTreeNode(node, snapshot)
                                    val decision = resolveConfirmationDecision(
                                        ConfirmationOperation.Delete, "recursiveTree", listOf(snapshot),
                                        control.options, controlProps.config)
                                    if (decision.required) pendingDelete = pending else removeNode(pending)
                                }, modifier = Modifier.testTag("recursive-tree-delete-${node.path}")) {
                                    Icon(JsonFormsActionIcons.Delete,
                                        contentDescription = label("recursiveTree.delete", "Delete node"))
                                }
                            }
                        }
                    }
                }
            }
            Column(Modifier.weight(2f).testTag("recursive-tree-detail")) {
                CompositionLocalProvider(LocalRecursiveTreeChildLinks provides RecursiveTreeChildLinks(
                    collectionPath = "$selectedPath.$childrenProperty",
                    labelProperty = labelProperty,
                    select = { requestedPath = it },
                )) {
                    JsonFormsDispatchRenderer(props.copy(
                        schema = controlProps.schema,
                        rootSchema = controlProps.rootSchema,
                        uischema = safeDetail,
                        path = selectedPath,
                        enabled = controlProps.enabled,
                        id = "${controlProps.id}-recursive-tree-detail",
                    ))
                }
            }
        }
    }
    pendingRename?.let { pending ->
        AlertDialog(
            onDismissRequest = { pendingRename = null },
            title = { Text(label("recursiveTree.rename", "Rename node")) },
            text = { OutlinedTextField(value = renameDraft, onValueChange = { renameDraft = it },
                label = { Text(label("recursiveTree.name", "Name")) }) },
            confirmButton = { TextButton(onClick = {
                if (canMutate) props.dispatch(UpdateAction(pending.node.path, updater = { current ->
                    if (current != pending.snapshot || current !is JsonObject) current else
                        JsonObject(current + (labelProperty to JsonPrimitive(renameDraft)))
                }))
                pendingRename = null
            }) { Text(label("recursiveTree.apply", "Apply")) } },
            dismissButton = { TextButton(onClick = { pendingRename = null }) {
                Text(label("recursiveTree.cancel", "Cancel"))
            } },
        )
    }
    pendingDelete?.let { pending ->
        AlertDialog(
            onDismissRequest = { pendingDelete = null },
            title = { Text(translateConfirmationText(i18n, "confirm.delete.title", "Delete this value?")) },
            text = { Text(translateConfirmationText(i18n, "confirm.delete.message",
                "The value will be removed. This cannot be undone from here.")) },
            confirmButton = { TextButton(onClick = {
                removeNode(pending)
                pendingDelete = null
            }) { Text(translateConfirmationText(i18n, "confirm.accept", "Yes")) } },
            dismissButton = { TextButton(onClick = { pendingDelete = null }) {
                Text(translateConfirmationText(i18n, "confirm.decline", "No"))
            } },
        )
    }
}
