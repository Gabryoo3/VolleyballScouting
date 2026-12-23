package it.unifi.volleyballscouting.controller;


import it.unifi.volleyballscouting.config.SecurityConfig;
import it.unifi.volleyballscouting.dto.forms.MatchFormDTO;
import it.unifi.volleyballscouting.exception.BusinessRuleException;
import it.unifi.volleyballscouting.model.Coach;
import it.unifi.volleyballscouting.model.Match;
import it.unifi.volleyballscouting.model.Referee;
import it.unifi.volleyballscouting.model.Team;
import it.unifi.volleyballscouting.security.AppUserDetails;
import it.unifi.volleyballscouting.service.MatchService;
import it.unifi.volleyballscouting.service.PerformanceService;
import it.unifi.volleyballscouting.service.RefereeService;
import it.unifi.volleyballscouting.service.TeamService;
import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.test.autoconfigure.web.servlet.WebMvcTest;
import org.springframework.context.annotation.Import;
import org.springframework.security.test.context.support.WithMockUser;
import org.springframework.test.context.ActiveProfiles;
import org.springframework.test.context.bean.override.mockito.MockitoBean;
import org.springframework.test.web.servlet.MockMvc;

import java.time.LocalDateTime;
import java.time.format.DateTimeFormatter;
import java.time.temporal.ChronoUnit;
import java.util.UUID;

import static it.unifi.volleyballscouting.model.TestData.*;
import static org.mockito.Mockito.*;
import static org.springframework.security.test.web.servlet.request.SecurityMockMvcRequestPostProcessors.csrf;
import static org.springframework.security.test.web.servlet.request.SecurityMockMvcRequestPostProcessors.user;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.get;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.post;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.*;

@WebMvcTest(MatchWebController.class)
@Import(SecurityConfig.class)
@WithMockUser(roles = "ADMIN")
@ActiveProfiles("test")
public class MatchWebControllerTest {

	@Autowired
	private MockMvc mockMvc;
	@MockitoBean
	private MatchService matchService;
	@MockitoBean
	private TeamService teamService;
	@MockitoBean
	private RefereeService refereeService;
	@MockitoBean
	private PerformanceService performanceService;

	private AppUserDetails randomReferee() {
		return new AppUserDetails(UUID.randomUUID(),"user", "passw", "REFEREE" );
	}

	//-------GET /matches/new------------
	@Test
	void showCreateForm() throws Exception{
		mockMvc.perform(get("/matches/new"))
				.andExpect(status().isOk())
				.andExpect(view().name("matches/form"))
				.andExpect(model().attribute("matchForm", MatchFormDTO.empty()))
				.andExpect(model().attribute("formAction", "/matches/create"))
				.andExpect(model().attributeExists("teams", "referee"));
	}
	@Test
	void showCreateForm_accessDenied() throws Exception{
		mockMvc.perform(get("/matches/new").with(user(randomReferee())))
				.andExpect(status().isForbidden());
	}
	//-------POST /matches/create---------------
	@Test
	void createMatch_formErrors() throws Exception{
		String pastDate = LocalDateTime.now().minusDays(1)
				.truncatedTo(ChronoUnit.MINUTES)
				.format(DateTimeFormatter.ISO_LOCAL_DATE_TIME);
		mockMvc.perform(post("/matches/create")
				.with(csrf())
				.param("teamGuestId", UUID.randomUUID().toString())
				.param("matchDateTime", pastDate))
				.andExpect(status().isOk())
				.andExpect(view().name("matches/form"))
				.andExpect(model().attributeErrorCount("matchForm", 3))
				.andExpect(model().attributeHasFieldErrors("matchForm", "matchDateTime", "teamHomeId",
						"refereeId"))
				.andExpect(model().attribute("formAction", "/matches/create"));
		verifyNoInteractions(matchService);
	}
	@Test
	void createMatch_businessRuleException() throws Exception{
		LocalDateTime futureDate = LocalDateTime.now().plusDays(1).truncatedTo(ChronoUnit.MINUTES);
		when(matchService.save(any())).thenThrow(new BusinessRuleException("L'arbitro ha già una partita nella fascia oraria"));
		mockMvc.perform(post("/matches/create")
						.with(csrf())
						.param("teamHomeId", UUID.randomUUID().toString())
						.param("teamGuestId", UUID.randomUUID().toString())
						.param("refereeId", UUID.randomUUID().toString())
						.param("matchDateTime", futureDate.toString()))
				.andExpect(status().isOk())
				.andExpect(view().name("matches/form"))
				.andExpect(model().attributeErrorCount("matchForm", 1))
				.andExpect(model().attributeHasErrors("matchForm"))
				.andExpect(model().attribute("formAction", "/matches/create"));
	}
	@Test
	void createMatch_correctSave() throws Exception{
		LocalDateTime futureDate = LocalDateTime.now().plusDays(1).truncatedTo(ChronoUnit.MINUTES);
		Coach c1 = coachWithTeam();
		Coach c2 = coachWithTeam();
		Team t1 = c1.getTeam();
		Team t2 = c2.getTeam();
		Referee r = refereeTemplate();
		mockMvc.perform(post("/matches/create")
						.with(csrf())
						.param("teamHomeId", t1.getId().toString())
						.param("teamGuestId", t2.getId().toString())
						.param("refereeId", r.getId().toString())
						.param("matchDateTime", futureDate.toString()))
				.andExpect(status().is3xxRedirection())
				.andExpect(redirectedUrl("/matches/list"))
				.andExpect(flash().attribute("successMessage", "Match creato con successo!"));
		verify(matchService).save(new MatchFormDTO(t1.getId(), t2.getId(), r.getId(), futureDate));
	}
	//--------GET /matches/{matchId}/edit-------
	@Test
	void showEditForm() throws Exception{
		Match m = matchAt(LocalDateTime.now().plusHours(1).truncatedTo(ChronoUnit.MINUTES));
		when(matchService.findById(m.getId())).thenReturn(m);

		mockMvc.perform(get("/matches/{matchId}/edit", m.getId()))
				.andExpect(status().isOk())
				.andExpect(view().name("matches/form"))
				.andExpect(model().attribute("matchForm", MatchFormDTO.fromEntity(m)))
				.andExpect(model().attribute("formAction", "/matches/" + m.getId() + "/recreate"));
	}
	//--------POST /matches/{matchId}/recreate---------
	@Test
	void recreateMatch_fieldErrors() throws Exception{
		Match m = matchAt(LocalDateTime.now().plusHours(1).truncatedTo(ChronoUnit.MINUTES));
		String pastDate = LocalDateTime.now().minusDays(1)
				.truncatedTo(ChronoUnit.MINUTES)
				.format(DateTimeFormatter.ISO_LOCAL_DATE_TIME);
		mockMvc.perform(post("/matches/{matchId}/recreate", m.getId())
				.with(csrf())
				.param("matchDateTime", pastDate))
				.andExpect(status().isOk())
				.andExpect(view().name("matches/form"))
				.andExpect(model().attributeHasFieldErrors("matchForm", "refereeId", "matchDateTime"))
				.andExpect(model().attributeErrorCount("matchForm", 2))
				.andExpect(model().attribute("formAction", "/matches/" + m.getId() + "/recreate"));
		verifyNoInteractions(matchService);
	}
	@Test
	void recreateMatch_businessRuleException() throws Exception{
		Match m = matchAt(LocalDateTime.now().plusHours(1).truncatedTo(ChronoUnit.MINUTES));
		String futureDate = LocalDateTime.now().plusDays(1)
				.truncatedTo(ChronoUnit.MINUTES)
				.format(DateTimeFormatter.ISO_LOCAL_DATE_TIME);
		Referee r = refereeTemplate();
		when(matchService.recreate(any(), any())).thenThrow(new BusinessRuleException("L'arbitro ha già una partita nella fascia oraria"));

		mockMvc.perform(post("/matches/{matchId}/recreate", m.getId())
				.with(csrf())
				.param("refereeId", r.getId().toString())
				.param("matchDateTime", futureDate))
				.andExpect(status().isOk())
				.andExpect(view().name("matches/form"))
				.andExpect(model().attributeHasErrors("matchForm"))
				.andExpect(model().attributeErrorCount("matchForm", 1))
				.andExpect(model().attribute("formAction", "/matches/" + m.getId() + "/recreate"));
	}
	@Test
	void recreateMatch_success() throws Exception{
		LocalDateTime futureDateTime = LocalDateTime.now().plusDays(1)
				.truncatedTo(ChronoUnit.MINUTES);
		Match mOld = matchAt(LocalDateTime.now().plusHours(1).truncatedTo(ChronoUnit.MINUTES));
		Match mNew = matchAt(futureDateTime);
		Referee r = refereeTemplate();
		when(matchService.recreate(eq(mOld.getId()), any())).thenReturn(mNew);
		mockMvc.perform(post("/matches/{matchId}/recreate", mOld.getId())
						.with(csrf())
						.param("refereeId", r.getId().toString())
						.param("matchDateTime", futureDateTime.format(DateTimeFormatter.ISO_LOCAL_DATE_TIME)))
				.andExpect(status().is3xxRedirection())
				.andExpect(redirectedUrl("/matches/" + mNew.getId() + "/details"))
				.andExpect(flash().attribute("successMessage", "La partita è stata ricreata"));
		verify(matchService).recreate(mOld.getId(), new MatchFormDTO(null,
				null, r.getId(),futureDateTime));
	}


}
