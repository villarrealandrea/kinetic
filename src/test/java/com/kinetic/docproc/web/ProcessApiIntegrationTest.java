package com.kinetic.docproc.web;

import static org.assertj.core.api.Assertions.assertThat;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.get;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.post;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.jsonPath;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.status;

import com.fasterxml.jackson.databind.JsonNode;
import com.fasterxml.jackson.databind.ObjectMapper;
import java.nio.charset.StandardCharsets;
import java.nio.file.Files;
import java.nio.file.Path;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.io.TempDir;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.test.autoconfigure.web.servlet.AutoConfigureMockMvc;
import org.springframework.boot.test.context.SpringBootTest;
import org.springframework.http.MediaType;
import org.springframework.test.context.ActiveProfiles;
import org.springframework.test.web.servlet.MockMvc;
import org.springframework.test.web.servlet.MvcResult;

@SpringBootTest
@AutoConfigureMockMvc
@ActiveProfiles("test")
class ProcessApiIntegrationTest {

    @Autowired
    private MockMvc mockMvc;

    @Autowired
    private ObjectMapper objectMapper;

    @TempDir
    private Path tempDir;

    @BeforeEach
    void setup() throws Exception {
        Files.writeString(
                tempDir.resolve("sample_a.txt"),
                "alpha beta gamma.\nDelta eta repeats alpha beta gamma delta.",
                StandardCharsets.UTF_8);
        Files.writeString(
                tempDir.resolve("sample_b.txt"),
                "Gamma is common here. Alpha appears again.",
                StandardCharsets.UTF_8);
    }

    @Test
    void startListStatusAndLogs() throws Exception {
        String body =
                objectMapper
                        .createObjectNode()
                        .put("source_folder", tempDir.toAbsolutePath().toString())
                        .put("batch_size", 1)
                        .toString();

        MvcResult created =
                mockMvc.perform(
                                post("/process/start")
                                        .contentType(MediaType.APPLICATION_JSON)
                                        .content(body))
                        .andExpect(status().isCreated())
                        .andExpect(jsonPath("$.process_id").exists())
                        .andReturn();

        JsonNode root = objectMapper.readTree(created.getResponse().getContentAsString());
        String id = root.get("process_id").asText();

        mockMvc.perform(get("/process/list"))
                .andExpect(status().isOk())
                .andExpect(result -> assertThat(result.getResponse().getContentAsString()).contains(id));

        mockMvc.perform(get("/process/logs/" + id)).andExpect(status().isOk());

        for (int i = 0; i < 30; i++) {
            MvcResult st = mockMvc.perform(get("/process/status/" + id)).andReturn();
            JsonNode s = objectMapper.readTree(st.getResponse().getContentAsString());
            String stat = s.get("status").asText();
            if ("COMPLETED".equals(stat) || "FAILED".equals(stat) || "STOPPED".equals(stat)) {
                break;
            }
            Thread.sleep(100);
        }

        mockMvc.perform(get("/process/results/" + id))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.results.total_words").exists());
    }

    @Test
    void emptyFolderWithNoTxtReturns400WithEnglishMessage(@TempDir Path emptyFolder) throws Exception {
        String body =
                objectMapper
                        .createObjectNode()
                        .put("source_folder", emptyFolder.toAbsolutePath().toString())
                        .toString();
        MvcResult bad =
                mockMvc.perform(post("/process/start").contentType(MediaType.APPLICATION_JSON).content(body))
                        .andExpect(status().isBadRequest())
                        .andExpect(jsonPath("$.status").value(400))
                        .andExpect(jsonPath("$.title").exists())
                        .andReturn();
        JsonNode err = objectMapper.readTree(bad.getResponse().getContentAsString());
        assertThat(err.get("detail").asText()).contains("No .txt files found");
    }

    @Test
    void stopCompletedProcessYieldsConflict() throws Exception {
        String body =
                objectMapper
                        .createObjectNode()
                        .put("source_folder", tempDir.toAbsolutePath().toString())
                        .put("batch_size", 2)
                        .toString();
        MvcResult created =
                mockMvc.perform(post("/process/start").contentType(MediaType.APPLICATION_JSON).content(body))
                        .andExpect(status().isCreated())
                        .andReturn();
        String id = objectMapper.readTree(created.getResponse().getContentAsString()).get("process_id").asText();
        for (int i = 0; i < 80; i++) {
            JsonNode s =
                    objectMapper.readTree(
                            mockMvc.perform(get("/process/status/" + id)).andReturn().getResponse().getContentAsString());
            if ("COMPLETED".equals(s.get("status").asText())) {
                mockMvc.perform(post("/process/stop/" + id)).andExpect(status().isConflict());
                return;
            }
            Thread.sleep(150);
        }
        throw new AssertionError("Process did not reach COMPLETED in time");
    }

    @Test
    void unknownProcessReturns404() throws Exception {
        MvcResult res =
                mockMvc.perform(get("/process/status/00000000-0000-0000-0000-000000000099"))
                        .andExpect(status().isNotFound())
                        .andExpect(jsonPath("$.status").value(404))
                        .andReturn();
        assertThat(res.getResponse().getContentAsString()).contains("Unknown process_id");
    }

    @Test
    void malformedJsonReturnsProblemDetail() throws Exception {
        MvcResult res =
                mockMvc.perform(
                                post("/process/start")
                                        .contentType(MediaType.APPLICATION_JSON)
                                        .content("{invalid json"))
                        .andExpect(status().isBadRequest())
                        .andExpect(jsonPath("$.status").value(400))
                        .andExpect(jsonPath("$.title").value("Invalid JSON"))
                        .andReturn();
        assertThat(res.getResponse().getContentAsString()).contains("Malformed JSON");
    }
}
