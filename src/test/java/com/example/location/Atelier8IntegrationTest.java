package com.example.location;

import com.example.location.repository.IContratRepository;
import com.example.location.repository.IEmployeRepository;
import com.example.location.repository.IEquipementRepository;
import com.example.location.repository.IPaiementRepository;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.test.context.SpringBootTest;
import org.springframework.http.MediaType;
import org.springframework.test.annotation.DirtiesContext;
import org.springframework.test.web.servlet.MockMvc;
import org.springframework.test.web.servlet.setup.MockMvcBuilders;
import org.springframework.web.context.WebApplicationContext;

import static org.assertj.core.api.Assertions.assertThat;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.delete;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.get;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.post;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.jsonPath;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.status;

@SpringBootTest
@DirtiesContext(classMode = DirtiesContext.ClassMode.AFTER_EACH_TEST_METHOD)
class Atelier8IntegrationTest {

    @Autowired
    private WebApplicationContext webApplicationContext;

    @Autowired
    private IEmployeRepository employeRepository;

    @Autowired
    private IEquipementRepository equipementRepository;

    @Autowired
    private IContratRepository contratRepository;

    @Autowired
    private IPaiementRepository paiementRepository;

    private MockMvc mockMvc;

    @BeforeEach
    void setUp() {
        mockMvc = MockMvcBuilders.webAppContextSetup(webApplicationContext).build();
    }

    private void creerDonneesDeBase() throws Exception {
        mockMvc.perform(post("/agences")
                        .contentType(MediaType.APPLICATION_JSON)
                        .content("""
                                {
                                  "nom": "Agence Tunis Centre",
                                  "ville": "Tunis",
                                  "adresse": "Avenue Habib Bourguiba",
                                  "telephone": "71000001"
                                }
                                """))
                .andExpect(status().isCreated());

        mockMvc.perform(post("/employes")
                        .contentType(MediaType.APPLICATION_JSON)
                        .content("""
                                {
                                  "nom": "Ben Ali",
                                  "prenom": "Sami",
                                  "role": "AGENT"
                                }
                                """))
                .andExpect(status().isCreated());

        mockMvc.perform(post("/vehicules")
                        .contentType(MediaType.APPLICATION_JSON)
                        .content("""
                                {
                                  "immatriculation": "123-TN-4567",
                                  "marque": "Renault",
                                  "modele": "Clio",
                                  "categorie": "CITADINE",
                                  "tarifJournalier": 90.00,
                                  "statut": "DISPONIBLE"
                                }
                                """))
                .andExpect(status().isCreated());

        mockMvc.perform(post("/equipements")
                        .contentType(MediaType.APPLICATION_JSON)
                        .content("""
                                {
                                  "libelle": "GPS"
                                }
                                """))
                .andExpect(status().isCreated());

        mockMvc.perform(post("/clients")
                        .contentType(MediaType.APPLICATION_JSON)
                        .content("""
                                {
                                  "nom": "Trabelsi",
                                  "prenom": "Amira",
                                  "email": "amira@example.com",
                                  "telephone": "22111222",
                                  "numPermis": "PERM-001"
                                }
                                """))
                .andExpect(status().isCreated());

        mockMvc.perform(post("/reservations")
                        .contentType(MediaType.APPLICATION_JSON)
                        .content("""
                                {
                                  "dateDebut": "2026-05-01",
                                  "dateFin": "2026-05-05",
                                  "statut": "CONFIRMEE",
                                  "client": { "idClient": 1 },
                                  "vehicule": { "idVehicule": 1 }
                                }
                                """))
                .andExpect(status().isCreated());
    }

    @Test
    void scenarios1_2_3_agenceEmploye() throws Exception {
        creerDonneesDeBase();

        // Scénario 1 : Affecter un employé à une agence, puis lire l'agence et l'employé
        mockMvc.perform(post("/agences/1/employes/1"))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.employes[0].idEmploye").value(1));

        mockMvc.perform(get("/agences/1"))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.employes[0].nom").value("Ben Ali"));

        mockMvc.perform(get("/employes/1"))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.agence.idAgence").value(1));

        // Scénario 2 : Affecter deux fois le même employé à la même agence -> refus explicite (409)
        mockMvc.perform(post("/agences/1/employes/1"))
                .andExpect(status().isConflict());

        // Scénario 3 : Désaffecter l'employé, puis lire l'employé -> existe toujours, sans agence
        mockMvc.perform(delete("/agences/1/employes/1"))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.employes").isEmpty());

        mockMvc.perform(get("/employes/1"))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.agence").isEmpty());

        assertThat(employeRepository.existsById(1L)).isTrue();
    }

    @Test
    void scenario4_vehiculeEquipement() throws Exception {
        creerDonneesDeBase();

        // Scénario 4 : Affecter puis retirer un équipement à un véhicule
        System.out.println("=== SQL SCENARIO 4 : AFFECTATION EQUIPEMENT ===");
        mockMvc.perform(post("/vehicules/1/equipements/1"))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.equipements[0].libelle").value("GPS"));

        System.out.println("=== SQL SCENARIO 4 : DESAFFECTATION EQUIPEMENT ===");
        mockMvc.perform(delete("/vehicules/1/equipements/1"))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.equipements").isEmpty());

        // L'équipement est conservé en base
        assertThat(equipementRepository.existsById(1L)).isTrue();
    }

    @Test
    void scenarios5_6_7_8_contratEtPaiements() throws Exception {
        creerDonneesDeBase();

        // Scénario 5 : Créer un contrat avec trois paiements en un seul appel
        System.out.println("=== SQL SCENARIO 5 : CREATION CONTRAT + 3 PAIEMENTS ===");
        mockMvc.perform(post("/reservations/1/contrat")
                        .contentType(MediaType.APPLICATION_JSON)
                        .content("""
                                {
                                  "dateSignature": "2026-05-01",
                                  "montantTotal": 450.00,
                                  "valide": true,
                                  "paiements": [
                                    { "montant": 150.00, "datePaiement": "2026-05-01", "modePaiement": "CARTE" },
                                    { "montant": 150.00, "datePaiement": "2026-05-02", "modePaiement": "ESPECES" },
                                    { "montant": 150.00, "datePaiement": "2026-05-03", "modePaiement": "VIREMENT" }
                                  ]
                                }
                                """))
                .andExpect(status().isCreated())
                .andExpect(jsonPath("$.paiements.length()").value(3));

        assertThat(contratRepository.count()).isEqualTo(1);
        assertThat(paiementRepository.count()).isEqualTo(3);

        // Scénario 7 : Établir un second contrat pour la même réservation -> refus explicite (409)
        mockMvc.perform(post("/reservations/1/contrat")
                        .contentType(MediaType.APPLICATION_JSON)
                        .content("""
                                {
                                  "dateSignature": "2026-05-01",
                                  "montantTotal": 200.00,
                                  "valide": true
                                }
                                """))
                .andExpect(status().isConflict());

        // Scénario 6 : Retirer un paiement du contrat -> supprimé en base (orphanRemoval)
        System.out.println("=== SQL SCENARIO 6 : RETRAIT PAIEMENT (ORPHAN REMOVAL) ===");
        mockMvc.perform(delete("/contrats/1/paiements/1"))
                .andExpect(status().isNoContent());

        assertThat(paiementRepository.existsById(1L)).isFalse();
        assertThat(paiementRepository.count()).isEqualTo(2);

        // Ajouter un paiement supplémentaire pour vérifier ajouterPaiement
        mockMvc.perform(post("/contrats/1/paiements")
                        .contentType(MediaType.APPLICATION_JSON)
                        .content("""
                                {
                                  "montant": 50.00,
                                  "datePaiement": "2026-05-04",
                                  "modePaiement": "CARTE"
                                }
                                """))
                .andExpect(status().isCreated())
                .andExpect(jsonPath("$.paiements.length()").value(3));

        // Scénario 8 : Supprimer un contrat -> suppression des paiements puis du contrat
        System.out.println("=== SQL SCENARIO 8 : SUPPRESSION CONTRAT ===");
        mockMvc.perform(delete("/contrats/1"))
                .andExpect(status().isNoContent());

        assertThat(contratRepository.count()).isZero();
        assertThat(paiementRepository.count()).isZero();
    }

    @Test
    void scenario9_rollbackSurErreurPaiement() throws Exception {
        creerDonneesDeBase();

        // Scénario 9 : Erreur sur le 2e paiement (montant négatif) -> rollback complet
        System.out.println("=== SQL SCENARIO 9 : ROLLBACK COMPLET ===");
        mockMvc.perform(post("/reservations/1/contrat")
                        .contentType(MediaType.APPLICATION_JSON)
                        .content("""
                                {
                                  "dateSignature": "2026-05-01",
                                  "montantTotal": 300.00,
                                  "valide": true,
                                  "paiements": [
                                    { "montant": 150.00, "datePaiement": "2026-05-01", "modePaiement": "CARTE" },
                                    { "montant": -50.00, "datePaiement": "2026-05-02", "modePaiement": "ESPECES" }
                                  ]
                                }
                                """))
                .andExpect(status().isBadRequest());

        assertThat(contratRepository.count()).isZero();
        assertThat(paiementRepository.count()).isZero();
    }

    @Test
    void scenario10_identifiantInexistant() throws Exception {
        // Scénario 10 : Utiliser un identifiant inexistant -> 404 Not Found
        mockMvc.perform(post("/agences/999/employes/1"))
                .andExpect(status().isNotFound());

        mockMvc.perform(post("/vehicules/1/equipements/999"))
                .andExpect(status().isNotFound());

        mockMvc.perform(post("/reservations/999/contrat")
                        .contentType(MediaType.APPLICATION_JSON)
                        .content("""
                                {
                                  "dateSignature": "2026-05-01",
                                  "montantTotal": 100.00,
                                  "valide": true
                                }
                                """))
                .andExpect(status().isNotFound());
    }
}
