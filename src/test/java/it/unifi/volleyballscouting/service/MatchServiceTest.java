package it.unifi.volleyballscouting.service;


import it.unifi.volleyballscouting.dto.details.MatchDetailsDTO;
import it.unifi.volleyballscouting.dto.details.SetDetailsDTO;
import it.unifi.volleyballscouting.dto.forms.MatchFormDTO;
import it.unifi.volleyballscouting.exception.BusinessRuleException;
import it.unifi.volleyballscouting.exception.ResourceNotFoundException;
import it.unifi.volleyballscouting.model.*;
import it.unifi.volleyballscouting.repository.MatchRepository;
import it.unifi.volleyballscouting.repository.PerformanceRepository;

import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.extension.ExtendWith;
import org.junit.jupiter.params.ParameterizedTest;
import org.junit.jupiter.params.provider.CsvSource;
import org.junit.jupiter.params.provider.ValueSource;
import org.mockito.InOrder;
import org.mockito.InjectMocks;
import org.mockito.Mock;
import org.mockito.junit.jupiter.MockitoExtension;
import org.springframework.security.access.AccessDeniedException;

import static org.assertj.core.api.Assertions.assertThat;
import static org.assertj.core.api.Assertions.assertThatThrownBy;
import static org.mockito.Mockito.*;


import java.time.LocalDate;
import java.time.LocalDateTime;
import java.util.Optional;
import java.util.UUID;

import static it.unifi.volleyballscouting.model.TestData.*;

@ExtendWith(MockitoExtension.class)
public class MatchServiceTest {
	@Mock private MatchRepository matchRepository;
	@Mock private TeamService teamService;
	@Mock private RefereeService refereeService;
	@Mock private PerformanceRepository performanceRepository;

	@InjectMocks MatchService matchService;

	//-----------------MATCH START TESTS-----------------------------------
	@Test
	void matchStartedBeforeDate(){
		Match m = matchAt(LocalDateTime.now().plusHours(2));
		when(matchRepository.findById(m.getId())).thenReturn(Optional.of(m));
		assertThatThrownBy(() -> matchService.start(m.getId(), m.getReferee().getId())).isInstanceOf(BusinessRuleException.class)
				.hasMessageContaining("È ancora troppo presto per avviare la partita");
	}
	@Test
	void matchStartedAfterDate(){
		Match m = matchAt(LocalDateTime.now().minusHours(2));
		when(matchRepository.findById(m.getId())).thenReturn(Optional.of(m));
		assertThatThrownBy(() -> matchService.start(m.getId(), m.getReferee().getId())).isInstanceOf(BusinessRuleException.class)
				.hasMessageContaining("Il tempo massimo per avviare la partita è scaduto");
	}
	@Test
	void matchStartedRightDate(){
		Match m = matchAt(LocalDateTime.now().minusMinutes(2));
		when(matchRepository.findById(m.getId())).thenReturn(Optional.of(m));
		matchService.start(m.getId(), m.getReferee().getId());
		assertThat(m.getCurrentSet()).isNotNull();
		assertThat(m.getCurrentSet().getSetNumber()).isEqualTo(1);
	}
	@Test
	void wrongRefereeInStart(){ //shared for every other method using findRefereedBy
		Referee wrongRef = assignId(new Referee("Saverio", "Romanotti", "savmanref", "test4321", LocalDate.of(1970, 5, 23)));
		Match m = newMatch();
		when(matchRepository.findById(m.getId())).thenReturn(Optional.of(m));
		assertThatThrownBy(() -> matchService.start(m.getId(), wrongRef.getId())).isInstanceOf(AccessDeniedException.class)
				.hasMessageContaining("Non sei l'arbitro di questa partita");
	}
	@Test
	void notExistingMatch(){ //shared for every other method using findRefereedBy
		Match m = newMatch();
		when(matchRepository.findById(m.getId())).thenReturn(Optional.empty());
		assertThatThrownBy(() -> matchService.start(m.getId(), m.getReferee().getId())).isInstanceOf(ResourceNotFoundException.class)
				.hasMessageContaining("Partita non trovata");
	}


	//---------------------CLOSE SET---------------------------------
	@Test
	void closeSetInNotStartedMatch(){
		Match m = newMatch();
		when(matchRepository.findById(m.getId())).thenReturn(Optional.of(m));
		assertThatThrownBy(() -> matchService.closeSet(m.getId(), m.getReferee().getId(),1, 25, 13))
				.isInstanceOf(BusinessRuleException.class).hasMessageContaining("Il set indicato non è quello in corso");
	}
	@Test
	void closeWrongSet(){
		Match m = startedMatch();
		when(matchRepository.findById(m.getId())).thenReturn(Optional.of(m));
		assertThatThrownBy(() -> matchService.closeSet(m.getId(), m.getReferee().getId(),2, 25, 13))
				.isInstanceOf(BusinessRuleException.class).hasMessageContaining("Il set indicato non è quello in corso");
	}
	@Test
	void correctlyCloseSet(){
		Match m = startedMatch();
		when(matchRepository.findById(m.getId())).thenReturn(Optional.of(m));
		matchService.closeSet(m.getId(), m.getReferee().getId(), m.getCurrentSet().getSetNumber(), 25, 13);
		GameSet first= m.getSets().getFirst();
		assertThat(first.getTeamHomePoints()).isEqualTo(25);
		assertThat(first.getTeamGuestPoints()).isEqualTo(13);
		assertThat(m.getCurrentSet().getSetNumber()).isEqualTo(2);
	}
	@Test
	void wrongRefereeInClose(){ //shared for every other method using findRefereedBy
		Referee wrongRef = assignId(new Referee("Saverio", "Romanotti", "savmanref", "test4321", LocalDate.of(1970, 5, 23)));
		Match m = startedMatch();
		when(matchRepository.findById(m.getId())).thenReturn(Optional.of(m));
		assertThatThrownBy(() -> matchService.closeSet(m.getId(), wrongRef.getId(), m.getCurrentSet().getSetNumber(), 25, 13)).isInstanceOf(AccessDeniedException.class)
				.hasMessageContaining("Non sei l'arbitro di questa partita");
	}


	//------------------------------SAVE TEST----------------------------------
	@Test
	void sameTeamInMatchSave(){
		Address homeAddress = new Address("Roma", "Firenze", "50555");
		Coach homeCoach = assignId(new Coach("Giulio", "Bianchi", "giubia", "test1234", LocalDate.of(1990, 10, 23)));
		Referee ref = assignId(new Referee("Giulio", "Romanotti", "giuromanref", "test4321", LocalDate.of(1970, 5, 23)));
		Team home = assignId(new Team("CasaRosa", homeAddress, homeCoach));
		homeCoach.setTeam(home);
		MatchFormDTO form = new MatchFormDTO(home.getId(), home.getId(), ref.getId(), LocalDateTime.now().plusDays(1) );
		assertThatThrownBy(() -> matchService.save(form)).isInstanceOf(BusinessRuleException.class)
				.hasMessageContaining("Non si può impostare una squadra contro se stessa");
	}
	@Test
	void matchOverlapReferee(){
		MatchFormDTO form = matchTemplateForm();
		LocalDateTime dt = form.matchDateTime();
		when(matchRepository.existsByRefereeIdAndMatchDateTimeAfterAndMatchDateTimeBefore(form.refereeId(), dt.minusHours(3), dt.plusHours(3))).thenReturn(true);
		assertThatThrownBy(() -> matchService.save(form)).isInstanceOf(BusinessRuleException.class)
				.hasMessageContaining("L'arbitro ha già una partita nella fascia oraria");
		verify(matchRepository, never()).save(any());
	}
	@Test
	void matchOverlapTeamHome(){
		MatchFormDTO form = matchTemplateForm();
		LocalDateTime dt = form.matchDateTime();
		when(matchRepository.existsByTeamIdAndMatchDateTimeAfterAndMatchDateTimeBefore(form.teamHomeId(), dt.minusHours(4), dt.plusHours(4))).thenReturn(true);
		assertThatThrownBy(() -> matchService.save(form)).isInstanceOf(BusinessRuleException.class)
				.hasMessageContaining("La squadra di casa ha già una partita nella fascia oraria");
		verify(matchRepository, never()).save(any());
	}
	@Test
	void matchOverlapTeamGuest(){
		MatchFormDTO form = matchTemplateForm();
		LocalDateTime dt = form.matchDateTime();
		when(matchRepository.existsByTeamIdAndMatchDateTimeAfterAndMatchDateTimeBefore(form.teamHomeId(), dt.minusHours(4), dt.plusHours(4))).thenReturn(false);
		when(matchRepository.existsByTeamIdAndMatchDateTimeAfterAndMatchDateTimeBefore(form.teamGuestId(), dt.minusHours(4), dt.plusHours(4))).thenReturn(true);
		assertThatThrownBy(() -> matchService.save(form)).isInstanceOf(BusinessRuleException.class)
				.hasMessageContaining("La squadra ospite ha già una partita nella fascia oraria");
		verify(matchRepository, never()).save(any());
	}
	@Test
	void correctSave(){
		Match m = newMatch();
		Team home = m.getTeamHome();
		Team guest = m.getTeamGuest();
		Referee ref = m.getReferee();
		LocalDateTime dt = LocalDateTime.now().plusDays(1);
		MatchFormDTO form = new MatchFormDTO(home.getId(), guest.getId(), ref.getId(), dt);

		when(matchRepository.existsByRefereeIdAndMatchDateTimeAfterAndMatchDateTimeBefore(form.refereeId(), dt.minusHours(3), dt.plusHours(3))).thenReturn(false);
		when(matchRepository.existsByTeamIdAndMatchDateTimeAfterAndMatchDateTimeBefore(form.teamHomeId(), dt.minusHours(4), dt.plusHours(4))).thenReturn(false);
		when(matchRepository.existsByTeamIdAndMatchDateTimeAfterAndMatchDateTimeBefore(form.teamGuestId(), dt.minusHours(4), dt.plusHours(4))).thenReturn(false);

		when(teamService.findById(home.getId())).thenReturn(home);
		when(teamService.findById(guest.getId())).thenReturn(guest);
		when(refereeService.findById(ref.getId())).thenReturn(ref);
		when(matchRepository.save(any(Match.class))).thenAnswer(i -> i.getArgument(0));
		Match saved = matchService.save(form);

		assertThat(saved.getTeamHome()).isSameAs(home);
		assertThat(saved.getTeamGuest()).isSameAs(guest);
		assertThat(saved.getReferee()).isSameAs(ref);
		assertThat(saved.getMatchDateTime()).isEqualTo(dt);
		assertThat(saved.getAddress()).isSameAs(home.getAddress());
		verify(matchRepository).save(any(Match.class));
	}

	//--------------------DELETE/RECREATE TEST-------------------------
	@Test
	void deleteRunningMatch(){
		Match m = startedMatch();
		when(matchRepository.findById(m.getId())).thenReturn(Optional.of(m));
		assertThatThrownBy(() -> matchService.delete(m.getId())).isInstanceOf(BusinessRuleException.class)
				.hasMessageContaining("La partita è già iniziata");
		verify(matchRepository, never()).delete(any(Match.class));
	}
	@Test
	void deleteSuccessful(){
		Match m = newMatch();
		when(matchRepository.findById(m.getId())).thenReturn(Optional.of(m));
		matchService.delete(m.getId());
		verify(matchRepository).delete(m);
	}
	@Test
	void recreateMatch(){
		Match m = newMatch();
		Team home = m.getTeamHome();
		Team guest = m.getTeamGuest();
		Referee ref = m.getReferee();
		LocalDateTime dt = LocalDateTime.now().plusDays(1);
		MatchFormDTO form = new MatchFormDTO(home.getId(), guest.getId(), ref.getId(), dt);

		when(matchRepository.existsByRefereeIdAndMatchDateTimeAfterAndMatchDateTimeBefore(form.refereeId(), dt.minusHours(3), dt.plusHours(3))).thenReturn(false);
		when(matchRepository.existsByTeamIdAndMatchDateTimeAfterAndMatchDateTimeBefore(form.teamHomeId(), dt.minusHours(4), dt.plusHours(4))).thenReturn(false);
		when(matchRepository.existsByTeamIdAndMatchDateTimeAfterAndMatchDateTimeBefore(form.teamGuestId(), dt.minusHours(4), dt.plusHours(4))).thenReturn(false);
		when(matchRepository.findById(m.getId())).thenReturn(Optional.of(m));

		when(teamService.findById(home.getId())).thenReturn(home);
		when(teamService.findById(guest.getId())).thenReturn(guest);
		when(refereeService.findById(ref.getId())).thenReturn(ref);

		when(matchRepository.save(any(Match.class))).thenAnswer(i -> i.getArgument(0));
		Match created = matchService.recreate(m.getId(), form);

		InOrder inOrder = inOrder(matchRepository);
		inOrder.verify(matchRepository).delete(m);
		inOrder.verify(matchRepository).flush();
		inOrder.verify(matchRepository).save(any(Match.class));

		assertThat(created.getTeamHome()).isSameAs(home);
		assertThat(created.getMatchDateTime()).isSameAs(dt);
	}
	@Test
	void recreateStartedMatch(){
		Match m = startedMatch();
		MatchFormDTO form = new MatchFormDTO(m.getTeamHome().getId(), m.getTeamGuest().getId(),
				m.getReferee().getId(), LocalDateTime.now().plusDays(1));
		when(matchRepository.findById(m.getId())).thenReturn(Optional.of(m));

		assertThatThrownBy(() -> matchService.recreate(m.getId(), form)).isInstanceOf(BusinessRuleException.class)
				.hasMessageContaining("La partita è già iniziata");

		verify(matchRepository, never()).delete(any(Match.class));
		verify(matchRepository, never()).flush();
		verify(matchRepository, never()).save(any());
	}

	//-------------GET DETAILS TEST--------------
	@Test
	void canScoutForAnonymous(){
		Match m = startedMatch();
		when(matchRepository.findById(m.getId())).thenReturn(Optional.of(m));
		assertThat(matchService.getDetails(m.getId(), null).canScout()).isFalse();
	}

	@ParameterizedTest
	@ValueSource(booleans = {true, false})
	void canScoutForCoachesNotStartedMatch(boolean homeCoach){
		Match m = newMatch();
		when(matchRepository.findById(m.getId())).thenReturn(Optional.of(m));
		Team t = homeCoach ? m.getTeamHome() : m.getTeamGuest();

		assertThat(matchService.getDetails(m.getId(), t.getCoach().getId()).canScout()).isFalse();
	}

	@ParameterizedTest
	@ValueSource(booleans = {true, false})
	void canScoutForCoaches(boolean homeCoach){
		Match m = startedMatch();
		when(matchRepository.findById(m.getId())).thenReturn(Optional.of(m));
		Team t = homeCoach ? m.getTeamHome() : m.getTeamGuest();

		assertThat(matchService.getDetails(m.getId(), t.getCoach().getId()).canScout()).isTrue();
	}

	@Test
	void canScoutForRandom(){
		Match m = startedMatch();
		when(matchRepository.findById(m.getId())).thenReturn(Optional.of(m));
		assertThat(matchService.getDetails(m.getId(), UUID.randomUUID()).canScout()).isFalse();
	}

	@ParameterizedTest
	@CsvSource({
			"false, true",    // can scout: last set not sent
			"true,  false"    // can't scout: last set alreadySent
	})
	void canScoutOnFinishedMatch(boolean alreadySent, boolean expectedCanScout){
		Match m = startedMatch();
		m.closeCurrentSet(25, 10);
		m.closeCurrentSet(25, 10);
		m.closeCurrentSet(25, 10);
		GameSet last = assignId(m.getCurrentSet());
		Team team = m.getTeamHome();

		when(matchRepository.findById(m.getId())).thenReturn(Optional.of(m));
		when(performanceRepository.existsByTeamIdAndGameSetId(team.getId(), last.getId())).thenReturn(alreadySent);

		assertThat(matchService.getDetails(m.getId(), team.getCoach().getId()).canScout()).isEqualTo(expectedCanScout);
	}

	@Test
	void detailsListOnlyWithFinishedSets(){
		Match m = startedMatch();
		m.closeCurrentSet(25,13);
		when(matchRepository.findById(m.getId())).thenReturn(Optional.of(m));

		MatchDetailsDTO dto = matchService.getDetails(m.getId(), null);
		assertThat(dto.started()).isTrue();
		assertThat(dto.finished()).isFalse();
		assertThat(dto.sets()).hasSize(1);
		SetDetailsDTO s = dto.sets().getFirst();
		assertThat(s.teamHomePoints()).isEqualTo(25);
		assertThat(s.teamGuestPoints()).isEqualTo(13);
		assertThat(s.setNumber()).isEqualTo(1);
		assertThat(dto.homeScore()).isEqualTo(1);
		assertThat(dto.guestScore()).isEqualTo(0);
	}
}
