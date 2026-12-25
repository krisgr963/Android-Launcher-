package com.example.model

/**
 * Pure grid geometry helpers shared by repository placement logic and UI resize/drag previews.
 */
object GridGeometry {

    fun cellToColRow(cellIndex: Int, columns: Int): Pair<Int, Int> {
        val safeCols = columns.coerceAtLeast(1)
        return (cellIndex % safeCols) to (cellIndex / safeCols)
    }

    fun colRowToCell(col: Int, row: Int, columns: Int): Int {
        return row * columns + col
    }

    fun occupiedCells(
        items: List<HomeItem>,
        columns: Int,
        rows: Int,
        excludeItemId: Long? = null,
        excludeWidgetOnly: Boolean = false
    ): Set<Int> {
        val occupied = mutableSetOf<Int>()
        for (item in items) {
            if (excludeItemId != null) {
                if (excludeWidgetOnly && item is HomeItem.Widget && item.id == excludeItemId) continue
                if (!excludeWidgetOnly && item !is HomeItem.Folder && item.id == excludeItemId) continue
            }
            if (item is HomeItem.Widget) {
                val (startCol, startRow) = cellToColRow(item.cellIndex, columns)
                for (r in startRow until (startRow + item.spanY).coerceAtMost(rows)) {
                    for (c in startCol until (startCol + item.spanX).coerceAtMost(columns)) {
                        if (c >= 0 && r >= 0) {
                            occupied.add(colRowToCell(c, r, columns))
                        }
                    }
                }
            } else {
                occupied.add(item.cellIndex)
            }
        }
        return occupied
    }

    fun fitsAt(
        col: Int,
        row: Int,
        spanX: Int,
        spanY: Int,
        columns: Int,
        rows: Int,
        occupied: Set<Int>
    ): Boolean {
        if (col < 0 || row < 0) return false
        if (spanX < 1 || spanY < 1) return false
        if (col + spanX > columns || row + spanY > rows) return false
        for (r in row until row + spanY) {
            for (c in col until col + spanX) {
                if (colRowToCell(c, r, columns) in occupied) return false
            }
        }
        return true
    }

    fun findBestCellForSpan(
        spanX: Int,
        spanY: Int,
        columns: Int,
        rows: Int,
        occupied: Set<Int>,
        preferredCellIndex: Int? = null
    ): Int? {
        val clampedSpanX = spanX.coerceIn(1, columns)
        val clampedSpanY = spanY.coerceIn(1, rows)

        if (preferredCellIndex != null) {
            val (pCol, pRow) = cellToColRow(preferredCellIndex, columns)
            // Try exact preferred cell first, then shift left/up gently so it still fits near tap
            val candidateCol = pCol.coerceIn(0, (columns - clampedSpanX).coerceAtLeast(0))
            val candidateRow = pRow.coerceIn(0, (rows - clampedSpanY).coerceAtLeast(0))
            if (fitsAt(candidateCol, candidateRow, clampedSpanX, clampedSpanY, columns, rows, occupied)) {
                return colRowToCell(candidateCol, candidateRow, columns)
            }
        }

        for (row in 0..rows - clampedSpanY) {
            for (col in 0..columns - clampedSpanX) {
                if (fitsAt(col, row, clampedSpanX, clampedSpanY, columns, rows, occupied)) {
                    return colRowToCell(col, row, columns)
                }
            }
        }
        return null
    }
}
