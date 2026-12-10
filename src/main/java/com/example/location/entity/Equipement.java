package com.example.location.entity;

import com.fasterxml.jackson.annotation.JsonIgnoreProperties;
import jakarta.persistence.*;
import lombok.Getter;
import lombok.Setter;
import java.util.ArrayList;
import java.util.List;

@Getter
@Setter
@Entity
public class Equipement {

    @Id
    @GeneratedValue(strategy = GenerationType.IDENTITY)
    private Long idEquipement;

    private String libelle;

    // Côté inverse de la relation ManyToMany
    @ManyToMany(mappedBy = "equipements")
    @JsonIgnoreProperties("equipements")
    private List<Vehicule> vehicules = new ArrayList<>();
}