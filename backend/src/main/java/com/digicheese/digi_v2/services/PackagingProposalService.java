package com.digicheese.digi_v2.services;

import com.digicheese.digi_v2.dtos.PackagingOptionDTO;
import com.digicheese.digi_v2.dtos.PackagingProposalDTO;
import com.digicheese.digi_v2.dtos.RejectedPackagingDTO;
import com.digicheese.digi_v2.dtos.ShippingFeeDTO;
import com.digicheese.digi_v2.exceptions.BusinessRuleException;
import com.digicheese.digi_v2.models.Item;
import com.digicheese.digi_v2.models.Order;
import com.digicheese.digi_v2.models.Packaging;
import com.digicheese.digi_v2.models.SettingCode;
import com.digicheese.digi_v2.repositories.PackagingRepository;
import com.digicheese.digi_v2.services.IPackagingCalculator.ItemQuantity;
import com.digicheese.digi_v2.services.IPackagingCalculator.Rejection;
import com.digicheese.digi_v2.services.IPackagingCalculator.Result;
import java.math.BigInteger;
import java.util.List;
import java.util.stream.Collectors;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

// Applies the packaging rule to an order and completes it with weights and shipping fees
@Service
@Transactional(readOnly = true)
public class PackagingProposalService implements IPackagingProposalService {

    private static final BigInteger PERCENT = BigInteger.valueOf(100);

    private final PackagingRepository packagingRepository;
    private final IPackagingCalculator packagingCalculator;
    private final ISettingService settingService;
    private final IShippingFeeService shippingFeeService;

    public PackagingProposalService(
            PackagingRepository packagingRepository,
            IPackagingCalculator packagingCalculator,
            ISettingService settingService,
            IShippingFeeService shippingFeeService) {
        this.packagingRepository = packagingRepository;
        this.packagingCalculator = packagingCalculator;
        this.settingService = settingService;
        this.shippingFeeService = shippingFeeService;
    }

    @Override
    public PackagingProposalDTO propose(Order order) {
        List<ItemQuantity> items = order.getLines().stream()
                .map(line -> new ItemQuantity(line.getItem(), line.getQuantity()))
                .toList();
        int fillRate = settingService.getValue(SettingCode.PACKAGING_FILL_RATE);
        Result result = packagingCalculator.calculate(items, packagingRepository.findAll(), fillRate);
        if (result.accepted().isEmpty()) {
            throw new BusinessRuleException("Aucun emballage ne convient à la commande " + order.getId() + " : "
                    + explainFailure(result, fillRate));
        }

        long itemsWeight = items.stream()
                .mapToLong(line -> (long) line.item().getWeightGrams() * line.quantity())
                .sum();
        List<PackagingOptionDTO> options = result.accepted().stream()
                .map(packaging -> toOption(packaging, result.itemsVolumeMm3(), itemsWeight))
                .toList();
        Integer recommendedId = options.stream()
                .filter(option -> option.unavailableReason() == null)
                .map(PackagingOptionDTO::packagingId)
                .findFirst()
                .orElse(null);
        return new PackagingProposalDTO(
                // Items fitting in an accepted packaging: their volume is far below the limit of a long
                result.itemsVolumeMm3().longValueExact(),
                itemsWeight,
                fillRate,
                recommendedId,
                options,
                result.rejected().stream()
                        .map(rejection -> new RejectedPackagingDTO(
                                rejection.packaging().getId(),
                                rejection.packaging().getName(),
                                explain(rejection, result.itemsVolumeMm3(), fillRate)))
                        .toList());
    }

    private PackagingOptionDTO toOption(Packaging packaging, BigInteger itemsVolume, long itemsWeight) {
        long totalWeight = itemsWeight + packaging.getWeightGrams();
        ShippingFeeDTO fee = shippingFeeService.findApplicable(totalWeight).orElse(null);
        return new PackagingOptionDTO(
                packaging.getId(),
                packaging.getName(),
                packaging.getLengthMm(),
                packaging.getWidthMm(),
                packaging.getHeightMm(),
                packaging.getVolumeMm3(),
                fillPercent(itemsVolume, packaging).intValueExact(),
                packaging.getWeightGrams(),
                totalWeight,
                fee == null ? null : fee.label(),
                fee == null ? null : fee.priceCents(),
                fee == null ? "Aucune tranche de frais d'envoi ne couvre un poids de " + totalWeight + " g" : null);
    }

    private static String explain(Rejection rejection, BigInteger itemsVolume, int fillRate) {
        return rejection.tooLargeItems().isEmpty()
                ? "Volume dépassé : remplissage de " + fillPercent(itemsVolume, rejection.packaging()) + " % pour "
                        + fillRate + " % autorisés"
                : "Article trop grand : " + names(rejection.tooLargeItems());
    }

    private static String explainFailure(Result result, int fillRate) {
        List<Rejection> rejections = result.rejected();
        if (rejections.isEmpty()) {
            return "aucun emballage n'est enregistré";
        }
        List<Item> alwaysTooLarge = rejections.getFirst().tooLargeItems().stream()
                .filter(item -> rejections.stream()
                        .allMatch(rejection -> rejection.tooLargeItems().contains(item)))
                .toList();
        if (!alwaysTooLarge.isEmpty()) {
            return "article trop grand pour tous les emballages (" + names(alwaysTooLarge) + ")";
        }
        return rejections.stream()
                        .anyMatch(rejection -> rejection.tooLargeItems().isEmpty())
                ? "le volume des articles dépasse les " + fillRate + " % de remplissage autorisés"
                : "aucun emballage ne peut contenir tous les articles à la fois";
    }

    // Rounded up: a displayed value never hides that the limit is exceeded
    private static BigInteger fillPercent(BigInteger itemsVolume, Packaging packaging) {
        BigInteger packagingVolume = BigInteger.valueOf(packaging.getVolumeMm3());
        return itemsVolume
                .multiply(PERCENT)
                .add(packagingVolume)
                .subtract(BigInteger.ONE)
                .divide(packagingVolume);
    }

    private static String names(List<Item> items) {
        return items.stream().map(Item::getName).collect(Collectors.joining(", "));
    }
}
