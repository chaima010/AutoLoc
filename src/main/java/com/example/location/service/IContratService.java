package com.example.location.service;

import com.example.location.entity.Contrat;
import com.example.location.entity.Paiement;
import java.util.List;

public interface IContratService {

    Contrat create(Contrat contrat);

    Contrat findById(Long id);

    List<Contrat> findAll();

    Contrat update(Long id, Contrat contrat);

    void deleteById(Long id);

    Contrat creerContrat(Long reservationId, Contrat contrat);

    Contrat ajouterPaiement(Long contratId, Paiement paiement);

    Contrat retirerPaiement(Long contratId, Long paiementId);
}

