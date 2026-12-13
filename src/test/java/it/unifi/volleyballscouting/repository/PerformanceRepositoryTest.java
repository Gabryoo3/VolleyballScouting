package it.unifi.volleyballscouting.repository;


import it.unifi.volleyballscouting.dto.scouting.ScoutRowDTO;
import it.unifi.volleyballscouting.dto.stats.PlayerStatsDTO;
import it.unifi.volleyballscouting.dto.stats.TeamStatsDTO;
import it.unifi.volleyballscouting.exception.BusinessRuleException;
import it.unifi.volleyballscouting.model.*;
import it.unifi.volleyballscouting.query.PerformanceQuery;
import it.unifi.volleyballscouting.service.TeamService;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.test.autoconfigure.jdbc.AutoConfigureTestDatabase;
import org.springframework.boot.test.autoconfigure.orm.jpa.DataJpaTest;
import org.springframework.boot.test.autoconfigure.orm.jpa.TestEntityManager;
import org.springframework.data.jpa.domain.Specification;
import org.springframework.test.context.ActiveProfiles;

import java.time.LocalDateTime;
import java.util.List;
import java.util.Optional;

import static org.assertj.core.api.Assertions.assertThat;
import static org.assertj.core.api.Assertions.assertThatThrownBy;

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

	@Test
	void getTeamStats(){
		Referee r1 = data.persistentReferee();
		Referee r2 = data.persistentReferee();
		Team t1 = data.persistentTeam("Test1", "Roma");
		Team t2 = data.persistentTeam("Test2", "Napoli");
		Team t3 = data.persistentTeam("Test3", "Como");
		Player p1 = data.persistentPlayer("Pietro", "Parenzi", 17, PlayerRole.ALZATORE, t1);
		Player p2 = data.persistentPlayer("Roberto", "Ronani", 3, PlayerRole.SCHIACCIATORE_OPPOSTO, t1);
		Player p3 = data.persistentPlayer("Giulio", "Anzani", 10, PlayerRole.SCHIACCIATORE_CENTRALE, t2);
		Match mHomeWin = data.persistentMatch(t1, t2, r1, LocalDateTime.of(2026, 10, 12, 21, 0));
		Match mGuestWin = data.persistentMatch(t1, t2, r2, LocalDateTime.of(2026, 10, 20, 21, 0));
		Match mLive = data.persistentMatch(t1, t2, r1, LocalDateTime.of(2026, 11, 10, 21, 0));
		Match mEmpty = data.persistentMatch(t3, t2, r2, LocalDateTime.of(2026, 10, 30, 21, 0));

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
		ScoutRowDTO p3g1HomeWin = new ScoutRowDTO(p3.getId(), 1,2,3,4,5,
				6,7,8,9,10,11,12,13);

		data.persistentPerformance(p1, g1HomeWin, t1, p1g1HomeWin);
		data.persistentPerformance(p1, g2HomeWin, t1, p1g2HomeWin);
		data.persistentPerformance(p1, g1GuestWin, t1, p1g1GuestWin);
		data.persistentPerformance(p1, g1Live, t1, p1g1Live);
		data.persistentPerformance(p2, g1HomeWin, t1, p2g1HomeWin);
		data.persistentPerformance(p3, g1HomeWin, t2, p3g1HomeWin);
		data.flushAndClear();
		//team match stats
		Optional<TeamStatsDTO> t1HomeWinMatch = performanceRepository.getTeamMatchStats(t1.getId(), mHomeWin.getId());
		TeamStatsDTO expectedT1HomeWin = new TeamStatsDTO(
				t1.getId(), 15,18,11,5,8,8,
				12,12,14,13,12,15,
				19,33,69);
		assertThat(t1HomeWinMatch).contains(expectedT1HomeWin);
		//team total stats
		Optional<TeamStatsDTO> t1TotalStats = performanceRepository.getTeamGlobalStats(t1.getId());
		TeamStatsDTO expectedT1TotalStats = new TeamStatsDTO(
				t1.getId(), 16,20,16,6,11,14,
				14,13,17,15,17,
				18,23,47,84);
		assertThat(t1TotalStats).contains(expectedT1TotalStats);
		//both team match stats
		List<TeamStatsDTO> mHomeWinBothTeamStats = performanceRepository.getBothTeamsStatsForMatch(mHomeWin.getId());

		TeamStatsDTO expectedT2MatchStats = new TeamStatsDTO(t2.getId(), 12,13,1,
				2,3,4,5,6,7,
				8,9,10,11, 12,42);
		assertThat(mHomeWinBothTeamStats).containsExactlyInAnyOrder(expectedT1HomeWin, expectedT2MatchStats);
		//emptyMatch
		assertThat(performanceRepository.getBothTeamsStatsForMatch(mEmpty.getId())).isEmpty();
		//team no performance
		assertThat(performanceRepository.getTeamMatchStats(t3.getId(), mHomeWin.getId())).isEmpty();
		assertThat(performanceRepository.getTeamGlobalStats(t3.getId())).isEmpty();
		//live stats
		Optional<TeamStatsDTO> t1LiveStats = performanceRepository.getTeamMatchStats(t1.getId(), mLive.getId());
		TeamStatsDTO expectedT1LiveStats = new TeamStatsDTO(t1.getId(),1,3,2,
				1,3,2,3,1,2,
				2,3,4,2, 6, 12);
		assertThat(t1LiveStats).contains(expectedT1LiveStats);
	}

	//Specifications test
	@Test
	void performanceSpecificationsTest(){
		Referee r1 = data.persistentReferee();
		Referee r2 = data.persistentReferee();
		Team t1 = data.persistentTeam("Test1", "Roma");
		Team t2 = data.persistentTeam("Test2", "Napoli");
		Team t3 = data.persistentTeam("Test3", "Como");
		Player p1 = data.persistentPlayer("Pietro", "Parenzi", 17, PlayerRole.ALZATORE, t1);
		Player p2 = data.persistentPlayer("Roberto", "Ronani", 3, PlayerRole.SCHIACCIATORE_OPPOSTO, t1);
		Player p3 = data.persistentPlayer("Giulio", "Anzani", 10, PlayerRole.SCHIACCIATORE_CENTRALE, t2);
		Match mHomeWin = data.persistentMatch(t1, t2, r1, LocalDateTime.of(2026, 10, 12, 21, 0));
		Match mGuestWin = data.persistentMatch(t1, t2, r2, LocalDateTime.of(2026, 10, 20, 21, 0));
		Match mLive = data.persistentMatch(t1, t2, r1, LocalDateTime.of(2026, 11, 10, 21, 0));
		Match mEmpty = data.persistentMatch(t3, t2, r2, LocalDateTime.of(2026, 10, 30, 21, 0));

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
		ScoutRowDTO p3g1HomeWin = new ScoutRowDTO(p3.getId(), 1,2,3,4,5,
				6,7,8,9,10,11,12,13);

		Performance perfP1G1HomeWin = data.persistentPerformance(p1, g1HomeWin, t1, p1g1HomeWin);
		Performance perfP1G2HomeWin = data.persistentPerformance(p1, g2HomeWin, t1, p1g2HomeWin);
		Performance perfP1G1GuestWin = data.persistentPerformance(p1, g1GuestWin, t1, p1g1GuestWin);
		Performance perfP1G1Live = data.persistentPerformance(p1, g1Live, t1, p1g1Live);
		Performance perfP2G1HomeWin = data.persistentPerformance(p2, g1HomeWin, t1, p2g1HomeWin);
		Performance perfP3G1HomeWin = data.persistentPerformance(p3, g1HomeWin, t2, p3g1HomeWin);
		data.flushAndClear();
		//player filtering
		Specification<Performance> playerSpec = PerformanceSpecifications.forPlayer(p1);
		List<Performance> resultPlayer = performanceRepository.findAll(playerSpec);
		assertThat(resultPlayer).extracting(Performance::getId).containsExactlyInAnyOrder(perfP1G1GuestWin.getId(),
				perfP1G1HomeWin.getId(), perfP1G1Live.getId(), perfP1G2HomeWin.getId());
		//team filtering
		Specification<Performance> teamSpec = PerformanceSpecifications.forTeam(t1);
		List<Performance> resultTeam = performanceRepository.findAll(teamSpec);
		assertThat(resultTeam).extracting(Performance::getId).containsExactlyInAnyOrder(perfP1G1GuestWin.getId(),
				perfP1G1HomeWin.getId(), perfP1G1Live.getId(), perfP1G2HomeWin.getId(), perfP2G1HomeWin.getId());
		//set filtering
		Specification<Performance> setSpec = PerformanceSpecifications.forSet(g1HomeWin);
		List<Performance> resultSet = performanceRepository.findAll(setSpec);
		assertThat(resultSet).extracting(Performance::getId).containsExactlyInAnyOrder(perfP1G1HomeWin.getId(),
				perfP2G1HomeWin.getId(), perfP3G1HomeWin.getId());
		//match filtering
		Specification<Performance> matchSpec = PerformanceSpecifications.forMatch(mHomeWin);
		List<Performance> resultMatch = performanceRepository.findAll(matchSpec);
		assertThat(resultMatch).extracting(Performance::getId).containsExactlyInAnyOrder(perfP1G1HomeWin.getId(),
				perfP1G2HomeWin.getId(), perfP2G1HomeWin.getId(), perfP3G1HomeWin.getId());
		//combined: match and team
		Specification<Performance> matchTeamSpec = PerformanceSpecifications.forMatch(mHomeWin).and(PerformanceSpecifications.forTeam(t1));
		List<Performance> resultMatchTeam = performanceRepository.findAll(matchTeamSpec);
		assertThat(resultMatchTeam).extracting(Performance::getId).containsExactlyInAnyOrder(perfP1G1HomeWin.getId(),
				perfP1G2HomeWin.getId(), perfP2G1HomeWin.getId());
		//empty
		Specification<Performance> matchEmptySpec = PerformanceSpecifications.forMatch(mEmpty);
		assertThat(performanceRepository.findAll(matchEmptySpec)).isEmpty();
		Specification<Performance> teamEmptySpec = PerformanceSpecifications.forTeam(t3);
		assertThat(performanceRepository.findAll(teamEmptySpec)).isEmpty();

		//minAttackPoint
		Specification<Performance> minAttackPointSpec = PerformanceSpecifications.minAttackPoint(5);
		List<Performance> resultMinAttackPoint = performanceRepository.findAll(minAttackPointSpec);
		assertThat(resultMinAttackPoint).extracting(Performance::getId).containsExactlyInAnyOrder(perfP1G2HomeWin.getId(),
				perfP1G1GuestWin.getId(), perfP2G1HomeWin.getId());
		minAttackPointSpec = PerformanceSpecifications.minAttackPoint(6);
		resultMinAttackPoint = performanceRepository.findAll(minAttackPointSpec);
		assertThat(resultMinAttackPoint).extracting(Performance::getId).isEmpty();
		//minServeError
		Specification<Performance> minServeErrorSpec = PerformanceSpecifications.minServeError(3);
		List<Performance> resultMinServeError = performanceRepository.findAll(minServeErrorSpec);
		assertThat(resultMinServeError).extracting(Performance::getId).containsExactlyInAnyOrder(perfP1G1HomeWin.getId(),
				perfP2G1HomeWin.getId(), perfP3G1HomeWin.getId());
		//minAttackPoint + minServeErrors
		Specification<Performance> minServeAndAttackSpec = PerformanceSpecifications.minAttackPoint(5)
				.and(PerformanceSpecifications.minServeError(3));
		List<Performance> resultMinServeAndAttack = performanceRepository.findAll(minServeAndAttackSpec);
		assertThat(resultMinServeAndAttack).extracting(Performance::getId).containsExactlyInAnyOrder(perfP2G1HomeWin.getId());
	}

	@Test
	void performanceQueryTest(){
		Referee r1 = data.persistentReferee();
		Referee r2 = data.persistentReferee();
		Team t1 = data.persistentTeam("Test1", "Roma");
		Team t2 = data.persistentTeam("Test2", "Napoli");
		Team t3 = data.persistentTeam("Test3", "Como");
		Player p1 = data.persistentPlayer("Pietro", "Parenzi", 17, PlayerRole.ALZATORE, t1);
		Player p2 = data.persistentPlayer("Roberto", "Ronani", 3, PlayerRole.SCHIACCIATORE_OPPOSTO, t1);
		Player p3 = data.persistentPlayer("Giulio", "Anzani", 10, PlayerRole.SCHIACCIATORE_CENTRALE, t2);
		Match mHomeWin = data.persistentMatch(t1, t2, r1, LocalDateTime.of(2026, 10, 12, 21, 0));
		Match mGuestWin = data.persistentMatch(t1, t2, r2, LocalDateTime.of(2026, 10, 20, 21, 0));
		Match mLive = data.persistentMatch(t1, t2, r1, LocalDateTime.of(2026, 11, 10, 21, 0));
		Match mEmpty = data.persistentMatch(t3, t2, r2, LocalDateTime.of(2026, 10, 30, 21, 0));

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
		ScoutRowDTO p3g1HomeWin = new ScoutRowDTO(p3.getId(), 1,2,3,4,5,
				6,7,8,9,10,11,12,13);

		Performance perfP1G1HomeWin = data.persistentPerformance(p1, g1HomeWin, t1, p1g1HomeWin);
		Performance perfP1G2HomeWin = data.persistentPerformance(p1, g2HomeWin, t1, p1g2HomeWin);
		Performance perfP1G1GuestWin = data.persistentPerformance(p1, g1GuestWin, t1, p1g1GuestWin);
		Performance perfP1G1Live = data.persistentPerformance(p1, g1Live, t1, p1g1Live);
		Performance perfP2G1HomeWin = data.persistentPerformance(p2, g1HomeWin, t1, p2g1HomeWin);
		Performance perfP3G1HomeWin = data.persistentPerformance(p3, g1HomeWin, t2, p3g1HomeWin);
		data.flushAndClear();

		//requiring a filter
		assertThatThrownBy(() -> new PerformanceQuery.Builder().build()).isInstanceOf(BusinessRuleException.class)
				.hasMessageContaining("Seleziona almeno un filtro tra giocatore, squadra, partita o set");
		assertThatThrownBy(() -> new PerformanceQuery.Builder().minAttackPoint(1).build()).isInstanceOf(BusinessRuleException.class)
				.hasMessageContaining("Seleziona almeno un filtro tra giocatore, squadra, partita o set");
		//combining filters
		PerformanceQuery minAttackAndServeQuery = new PerformanceQuery.Builder().team(t1).match(mHomeWin).minAttackPoint(5)
				.minServeError(3).build();
		List<Performance> resultMinAttackAndServe = performanceRepository.findAll(minAttackAndServeQuery.toSpecification());
		assertThat(resultMinAttackAndServe).extracting(Performance::getId).containsExactlyInAnyOrder(perfP2G1HomeWin.getId());
		// test all filters
		PerformanceQuery allFilters = new PerformanceQuery.Builder().player(p1).team(t1).set(g1HomeWin).match(mHomeWin)
				.minAttackPoint(1).minAttackError(3).minServePoint(4).minServeError(6).minBlockPoint(7)
				.minBlockError(9).minReceiveGood(10).minReceiveError(11).minDigGood(12).minDigError(13).build();
		List<Performance> resultAllFilters = performanceRepository.findAll(allFilters.toSpecification());
		assertThat(resultAllFilters).extracting(Performance::getId).containsExactlyInAnyOrder(perfP1G1HomeWin.getId());
		//increment for empty
		allFilters = new PerformanceQuery.Builder().player(p1).minAttackPoint(2).minAttackError(4)
				.minServePoint(5).minServeError(7).minBlockPoint(8).minBlockError(10).minReceiveGood(11)
				.minReceiveError(12).minDigGood(13).minDigError(14).build();
		resultAllFilters = performanceRepository.findAll(allFilters.toSpecification());
		assertThat(resultAllFilters).isEmpty();
	}
}
