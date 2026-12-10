package com.example.location.service;

import com.example.location.entity.Agence;
import com.example.location.entity.Employe;
import com.example.location.exception.ConflictException;
import com.example.location.exception.ResourceNotFoundException;
import com.example.location.repository.IAgenceRepository;
import com.example.location.repository.IEmployeRepository;
import lombok.RequiredArgsConstructor;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import java.util.List;

@Service
@RequiredArgsConstructor
public class AgenceServiceImpl implements IAgenceService {

    private final IAgenceRepository agenceRepository;
    private final IEmployeRepository employeRepository;

    @Override
    @Transactional
    public Agence create(Agence agence) {
        if (agence.getIdAgence() != null) {
            throw new IllegalArgumentException("Une nouvelle agence ne doit pas avoir d'identifiant");
        }
        validerAgence(agence);
        return agenceRepository.save(agence);
    }

    @Override
    @Transactional(readOnly = true)
    public Agence findById(Long id) {
        return agenceRepository.findById(id)
                .orElseThrow(() -> new ResourceNotFoundException("Agence", id));
    }

    @Override
    @Transactional(readOnly = true)
    public List<Agence> findAll() {
        return agenceRepository.findAll();
    }

    @Override
    @Transactional
    public Agence update(Long id, Agence agence) {
        validerAgence(agence);
        Agence existant = findById(id);
        existant.setNom(agence.getNom());
        existant.setVille(agence.getVille());
        existant.setAdresse(agence.getAdresse());
        existant.setTelephone(agence.getTelephone());
        return agenceRepository.save(existant);
    }

    @Override
    @Transactional
    public void deleteById(Long id) {
        if (!agenceRepository.existsById(id)) {
            throw new ResourceNotFoundException("Agence", id);
        }
        agenceRepository.deleteById(id);
    }

    @Override
    @Transactional
    public Agence affecterEmploye(Long agenceId, Long employeId) {
        Agence agence = findById(agenceId);
        Employe employe = employeRepository.findById(employeId)
                .orElseThrow(() -> new ResourceNotFoundException("Employe", employeId));

        if (employe.getAgence() != null) {
            if (employe.getAgence().getIdAgence().equals(agenceId)) {
                throw new ConflictException("L'employé " + employeId + " est déjà affecté à l'agence " + agenceId);
            }
            throw new ConflictException("L'employé " + employeId + " est déjà affecté à une autre agence");
        }

        agence.addEmploye(employe);
        return agence;
    }

    @Override
    @Transactional
    public Agence desaffecterEmploye(Long agenceId, Long employeId) {
        Agence agence = findById(agenceId);
        Employe employe = employeRepository.findById(employeId)
                .orElseThrow(() -> new ResourceNotFoundException("Employe", employeId));

        if (employe.getAgence() == null || !employe.getAgence().getIdAgence().equals(agenceId)) {
            throw new ConflictException("L'employé " + employeId + " n'est pas affecté à l'agence " + agenceId);
        }

        agence.removeEmploye(employe);
        return agence;
    }

    private void validerAgence(Agence agence) {
        if (agence.getNom() == null || agence.getNom().trim().isEmpty()) {
            throw new IllegalArgumentException("Le nom de l'agence est obligatoire");
        }
    }
}

