package fr.prixpierre.api.groupe;

import java.util.List;

import org.springframework.http.HttpStatus;
import org.springframework.transaction.annotation.Transactional;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.PathVariable;
import org.springframework.web.bind.annotation.PutMapping;
import org.springframework.web.bind.annotation.RequestBody;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RestController;
import org.springframework.web.server.ResponseStatusException;

@RestController
@RequestMapping("/groupes")
public class GroupeController {

    private final GroupeRepository repository;

    public GroupeController(GroupeRepository repository) {
        this.repository = repository;
    }

    @GetMapping("/{id}")
    public Groupe detail(@PathVariable String id) {
        var nom = repository.nom(id)
                .orElseThrow(() -> new ResponseStatusException(HttpStatus.NOT_FOUND, "Groupe introuvable : " + id));
        return new Groupe(id, nom, repository.agences(id), repository.attributions(id));
    }

    /** Alertes de toutes les agences du groupe, pour la direction du groupe ou la tête de réseau. */
    @GetMapping("/{id}/alertes")
    public List<AlerteDuGroupe> alertes(@PathVariable String id) {
        detail(id);
        return repository.alertes(id);
    }

    /**
     * Attribue un code postal à une agence du groupe. Les critères des autres agences du groupe sur ce code postal
     * lui sont transférés, pour qu'une seule agence continue à recevoir les alertes du secteur.
     */
    @PutMapping("/{id}/secteurs/{codePostal}")
    @Transactional
    public Groupe attribuer(@PathVariable String id, @PathVariable String codePostal,
            @RequestBody Attribution attribution) {
        var groupe = detail(id);
        if (!codePostal.matches("\\d{5}")) {
            throw new ResponseStatusException(HttpStatus.BAD_REQUEST, "codePostal doit comporter 5 chiffres");
        }
        if (attribution.idAgence() == null
                || groupe.agences().stream().noneMatch(a -> a.id().equals(attribution.idAgence()))) {
            throw new ResponseStatusException(HttpStatus.BAD_REQUEST,
                    "L'agence " + attribution.idAgence() + " n'appartient pas au groupe " + id);
        }
        repository.attribuer(id, codePostal, attribution.idAgence());
        repository.transfererCriteres(id, codePostal, attribution.idAgence());
        return detail(id);
    }
}
