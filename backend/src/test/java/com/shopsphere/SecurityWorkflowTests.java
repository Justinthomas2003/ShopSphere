package com.shopsphere;

import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.beans.factory.annotation.Value;
import org.springframework.boot.test.context.SpringBootTest;
import org.springframework.boot.webmvc.test.autoconfigure.AutoConfigureMockMvc;
import org.springframework.http.MediaType;
import org.springframework.test.web.servlet.MockMvc;
import org.springframework.test.web.servlet.MvcResult;
import tools.jackson.databind.json.JsonMapper;

import java.net.URI;
import java.net.http.HttpClient;
import java.net.http.HttpRequest;
import java.net.http.HttpResponse;
import java.time.Duration;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.*;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.*;

@SpringBootTest(webEnvironment = SpringBootTest.WebEnvironment.RANDOM_PORT)
@AutoConfigureMockMvc
class SecurityWorkflowTests {
    @Autowired MockMvc mockMvc;
    @Value("${local.server.port}") int serverPort;
    private final JsonMapper objectMapper = JsonMapper.builder().build();

    @Test
    void publicProductListSucceeds() throws Exception {
        mockMvc.perform(get("/api/products").param("page","0").param("size","5"))
            .andExpect(status().isOk());
    }

    @Test
    void registrationValidationAndDuplicateBehavior() throws Exception {
        mockMvc.perform(post("/api/auth/register").contentType(MediaType.APPLICATION_JSON)
                .content("{\"name\":\"Verification User\",\"email\":\"verification@example.com\",\"password\":\"Password123!\"}"))
            .andExpect(status().isCreated())
            .andExpect(jsonPath("$.accessToken").exists());

        mockMvc.perform(post("/api/auth/register").contentType(MediaType.APPLICATION_JSON)
                .content("{\"name\":\"Verification User\",\"email\":\"verification@example.com\",\"password\":\"Password123!\"}"))
            .andExpect(status().isConflict());

        mockMvc.perform(post("/api/auth/register").contentType(MediaType.APPLICATION_JSON)
                .content("{\"name\":\"\",\"email\":\"bad\",\"password\":\"x\"}"))
            .andExpect(status().isBadRequest())
            .andExpect(jsonPath("$.fieldErrors").exists());
    }

    @Test
    void loginAndAdminProtection() throws Exception {
        mockMvc.perform(post("/api/auth/login").contentType(MediaType.APPLICATION_JSON)
                .content("{\"email\":\"customer1@shopsphere.dev\",\"password\":\"Customer123!\"}"))
            .andExpect(status().isOk())
            .andExpect(jsonPath("$.accessToken").exists());

        mockMvc.perform(post("/api/products").contentType(MediaType.APPLICATION_JSON)
                .content("{\"name\":\"Unauthorized\",\"price\":10,\"stock\":1}"))
            .andExpect(status().isUnauthorized());

        mockMvc.perform(get("/api/admin/dashboard"))
            .andExpect(status().isUnauthorized());
    }

    @Test
    void authenticatedCustomerReceivesForbiddenFromLiveAdminEndpoint() throws Exception {
        MvcResult login = mockMvc.perform(post("/api/auth/login").contentType(MediaType.APPLICATION_JSON)
                .content("{\"email\":\"customer1@shopsphere.dev\",\"password\":\"Customer123!\"}"))
            .andExpect(status().isOk()).andReturn();
        String token = objectMapper.readTree(login.getResponse().getContentAsString())
            .path("accessToken").asText();
        HttpRequest request = HttpRequest.newBuilder()
            .uri(URI.create("http://127.0.0.1:" + serverPort + "/api/admin/dashboard"))
            .timeout(Duration.ofSeconds(10))
            .header("Authorization", "Bearer " + token)
            .GET()
            .build();

        HttpResponse<String> response = HttpClient.newBuilder()
            .connectTimeout(Duration.ofSeconds(5))
            .build()
            .send(request, HttpResponse.BodyHandlers.ofString());

        assertEquals(403, response.statusCode());
    }

    @Test
    void adminProductCreationRejectsInvalidFields() throws Exception {
        MvcResult login = mockMvc.perform(post("/api/auth/login").contentType(MediaType.APPLICATION_JSON)
                .content("{\"email\":\"admin@shopsphere.dev\",\"password\":\"Admin123!\"}"))
            .andExpect(status().isOk()).andReturn();
        String token = objectMapper.readTree(login.getResponse().getContentAsString())
            .path("accessToken").asText();

        mockMvc.perform(post("/api/products").header("Authorization", "Bearer " + token)
                .contentType(MediaType.APPLICATION_JSON)
                .content("{\"name\":\"\",\"price\":-1,\"stock\":-1,\"active\":true}"))
            .andExpect(status().isBadRequest())
            .andExpect(jsonPath("$.fieldErrors").exists());
    }

    @Test
    void adminProductUpdateRejectsInvalidFields() throws Exception {
        MvcResult login = mockMvc.perform(post("/api/auth/login").contentType(MediaType.APPLICATION_JSON)
                .content("{\"email\":\"admin@shopsphere.dev\",\"password\":\"Admin123!\"}"))
            .andExpect(status().isOk()).andReturn();
        String token = objectMapper.readTree(login.getResponse().getContentAsString())
            .path("accessToken").asText();

        mockMvc.perform(put("/api/products/1").header("Authorization", "Bearer " + token)
                .contentType(MediaType.APPLICATION_JSON)
                .content("{\"name\":\" \",\"price\":10,\"stock\":0,\"active\":true}"))
            .andExpect(status().isBadRequest())
            .andExpect(jsonPath("$.fieldErrors").exists());

        mockMvc.perform(put("/api/products/1").header("Authorization", "Bearer " + token)
                .contentType(MediaType.APPLICATION_JSON)
                .content("{\"name\":\"Valid name\",\"price\":-1,\"stock\":-1,\"active\":true}"))
            .andExpect(status().isBadRequest())
            .andExpect(jsonPath("$.fieldErrors").exists());

        mockMvc.perform(put("/api/products/1").header("Authorization", "Bearer " + token)
                .contentType(MediaType.APPLICATION_JSON)
                .content("{\"name\":\"Valid name\",\"price\":10,\"stock\":null,\"active\":true}"))
            .andExpect(status().isBadRequest())
            .andExpect(jsonPath("$.fieldErrors").exists());
    }
}
