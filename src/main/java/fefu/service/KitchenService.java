package fefu.service;

import fefu.Models.Chef;
import fefu.Models.Dishes;
import fefu.Models.User;
import fefu.repository.ChefPerository;
import fefu.repository.DishRepository;
import fefu.repository.UserRepository;
import org.springframework.security.core.context.SecurityContextHolder;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import java.util.List;
import java.util.UUID;

@Service
public class KitchenService {

    private final ChefPerository chefRepository;
    private final DishRepository dishRepository;
    private final UserRepository userRepository;

    public KitchenService(ChefPerository chefRepository,
                          DishRepository dishRepository,
                          UserRepository userRepository) {
        this.chefRepository = chefRepository;
        this.dishRepository = dishRepository;
        this.userRepository = userRepository;
    }

    private User currentUser() {
        String username = SecurityContextHolder.getContext()
                .getAuthentication().getName();
        return userRepository.findByUsername(username)
                .orElseThrow(() -> new IllegalStateException("Текущий пользователь не найден"));
    }

    private boolean isAdmin() {
        return SecurityContextHolder.getContext().getAuthentication()
                .getAuthorities().stream()
                .anyMatch(a -> a.getAuthority().equals("ROLE_ADMIN"));
    }

    public Chef createChef(String name, String type) {
        if (type == null || (!type.equals("medium") && !type.equals("ulti"))) {
            throw new IllegalArgumentException("Тип Повара: medium или ulti");
        }
        Chef chef = new Chef(UUID.randomUUID().toString(), name, type);
        chef.setOwner(currentUser());
        return chefRepository.save(chef);
    }

    @Transactional
    public Dishes createDish(String name, String chefId) {
        User user = currentUser();
        Chef chef = chefRepository.findByIdAndOwner(chefId, user)
                .orElseThrow(() -> new IllegalArgumentException("Повар не найден"));

        Dishes dish = new Dishes(UUID.randomUUID().toString(), name, chef);
        dish.setOwner(user);
        return dishRepository.save(dish);
    }

    @Transactional
    public Dishes cook(String dishId) {
        User user = currentUser();
        Dishes dish = dishRepository.findByIdAndOwner(dishId, user)
                .orElseThrow(() -> new IllegalArgumentException("Блюдо не найдено"));

        if (!"CREATED".equals(dish.getStatus())) {
            throw new IllegalStateException("Блюдо уже готовится или подано");
        }

        Chef chef = dish.getChef();
        int limit = "ulti".equals(chef.getType()) ? 10 : 3;
        if (chef.getCookingCount() >= limit) {
            throw new IllegalStateException("Повар перегружен");
        }

        dish.setStatus("COOKING");
        chef.setCookingCount(chef.getCookingCount() + 1);
        chefRepository.save(chef);
        return dishRepository.save(dish);
    }

    @Transactional
    public Dishes finishCooking(String dishId) {
        User user = currentUser();
        Dishes dish = dishRepository.findByIdAndOwner(dishId, user)
                .orElseThrow(() -> new IllegalArgumentException("Блюдо не найдено"));

        if (!"COOKING".equals(dish.getStatus())) {
            throw new IllegalStateException("Блюдо не готовится");
        }

        Chef chef = dish.getChef();
        dish.setStatus("SERVED");
        chef.setCookingCount(chef.getCookingCount() - 1);
        chefRepository.save(chef);
        return dishRepository.save(dish);
    }

    @Transactional
    public Dishes transferDishToAnotherChef(String dishId, String newChefId) {
        User user = currentUser();
        Dishes dish = dishRepository.findByIdAndOwner(dishId, user)
                .orElseThrow(() -> new IllegalArgumentException("Блюдо не найдено"));
        Chef newChef = chefRepository.findByIdAndOwner(newChefId, user)
                .orElseThrow(() -> new IllegalArgumentException("Новый повар не найден"));

        if (!"CREATED".equals(dish.getStatus())) {
            throw new IllegalStateException("Нельзя передавать готовое блюдо");
        }

        int limit = "ulti".equals(newChef.getType()) ? 10 : 3;
        if (newChef.getCookingCount() >= limit) {
            throw new IllegalStateException("Новый повар перегружен");
        }

        dish.setChef(newChef);
        return dishRepository.save(dish);
    }

    public List<Chef> getChefs(String typeFilter) {
        boolean admin = isAdmin();
        if (typeFilter == null || typeFilter.isBlank()) {
            return admin
                    ? chefRepository.findAll()
                    : chefRepository.findAllByOwner(currentUser());
        }
        return admin
                ? chefRepository.findAllByType(typeFilter)
                : chefRepository.findAllByOwnerAndType(currentUser(), typeFilter);
    }

    public List<Dishes> getDishes(String statusFilter) {
        boolean admin = isAdmin();
        if (statusFilter == null || statusFilter.isBlank()) {
            return admin
                    ? dishRepository.findAll()
                    : dishRepository.findAllByOwner(currentUser());
        }
        return admin
                ? dishRepository.findAllByStatus(statusFilter)
                : dishRepository.findAllByOwnerAndStatus(currentUser(), statusFilter);
    }

    @Transactional
    public void updateDish(String id, String newName) {
        User user = currentUser();
        Dishes dish = dishRepository.findByIdAndOwner(id, user)
                .orElseThrow(() -> new IllegalArgumentException("Блюдо не найдено"));
        if (newName != null) {
            dish.setName(newName);
            dishRepository.save(dish);
        }
    }

    @Transactional
    public void deleteDish(String id) {
        User user = currentUser();
        Dishes dish = dishRepository.findByIdAndOwner(id, user)
                .orElseThrow(() -> new IllegalArgumentException("Блюдо не найдено"));
        if (!"CREATED".equals(dish.getStatus())) {
            throw new IllegalStateException("Можно удалять только блюда в статусе CREATED");
        }
        dishRepository.delete(dish);
    }

    public Dishes getDishById(String id) {
        return dishRepository.findByIdAndOwner(id, currentUser())
                .orElseThrow(() -> new IllegalArgumentException("Блюдо не найдено"));
    }

    public Chef getChefById(String id) {
        return chefRepository.findByIdAndOwner(id, currentUser())
                .orElseThrow(() -> new IllegalArgumentException("Повар не найден"));
    }

    @Transactional
    public void deleteChef(String id) {
        User user = currentUser();
        Chef chef = chefRepository.findByIdAndOwner(id, user)
                .orElseThrow(() -> new IllegalArgumentException("Повар не найден"));

        if (!chef.getActiveDishes().isEmpty()) {
            throw new IllegalStateException("Нельзя удалить повара, у него есть блюда");
        }

        chefRepository.delete(chef);
    }
}