package com.crownfall.ia.layout;

/**
 * Virtual-canvas mapping for scrollable menus. Only the visible viewport is ever rendered.
 */
public final class Viewport {

    private Viewport() {
    }

    /**
     * Chest slots covering the inclusive rectangle
     * [{@code startRow}..{@code endRow}] x [{@code startCol}..{@code endCol}].
     */
    public static int[] slots(int startRow, int endRow, int startCol, int endCol) {
        int height = Math.max(0, endRow - startRow + 1);
        int width = Math.max(0, endCol - startCol + 1);
        int[] result = new int[height * width];
        int index = 0;
        for (int row = startRow; row <= endRow; row++) {
            for (int col = startCol; col <= endCol; col++) {
                result[index++] = Slots.at(row, col);
            }
        }
        return result;
    }

    public static int width(int startCol, int endCol) {
        return Math.max(0, endCol - startCol + 1);
    }

    public static int height(int startRow, int endRow) {
        return Math.max(0, endRow - startRow + 1);
    }

    /**
     * Content index for a vertical scroll: items fill rows left-to-right.
     *
     * @return index into the content list, or -1 when the cell is past the end
     */
    public static int verticalContentIndex(int scrollRows, int width, int rowOffset, int colOffset, int itemCount) {
        int index = scrollRows * width + rowOffset * width + colOffset;
        return index >= 0 && index < itemCount ? index : -1;
    }

    /**
     * Content index for a horizontal scroll: items fill columns top-to-bottom.
     */
    public static int horizontalContentIndex(int scrollCols, int height, int rowOffset, int colOffset, int itemCount) {
        int index = (scrollCols + colOffset) * height + rowOffset;
        return index >= 0 && index < itemCount ? index : -1;
    }

    /** Max row offset for a vertical scroll. */
    public static int maxVerticalOffset(int itemCount, int width, int height) {
        if (width <= 0 || height <= 0) {
            return 0;
        }
        int contentRows = (Math.max(0, itemCount) + width - 1) / width;
        return Math.max(0, contentRows - height);
    }

    /** Max column offset for a horizontal scroll. */
    public static int maxHorizontalOffset(int itemCount, int height, int width) {
        if (height <= 0 || width <= 0) {
            return 0;
        }
        int contentCols = (Math.max(0, itemCount) + height - 1) / height;
        return Math.max(0, contentCols - width);
    }

    public static int clampOffset(int offset, int max) {
        if (offset < 0) {
            return 0;
        }
        return Math.min(offset, Math.max(0, max));
    }
}
