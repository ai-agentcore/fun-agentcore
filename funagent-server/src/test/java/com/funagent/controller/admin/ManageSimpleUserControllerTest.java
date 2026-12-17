package com.funagent.controller.admin;

import static org.mockito.ArgumentMatchers.any;
import static org.mockito.Mockito.verify;
import static org.mockito.Mockito.when;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.get;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.jsonPath;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.status;

import com.funagent.config.WebMvcConfig;
import com.funagent.dto.result.common.PageResult;
import com.funagent.dto.result.usermanager.SimpleUserItemResult;
import com.funagent.service.UserManagerService;
import java.time.LocalDateTime;
import java.util.Collections;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.extension.ExtendWith;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.test.autoconfigure.web.servlet.WebMvcTest;
import org.springframework.boot.test.mock.mockito.MockBean;
import org.springframework.context.annotation.Import;
import org.springframework.data.domain.Pageable;
import org.springframework.security.test.context.support.WithMockUser;
import org.springframework.test.context.junit.jupiter.SpringExtension;
import org.springframework.test.web.servlet.MockMvc;

@ExtendWith(SpringExtension.class)
@WebMvcTest(ManageSimpleUserController.class)
@Import({WebMvcConfig.class, ManageSimpleUserController.class})
@WithMockUser(roles = "ADMIN")
class ManageSimpleUserControllerTest {

    @Autowired
    private MockMvc mockMvc;

    @MockBean
    private UserManagerService userManagerService;

    @Test
    void listSimpleUsers_shouldCallServiceAndReturnOk() throws Exception {
        when(userManagerService.listSimpleUsers(any(Pageable.class)))
                .thenReturn(PageResult.empty(1, 10));

        mockMvc.perform(get("/api/manage/simple-users").param("pageNumber", "1").param("pageSize", "10"))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.items").isArray())
                .andExpect(jsonPath("$.pageNumber").value(1))
                .andExpect(jsonPath("$.pageSize").value(10))
                .andExpect(jsonPath("$.total").value(0));

        verify(userManagerService).listSimpleUsers(any(Pageable.class));
    }

    @Test
    void listSimpleUsers_shouldReturnItemsWithRequiredFields() throws Exception {
        SimpleUserItemResult item = SimpleUserItemResult.builder()
                .id("user-1")
                .username("alice")
                .email("alice@example.com")
                .userGroupId("group-1")
                .status(1)
                .lastLoginAt(LocalDateTime.of(2025, 1, 15, 10, 0))
                .build();
        when(userManagerService.listSimpleUsers(any(Pageable.class)))
                .thenReturn(PageResult.of(Collections.singletonList(item), 1, 10, 1));

        mockMvc.perform(get("/api/manage/simple-users").param("pageNumber", "1").param("pageSize", "10"))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.items.length()").value(1))
                .andExpect(jsonPath("$.items[0].id").value("user-1"))
                .andExpect(jsonPath("$.items[0].username").value("alice"))
                .andExpect(jsonPath("$.items[0].email").value("alice@example.com"))
                .andExpect(jsonPath("$.items[0].userGroupId").value("group-1"))
                .andExpect(jsonPath("$.items[0].status").value(1))
                .andExpect(jsonPath("$.items[0].lastLoginAt").exists());
    }
}
