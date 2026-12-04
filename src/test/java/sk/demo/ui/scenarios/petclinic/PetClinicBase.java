package sk.demo.ui.scenarios.petclinic;

import org.junit.jupiter.api.Assumptions;
import org.junit.jupiter.api.BeforeAll;
import sk.demo.ui.config.Config;
import sk.demo.ui.core.BaseTest;

import java.net.URI;
import java.net.http.HttpClient;
import java.net.http.HttpRequest;
import java.net.http.HttpResponse;
import java.time.Duration;

/** PetClinic runs locally (scripts/start-petclinic.sh). If it is not running, tests are SKIPPED, not failed. */
abstract class PetClinicBase extends BaseTest {
    @BeforeAll
    void petClinicMustRun() {
        boolean up;
        try {
            HttpResponse<Void> r = HttpClient.newBuilder().connectTimeout(Duration.ofSeconds(3)).build()
                    .send(HttpRequest.newBuilder(URI.create(Config.petclinicUrl())).GET().build(), HttpResponse.BodyHandlers.discarding());
            up = r.statusCode() < 500;
        } catch (Exception e) {
            up = false;
        }
        Assumptions.assumeTrue(up, "PetClinic is not running on " + Config.petclinicUrl() + " -> run scripts/start-petclinic.sh");
    }
}
