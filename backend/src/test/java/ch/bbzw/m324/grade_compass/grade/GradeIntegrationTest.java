package ch.bbzw.m324.grade_compass.grade;

import ch.bbzw.m324.grade_compass.subject.Subject;
import ch.bbzw.m324.grade_compass.subject.SubjectRepository;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.test.context.SpringBootTest;
import org.springframework.boot.webmvc.test.autoconfigure.AutoConfigureMockMvc;
import org.springframework.http.MediaType;
import org.springframework.test.web.servlet.MockMvc;

import static org.assertj.core.api.Assertions.assertThat;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.get;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.post;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.jsonPath;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.status;

@SpringBootTest
@AutoConfigureMockMvc
class GradeIntegrationTest {

    @Autowired
    private MockMvc mockMvc;

    @Autowired
    private GradeRepository gradeRepository;

    @Autowired
    private SubjectRepository subjectRepository;

    private Long subjectId;

    @BeforeEach
    void cleanDatabase() {
        gradeRepository.deleteAll();
        subjectRepository.deleteAll();
        subjectId = subjectRepository.save(new Subject("Mathe")).getId();
    }

    private String body(Object subjectId, String value) {
        return "{\"subjectId\":" + subjectId + ",\"value\":" + value + "}";
    }

    @Test
    void createThenList_showsCreatedGrade() throws Exception {
        mockMvc.perform(post("/api/grades")
                        .contentType(MediaType.APPLICATION_JSON)
                        .content(body(subjectId, "5.5")))
                .andExpect(status().isCreated())
                .andExpect(jsonPath("$.id").isNumber())
                .andExpect(jsonPath("$.value").value(5.5));

        mockMvc.perform(get("/api/grades"))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.length()").value(1))
                .andExpect(jsonPath("$[0].subjectId").value(subjectId))
                .andExpect(jsonPath("$[0].value").value(5.5));
    }

    @Test
    void create_invalidValue_returns400AndStoresNothing() throws Exception {
        mockMvc.perform(post("/api/grades")
                        .contentType(MediaType.APPLICATION_JSON)
                        .content(body(subjectId, "7")))
                .andExpect(status().isBadRequest());

        assertThat(gradeRepository.count()).isZero();
    }

    @Test
    void create_valueWithMoreThanTwoDecimals_isStoredRounded() throws Exception {
        mockMvc.perform(post("/api/grades")
                        .contentType(MediaType.APPLICATION_JSON)
                        .content(body(subjectId, "4.456")))
                .andExpect(status().isCreated())
                .andExpect(jsonPath("$.value").value(4.46));

        assertThat(gradeRepository.findAll())
                .singleElement()
                .extracting(Grade::getValue)
                .isEqualTo(4.46);
    }

    /**
     * Dokumentiert das AKTUELLE Verhalten: Eine Note fuer ein nicht existierendes Fach wird gespeichert.
     * Das ist nicht sinnvoll (verwaiste Noten). Besser waere 404 oder 400 vom Service.
     */
    @Test
    void create_forUnknownSubject_isCurrentlyAccepted() throws Exception {
        mockMvc.perform(post("/api/grades")
                        .contentType(MediaType.APPLICATION_JSON)
                        .content(body(99999, "5.0")))
                .andExpect(status().isCreated());

        assertThat(gradeRepository.count()).isEqualTo(1);
    }
}
