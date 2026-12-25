package com.digicheese.digi_v2.seeds;

import com.digicheese.digi_v2.models.Packaging;
import com.digicheese.digi_v2.models.ShippingFee;
import com.digicheese.digi_v2.models.Town;
import com.digicheese.digi_v2.repositories.PackagingRepository;
import com.digicheese.digi_v2.repositories.ShippingFeeRepository;
import com.digicheese.digi_v2.repositories.TownRepository;
import java.util.List;
import org.springframework.boot.CommandLineRunner;
import org.springframework.context.annotation.Profile;
import org.springframework.core.annotation.Order;
import org.springframework.stereotype.Component;

@Component
@Profile("dev")
@Order(1)
public class ReferenceDataSeeder implements CommandLineRunner {

    private final TownRepository townRepository;
    private final PackagingRepository packagingRepository;
    private final ShippingFeeRepository shippingFeeRepository;

    public ReferenceDataSeeder(
            TownRepository townRepository,
            PackagingRepository packagingRepository,
            ShippingFeeRepository shippingFeeRepository) {
        this.townRepository = townRepository;
        this.packagingRepository = packagingRepository;
        this.shippingFeeRepository = shippingFeeRepository;
    }

    @Override
    public void run(String... args) {
        if (townRepository.count() == 0) {
            townRepository.saveAll(List.of(
                    new Town("Bourg-en-Bresse", "01000"),
                    new Town("Nantes", "44000"),
                    new Town("Nantes", "44100"),
                    new Town("Rennes", "35000"),
                    new Town("Lyon", "69001"),
                    new Town("Paris", "75011"),
                    new Town("Poligny", "39800"),
                    new Town("Roquefort-sur-Soulzon", "12250")));
        }

        if (packagingRepository.count() == 0) {
            packagingRepository.saveAll(List.of(
                    new Packaging("Enveloppe à bulles", 300, 210, 30, 40),
                    new Packaging("Petit carton", 250, 200, 120, 150),
                    new Packaging("Carton moyen", 400, 300, 200, 320),
                    new Packaging("Grand carton", 600, 400, 400, 750)));
        }

        if (shippingFeeRepository.count() == 0) {
            shippingFeeRepository.saveAll(List.of(
                    new ShippingFee("Jusqu'à 250 g", 250, 495),
                    new ShippingFee("Jusqu'à 1 kg", 1000, 790),
                    new ShippingFee("Jusqu'à 5 kg", 5000, 1390),
                    new ShippingFee("Jusqu'à 30 kg", 30_000, 2990)));
        }
    }
}
