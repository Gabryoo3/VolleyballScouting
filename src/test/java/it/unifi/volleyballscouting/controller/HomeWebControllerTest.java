package it.unifi.volleyballscouting.controller;


import it.unifi.volleyballscouting.config.SecurityConfig;
import it.unifi.volleyballscouting.model.Coach;
import it.unifi.volleyballscouting.model.Team;
import it.unifi.volleyballscouting.security.AppUserDetails;
import it.unifi.volleyballscouting.service.CoachService;
import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.test.autoconfigure.web.servlet.WebMvcTest;
import org.springframework.context.annotation.Import;
import org.springframework.test.context.ActiveProfiles;
import org.springframework.test.context.bean.override.mockito.MockitoBean;
import org.springframework.test.web.servlet.MockMvc;

import java.util.UUID;

import static it.unifi.volleyballscouting.model.TestData.*;
import static org.hamcrest.Matchers.nullValue;
import static org.mockito.Mockito.verifyNoInteractions;
import static org.mockito.Mockito.when;
import static org.springframework.security.test.web.servlet.request.SecurityMockMvcRequestPostProcessors.user;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.get;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.*;

@WebMvcTest(HomeWebController.class)
@Import(SecurityConfig.class)
@ActiveProfiles("test")
public class HomeWebControllerTest {
	@Autowired
	private MockMvc mockMvc;
	@MockitoBean
	private CoachService coachService;

	private AppUserDetails randomPlayer(){
		return new AppUserDetails(UUID.randomUUID(), "test" , "pass", "PLAYER");
	}
	private AppUserDetails coachPrincipal(Coach c){
		return new AppUserDetails(c.getId(), c.getUsername(), c.getPassword(), "COACH");
	}
	//-----------------GET / -------------------
	@Test
	void indexTest() throws Exception{
		mockMvc.perform(get("/"))
				.andExpect(status().isOk())
				.andExpect(view().name("index"));
	}

	//------------------GET /login-------------------------
	@Test
	void loginTest_notLoggedIn() throws Exception{
		mockMvc.perform(get("/login"))
				.andExpect(status().isOk())
				.andExpect(view().name("login"));
	}
	@Test
	void loginTest_logged() throws Exception{
		mockMvc.perform(get("/login").with(user(randomPlayer())))
				.andExpect(status().is3xxRedirection())
				.andExpect(redirectedUrl("/home"));
	}

	//--------GET /home------------------
	@Test
	void homeTest_notCoach() throws Exception{
		AppUserDetails user = randomPlayer();
		mockMvc.perform(get("/home").with(user(user)))
				.andExpect(status().isOk())
				.andExpect(view().name("home"))
				.andExpect(model().attribute("userId", user.getId()))
				.andExpect(model().attribute("username", user.getUsername()))
				.andExpect(model().attributeDoesNotExist("coachTeam"));
		verifyNoInteractions(coachService);
	}
	@Test
	void homeTest_CoachWithTeam() throws Exception{
		Coach c = coachWithTeam();
		Team t = c.getTeam();
		when(coachService.getCoachTeam(c.getId())).thenReturn(t);
		mockMvc.perform(get("/home").with(user(coachPrincipal(c))))
				.andExpect(status().isOk())
				.andExpect(view().name("home"))
				.andExpect(model().attribute("userId", c.getId()))
				.andExpect(model().attribute("username", c.getUsername()))
				.andExpect(model().attribute("coachTeam", t));
	}
	@Test
	void homeTest_CoachNoTeam() throws Exception{
		Coach c = coachNoTeam();
		when(coachService.getCoachTeam(c.getId())).thenReturn(null);
		mockMvc.perform(get("/home").with(user(coachPrincipal(c))))
				.andExpect(status().isOk())
				.andExpect(view().name("home"))
				.andExpect(model().attribute("userId", c.getId()))
				.andExpect(model().attribute("username", c.getUsername()))
				.andExpect(model().attribute("coachTeam", nullValue()));
	}
	@Test
	void homeTest_anonymous() throws Exception{
		mockMvc.perform(get("/home"))
				.andExpect(status().is3xxRedirection())
				.andExpect(redirectedUrlPattern("**/login"));
	}
}
