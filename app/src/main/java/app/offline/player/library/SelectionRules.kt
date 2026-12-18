package app.offline.player.library

data class SelectionState(
    val active: Boolean = false,
    val ids: Set<Long> = emptySet(),
) {
    val count: Int get() = ids.size
}

object SelectionRules {
    fun enter(id: Long?): SelectionState =
        SelectionState(active = true, ids = if (id == null) emptySet() else setOf(id))

    fun exit(): SelectionState = SelectionState()

    fun toggle(state: SelectionState, id: Long): SelectionState {
        if (!state.active) return enter(id)
        val next = if (id in state.ids) state.ids - id else state.ids + id
        return state.copy(ids = next)
    }

    fun selectAll(visibleIds: List<Long>): SelectionState =
        SelectionState(active = true, ids = visibleIds.toSet())

    fun deselectAll(state: SelectionState): SelectionState =
        state.copy(active = true, ids = emptySet())

    fun allSelected(visibleIds: List<Long>, selected: Set<Long>): Boolean =
        visibleIds.isNotEmpty() && visibleIds.all { it in selected }

    fun prune(state: SelectionState, visibleIds: Set<Long>): SelectionState {
        if (!state.active) return state
        return state.copy(ids = state.ids.intersect(visibleIds))
    }

    fun ordered(visibleIds: List<Long>, selected: Set<Long>): List<Long> =
        visibleIds.filter { it in selected }
}
