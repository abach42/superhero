package com.abach42.superhero.shared.api;

import io.swagger.v3.oas.annotations.media.Schema;
import io.swagger.v3.oas.annotations.media.Schema.AccessMode;

/**
 * Pagination meta data of a list response.
 */
public record PageMeta(
        @Schema(
                title = "page number",
                example = "0",
                description = "Actual page number, first page is 0",
                format = "integer",
                accessMode = AccessMode.READ_ONLY
        )
        Integer pageNumber,
        @Schema(
                title = "total pages",
                description = "Number of total pages of actual query",
                format = "integer",
                accessMode = AccessMode.READ_ONLY
        )
        Integer totalPages,
        @Schema(
                title = "page size",
                description = "Number of elements per page",
                format = "integer",
                accessMode = AccessMode.READ_ONLY
        )
        Integer pageSize,
        @Schema(
                title = "total elements",
                description = "Number of total elements of query",
                format = "integer",
                accessMode = AccessMode.READ_ONLY
        )
        Integer totalElements
) {

}
