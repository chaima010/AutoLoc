package com.example.location;

import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.test.context.SpringBootTest;
import org.springframework.http.MediaType;
import org.springframework.test.annotation.DirtiesContext;
import org.springframework.test.web.servlet.MockMvc;
import org.springframework.test.web.servlet.setup.MockMvcBuilders;
import org.springframework.web.context.WebApplicationContext;

import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.get;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.post;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.content;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.jsonPath;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.status;

@SpringBootTest
@DirtiesContext(classMode = DirtiesContext.ClassMode.AFTER_EACH_TEST_METHOD)
class TpVehiculeIntegrationTest {

    @Autowired
    private WebApplicationContext webApplicationContext;

    private MockMvc mockMvc;

    @BeforeEach
    void setUp() {
        mockMvc = MockMvcBuilders.webAppContextSetup(webApplicationContext).build();
    }

    private void seedData() throws Exception {
        mockMvc.perform(post("/agences")
                        .contentType(MediaType.APPLICATION_JSON)
                        .content("""
                                { "nom": "Agence Tunis", "ville": "Tunis", "adresse": "Av Bourguiba", "telephone": "71000001" }
                                """))
                .andExpect(status().isCreated());

        mockMvc.perform(post("/agences")
                        .contentType(MediaType.APPLICATION_JSON)
                        .content("""
                                { "nom": "Agence Sousse", "ville": "Sousse", "adresse": "Corniche", "telephone": "73000002" }
                                """))
                .andExpect(status().isCreated());

        mockMvc.perform(post("/equipements")
                        .contentType(MediaType.APPLICATION_JSON)
                        .content("""
                                { "libelle": "GPS" }
                                """))
                .andExpect(status().isCreated());

        mockMvc.perform(post("/equipements")
                        .contentType(MediaType.APPLICATION_JSON)
                        .content("""
                                { "libelle": "Climatisation" }
                                """))
                .andExpect(status().isCreated());

        mockMvc.perform(post("/vehicules")
                        .contentType(MediaType.APPLICATION_JSON)
                        .content("""
                                {
                                  "immatriculation": "120TU1001",
                                  "marque": "Renault",
                                  "modele": "Clio 5",
                                  "categorie": "CITADINE",
                                  "tarifJournalier": 90.00,
                                  "agenceId": 1
                                }
                                """))
                .andExpect(status().isCreated());

        mockMvc.perform(post("/vehicules")
                        .contentType(MediaType.APPLICATION_JSON)
                        .content("""
                                {
                                  "immatriculation": "121TU2002",
                                  "marque": "Peugeot",
                                  "modele": "208",
                                  "categorie": "CITADINE",
                                  "tarifJournalier": 80.00,
                                  "agenceId": 1
                                }
                                """))
                .andExpect(status().isCreated());

        mockMvc.perform(post("/vehicules")
                        .contentType(MediaType.APPLICATION_JSON)
                        .content("""
                                {
                                  "immatriculation": "122TU3003",
                                  "marque": "Toyota",
                                  "modele": "RAV4",
                                  "categorie": "SUV",
                                  "tarifJournalier": 180.00,
                                  "agenceId": 2
                                }
                                """))
                .andExpect(status().isCreated());

        mockMvc.perform(post("/vehicules/1/equipements/1")).andExpect(status().isOk());
        mockMvc.perform(post("/vehicules/1/equipements/2")).andExpect(status().isOk());

        mockMvc.perform(post("/clients")
                        .contentType(MediaType.APPLICATION_JSON)
                        .content("""
                                { "nom": "Trabelsi", "prenom": "Amira", "email": "amira@example.com", "telephone": "22111222", "numPermis": "P1" }
                                """))
                .andExpect(status().isCreated());

        mockMvc.perform(post("/reservations")
                        .contentType(MediaType.APPLICATION_JSON)
                        .content("""
                                { "dateDebut": "2026-05-01", "dateFin": "2026-05-05", "statut": "CONFIRMEE", "client": { "idClient": 1 }, "vehicule": { "idVehicule": 1 } }
                                """))
                .andExpect(status().isCreated());

        mockMvc.perform(post("/maintenances")
                        .contentType(MediaType.APPLICATION_JSON)
                        .content("""
                                { "dateDebut": "2026-06-10", "dateFin": "2026-06-15", "description": "Vidange", "vehicule": { "idVehicule": 2 } }
                                """))
                .andExpect(status().isCreated());
    }

    @Test
    void testDtosEtMapper() throws Exception {
        seedData();

        // GET /vehicules/{id} -> VehiculeResponseDTO avec agenceNom et equipements
        mockMvc.perform(get("/vehicules/1"))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.id").value(1))
                .andExpect(jsonPath("$.immatriculation").value("120TU1001"))
                .andExpect(jsonPath("$.statut").value("DISPONIBLE"))
                .andExpect(jsonPath("$.agenceNom").value("Agence Tunis"))
                .andExpect(jsonPath("$.equipements.length()").value(2))
                .andExpect(jsonPath("$.agence").doesNotExist())
                .andExpect(jsonPath("$.reservations").doesNotExist());

        // GET /vehicules -> List<VehiculeResumeDTO>
        mockMvc.perform(get("/vehicules"))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.length()").value(3))
                .andExpect(jsonPath("$[0].agenceNom").doesNotExist());

        // POST /vehicules avec agence inexistante -> 404
        mockMvc.perform(post("/vehicules")
                        .contentType(MediaType.APPLICATION_JSON)
                        .content("""
                                {
                                  "immatriculation": "123TU4004",
                                  "marque": "Dacia",
                                  "modele": "Sandero",
                                  "categorie": "CITADINE",
                                  "tarifJournalier": 70.00,
                                  "agenceId": 999
                                }
                                """))
                .andExpect(status().isNotFound());
    }

    @Test
    void testBeanValidationEtDoublonImmatriculation() throws Exception {
        seedData();

        // Immatriculation vide -> 400
        mockMvc.perform(post("/vehicules")
                        .contentType(MediaType.APPLICATION_JSON)
                        .content("""
                                {
                                  "immatriculation": "",
                                  "marque": "Renault",
                                  "modele": "Clio",
                                  "categorie": "CITADINE",
                                  "tarifJournalier": 90.00,
                                  "agenceId": 1
                                }
                                """))
                .andExpect(status().isBadRequest())
                .andExpect(jsonPath("$.immatriculation").exists());

        // Immatriculation au mauvais format -> 400
        mockMvc.perform(post("/vehicules")
                        .contentType(MediaType.APPLICATION_JSON)
                        .content("""
                                {
                                  "immatriculation": "INVALID",
                                  "marque": "Renault",
                                  "modele": "Clio",
                                  "categorie": "CITADINE",
                                  "tarifJournalier": 90.00,
                                  "agenceId": 1
                                }
                                """))
                .andExpect(status().isBadRequest())
                .andExpect(jsonPath("$.immatriculation").exists());

        // Tarif négatif et catégorie absente -> 400 avec 2 erreurs
        mockMvc.perform(post("/vehicules")
                        .contentType(MediaType.APPLICATION_JSON)
                        .content("""
                                {
                                  "immatriculation": "125TU5005",
                                  "marque": "Renault",
                                  "modele": "Clio",
                                  "tarifJournalier": -10.00,
                                  "agenceId": 1
                                }
                                """))
                .andExpect(status().isBadRequest())
                .andExpect(jsonPath("$.tarifJournalier").exists())
                .andExpect(jsonPath("$.categorie").exists());

        // agenceId absent -> 400
        mockMvc.perform(post("/vehicules")
                        .contentType(MediaType.APPLICATION_JSON)
                        .content("""
                                {
                                  "immatriculation": "125TU5005",
                                  "marque": "Renault",
                                  "modele": "Clio",
                                  "categorie": "CITADINE",
                                  "tarifJournalier": 90.00
                                }
                                """))
                .andExpect(status().isBadRequest())
                .andExpect(jsonPath("$.agenceId").exists());

        // K6 : doublon d'immatriculation -> 409 Conflict
        mockMvc.perform(post("/vehicules")
                        .contentType(MediaType.APPLICATION_JSON)
                        .content("""
                                {
                                  "immatriculation": "120TU1001",
                                  "marque": "Renault",
                                  "modele": "Clio",
                                  "categorie": "CITADINE",
                                  "tarifJournalier": 90.00,
                                  "agenceId": 1
                                }
                                """))
                .andExpect(status().isConflict());
    }

    @Test
    void testKeywordsEtJointuresJpql() throws Exception {
        seedData();

        // K1..K10
        mockMvc.perform(get("/vehicules/recherche/marque/Renault"))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.length()").value(1));

        mockMvc.perform(get("/vehicules/recherche/categorie/CITADINE/statut/DISPONIBLE"))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.length()").value(2));

        mockMvc.perform(get("/vehicules/recherche/tarif/75/100"))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.length()").value(2))
                .andExpect(jsonPath("$[0].immatriculation").value("121TU2002"));

        mockMvc.perform(get("/vehicules/recherche/modele/clio"))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.length()").value(1));

        mockMvc.perform(get("/vehicules/recherche/categories/CITADINE,SUV"))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.length()").value(3));

        mockMvc.perform(get("/vehicules/recherche/existe/120TU1001"))
                .andExpect(status().isOk())
                .andExpect(content().string("true"));

        mockMvc.perform(get("/vehicules/recherche/statut/DISPONIBLE/count"))
                .andExpect(status().isOk())
                .andExpect(content().string("3"));

        mockMvc.perform(get("/vehicules/recherche/top3-moins-chers"))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.length()").value(3))
                .andExpect(jsonPath("$[0].immatriculation").value("121TU2002"));

        mockMvc.perform(get("/vehicules/recherche/agence/1"))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.length()").value(2));

        mockMvc.perform(get("/vehicules/recherche/sans-agence"))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.length()").value(0));

        // J1..J8
        mockMvc.perform(get("/vehicules/ville/Tunis"))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.length()").value(2));

        mockMvc.perform(get("/vehicules/equipement/GPS"))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.length()").value(1));

        mockMvc.perform(get("/vehicules/equipements/min/2"))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.length()").value(1));

        mockMvc.perform(get("/vehicules/client/1"))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.length()").value(1));

        mockMvc.perform(get("/vehicules/jamais-reserves"))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.length()").value(2));

        mockMvc.perform(get("/vehicules/maintenance/2026-06-12"))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.length()").value(1))
                .andExpect(jsonPath("$[0].immatriculation").value("121TU2002"));

        mockMvc.perform(get("/vehicules/stats/par-agence"))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.length()").value(2));
    }
}
