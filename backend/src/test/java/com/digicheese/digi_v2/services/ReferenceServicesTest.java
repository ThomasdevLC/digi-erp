package com.digicheese.digi_v2.services;

import static org.assertj.core.api.Assertions.assertThat;
import static org.assertj.core.api.Assertions.assertThatThrownBy;
import static org.mockito.ArgumentMatchers.any;
import static org.mockito.ArgumentMatchers.argThat;
import static org.mockito.Mockito.never;
import static org.mockito.Mockito.verify;
import static org.mockito.Mockito.verifyNoInteractions;
import static org.mockito.Mockito.when;

import com.digicheese.digi_v2.dtos.ItemDTO;
import com.digicheese.digi_v2.dtos.ItemInputDTO;
import com.digicheese.digi_v2.dtos.SettingInputDTO;
import com.digicheese.digi_v2.exceptions.BusinessConflictException;
import com.digicheese.digi_v2.exceptions.BusinessRuleException;
import com.digicheese.digi_v2.exceptions.DuplicateResourceException;
import com.digicheese.digi_v2.exceptions.ResourceNotFoundException;
import com.digicheese.digi_v2.models.HistoryAction;
import com.digicheese.digi_v2.models.HistoryType;
import com.digicheese.digi_v2.models.Item;
import com.digicheese.digi_v2.models.Packaging;
import com.digicheese.digi_v2.models.Setting;
import com.digicheese.digi_v2.models.SettingCode;
import com.digicheese.digi_v2.models.Stock;
import com.digicheese.digi_v2.models.Town;
import com.digicheese.digi_v2.repositories.AddressRepository;
import com.digicheese.digi_v2.repositories.ItemRepository;
import com.digicheese.digi_v2.repositories.OrderRepository;
import com.digicheese.digi_v2.repositories.PackagingRepository;
import com.digicheese.digi_v2.repositories.SettingRepository;
import com.digicheese.digi_v2.repositories.ShippingFeeRepository;
import com.digicheese.digi_v2.repositories.StockRepository;
import com.digicheese.digi_v2.repositories.TownRepository;
import java.util.Optional;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.extension.ExtendWith;
import org.mockito.Mock;
import org.mockito.junit.jupiter.MockitoExtension;
import org.springframework.test.util.ReflectionTestUtils;

@ExtendWith(MockitoExtension.class)
class ReferenceServicesTest {

    private static final ItemInputDTO MUG = new ItemInputDTO(" Tasse ", 320, 110, 90, 95, 40, 1290);

    @Mock
    private ItemRepository itemRepository;

    @Mock
    private StockRepository stockRepository;

    @Mock
    private OrderRepository orderRepository;

    @Mock
    private PackagingRepository packagingRepository;

    @Mock
    private TownRepository townRepository;

    @Mock
    private AddressRepository addressRepository;

    @Mock
    private ShippingFeeRepository shippingFeeRepository;

    @Mock
    private SettingRepository settingRepository;

    @Mock
    private IHistoryService historyService;

    private ItemService itemService;

    @BeforeEach
    void createService() {
        itemService = new ItemService(itemRepository, stockRepository, orderRepository, historyService);
    }

    @Test
    void createsAnItemWithAnEmptyStockAndItsHistory() {
        when(itemRepository.save(any())).thenAnswer(call -> call.getArgument(0));

        ItemDTO created = itemService.create(MUG);

        assertThat(created.name()).isEqualTo("Tasse");
        assertThat(created.volumeMm3()).isEqualTo(110L * 90 * 95);
        verify(stockRepository).save(argThat(stock -> stock.getQuantity() == 0));
        verify(historyService).record(HistoryType.ITEM, null, HistoryAction.CREATED, "Article Tasse");
    }

    @Test
    void refusesANameAlreadyUsed() {
        when(itemRepository.findByNameIgnoreCase("Tasse")).thenReturn(Optional.of(item(2)));

        assertThatThrownBy(() -> itemService.create(MUG)).isInstanceOf(DuplicateResourceException.class);
        verify(itemRepository, never()).save(any());
    }

    @Test
    void recordsOnlyTheFieldsReallyChanged() {
        Item item = item(1);
        when(itemRepository.findById(1)).thenReturn(Optional.of(item));
        when(itemRepository.findByNameIgnoreCase("Tasse")).thenReturn(Optional.of(item));

        itemService.update(1, new ItemInputDTO("Tasse", 330, 110, 90, 95, 40, 1500));

        assertThat(item.getValueCents()).isEqualTo(1500);
        verify(historyService)
                .record(HistoryType.ITEM, 1, HistoryAction.UPDATED, "Article Tasse. Champs modifiés : poids, valeur");
    }

    @Test
    void recordsNothingWhenNothingChanges() {
        when(itemRepository.findById(1)).thenReturn(Optional.of(item(1)));

        itemService.update(1, MUG);

        verifyNoInteractions(historyService);
    }

    @Test
    void refusesToDeleteAnItemStillInStock() {
        Item item = item(1);
        when(itemRepository.findById(1)).thenReturn(Optional.of(item));
        when(stockRepository.findLockedByItemId(1)).thenReturn(Optional.of(new Stock(item, 3)));

        assertThatThrownBy(() -> itemService.delete(1))
                .isInstanceOf(BusinessConflictException.class)
                .hasMessageContaining("il en reste 3 en stock");
        verify(itemRepository, never()).delete(any());
        verifyNoInteractions(historyService);
    }

    @Test
    void refusesToDeleteAnItemUsedByAnOrder() {
        when(itemRepository.findById(1)).thenReturn(Optional.of(item(1)));
        when(orderRepository.existsByLinesItemId(1)).thenReturn(true);

        assertThatThrownBy(() -> itemService.delete(1))
                .isInstanceOf(BusinessConflictException.class)
                .hasMessageContaining("des commandes l'utilisent");
        verify(itemRepository, never()).delete(any());
    }

    @Test
    void refusesToDeleteAPackagingUsedByAnOrder() {
        Packaging box = new Packaging("Carton", 1, 1, 1, 1);
        ReflectionTestUtils.setField(box, "id", 4);
        when(packagingRepository.findById(4)).thenReturn(Optional.of(box));
        when(orderRepository.existsByPackagingId(4)).thenReturn(true);

        assertThatThrownBy(() -> new PackagingService(packagingRepository, orderRepository, historyService).delete(4))
                .isInstanceOf(BusinessConflictException.class);
        verify(packagingRepository, never()).delete(any());
    }

    @Test
    void deletesAnItemWithItsEmptyStock() {
        Item item = item(1);
        Stock stock = new Stock(item, 0);
        when(itemRepository.findById(1)).thenReturn(Optional.of(item));
        when(stockRepository.findLockedByItemId(1)).thenReturn(Optional.of(stock));

        itemService.delete(1);

        verify(stockRepository).delete(stock);
        verify(itemRepository).delete(item);
        verify(historyService).record(HistoryType.ITEM, 1, HistoryAction.DELETED, "Article Tasse");
    }

    @Test
    void refusesToDeleteATownUsedByAnAddress() {
        Town town = new Town("Nantes", "44000");
        ReflectionTestUtils.setField(town, "id", 7);
        when(townRepository.findById(7)).thenReturn(Optional.of(town));
        when(addressRepository.existsByTownId(7)).thenReturn(true);

        assertThatThrownBy(() -> new TownService(townRepository, addressRepository, historyService).delete(7))
                .isInstanceOf(BusinessConflictException.class);
        verify(townRepository, never()).delete(any());
    }

    @Test
    void explainsWhenNoFeeCoversAWeight() {
        assertThatThrownBy(() -> new ShippingFeeService(shippingFeeRepository, historyService).getApplicable(99_000))
                .isInstanceOf(BusinessRuleException.class)
                .hasMessageContaining("99000 g");
    }

    @Test
    void changesASettingWithinItsLimits() {
        SettingService settingService = new SettingService(settingRepository, historyService);
        Setting setting = new Setting(SettingCode.PACKAGING_FILL_RATE, 85);
        when(settingRepository.findByCode(SettingCode.PACKAGING_FILL_RATE)).thenReturn(Optional.of(setting));

        assertThatThrownBy(() -> settingService.update("PACKAGING_FILL_RATE", new SettingInputDTO(101)))
                .isInstanceOf(BusinessRuleException.class);
        assertThatThrownBy(() -> settingService.update("PACKAGING_FILL_RATE", new SettingInputDTO(0)))
                .isInstanceOf(BusinessRuleException.class);
        assertThatThrownBy(() -> settingService.update("OTHER", new SettingInputDTO(50)))
                .isInstanceOf(ResourceNotFoundException.class);
        assertThat(settingService
                        .update("PACKAGING_FILL_RATE", new SettingInputDTO(90))
                        .value())
                .isEqualTo(90);
        assertThat(settingService.getValue(SettingCode.PACKAGING_FILL_RATE)).isEqualTo(90);
        verify(historyService)
                .record(
                        HistoryType.SETTING,
                        null,
                        HistoryAction.UPDATED,
                        "Taux de remplissage des emballages (%) : 85 → 90");
    }

    private static Item item(int id) {
        Item item = new Item("Tasse", 320, 110, 90, 95, 40, 1290);
        ReflectionTestUtils.setField(item, "id", id);
        return item;
    }
}
