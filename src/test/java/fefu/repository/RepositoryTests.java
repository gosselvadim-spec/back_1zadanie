package fefu.repository;

import fefu.Models.Chef;
import fefu.Models.Dishes;
import fefu.Models.Role;
import fefu.Models.User;
import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.data.jpa.test.autoconfigure.DataJpaTest;
import org.springframework.boot.jdbc.test.autoconfigure.AutoConfigureTestDatabase;

import static org.junit.jupiter.api.Assertions.*;

@DataJpaTest
@AutoConfigureTestDatabase(replace = AutoConfigureTestDatabase.Replace.NONE)
class RepositoryTests {

    @Autowired
    private ChefPerository chefRepository;

    @Autowired
    private DishRepository dishRepository;

    @Autowired
    private UserRepository userRepository;

    @Test
    void saveChefAndDish_ShouldSaveBothAndLinkThem() {
        User owner = new User("owner", "hash", Role.USER);
        userRepository.save(owner);

        Chef chef = new Chef("1", "Иван", "medium");
        chef.setOwner(owner);
        chefRepository.save(chef);

        Dishes dish = new Dishes("100", "Борщ", chef);
        dish.setOwner(owner);
        dishRepository.save(dish);

        Dishes savedDish = dishRepository.findById("100").orElse(null);
        assertNotNull(savedDish);
        assertEquals("Борщ", savedDish.getName());
        assertEquals("Иван", savedDish.getChef().getName());
        assertEquals(owner.getId(), savedDish.getOwner().getId());
    }

    @Test
    void saveChefWithoutOwner_ShouldFail() {
        Chef chef = new Chef("2", "Петр", "medium");
        assertThrows(Exception.class, () -> {
            chefRepository.saveAndFlush(chef);
        });
    }
}