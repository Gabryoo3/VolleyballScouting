package it.unifi.volleyballscouting.repository;


import it.unifi.volleyballscouting.dto.scouting.ScoutRowDTO;
import it.unifi.volleyballscouting.dto.stats.PlayerStatsDTO;
import it.unifi.volleyballscouting.model.*;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.test.autoconfigure.jdbc.AutoConfigureTestDatabase;
import org.springframework.boot.test.autoconfigure.orm.jpa.DataJpaTest;
import org.springframework.boot.test.autoconfigure.orm.jpa.TestEntityManager;
import org.springframework.test.context.ActiveProfiles;

import java.time.LocalDateTime;
import java.util.Optional;

import static org.assertj.core.api.Assertions.assertThat;

@DataJpaTest
@ActiveProfiles("test")
@AutoConfigureTestDatabase(replace = AutoConfigureTestDatabase.Replace.NONE)
public class PerformanceRepositoryTest {

	@Autowired
	private TestEntityManager em;

	@Autowired
	private PerformanceRepository performanceRepository;

	private JpaTestData data;

	@BeforeEach
	void setUp() { data = new JpaTestData(em); }

	@Test
	void findByPlayerIdAndGameSetId(){
		Referee r = data.persistentReferee();
		Team t1 = data.persistentTeam("Test1", "Roma");
		Team t2 = data.persistentTeam("Test2", "Napoli");
		Player p1 = data.persistentPlayer("Pietro", "Parenzi", 17, PlayerRole.ALZATORE, t1);
		Player p2 = data.persistentPlayer("Roberto", "Ronani", 3, PlayerRole.SCHIACCIATORE_OPPOSTO, t2);
		Match m = data.persistentMatch(t1, t2, r, LocalDateTime.of(2026, 3, 3, 18, 0));
		m.start();
		m.closeCurrentSet(25, 12);
		m.closeCurrentSet(25,13);
		data.flush();

		GameSet g1 = m.getSets().get(0);
		GameSet g2 = m.getSets().get(1);
		GameSet g3 = m.getSets().get(2);
		ScoutRowDTO rowP1G1 = new ScoutRowDTO(p1.getId(), 2, 3, 5, 1, 2,
				2, 4,3,2,3,1,3,2);
		ScoutRowDTO rowP2G1 = new ScoutRowDTO(p2.getId(), 4,2,3,1,0,
				2,3,1,5,4,2,3,2);
		ScoutRowDTO rowP1G2 = new ScoutRowDTO(p1.getId(), 5,2,3,1,2,
				3,4,5,2,6,3,1,2);
		ScoutRowDTO rowP2G2 = new ScoutRowDTO(p2.getId(), 5,1,2,3,4,
				0,2,1,2,3,4,1,2);
		Performance P1G1 = data.persistentPerformance(p1, g1, t1, rowP1G1);
		data.persistentPerformance(p1, g2, t1, rowP1G2);
		data.persistentPerformance(p2, g1, t2, rowP2G1);
		data.persistentPerformance(p2, g2, t2, rowP2G2);
		data.flushAndClear();

		Optional<Performance> result = performanceRepository.findByPlayerIdAndGameSetId(p1.getId(), g1.getId());
		assertThat(result).isPresent();
		assertThat(result.get().getId()).isEqualTo(P1G1.getId());
		assertThat(result.get().getPlayer().getId()).isEqualTo(p1.getId());
		assertThat(result.get().getGameSet().getId()).isEqualTo(g1.getId());
		assertThat(result.get().getAttackError()).isEqualTo(rowP1G1.attackError()).isEqualTo(5);
		assertThat(result.get().getBlockInPlay()).isEqualTo(rowP1G1.blockInPlay()).isEqualTo(3);
		assertThat(performanceRepository.findByPlayerIdAndGameSetId(p1.getId(), g3.getId())).isEmpty();
	}

	@Test
	void existsByTeamIdAndGameSetId(){
		Referee r = data.persistentReferee();
		Team t1 = data.persistentTeam("Test1", "Roma");
		Team t2 = data.persistentTeam("Test2", "Napoli");
		Player p1 = data.persistentPlayer("Pietro", "Parenzi", 17, PlayerRole.ALZATORE, t1);
		data.persistentPlayer("Roberto", "Ronani", 3, PlayerRole.SCHIACCIATORE_OPPOSTO, t2);
		Match m = data.persistentMatch(t1, t2, r, LocalDateTime.of(2026, 3, 3, 18, 0));
		m.start();
		m.closeCurrentSet(25, 12);
		m.closeCurrentSet(25,13);
		m.closeCurrentSet(25,20);
		data.flush();

		GameSet g1 = m.getSets().get(0);
		GameSet g2 = m.getSets().get(1);

		ScoutRowDTO rowP1G1 = new ScoutRowDTO(p1.getId(), 2, 3, 5, 1, 2,
				2, 4,3,2,3,1,3,2);
		data.persistentPerformance(p1, g1, t1, rowP1G1);
		data.flushAndClear();

		assertThat(performanceRepository.existsByTeamIdAndGameSetId(t1.getId(), g1.getId())).isTrue();
		assertThat(performanceRepository.existsByTeamIdAndGameSetId(t2.getId(), g1.getId())).isFalse();
		assertThat(performanceRepository.existsByTeamIdAndGameSetId(t1.getId(), g2.getId())).isFalse();
	}

	@Test
	void getPlayerStats(){
		Referee r1 = data.persistentReferee();
		Referee r2 = data.persistentReferee();
		Team t1 = data.persistentTeam("Test1", "Roma");
		Team t2 = data.persistentTeam("Test2", "Napoli");
		Player p1 = data.persistentPlayer("Pietro", "Parenzi", 17, PlayerRole.ALZATORE, t1);
		Player p2 = data.persistentPlayer("Roberto", "Ronani", 3, PlayerRole.SCHIACCIATORE_OPPOSTO, t1);
		Player p3 = data.persistentPlayer("Giulio", "Anzani", 10, PlayerRole.SCHIACCIATORE_CENTRALE, t1);
		Match mHomeWin = data.persistentMatch(t1, t2, r1, LocalDateTime.of(2026, 10, 12, 21, 0));
		Match mGuestWin = data.persistentMatch(t1, t2, r2, LocalDateTime.of(2026, 10, 20, 21, 0));
		Match mLive = data.persistentMatch(t1, t2, r1, LocalDateTime.of(2026, 11, 10, 21, 0));

		mHomeWin.start();
		mHomeWin.closeCurrentSet(25,12);
		mHomeWin.closeCurrentSet(25,20);
		mHomeWin.closeCurrentSet(25,10);

		mGuestWin.start();
		mGuestWin.closeCurrentSet(15,25);
		mGuestWin.closeCurrentSet(20,25);
		mGuestWin.closeCurrentSet(10, 25);

		mLive.start();
		mLive.closeCurrentSet(25,22);
		data.flush();

		GameSet g1HomeWin = mHomeWin.getSets().get(0);
		GameSet g2HomeWin = mHomeWin.getSets().get(1);
		GameSet g1GuestWin = mGuestWin.getSets().get(0);
		GameSet g1Live = mLive.getSets().getFirst();

		ScoutRowDTO p1g1HomeWin = new ScoutRowDTO(p1.getId(), 1,2,3,4, 5,
				6,7,8,9,10,11,12,13);
		ScoutRowDTO p1g2HomeWin = new ScoutRowDTO(p1.getId(), 5,2,3,1,
				5,2,3,4,1,2,4,1,2);
		ScoutRowDTO p1g1GuestWin = new ScoutRowDTO(p1.getId(), 5,1,3,6,
				2,1,3,2,5,3,4,1,2);
		ScoutRowDTO p1g1Live = new ScoutRowDTO(p1.getId(), 2, 1,3, 2,3,
				1,2,2,3,4,2,1,3);
		ScoutRowDTO p2g1HomeWin = new ScoutRowDTO(p2.getId(), 5,1,2,3,
				2,4,4,1,2,3,4,2,3);

		data.persistentPerformance(p1, g1HomeWin, t1, p1g1HomeWin);
		data.persistentPerformance(p1, g2HomeWin, t1, p1g2HomeWin);
		data.persistentPerformance(p1, g1GuestWin, t1, p1g1GuestWin);
		data.persistentPerformance(p1, g1Live, t1, p1g1Live);
		data.persistentPerformance(p2, g1HomeWin, t1, p2g1HomeWin);
		data.flushAndClear();

		//playerMatchStats
		Optional<PlayerStatsDTO> p1MatchHomeWinStats = performanceRepository.getPlayerMatchStats(p1.getId(), mHomeWin.getId());
		assertThat(p1MatchHomeWinStats).isPresent();
		PlayerStatsDTO expectedHomeWin = new PlayerStatsDTO(
				p1.getId(),
				13, 15, 6,4, 6, 5,
				10,8, 10, 12,10,12,15,
				21,54, 2);
		assertThat(p1MatchHomeWinStats).contains(expectedHomeWin);
		//live test
		Optional<PlayerStatsDTO> p1MatchLive = performanceRepository.getPlayerMatchStats(p1.getId(), mLive.getId());
		assertThat(p1MatchLive).isPresent();
		PlayerStatsDTO expectedLive = new PlayerStatsDTO(
				p1.getId(), 1,3, 2, 1,3,2,
				3,1,2,2,3,4,
				2,6,12,1);
		assertThat(p1MatchLive).contains(expectedLive);
		//total stats
		Optional<PlayerStatsDTO> p1CareerStats = performanceRepository.getPlayerCareerStats(p1.getId());
		assertThat(p1CareerStats).isPresent();
		PlayerStatsDTO expectedCareer = new PlayerStatsDTO(
				p1.getId(), 14, 17,11,5,9,11,
				12,9,13,14,15,15,
				19,35,69,3);
		assertThat(p1CareerStats).contains(expectedCareer);
		//p3 no performances
		assertThat(performanceRepository.getPlayerMatchStats(p3.getId(), mHomeWin.getId())).isEmpty();
		assertThat(performanceRepository.getPlayerCareerStats(p3.getId())).isEmpty();
	}
}
