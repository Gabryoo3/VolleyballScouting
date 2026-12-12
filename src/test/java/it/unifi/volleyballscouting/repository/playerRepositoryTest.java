package it.unifi.volleyballscouting.repository;


import it.unifi.volleyballscouting.dto.PlayerRosterDTO;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.test.autoconfigure.jdbc.AutoConfigureTestDatabase;
import org.springframework.boot.test.autoconfigure.orm.jpa.DataJpaTest;
import org.springframework.boot.test.autoconfigure.orm.jpa.TestEntityManager;
import org.springframework.test.context.ActiveProfiles;

@DataJpaTest
@ActiveProfiles("test")
@AutoConfigureTestDatabase(replace = AutoConfigureTestDatabase.Replace.NONE)
public class playerRepositoryTest {

	@Autowired
	private TestEntityManager em;

	@Autowired
	private PlayerRepository playerRepository;
}
