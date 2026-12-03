package fr.prixpierre.api.baisse;

import java.time.LocalDate;
import java.util.List;

import org.springframework.http.HttpStatus;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RequestParam;
import org.springframework.web.bind.annotation.RestController;
import org.springframework.web.server.ResponseStatusException;

@RestController
@RequestMapping("/baisses")
public class BaisseController {

    private final BaisseRepository repository;

    public BaisseController(BaisseRepository repository) {
        this.repository = repository;
    }

    @GetMapping
    public List<BaissePrix> lister(
            @RequestParam(required = false) String ville,
            @RequestParam(required = false) String codePostal,
            @RequestParam(required = false) String typeBien,
            @RequestParam(required = false) Double surfaceMin,
            @RequestParam(required = false) Double surfaceMax,
            @RequestParam(required = false) Integer prixMax,
            @RequestParam(required = false) LocalDate depuis) {
        if (surfaceMin != null && surfaceMax != null && surfaceMin > surfaceMax) {
            throw new ResponseStatusException(HttpStatus.BAD_REQUEST, "surfaceMin doit être inférieure ou égale à surfaceMax");
        }
        return repository.lister(new FiltreBaisses(
                vide(ville), vide(codePostal), vide(typeBien), surfaceMin, surfaceMax, prixMax, depuis));
    }

    @GetMapping("/secteurs")
    public List<StatistiqueSecteur> secteurs(@RequestParam(required = false) LocalDate depuis) {
        return repository.statistiquesParSecteur(depuis);
    }

    private static String vide(String valeur) {
        return valeur == null || valeur.isBlank() ? null : valeur;
    }
}
