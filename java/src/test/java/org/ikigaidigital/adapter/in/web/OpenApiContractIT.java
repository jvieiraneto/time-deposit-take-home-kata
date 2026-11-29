package org.ikigaidigital.adapter.in.web;

import static org.assertj.core.api.Assertions.assertThat;

import java.io.IOException;
import java.nio.file.Files;
import java.nio.file.Path;
import org.ikigaidigital.support.PostgresTestConfiguration;
import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.resttestclient.autoconfigure.AutoConfigureRestTestClient;
import org.springframework.boot.test.context.SpringBootTest;
import org.springframework.context.annotation.Import;
import org.springframework.test.web.servlet.client.RestTestClient;

// Same setup as TimeDepositApiIT, so both share one application context.
@SpringBootTest(webEnvironment = SpringBootTest.WebEnvironment.RANDOM_PORT)
@AutoConfigureRestTestClient
@Import(PostgresTestConfiguration.class)
class OpenApiContractIT {

    private static final Path COMMITTED = Path.of("docs/openapi.yaml");
    private static final Path PUBLISHED = Path.of("target/openapi.yaml");

    @Autowired
    private RestTestClient client;

    // Any change to the API shows up as a diff of docs/openapi.yaml, so it has to be deliberate.
    @Test
    void publishedContract_matchesTheCommittedOne() throws IOException {
        String published = client.get().uri("/v3/api-docs.yaml").exchange()
                .expectStatus().isOk()
                .expectBody(String.class).returnResult().getResponseBody();
        Files.writeString(PUBLISHED, published);

        assertThat(published)
                .as("API contract changed: if intended, copy %s to %s", PUBLISHED, COMMITTED)
                .isEqualTo(Files.readString(COMMITTED));
    }
}
