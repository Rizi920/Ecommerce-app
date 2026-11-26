package org.example.api;

import com.fasterxml.jackson.databind.JsonNode;
import com.fasterxml.jackson.databind.ObjectMapper;
import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.test.autoconfigure.web.servlet.AutoConfigureMockMvc;
import org.springframework.boot.test.context.SpringBootTest;
import org.springframework.http.MediaType;
import org.springframework.test.web.servlet.MockMvc;

import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.*;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.*;

/** End-to-end tests of the REST API against an in-memory H2 database. */
@SpringBootTest
@AutoConfigureMockMvc
class EcommerceApiIntegrationTest {

    @Autowired
    private MockMvc mvc;
    @Autowired
    private ObjectMapper json;

    private long registerProduct(String name, double price) throws Exception {
        String body = mvc.perform(post("/api/products/register")
                        .contentType(MediaType.APPLICATION_JSON)
                        .content("{\"name\":\"" + name + "\",\"category\":\"Electronics\",\"price\":" + price + "}"))
                .andExpect(status().isCreated())
                .andReturn().getResponse().getContentAsString();
        JsonNode node = json.readTree(body);
        return node.get("id").asLong();
    }

    @Test
    void registeringAProductCreatesInventoryWithStartingStock() throws Exception {
        long id = registerProduct("Mouse", 15.5);

        mvc.perform(get("/api/inventory/{id}", id))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.quantity").value(20));
    }

    @Test
    void sellingReducesStockAndTooLargeSaleIsRejected() throws Exception {
        long id = registerProduct("Monitor", 200.0);

        mvc.perform(post("/api/sales/create").param("productId", String.valueOf(id)).param("quantity", "3"))
                .andExpect(status().isCreated())
                .andExpect(jsonPath("$.totalAmount").value(600.0));

        mvc.perform(get("/api/inventory/{id}", id))
                .andExpect(jsonPath("$.quantity").value(17));

        mvc.perform(post("/api/sales/create").param("productId", String.valueOf(id)).param("quantity", "100"))
                .andExpect(status().isConflict())
                .andExpect(jsonPath("$.detail").value(org.hamcrest.Matchers.containsString("Not enough stock")));
    }

    @Test
    void stockUpdatesAreRecordedInHistory() throws Exception {
        long id = registerProduct("Webcam", 40.0);

        mvc.perform(put("/api/inventory/update")
                        .param("productId", String.valueOf(id)).param("quantity", "5").param("updatedBy", "tester"))
                .andExpect(status().isOk());

        mvc.perform(get("/api/inventory/{id}/history", id))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$[0].previousQuantity").value(20))
                .andExpect(jsonPath("$[0].updatedQuantity").value(5))
                .andExpect(jsonPath("$[0].updatedBy").value("tester"));

        mvc.perform(get("/api/inventory/low-stock").param("threshold", "5"))
                .andExpect(jsonPath("$[?(@.product.id == " + id + ")]").exists());
    }

    @Test
    void productWithoutSalesCanBeDeletedButWithSalesCannot() throws Exception {
        long unsold = registerProduct("Cable", 5.0);
        mvc.perform(delete("/api/products/{id}", unsold)).andExpect(status().isNoContent());
        mvc.perform(get("/api/products/{id}", unsold)).andExpect(status().isNotFound());

        long sold = registerProduct("Charger", 12.0);
        mvc.perform(post("/api/sales/create").param("productId", String.valueOf(sold)).param("quantity", "1"))
                .andExpect(status().isCreated());
        mvc.perform(delete("/api/products/{id}", sold)).andExpect(status().isConflict());
    }

    @Test
    void invalidInputReturnsBadRequestOrNotFound() throws Exception {
        mvc.perform(post("/api/products/register").contentType(MediaType.APPLICATION_JSON)
                        .content("{\"name\":\"\",\"price\":1}"))
                .andExpect(status().isBadRequest());
        mvc.perform(get("/api/sales/revenue").param("period", "hourly"))
                .andExpect(status().isBadRequest());
        mvc.perform(put("/api/products/{id}", 999_999).contentType(MediaType.APPLICATION_JSON)
                        .content("{\"name\":\"X\",\"price\":1}"))
                .andExpect(status().isNotFound());
    }
}
