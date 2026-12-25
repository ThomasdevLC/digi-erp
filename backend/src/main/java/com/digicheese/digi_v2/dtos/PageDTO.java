package com.digicheese.digi_v2.dtos;

import java.util.List;
import java.util.function.Function;
import org.springframework.data.domain.Page;

public record PageDTO<T>(List<T> content, int page, int size, long totalElements, int totalPages) {

    public static <E, T> PageDTO<T> of(Page<E> page, Function<E, T> mapper) {
        return new PageDTO<>(
                page.getContent().stream().map(mapper).toList(),
                page.getNumber(),
                page.getSize(),
                page.getTotalElements(),
                page.getTotalPages());
    }
}
