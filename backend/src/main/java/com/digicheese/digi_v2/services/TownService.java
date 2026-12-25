package com.digicheese.digi_v2.services;

import com.digicheese.digi_v2.dtos.TownDTO;
import com.digicheese.digi_v2.dtos.TownInputDTO;
import com.digicheese.digi_v2.exceptions.BusinessConflictException;
import com.digicheese.digi_v2.exceptions.DuplicateResourceException;
import com.digicheese.digi_v2.mappers.TownMapper;
import com.digicheese.digi_v2.models.HistoryType;
import com.digicheese.digi_v2.models.Town;
import com.digicheese.digi_v2.repositories.AddressRepository;
import com.digicheese.digi_v2.repositories.TownRepository;
import org.springframework.data.domain.Page;
import org.springframework.data.domain.Pageable;
import org.springframework.data.domain.Sort;
import org.springframework.stereotype.Service;

@Service
public class TownService extends AbstractReferenceService<Town, TownInputDTO, TownDTO> implements ITownService {

    private final TownRepository townRepository;
    private final AddressRepository addressRepository;

    public TownService(
            TownRepository townRepository, AddressRepository addressRepository, IHistoryService historyService) {
        super(townRepository, historyService, HistoryType.TOWN);
        this.townRepository = townRepository;
        this.addressRepository = addressRepository;
    }

    @Override
    protected Page<Town> find(String search, Pageable pageable) {
        return townRepository.findByNameStartingWithIgnoreCaseOrPostalCodeStartingWith(search, search, pageable);
    }

    @Override
    protected Sort defaultSort() {
        return Sort.by("name");
    }

    @Override
    protected Town newEntity() {
        return new Town();
    }

    @Override
    protected void checkUnique(TownInputDTO input, Integer id) {
        townRepository
                .findByNameIgnoreCaseAndPostalCode(input.name(), input.postalCode())
                .ifPresent(existing -> {
                    if (!existing.getId().equals(id)) {
                        throw new DuplicateResourceException(
                                "La commune " + input.name() + " (" + input.postalCode() + ") existe déjà");
                    }
                });
    }

    @Override
    protected void apply(TownInputDTO input, Town town, ChangeTracker changes) {
        changes.set("nom", town.getName(), input.name(), town::setName)
                .set("code postal", town.getPostalCode(), input.postalCode(), town::setPostalCode);
    }

    @Override
    protected TownDTO toDTO(Town town) {
        return TownMapper.toDTO(town);
    }

    @Override
    protected String describe(Town town) {
        return "Commune " + town.getName() + " (" + town.getPostalCode() + ")";
    }

    @Override
    protected String notFoundMessage(Integer id) {
        return "Aucune commune avec l'identifiant " + id;
    }

    @Override
    protected void beforeDeletion(Town town) {
        if (addressRepository.existsByTownId(town.getId())) {
            throw new BusinessConflictException("La commune " + town.getName()
                    + " ne peut pas être supprimée : des adresses de clients l'utilisent");
        }
    }
}
