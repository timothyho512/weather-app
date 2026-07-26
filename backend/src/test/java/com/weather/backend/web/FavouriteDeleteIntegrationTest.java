package com.weather.backend.web;

import com.weather.backend.TestcontainersConfiguration;
import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.test.context.SpringBootTest;
import org.springframework.boot.webmvc.test.autoconfigure.AutoConfigureMockMvc;
import org.springframework.context.annotation.Import;
import org.springframework.test.web.servlet.MockMvc;

import java.util.UUID;

import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.delete;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.status;

/**
 * Full-context regression test for the delete path's transaction boundary. The repository's bulk
 * {@code @Modifying} delete needs an ambient transaction to run; the {@code @DataJpaTest} slice
 * supplies one implicitly, which hid a production gap where the real request flow had none — the
 * delete threw {@code TransactionRequiredException} and surfaced as a 500.
 *
 * <p>This test runs with real transaction demarcation (no test-managed {@code @Transactional}), so it
 * fails if the write path isn't transactional. Deleting an <em>unknown</em> id is enough: it drives
 * the query (which must run in a transaction, then return 0 → 404) without seeding or cleanup. A
 * missing transaction turns that expected 404 into a 500 — the exact symptom seen live.
 */
@SpringBootTest
@AutoConfigureMockMvc
@Import(TestcontainersConfiguration.class)
class FavouriteDeleteIntegrationTest {

    @Autowired
    private MockMvc mockMvc;

    @Test
    void deleteRunsInATransactionAndMapsUnknownIdTo404() throws Exception {
        mockMvc.perform(delete("/api/v1/favourites/{id}", UUID.randomUUID()))
                .andExpect(status().isNotFound());
    }
}
