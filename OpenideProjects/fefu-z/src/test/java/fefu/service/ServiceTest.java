package fefu.service;

import fefu.Models.Chef;
import fefu.Models.Dishes;
import fefu.repository.ChefPerository;
import fefu.repository.DishRepository;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.extension.ExtendWith;
import org.mockito.InjectMocks;
import org.mockito.Mock;
import org.mockito.junit.jupiter.MockitoExtension;

import java.util.Optional;

import static org.junit.jupiter.api.Assertions.*;
import static org.mockito.Mockito.*;

@ExtendWith(MockitoExtension.class)
class ServiceTest {

    @Mock
    private ChefPerository chefRepository;

    @Mock
    private DishRepository dishRepository;

    @InjectMocks
    private KitchenService kitchenService;

    @Test
    void createChef_Success() {
        Chef chef = new Chef("1", "Иван", "medium");
        when(chefRepository.save(any(Chef.class))).thenAnswer(i -> i.getArgument(0));

        Chef result = kitchenService.createChef("Иван", "medium");

        assertNotNull(result);
        assertEquals("Иван", result.getName());
    }

    @Test
    void createChef_WrongType_ThrowsException() {
        assertThrows(IllegalArgumentException.class, () -> {
            kitchenService.createChef("Иван", "boss");
        });
    }

    @Test
    void cook_ChefOverloaded_ThrowsException() {
        Chef chef = new Chef("1", "Иван", "medium");
        Dishes dish = new Dishes("123", "Борщ", chef);
        chef.setCookingCount(3);

        when(dishRepository.findById("123")).thenReturn(Optional.of(dish));

        Exception exception = assertThrows(IllegalStateException.class, () -> {
            kitchenService.cook("123");
        });
        assertEquals("Повар перегружен", exception.getMessage());
    }

    @Test
    void transferDish_Success() {
        Chef oldChef = new Chef("1", "Иван", "medium");
        Chef newChef = new Chef("2", "Петр", "ulti");
        Dishes dish = new Dishes("123", "Борщ", oldChef);

        when(dishRepository.findById("123")).thenReturn(Optional.of(dish));
        when(chefRepository.findById("2")).thenReturn(Optional.of(newChef));
        when(dishRepository.save(any(Dishes.class))).thenAnswer(i -> i.getArgument(0));

        Dishes result = kitchenService.transferDishToAnotherChef("123", "2");

        assertEquals(newChef, result.getChef());
    }

    @Test
    void transferDish_ToOverloadedChef_ThrowsException() {
        Chef oldChef = new Chef("1", "Иван", "medium");
        Dishes dish = new Dishes("123", "Борщ", oldChef);
        Chef newChef = new Chef("2", "Петр", "medium");
        newChef.setCookingCount(3); // Лимит для medium = 3

        when(dishRepository.findById("123")).thenReturn(Optional.of(dish));
        when(chefRepository.findById("2")).thenReturn(Optional.of(newChef));

        Exception exception = assertThrows(IllegalStateException.class, () -> {
            kitchenService.transferDishToAnotherChef("123", "2");
        });

        assertEquals("Новый повар перегружен", exception.getMessage());
    }
}