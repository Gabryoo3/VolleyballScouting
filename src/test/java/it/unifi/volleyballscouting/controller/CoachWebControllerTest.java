package it.unifi.volleyballscouting.controller;

import it.unifi.volleyballscouting.config.SecurityConfig;
import it.unifi.volleyballscouting.dto.forms.CoachFormDTO;
import it.unifi.volleyballscouting.exception.BusinessRuleException;
import it.unifi.volleyballscouting.model.Coach;
import it.unifi.volleyballscouting.security.AppUserDetails;
import it.unifi.volleyballscouting.service.CoachService;
import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.test.autoconfigure.web.servlet.WebMvcTest;
import org.springframework.context.annotation.Import;
import org.springframework.test.context.ActiveProfiles;
import org.springframework.test.context.bean.override.mockito.MockitoBean;
import org.springframework.test.web.servlet.MockMvc;

import java.time.LocalDate;

import static it.unifi.volleyballscouting.model.TestData.*;
import static org.mockito.Mockito.*;
import static org.springframework.security.test.web.servlet.request.SecurityMockMvcRequestPostProcessors.csrf;
import static org.springframework.security.test.web.servlet.request.SecurityMockMvcRequestPostProcessors.user;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.get;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.post;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.*;

@WebMvcTest(CoachWebController.class)
@Import(SecurityConfig.class)
@ActiveProfiles("test")
public class CoachWebControllerTest {
	@Autowired
	private MockMvc mockMvc;

	@MockitoBean
	private CoachService coachService;

	private AppUserDetails coachPrincipal(Coach c){
		return new AppUserDetails(c.getId(), c.getUsername(), c.getPassword(), "COACH");
	}

	//----------GET /coaches/new------------
	@Test
	void showCreateForm() throws Exception{
		mockMvc.perform(get("/coaches/new"))
				.andExpect(status().isOk())
				.andExpect(view().name("coaches/form"))
				.andExpect(model().attribute("coachForm", CoachFormDTO.empty()))
				.andExpect(model().attribute("formAction", "/coaches/register"));
	}
	//-------POST /coaches/register-------------
	@Test
	void registerCoach_passwordNotMatch() throws Exception{
		mockMvc.perform(post("/coaches/register")
				.with(csrf())
				.param("name", "Piero")
				.param("surname","Pieri")
				.param("username", "piepie")
				.param("password", "test1234")
				.param("confirmPassword", "test4321")
				.param("birthdate", "1990-04-02")
				.param("phone", "333234212")
				.param("email", "mail@mail.com"))
				.andExpect(status().isOk())
				.andExpect(view().name("coaches/form"))
				.andExpect(model().attributeHasFieldErrorCode("coachForm", "confirmPassword", "mismatch"))
				.andExpect(model().attribute("formAction", "/coaches/register"));
		verifyNoInteractions(coachService);
	}
	@Test
	void registerCoach_formsError() throws Exception{
		mockMvc.perform(post("/coaches/register")
						.with(csrf())
						.param("name", "Piero")
						.param("surname"," 	")
						.param("username", "piepie")
						.param("password", "123")
						.param("confirmPassword", "123")
						.param("birthdate", "		")
						.param("phone", "333234212")
						.param("email", "mail.mail.com"))
				.andExpect(status().isOk())
				.andExpect(view().name("coaches/form"))
				.andExpect(model().attributeHasFieldErrors("coachForm", "surname", "password","birthdate","email"))
				.andExpect(model().attributeErrorCount("coachForm", 4))
				.andExpect(model().attribute("formAction", "/coaches/register"));
		verifyNoInteractions(coachService);
	}
	@Test
	void registerCoach_businessRuleException() throws Exception{

		when(coachService.save(any())).thenThrow(new BusinessRuleException("Lo username inserito è già in uso"));
		mockMvc.perform(post("/coaches/register")
						.with(csrf())
						.param("name", "Piero")
						.param("surname","Pieri")
						.param("username", "piepie")
						.param("password", "test1234")
						.param("confirmPassword", "test1234")
						.param("birthdate", "1990-04-02")
						.param("phone", "333234212")
						.param("email", "mail@mail.com"))
				.andExpect(status().isOk())
				.andExpect(view().name("coaches/form"))
				.andExpect(model().attributeHasErrors("coachForm"))
				.andExpect(model().attributeErrorCount("coachForm", 1))
				.andExpect(model().attribute("formAction", "/coaches/register"));
	}
	@Test
	void registerCoach_correctlyRegistered() throws Exception{
		mockMvc.perform(post("/coaches/register")
					.with(csrf())
					.param("name", "Piero")
					.param("surname","Pieri")
					.param("username", "piepie")
					.param("password", "test1234")
					.param("confirmPassword", "test1234")
					.param("birthdate", "1990-04-02")
					.param("phone", "333234212")
					.param("email", "mail@mail.com"))
				.andExpect(status().is3xxRedirection())
				.andExpect(redirectedUrl("/login"))
				.andExpect(flash().attribute("successMessage","Registrazione completata!"));
		verify(coachService).save(new CoachFormDTO("Piero", "Pieri", "piepie", "test1234",
				"test1234", LocalDate.of(1990, 4, 2), "333234212",
				"mail@mail.com" ));
	}
}
