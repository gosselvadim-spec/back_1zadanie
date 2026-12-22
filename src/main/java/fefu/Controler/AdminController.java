package fefu.Controler;

import fefu.Models.User;
import fefu.repository.ChefPerository;
import fefu.repository.DishRepository;
import fefu.repository.UserRepository;
import org.springframework.http.HttpStatus;
import org.springframework.http.ResponseEntity;
import org.springframework.web.bind.annotation.*;

import java.util.List;
import java.util.Map;

@RestController
@RequestMapping("/admin")
public class AdminController {

    private final UserRepository userRepository;
    private final ChefPerository chefRepository;
    private final DishRepository dishRepository;

    public AdminController(UserRepository userRepository,
                           ChefPerository chefRepository,
                           DishRepository dishRepository) {
        this.userRepository = userRepository;
        this.chefRepository = chefRepository;
        this.dishRepository = dishRepository;
    }

    @GetMapping("/users")
    public List<User> getUsers() {
        return userRepository.findAll();
    }

    @DeleteMapping("/users/{id}")
    public ResponseEntity<?> deleteUser(@PathVariable Long id) {
        boolean hasChefs = chefRepository.existsByOwner_Id(id);
        boolean hasDishes = dishRepository.existsByOwner_Id(id);

        if (hasChefs || hasDishes) {
            return ResponseEntity.status(HttpStatus.CONFLICT)
                    .body(Map.of("error", "У пользователя есть ресурсы, удаление невозможно"));
        }

        if (!userRepository.existsById(id)) {
            return ResponseEntity.status(HttpStatus.NOT_FOUND)
                    .body(Map.of("error", "Пользователь не найден"));
        }

        userRepository.deleteById(id);
        return ResponseEntity.noContent().build();
    }
}