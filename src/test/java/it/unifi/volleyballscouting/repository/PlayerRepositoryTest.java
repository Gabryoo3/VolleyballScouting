package it.unifi.volleyballscouting.repository;

import it.unifi.volleyballscouting.model.Player;
import it.unifi.volleyballscouting.model.PlayerRole;
import it.unifi.volleyballscouting.model.Team;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.test.autoconfigure.jdbc.AutoConfigureTestDatabase;
import org.springframework.boot.test.autoconfigure.orm.jpa.DataJpaTest;
import org.springframework.boot.test.autoconfigure.orm.jpa.TestEntityManager;
import org.springframework.test.context.ActiveProfiles;

import static org.assertj.core.api.Assertions.assertThat;
import java.util.List;

@DataJpaTest
@ActiveProfiles("test")
@AutoConfigureTestDatabase(replace = AutoConfigureTestDatabase.Replace.NONE)
public class PlayerRepositoryTest {

	@Autowired
	private TestEntityManager em;

	@Autowired
	private PlayerRepository playerRepository;

	private JpaTestData data;

	@BeforeEach
	void setUp(){
		data = new JpaTestData(em);
	}

	@Test
	void findByTeamIdOrderByNumberAsc(){
		Team t1 = data.persistentTeam("TestTeam1", "Napoli");
		Team t2 = data.persistentTeam("TestTeam2", "Roma");
		data.persistentPlayer("Pietro" , "Smusi", 13, PlayerRole.ALZATORE, t1);
		data.persistentPlayer("Giulio" , "Asbroga", 4, PlayerRole.SCHIACCIATORE_OPPOSTO, t1);
		data.persistentPlayer("Romano", "Ronati", 11, PlayerRole.ALZATORE, t2);
		data.flushAndClear();

		List<Player> roster = playerRepository.findByTeamIdOrderByNumberAsc(t1.getId());
		assertThat(roster).extracting(Player::getNumber).containsExactly(4,13);
	}

	@Test
	void findByTeamIdAndSurnameContainingIgnoreCase(){
		Team t1 = data.persistentTeam("TestTeam1", "Napoli");
		Team t2 = data.persistentTeam("TestTeam2", "Roma");
		Player p13 = data.persistentPlayer("Pietro" , "Asbroga", 13, PlayerRole.ALZATORE, t1);
		data.persistentPlayer("Giulio" , "Ronato", 4, PlayerRole.SCHIACCIATORE_OPPOSTO, t2);
		data.flushAndClear();

		List<Player> result = playerRepository.findByTeamIdAndSurnameContainingIgnoreCase(t1.getId(), "BROG");
		assertThat(result).extracting(Player::getId).containsExactly(p13.getId());
	}

	@Test
	void findByTeamIdAndRole(){
		Team t1 = data.persistentTeam("TestTeam1", "Napoli");
		Team t2 = data.persistentTeam("TestTeam2", "Roma");
		Player p13 = data.persistentPlayer("Pietro" , "Asbroga", 13, PlayerRole.ALZATORE, t1);
		data.persistentPlayer("Romano", "Fanelli",5, PlayerRole.SCHIACCIATORE_OPPOSTO, t1);
		data.persistentPlayer("Giulio" , "Smarucchi", 4, PlayerRole.ALZATORE, t2);
		data.flushAndClear();

		List<Player> result = playerRepository.findByTeamIdAndRole(t1.getId(), PlayerRole.ALZATORE);
		assertThat(result).extracting(Player::getId).containsExactly(p13.getId());
	}

	@Test
	void existsByTeamIdAndNumberWithIdNot(){
		Team t1 = data.persistentTeam("TestTeam1", "Napoli");
		Team t2 = data.persistentTeam("TestTeam2", "Roma");
		Player p13t1 = data.persistentPlayer("Pietro" , "Asbroga", 13, PlayerRole.ALZATORE, t1);
		data.persistentPlayer("Giulio", "Smarucchi", 13, PlayerRole.ALZATORE, t2);
		data.persistentPlayer("Romano", "Fanelli",5, PlayerRole.SCHIACCIATORE_OPPOSTO, t1);
		data.flushAndClear();

		assertThat(playerRepository.existsByTeamIdAndNumber(t1.getId(), 13)).isTrue();
		assertThat(playerRepository.existsByTeamIdAndNumber(t2.getId(), 5)).isFalse();

		assertThat(playerRepository.existsByTeamIdAndNumberAndIdNot(t1.getId(), 13, p13t1.getId())).isFalse();
		assertThat(playerRepository.existsByTeamIdAndNumberAndIdNot(t1.getId(), 5, p13t1.getId())).isTrue();
	}


}
