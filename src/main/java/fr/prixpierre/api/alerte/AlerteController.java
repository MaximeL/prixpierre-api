package fr.prixpierre.api.alerte;

import java.time.Clock;
import java.time.LocalDateTime;
import java.util.List;

import org.springframework.http.HttpStatus;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.PathVariable;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.RequestParam;
import org.springframework.web.bind.annotation.ResponseStatus;
import org.springframework.web.bind.annotation.RestController;
import org.springframework.web.server.ResponseStatusException;

import fr.prixpierre.api.agence.AgenceRepository;

@RestController
public class AlerteController {

    private final AlerteRepository repository;
    private final AlerteService service;
    private final AgenceRepository agences;
    private final Clock horloge;

    public AlerteController(AlerteRepository repository, AlerteService service, AgenceRepository agences, Clock horloge) {
        this.repository = repository;
        this.service = service;
        this.agences = agences;
        this.horloge = horloge;
    }

    @GetMapping("/agences/{idAgence}/alertes")
    public List<Alerte> lister(@PathVariable String idAgence, @RequestParam(defaultValue = "false") boolean nonLues) {
        verifierAgence(idAgence);
        return repository.lister(idAgence, nonLues);
    }

    @PostMapping("/agences/{idAgence}/alertes/{idAlerte}/ouverture")
    @ResponseStatus(HttpStatus.NO_CONTENT)
    public void ouvrir(@PathVariable String idAgence, @PathVariable long idAlerte) {
        verifierAgence(idAgence);
        if (!repository.ouvrir(idAgence, idAlerte, LocalDateTime.now(horloge))) {
            throw new ResponseStatusException(HttpStatus.NOT_FOUND, "Alerte introuvable : " + idAlerte);
        }
    }

    /** Lance la génération sans attendre la tâche planifiée (démo, tests). */
    @PostMapping("/alertes/generer")
    public ResultatGeneration generer() {
        return service.generer();
    }

    /** Envoie les récapitulatifs sans attendre l'heure planifiée (démo, tests). */
    @PostMapping("/alertes/recapitulatif")
    public ResultatGeneration envoyerRecapitulatifs() {
        return service.envoyerRecapitulatifs();
    }

    private void verifierAgence(String idAgence) {
        if (agences.findById(idAgence).isEmpty()) {
            throw new ResponseStatusException(HttpStatus.NOT_FOUND, "Agence introuvable : " + idAgence);
        }
    }
}
