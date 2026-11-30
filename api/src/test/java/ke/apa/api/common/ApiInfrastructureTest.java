package ke.apa.api.common;

import static org.hamcrest.Matchers.not;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.get;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.patch;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.post;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.content;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.header;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.jsonPath;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.status;

import jakarta.validation.Valid;
import jakarta.validation.constraints.NotBlank;
import jakarta.validation.constraints.Positive;
import java.util.Map;
import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.test.context.SpringBootTest;
import org.springframework.boot.webmvc.test.autoconfigure.AutoConfigureMockMvc;
import org.springframework.context.annotation.Import;
import org.springframework.dao.DataIntegrityViolationException;
import org.springframework.http.MediaType;
import org.springframework.test.web.servlet.MockMvc;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.PatchMapping;
import org.springframework.web.bind.annotation.PathVariable;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.RequestBody;
import org.springframework.web.bind.annotation.RestController;

@SpringBootTest
@AutoConfigureMockMvc
@Import(ApiInfrastructureTest.ProbeController.class)
class ApiInfrastructureTest {

    @Autowired
    private MockMvc mockMvc;

    @Test
    void validationErrorsAreListedPerField() throws Exception {
        mockMvc.perform(post("/api/probe")
                        .contentType(MediaType.APPLICATION_JSON)
                        .content("{\"name\": \"\", \"amount\": 0}"))
                .andExpect(status().isBadRequest())
                .andExpect(content().contentType(MediaType.APPLICATION_PROBLEM_JSON))
                .andExpect(jsonPath("$.errors.name").exists())
                .andExpect(jsonPath("$.errors.amount").exists())
                .andExpect(jsonPath("$.requestId").exists());
    }

    @Test
    void validationErrorsAreListedWhenOtherParametersAreConstrained() throws Exception {
        mockMvc.perform(patch("/api/probe/0")
                        .contentType(MediaType.APPLICATION_JSON)
                        .content("""
                                {"name": "", "amount": 1}
                                """))
                .andExpect(status().isBadRequest())
                .andExpect(content().contentType(MediaType.APPLICATION_PROBLEM_JSON))
                .andExpect(jsonPath("$.errors.id").exists())
                .andExpect(jsonPath("$.errors.name").exists())
                .andExpect(jsonPath("$.requestId").exists());
    }

    @Test
    void malformedBodyUsesProblemFormat() throws Exception {
        mockMvc.perform(post("/api/probe")
                        .contentType(MediaType.APPLICATION_JSON)
                        .content("{not json"))
                .andExpect(status().isBadRequest())
                .andExpect(jsonPath("$.detail")
                        .value("Request body is missing or malformed (check JSON syntax and enum values)"));
    }

    @Test
    void codeLevelValidationUsesSameErrorsShape() throws Exception {
        mockMvc.perform(get("/api/probe/invalid"))
                .andExpect(status().isBadRequest())
                .andExpect(content().contentType(MediaType.APPLICATION_PROBLEM_JSON))
                .andExpect(jsonPath("$.detail").value("Validation failed"))
                .andExpect(jsonPath("$.errors.endDate").value("End date must be after the start date"))
                .andExpect(jsonPath("$.requestId").exists());
    }

    @Test
    void unknownRouteUsesProblemFormat() throws Exception {
        mockMvc.perform(get("/api/does-not-exist"))
                .andExpect(status().isNotFound())
                .andExpect(content().contentType(MediaType.APPLICATION_PROBLEM_JSON))
                .andExpect(jsonPath("$.requestId").exists());
    }

    @Test
    void domainExceptionsMapToStatusCodes() throws Exception {
        mockMvc.perform(get("/api/probe/not-found"))
                .andExpect(status().isNotFound())
                .andExpect(content().contentType(MediaType.APPLICATION_PROBLEM_JSON))
                .andExpect(jsonPath("$.requestId").exists());
        mockMvc.perform(get("/api/probe/conflict"))
                .andExpect(status().isConflict())
                .andExpect(content().contentType(MediaType.APPLICATION_PROBLEM_JSON))
                .andExpect(jsonPath("$.requestId").exists());
        mockMvc.perform(get("/api/probe/duplicate"))
                .andExpect(status().isConflict())
                .andExpect(content().contentType(MediaType.APPLICATION_PROBLEM_JSON))
                .andExpect(jsonPath("$.detail").value("Request conflicts with existing data"))
                .andExpect(jsonPath("$.requestId").exists());
    }

    @Test
    void unexpectedErrorsDoNotLeakDetails() throws Exception {
        mockMvc.perform(get("/api/probe/boom"))
                .andExpect(status().isInternalServerError())
                .andExpect(content().contentType(MediaType.APPLICATION_PROBLEM_JSON))
                .andExpect(jsonPath("$.detail").value("Unexpected error"))
                .andExpect(jsonPath("$.requestId").exists());
    }

    @Test
    void safeIncomingRequestIdIsReused() throws Exception {
        mockMvc.perform(get("/actuator/health").header(RequestIdFilter.HEADER, "partner-abc-123"))
                .andExpect(status().isOk())
                .andExpect(header().string(RequestIdFilter.HEADER, "partner-abc-123"));
    }

    @Test
    void unsafeIncomingRequestIdIsReplaced() throws Exception {
        mockMvc.perform(get("/actuator/health").header(RequestIdFilter.HEADER, "bad id; drop"))
                .andExpect(header().string(RequestIdFilter.HEADER, not("bad id; drop")));
    }

    record ProbeRequest(@NotBlank String name, @Positive int amount) {}

    @RestController
    static class ProbeController {

        @PostMapping("/api/probe")
        ProbeRequest echo(@Valid @RequestBody ProbeRequest request) {
            return request;
        }

        @PatchMapping("/api/probe/{id}")
        ProbeRequest update(@PathVariable @Positive long id, @Valid @RequestBody ProbeRequest request) {
            return request;
        }

        @GetMapping("/api/probe/not-found")
        void notFound() {
            throw new NotFoundException("Probe 1 not found");
        }

        @GetMapping("/api/probe/conflict")
        void conflict() {
            throw new ConflictException("Probe already exists");
        }

        @GetMapping("/api/probe/duplicate")
        void duplicate() {
            throw new DataIntegrityViolationException("Unique index violated: PROBE(REF) SQL internals");
        }

        @GetMapping("/api/probe/invalid")
        void invalid() {
            throw new RequestValidationException(Map.of("endDate", "End date must be after the start date"));
        }

        @GetMapping("/api/probe/boom")
        void boom() {
            throw new IllegalStateException("secret internal detail");
        }
    }
}
