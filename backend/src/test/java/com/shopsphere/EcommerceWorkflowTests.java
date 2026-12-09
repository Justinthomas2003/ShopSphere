package com.shopsphere;

import tools.jackson.databind.JsonNode;
import tools.jackson.databind.json.JsonMapper;
import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.test.context.SpringBootTest;
import org.springframework.boot.webmvc.test.autoconfigure.AutoConfigureMockMvc;
import org.springframework.http.MediaType;
import org.springframework.test.web.servlet.MockMvc;
import org.springframework.test.web.servlet.MvcResult;
import org.springframework.transaction.annotation.Transactional;

import java.math.BigDecimal;

import static org.hamcrest.Matchers.not;
import static org.hamcrest.Matchers.is;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.*;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.*;

@SpringBootTest
@AutoConfigureMockMvc
class EcommerceWorkflowTests {
    @Autowired MockMvc mockMvc;
    private final JsonMapper objectMapper=JsonMapper.builder().build();

    @Test
    void customerCartCheckoutPaymentAndCancellationRestoreInventory() throws Exception {
        String customer=registerAndLogin("buyer","buyer-"+System.nanoTime()+"@example.com");
        int stockBefore=productStock(1);

        mockMvc.perform(post("/api/cart/add").header("Authorization","Bearer "+customer)
                .contentType(MediaType.APPLICATION_JSON)
                .content("{\"productId\":1,\"quantity\":2,\"price\":0}"))
            .andExpect(status().isCreated())
            .andExpect(jsonPath("$.items[0].price",not(is(0))));

        MvcResult cartResult=mockMvc.perform(get("/api/cart").header("Authorization","Bearer "+customer))
            .andExpect(status().isOk()).andExpect(jsonPath("$.items[0].quantity").value(2)).andReturn();
        long itemId=objectMapper.readTree(cartResult.getResponse().getContentAsString())
            .path("items").get(0).path("id").asLong();

        mockMvc.perform(put("/api/cart/items/"+itemId).param("quantity","1")
                .header("Authorization","Bearer "+customer))
            .andExpect(status().isOk()).andExpect(jsonPath("$.items[0].quantity").value(1));

        MvcResult checkoutCart=mockMvc.perform(get("/api/cart").header("Authorization","Bearer "+customer))
            .andExpect(status().isOk()).andReturn();
        BigDecimal expectedOrderTotal=objectMapper.readTree(checkoutCart.getResponse().getContentAsString())
            .path("total").decimalValue();
        MvcResult orderResult=mockMvc.perform(post("/api/orders").header("Authorization","Bearer "+customer)
                .contentType(MediaType.APPLICATION_JSON).content("{\"paymentMethod\":\"UPI\"}"))
            .andExpect(status().isOk()).andExpect(jsonPath("$.status").value("PENDING"))
            .andExpect(jsonPath("$.items[0].productName").exists()).andReturn();
        JsonNode order=objectMapper.readTree(orderResult.getResponse().getContentAsString());
        org.junit.jupiter.api.Assertions.assertEquals(expectedOrderTotal,order.path("total").decimalValue());
        long orderId=order.path("id").asLong();
        long paymentId=order.path("payment").path("id").asLong();
        org.junit.jupiter.api.Assertions.assertEquals(stockBefore-1,productStock(1));
        org.junit.jupiter.api.Assertions.assertEquals(order.path("total").decimalValue(),
            order.path("payment").path("amount").decimalValue());

        mockMvc.perform(get("/api/orders").header("Authorization","Bearer "+customer))
            .andExpect(status().isOk()).andExpect(jsonPath("$[0].items[0].productName").exists())
            .andExpect(jsonPath("$[0].payment.status").value("PENDING"));
        mockMvc.perform(get("/api/orders/"+orderId).header("Authorization","Bearer "+customer))
            .andExpect(status().isOk()).andExpect(jsonPath("$.items[0].productName").exists());

        mockMvc.perform(post("/api/payments").header("Authorization","Bearer "+customer)
                .contentType(MediaType.APPLICATION_JSON)
                .content("{\"orderId\":"+orderId+",\"method\":\"UPI\",\"result\":\"SUCCESS\"}"))
            .andExpect(status().isOk()).andExpect(jsonPath("$.status").value("SUCCESS"));
        mockMvc.perform(post("/api/payments").header("Authorization","Bearer "+customer)
                .contentType(MediaType.APPLICATION_JSON)
                .content("{\"orderId\":"+orderId+",\"method\":\"UPI\",\"result\":\"SUCCESS\"}"))
            .andExpect(status().isUnprocessableEntity());

        mockMvc.perform(post("/api/orders/"+orderId+"/cancel").header("Authorization","Bearer "+customer))
            .andExpect(status().isOk()).andExpect(jsonPath("$.status").value("CANCELLED"));
        org.junit.jupiter.api.Assertions.assertEquals(stockBefore,productStock(1));

        mockMvc.perform(get("/api/payments/"+paymentId).header("Authorization","Bearer "+customer))
            .andExpect(status().isOk()).andExpect(jsonPath("$.status").value("REFUNDED"));
    }

    @Test
    void emptyCartAndAdminOrderListReturnStableResponses() throws Exception {
        String customer=registerAndLogin("orders-list-user","orders-list-"+System.nanoTime()+"@example.com");
        mockMvc.perform(get("/api/cart").header("Authorization","Bearer "+customer))
            .andExpect(status().isOk()).andExpect(jsonPath("$.delivery").value(0))
            .andExpect(jsonPath("$.total").value(0));
        mockMvc.perform(post("/api/cart/add").header("Authorization","Bearer "+customer)
                .contentType(MediaType.APPLICATION_JSON).content("{\"productId\":1,\"quantity\":1}"))
            .andExpect(status().isCreated());
        mockMvc.perform(post("/api/orders").header("Authorization","Bearer "+customer)
                .contentType(MediaType.APPLICATION_JSON).content("{}"))
            .andExpect(status().isOk());

        String admin=login("admin@shopsphere.dev","Admin123!");
        mockMvc.perform(get("/api/admin/orders").param("page","0").param("size","100")
                .header("Authorization","Bearer "+admin))
            .andExpect(status().isOk()).andExpect(jsonPath("$.content[0].items[0].productName").exists());
    }

    @Test
    void orderOwnershipAndEmptyCartAreEnforced() throws Exception {
        String first=registerAndLogin("buyer-one","buyer-one-"+System.nanoTime()+"@example.com");
        String second=registerAndLogin("buyer-two","buyer-two-"+System.nanoTime()+"@example.com");
        mockMvc.perform(post("/api/orders").header("Authorization","Bearer "+first)
                .contentType(MediaType.APPLICATION_JSON).content("{}"))
            .andExpect(status().isBadRequest());

        mockMvc.perform(post("/api/cart/add").header("Authorization","Bearer "+first)
                .contentType(MediaType.APPLICATION_JSON).content("{\"productId\":1,\"quantity\":1}"))
            .andExpect(status().isCreated());
        MvcResult orderResult=mockMvc.perform(post("/api/orders").header("Authorization","Bearer "+first)
                .contentType(MediaType.APPLICATION_JSON).content("{}"))
            .andExpect(status().isOk()).andReturn();
        long id=objectMapper.readTree(orderResult.getResponse().getContentAsString()).path("id").asLong();

        mockMvc.perform(get("/api/orders/"+id).header("Authorization","Bearer "+second))
            .andExpect(status().isForbidden());
    }

    @Test
    void adminRoleAndSensitiveUserDataAreEnforced() throws Exception {
        String customer=registerAndLogin("customer","customer-"+System.nanoTime()+"@example.com");
        mockMvc.perform(get("/api/admin/dashboard").header("Authorization","Bearer "+customer))
            .andExpect(status().isForbidden());

        String admin=login("admin@shopsphere.dev","Admin123!");
        mockMvc.perform(get("/api/admin/dashboard").header("Authorization","Bearer "+admin))
            .andExpect(status().isOk());
        mockMvc.perform(get("/api/admin/customers").header("Authorization","Bearer "+admin))
            .andExpect(status().isOk()).andExpect(jsonPath("$[0].password").doesNotExist());

        MvcResult created=mockMvc.perform(post("/api/products").header("Authorization","Bearer "+admin)
                .contentType(MediaType.APPLICATION_JSON)
                .content("{\"name\":\"Admin-created verification item\",\"price\":25.50,\"stock\":4,\"active\":true,"
                    + "\"category\":{\"id\":1},\"brand\":{\"id\":1},\"imageUrl\":\"https://example.test/product.jpg\"}"))
            .andExpect(status().isCreated()).andReturn();
        long productId=objectMapper.readTree(created.getResponse().getContentAsString()).path("id").asLong();
        mockMvc.perform(put("/api/products/"+productId).header("Authorization","Bearer "+admin)
                .contentType(MediaType.APPLICATION_JSON)
                .content("{\"name\":\"Updated verification item\",\"price\":30.00,\"stock\":3,\"active\":true,"
                    + "\"category\":{\"id\":1},\"brand\":{\"id\":1},\"imageUrl\":\"https://example.test/product.jpg\"}"))
            .andExpect(status().isOk()).andExpect(jsonPath("$.name").value("Updated verification item"));
        mockMvc.perform(delete("/api/categories/1").header("Authorization","Bearer "+admin))
            .andExpect(status().isBadRequest());
    }

    @Test
    void activeProductsRequireCatalogFieldsAndConsistentListPrice() throws Exception {
        String admin=login("admin@shopsphere.dev","Admin123!");
        mockMvc.perform(post("/api/products").header("Authorization","Bearer "+admin)
                .contentType(MediaType.APPLICATION_JSON)
                .content("{\"name\":\"Incomplete active item\",\"price\":25.00,\"stock\":4,\"active\":true}"))
            .andExpect(status().isBadRequest());
        mockMvc.perform(post("/api/products").header("Authorization","Bearer "+admin)
                .contentType(MediaType.APPLICATION_JSON)
                .content("{\"name\":\"Invalid list price item\",\"price\":25.00,\"originalPrice\":24.99,"
                    + "\"stock\":4,\"active\":true,\"category\":{\"id\":1},\"brand\":{\"id\":1},"
                    + "\"imageUrl\":\"https://example.test/product.jpg\"}"))
            .andExpect(status().isBadRequest());
    }

    @Test
    void searchFiltersAndPaginationWorkAgainstRepository() throws Exception {
        mockMvc.perform(get("/api/products/search").param("keyword","Essential")
                .param("categoryId","1").param("minPrice","1").param("maxPrice","50000")
                .param("page","0").param("size","2").param("sortBy","price").param("direction","asc"))
            .andExpect(status().isOk()).andExpect(jsonPath("$.content.length()").value(2))
            .andExpect(jsonPath("$.content[0].category.id").value(1));
    }

    @Test
    @Transactional
    void publicCatalogHidesInactiveProductsWhileAdminCanSeeThem() throws Exception {
        String admin=login("admin@shopsphere.dev","Admin123!");
        MvcResult created=mockMvc.perform(post("/api/products").header("Authorization","Bearer "+admin)
                .contentType(MediaType.APPLICATION_JSON)
                .content("{\"name\":\"Inactive catalog test item\",\"price\":10.00,\"stock\":1,\"active\":false}"))
            .andExpect(status().isCreated()).andReturn();
        long productId=objectMapper.readTree(created.getResponse().getContentAsString()).path("id").asLong();

        mockMvc.perform(get("/api/products/"+productId)).andExpect(status().isNotFound());

        MvcResult adminPage=mockMvc.perform(get("/api/admin/products").param("page","0").param("size","100")
                .header("Authorization","Bearer "+admin))
            .andExpect(status().isOk()).andReturn();
        JsonNode content=objectMapper.readTree(adminPage.getResponse().getContentAsString()).path("content");
        boolean found=false;
        for(JsonNode product:content) if(product.path("id").asLong()==productId) found=true;
        org.junit.jupiter.api.Assertions.assertTrue(found);
    }

    @Test
    void cartRemovalAndClearWorkForOwner() throws Exception {
        String customer=registerAndLogin("cart-owner","cart-owner-"+System.nanoTime()+"@example.com");
        mockMvc.perform(post("/api/cart/add").header("Authorization","Bearer "+customer)
                .contentType(MediaType.APPLICATION_JSON).content("{\"productId\":1,\"quantity\":1}"))
            .andExpect(status().isCreated());
        MvcResult result=mockMvc.perform(get("/api/cart").header("Authorization","Bearer "+customer))
            .andExpect(status().isOk()).andReturn();
        long itemId=objectMapper.readTree(result.getResponse().getContentAsString())
            .path("items").get(0).path("id").asLong();
        mockMvc.perform(delete("/api/cart/items/"+itemId).header("Authorization","Bearer "+customer))
            .andExpect(status().isNoContent());
        mockMvc.perform(get("/api/cart").header("Authorization","Bearer "+customer))
            .andExpect(status().isOk()).andExpect(jsonPath("$.items.length()").value(0));
        mockMvc.perform(post("/api/cart/add").header("Authorization","Bearer "+customer)
                .contentType(MediaType.APPLICATION_JSON).content("{\"productId\":1,\"quantity\":1}"))
            .andExpect(status().isCreated());
        mockMvc.perform(delete("/api/cart").header("Authorization","Bearer "+customer))
            .andExpect(status().isNoContent());
        mockMvc.perform(get("/api/cart").header("Authorization","Bearer "+customer))
            .andExpect(status().isOk()).andExpect(jsonPath("$.items.length()").value(0));
    }

    @Test
    void failedPaymentAndShippedOrderCancellationAreHandled() throws Exception {
        String customer=registerAndLogin("payment-user","payment-user-"+System.nanoTime()+"@example.com");
        mockMvc.perform(post("/api/cart/add").header("Authorization","Bearer "+customer)
                .contentType(MediaType.APPLICATION_JSON).content("{\"productId\":1,\"quantity\":1}"))
            .andExpect(status().isCreated());
        MvcResult failedOrderResult=mockMvc.perform(post("/api/orders").header("Authorization","Bearer "+customer)
                .contentType(MediaType.APPLICATION_JSON).content("{}"))
            .andExpect(status().isOk()).andReturn();
        long failedOrderId=objectMapper.readTree(failedOrderResult.getResponse().getContentAsString()).path("id").asLong();
        mockMvc.perform(post("/api/payments").header("Authorization","Bearer "+customer)
                .contentType(MediaType.APPLICATION_JSON)
                .content("{\"orderId\":"+failedOrderId+",\"method\":\"UPI\",\"result\":\"FAIL\"}"))
            .andExpect(status().isOk()).andExpect(jsonPath("$.status").value("FAILED"));
        mockMvc.perform(post("/api/payments").header("Authorization","Bearer "+customer)
                .contentType(MediaType.APPLICATION_JSON)
                .content("{\"orderId\":"+failedOrderId+",\"method\":\"UPI\",\"result\":\"FAIL\"}"))
            .andExpect(status().isUnprocessableEntity());

        String secondCustomer=registerAndLogin("shipping-user","shipping-user-"+System.nanoTime()+"@example.com");
        mockMvc.perform(post("/api/cart/add").header("Authorization","Bearer "+secondCustomer)
                .contentType(MediaType.APPLICATION_JSON).content("{\"productId\":1,\"quantity\":1}"))
            .andExpect(status().isCreated());
        MvcResult shippedOrderResult=mockMvc.perform(post("/api/orders").header("Authorization","Bearer "+secondCustomer)
                .contentType(MediaType.APPLICATION_JSON).content("{}"))
            .andExpect(status().isOk()).andReturn();
        long shippedOrderId=objectMapper.readTree(shippedOrderResult.getResponse().getContentAsString()).path("id").asLong();
        String admin=login("admin@shopsphere.dev","Admin123!");
        for(String status:new String[]{"CONFIRMED","PROCESSING","SHIPPED"}){
            mockMvc.perform(put("/api/orders/"+shippedOrderId+"/status").header("Authorization","Bearer "+admin)
                    .contentType(MediaType.APPLICATION_JSON).content("{\"status\":\""+status+"\"}"))
                .andExpect(status().isOk());
        }
        mockMvc.perform(post("/api/orders/"+shippedOrderId+"/cancel").header("Authorization","Bearer "+secondCustomer))
            .andExpect(status().isBadRequest());
    }

    @Test
    void rejectsInvalidBearerTokenAndInvalidPassword() throws Exception {
        mockMvc.perform(get("/api/users/profile").header("Authorization","Bearer invalid-token"))
            .andExpect(status().isUnauthorized());
        mockMvc.perform(post("/api/auth/login").contentType(MediaType.APPLICATION_JSON)
                .content("{\"email\":\"customer1@shopsphere.dev\",\"password\":\"wrong-password\"}"))
            .andExpect(status().isUnauthorized());
    }

    private String registerAndLogin(String name,String email) throws Exception {
        mockMvc.perform(post("/api/auth/register").contentType(MediaType.APPLICATION_JSON)
                .content(objectMapper.createObjectNode().put("name",name).put("email",email.toUpperCase())
                    .put("password","Password123!").toString()))
            .andExpect(status().isCreated());
        return login(email,"Password123!");
    }
    private String login(String email,String password) throws Exception {
        MvcResult result=mockMvc.perform(post("/api/auth/login").contentType(MediaType.APPLICATION_JSON)
                .content(objectMapper.createObjectNode().put("email",email).put("password",password).toString()))
            .andExpect(status().isOk()).andReturn();
        return objectMapper.readTree(result.getResponse().getContentAsString()).path("accessToken").asText();
    }
    private int productStock(long id) throws Exception {
        MvcResult result=mockMvc.perform(get("/api/products/"+id)).andExpect(status().isOk()).andReturn();
        return objectMapper.readTree(result.getResponse().getContentAsString()).path("stock").asInt();
    }
}
