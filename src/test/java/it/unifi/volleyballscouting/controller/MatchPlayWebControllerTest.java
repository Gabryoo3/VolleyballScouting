package it.unifi.volleyballscouting.controller;


import it.unifi.volleyballscouting.config.SecurityConfig;
import it.unifi.volleyballscouting.dto.stats.GameSetDTO;
import it.unifi.volleyballscouting.exception.BusinessRuleException;
import it.unifi.volleyballscouting.model.Match;
import it.unifi.volleyballscouting.model.Referee;
import it.unifi.volleyballscouting.security.AppUserDetails;
import it.unifi.volleyballscouting.service.MatchService;
import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.test.autoconfigure.web.servlet.WebMvcTest;
import org.springframework.context.annotation.Import;
import org.springframework.security.access.AccessDeniedException;
import org.springframework.security.test.context.support.WithMockUser;
import org.springframework.test.context.ActiveProfiles;
import org.springframework.test.context.bean.override.mockito.MockitoBean;
import org.springframework.test.web.servlet.MockMvc;

import java.time.LocalDateTime;
import java.time.temporal.ChronoUnit;
import java.util.List;

import static it.unifi.volleyballscouting.model.TestData.*;
import static org.mockito.Mockito.*;
import static org.springframework.security.test.web.servlet.request.SecurityMockMvcRequestPostProcessors.csrf;
import static org.springframework.security.test.web.servlet.request.SecurityMockMvcRequestPostProcessors.user;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.get;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.post;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.*;

@WebMvcTest(MatchPlayWebController.class)
@Import(SecurityConfig.class)
@ActiveProfiles("test")

public class MatchPlayWebControllerTest {

	@Autowired
	private MockMvc mockMvc;
	@MockitoBean
	private MatchService matchService;

	private AppUserDetails refereePrincipal(Referee r){
		return new AppUserDetails(r.getId(), r.getUsername(), r.getPassword(), "REFEREE");
	}

	//------GET /referees/matches-------------
	@Test
	void refereeMatches() throws Exception{
		Match m = matchAt(LocalDateTime.now().plusDays(1).truncatedTo(ChronoUnit.MINUTES));
		Referee r = m.getReferee();
		when(matchService.findAssignedTo(r.getId())).thenReturn(List.of(m));

		mockMvc.perform(get("/referees/matches").with(user(refereePrincipal(r))))
				.andExpect(status().isOk())
				.andExpect(view().name("referee/matches"))
				.andExpect(model().attribute("matches", List.of(m)));
	}
	@WithMockUser(roles = "ADMIN")
	@Test
	void refereeMatches_accessDenied() throws Exception{
		mockMvc.perform(get("/referees/matches"))
				.andExpect(status().isForbidden());
	}
	//------GET /matches/{matchId}/play-----------
	@Test
	void playForm() throws Exception{
		Match m = matchAt(LocalDateTime.now().plusDays(1).truncatedTo(ChronoUnit.MINUTES));
		Referee r = m.getReferee();
		when(matchService.findRefereedBy(m.getId(), r.getId())).thenReturn(m);

		mockMvc.perform(get("/matches/{matchId}/play", m.getId()).with(user(refereePrincipal(r))))
				.andExpect(status().isOk())
				.andExpect(view().name("referee/play"))
				.andExpect(model().attribute("match", m))
				.andExpect(model().attribute("currentSet", m.getCurrentSet()))
				.andExpect(model().attribute("scoreForm", GameSetDTO.empty()));
	}
	@Test
	void playForm_matchWrongReferee() throws Exception{
		Match m = matchAt(LocalDateTime.now().plusDays(1).truncatedTo(ChronoUnit.MINUTES));
		Referee r = refereeTemplate();
		when(matchService.findRefereedBy(m.getId(), r.getId()))
				.thenThrow(new AccessDeniedException("Non sei l'arbitro di questa partita"));

		mockMvc.perform(get("/matches/{matchId}/play", m.getId()).with(user(refereePrincipal(r))))
				.andExpect(status().isForbidden());
	}
	@WithMockUser(roles = "ADMIN")
	@Test
	void playForm_accessDenied() throws Exception{
		Match m = matchAt(LocalDateTime.now().plusDays(1).truncatedTo(ChronoUnit.MINUTES));
		mockMvc.perform(get("/matches/{matchId}/play", m.getId()))
				.andExpect(status().isForbidden());
	}
	@Test
	void playForm_startedMatch() throws Exception {
		Match m = startedMatch();
		Referee r = m.getReferee();
		when(matchService.findRefereedBy(m.getId(), r.getId())).thenReturn(m);

		mockMvc.perform(get("/matches/{matchId}/play", m.getId())
						.with(user(refereePrincipal(r))))
				.andExpect(status().isOk())
				.andExpect(view().name("referee/play"))
				.andExpect(model().attribute("match", m))
				.andExpect(model().attribute("currentSet", m.getCurrentSet()))
				.andExpect(model().attribute("scoreForm", GameSetDTO.empty()));
	}
	//----------POST /matches/{matchId}/play---------
	@Test
	void play_businessRuleException() throws Exception{
		Match m = matchAt(LocalDateTime.now().plusDays(1).truncatedTo(ChronoUnit.MINUTES));
		Referee r = refereeTemplate();
		doThrow(new BusinessRuleException("È ancora troppo presto per avviare la partita"))
				.when(matchService).start(m.getId(), r.getId());

		mockMvc.perform(post("/matches/{matchId}/play", m.getId())
				.with(user(refereePrincipal(r)))
				.with(csrf()))
				.andExpect(status().is3xxRedirection())
				.andExpect(redirectedUrl("/matches/" + m.getId() + "/play"))
				.andExpect(flash().attribute("errorMessage", "È ancora troppo presto per avviare la partita"));
	}
	@Test
	void play_successful() throws Exception{
		Match m = matchAt(LocalDateTime.now().plusDays(1).truncatedTo(ChronoUnit.MINUTES));
		Referee r = refereeTemplate();

		mockMvc.perform(post("/matches/{matchId}/play", m.getId())
						.with(user(refereePrincipal(r)))
						.with(csrf()))
				.andExpect(status().is3xxRedirection())
				.andExpect(redirectedUrl("/matches/" + m.getId() + "/play"))
				.andExpect(flash().attribute("successMessage", "Match avviato con successo!"));
		verify(matchService).start(m.getId(), r.getId());
	}
	//--------POST /matches/{matchId}/sets/{setNumber}/close-------------
	@Test
	void closeSet_formErrors() throws Exception{
		Match m = matchAt(LocalDateTime.now().plusDays(1).truncatedTo(ChronoUnit.MINUTES));
		Referee r = refereeTemplate();
		int homePoints = -2, guestPoints = -3;
		int setNumber = 1;
		when(matchService.findRefereedBy(m.getId(), r.getId())).thenReturn(m);

		mockMvc.perform(post("/matches/{matchId}/sets/{setNumber}/close", m.getId(), setNumber)
				.with(user(refereePrincipal(r)))
				.with(csrf())
				.param("teamHomePoints", String.valueOf(homePoints))
				.param("teamGuestPoints", String.valueOf(guestPoints)))
				.andExpect(status().isOk())
				.andExpect(view().name("referee/play"))
				.andExpect(model().attributeHasFieldErrors("scoreForm", "teamHomePoints",
						"teamGuestPoints"))
				.andExpect(model().attributeErrorCount("scoreForm", 2))
				.andExpect(model().attribute("match", m))
				.andExpect(model().attribute("scoreForm", new GameSetDTO(homePoints, guestPoints)));
		verify(matchService,never()).closeSet(any(),any(),anyInt(), anyInt(), anyInt());
	}
	@Test
	void closeSet_businessRuleException() throws Exception{
		Match m = matchAt(LocalDateTime.now().plusDays(1).truncatedTo(ChronoUnit.MINUTES));
		Referee r = refereeTemplate();
		int homePoints = 25, guestPoints = 14;
		int setNumber = 1;
		when(matchService.findRefereedBy(m.getId(), r.getId())).thenReturn(m);
		doThrow(new BusinessRuleException("Il set indicato non è quello in corso")).
				when(matchService).closeSet(m.getId(), r.getId(), setNumber, homePoints, guestPoints);

		mockMvc.perform(post("/matches/{matchId}/sets/{setNumber}/close", m.getId(), setNumber)
						.with(user(refereePrincipal(r)))
						.with(csrf())
						.param("teamHomePoints", String.valueOf(homePoints))
						.param("teamGuestPoints", String.valueOf(guestPoints)))
				.andExpect(status().isOk())
				.andExpect(view().name("referee/play"))
				.andExpect(model().attributeHasErrors("scoreForm"))
				.andExpect(model().attributeErrorCount("scoreForm", 1))
				.andExpect(model().attribute("match", m))
				.andExpect(model().attribute("scoreForm", new GameSetDTO(homePoints, guestPoints)));
	}

	@Test
	void closeSet_successful() throws Exception{
		Match m = matchAt(LocalDateTime.now().plusDays(1).truncatedTo(ChronoUnit.MINUTES));
		Referee r = refereeTemplate();
		int homePoints = 25, guestPoints = 14;
		int setNumber = 1;

		mockMvc.perform(post("/matches/{matchId}/sets/{setNumber}/close", m.getId(), setNumber)
						.with(user(refereePrincipal(r)))
						.with(csrf())
						.param("teamHomePoints", String.valueOf(homePoints))
						.param("teamGuestPoints", String.valueOf(guestPoints)))
				.andExpect(status().is3xxRedirection())
				.andExpect(redirectedUrl("/matches/" + m.getId() + "/play"))
				.andExpect(flash().attribute("successMessage", "Set " + setNumber + " chiuso"));
		verify(matchService).closeSet(m.getId(), r.getId(), setNumber, homePoints, guestPoints);
	}
	@Test
	@WithMockUser(roles = "PLAYER")
	void closeSet_accessDenied() throws Exception{
		Match m = matchAt(LocalDateTime.now().plusDays(1).truncatedTo(ChronoUnit.MINUTES));
		int homePoints = 25, guestPoints = 14;
		int setNumber = 1;

		mockMvc.perform(post("/matches/{matchId}/sets/{setNumber}/close", m.getId(), setNumber)
				.with(csrf())
				.param("teamHomePoints", String.valueOf(homePoints))
				.param("teamGuestPoints", String.valueOf(guestPoints)))
				.andExpect(status().isForbidden());
	}
}
