package com.example.location.service;

import com.example.location.entity.Contrat;
import com.example.location.entity.Paiement;
import com.example.location.entity.Reservation;
import com.example.location.exception.ConflictException;
import com.example.location.exception.ResourceNotFoundException;
import com.example.location.repository.IContratRepository;
import com.example.location.repository.IPaiementRepository;
import com.example.location.repository.IReservationRepository;
import lombok.RequiredArgsConstructor;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import java.math.BigDecimal;
import java.util.ArrayList;
import java.util.List;

@Service
@RequiredArgsConstructor
public class ContratServiceImpl implements IContratService {

    private final IContratRepository contratRepository;
    private final IReservationRepository reservationRepository;
    private final IPaiementRepository paiementRepository;

    @Override
    @Transactional
    public Contrat create(Contrat contrat) {
        if (contrat.getIdContrat() != null) {
            throw new IllegalArgumentException("Un nouveau contrat ne doit pas avoir d'identifiant");
        }
        validerContrat(contrat);
        synchroniserPaiements(contrat);
        return contratRepository.save(contrat);
    }

    @Override
    @Transactional(readOnly = true)
    public Contrat findById(Long id) {
        return contratRepository.findById(id)
                .orElseThrow(() -> new ResourceNotFoundException("Contrat", id));
    }

    @Override
    @Transactional(readOnly = true)
    public List<Contrat> findAll() {
        return contratRepository.findAll();
    }

    @Override
    @Transactional
    public Contrat update(Long id, Contrat contrat) {
        Contrat existant = findById(id);
        validerContrat(contrat);
        existant.setMontantTotal(contrat.getMontantTotal());
        existant.setDateSignature(contrat.getDateSignature());
        existant.setValide(contrat.isValide());
        if (contrat.getReservation() != null) {
            existant.setReservation(contrat.getReservation());
        }
        return contratRepository.save(existant);
    }

    @Override
    @Transactional
    public void deleteById(Long id) {
        Contrat contrat = findById(id);
        if (contrat.getReservation() != null) {
            contrat.getReservation().dissocierContrat();
        }
        contratRepository.delete(contrat);
    }

    @Override
    @Transactional
    public Contrat creerContrat(Long reservationId, Contrat contrat) {
        if (contrat.getIdContrat() != null) {
            throw new IllegalArgumentException("Un nouveau contrat ne doit pas avoir d'identifiant");
        }
        validerContrat(contrat);

        Reservation reservation = reservationRepository.findById(reservationId)
                .orElseThrow(() -> new ResourceNotFoundException("Reservation", reservationId));

        if (reservation.getContrat() != null) {
            throw new ConflictException("La réservation " + reservationId + " possède déjà un contrat");
        }

        reservation.associerContrat(contrat);
        synchroniserPaiements(contrat);
        return contratRepository.save(contrat);
    }

    @Override
    @Transactional
    public Contrat ajouterPaiement(Long contratId, Paiement paiement) {
        if (paiement.getIdPaiement() != null) {
            throw new IllegalArgumentException("Un nouveau paiement ne doit pas avoir d'identifiant");
        }
        validerPaiement(paiement);

        Contrat contrat = findById(contratId);
        contrat.addPaiement(paiement);
        return contratRepository.save(contrat);
    }

    @Override
    @Transactional
    public Contrat retirerPaiement(Long contratId, Long paiementId) {
        Contrat contrat = findById(contratId);
        Paiement paiement = paiementRepository.findById(paiementId)
                .orElseThrow(() -> new ResourceNotFoundException("Paiement", paiementId));

        if (paiement.getContrat() == null || !paiement.getContrat().getIdContrat().equals(contratId)) {
            throw new ConflictException("Le paiement " + paiementId + " n'appartient pas au contrat " + contratId);
        }

        contrat.removePaiement(paiement);
        return contrat;
    }

    private void synchroniserPaiements(Contrat contrat) {
        if (contrat.getPaiements() == null || contrat.getPaiements().isEmpty()) {
            return;
        }
        List<Paiement> paiementsRecus = new ArrayList<>(contrat.getPaiements());
        contrat.getPaiements().clear();
        for (Paiement paiement : paiementsRecus) {
            if (paiement.getIdPaiement() != null) {
                throw new IllegalArgumentException("Un nouveau paiement ne doit pas avoir d'identifiant");
            }
            validerPaiement(paiement);
            contrat.addPaiement(paiement);
        }
    }

    private void validerContrat(Contrat contrat) {
        if (contrat.getMontantTotal() != null && contrat.getMontantTotal().compareTo(BigDecimal.ZERO) < 0) {
            throw new IllegalArgumentException("Le montant total d'un contrat ne peut pas être négatif");
        }
    }

    private void validerPaiement(Paiement paiement) {
        if (paiement.getMontant() == null || paiement.getMontant().compareTo(BigDecimal.ZERO) <= 0) {
            throw new IllegalArgumentException("Le montant d'un paiement doit être strictement positif");
        }
    }
}

