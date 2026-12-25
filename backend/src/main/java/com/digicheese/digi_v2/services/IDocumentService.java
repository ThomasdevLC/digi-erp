package com.digicheese.digi_v2.services;

import com.digicheese.digi_v2.dtos.DocumentDTO;

public interface IDocumentService {

    DocumentDTO createStockReport();

    DocumentDTO createStockCsv();

    DocumentDTO createCountingSheet();

    DocumentDTO createInventoryReport(Integer inventoryId);
}
