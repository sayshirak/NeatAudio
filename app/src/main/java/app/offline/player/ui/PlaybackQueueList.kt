package app.offline.player.ui

import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.gestures.awaitEachGesture
import androidx.compose.foundation.gestures.awaitFirstDown
import androidx.compose.foundation.gestures.scrollBy
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.itemsIndexed
import androidx.compose.foundation.lazy.rememberLazyListState
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.Close
import androidx.compose.material.icons.filled.DragHandle
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableFloatStateOf
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.mutableLongStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.runtime.rememberUpdatedState
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.graphics.graphicsLayer
import androidx.compose.ui.input.nestedscroll.NestedScrollConnection
import androidx.compose.ui.input.nestedscroll.NestedScrollSource
import androidx.compose.ui.input.nestedscroll.nestedScroll
import androidx.compose.ui.input.pointer.changedToUp
import androidx.compose.ui.input.pointer.pointerInput
import androidx.compose.ui.input.pointer.positionChange
import androidx.compose.ui.layout.onSizeChanged
import androidx.compose.ui.semantics.contentDescription
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.Velocity
import androidx.compose.ui.unit.dp
import androidx.compose.ui.zIndex
import app.offline.player.playback.QueueRow
import app.offline.player.playback.QueueRules
import kotlinx.coroutines.launch

@Composable
internal fun PlaybackQueueList(
    queue: List<QueueRow>,
    queueIndex: Int,
    onPlay: (Int) -> Unit,
    onRemove: (Int) -> Unit,
    onMove: (Int, Int) -> Unit,
    modifier: Modifier = Modifier,
    onDraggingChange: (Boolean) -> Unit = {},
) {
    val s = LocalStrings.current
    val listState = rememberLazyListState()
    val scope = rememberCoroutineScope()
    var draggingUid by remember { mutableLongStateOf(0L) }
    var dragFrom by remember { mutableIntStateOf(-1) }
    var dragOffset by remember { mutableFloatStateOf(0f) }
    var itemHeightPx by remember { mutableFloatStateOf(1f) }
    var dragging by remember { mutableStateOf(false) }
    val latestQueue = rememberUpdatedState(queue)
    val latestOnDraggingChange = rememberUpdatedState(onDraggingChange)
    val latestDragging = rememberUpdatedState(dragging)
    val dropIndex = if (dragging && dragFrom in queue.indices) {
        QueueRules.dropTarget(dragFrom, dragOffset, itemHeightPx, queue.lastIndex)
    } else {
        -1
    }
    val nestedScrollConnection = remember {
        object : NestedScrollConnection {
            override fun onPreScroll(available: Offset, source: NestedScrollSource): Offset {
                return if (latestDragging.value) available else Offset.Zero
            }

            override fun onPostScroll(
                consumed: Offset,
                available: Offset,
                source: NestedScrollSource,
            ): Offset {
                return if (latestDragging.value) available else Offset.Zero
            }

            override suspend fun onPreFling(available: Velocity): Velocity {
                return if (latestDragging.value) available else Velocity.Zero
            }

            override suspend fun onPostFling(consumed: Velocity, available: Velocity): Velocity {
                return if (latestDragging.value) available else Velocity.Zero
            }
        }
    }

    fun setDragging(value: Boolean) {
        dragging = value
        latestOnDraggingChange.value(value)
    }

    LaunchedEffect(queue) {
        if (dragging && draggingUid != 0L && queue.none { it.queueUid == draggingUid }) {
            setDragging(false)
            draggingUid = 0L
            dragFrom = -1
            dragOffset = 0f
        }
    }

    LazyColumn(
        modifier = modifier.nestedScroll(nestedScrollConnection),
        state = listState,
        userScrollEnabled = !dragging,
    ) {
        itemsIndexed(queue, key = { index, row -> row.lazyKey(index) }) { index, row ->
            val isDraggingRow = dragging && (
                (draggingUid != 0L && row.queueUid == draggingUid) ||
                    (draggingUid == 0L && index == dragFrom)
                )
            val shift = when {
                !dragging || dragFrom < 0 || dropIndex < 0 -> 0f
                index == dragFrom -> dragOffset
                dragFrom < dropIndex && index in (dragFrom + 1)..dropIndex -> -itemHeightPx
                dropIndex < dragFrom && index in dropIndex until dragFrom -> itemHeightPx
                else -> 0f
            }
            val highlighted = index == queueIndex
            val dropTarget = dragging && index == dropIndex && index != dragFrom
            Row(
                Modifier
                    .fillMaxWidth()
                    .zIndex(if (isDraggingRow) 1f else 0f)
                    .graphicsLayer { translationY = shift }
                    .clip(RoundedCornerShape(12.dp))
                    .background(
                        when {
                            isDraggingRow -> MaterialTheme.colorScheme.surfaceVariant
                            dropTarget -> MaterialTheme.colorScheme.primary.copy(alpha = 0.08f)
                            else -> MaterialTheme.colorScheme.surface.copy(alpha = 0f)
                        },
                    )
                    .onSizeChanged { size ->
                        if (size.height > 0) itemHeightPx = size.height.toFloat()
                    }
                    .padding(vertical = 2.dp),
                verticalAlignment = Alignment.CenterVertically,
            ) {
                Column(
                    Modifier
                        .weight(1f)
                        .clickable(enabled = !dragging) { onPlay(index) }
                        .padding(vertical = 10.dp, horizontal = 0.dp),
                ) {
                    Text(
                        s.displayTitle(row.title),
                        color = if (highlighted) {
                            MaterialTheme.colorScheme.primary
                        } else {
                            MaterialTheme.colorScheme.onSurface
                        },
                        maxLines = 1,
                        overflow = TextOverflow.Ellipsis,
                    )
                    Text(
                        s.artistName(row.artist),
                        color = MaterialTheme.colorScheme.onSurfaceVariant,
                        maxLines = 1,
                        overflow = TextOverflow.Ellipsis,
                        style = MaterialTheme.typography.bodyMedium,
                    )
                }
                IconButton(
                    onClick = { onRemove(index) },
                    enabled = !dragging,
                    modifier = Modifier.size(40.dp),
                ) {
                    Icon(
                        Icons.Filled.Close,
                        contentDescription = s.removeFromQueue,
                        tint = MaterialTheme.colorScheme.onSurfaceVariant,
                        modifier = Modifier.size(20.dp),
                    )
                }
                Box(
                    modifier = Modifier
                        .size(40.dp)
                        .semantics { contentDescription = s.reorderQueue }
                        .pointerInput(row.queueUid, index) {
                            awaitEachGesture {
                                val down = awaitFirstDown(requireUnconsumed = false)
                                down.consume()
                                val current = latestQueue.value
                                val start = if (row.queueUid != 0L) {
                                    current.indexOfFirst { it.queueUid == row.queueUid }
                                        .takeIf { it >= 0 } ?: index
                                } else {
                                    index
                                }
                                setDragging(true)
                                draggingUid = row.queueUid
                                dragFrom = start
                                dragOffset = 0f
                                val pointerId = down.id
                                var completed = false
                                try {
                                    while (true) {
                                        val event = awaitPointerEvent()
                                        val change = event.changes.firstOrNull { it.id == pointerId } ?: break
                                        if (change.changedToUp() || !change.pressed) {
                                            change.consume()
                                            completed = true
                                            break
                                        }
                                        val amountY = change.positionChange().y
                                        change.consume()
                                        if (amountY != 0f) {
                                            dragOffset += amountY
                                            val info = listState.layoutInfo
                                            val dragged = info.visibleItemsInfo.firstOrNull { it.index == dragFrom }
                                            if (dragged != null) {
                                                val center = dragged.offset + dragged.size / 2f + dragOffset
                                                val edge = dragged.size.toFloat()
                                                val overflow = when {
                                                    center < info.viewportStartOffset + edge ->
                                                        center - (info.viewportStartOffset + edge)
                                                    center > info.viewportEndOffset - edge ->
                                                        center - (info.viewportEndOffset - edge)
                                                    else -> 0f
                                                }
                                                if (overflow != 0f) {
                                                    scope.launch { listState.scrollBy(overflow) }
                                                }
                                            }
                                        }
                                    }
                                } finally {
                                    val from = dragFrom
                                    val to = QueueRules.dropTarget(
                                        from,
                                        dragOffset,
                                        itemHeightPx,
                                        latestQueue.value.lastIndex,
                                    )
                                    val latest = latestQueue.value
                                    setDragging(false)
                                    draggingUid = 0L
                                    dragFrom = -1
                                    dragOffset = 0f
                                    if (completed && from in latest.indices && to in latest.indices && from != to) {
                                        onMove(from, to)
                                    }
                                }
                            }
                        },
                    contentAlignment = Alignment.Center,
                ) {
                    Icon(
                        Icons.Filled.DragHandle,
                        contentDescription = s.reorderQueue,
                        tint = MaterialTheme.colorScheme.onSurfaceVariant,
                        modifier = Modifier.size(22.dp),
                    )
                }
            }
        }
    }
}
