package com.abach42.superhero.superhero;

import com.abach42.superhero.shared.api.PageMeta;
import io.swagger.v3.oas.annotations.media.Schema;
import io.swagger.v3.oas.annotations.media.Schema.AccessMode;
import java.util.List;
import org.springframework.data.domain.Page;

@Schema(name = "superheroes")
public record SuperheroListDto(
        @Schema(
                title = "superheroes",
                description = "List of superheroes",
                format = "array",
                accessMode = AccessMode.READ_ONLY
        )
        List<SuperheroDto> superheroes,
        @Schema(
                title = "pagination",
                description = "Pagination meta data",
                format = "object",
                accessMode = AccessMode.READ_ONLY
        )
        PageMeta pageMeta
) {

    /*
     * instead of page.getTotalElements(), soft delete respected totals by param
     */
    public static SuperheroListDto fromPage(Page<SuperheroDto> page, long totalElements) {
        return new SuperheroListDto(
                page.getContent(),
                new PageMeta(
                        page.getPageable().getPageNumber(),
                        totalPagesRespectSoftDeleted(totalElements, page),
                        page.getPageable().getPageSize(),
                        (int) totalElements));
    }

    private static int totalPagesRespectSoftDeleted(long totalElements, Page<SuperheroDto> page) {
        return (int) Math.ceil((double) totalElements / page.getPageable().getPageSize());
    }
}
