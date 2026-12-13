package it.unifi.volleyballscouting.repository;

import it.unifi.volleyballscouting.model.Match;
import it.unifi.volleyballscouting.model.Referee;
import it.unifi.volleyballscouting.model.Team;
import it.unifi.volleyballscouting.query.MatchQuery;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.test.autoconfigure.jdbc.AutoConfigureTestDatabase;
import org.springframework.boot.test.autoconfigure.orm.jpa.DataJpaTest;
import org.springframework.boot.test.autoconfigure.orm.jpa.TestEntityManager;
import org.springframework.data.jpa.domain.Specification;
import org.springframework.test.context.ActiveProfiles;

import java.time.LocalDate;
import java.time.LocalDateTime;
import java.util.List;

import static org.assertj.core.api.Assertions.assertThat;


@DataJpaTest
@ActiveProfiles("test")
@AutoConfigureTestDatabase(replace = AutoConfigureTestDatabase.Replace.NONE)
public class MatchRepositoryTest {

	@Autowired
	private TestEntityManager em;

	@Autowired
	private MatchRepository matchRepository;

	private JpaTestData data;

	@BeforeEach
	void setUp(){ data = new JpaTestData(em); }

	@Test
	void matchExistsInTimeRangeForReferee(){
		Referee r1 = data.persistentReferee();
		Referee r2 = data.persistentReferee();
		Team t1 = data.persistentTeam("Test1", "Roma");
		Team t2 = data.persistentTeam("Test2", "Napoli");
		LocalDateTime dateTime = LocalDateTime.of(2027, 2, 3, 18, 0);
		data.persistentMatch(t1, t2, r1, dateTime);
		data.flushAndClear();
		//Match exists in 3-hour range
		assertThat(matchRepository.existsByRefereeIdAndMatchDateTimeAfterAndMatchDateTimeBefore(r1.getId(), dateTime.minusHours(3), dateTime.plusHours(3))).isTrue();
		assertThat(matchRepository.existsByRefereeIdAndMatchDateTimeAfterAndMatchDateTimeBefore(r2.getId(), dateTime.minusHours(3), dateTime.plusHours(3))).isFalse();
		//Match not exists out of range
		assertThat(matchRepository.existsByRefereeIdAndMatchDateTimeAfterAndMatchDateTimeBefore(r1.getId(), dateTime.plusHours(3), dateTime.plusHours(8))).isFalse();
		assertThat(matchRepository.existsByRefereeIdAndMatchDateTimeAfterAndMatchDateTimeBefore(r2.getId(), dateTime.plusHours(3), dateTime.plusHours(8))).isFalse();
		//Match not exists in limit case (close comparison)
		assertThat(matchRepository.existsByRefereeIdAndMatchDateTimeAfterAndMatchDateTimeBefore(r1.getId(), dateTime.minusHours(3), dateTime)).isFalse();
		assertThat(matchRepository.existsByRefereeIdAndMatchDateTimeAfterAndMatchDateTimeBefore(r1.getId(), dateTime, dateTime.plusHours(3))).isFalse();
	}

	@Test
	void matchExistsInTimeRangeForTeams(){
		Referee r1 = data.persistentReferee();
		Team t1 = data.persistentTeam("Test1", "Roma");
		Team t2 = data.persistentTeam("Test2", "Napoli");
		Team t3 = data.persistentTeam("Test3", "Como");
		LocalDateTime dateTime = LocalDateTime.of(2027, 2, 3, 18, 0);
		data.persistentMatch(t1, t2, r1, dateTime);
		data.flushAndClear();
		//match exists in 3-hour range
		assertThat(matchRepository.existsByTeamIdAndMatchDateTimeAfterAndMatchDateTimeBefore(t1.getId(), dateTime.minusHours(3), dateTime.plusHours(3))).isTrue();
		assertThat(matchRepository.existsByTeamIdAndMatchDateTimeAfterAndMatchDateTimeBefore(t2.getId(), dateTime.minusHours(3), dateTime.plusHours(3))).isTrue();
		assertThat(matchRepository.existsByTeamIdAndMatchDateTimeAfterAndMatchDateTimeBefore(t3.getId(), dateTime.minusHours(3), dateTime.plusHours(3))).isFalse();
		//match doesn't exist out of range
		assertThat(matchRepository.existsByTeamIdAndMatchDateTimeAfterAndMatchDateTimeBefore(t1.getId(), dateTime.plusHours(3), dateTime.plusHours(8))).isFalse();
		assertThat(matchRepository.existsByTeamIdAndMatchDateTimeAfterAndMatchDateTimeBefore(t2.getId(), dateTime.plusHours(3), dateTime.plusHours(8))).isFalse();
		assertThat(matchRepository.existsByTeamIdAndMatchDateTimeAfterAndMatchDateTimeBefore(t3.getId(), dateTime.plusHours(3), dateTime.plusHours(8))).isFalse();
		//limit case
		assertThat(matchRepository.existsByTeamIdAndMatchDateTimeAfterAndMatchDateTimeBefore(t1.getId(), dateTime.minusHours(3), dateTime)).isFalse();
		assertThat(matchRepository.existsByTeamIdAndMatchDateTimeAfterAndMatchDateTimeBefore(t2.getId(), dateTime.minusHours(3), dateTime)).isFalse();
		assertThat(matchRepository.existsByTeamIdAndMatchDateTimeAfterAndMatchDateTimeBefore(t1.getId(), dateTime, dateTime.plusHours(3))).isFalse();
		assertThat(matchRepository.existsByTeamIdAndMatchDateTimeAfterAndMatchDateTimeBefore(t2.getId(), dateTime, dateTime.plusHours(3))).isFalse();
	}
	@Test
	void specificationTest(){
		Referee r1 = data.persistentReferee();
		Referee r2 = data.persistentReferee();
		Team t1 = data.persistentTeam("Test1", "Roma");
		Team t2 = data.persistentTeam("Test2", "Napoli");
		Team t3 = data.persistentTeam("Test3", "Como");
		Match m1 = data.persistentMatch(t1, t2, r1, LocalDateTime.of(2027, 3, 2, 18, 0));
		Match m2 = data.persistentMatch(t3, t1, r2, LocalDateTime.of(2027, 3, 4, 21, 0));
		Match m3 = data.persistentMatch(t2, t3, r1, LocalDateTime.of(2027, 3, 3, 15, 0));
		data.flushAndClear();
		//team filtering
		Specification<Match> teamSpec = MatchSpecifications.forTeam(t1.getId());
		List<Match> resultTeam = matchRepository.findAll(teamSpec);
		assertThat(resultTeam).extracting(Match::getId).containsExactlyInAnyOrder(m1.getId(), m2.getId());
		//date filtering
		Specification<Match> fromDateSpec = MatchSpecifications.fromDate(LocalDate.of(2027, 3 , 3));
		List<Match> resultFromDate = matchRepository.findAll(fromDateSpec);
		assertThat(resultFromDate).extracting(Match::getId).containsExactlyInAnyOrder(m2.getId(), m3.getId());

		Specification<Match> toDateSpec = MatchSpecifications.toDate(LocalDate.of(2027, 3, 3));
		List<Match> resultToDate = matchRepository.findAll(toDateSpec);
		assertThat(resultToDate).extracting(Match::getId).containsExactlyInAnyOrder(m1.getId(), m3.getId());

		Specification<Match> fromAndToDateSpec = MatchSpecifications.fromDate(LocalDate.of(2027,3,3))
				.and(MatchSpecifications.toDate(LocalDate.of(2027,3,3)));
		List<Match> resultFromAndToDate = matchRepository.findAll(fromAndToDateSpec);
		assertThat(resultFromAndToDate).extracting(Match::getId).containsExactly(m3.getId());
		//city filtering
		Specification<Match> citySpec = MatchSpecifications.forCity("ROM");
		List<Match> resultCity = matchRepository.findAll(citySpec);
		assertThat(resultCity).extracting(Match::getId).containsExactly(m1.getId());
		//combined: team and date
		Specification<Match> teamAndDateSpec = MatchSpecifications.forTeam(t1.getId())
				.and(MatchSpecifications.fromDate(LocalDate.of(2027,3,3)));
		List<Match> resultTeamAndDate = matchRepository.findAll(teamAndDateSpec);
		assertThat(resultTeamAndDate).extracting(Match::getId).containsExactly(m2.getId());
		//no filters
		List<Match> resultNoFilters = matchRepository.findAll((Specification<Match>) null);
		assertThat(resultNoFilters).extracting(Match::getId).containsExactlyInAnyOrder(m1.getId(), m2.getId(), m3.getId());
	}

	@Test
	void winLoseTest(){
		Referee r = data.persistentReferee();
		Team t1 = data.persistentTeam("Test1", "Roma");
		Team t2 = data.persistentTeam("Test2", "Napoli");
		Match t1Win = data.persistentMatch(t1, t2, r, LocalDateTime.of(2026, 10, 14, 17, 0));
		Match t2Win = data.persistentMatch(t1, t2, r, LocalDateTime.of(2026, 10, 20, 19, 0));
		data.persistentMatch(t1, t2, r, LocalDateTime.of(2027, 3, 4, 18, 0));
		t1Win.start();
		t2Win.start();
		t1Win.closeCurrentSet(25, 13);
		t1Win.closeCurrentSet(25,14);
		t1Win.closeCurrentSet(25, 15);
		t2Win.closeCurrentSet(13, 25);
		t2Win.closeCurrentSet(13,25);
		t2Win.closeCurrentSet(14, 25);
		data.flushAndClear();
		//t1 win home
		Specification<Match> winT1Spec = MatchSpecifications.forWin(t1.getId());
		List<Match> resultT1Win = matchRepository.findAll(winT1Spec);
		assertThat(resultT1Win).extracting(Match::getId).containsExactly(t1Win.getId());
		//t1 lose home
		Specification<Match> loseT1Spec = MatchSpecifications.forLose(t1.getId());
		List<Match> resultT1Lose = matchRepository.findAll(loseT1Spec);
		assertThat(resultT1Lose).extracting(Match::getId).containsExactly(t2Win.getId());
		//t2 win guest
		Specification<Match> winT2Spec = MatchSpecifications.forWin(t2.getId());
		List<Match> resultT2Win = matchRepository.findAll(winT2Spec);
		assertThat(resultT2Win).extracting(Match::getId).containsExactly(t2Win.getId());
		//t2 lose guest
		Specification<Match> loseT2Spec = MatchSpecifications.forLose(t2.getId());
		List<Match> resultT2Lose = matchRepository.findAll(loseT2Spec);
		assertThat(resultT2Lose).extracting(Match::getId).containsExactly(t1Win.getId());
	}

	@Test
	void matchQueryTest(){
		Referee r1 = data.persistentReferee();
		Referee r2 = data.persistentReferee();
		Team t1 = data.persistentTeam("Test1", "Roma");
		Team t2 = data.persistentTeam("Test2", "Napoli");
		Team t3 = data.persistentTeam("Test3", "Como");
		Match m1 = data.persistentMatch(t1, t2, r1, LocalDateTime.of(2027, 3, 2, 18, 0));
		Match m2 = data.persistentMatch(t3, t1, r2, LocalDateTime.of(2027, 3, 4, 21, 0));
		Match m3 = data.persistentMatch(t2, t3, r1, LocalDateTime.of(2027, 3, 3, 15, 0));
		Match m4 = data.persistentMatch(t3, t1, r2, LocalDateTime.of(2027, 3, 10, 18, 0));
		data.flushAndClear();
		//swapped dates
		MatchQuery swappedDates = new MatchQuery.Builder().from(LocalDate.of(2027,3,4))
				.to(LocalDate.of(2027,3,2)).build();
		List<Match> resultSwapped = matchRepository.findAll(swappedDates.toSpecification());
		assertThat(resultSwapped).extracting(Match::getId).containsExactlyInAnyOrder(m1.getId(), m2.getId(), m3.getId());
		//correct match between two teams
		MatchQuery t1vst2 = new MatchQuery.Builder().team1Id(t1.getId()).team2Id(t2.getId()).build();
		List<Match> resultT1VsT2 = matchRepository.findAll(t1vst2.toSpecification());
		assertThat(resultT1VsT2).extracting(Match::getId).containsExactly(m1.getId());
		//blank city
		MatchQuery blankCity = new MatchQuery.Builder().city("   ").build();
		List<Match> resultBlankCity = matchRepository.findAll(blankCity.toSpecification());
		assertThat(resultBlankCity).extracting(Match::getId).containsExactlyInAnyOrder(m1.getId(), m2.getId(), m3.getId(), m4.getId());
		//null builder
		MatchQuery blank = new MatchQuery.Builder().build();
		List<Match> resultBlankQuery = matchRepository.findAll(blank.toSpecification());
		assertThat(resultBlankQuery).extracting(Match::getId).containsExactlyInAnyOrder(m1.getId(), m2.getId(), m3.getId(), m4.getId());
	}
}
