package com.hehcker.deviceinfo.ui.component.list

import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.lazy.LazyListScope
import androidx.compose.runtime.Composable
import androidx.compose.runtime.Immutable
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Shape
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.dp
import com.hehcker.deviceinfo.ui.component.title.CategoryTitle
import com.hehcker.deviceinfo.ui.theme.WRShapeDefaults

// position of an item inside a group of connected list items
@Immutable
data class GroupPosition(val index: Int, val count: Int) {
    init {
        require(count > 0 && index in 0 until count) { "index $index out of 0..<$count" }
    }

    val isFirst: Boolean get() = index == 0
    val isLast: Boolean get() = index == count - 1

    companion object {
        val Single = GroupPosition(index = 0, count = 1)
    }
}

// shape for header cards and other non-InfoListItem elements in a group
val GroupPosition.shape: Shape
    @Composable get() = when {
        count == 1 -> WRShapeDefaults.cardShape
        isFirst -> WRShapeDefaults.topListItemShape
        isLast -> WRShapeDefaults.bottomListItemShape
        else -> WRShapeDefaults.middleListItemShape
    }

@DslMarker
annotation class ListGroupDsl

@ListGroupDsl
class ListGroupScope internal constructor() {
    internal class Entry(
        val key: Any?,
        val contentType: Any?,
        val content: @Composable (GroupPosition) -> Unit,
    )

    internal val entries = mutableListOf<Entry>()

    fun item(
        key: Any? = null,
        contentType: Any? = null,
        content: @Composable (position: GroupPosition) -> Unit,
    ) {
        entries += Entry(key, contentType, content)
    }

    fun <T> items(
        items: List<T>,
        key: ((T) -> Any)? = null,
        contentType: (T) -> Any? = { null },
        content: @Composable (item: T, position: GroupPosition) -> Unit,
    ) {
        items.forEach { item ->
            entries += Entry(key?.invoke(item), contentType(item)) { position -> content(item, position) }
        }
    }
}

// group of connected list items, positions are counted automatically
// empty group emits nothing, keys must be unique across the whole LazyColumn
fun LazyListScope.listGroup(
    title: String? = null,
    topSpacing: Dp = 0.dp,
    content: ListGroupScope.() -> Unit,
) {
    val entries = ListGroupScope().apply(content).entries
    if (entries.isEmpty()) return

    if (topSpacing > 0.dp) {
        item(contentType = "group_spacer") { Spacer(Modifier.height(topSpacing)) }
    }
    if (title != null) {
        item(contentType = "group_title") { CategoryTitle(title) }
    }
    entries.forEachIndexed { index, entry ->
        val position = GroupPosition(index, entries.size)
        item(key = entry.key, contentType = entry.contentType) { entry.content(position) }
    }
}
