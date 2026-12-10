# Atelier 8 — Gestion des relations : affectation, désaffectation et ajout en cascade

*Projet AutoLoc (`autoloc-api` / `com.example.location`)*

---

## 1. Tableau des relations traitées

| Entités (Parent / Enfant) | Type d'association | Côté propriétaire | `mappedBy` | `cascade` | `orphanRemoval` | Stratégie de chargement | Méthodes de synchronisation |
| :--- | :--- | :--- | :--- | :--- | :--- | :--- | :--- |
| `Agence` – `Employe` | `@OneToMany` / `@ManyToOne` | `Employe` (`@JoinColumn(name = "id_agence")`) | `"agence"` sur `Agence.employes` | Aucune | `false` | `LAZY` (côté `@OneToMany`), `EAGER` par défaut (côté `@ManyToOne`) | `Agence.addEmploye(Employe)`, `Agence.removeEmploye(Employe)` |
| `Vehicule` – `Equipement` | `@ManyToMany` | `Vehicule` (`@JoinTable(name = "vehicule_equipement")`) | `"equipements"` sur `Equipement.vehicules` | Aucune | `false` | `LAZY` des deux côtés | `Vehicule.addEquipement(Equipement)`, `Vehicule.removeEquipement(Equipement)` |
| `Reservation` – `Contrat` | `@OneToOne` bidirectionnel | `Contrat` (`@JoinColumn(name = "id_reservation", unique = true)`) | `"reservation"` sur `Reservation.contrat` | Aucune | `false` | `EAGER` par défaut (côté `@OneToOne`) | `Reservation.associerContrat(Contrat)`, `Reservation.dissocierContrat()` |
| `Contrat` – `Paiement` | `@OneToMany` / `@ManyToOne` (Composition) | `Paiement` (`@JoinColumn(name = "id_contrat")`) | `"contrat"` sur `Contrat.paiements` | `CascadeType.ALL` | `true` | `LAZY` (côté `@OneToMany`), `EAGER` par défaut (côté `@ManyToOne`) | `Contrat.addPaiement(Paiement)`, `Contrat.removePaiement(Paiement)` |

---

## 2. Résultats des dix scénarios (Validation Swagger UI & Tests d'intégration)

| N° | Scénario | Endpoint testé | Code HTTP | Résultat observé | Preuve / Capture |
| :--- | :--- | :--- | :--- | :--- | :--- |
| **1** | Affecter un employé à une agence, puis lire l'agence et l'employé | `POST /api/agences/1/employes/1`, `GET /api/agences/1`, `GET /api/employes/1` | `200 OK` | L'employé apparaît dans `agence.employes` et l'agence apparaît dans `employe.agence`. | [scenario-1-affecter-employe.png](swagger/scenario-1-affecter-employe.png) |
| **2** | Affecter deux fois le même employé à la même agence | `POST /api/agences/1/employes/1` (2e appel) | `409 Conflict` | Refus explicite (`ConflictException`), aucune duplication. | [scenario-2-double-affectation-409.png](swagger/scenario-2-double-affectation-409.png) |
| **3** | Désaffecter l'employé, puis lire l'employé | `DELETE /api/agences/1/employes/1`, `GET /api/employes/1` | `200 OK` | `agence.employes` est vide, `employe.agence` vaut `null`, l'employé existe toujours en base. | [scenario-3-desaffecter-employe.png](swagger/scenario-3-desaffecter-employe.png) |
| **4** | Affecter puis retirer un équipement à un véhicule | `POST /api/vehicules/1/equipements/1`, `DELETE /api/vehicules/1/equipements/1` | `200 OK` | Ligne insérée puis supprimée dans `vehicule_equipement` ; l'équipement est conservé en base. | [affecter](swagger/scenario-4-affecter-equipement.png) / [retirer](swagger/scenario-4-retirer-equipement.png) |
| **5** | Créer un contrat avec trois paiements en un seul appel | `POST /api/reservations/1/contrat` | `201 Created` | Un `INSERT` dans `contrat` suivi de trois `INSERT` dans `paiement` en une seule transaction. | [scenario-5-creer-contrat-3-paiements.png](swagger/scenario-5-creer-contrat-3-paiements.png) |
| **6** | Retirer un paiement du contrat | `DELETE /api/contrats/1/paiements/1` | `204 No Content` | Paiement dissocié et supprimé en base grâce à `orphanRemoval = true`. | [scenario-6-retirer-paiement-204.png](swagger/scenario-6-retirer-paiement-204.png) |
| **7** | Établir un second contrat pour la même réservation | `POST /api/reservations/1/contrat` (2e appel) | `409 Conflict` | Refus explicite (`ConflictException`) : un seul contrat par réservation. | [scenario-7-second-contrat-refuse-409.png](swagger/scenario-7-second-contrat-refuse-409.png) |
| **8** | Supprimer un contrat | `DELETE /api/contrats/2` | `204 No Content` | Suppression en cascade des paiements associés puis du contrat. | [scenario-8-supprimer-contrat-204.png](swagger/scenario-8-supprimer-contrat-204.png) |
| **9** | Provoquer une erreur au milieu d'une opération (paiement invalide `montant: -50.00`) | `POST /api/reservations/1/contrat` | `400 Bad Request` | Rollback complet : aucune ligne enregistrée ni dans `contrat` ni dans `paiement`. | [scenario-9-rollback-paiement-invalide-400.png](swagger/scenario-9-rollback-paiement-invalide-400.png) |
| **10** | Utiliser un identifiant inexistant | `DELETE /api/contrats/1` (inexistant), `POST /api/agences/999/employes/1` | `404 Not Found` | `ResourceNotFoundException` interceptée par `GlobalExceptionHandler`. | [scenario-10-identifiant-inexistant-404.png](swagger/scenario-10-identifiant-inexistant-404.png) |

---

## 3. Requêtes SQL observées et interprétation (Scénarios 4, 5, 6 et 9)

### Scénario 4 — Affectation puis retrait d'un équipement (`Vehicule` – `Equipement`)

**SQL observé lors de l'affectation (`POST /api/vehicules/1/equipements/1`) :**
```sql
select v1_0.id_vehicule, ... from vehicule v1_0 left join agence a1_0 on a1_0.id_agence=v1_0.id_agence where v1_0.id_vehicule=?
select e1_0.id_equipement,e1_0.libelle from equipement e1_0 where e1_0.id_equipement=?
select e1_0.id_vehicule,e1_1.id_equipement,e1_1.libelle from vehicule_equipement e1_0 join equipement e1_1 on e1_1.id_equipement=e1_0.id_equipement where e1_0.id_vehicule=?
insert into vehicule_equipement (id_vehicule,id_equipement) values (?,?)
```

**SQL observé lors du retrait (`DELETE /api/vehicules/1/equipements/1`) :**
```sql
select v1_0.id_vehicule, ... from vehicule v1_0 left join agence a1_0 on a1_0.id_agence=v1_0.id_agence where v1_0.id_vehicule=?
select e1_0.id_equipement,e1_0.libelle from equipement e1_0 where e1_0.id_equipement=?
select e1_0.id_vehicule,e1_1.id_equipement,e1_1.libelle from vehicule_equipement e1_0 join equipement e1_1 on e1_1.id_equipement=e1_0.id_equipement where e1_0.id_vehicule=?
delete from vehicule_equipement where id_vehicule=?
```
**Interprétation :** Seule la table de jointure `vehicule_equipement` est modifiée (`INSERT` puis `DELETE`). Aucun `DELETE FROM equipement` n'est émis : l'équipement reste intact en base de données.

### Scénario 5 — Création d'un contrat avec trois paiements en un seul appel

**SQL observé (`POST /api/reservations/1/contrat`) :**
```sql
select r1_0.id_reservation, ... from reservation r1_0 ... where r1_0.id_reservation=?
insert into contrat (date_signature,montant_total,id_reservation,valide,id_contrat) values (?,?,?,?,default)
insert into paiement (id_contrat,date_paiement,mode_paiement,montant,id_paiement) values (?,?,?,?,default)
insert into paiement (id_contrat,date_paiement,mode_paiement,montant,id_paiement) values (?,?,?,?,default)
insert into paiement (id_contrat,date_paiement,mode_paiement,montant,id_paiement) values (?,?,?,?,default)
```
**Interprétation :** Grâce à `cascade = CascadeType.ALL` sur `Contrat.paiements`, un seul appel à `contratRepository.save(contrat)` déclenche l'insertion du contrat puis des trois paiements liés dans la même transaction.

### Scénario 6 — Retrait d'un paiement du contrat (`orphanRemoval`)

**SQL observé (`DELETE /api/contrats/1/paiements/1`) :**
```sql
select c1_0.id_contrat, ... from contrat c1_0 ... where c1_0.id_contrat=?
select p1_0.id_paiement, ... from paiement p1_0 ... where p1_0.id_paiement=?
select p1_0.id_contrat,p1_0.id_paiement,p1_0.date_paiement,p1_0.mode_paiement,p1_0.montant from paiement p1_0 where p1_0.id_contrat=?
delete from paiement where id_paiement=?
```
**Interprétation :** La méthode `contrat.removePaiement(paiement)` retire le paiement de la collection `paiements` et met `paiement.contrat = null`. Au commit de la transaction, `orphanRemoval = true` indique à Hibernate de générer un `DELETE FROM paiement WHERE id_paiement=?`, sans qu'aucun paiement orphelin ne subsiste.

### Scénario 9 — Rollback complet sur paiement invalide

**SQL observé (`POST /api/reservations/1/contrat` avec un paiement à `-50.00`) :**
```sql
select r1_0.id_reservation, ... from reservation r1_0 ... where r1_0.id_reservation=?
```
**Interprétation :** Lors de la validation des paiements dans `creerContrat`, l'`IllegalArgumentException` levée sur le deuxième paiement interrompt la méthode `@Transactional`. Spring déclenche le rollback de la transaction : aucune requête `INSERT` n'est validée et les compteurs `contrat` et `paiement` restent à `0`.

---

## 4. Réponses aux questions

1. **Pourquoi synchroniser les deux côtés d'une relation bidirectionnelle ?**  
   Hibernate ne persiste en base que le côté propriétaire de la relation (celui qui porte `@JoinColumn` ou `@JoinTable`). Si l'on ne met à jour qu'un seul côté en mémoire (par exemple uniquement `agence.getEmployes().add(employe)` sans `employe.setAgence(agence)`), la clé étrangère n'est pas enregistrée en base ; inversement, ne modifier que le côté propriétaire laisse la collection en mémoire désynchronisée pendant la durée de la transaction et lors de la sérialisation JSON. Les méthodes utilitaires (`add...`, `remove...`) garantissent la cohérence entre l'état objet en mémoire et la base de données.

2. **Quelle différence entre désaffecter et supprimer ?**  
   - **Désaffecter** rompt uniquement le lien entre deux entités indépendantes (mise à `null` de la clé étrangère `id_agence` sur `Employe`, ou suppression d'une ligne dans la table de jointure `vehicule_equipement`) : les deux entités continuent d'exister en base.
   - **Supprimer** détruit l'enregistrement en base de données (`DELETE FROM ...`). Dans une relation de composition (`Contrat` – `Paiement` avec `orphanRemoval = true`), retirer un `Paiement` de son `Contrat` équivaut à le supprimer car il n'a pas d'existence autonome.

3. **Que garantit `@Transactional` sur ces opérations ?**  
   `@Transactional` garantit l'**atomicité** (tout réussit ou tout est annulé par rollback en cas d'exception non contrôlée), la **cohérence** des données entre plusieurs lectures/écritures, le suivi automatique des entités par le contexte de persistance (*dirty checking* sans appel explicite à `save` lors des modifications), ainsi que le maintien d'une session Hibernate ouverte pour charger les collections `LAZY` (et l'optimisation `readOnly = true` sur les méthodes de lecture).

4. **Quel côté possède la relation `ManyToMany` et quelle table en résulte ?**  
   Le côté propriétaire est **`Vehicule`**, car il porte l'annotation `@JoinTable` (tandis qu'`Equipement` porte `mappedBy = "equipements"`). La table de jointure résultante est **`vehicule_equipement`**, composée des deux colonnes de clés étrangères `id_vehicule` (référençant `vehicule`) et `id_equipement` (référençant `equipement`).

---

## 5. Anomalies SonarQube for IDE relevées et corrections

- **Injection par champ (`java:S6813`) :** Évitée en utilisant exclusivement l'injection par constructeur via `private final` et `@RequiredArgsConstructor` (notamment lors de l'ajout de `IEmployeRepository` dans `AgenceServiceImpl`, `IEquipementRepository` dans `VehiculeServiceImpl`, `IReservationRepository`/`IPaiementRepository` dans `ContratServiceImpl` et `IContratService` dans `ReservationController`).
- **Utilisation de `@Data` sur les entités JPA :** Évitée au profit de `@Getter` et `@Setter` ciblés afin d'empêcher les boucles infinies dans `equals`/`hashCode`/`toString` sur les relations bidirectionnelles.
- **Risque de `NullPointerException` sur les collections :** Toutes les collections des entités (`employes`, `vehicules`, `equipements`, `paiements`, `maintenances`, `reservations`) sont initialisées avec `new ArrayList<>()`.
- **Code mort et imports inutilisés :** Aucun import inutilisé ni méthode morte conservée ; les méthodes de service de lecture utilisent `@Transactional(readOnly = true)`.
