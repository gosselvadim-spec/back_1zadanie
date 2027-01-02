package fefu.service;

import fefu.Models.User;
import fefu.repository.ChefPerository;
import fefu.repository.DishRepository;
import fefu.repository.UserRepository;
import org.springframework.dao.DataIntegrityViolationException;
import org.springframework.security.core.context.SecurityContextHolder;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import java.util.List;

@Service
public class AdminService {

    private final UserRepository userRepository;
    private final ChefPerository chefRepository;
    private final DishRepository dishRepository;

    public AdminService(UserRepository userRepository,
                        ChefPerository chefRepository,
                        DishRepository dishRepository) {
        this.userRepository = userRepository;
        this.chefRepository = chefRepository;
        this.dishRepository = dishRepository;
    }

    public List<User> getUsers() {
        return userRepository.findAll();
    }

    @Transactional
    public void deleteUser(Long id) {
        String currentUsername = SecurityContextHolder.getContext()
                .getAuthentication().getName();
        User current = userRepository.findByUsername(currentUsername)
                .orElseThrow(() -> new IllegalStateException("Текущий пользователь не найден"));

        User target = userRepository.findByIdForUpdate(id)
                .orElseThrow(() -> new IllegalArgumentException("Пользователь не найден"));

        if (current.getId().equals(target.getId())) {
            throw new IllegalStateException("Нельзя удалить собственную учётную запись");
        }

        boolean hasChefs = chefRepository.existsByOwner_Id(id);
        boolean hasDishes = dishRepository.existsByOwner_Id(id);
        if (hasChefs || hasDishes) {
            throw new IllegalStateException("У пользователя есть ресурсы, удаление невозможно");
        }

        try {
            userRepository.delete(target);
            userRepository.flush();
        } catch (DataIntegrityViolationException e) {
            throw new IllegalStateException(
                    "У пользователя появились ресурсы, удаление невозможно", e);
        }
    }
}
