package fefu.Controler;

import fefu.Models.Chef;
import fefu.dto.ChefRequest;
import fefu.service.KitchenService;
import jakarta.validation.Valid;
import org.springframework.http.HttpStatus;
import org.springframework.http.ResponseEntity;
import org.springframework.web.bind.annotation.*;

import java.util.List;

@RestController
@RequestMapping("/chefs")
public class ChefControler {

    private final KitchenService kitchenService;

    public ChefControler(KitchenService kitchenService) {
        this.kitchenService = kitchenService;
    }

    @PostMapping
    public ResponseEntity<Chef> createChef(@Valid @RequestBody ChefRequest body) {
        Chef chef = kitchenService.createChef(body.getName(), body.getType());
        return ResponseEntity.status(HttpStatus.CREATED).body(chef);
    }

    @GetMapping
    public List<Chef> getChefs(@RequestParam(required = false) String type) {
        return kitchenService.getChefs(type);
    }

    @GetMapping("/{id}")
    public Chef getChefById(@PathVariable String id) {
        return kitchenService.getChefById(id);
    }

    @DeleteMapping("/{id}")
    public ResponseEntity<Void> deleteChef(@PathVariable String id) {
        kitchenService.deleteChef(id);
        return ResponseEntity.noContent().build();
    }
}