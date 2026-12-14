package it.unifi.volleyballscouting.controller;

import it.unifi.volleyballscouting.config.SecurityConfig;
import it.unifi.volleyballscouting.dto.forms.PlayerFormDTO;
import it.unifi.volleyballscouting.exception.BusinessRuleException;
import it.unifi.volleyballscouting.model.Coach;
import it.unifi.volleyballscouting.model.Team;
import it.unifi.volleyballscouting.model.Player;
import it.unifi.volleyballscouting.security.AppUserDetails;
import it.unifi.volleyballscouting.service.CoachService;
import it.unifi.volleyballscouting.service.PerformanceService;
import it.unifi.volleyballscouting.service.PlayerService;
import it.unifi.volleyballscouting.service.UserAccountService;
import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.test.autoconfigure.web.servlet.WebMvcTest;
import org.springframework.context.annotation.Import;
import org.springframework.security.access.AccessDeniedException;
import org.springframework.test.context.bean.override.mockito.MockitoBean;
import org.springframework.test.web.servlet.MockMvc;


import static it.unifi.volleyballscouting.model.TestData.*;
import static org.mockito.Mockito.*;
import static org.springframework.security.test.web.servlet.request.SecurityMockMvcRequestPostProcessors.csrf;
import static org.springframework.security.test.web.servlet.request.SecurityMockMvcRequestPostProcessors.user;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.get;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.post;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.*;

@WebMvcTest(PlayerWebController.class)
@Import(SecurityConfig.class)
public class PlayerWebControllerTest {
	@Autowired
	private MockMvc mockMvc;
	@MockitoBean
	private PlayerService playerService;
	@MockitoBean
	private CoachService coachService;
	@MockitoBean
	private PerformanceService performanceService;
	@MockitoBean
	private UserAccountService userAccountService;

	private AppUserDetails coachPrincipal(Coach c){
		return new AppUserDetails(c.getId(), c.getUsername(), c.getPassword(), "COACH");
	}
    //---------GET /players/new---------
	@Test
	void showCreateForm_asCoach() throws Exception {
		Coach c = coachWithTeam();

		mockMvc.perform(get("/players/new").with(user(coachPrincipal(c))))
				.andExpect(status().isOk())
				.andExpect(view().name("players/form"))
				.andExpect(model().attributeExists("playerForm", "roles"))
				.andExpect(model().attribute("formAction", "/players/create"));
	}
	//-----------------POST /players/create-------------
	@Test
	void createPlayer_coachUsernameTaken() throws Exception{
		Coach c = coachWithTeam();
		when(userAccountService.isUsernameTaken("piesmu")).thenReturn(true);

		mockMvc.perform(post("/players/create").
				with(user(coachPrincipal(c)))
				.with(csrf())
				.param("name", "Pietro")
				.param("surname", "Smusi")
				.param("username", "piesmu")
				.param("birthdate", "2001-12-12")
				.param("number", "12")
				.param("role", "ALZATORE"))
				.andExpect(status().isOk())
				.andExpect(view().name("players/form"))
				.andExpect(model().attributeHasFieldErrorCode("playerForm", "username", "duplicate"));
		verify(playerService, never()).save(any(), any());
	}
	@Test
	void createPlayer_coachNoTeam() throws Exception{
		Coach c = coachNoTeam();
		//when(coachService.getCoachTeam(c.getId())).thenReturn(null);
		mockMvc.perform(post("/players/create").
						with(user(coachPrincipal(c)))
						.with(csrf())
						.param("name", "Pietro")
						.param("surname", "Smusi")
						.param("username", "piesmu")
						.param("birthdate", "2001-12-12")
						.param("number", "12")
						.param("role", "ALZATORE"))
				.andExpect(status().isOk())
				.andExpect(view().name("players/form"))
				.andExpect(model().attributeHasErrors("playerForm"))
				.andExpect(model().attributeErrorCount("playerForm", 1));
		verify(playerService, never()).save(any(), any());
	}
	@Test
	void createPlayer_numberAlreadyTaken() throws Exception{
		Coach c = coachWithTeam();
		Team t = c.getTeam();
		when(coachService.getCoachTeam(c.getId())).thenReturn(t);
		when(playerService.isNumberAlreadyTaken(t.getId(), 12, null)).thenReturn(true);
		mockMvc.perform(post("/players/create").
						with(user(coachPrincipal(c)))
						.with(csrf())
						.param("name", "Pietro")
						.param("surname", "Smusi")
						.param("username", "piesmu")
						.param("birthdate", "2001-12-12")
						.param("number", "12")
						.param("role", "ALZATORE"))
				.andExpect(status().isOk())
				.andExpect(view().name("players/form"))
				.andExpect(model().attributeHasFieldErrorCode("playerForm", "number", "duplicate"));
		verify(playerService, never()).save(any(), any());
	}
	@Test
	void createPlayer_businessRuleException() throws Exception{
		Coach c = coachWithTeam();
		Team t = c.getTeam();
		when(coachService.getCoachTeam(c.getId())).thenReturn(t);
		when(playerService.save(any(), eq(t.getId()))).thenThrow(new BusinessRuleException("Regola violata"));
		mockMvc.perform(post("/players/create").
						with(user(coachPrincipal(c)))
						.with(csrf())
						.param("name", "Pietro")
						.param("surname", "Smusi")
						.param("username", "piesmu")
						.param("birthdate", "2001-12-12")
						.param("number", "12")
						.param("role", "ALZATORE"))
				.andExpect(status().isOk())
				.andExpect(view().name("players/form"))
				.andExpect(model().attributeHasErrors("playerForm"))
				.andExpect(model().attributeErrorCount("playerForm", 1));
	}
	@Test
	void createPlayer_validationErrors() throws Exception{
		Coach c = coachWithTeam();

		mockMvc.perform(post("/players/create")
						.with(user(coachPrincipal(c)))
						.with(csrf())
						.param("name", "")
						.param("number", "")
						.param("email", "not-valid"))
				.andExpect(status().isOk())
				.andExpect(view().name("players/form"))
				.andExpect(model().attributeHasFieldErrors("playerForm", "name", "surname", "username",
						"birthdate", "number", "role", "email" ))
				.andExpect(model().attribute("formAction", "/players/create"))
				.andExpect(model().attributeExists("roles"));

		verifyNoInteractions(playerService);
	}
	@Test
	void createPlayer_valid_withTempPassword() throws Exception{
		Coach c = coachWithTeam();
		Team t = c.getTeam();
		when(coachService.getCoachTeam(c.getId())).thenReturn(t);
		when(playerService.save(any(), eq(t.getId()))).thenReturn("Ab12Cd34");

		mockMvc.perform(post("/players/create").
						with(user(coachPrincipal(c)))
						.with(csrf())
						.param("name", "Pietro")
						.param("surname", "Smusi")
						.param("username", "piesmu")
						.param("birthdate", "2001-12-12")
						.param("number", "12")
						.param("role", "ALZATORE"))
				.andExpect(status().is3xxRedirection())
				.andExpect(redirectedUrl("/players/list"))
				.andExpect(flash().attribute("tempPassword", "Ab12Cd34"))
				.andExpect(flash().attributeExists("successMessage"));
	}

	//------------GET /players/{playerId}/edit------------
	@Test
	void showEditForm_coachNoTeamOrWrongTeam() throws Exception{
		Coach c = coachNoTeam();
		Player p = playerOfTeam(coachWithTeam().getTeam(), 12);
		when(playerService.findOwnedBy(p.getId(),null))
				.thenThrow(new AccessDeniedException("Il giocatore non appartiene alla tua squadra"));

		mockMvc.perform(get("/players/{playerId}/edit", p.getId()).with(user(coachPrincipal(c))))
				.andExpect(status().isForbidden());
	}
	@Test
	void showEditForm_showFormPrefilled() throws Exception{
		Coach c = coachWithTeam();
		Team t = c.getTeam();
		Player p = playerOfTeam(t, 12);
		when(coachService.getCoachTeam(c.getId())).thenReturn(t);
		when(playerService.findOwnedBy(p.getId(),t.getId())).thenReturn(p);

		mockMvc.perform(get("/players/{playerId}/edit", p.getId()).with(user(coachPrincipal(c))))
				.andExpect(status().isOk())
				.andExpect(view().name("players/form"))
				.andExpect(model().attribute("playerForm", PlayerFormDTO.fromEntity(p)))
				.andExpect(model().attribute("formAction", "/players/" + p.getId() + "/update"))
				.andExpect(model().attributeExists("roles"));
	}

	//---------------POST /players/{playerId}/update-----------------
	@Test
	void editPlayer_coachWithNoTeam() throws Exception{
		Coach c = coachNoTeam();
		Player p = playerOfTeam(coachWithTeam().getTeam(), 12);
		when(coachService.getCoachTeam(c.getId())).thenReturn(null);
		mockMvc.perform(post("/players/{playerId}/update", p.getId()).
						with(user(coachPrincipal(c)))
						.with(csrf())
						.param("name", "Pietro")
						.param("surname", "Smusi")
						.param("username", "piesmu")
						.param("birthdate", "2001-12-12")
						.param("number", "12")
						.param("role", "ALZATORE"))
				.andExpect(status().isOk())
				.andExpect(view().name("players/form"))
				.andExpect(model().attributeHasErrors("playerForm"));
		verify(playerService, never()).updatePlayer(any(), any(), any());
	}
	@Test
	void editPlayer_usernameAlreadyTaken() throws Exception{
		Coach c = coachWithTeam();
		Team t = c.getTeam();
		Player p = playerOfTeam(t, 12);
		when(coachService.getCoachTeam(c.getId())).thenReturn(t);
		doThrow(new BusinessRuleException("Username già in uso")).
		when(playerService).updatePlayer(eq(t.getId()), eq(p.getId()),any());
		mockMvc.perform(post("/players/{playerId}/update", p.getId()).
						with(user(coachPrincipal(c)))
						.with(csrf())
						.param("name", "Pietro")
						.param("surname", "Smusi")
						.param("username", "piesmu")
						.param("birthdate", "2001-12-12")
						.param("number", "12")
						.param("role", "ALZATORE"))
				.andExpect(status().isOk())
				.andExpect(view().name("players/form"))
				.andExpect(model().attributeHasFieldErrorCode("playerForm", "username","duplicate"));
	}
	@Test
	void editPlayer_validationErrors() throws Exception{
		Coach c = coachWithTeam();
		Team t = c.getTeam();
		Player p = playerOfTeam(t, 12);
		when(coachService.getCoachTeam(c.getId())).thenReturn(t);

		mockMvc.perform(post("/players/{playerId}/update", p.getId())
				.with(user(coachPrincipal(c)))
				.with(csrf())
				.param("name", "")
				.param("number", "")
				.param("email", "not-valid"))
				.andExpect(status().isOk())
				.andExpect(view().name("players/form"))
				.andExpect(model().attributeHasFieldErrors("playerForm", "name", "surname", "username",
						"birthdate", "number", "role", "email" ))
				.andExpect(model().attribute("formAction", "/players/" + p.getId() + "/update"))
				.andExpect(model().attributeExists("roles"));

		verifyNoInteractions(playerService);
	}
	@Test
	void editPlayer_correctEdit() throws Exception{
		Coach c = coachWithTeam();
		Team t = c.getTeam();
		Player p = playerOfTeam(t, 12);
		when(coachService.getCoachTeam(c.getId())).thenReturn(t);
		mockMvc.perform(post("/players/{playerId}/update", p.getId()).
						with(user(coachPrincipal(c)))
						.with(csrf())
						.param("name", "Pietro")
						.param("surname", "Smusi")
						.param("username", "piesmu")
						.param("birthdate", "2001-12-12")
						.param("number", "12")
						.param("role", "ALZATORE"))
				.andExpect(status().is3xxRedirection())
				.andExpect(redirectedUrl("/players/" + p.getId() + "/details"))
				.andExpect(flash().attributeExists("successMessage"));
	}
}
