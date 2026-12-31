package fefu.repository;

import fefu.Models.Chef;
import fefu.Models.Dishes;
import fefu.Models.Role;
import fefu.Models.User;
import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.data.jpa.test.autoconfigure.DataJpaTest;
import org.springframework.boot.jdbc.test.autoconfigure.AutoConfigureTestDatabase;
import org.springframework.test.context.DynamicPropertyRegistry;
import org.springframework.test.context.DynamicPropertySource;
import org.testcontainers.containers.PostgreSQLContainer;
import org.testcontainers.junit.jupiter.Container;
import org.testcontainers.junit.jupiter.Testcontainers;

import static org.junit.jupiter.api.Assertions.*;

@DataJpaTest
@AutoConfigureTestDatabase(replace = AutoConfigureTestDatabase.Replace.NONE)
@Testcontainers
class RepositoryTests {

    @Container
    private static final PostgreSQLContainer<?> POSTGRES =
            new PostgreSQLContainer<>("postgres:18-alpine")
                    .withDatabaseName("fefu_test")
                    .withUsername("test")
                    .withPassword("test");

    @DynamicPropertySource
    static void configureDatabase(DynamicPropertyRegistry registry) {
        registry.add("spring.datasource.url", POSTGRES::getJdbcUrl);
        registry.add("spring.datasource.username", POSTGRES::getUsername);
        registry.add("spring.datasource.password", POSTGRES::getPassword);
    }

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
