package fefu.Controler;

import fefu.Models.Dishes;
import fefu.dto.DishRequest;
import fefu.dto.DishUpdateRequest;
import fefu.service.KitchenService;
import jakarta.validation.Valid;
import org.springframework.http.HttpStatus;
import org.springframework.http.ResponseEntity;
import org.springframework.web.bind.annotation.*;

import java.util.List;
import java.util.Map;

@RestController
@RequestMapping("/dishes")
public class DishController {

    private final KitchenService kitchenService;

    public DishController(KitchenService kitchenService) {
        this.kitchenService = kitchenService;
    }

    @PostMapping
    public ResponseEntity<Dishes> createDish(@Valid @RequestBody DishRequest body) {
        Dishes dish = kitchenService.createDish(body.getName(), body.getChefId());
        return ResponseEntity.status(HttpStatus.CREATED).body(dish);
    }

    @PostMapping("/{id}/cook")
    public Dishes cookDish(@PathVariable String id) {
        return kitchenService.cook(id);
    }

    @GetMapping
    public List<Dishes> getDishes(@RequestParam(required = false) String status) {
        return kitchenService.getDishes(status);
    }

    @GetMapping("/{id}")
    public Dishes getDishById(@PathVariable String id) {
        return kitchenService.getDishById(id);
    }

    @PutMapping("/{id}")
    public ResponseEntity<Map<String, String>> updateDish(@PathVariable String id,
                                                          @Valid @RequestBody DishUpdateRequest body) {
        kitchenService.updateDish(id, body.getName());
        return ResponseEntity.ok(Map.of("message", "Блюдо обновлено"));
    }

    @DeleteMapping("/{id}")
    public ResponseEntity<Void> deleteDish(@PathVariable String id) {
        kitchenService.deleteDish(id);
        return ResponseEntity.noContent().build();
    }

    @PutMapping("/{id}/transfer/{newChefId}")
    public Dishes transferDish(@PathVariable String id, @PathVariable String newChefId) {
        return kitchenService.transferDishToAnotherChef(id, newChefId);
    }

    @PostMapping("/{id}/finish")
    public Dishes finishCooking(@PathVariable String id) {
        return kitchenService.finishCooking(id);
    }
}