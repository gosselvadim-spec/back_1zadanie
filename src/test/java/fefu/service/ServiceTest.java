package fefu.service;

import fefu.Models.Chef;
import fefu.Models.Dishes;
import fefu.Models.Role;
import fefu.Models.User;
import fefu.repository.ChefPerository;
import fefu.repository.DishRepository;
import fefu.repository.UserRepository;
import org.junit.jupiter.api.AfterEach;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.extension.ExtendWith;
import org.mockito.Mock;
import org.mockito.junit.jupiter.MockitoExtension;
import org.springframework.security.authentication.UsernamePasswordAuthenticationToken;
import org.springframework.security.core.authority.SimpleGrantedAuthority;
import org.springframework.security.core.context.SecurityContextHolder;

import java.util.List;
import java.util.Optional;

import static org.junit.jupiter.api.Assertions.*;
import static org.mockito.ArgumentMatchers.any;
import static org.mockito.ArgumentMatchers.anyString;
import static org.mockito.Mockito.*;

@ExtendWith(MockitoExtension.class)
class ServiceTest {
    @Mock
    private ChefPerository chefRepository;
    @Mock
    private DishRepository dishRepository;
    @Mock
    private UserRepository userRepository;
    private KitchenService kitchenService;
    private User alice;
    private User bob;
    @BeforeEach
    void setUp() {
        kitchenService = new KitchenService(chefRepository, dishRepository, userRepository);

        alice = new User("alice", "hash", Role.USER);
        alice.setId(1L);
        bob = new User("bob", "hash", Role.USER);
        bob.setId(2L);

        setAuth("alice", "ROLE_USER");
    }
    @AfterEach
    void tearDown() {
        SecurityContextHolder.clearContext();
    }
    private void setAuth(String username, String role) {
        SecurityContextHolder.getContext().setAuthentication(
                new UsernamePasswordAuthenticationToken(
                        username, null,
                        List.of(new SimpleGrantedAuthority(role))
                )
        );
    }
    @Test
    void createChef_Success() {
        when(userRepository.findByUsername("alice")).thenReturn(Optional.of(alice));
        when(chefRepository.save(any(Chef.class))).thenAnswer(i -> i.getArgument(0));

        Chef result = kitchenService.createChef("Иван", "medium");

        assertNotNull(result);
        assertEquals("Иван", result.getName());
        assertEquals(alice, result.getOwner());
        verify(chefRepository).save(any(Chef.class));
    }

    @Test
    void createChef_WrongType_ThrowsException() {
        assertThrows(IllegalArgumentException.class,
                () -> kitchenService.createChef("Иван", "boss"));
    }


    @Test
    void createDish_Success() {
        when(userRepository.findByUsername("alice")).thenReturn(Optional.of(alice));

        Chef chef = new Chef("1", "Иван", "medium");
        chef.setOwner(alice);

        when(chefRepository.findByIdAndOwner("1", alice)).thenReturn(Optional.of(chef));
        when(dishRepository.save(any(Dishes.class))).thenAnswer(i -> i.getArgument(0));

        Dishes result = kitchenService.createDish("Борщ", "1");

        assertNotNull(result);
        assertEquals("Борщ", result.getName());
        assertEquals(alice, result.getOwner());
    }

    @Test
    void createDish_ForeignChef_NotFound() {
        when(userRepository.findByUsername("alice")).thenReturn(Optional.of(alice));
        when(chefRepository.findByIdAndOwner("1", alice)).thenReturn(Optional.empty());

        assertThrows(IllegalArgumentException.class,
                () -> kitchenService.createDish("Борщ", "1"));
    }


    @Test
    void cook_ChefOverloaded_ThrowsException() {
        when(userRepository.findByUsername("alice")).thenReturn(Optional.of(alice));

        Chef chef = new Chef("1", "Иван", "medium");
        chef.setOwner(alice);
        chef.setCookingCount(3);

        Dishes dish = new Dishes("123", "Борщ", chef);
        dish.setOwner(alice);

        when(dishRepository.findByIdAndOwner("123", alice)).thenReturn(Optional.of(dish));

        Exception exception = assertThrows(IllegalStateException.class,
                () -> kitchenService.cook("123"));
        assertEquals("Повар перегружен", exception.getMessage());
    }

    @Test
    void cook_ForeignDish_NotFound() {
        setAuth("bob", "ROLE_USER");
        when(userRepository.findByUsername("bob")).thenReturn(Optional.of(bob));
        when(dishRepository.findByIdAndOwner("123", bob)).thenReturn(Optional.empty());

        assertThrows(IllegalArgumentException.class,
                () -> kitchenService.cook("123"));
    }

    @Test
    void cook_Success_MarksDishCookingAndIncrementsChefCount() {
        when(userRepository.findByUsername("alice")).thenReturn(Optional.of(alice));

        Chef chef = new Chef("1", "Иван", "medium");
        chef.setOwner(alice);
        Dishes dish = new Dishes("123", "Борщ", chef);
        dish.setOwner(alice);
        when(dishRepository.findByIdAndOwner("123", alice)).thenReturn(Optional.of(dish));
        when(chefRepository.save(any(Chef.class))).thenAnswer(i -> i.getArgument(0));
        when(dishRepository.save(any(Dishes.class))).thenAnswer(i -> i.getArgument(0));

        Dishes result = kitchenService.cook("123");

        assertEquals("COOKING", result.getStatus());
        assertEquals(1, chef.getCookingCount());
        verify(chefRepository).save(chef);
        verify(dishRepository).save(dish);
    }

    @Test
    void finishCooking_Success_MarksDishServedAndFreesChefCapcity() {
        when(userRepository.findByUsername("alice")).thenReturn(Optional.of(alice));

        Chef chef = new Chef("1", "Иван", "medium");
        chef.setOwner(alice);
        chef.setCookingCount(2);

        Dishes dish = new Dishes("123", "Борщ", chef);
        dish.setOwner(alice);
        dish.setStatus("COOKING");

        when(dishRepository.findByIdAndOwner("123", alice)).thenReturn(Optional.of(dish));
        when(chefRepository.save(any(Chef.class))).thenAnswer(i -> i.getArgument(0));
        when(dishRepository.save(any(Dishes.class))).thenAnswer(i -> i.getArgument(0));

        Dishes result = kitchenService.finishCooking("123");

        assertEquals("SERVED", result.getStatus());
        assertEquals(1, chef.getCookingCount());
        verify(chefRepository).save(chef);
        verify(dishRepository).save(dish);
    }

    @Test
    void finishCooking_DishNotCooking_LeavesStateUnchanged() {
        when(userRepository.findByUsername("alice")).thenReturn(Optional.of(alice));

        Chef chef = new Chef("1", "Иван", "medium");
        chef.setOwner(alice);
        chef.setCookingCount(1);

        Dishes dish = new Dishes("123", "Борщ", chef);
        dish.setOwner(alice);
        dish.setStatus("CREATED");

        when(dishRepository.findByIdAndOwner("123", alice)).thenReturn(Optional.of(dish));

        assertThrows(IllegalStateException.class, () -> kitchenService.finishCooking("123"));

        assertEquals("CREATED", dish.getStatus());
        assertEquals(1, chef.getCookingCount());
        verify(chefRepository, never()).save(any(Chef.class));
        verify(dishRepository, never()).save(any(Dishes.class));
    }

    @Test
    void transferDish_Success() {
        when(userRepository.findByUsername("alice")).thenReturn(Optional.of(alice));

        Chef oldChef = new Chef("1", "Иван", "medium");
        oldChef.setOwner(alice);
        Chef newChef = new Chef("2", "Петр", "ulti");
        newChef.setOwner(alice);

        Dishes dish = new Dishes("123", "Борщ", oldChef);
        dish.setOwner(alice);

        when(dishRepository.findByIdAndOwner("123", alice)).thenReturn(Optional.of(dish));
        when(chefRepository.findByIdAndOwner("2", alice)).thenReturn(Optional.of(newChef));
        when(dishRepository.save(any(Dishes.class))).thenAnswer(i -> i.getArgument(0));

        Dishes result = kitchenService.transferDishToAnotherChef("123", "2");

        assertEquals(newChef, result.getChef());
    }

    @Test
    void transferDish_ToOverloadedChef_ThrowsException() {
        when(userRepository.findByUsername("alice")).thenReturn(Optional.of(alice));

        Chef oldChef = new Chef("1", "Иван", "medium");
        oldChef.setOwner(alice);
        Dishes dish = new Dishes("123", "Борщ", oldChef);
        dish.setOwner(alice);

        Chef newChef = new Chef("2", "Петр", "medium");
        newChef.setOwner(alice);
        newChef.setCookingCount(3);

        when(dishRepository.findByIdAndOwner("123", alice)).thenReturn(Optional.of(dish));
        when(chefRepository.findByIdAndOwner("2", alice)).thenReturn(Optional.of(newChef));

        Exception exception = assertThrows(IllegalStateException.class,
                () -> kitchenService.transferDishToAnotherChef("123", "2"));
        assertEquals("Новый повар перегружен", exception.getMessage());
    }

    @Test
    void getChefs_ReturnsOnlyOwnForUser() {
        when(userRepository.findByUsername("alice")).thenReturn(Optional.of(alice));
        when(chefRepository.findAllByOwner(alice))
                .thenReturn(List.of(new Chef("c1", "A", "medium")));

        List<Chef> result = kitchenService.getChefs(null);

        assertEquals(1, result.size());
        verify(chefRepository).findAllByOwner(alice);
    }

    @Test
    void getChefs_AdminSeesAll() {
        setAuth("alice", "ROLE_ADMIN");
        when(chefRepository.findAll())
                .thenReturn(List.of(new Chef("c1", "A", "medium"),
                        new Chef("c2", "B", "ulti")));

        List<Chef> result = kitchenService.getChefs(null);

        assertEquals(2, result.size());
        verify(chefRepository).findAll();
    }

    @Test
    void getDishes_UserFilterQueriesOnlyOwnedDishesWithRequestedStatus() {
        when(userRepository.findByUsername("alice")).thenReturn(Optional.of(alice));
        when(dishRepository.findAllByOwnerAndStatus(alice, "CREATED"))
                .thenReturn(List.of(new Dishes("d1", "Борщ", new Chef("c1", "Иван", "medium"))));

        List<Dishes> result = kitchenService.getDishes("CREATED");

        assertEquals(1, result.size());
        verify(dishRepository).findAllByOwnerAndStatus(alice, "CREATED");
        verify(dishRepository, never()).findAllByStatus(anyString());
    }

    @Test
    void updateDish_OwnedDishChangesName() {
        when(userRepository.findByUsername("alice")).thenReturn(Optional.of(alice));
        Chef chef = new Chef("1", "Иван", "medium");
        chef.setOwner(alice);
        Dishes dish = new Dishes("123", "Борщ", chef);
        dish.setOwner(alice);
        when(dishRepository.findByIdAndOwner("123", alice)).thenReturn(Optional.of(dish));
        when(dishRepository.save(any(Dishes.class))).thenAnswer(i -> i.getArgument(0));

        kitchenService.updateDish("123", "Суп Борщ");

        assertEquals("Суп Борщ", dish.getName());
        verify(dishRepository).save(dish);
    }

    @Test
    void updateDish_ForeignDishNotFoundAndDoesNotSave() {
        when(userRepository.findByUsername("alice")).thenReturn(Optional.of(alice));
        when(dishRepository.findByIdAndOwner("123", alice)).thenReturn(Optional.empty());

        assertThrows(IllegalArgumentException.class,
                () -> kitchenService.updateDish("123", "Changed"));

        verify(dishRepository, never()).save(any(Dishes.class));
    }

    @Test
    void deleteDish_NotCreatedLeavesStateUnchanged() {
        when(userRepository.findByUsername("alice")).thenReturn(Optional.of(alice));
        Chef chef = new Chef("1", "Иван", "medium");
        chef.setOwner(alice);
        Dishes dish = new Dishes("123", "Борщ", chef);
        dish.setOwner(alice);
        dish.setStatus("COOKING");
        when(dishRepository.findByIdAndOwner("123", alice)).thenReturn(Optional.of(dish));

        assertThrows(IllegalStateException.class, () -> kitchenService.deleteDish("123"));

        assertEquals("COOKING", dish.getStatus());
        verify(dishRepository, never()).delete(any(Dishes.class));
    }

    @Test
    void deleteDish_CreatedOwnedDishDeletes() {
        when(userRepository.findByUsername("alice")).thenReturn(Optional.of(alice));
        Chef chef = new Chef("1", "Иван", "medium");
        chef.setOwner(alice);
        Dishes dish = new Dishes("123", "Борщ", chef);
        dish.setOwner(alice);
        when(dishRepository.findByIdAndOwner("123", alice)).thenReturn(Optional.of(dish));

        kitchenService.deleteDish("123");

        verify(dishRepository).delete(dish);
    }

    @Test
    void deleteChef_WithDishesLeavesChefUnchanged() {
        when(userRepository.findByUsername("alice")).thenReturn(Optional.of(alice));
        Chef chef = new Chef("1", "Иван", "medium");
        chef.setOwner(alice);
        chef.setActiveDishes(List.of(new Dishes("123", "Борщ", chef)));
        when(chefRepository.findByIdAndOwner("1", alice)).thenReturn(Optional.of(chef));

        assertThrows(IllegalStateException.class, () -> kitchenService.deleteChef("1"));

        assertEquals(1, chef.getActiveDishes().size());
        verify(chefRepository, never()).delete(any(Chef.class));
    }

    @Test
    void deleteChef_OwnedChefWithoutDishesDeletes() {
        when(userRepository.findByUsername("alice")).thenReturn(Optional.of(alice));
        Chef chef = new Chef("1", "Иван", "medium");
        chef.setOwner(alice);
        when(chefRepository.findByIdAndOwner("1", alice)).thenReturn(Optional.of(chef));

        kitchenService.deleteChef("1");

        verify(chefRepository).delete(chef);
    }

    @Test
    void intentionallyBrokenCiTest() {
        fail("Intentional failure for the CI demonstration pull request");
    }
}
