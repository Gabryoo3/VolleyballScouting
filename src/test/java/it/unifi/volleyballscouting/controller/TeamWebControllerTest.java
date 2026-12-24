package it.unifi.volleyballscouting.controller;


import it.unifi.volleyballscouting.config.SecurityConfig;
import it.unifi.volleyballscouting.dto.PlayerRosterDTO;
import it.unifi.volleyballscouting.dto.details.TeamDetailsDTO;
import it.unifi.volleyballscouting.dto.forms.AddressFormDTO;
import it.unifi.volleyballscouting.dto.forms.TeamFormDTO;
import it.unifi.volleyballscouting.dto.stats.TeamStatsDTO;
import it.unifi.volleyballscouting.exception.BusinessRuleException;
import it.unifi.volleyballscouting.model.Coach;
import it.unifi.volleyballscouting.model.Player;
import it.unifi.volleyballscouting.model.Team;
import it.unifi.volleyballscouting.security.AppUserDetails;
import it.unifi.volleyballscouting.service.CoachService;
import it.unifi.volleyballscouting.service.PerformanceService;
import it.unifi.volleyballscouting.service.PlayerService;
import it.unifi.volleyballscouting.service.TeamService;
import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.test.autoconfigure.web.servlet.WebMvcTest;
import org.springframework.context.annotation.Import;
import org.springframework.security.access.AccessDeniedException;
import org.springframework.test.context.ActiveProfiles;
import org.springframework.test.context.bean.override.mockito.MockitoBean;
import org.springframework.test.web.servlet.MockMvc;

import java.util.List;
import java.util.UUID;

import static it.unifi.volleyballscouting.model.TestData.*;
import static org.mockito.Mockito.*;
import static org.springframework.security.test.web.servlet.request.SecurityMockMvcRequestPostProcessors.csrf;
import static org.springframework.security.test.web.servlet.request.SecurityMockMvcRequestPostProcessors.user;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.get;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.post;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.*;


@WebMvcTest(TeamWebController.class)
@Import(SecurityConfig.class)
@ActiveProfiles("test")
public class TeamWebControllerTest {

	@Autowired
	private MockMvc mockMvc;

	@MockitoBean
	private TeamService teamService;
	@MockitoBean
	private CoachService coachService;
	@MockitoBean
	private PlayerService playerService;
	@MockitoBean
	private PerformanceService performanceService;

	private AppUserDetails coachPrincipal(Coach c){
		return new AppUserDetails(c.getId(), c.getUsername(), c.getPassword(), "COACH");
	}

	//--------GET /teams/new----------
	@Test
	void newTeam_coachWithTeam() throws Exception{
		Coach c = coachWithTeam();
		when(coachService.getCoachTeam(c.getId())).thenReturn(c.getTeam());

		mockMvc.perform(get("/teams/new").with(user(coachPrincipal(c))))
				.andExpect(status().is3xxRedirection())
				.andExpect(redirectedUrl("/teams/" + c.getTeam().getId() + "/details"));
	}
	@Test
	void newTeam_coachNoTeam() throws Exception{
		Coach c = coachNoTeam();
		when(coachService.getCoachTeam(c.getId())).thenReturn(null);

		mockMvc.perform(get("/teams/new").with(user(coachPrincipal(c))))
				.andExpect(status().isOk())
				.andExpect(view().name("teams/form"))
				.andExpect(model().attribute("teamForm", TeamFormDTO.empty()))
				.andExpect(model().attribute("formAction", "/teams/create"));
	}
	//--------POST /teams/create--------
	@Test
	void createTeam_coachWithTeam() throws Exception{
		Coach c = coachWithTeam();
		when(coachService.getCoachTeam(c.getId())).thenReturn(c.getTeam());

		mockMvc.perform(post("/teams/create")
				.with(user(coachPrincipal(c)))
				.with(csrf()))
				.andExpect(status().is3xxRedirection())
				.andExpect(redirectedUrl("/teams/" + c.getTeam().getId() + "/details"))
				.andExpect(flash().attribute("errorMessage","Hai già una squadra associata. Non puoi crearne un'altra"));
		verifyNoInteractions(teamService);
	}
	@Test
	void createTeam_attributeErrors() throws Exception{
		Coach c = coachNoTeam();

		mockMvc.perform(post("/teams/create")
				.with(user(coachPrincipal(c)))
				.with(csrf())
				.param("name", "no")
				.param("address.street", "Via Roma 100")
				.param("address.city", "Firenze")
				.param("address.zipCode", "123"))
				.andExpect(status().isOk())
				.andExpect(view().name("teams/form"))
				.andExpect(model().attributeHasFieldErrors("teamForm","name", "address.zipCode"))
				.andExpect(model().attribute("formAction", "/teams/create"));
		verifyNoInteractions(teamService);
	}
	@Test
	void createTeam_businessRuleException() throws Exception{
		Coach c = coachNoTeam();
		when(teamService.save(any(), any())).thenThrow(new BusinessRuleException("Questo nome esiste già"));

		mockMvc.perform(post("/teams/create")
						.with(user(coachPrincipal(c)))
						.with(csrf())
						.param("name", "TestVolley")
						.param("address.street", "Via Roma 100")
						.param("address.city", "Firenze")
						.param("address.zipCode", "50013"))
				.andExpect(status().isOk())
				.andExpect(view().name("teams/form"))
				.andExpect(model().attributeHasErrors("teamForm"))
				.andExpect(model().attributeErrorCount("teamForm", 1));
	}
	@Test
	void createTeam_successfulCreation() throws Exception{
		Coach c = coachNoTeam();

		mockMvc.perform(post("/teams/create")
						.with(user(coachPrincipal(c)))
						.with(csrf())
						.param("name", "TestVolley")
						.param("address.street", "Via Roma 100")
						.param("address.city", "Firenze")
						.param("address.zipCode", "50013"))
				.andExpect(status().is3xxRedirection())
				.andExpect(redirectedUrl("/teams/list"))
				.andExpect(flash().attributeExists("successMessage"));
		verify(teamService).save(new TeamFormDTO("TestVolley", new AddressFormDTO("Via Roma 100", "Firenze", "50013")),
				c.getId());
	}
	//--------GET /teams/{teamId}/edit----------
	@Test
	void showEditForm_teamWithNoCoach() throws Exception{
		Coach c = coachNoTeam();
		Team t = coachWithTeam().getTeam();
		when(teamService.findOwnedBy(t.getId(), c.getId())).thenThrow(new AccessDeniedException("Non puoi modificare questo team"));

		mockMvc.perform(get("/teams/{teamId}/edit", t.getId()).with(user(coachPrincipal(c))))
				.andExpect(status().isForbidden());
	}
	@Test
	void showEditForm_correctlyOwned() throws Exception{
		Coach c = coachWithTeam();
		Team t = c.getTeam();
		when(teamService.findOwnedBy(t.getId(), c.getId())).thenReturn(t);

		mockMvc.perform(get("/teams/{teamId}/edit", t.getId()).with(user(coachPrincipal(c))))
				.andExpect(status().isOk())
				.andExpect(view().name("teams/form"))
				.andExpect(model().attribute("teamForm", TeamFormDTO.fromEntity(t)))
				.andExpect(model().attribute("formAction", "/teams/" + t.getId() + "/update"));
	}
	//---------POST /teams/{teamId}/update----------
	@Test
	void editTeam_fieldErrors() throws Exception{
		Coach c = coachWithTeam();
		Team t = c.getTeam();

		mockMvc.perform(post("/teams/{teamId}/update", t.getId())
				.with(user(coachPrincipal(c)))
				.with(csrf())
				.param("name", "no")
				.param("address.street", "Via Napoli 100")
				.param("address.city", "Firenze")
				.param("address.zipCode", "123"))
				.andExpect(status().isOk())
				.andExpect(view().name("teams/form"))
				.andExpect(model().attributeHasFieldErrors("teamForm", "name", "address.zipCode"))
				.andExpect(model().attribute("formAction", "/teams/" + t.getId() + "/update"));
		verifyNoInteractions(teamService);
	}
	@Test
	void editTeam_accessDeniedException() throws Exception{
		Coach c = coachNoTeam();
		Team t = coachWithTeam().getTeam();
		doThrow(new AccessDeniedException("Non puoi modificare questo team"))
				.when(teamService).updateTeam(eq(t.getId()), eq(c.getId()), any());

		mockMvc.perform(post("/teams/{teamId}/update", t.getId())
				.with(user(coachPrincipal(c)))
				.with(csrf())
				.param("name", "TestVolley")
				.param("address.street", "Via Napoli 100")
				.param("address.city", "Firenze")
				.param("address.zipCode", "12345"))
				.andExpect(status().isForbidden());
	}
	@Test
	void editTeam_BusinessRuleException() throws Exception{
		Coach c = coachWithTeam();
		Team t = c.getTeam();
		doThrow(new BusinessRuleException("Il nome del team inserito esiste già"))
				.when(teamService).updateTeam(eq(t.getId()), eq(c.getId()), any());

		mockMvc.perform(post("/teams/{teamId}/update", t.getId())
				.with(user(coachPrincipal(c)))
				.with(csrf())
				.param("name", "TestVolley")
				.param("address.street", "Via Napoli 100")
				.param("address.city", "Firenze")
				.param("address.zipCode", "12345"))
				.andExpect(status().isOk())
				.andExpect(view().name("teams/form"))
				.andExpect(model().attributeHasErrors("teamForm"))
				.andExpect(model().attributeErrorCount("teamForm", 1))
				.andExpect(model().attribute("formAction", "/teams/" + t.getId() + "/update"));
	}
	@Test
	void editTeam_correctUpdate() throws Exception{
		Coach c = coachWithTeam();
		Team t = c.getTeam();
		mockMvc.perform(post("/teams/{teamId}/update", t.getId())
						.with(user(coachPrincipal(c)))
						.with(csrf())
						.param("name", "TestVolley")
						.param("address.street", "Via Napoli 100")
						.param("address.city", "Firenze")
						.param("address.zipCode", "12345"))
				.andExpect(status().is3xxRedirection())
				.andExpect(flash().attribute("successMessage", "Team modificato correttamente!"))
				.andExpect(redirectedUrl("/teams/" + t.getId() + "/details"));
		verify(teamService).updateTeam(t.getId(), c.getId(), new TeamFormDTO("TestVolley",
				new AddressFormDTO("Via Napoli 100", "Firenze", "12345")));
	}
	//---------GET /teams
	@Test
	void listTeams_noParam() throws Exception{
		Team t = coachWithTeam().getTeam();
		when(teamService.findAll()).thenReturn(List.of(t));

		mockMvc.perform(get("/teams/list")
				.param("name", "")
				.param("city", ""))
				.andExpect(status().isOk())
				.andExpect(view().name("teams/list"))
				.andExpect(model().attribute("teams", List.of(t)));
	}
	@Test
	void listTeams_withName() throws Exception{
		Team t = coachWithTeam().getTeam();
		when(teamService.findByName("test")).thenReturn(List.of(t));

		mockMvc.perform(get("/teams/list")
				.param("name", "test")
				.param("city", ""))
				.andExpect(status().isOk())
				.andExpect(view().name("teams/list"))
				.andExpect(model().attribute("teams", List.of(t)));
	}
	@Test
	void listTeams_withCity() throws Exception{
		Team t = coachWithTeam().getTeam();
		when(teamService.findByCity("test2")).thenReturn(List.of(t));

		mockMvc.perform(get("/teams/list")
						.param("name", "")
						.param("city", "test2"))
				.andExpect(status().isOk())
				.andExpect(view().name("teams/list"))
				.andExpect(model().attribute("teams", List.of(t)));
	}
	@Test
	void listTeams_withNameAndCity() throws Exception{
		Team t = coachWithTeam().getTeam();
		when(teamService.findByNameAndCity("test","test2")).thenReturn(List.of(t));

		mockMvc.perform(get("/teams/list")
						.param("name", "test")
						.param("city", "test2"))
				.andExpect(status().isOk())
				.andExpect(view().name("teams/list"))
				.andExpect(model().attribute("teams", List.of(t)));
	}

	//-------------GET /teams/{teamId}/details----------
	@Test
	void showTeamDetails_anonymous() throws Exception{
		Coach c = coachWithTeam();
		Team t = c.getTeam();
		Player p = playerOfTeam(t, 12);
		List<PlayerRosterDTO> roster = List.of(PlayerRosterDTO.of(p));

		TeamStatsDTO stats = TeamStatsDTO.empty(t.getId());
		TeamDetailsDTO dto = TeamDetailsDTO.showDetails(t, false);

		when(teamService.getDetails(t.getId(), null)).thenReturn(dto);
		when(playerService.getRoster(t.getId())).thenReturn(roster);
		when(performanceService.getTeamStats(t.getId())).thenReturn(stats);

		mockMvc.perform(get("/teams/{teamId}/details", t.getId()))
				.andExpect(status().isOk())
				.andExpect(view().name("teams/detail"))
				.andExpect(model().attribute("team", dto))
				.andExpect(model().attribute("roster", roster))
				.andExpect(model().attribute("stats", stats));
	}
	@Test
	void showTeamDetails_withLoggedCoach() throws Exception{
		Coach c = coachWithTeam();
		Team t = c.getTeam();
		Player p = playerOfTeam(t, 12);
		List<PlayerRosterDTO> roster = List.of(PlayerRosterDTO.of(p));

		TeamStatsDTO stats = TeamStatsDTO.empty(t.getId());
		TeamDetailsDTO dto = TeamDetailsDTO.showDetails(t, true);

		when(teamService.getDetails(t.getId(), c.getId())).thenReturn(dto);
		when(playerService.getRoster(t.getId())).thenReturn(roster);
		when(performanceService.getTeamStats(t.getId())).thenReturn(stats);

		mockMvc.perform(get("/teams/{teamId}/details", t.getId()).with(user(coachPrincipal(c))))
				.andExpect(status().isOk())
				.andExpect(view().name("teams/detail"))
				.andExpect(model().attribute("team", dto))
				.andExpect(model().attribute("roster", roster))
				.andExpect(model().attribute("stats", stats));
	}
}
