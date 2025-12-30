
package com.example.privatelogin.web;

import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.test.autoconfigure.web.servlet.AutoConfigureMockMvc;
import org.springframework.boot.test.context.SpringBootTest;
import org.springframework.test.web.servlet.MockMvc;

import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.get;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.status;

@SpringBootTest
@AutoConfigureMockMvc
class SecurityIntegrationTest {

    @Autowired
    MockMvc mockMvc;

    @Test
    void loginPageAllowedFromPrivateIp() throws Exception {
        mockMvc.perform(get("/login").with(request -> { request.setRemoteAddr("192.168.50.10"); return request; }))
                .andExpect(status().isOk());
    }

    @Test
    void loginPageForbiddenFromPublicIp() throws Exception {
        mockMvc.perform(get("/login").with(request -> { request.setRemoteAddr("8.8.8.8"); return request; }))
                .andExpect(status().isForbidden());
    }
}
