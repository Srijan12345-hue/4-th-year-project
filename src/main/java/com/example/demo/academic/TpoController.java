package com.example.demo.academic;

import com.example.demo.security.CurrentUser;
import org.springframework.http.ResponseEntity;
import org.springframework.security.access.prepost.PreAuthorize;
import org.springframework.web.bind.annotation.*;

import java.time.LocalDateTime;
import java.util.List;

@RestController
@RequestMapping("/api/tpo")
public class TpoController {

    private final TpoRepository tpoRepository;

    public TpoController(TpoRepository tpoRepository) {
        this.tpoRepository = tpoRepository;
    }

    @GetMapping
    public List<Tpo> getAllTpo() {
        return tpoRepository.findAllByOrderByName();
    }

    @GetMapping("/{id}")
    public Tpo getTpoById(@PathVariable Long id) {
        return tpoRepository.findById(id)
                .orElseThrow(() -> new RuntimeException("TPO not found with id: " + id));
    }

    @PostMapping
    @PreAuthorize("hasAnyRole('ADMIN')")
    public Tpo createTpo(@RequestBody Tpo tpo) {
        tpo.setActive(true);
        tpo.setCreatedAt(LocalDateTime.now());
        return tpoRepository.save(tpo);
    }

    @PutMapping("/{id}")
    @PreAuthorize("hasAnyRole('ADMIN')")
    public Tpo updateTpo(@PathVariable Long id, @RequestBody Tpo tpoDetails) {
        Tpo tpo = tpoRepository.findById(id)
                .orElseThrow(() -> new RuntimeException("TPO not found with id: " + id));
        tpo.setName(tpoDetails.getName());
        tpo.setCompany(tpoDetails.getCompany());
        tpo.setPosition(tpoDetails.getPosition());
        tpo.setActive(tpoDetails.isActive());
        tpo.setPlacementStatus(tpoDetails.getPlacementStatus());
        tpo.setContactEmail(tpoDetails.getContactEmail());
        return tpoRepository.save(tpo);
    }

    @DeleteMapping("/{id}")
    @PreAuthorize("hasAnyRole('ADMIN')")
    public ResponseEntity<Void> deleteTpo(@PathVariable Long id) {
        Tpo tpo = tpoRepository.findById(id)
                .orElseThrow(() -> new RuntimeException("TPO not found with id: " + id));
        tpoRepository.delete(tpo);
        return ResponseEntity.ok().build();
    }
}