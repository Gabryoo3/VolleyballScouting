package it.unifi.volleyballscouting.controller;

import it.unifi.volleyballscouting.config.SecurityConfig;
import it.unifi.volleyballscouting.dto.PlayerRosterDTO;
import it.unifi.volleyballscouting.dto.scouting.ScoutPageDTO;
import it.unifi.volleyballscouting.dto.scouting.ScoutRowDTO;
import it.unifi.volleyballscouting.dto.scouting.ScoutSetFormDTO;
import it.unifi.volleyballscouting.exception.BusinessRuleException;
import it.unifi.volleyballscouting.model.Coach;
import it.unifi.volleyballscouting.model.Match;
import it.unifi.volleyballscouting.model.Player;
import it.unifi.volleyballscouting.model.Team;
import it.unifi.volleyballscouting.security.AppUserDetails;
import it.unifi.volleyballscouting.service.PerformanceService;
import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.test.autoconfigure.web.servlet.WebMvcTest;
import org.springframework.context.annotation.Import;
import org.springframework.security.access.AccessDeniedException;
import org.springframework.test.context.ActiveProfiles;
import org.springframework.test.context.bean.override.mockito.MockitoBean;
import org.springframework.test.web.servlet.MockMvc;
import org.springframework.util.LinkedMultiValueMap;
import org.springframework.util.MultiValueMap;

import java.util.List;
import java.util.UUID;

import static it.unifi.volleyballscouting.model.TestData.*;
import static org.mockito.ArgumentMatchers.any;
import static org.mockito.ArgumentMatchers.anyInt;
import static org.mockito.Mockito.*;
import static org.springframework.security.test.web.servlet.request.SecurityMockMvcRequestPostProcessors.csrf;
import static org.springframework.security.test.web.servlet.request.SecurityMockMvcRequestPostProcessors.user;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.get;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.post;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.*;

@WebMvcTest(MatchScoutWebController.class)
@Import(SecurityConfig.class)
@ActiveProfiles("test")
public class MatchScoutWebControllerTest {

	@Autowired
	private MockMvc mockMvc;

	@MockitoBean
	private PerformanceService performanceService;

	private AppUserDetails coachPrincipal(Coach c) {
		return new AppUserDetails(c.getId(), c.getUsername(), c.getPassword(), "COACH");
	}

	private AppUserDetails randomReferee() {
		return new AppUserDetails(UUID.randomUUID(), "referee", "password", "REFEREE");
	}

	private ScoutPageDTO scoutPage(Match m, Team t, int setNumber, boolean alreadySent, List<PlayerRosterDTO> roster) {
		return new ScoutPageDTO(
				m.getId(),
				m.getTeamHome().getName(),
				m.getTeamGuest().getName(),
				t.getName(),
				setNumber,
				alreadySent,
				roster
		);
	}

	private MultiValueMap<String, String> scoutParams(ScoutSetFormDTO form) {
		MultiValueMap<String, String> params = new LinkedMultiValueMap<>();
		List<ScoutRowDTO> rows = form.rows();
		for (int i = 0; i < rows.size(); i++) {
			ScoutRowDTO r = rows.get(i);
			String prefix = "rows[" + i + "].";
			if (r.playerId() != null) {
				params.add(prefix + "playerId", r.playerId().toString());
			}
			params.add(prefix + "attackPoint", String.valueOf(r.attackPoint()));
			params.add(prefix + "attackInPlay", String.valueOf(r.attackInPlay()));
			params.add(prefix + "attackError", String.valueOf(r.attackError()));
			params.add(prefix + "servePoint", String.valueOf(r.servePoint()));
			params.add(prefix + "serveInPlay", String.valueOf(r.serveInPlay()));
			params.add(prefix + "serveError", String.valueOf(r.serveError()));
			params.add(prefix + "blockPoint", String.valueOf(r.blockPoint()));
			params.add(prefix + "blockInPlay", String.valueOf(r.blockInPlay()));
			params.add(prefix + "blockError", String.valueOf(r.blockError()));
			params.add(prefix + "receiveGood", String.valueOf(r.receiveGood()));
			params.add(prefix + "receiveError", String.valueOf(r.receiveError()));
			params.add(prefix + "digGood", String.valueOf(r.digGood()));
			params.add(prefix + "digError", String.valueOf(r.digError()));
		}
		return params;
	}

	//-------GET /matches/{matchId}/scout-------

	@Test
	void showScoutPage_ok() throws Exception {
		Match m = startedMatch();
		Team t = m.getTeamHome();
		Coach c = t.getCoach();
		Player p1 = playerOfTeam(t, 7);
		Player p2 = playerOfTeam(t, 12);
		List<PlayerRosterDTO> roster = List.of(PlayerRosterDTO.of(p1), PlayerRosterDTO.of(p2));
		ScoutPageDTO page = scoutPage(m, t, 1, false, roster);

		when(performanceService.getScoutPage(m.getId(), c.getId())).thenReturn(page);

		mockMvc.perform(get("/matches/{matchId}/scout", m.getId())
						.with(user(coachPrincipal(c))))
				.andExpect(status().isOk())
				.andExpect(view().name("scout/matchScouting"))
				.andExpect(model().attribute("scout", page))
				.andExpect(model().attribute("scoutForm", ScoutSetFormDTO.initRoster(roster)))
				.andExpect(model().attribute("formAction", "/matches/" + m.getId() + "/scout/sets/1"));
	}

	@Test
	void showScoutPage_wrongCoach() throws Exception {
		Match m = startedMatch();
		Coach strangerCoach = coachWithTeam();

		when(performanceService.getScoutPage(m.getId(), strangerCoach.getId()))
				.thenThrow(new AccessDeniedException("La tua squadra non gioca questa partita"));

		mockMvc.perform(get("/matches/{matchId}/scout", m.getId())
						.with(user(coachPrincipal(strangerCoach))))
				.andExpect(status().isForbidden());
	}

	@Test
	void showScoutPage_businessRuleException() throws Exception {
		Match m = startedMatch();
		Coach c = m.getTeamHome().getCoach();

		when(performanceService.getScoutPage(m.getId(), c.getId()))
				.thenThrow(new BusinessRuleException("La partita non è ancora iniziata"));

		mockMvc.perform(get("/matches/{matchId}/scout", m.getId())
						.with(user(coachPrincipal(c))))
				.andExpect(status().is3xxRedirection())
				.andExpect(redirectedUrl("/"))
				.andExpect(flash().attribute("errorMessage", "La partita non è ancora iniziata"));
	}

	@Test
	void showScoutPage_forbiddenRole() throws Exception {
		mockMvc.perform(get("/matches/{matchId}/scout", UUID.randomUUID())
						.with(user(randomReferee())))
				.andExpect(status().isForbidden());
		verifyNoInteractions(performanceService);
	}

	@Test
	void showScoutPage_anonymous() throws Exception {
		mockMvc.perform(get("/matches/{matchId}/scout", UUID.randomUUID()))
				.andExpect(status().is3xxRedirection())
				.andExpect(redirectedUrlPattern("**/login"));
		verifyNoInteractions(performanceService);
	}

	//-------POST /matches/{matchId}/scout/sets/{setNumber}-------

	@Test
	void sendSet_formErrors() throws Exception {
		Match m = startedMatch();
		Team t = m.getTeamHome();
		Coach c = t.getCoach();
		Player p = playerOfTeam(t, 7);
		ScoutPageDTO page = scoutPage(m, t, 1, false, List.of(PlayerRosterDTO.of(p)));

		ScoutRowDTO invalidRow = new ScoutRowDTO(null, -1, 0, 0, 0, 0, 0, 0, 0, 0, 0, 0, 0, 0);
		ScoutSetFormDTO invalidForm = new ScoutSetFormDTO(List.of(invalidRow));

		when(performanceService.getScoutPage(m.getId(), c.getId())).thenReturn(page);

		mockMvc.perform(post("/matches/{matchId}/scout/sets/{setNumber}", m.getId(), 1)
						.with(user(coachPrincipal(c)))
						.with(csrf())
						.params(scoutParams(invalidForm)))
				.andExpect(status().isOk())
				.andExpect(view().name("scout/matchScouting"))
				.andExpect(model().attributeHasFieldErrors("scoutForm", "rows[0].playerId", "rows[0].attackPoint"))
				.andExpect(model().attributeErrorCount("scoutForm", 2))
				.andExpect(model().attribute("scout", page))
				.andExpect(model().attribute("scoutForm", invalidForm))
				.andExpect(model().attribute("formAction", "/matches/" + m.getId() + "/scout/sets/1"));

		verify(performanceService, never()).saveSetScouting(any(), any(), anyInt(), any());
	}

	@Test
	void sendSet_businessRuleException() throws Exception {
		Match m = startedMatch();
		Team t = m.getTeamHome();
		Coach c = t.getCoach();
		Player p1 = playerOfTeam(t, 7);
		Player p2 = playerOfTeam(t, 12);
		ScoutPageDTO page = scoutPage(m, t, 1, true, List.of(PlayerRosterDTO.of(p1), PlayerRosterDTO.of(p2)));
		ScoutSetFormDTO form = scoutFormWithRow(p1, p2);

		doThrow(new BusinessRuleException("Il risultato è già stato inviato"))
				.when(performanceService).saveSetScouting(m.getId(), c.getId(), 1, form);
		when(performanceService.getScoutPage(m.getId(), c.getId())).thenReturn(page);

		mockMvc.perform(post("/matches/{matchId}/scout/sets/{setNumber}", m.getId(), 1)
						.with(user(coachPrincipal(c)))
						.with(csrf())
						.params(scoutParams(form)))
				.andExpect(status().isOk())
				.andExpect(view().name("scout/matchScouting"))
				.andExpect(model().attributeHasErrors("scoutForm"))
				.andExpect(model().attributeErrorCount("scoutForm", 1))
				.andExpect(model().attribute("scout", page))
				.andExpect(model().attribute("scoutForm", form))
				.andExpect(model().attribute("formAction", "/matches/" + m.getId() + "/scout/sets/1"));
	}

	@Test
	void sendSet_accessDenied_wrongCoach() throws Exception {
		Match m = startedMatch();
		Team t = m.getTeamHome();
		Coach strangerCoach = coachWithTeam();
		Player p1 = playerOfTeam(t, 7);
		Player p2 = playerOfTeam(t, 12);
		ScoutSetFormDTO form = scoutFormWithRow(p1, p2);

		doThrow(new AccessDeniedException("La tua squadra non gioca questa partita"))
				.when(performanceService).saveSetScouting(m.getId(), strangerCoach.getId(), 1, form);

		mockMvc.perform(post("/matches/{matchId}/scout/sets/{setNumber}", m.getId(), 1)
						.with(user(coachPrincipal(strangerCoach)))
						.with(csrf())
						.params(scoutParams(form)))
				.andExpect(status().isForbidden());
	}

	@Test
	void sendSet_successful() throws Exception {
		Match m = startedMatch();
		Team t = m.getTeamHome();
		Coach c = t.getCoach();
		Player p1 = playerOfTeam(t, 7);
		Player p2 = playerOfTeam(t, 12);
		ScoutSetFormDTO form = scoutFormWithRow(p1, p2);

		mockMvc.perform(post("/matches/{matchId}/scout/sets/{setNumber}", m.getId(), 2)
						.with(user(coachPrincipal(c)))
						.with(csrf())
						.params(scoutParams(form)))
				.andExpect(status().is3xxRedirection())
				.andExpect(redirectedUrl("/matches/" + m.getId() + "/scout"))
				.andExpect(flash().attribute("successMessage", "Statistiche del set 2 inviate"));

		verify(performanceService).saveSetScouting(m.getId(), c.getId(), 2, form);
		verify(performanceService, never()).getScoutPage(any(), any());
	}

	@Test
	void sendSet_forbiddenRole() throws Exception {
		mockMvc.perform(post("/matches/{matchId}/scout/sets/{setNumber}", UUID.randomUUID(), 1)
						.with(user(randomReferee()))
						.with(csrf()))
				.andExpect(status().isForbidden());
		verifyNoInteractions(performanceService);
	}
}