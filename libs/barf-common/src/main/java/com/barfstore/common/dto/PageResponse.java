package com.barfstore.common.dto;

import java.util.List;
import java.util.function.Function;
import org.springframework.data.domain.Page;

public record PageResponse<T>(
    List<T> content, int page, int size, long totalElements, int totalPages, boolean last) {

  // Use when you already have a List and raw metadata
  public static <T> PageResponse<T> of(
      List<T> content, int page, int size, long totalElements, int totalPages, boolean last) {
    return new PageResponse<>(content, page, size, totalElements, totalPages, last);
  }

  // Use when you have a Spring Page<S> and a mapper function S -> T
  public static <S, T> PageResponse<T> from(Page<S> page, Function<S, T> mapper) {
    return new PageResponse<>(
        page.getContent().stream().map(mapper).toList(),
        page.getNumber(),
        page.getSize(),
        page.getTotalElements(),
        page.getTotalPages(),
        page.isLast());
  }
}
