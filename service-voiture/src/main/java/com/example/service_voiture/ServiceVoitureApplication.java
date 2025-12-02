package com.example.service_voiture; // ⚠️ Vérifie que c'est bien le nom de ton package (avec ou sans underscore)

import jakarta.persistence.*;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.CommandLineRunner;
import org.springframework.boot.SpringApplication;
import org.springframework.boot.autoconfigure.SpringBootApplication;
import org.springframework.cloud.openfeign.EnableFeignClients;
import org.springframework.cloud.openfeign.FeignClient;
import org.springframework.context.annotation.Bean;
import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.http.HttpStatus;
import org.springframework.http.ResponseEntity;
import org.springframework.stereotype.Service;
import org.springframework.web.bind.annotation.*;

import java.util.List;

@SpringBootApplication
@EnableFeignClients
public class ServiceVoitureApplication {

	public static void main(String[] args) {
		SpringApplication.run(ServiceVoitureApplication.class, args);
	}

	// --- INITIALISATION DES DONNÉES (Sécurisée) ---
	@Bean
	CommandLineRunner initialiserBaseH2(VoitureRepository voitureRepository, ClientService clientService){
		return args -> {
			try {
				// 1. Clients de secours (si le microservice Client est éteint)
				Client c1 = new Client(1L, "Client Secours 1", 20f);
				Client c2 = new Client(2L, "Client Secours 2", 22f);

				// 2. Tentative de connexion réelle
				try {
					System.out.println("⏳ Connexion au SERVICE-CLIENT...");
					Client recup1 = clientService.clientById(1L);
					if(recup1 != null) c1 = recup1;
					Client recup2 = clientService.clientById(2L);
					if(recup2 != null) c2 = recup2;
				} catch (Exception e) {
					System.out.println("⚠️ SERVICE-CLIENT injoignable. On utilise les données locales.");
				}

				// 3. Sauvegarde
				System.out.println("💾 Sauvegarde des voitures...");
				voitureRepository.save(new Voiture(null, "Toyota", "A 25 333", "Corolla", 1L, c2));
				voitureRepository.save(new Voiture(null, "Renault", "B 6 3456", "Megane", 1L, c2));
				voitureRepository.save(new Voiture(null, "Peugeot", "A 55 4444", "301", 2L, c1));

				System.out.println("✅ APPLICATION DÉMARRÉE SUR LE PORT 8089");

			} catch (Exception e) {
				System.err.println("❌ Erreur au démarrage : " + e.getMessage());
			}
		};
	}
}

// ==================== MODELES (Sans Lombok) ====================

class Client {
	private Long id;
	private String nom;
	private Float age;

	public Client() {}
	public Client(Long id, String nom, Float age) {
		this.id = id;
		this.nom = nom;
		this.age = age;
	}
	// Getters
	public Long getId() { return id; }
	public String getNom() { return nom; }
	public Float getAge() { return age; }
	// Setters
	public void setId(Long id) { this.id = id; }
	public void setNom(String nom) { this.nom = nom; }
	public void setAge(Float age) { this.age = age; }
}

@Entity
class Voiture {
	@Id @GeneratedValue(strategy = GenerationType.IDENTITY)
	private Long id;
	private String marque;
	private String matricule;
	private String model;

	// IMPORTANT : Ton champ s'appelle id_client dans la BDD
	private Long id_client;

	@Transient
	@ManyToOne
	private Client client;

	public Voiture() {}
	public Voiture(Long id, String marque, String matricule, String model, Long id_client, Client client) {
		this.id = id;
		this.marque = marque;
		this.matricule = matricule;
		this.model = model;
		this.id_client = id_client;
		this.client = client;
	}

	// Getters & Setters
	public Long getId() { return id; }
	public void setId(Long id) { this.id = id; }
	public String getMarque() { return marque; }
	public void setMarque(String marque) { this.marque = marque; }
	public String getMatricule() { return matricule; }
	public void setMatricule(String matricule) { this.matricule = matricule; }
	public String getModel() { return model; }
	public void setModel(String model) { this.model = model; }

	// C'est ICI que l'adaptation se fait : id_client
	public Long getId_client() { return id_client; }
	public void setId_client(Long id_client) { this.id_client = id_client; }

	public Client getClient() { return client; }
	public void setClient(Client client) { this.client = client; }
}

// ==================== REPOSITORY ====================

interface VoitureRepository extends JpaRepository<Voiture, Long> {
	// ADAPTATION : Le champ s'appelle "id_client", donc la méthode doit s'appeler "findById_client"
	// Spring ne comprendrait pas "findByClientId" car le champ "clientId" n'existe pas dans ta classe Voiture.
	List<Voiture> findById_client(Long idClient);
}

// ==================== FEIGN CLIENT ====================

@FeignClient(name="SERVICE-CLIENT")
interface ClientService {
	@GetMapping(path="/client/{id}")
	Client clientById(@PathVariable("id") Long id);
}

// ==================== SERVICE (NOUVEAU - Demandé par le prof) ====================

@Service
class VoitureService {
	@Autowired
	VoitureRepository voitureRepository;

	public Voiture enregistrerVoiture(Voiture voiture) {
		return voitureRepository.save(voiture);
	}
}

// ==================== CONTROLLER (ETAPE 8 - Code du prof Adapté) ====================

@RestController
class VoitureController {

	@Autowired VoitureRepository voitureRepository;
	@Autowired VoitureService voitureService;
	@Autowired ClientService clientService;

	// 1. GET ALL
	@GetMapping(value = "/voitures", produces = {"application/json"})
	public ResponseEntity<Object> findAll() {
		try {
			List<Voiture> voitures = voitureRepository.findAll();
			// On enrichit la liste avec les infos du Client via Feign
			for(Voiture v : voitures){
				try { v.setClient(clientService.clientById(v.getId_client())); } catch (Exception e){}
			}
			return ResponseEntity.ok(voitures);
		} catch (Exception e) {
			return ResponseEntity.status(HttpStatus.INTERNAL_SERVER_ERROR)
					.body("Error fetching voitures: " + e.getMessage());
		}
	}

	// 2. GET BY ID
	@GetMapping("/voitures/{id}")
	public ResponseEntity<Object> findById(@PathVariable Long id) {
		try {
			Voiture voiture = voitureRepository.findById(id)
					.orElseThrow(() -> new Exception("Voiture Introuvable"));

			// ADAPTATION : on utilise getId_client()
			voiture.setClient(clientService.clientById(voiture.getId_client()));
			return ResponseEntity.ok(voiture);
		} catch (Exception e) {
			return ResponseEntity.status(HttpStatus.NOT_FOUND)
					.body("Voiture not found with ID: " + id);
		}
	}

	// 3. GET BY CLIENT (Chercher les voitures d'un client)
	@GetMapping("/voitures/client/{id}")
	public ResponseEntity<List<Voiture>> findByClient(@PathVariable Long id) {
		try {
			Client client = clientService.clientById(id);
			if (client != null) {
				// ADAPTATION : on appelle la méthode corrigée du repository
				List<Voiture> voitures = voitureRepository.findById_client(id);
				return ResponseEntity.ok(voitures);
			} else {
				return ResponseEntity.status(HttpStatus.NOT_FOUND).build();
			}
		} catch (Exception e) {
			return ResponseEntity.status(HttpStatus.INTERNAL_SERVER_ERROR).build();
		}
	}

	// 4. POST (Enregistrer une voiture pour un client)
	@PostMapping("/voitures/{clientId}")
	public ResponseEntity<Object> save(@PathVariable Long clientId, @RequestBody Voiture voiture) {
		try {
			Client client = clientService.clientById(clientId);
			if (client != null) {
				voiture.setClient(client);
				// ADAPTATION : on utilise setId_client
				voiture.setId_client(clientId);
				// Appel au Service
				Voiture savedVoiture = voitureService.enregistrerVoiture(voiture);
				return ResponseEntity.ok(savedVoiture);
			} else {
				return ResponseEntity.status(HttpStatus.NOT_FOUND)
						.body("Client not found with ID: " + clientId);
			}
		} catch (Exception e) {
			return ResponseEntity.status(HttpStatus.INTERNAL_SERVER_ERROR)
					.body("Error saving voiture: " + e.getMessage());
		}
	}

	// 5. PUT (Mise à jour)
	@PutMapping("/voitures/{id}")
	public ResponseEntity<Object> update(@PathVariable Long id, @RequestBody Voiture updatedVoiture) {
		try {
			Voiture existingVoiture = voitureRepository.findById(id)
					.orElseThrow(() -> new Exception("Voiture not found with ID: " + id));

			if (updatedVoiture.getMatricule() != null && !updatedVoiture.getMatricule().isEmpty()) {
				existingVoiture.setMatricule(updatedVoiture.getMatricule());
			}
			if (updatedVoiture.getMarque() != null && !updatedVoiture.getMarque().isEmpty()) {
				existingVoiture.setMarque(updatedVoiture.getMarque());
			}
			if (updatedVoiture.getModel() != null && !updatedVoiture.getModel().isEmpty()) {
				existingVoiture.setModel(updatedVoiture.getModel());
			}

			Voiture savedVoiture = voitureRepository.save(existingVoiture);
			return ResponseEntity.ok(savedVoiture);

		} catch (Exception e) {
			return ResponseEntity.status(HttpStatus.INTERNAL_SERVER_ERROR)
					.body("Error updating voiture: " + e.getMessage());
		}
	}
}