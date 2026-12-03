package fr.prixpierre.api.annonce;

import java.util.List;

import org.springframework.http.HttpStatus;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.PathVariable;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RequestParam;
import org.springframework.web.bind.annotation.RestController;
import org.springframework.web.server.ResponseStatusException;

@RestController
@RequestMapping("/annonces")
public class AnnonceController {

    private final AnnonceRepository repository;
    private final HistoriquePrixRepository historiqueRepository;

    public AnnonceController(AnnonceRepository repository, HistoriquePrixRepository historiqueRepository) {
        this.repository = repository;
        this.historiqueRepository = historiqueRepository;
    }

    @GetMapping
    public List<Annonce> lister(@RequestParam(required = false) String ville) {
        return repository.findAll(ville);
    }

    @GetMapping("/{id}")
    public Annonce detail(@PathVariable String id) {
        return repository.findById(id)
                .orElseThrow(() -> new ResponseStatusException(HttpStatus.NOT_FOUND, "Annonce introuvable : " + id));
    }

    @GetMapping("/{id}/historique")
    public List<HistoriquePrix> historique(@PathVariable String id) {
        detail(id);
        return historiqueRepository.findByAnnonce(id);
    }
}
