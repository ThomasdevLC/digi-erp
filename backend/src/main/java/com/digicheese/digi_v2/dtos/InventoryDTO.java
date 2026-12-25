package com.digicheese.digi_v2.dtos;

import java.time.Instant;
import java.util.List;

public record InventoryDTO(
        Integer id, Instant createdAt, String author, String comment, List<InventoryLineDTO> lines) {}
