package ch.bbzw.m324.grade_compass.grade;

import java.util.List;

import org.slf4j.Logger;
import org.slf4j.LoggerFactory;
import org.springframework.http.HttpStatus;
import org.springframework.stereotype.Service;
import org.springframework.web.server.ResponseStatusException;

@Service
public class GradeService {

    private static final Logger LOG = LoggerFactory.getLogger(GradeService.class);
    private static final double MIN_GRADE = 1.0;
    private static final double MAX_GRADE = 6.0;

    private final GradeRepository repository;

    public GradeService(GradeRepository repository) {
        this.repository = repository;
    }

    public GradeResponse create(CreateGradeRequest request) {
        LOG.debug("Creating grade for subject {}", request.subjectId());

        double value = request.value();
        if (value < MIN_GRADE || value > MAX_GRADE) {
            throw new ResponseStatusException(HttpStatus.BAD_REQUEST, "Grade must be between 1 and 6");
        }

        double rounded = Math.round(value * 100) / 100.0;
        Grade grade = new Grade(request.subjectId(), rounded);

        // Fehler beim Speichern werden NICHT mehr verschluckt, sondern an den Aufrufer weitergegeben.
        return GradeResponse.from(repository.save(grade));
    }

    public List<GradeResponse> findAll() {
        return repository.findAll().stream().map(GradeResponse::from).toList();
    }
}
