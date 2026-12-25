package com.digicheese.digi_v2.dtos;

import java.util.List;

public record PageDTO<T>(List<T> content, int page, int size, long totalElements, int totalPages) {}
