package it.unifi.volleyballscouting.controller;


import it.unifi.volleyballscouting.config.SecurityConfig;
import it.unifi.volleyballscouting.dto.forms.AddressFormDTO;
import it.unifi.volleyballscouting.dto.forms.TeamFormDTO;
import it.unifi.volleyballscouting.exception.BusinessRuleException;
import it.unifi.volleyballscouting.model.Coach;
import it.unifi.volleyballscouting.security.AppUserDetails;
import it.unifi.volleyballscouting.service.CoachService;
import it.unifi.volleyballscouting.service.PerformanceService;
import it.unifi.volleyballscouting.service.PlayerService;
import it.unifi.volleyballscouting.service.TeamService;
import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.test.autoconfigure.web.servlet.WebMvcTest;
import org.springframework.context.annotation.Import;
import org.springframework.test.context.ActiveProfiles;
import org.springframework.test.context.bean.override.mockito.MockitoBean;
import org.springframework.test.web.servlet.MockMvc;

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
				.andExpect(redirectedUrl("/teams"))
				.andExpect(flash().attributeExists("successMessage"));
		verify(teamService).save(new TeamFormDTO("TestVolley", new AddressFormDTO("Via Roma 100", "Firenze", "50013")),
				c.getId());
	}
}
