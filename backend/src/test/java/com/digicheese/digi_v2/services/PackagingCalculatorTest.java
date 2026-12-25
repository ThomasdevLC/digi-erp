package com.digicheese.digi_v2.services;

import static org.assertj.core.api.Assertions.assertThat;

import com.digicheese.digi_v2.models.Item;
import com.digicheese.digi_v2.models.Packaging;
import com.digicheese.digi_v2.services.IPackagingCalculator.ItemQuantity;
import com.digicheese.digi_v2.services.IPackagingCalculator.Result;
import java.math.BigInteger;
import java.util.Arrays;
import java.util.List;
import org.junit.jupiter.api.Test;
import org.springframework.test.util.ReflectionTestUtils;

class PackagingCalculatorTest {

    private final PackagingCalculator calculator = new PackagingCalculator();

    @Test
    void turnsItemsAndAcceptsExactlyEqualSizes() {
        Result result = calculate(100, List.of(box(1, 300, 200, 100)), line(item(100, 300, 200), 1));

        assertThat(result.accepted()).extracting(Packaging::getId).containsExactly(1);
        assertThat(result.itemsVolumeMm3()).isEqualTo(6_000_000);
    }

    @Test
    void refusesATooLongItemDespiteEnoughVolume() {
        Item stick = item(301, 1, 1);
        Item cube = item(10, 10, 10);

        Result result = calculate(100, List.of(box(1, 300, 300, 300)), line(cube, 1), line(stick, 1));

        assertThat(result.accepted()).isEmpty();
        assertThat(result.rejected())
                .singleElement()
                .satisfies(rejection -> assertThat(rejection.tooLargeItems()).containsExactly(stick));
    }

    @Test
    void acceptsTheExactFillRateAndRefusesOneCubicMillimetreMore() {
        List<Packaging> box = List.of(box(1, 100, 100, 100));
        ItemQuantity exactly = line(item(100, 100, 85), 1);

        assertThat(calculate(85, box, exactly).accepted()).hasSize(1);
        Result exceeded = calculate(85, box, exactly, line(item(1, 1, 1), 1));
        assertThat(exceeded.accepted()).isEmpty();
        assertThat(exceeded.rejected().getFirst().tooLargeItems()).isEmpty();
    }

    @Test
    void countsQuantities() {
        List<Packaging> box = List.of(box(1, 100, 100, 100));

        assertThat(calculate(85, box, line(item(50, 50, 50), 6)).accepted()).hasSize(1);
        assertThat(calculate(85, box, line(item(50, 50, 50), 7)).accepted()).isEmpty();
    }

    @Test
    void followsTheFillRate() {
        List<Packaging> box = List.of(box(1, 100, 100, 100));
        ItemQuantity half = line(item(100, 100, 50), 1);

        assertThat(calculate(50, box, half).accepted()).hasSize(1);
        assertThat(calculate(49, box, half).accepted()).isEmpty();
    }

    @Test
    void sortsByVolumeThenWeightThenIdentifier() {
        List<Packaging> boxes = List.of(
                box(1, 200, 100, 100, 5),
                box(4, 100, 100, 100, 20),
                box(3, 100, 100, 100, 10),
                box(2, 100, 100, 100, 20),
                box(5, 5, 5, 5, 1));

        Result result = calculate(85, boxes, line(item(10, 10, 10), 1));

        assertThat(result.accepted()).extracting(Packaging::getId).containsExactly(3, 2, 4, 1);
        assertThat(result.rejected())
                .extracting(rejection -> rejection.packaging().getId())
                .containsExactly(5);
    }

    @Test
    void doesNotOverflowWithVeryLargeValues() {
        int max = 100_000;
        ItemQuantity[] lines = new ItemQuantity[100];
        Arrays.fill(lines, line(item(max, max, max), max));

        Result result = calculate(100, List.of(box(1, max, max, max)), lines);

        assertThat(result.accepted()).isEmpty();
        assertThat(result.itemsVolumeMm3()).isEqualTo(BigInteger.TEN.pow(22));
        assertThat(calculate(100, List.of(box(1, max, max, max)), line(item(max, max, max), 1))
                        .accepted())
                .hasSize(1);
    }

    @Test
    void findsNothingWithoutPackaging() {
        Result result = calculate(85, List.of(), line(item(1, 1, 1), 1));

        assertThat(result.accepted()).isEmpty();
        assertThat(result.rejected()).isEmpty();
    }

    private Result calculate(int fillRate, List<Packaging> packagings, ItemQuantity... lines) {
        return calculator.calculate(List.of(lines), packagings, fillRate);
    }

    private static ItemQuantity line(Item item, int quantity) {
        return new ItemQuantity(item, quantity);
    }

    private static Item item(int length, int width, int height) {
        return new Item("Article", 1, length, width, height, 0, 0);
    }

    private static Packaging box(int id, int length, int width, int height) {
        return box(id, length, width, height, 1);
    }

    private static Packaging box(int id, int length, int width, int height, int weight) {
        Packaging packaging = new Packaging("Carton " + id, length, width, height, weight);
        ReflectionTestUtils.setField(packaging, "id", id);
        return packaging;
    }
}
