package com.digicheese.digi_v2.controllers;

import com.digicheese.digi_v2.dtos.DocumentDTO;
import com.digicheese.digi_v2.services.IDocumentService;
import org.springframework.http.ContentDisposition;
import org.springframework.http.HttpHeaders;
import org.springframework.http.MediaType;
import org.springframework.http.ResponseEntity;
import org.springframework.security.access.prepost.PreAuthorize;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.PathVariable;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RestController;

/**
 * REST controller for the printable documents, available on /documents.
 * Restricted to administrators and stock operators.
 */
@RestController
@RequestMapping("/documents")
@PreAuthorize("hasAnyRole('ADMIN', 'OP_STOCK')")
public class DocumentController implements DocumentControllerSwaggerDoc {

    private final IDocumentService documentService;

    public DocumentController(IDocumentService documentService) {
        this.documentService = documentService;
    }

    /**
     * Creates the PDF report of the current stocks.
     *
     * @return the file to download
     */
    @Override
    @GetMapping("/etat-des-stocks.pdf")
    public ResponseEntity<byte[]> createStockReport() {
        return download(documentService.createStockReport());
    }

    /**
     * Creates the CSV file of the current stocks.
     *
     * @return the file to download
     */
    @Override
    @GetMapping("/etat-des-stocks.csv")
    public ResponseEntity<byte[]> createStockCsv() {
        return download(documentService.createStockCsv());
    }

    /**
     * Creates the blank sheet used to count the items.
     *
     * @return the file to download
     */
    @Override
    @GetMapping("/feuille-de-comptage.pdf")
    public ResponseEntity<byte[]> createCountingSheet() {
        return download(documentService.createCountingSheet());
    }

    /**
     * Creates the PDF report of an inventory.
     *
     * @param id number of the inventory
     * @return the file to download
     */
    @Override
    @GetMapping("/inventaires/{id}")
    public ResponseEntity<byte[]> createInventoryReport(@PathVariable Integer id) {
        return download(documentService.createInventoryReport(id));
    }

    private static ResponseEntity<byte[]> download(DocumentDTO document) {
        ContentDisposition disposition =
                ContentDisposition.attachment().filename(document.filename()).build();
        return ResponseEntity.ok()
                .contentType(MediaType.parseMediaType(document.contentType()))
                .header(HttpHeaders.CONTENT_DISPOSITION, disposition.toString())
                .body(document.content());
    }
}
