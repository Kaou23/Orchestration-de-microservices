package com.example.Client.entities; // Vérifie que le package correspond au tien

import jakarta.persistence.Entity;
import jakarta.persistence.GeneratedValue;
import jakarta.persistence.Id;

@Entity
public class Client {
    @Id
    @GeneratedValue
    private Long id;
    private String nom;
    private Float age;

    // --- 1. CONSTRUCTEURS ---

    // Constructeur vide (Obligatoire pour JPA)
    public Client() {
    }

    // Constructeur avec tout (Utilisé dans ton CommandLineRunner)
    public Client(Long id, String nom, Float age) {
        this.id = id;
        this.nom = nom;
        this.age = age;
    }

    // --- 2. GETTERS (Indispensables pour que le JSON s'affiche !) ---

    public Long getId() {
        return id;
    }

    public String getNom() {
        return nom;
    }

    public Float getAge() {
        return age;
    }

    // --- 3. SETTERS (Optionnels pour l'affichage, mais utiles) ---

    public void setId(Long id) {
        this.id = id;
    }

    public void setNom(String nom) {
        this.nom = nom;
    }

    public void setAge(Float age) {
        this.age = age;
    }
}