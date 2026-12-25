package com.digicheese.digi_v2.services;

import com.digicheese.digi_v2.dtos.ShippingFeeDTO;
import com.digicheese.digi_v2.dtos.ShippingFeeInputDTO;
import com.digicheese.digi_v2.exceptions.BusinessRuleException;
import com.digicheese.digi_v2.exceptions.DuplicateResourceException;
import com.digicheese.digi_v2.mappers.ShippingFeeMapper;
import com.digicheese.digi_v2.models.HistoryType;
import com.digicheese.digi_v2.models.ShippingFee;
import com.digicheese.digi_v2.repositories.ShippingFeeRepository;
import java.util.Optional;
import org.springframework.data.domain.Page;
import org.springframework.data.domain.Pageable;
import org.springframework.data.domain.Sort;
import org.springframework.stereotype.Service;

@Service
public class ShippingFeeService extends AbstractReferenceService<ShippingFee, ShippingFeeInputDTO, ShippingFeeDTO>
        implements IShippingFeeService {

    private final ShippingFeeRepository shippingFeeRepository;

    public ShippingFeeService(ShippingFeeRepository shippingFeeRepository, IHistoryService historyService) {
        super(shippingFeeRepository, historyService, HistoryType.SHIPPING_FEE);
        this.shippingFeeRepository = shippingFeeRepository;
    }

    @Override
    public ShippingFeeDTO getApplicable(int weightGrams) {
        return findApplicable(weightGrams)
                .orElseThrow(() -> new BusinessRuleException(
                        "Aucune tranche de frais d'envoi ne couvre un poids de " + weightGrams + " g"));
    }

    @Override
    public Optional<ShippingFeeDTO> findApplicable(long weightGrams) {
        if (weightGrams > Integer.MAX_VALUE) {
            return Optional.empty();
        }
        return shippingFeeRepository
                .findFirstByMaxWeightGramsGreaterThanEqualOrderByMaxWeightGrams((int) weightGrams)
                .map(ShippingFeeMapper::toDTO);
    }

    @Override
    protected Page<ShippingFee> find(String search, Pageable pageable) {
        return shippingFeeRepository.findByLabelContainingIgnoreCase(search, pageable);
    }

    @Override
    protected Sort defaultSort() {
        return Sort.by("maxWeightGrams");
    }

    @Override
    protected ShippingFee newEntity() {
        return new ShippingFee();
    }

    @Override
    protected void checkUnique(ShippingFeeInputDTO input, Integer id) {
        shippingFeeRepository.findByMaxWeightGrams(input.maxWeightGrams()).ifPresent(existing -> {
            if (!existing.getId().equals(id)) {
                throw new DuplicateResourceException(
                        "Une tranche existe déjà pour un poids maximum de " + input.maxWeightGrams() + " g");
            }
        });
    }

    @Override
    protected void apply(ShippingFeeInputDTO input, ShippingFee shippingFee, ChangeTracker changes) {
        changes.set("libellé", shippingFee.getLabel(), input.label(), shippingFee::setLabel)
                .set(
                        "poids maximum",
                        shippingFee.getMaxWeightGrams(),
                        input.maxWeightGrams(),
                        shippingFee::setMaxWeightGrams)
                .set("prix", shippingFee.getPriceCents(), input.priceCents(), shippingFee::setPriceCents);
    }

    @Override
    protected ShippingFeeDTO toDTO(ShippingFee shippingFee) {
        return ShippingFeeMapper.toDTO(shippingFee);
    }

    @Override
    protected String describe(ShippingFee shippingFee) {
        return "Frais d'envoi " + shippingFee.getLabel();
    }

    @Override
    protected String notFoundMessage(Integer id) {
        return "Aucune tranche de frais d'envoi avec l'identifiant " + id;
    }
}
