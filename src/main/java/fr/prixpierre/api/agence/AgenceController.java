package fr.prixpierre.api.agence;

import java.util.List;
import java.util.Objects;
import java.util.Set;

import org.springframework.http.HttpStatus;
import org.springframework.transaction.annotation.Transactional;
import org.springframework.web.bind.annotation.DeleteMapping;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.PathVariable;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.PutMapping;
import org.springframework.web.bind.annotation.RequestBody;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.ResponseStatus;
import org.springframework.web.bind.annotation.RestController;
import org.springframework.web.server.ResponseStatusException;

import fr.prixpierre.api.groupe.GroupeRepository;

@RestController
@RequestMapping("/agences")
public class AgenceController {

    private static final Set<String> TYPES_BIEN = Set.of("appartement", "maison");
    private static final Set<String> MODES_ENVOI = Set.of(Agence.IMMEDIAT, Agence.QUOTIDIEN);

    private final AgenceRepository repository;
    private final GroupeRepository groupes;

    public AgenceController(AgenceRepository repository, GroupeRepository groupes) {
        this.repository = repository;
        this.groupes = groupes;
    }

    @GetMapping
    public List<Agence> lister() {
        return repository.findAll();
    }

    @GetMapping("/{id}")
    public Agence detail(@PathVariable String id) {
        return repository.findById(id)
                .orElseThrow(() -> new ResponseStatusException(HttpStatus.NOT_FOUND, "Agence introuvable : " + id));
    }

    @PutMapping("/{id}/preferences")
    public Agence modifierPreferences(@PathVariable String id, @RequestBody Preferences preferences) {
        detail(id);
        if (preferences.modeEnvoi() == null || !MODES_ENVOI.contains(preferences.modeEnvoi())) {
            throw new ResponseStatusException(HttpStatus.BAD_REQUEST, "modeEnvoi doit valoir immediat ou quotidien");
        }
        repository.modifierModeEnvoi(id, preferences.modeEnvoi());
        return detail(id);
    }

    @GetMapping("/{id}/criteres")
    public List<CritereAlerte> criteres(@PathVariable String id) {
        detail(id);
        return repository.criteres(id);
    }

    /**
     * Ajoute un critère. Dans un groupe, un code postal n'appartient qu'à une agence : le premier critère d'une
     * agence sur un code postal libre le lui attribue, et un code postal attribué à une autre agence est refusé (409).
     */
    @PostMapping("/{id}/criteres")
    @ResponseStatus(HttpStatus.CREATED)
    @Transactional
    public CritereAlerte ajouterCritere(@PathVariable String id, @RequestBody CritereAlerte critere) {
        var agence = detail(id);
        valider(critere);
        var typeBien = critere.typeBien() == null || critere.typeBien().isBlank() ? null : critere.typeBien();
        var nouveau = new CritereAlerte(null, critere.codePostal(), typeBien,
                critere.surfaceMin(), critere.surfaceMax(), critere.prixMax());
        if (repository.criteres(id).stream().anyMatch(c -> memesFiltres(c, nouveau))) {
            throw new ResponseStatusException(HttpStatus.CONFLICT, "Ce critère existe déjà");
        }
        if (agence.groupeId() != null) {
            var attribution = groupes.attribution(agence.groupeId(), nouveau.codePostal());
            if (attribution.isPresent() && !attribution.get().idAgence().equals(id)) {
                throw new ResponseStatusException(HttpStatus.CONFLICT, "Le code postal " + nouveau.codePostal()
                        + " est attribué à " + attribution.get().nomAgence() + " dans votre groupe");
            }
            if (attribution.isEmpty()) {
                groupes.attribuer(agence.groupeId(), nouveau.codePostal(), id);
            }
        }
        return repository.ajouterCritere(id, nouveau);
    }

    @DeleteMapping("/{id}/criteres/{idCritere}")
    @ResponseStatus(HttpStatus.NO_CONTENT)
    @Transactional
    public void supprimerCritere(@PathVariable String id, @PathVariable long idCritere) {
        var agence = detail(id);
        var critere = repository.criteres(id).stream().filter(c -> c.id() == idCritere).findFirst()
                .orElseThrow(() -> new ResponseStatusException(HttpStatus.NOT_FOUND, "Critère introuvable : " + idCritere));
        repository.supprimerCritere(id, idCritere);
        if (agence.groupeId() != null) {
            groupes.libererSiInutilise(agence.groupeId(), critere.codePostal(), id);
        }
    }

    private static boolean memesFiltres(CritereAlerte a, CritereAlerte b) {
        return Objects.equals(a.codePostal(), b.codePostal())
                && Objects.equals(a.typeBien(), b.typeBien())
                && Objects.equals(a.surfaceMin(), b.surfaceMin())
                && Objects.equals(a.surfaceMax(), b.surfaceMax())
                && Objects.equals(a.prixMax(), b.prixMax());
    }

    private static void valider(CritereAlerte critere) {
        if (critere.codePostal() == null || !critere.codePostal().matches("\\d{5}")) {
            throw requeteInvalide("codePostal doit comporter 5 chiffres");
        }
        if (critere.typeBien() != null && !critere.typeBien().isBlank() && !TYPES_BIEN.contains(critere.typeBien())) {
            throw requeteInvalide("typeBien doit valoir appartement ou maison");
        }
        if ((critere.surfaceMin() != null && critere.surfaceMin() < 0)
                || (critere.surfaceMax() != null && critere.surfaceMax() < 0)) {
            throw requeteInvalide("les surfaces doivent être positives");
        }
        if (critere.surfaceMin() != null && critere.surfaceMax() != null && critere.surfaceMin() > critere.surfaceMax()) {
            throw requeteInvalide("surfaceMin doit être inférieure ou égale à surfaceMax");
        }
        if (critere.prixMax() != null && critere.prixMax() <= 0) {
            throw requeteInvalide("prixMax doit être positif");
        }
    }

    private static ResponseStatusException requeteInvalide(String message) {
        return new ResponseStatusException(HttpStatus.BAD_REQUEST, message);
    }
}
