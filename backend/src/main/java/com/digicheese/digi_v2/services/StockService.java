package com.digicheese.digi_v2.services;

import com.digicheese.digi_v2.dtos.PageDTO;
import com.digicheese.digi_v2.dtos.StockDTO;
import com.digicheese.digi_v2.dtos.StockSearchDTO;
import com.digicheese.digi_v2.mappers.StockMapper;
import com.digicheese.digi_v2.models.Stock;
import com.digicheese.digi_v2.repositories.StockRepository;
import org.springframework.data.domain.Page;
import org.springframework.data.domain.PageRequest;
import org.springframework.data.domain.Sort;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

@Service
@Transactional(readOnly = true)
public class StockService implements IStockService {

    private final StockRepository stockRepository;

    public StockService(StockRepository stockRepository) {
        this.stockRepository = stockRepository;
    }

    @Override
    public PageDTO<StockDTO> search(StockSearchDTO search) {
        // The id makes the order stable between pages when several stocks have the same value
        Sort sort = Sort.by(search.direction(), search.sort().getProperty()).and(Sort.by("id"));
        Page<Stock> stocks = stockRepository.findByItemNameContainingIgnoreCase(
                search.name(), PageRequest.of(search.page(), search.size(), sort));

        return new PageDTO<>(
                stocks.getContent().stream().map(StockMapper::toDTO).toList(),
                stocks.getNumber(),
                stocks.getSize(),
                stocks.getTotalElements(),
                stocks.getTotalPages());
    }
}
