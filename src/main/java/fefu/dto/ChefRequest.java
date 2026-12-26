package fefu.dto;

import jakarta.validation.constraints.NotBlank;

public class ChefRequest {

    @NotBlank(message = "Имя повара не должно быть пустым")
    private String name;

    @NotBlank(message = "Тип повара не должен быть пустым")
    private String type;

    public ChefRequest() {}

    public ChefRequest(String name, String type) {
        this.name = name;
        this.type = type;
    }

    public String getName() { return name; }
    public void setName(String name) { this.name = name; }
    public String getType() { return type; }
    public void setType(String type) { this.type = type; }
}