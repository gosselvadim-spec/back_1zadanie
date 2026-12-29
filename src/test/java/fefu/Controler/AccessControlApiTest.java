package fefu.Controler;

import fefu.Models.Role;
import fefu.Models.User;
import fefu.config.SecurityConfig;
import fefu.repository.ChefPerository;
import fefu.repository.DishRepository;
import fefu.repository.UserRepository;
import fefu.service.AdminService;
import fefu.service.KitchenService;
import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.webmvc.test.autoconfigure.WebMvcTest;
import org.springframework.context.annotation.Import;
import org.springframework.http.MediaType;
import org.springframework.security.test.context.support.WithMockUser;
import org.springframework.test.context.bean.override.mockito.MockitoBean;
import org.springframework.test.web.servlet.MockMvc;

import java.util.List;

import static org.mockito.ArgumentMatchers.any;
import static org.mockito.Mockito.*;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.*;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.*;

@WebMvcTest({AdminController.class, AuthController.class, ChefControler.class})
@Import(SecurityConfig.class)
class AccessControlApiTest {

    @Autowired
    private MockMvc mockMvc;

    @MockitoBean
    private UserRepository userRepository;

    @MockitoBean
    private ChefPerository chefRepository;

    @MockitoBean
    private DishRepository dishRepository;

    @MockitoBean
    private AdminService adminService;

    @MockitoBean
    private KitchenService kitchenService;

    @Test
    void register_Valid_Returns201() throws Exception {
        when(userRepository.existsByUsername("alice")).thenReturn(false);
        when(userRepository.save(any(User.class))).thenAnswer(inv -> {
            User u = inv.getArgument(0);
            u.setId(1L);
            return u;
        });

        mockMvc.perform(post("/auth/register")
                        .contentType(MediaType.APPLICATION_JSON)
                        .content("{\"username\":\"alice\",\"password\":\"secret\"}"))
                .andExpect(status().isCreated())
                .andExpect(jsonPath("$.username").value("alice"));
    }

    @Test
    void register_EmptyBody_Returns400() throws Exception {
        mockMvc.perform(post("/auth/register")
                        .contentType(MediaType.APPLICATION_JSON)
                        .content("{\"username\":\"\",\"password\":\"\"}"))
                .andExpect(status().isBadRequest());
    }

    @Test
    @WithMockUser(roles = "USER")
    void createChef_BlankNameReturns400WithoutCallingService() throws Exception {
        mockMvc.perform(post("/chefs")
                        .contentType(MediaType.APPLICATION_JSON)
                        .content("{\"name\":\" \",\"type\":\"medium\"}"))
                .andExpect(status().isBadRequest());

        verify(kitchenService, never()).createChef(any(), any());
    }

    @Test
    void register_Duplicate_Returns409() throws Exception {
        when(userRepository.existsByUsername("alice")).thenReturn(true);

        mockMvc.perform(post("/auth/register")
                        .contentType(MediaType.APPLICATION_JSON)
                        .content("{\"username\":\"alice\",\"password\":\"secret\"}"))
                .andExpect(status().isConflict());
    }
    @Test
    void login_WithoutAuth_Returns401() throws Exception {
        mockMvc.perform(get("/auth/login"))
                .andExpect(status().isUnauthorized());
    }

    @Test
    @WithMockUser(username = "alice", roles = "USER")
    void login_WithAuth_Returns200() throws Exception {
        mockMvc.perform(get("/auth/login"))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.message").value("authenticated"));
    }


    @Test
    @WithMockUser(roles = "USER")
    void user_CannotAccessAdmin_Returns403() throws Exception {
        mockMvc.perform(get("/admin/users"))
                .andExpect(status().isForbidden());
    }

    @Test
    @WithMockUser(roles = "ADMIN")
    void admin_CanAccessAdmin_Returns200() throws Exception {
        when(adminService.getUsers()).thenReturn(List.of(new User("a", "h", Role.ADMIN)));
        mockMvc.perform(get("/admin/users"))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$[0].username").value("a"));
    }

    @Test
    void anonymous_CannotAccessAdmin_Returns401() throws Exception {
        mockMvc.perform(get("/admin/users"))
                .andExpect(status().isUnauthorized());
    }


    @Test
    @WithMockUser(roles = "USER")
    void user_CannotDeleteUser_AndDataUnchanged() throws Exception {
        mockMvc.perform(delete("/admin/users/1"))
                .andExpect(status().isForbidden());

        verify(adminService, never()).deleteUser(any());
    }

}
