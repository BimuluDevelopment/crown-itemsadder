package com.crownfall.ia.layout;

/**
 * Page-index arithmetic for paginated menus. Kept Bukkit-free so it can be unit-tested.
 */
public final class Pagination {

    private Pagination() {
    }

    /**
     * @return number of pages needed to hold {@code total} items at {@code perPage} per page,
     *         at least 1 so an empty list still has a blank page
     */
    public static int pageCount(int total, int perPage) {
        if (perPage <= 0) {
            return 1;
        }
        return Math.max(1, (Math.max(0, total) + perPage - 1) / perPage);
    }

    /** Zero-based last page index. */
    public static int maxPage(int total, int perPage) {
        return pageCount(total, perPage) - 1;
    }

    public static int clampPage(int page, int total, int perPage) {
        int max = maxPage(total, perPage);
        if (page < 0) {
            return 0;
        }
        return Math.min(page, max);
    }

    public static int startIndex(int page, int perPage) {
        return Math.max(0, page) * Math.max(1, perPage);
    }
}
