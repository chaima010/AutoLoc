package com.example.location.service;

import com.example.location.entity.Agence;
import java.util.List;

public interface IAgenceService {

    Agence create(Agence agence);

    Agence findById(Long id);

    List<Agence> findAll();

    Agence update(Long id, Agence agence);

    void deleteById(Long id);

    Agence affecterEmploye(Long agenceId, Long employeId);

    Agence desaffecterEmploye(Long agenceId, Long employeId);
}

