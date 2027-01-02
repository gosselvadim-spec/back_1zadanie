package fefu.dto;

import jakarta.validation.constraints.NotBlank;

public class DishRequest {

    @NotBlank(message = "Название блюда не должно быть пустым")
    private String name;

    @NotBlank(message = "ID повара не должен быть пустым")
    private String chefId;

    public DishRequest() {}

    public DishRequest(String name, String chefId) {
        this.name = name;
        this.chefId = chefId;
    }

    public String getName() { return name; }
    public void setName(String name) { this.name = name; }
    public String getChefId() { return chefId; }
    public void setChefId(String chefId) { this.chefId = chefId; }
}