package fefu.dto;

import jakarta.validation.constraints.NotBlank;

public class DishUpdateRequest {

    @NotBlank(message = "Название блюда не должно быть пустым")
    private String name;

    public DishUpdateRequest() {}

    public DishUpdateRequest(String name) {
        this.name = name;
    }

    public String getName() { return name; }
    public void setName(String name) { this.name = name; }
}