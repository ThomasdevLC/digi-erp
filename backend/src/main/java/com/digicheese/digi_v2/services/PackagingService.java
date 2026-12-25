package com.digicheese.digi_v2.services;

import com.digicheese.digi_v2.dtos.PackagingDTO;
import com.digicheese.digi_v2.dtos.PackagingInputDTO;
import com.digicheese.digi_v2.exceptions.BusinessConflictException;
import com.digicheese.digi_v2.exceptions.DuplicateResourceException;
import com.digicheese.digi_v2.mappers.PackagingMapper;
import com.digicheese.digi_v2.models.HistoryType;
import com.digicheese.digi_v2.models.Packaging;
import com.digicheese.digi_v2.repositories.OrderRepository;
import com.digicheese.digi_v2.repositories.PackagingRepository;
import org.springframework.data.domain.Page;
import org.springframework.data.domain.Pageable;
import org.springframework.data.domain.Sort;
import org.springframework.stereotype.Service;

@Service
public class PackagingService extends AbstractReferenceService<Packaging, PackagingInputDTO, PackagingDTO>
        implements IPackagingService {

    private final PackagingRepository packagingRepository;
    private final OrderRepository orderRepository;

    public PackagingService(
            PackagingRepository packagingRepository, OrderRepository orderRepository, IHistoryService historyService) {
        super(packagingRepository, historyService, HistoryType.PACKAGING);
        this.packagingRepository = packagingRepository;
        this.orderRepository = orderRepository;
    }

    @Override
    protected Page<Packaging> find(String search, Pageable pageable) {
        return packagingRepository.findByNameContainingIgnoreCase(search, pageable);
    }

    @Override
    protected Sort defaultSort() {
        return Sort.by("name");
    }

    @Override
    protected Packaging newEntity() {
        return new Packaging();
    }

    @Override
    protected void checkUnique(PackagingInputDTO input, Integer id) {
        packagingRepository.findByNameIgnoreCase(input.name()).ifPresent(existing -> {
            if (!existing.getId().equals(id)) {
                throw new DuplicateResourceException("L'emballage " + input.name() + " existe déjà");
            }
        });
    }

    @Override
    protected void apply(PackagingInputDTO input, Packaging packaging, ChangeTracker changes) {
        changes.set("nom", packaging.getName(), input.name(), packaging::setName)
                .set("longueur", packaging.getLengthMm(), input.lengthMm(), packaging::setLengthMm)
                .set("largeur", packaging.getWidthMm(), input.widthMm(), packaging::setWidthMm)
                .set("hauteur", packaging.getHeightMm(), input.heightMm(), packaging::setHeightMm)
                .set("poids à vide", packaging.getWeightGrams(), input.weightGrams(), packaging::setWeightGrams);
    }

    @Override
    protected PackagingDTO toDTO(Packaging packaging) {
        return PackagingMapper.toDTO(packaging);
    }

    @Override
    protected String describe(Packaging packaging) {
        return "Emballage " + packaging.getName();
    }

    @Override
    protected String notFoundMessage(Integer id) {
        return "Aucun emballage avec l'identifiant " + id;
    }

    @Override
    protected void beforeDeletion(Packaging packaging) {
        if (orderRepository.existsByPackagingId(packaging.getId())) {
            throw new BusinessConflictException(
                    "L'emballage " + packaging.getName() + " ne peut pas être supprimé : des commandes l'utilisent");
        }
    }
}
