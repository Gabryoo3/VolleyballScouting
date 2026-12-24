package it.unifi.volleyballscouting.controller;

import it.unifi.volleyballscouting.config.SecurityConfig;
import it.unifi.volleyballscouting.dto.details.CoachDetailsDTO;
import it.unifi.volleyballscouting.dto.forms.CoachFormDTO;
import it.unifi.volleyballscouting.exception.BusinessRuleException;
import it.unifi.volleyballscouting.model.Coach;
import it.unifi.volleyballscouting.model.Player;
import it.unifi.volleyballscouting.security.AppUserDetails;
import it.unifi.volleyballscouting.service.CoachService;
import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.test.autoconfigure.web.servlet.WebMvcTest;
import org.springframework.context.annotation.Import;
import org.springframework.security.access.AccessDeniedException;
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
	private AppUserDetails randomPlayer(Player p){
		return new AppUserDetails(p.getId(), p.getUsername(), p.getPassword(), "PLAYER");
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
	//----------GET /coaches/{coachId}/edit----------
	@Test
	void showEditForm_incorrectCoach() throws Exception{
		Coach c1 = coachWithTeam();
		Coach c2 = coachWithTeam();
		when(coachService.findOwnedBy(c1.getId(), c2.getId())).thenThrow(new AccessDeniedException("Non puoi modificare un altro allenatore"));

		mockMvc.perform(get("/coaches/{coachId}/edit", c1.getId())
				.with(user(coachPrincipal(c2))))
				.andExpect(status().isForbidden());
	}
	@Test
	void showEditForm_accessDeniedtoOtherRole() throws Exception{
		Coach c = coachWithTeam();
		Player p = playerOfTeam(c.getTeam(), 12);
		mockMvc.perform(get("/coaches/{coachId}/edit", c.getId()).with(user(randomPlayer(p))))
				.andExpect(status().isForbidden());
	}
	@Test
	void showEditForm_correctly() throws Exception{
		Coach c = coachWithTeam();
		when(coachService.findOwnedBy(eq(c.getId()), eq(c.getId()))).thenReturn(c);

		mockMvc.perform(get("/coaches/{coachId}/edit", c.getId()).with(user(coachPrincipal(c))))
				.andExpect(status().isOk())
				.andExpect(view().name("coaches/form"))
				.andExpect(model().attribute("coachForm", CoachFormDTO.fromEntity(c)))
				.andExpect(model().attribute("formAction", "/coaches/" + c.getId() + "/update"));
	}
	//--------POST /coaches/{coachId}/update------------
	@Test
	void updateCoach_formErrors() throws Exception{
		Coach c = coachWithTeam();

		mockMvc.perform(post("/coaches/{coachId}/update", c.getId())
				.with(user(coachPrincipal(c)))
				.with(csrf())
				.param("name", "	")
				.param("surname","	")
				.param("username", "antoross")
				.param("password", "tes")
				.param("confirmPassword", "tes") //ignored for validator
				.param("birthdate", "1990-02-02")
				.param("phone", "333234212")
				.param("email", "mail.mail.com"))
				.andExpect(status().isOk())
				.andExpect(view().name("coaches/form"))
				.andExpect(model().attributeHasFieldErrors("coachForm", "name", "surname", "email"))
				.andExpect(model().attributeErrorCount("coachForm", 3))
				.andExpect(model().attribute("formAction", "/coaches/" + c.getId() + "/update"));
		verifyNoInteractions(coachService);
	}
	@Test
	void updateCoach_BusinessRuleException() throws Exception{
		Coach c = coachWithTeam();
		doThrow(new BusinessRuleException("Lo username inserito è già in uso"))
				.when(coachService).updateCoach(eq(c.getId()), eq(c.getId()), any());

		mockMvc.perform(post("/coaches/{coachId}/update", c.getId())
				.with(user(coachPrincipal(c)))
				.with(csrf())
				.param("name", "Antonio")
				.param("surname","Rosselli")
				.param("username", "antoross")
				.param("password", "tes")
				.param("confirmPassword", "tes")
				.param("birthdate", "1990-04-02")
				.param("phone", "333234212")
				.param("email", "mail@mail.com"))
				.andExpect(status().isOk())
				.andExpect(view().name("coaches/form"))
				.andExpect(model().attributeHasErrors("coachForm"))
				.andExpect(model().attributeErrorCount("coachForm", 1))
				.andExpect(model().attribute("formAction", "/coaches/" + c.getId() + "/update"));
	}
	@Test
	void updateCoach_correctlyUpdated() throws Exception{
		Coach c = coachWithTeam();
		mockMvc.perform(post("/coaches/{coachId}/update", c.getId())
						.with(user(coachPrincipal(c)))
						.with(csrf())
						.param("name", "Antonio")
						.param("surname","Rosselli")
						.param("username", "antoross")
						.param("birthdate", "1990-04-02")
						.param("phone", "333234212")
						.param("email", "mail@mail.com"))
				.andExpect(status().is3xxRedirection())
				.andExpect(redirectedUrl("/coaches/" + c.getId() + "/details"))
				.andExpect(flash().attribute("successMessage", "Allenatore modificato con successo!"));
		verify(coachService).updateCoach(c.getId(), c.getId(), new CoachFormDTO("Antonio" , "Rosselli",
				"antoross", null, null, LocalDate.of(1990, 4, 2),
				"333234212", "mail@mail.com"));
	}

	//---------GET /coaches/{coachId}/details-------------
	@Test
	void coachDetails_notLoggedIn() throws Exception{
		Coach c = coachWithTeam();
		CoachDetailsDTO details = CoachDetailsDTO.revealDetails(c, false, false);
		when(coachService.getDetails(c.getId(), false, false)).thenReturn(details);

		mockMvc.perform(get("/coaches/{coachId}/details", c.getId()))
				.andExpect(status().isOk())
				.andExpect(view().name("coaches/detail"))
				.andExpect(model().attribute("coach", details));
	}
	@Test
	void coachDetails_otherUserLoggedIn() throws Exception{
		Coach c = coachWithTeam();
		Coach viewer = coachWithTeam();
		CoachDetailsDTO details = CoachDetailsDTO.revealDetails(c, false, true);
		when(coachService.getDetails(c.getId(), false, true)).thenReturn(details);

		mockMvc.perform(get("/coaches/{coachId}/details", c.getId())
						.with(user(coachPrincipal(viewer))))
				.andExpect(status().isOk())
				.andExpect(view().name("coaches/detail"))
				.andExpect(model().attribute("coach", details));
	}
	@Test
	void coachDetails_coachLoggedIn() throws Exception{
		Coach c = coachWithTeam();
		CoachDetailsDTO details = CoachDetailsDTO.revealDetails(c, true, true);
		when(coachService.getDetails(c.getId(), true, true)).thenReturn(details);

		mockMvc.perform(get("/coaches/{coachId}/details", c.getId())
						.with(user(coachPrincipal(c))))
				.andExpect(status().isOk())
				.andExpect(view().name("coaches/detail"))
				.andExpect(model().attribute("coach", details));
	}

}
