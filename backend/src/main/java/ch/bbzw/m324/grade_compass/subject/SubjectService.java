package ch.bbzw.m324.grade_compass.subject;

import org.springframework.http.HttpStatus;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;
import org.springframework.web.server.ResponseStatusException;

import java.util.List;

/**
 * Geschaeftslogik fuer Schulfaecher.
 * <p>
 * Der Service trimmt Fachnamen und stellt sicher, dass ein Name (ohne Beachtung der
 * Gross-/Kleinschreibung) nur einmal vorkommt.
 */
@Service
public class SubjectService {

    private final SubjectRepository repository;

    /**
     * Erstellt den Service.
     *
     * @param repository Repository fuer den Zugriff auf die Faecher in der Datenbank
     */
    public SubjectService(SubjectRepository repository) {
        this.repository = repository;
    }

    /**
     * Legt ein neues Fach an.
     *
     * @param request Anfrage mit dem Namen des Fachs; Leerzeichen am Anfang und Ende werden entfernt
     * @return das gespeicherte Fach
     * @throws ResponseStatusException mit Status 409, wenn ein Fach mit diesem Namen bereits existiert
     */
    public SubjectResponse create(CreateSubjectRequest request) {
        String name = request.name().trim();
        if (repository.existsByNameIgnoreCase(name)) {
            throw new ResponseStatusException(HttpStatus.CONFLICT, "Subject already exists: " + name);
        }
        return SubjectResponse.from(repository.save(new Subject(name)));
    }

    /**
     * Liefert alle Faecher.
     *
     * @return Liste aller Faecher, leer wenn keine vorhanden sind
     */
    public List<SubjectResponse> findAll() {
        return repository.findAll().stream().map(SubjectResponse::from).toList();
    }

    /**
     * Aendert den Namen eines bestehenden Fachs.
     *
     * @param id      ID des Fachs
     * @param request Anfrage mit dem neuen Namen; Leerzeichen am Anfang und Ende werden entfernt
     * @return das geaenderte Fach
     * @throws ResponseStatusException mit Status 404, wenn die ID nicht existiert, oder
     *                                 mit Status 409, wenn ein anderes Fach bereits diesen Namen hat
     */
    @Transactional
    public SubjectResponse update(Long id, CreateSubjectRequest request) {
        Subject subject = repository.findById(id)
                .orElseThrow(() -> new ResponseStatusException(HttpStatus.NOT_FOUND, "Subject not found: " + id));
        String name = request.name().trim();
        if (repository.existsByNameIgnoreCaseAndIdNot(name, id)) {
            throw new ResponseStatusException(HttpStatus.CONFLICT, "Subject already exists: " + name);
        }
        subject.setName(name);
        return SubjectResponse.from(repository.save(subject));
    }

    /**
     * Loescht ein Fach.
     *
     * @param id ID des Fachs
     * @throws ResponseStatusException mit Status 404, wenn die ID nicht existiert
     */
    public void delete(Long id) {
        if (!repository.existsById(id)) {
            throw new ResponseStatusException(HttpStatus.NOT_FOUND, "Subject not found: " + id);
        }
        repository.deleteById(id);
    }
}
