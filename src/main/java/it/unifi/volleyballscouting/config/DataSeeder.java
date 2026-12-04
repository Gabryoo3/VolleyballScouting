package it.unifi.volleyballscouting.config;

import it.unifi.volleyballscouting.model.*;
import it.unifi.volleyballscouting.repository.*;
import org.springframework.beans.factory.annotation.Value;
import org.springframework.boot.CommandLineRunner;
import org.springframework.security.crypto.password.PasswordEncoder;
import org.springframework.stereotype.Component;
import org.springframework.transaction.annotation.Transactional;

import java.time.LocalDate;

/**
 * ATTENZIONE: dati di prova, SOLO PER SVILUPPO/TEST.
 * Crea un allenatore demo con una squadra e due giocatori, ma SOLO se il database
 * non contiene ancora nessun allenatore (quindi non duplica nulla).
 *
 * Credenziali di accesso demo -> coach/coach123 (Firenze Volley), coach2/coach123 (Polisportiva Remo Masi),
 * arbitro alsordi/test1234, admin da application.properties.
 *
 * Per disattivarlo: cancellare questo file, oppure commentare l'annotazione @Component qui sotto.
 */
@Component
public class DataSeeder implements CommandLineRunner {

    private final CoachRepository coachRepository;
    private final TeamRepository teamRepository;
    private final PlayerRepository playerRepository;
    private final PasswordEncoder passwordEncoder;
    private final AdminRepository adminRepository;
    private final String adminUsername;
    private final String adminPassword;
    private final RefereeRepository refereeRepository;

    public DataSeeder(CoachRepository coachRepository,
                      TeamRepository teamRepository,
                      PlayerRepository playerRepository,
                      PasswordEncoder passwordEncoder,
                      AdminRepository adminRepository,
                      @Value("${app.admin.username}") String adminUsername,
                      @Value("${app.admin.password}") String adminPassword,
                      RefereeRepository refereeRepository) {
        this.coachRepository = coachRepository;
        this.teamRepository = teamRepository;
        this.playerRepository = playerRepository;
        this.passwordEncoder = passwordEncoder;
        this.adminRepository = adminRepository;
        this.adminUsername = adminUsername;
        this.adminPassword = adminPassword;
        this.refereeRepository = refereeRepository;
    }

    @Override
    @Transactional
    public void run(String... args) {
        if (adminRepository.findByUsername(adminUsername).isEmpty()){
            Admin admin = new Admin("Brambilla", "Fumagalli", adminUsername, passwordEncoder.encode(adminPassword));
            adminRepository.save(admin);
        }
        if (coachRepository.findByUsernameIgnoreCase("coach").isEmpty()) {

        Address address = new Address("Via dello Sport 10", "Firenze", "50100");

        Coach coach = new Coach("Mario", "Rossi", "coach", passwordEncoder.encode("coach123"), LocalDate.EPOCH);
        coach.setEmail("coach@demo.it");
        coach.setBirthdate(LocalDate.EPOCH);
        coachRepository.save(coach);
        Team team = new Team("Firenze Volley", address, coach);
        teamRepository.save(team);

        coach.setTeam(team);
        coachRepository.save(coach);

        savePlayer("Bianchi", "Luca", "lbianchi", 4, PlayerRole.ALZATORE, team, 1998);
        savePlayer("Verdi", "Paolo", "pverdi", 12, PlayerRole.SCHIACCIATORE_OPPOSTO, team, 2000);
    }

        // Arbitro demo: blocco indipendente, cosi' viene creato anche su un database gia' popolato (registro 15.8)
        if (refereeRepository.findByUsernameIgnoreCase("alsordi").isEmpty()) {
            Referee ref = new Referee("Alberto", "Sordi", "alsordi", passwordEncoder.encode("test1234"), LocalDate.of(1990, 3, 10));
            refereeRepository.save(ref);
        }

        // Secondo coach demo con squadra: servono due squadre per creare una partita (registro 4)
        if (coachRepository.findByUsernameIgnoreCase("coach2").isEmpty()) {
            Address address2 = new Address("Via Piave 2", "Rufina", "50068");
            Coach coach2 = new Coach("Laura", "Neri", "coach2", passwordEncoder.encode("coach123"), LocalDate.of(1985, 5, 20));
            coach2.setEmail("coach2@demo.it");
            coach2.setBirthdate(LocalDate.of(1985, 5, 20)); // il costruttore di Coach non imposta birthdate (registro 10.9)
            coachRepository.save(coach2);
            Team team2 = new Team("Polisportiva Remo Masi", address2, coach2);
            teamRepository.save(team2);
            coach2.setTeam(team2);
            coachRepository.save(coach2);

            savePlayer("Galli", "Marco", "mgalli", 7, PlayerRole.ALZATORE, team2, 1999);
            savePlayer("Fontana", "Andrea", "afontana", 10, PlayerRole.SCHIACCIATORE_OPPOSTO, team2, 2001);
        }
    }

    private void savePlayer(String surname, String name, String username, int number,
                            PlayerRole role, Team team, int birthYear) {
        LocalDate birthdate = LocalDate.of(birthYear, 1, 1);
        Player player = new Player(surname, name, username,
                passwordEncoder.encode("player123"), birthdate, number, role);
        player.setTeam(team);
        playerRepository.save(player);
    }
}
