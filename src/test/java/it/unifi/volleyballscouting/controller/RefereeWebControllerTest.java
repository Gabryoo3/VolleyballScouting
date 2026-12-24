package it.unifi.volleyballscouting.controller;

import it.unifi.volleyballscouting.config.SecurityConfig;
import it.unifi.volleyballscouting.dto.details.RefereeDetailsDTO;
import it.unifi.volleyballscouting.dto.forms.RefereeFormDTO;
import it.unifi.volleyballscouting.exception.BusinessRuleException;
import it.unifi.volleyballscouting.model.Admin;
import it.unifi.volleyballscouting.model.Coach;
import it.unifi.volleyballscouting.model.Referee;
import it.unifi.volleyballscouting.security.AppUserDetails;
import it.unifi.volleyballscouting.service.RefereeService;
import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.test.autoconfigure.web.servlet.WebMvcTest;
import org.springframework.context.annotation.Import;
import org.springframework.security.test.context.support.WithMockUser;
import org.springframework.test.context.ActiveProfiles;
import org.springframework.test.context.bean.override.mockito.MockitoBean;
import org.springframework.test.web.servlet.MockMvc;

import java.time.LocalDate;
import java.util.List;
import java.util.UUID;

import static it.unifi.volleyballscouting.model.TestData.*;
import static org.mockito.Mockito.*;
import static org.springframework.security.test.web.servlet.request.SecurityMockMvcRequestPostProcessors.csrf;
import static org.springframework.security.test.web.servlet.request.SecurityMockMvcRequestPostProcessors.user;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.get;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.post;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.*;

@WebMvcTest(RefereeWebController.class)
@Import(SecurityConfig.class)
@WithMockUser(roles = "ADMIN")
@ActiveProfiles("test")

public class RefereeWebControllerTest {
	@Autowired
	private MockMvc mockMvc;
	@MockitoBean
	private RefereeService refereeService;

	private AppUserDetails randomCoach(){
		return new AppUserDetails(UUID.randomUUID(), "user", "passw", "COACH");
	}

	//--------------GET /referees/new---------------
	@Test
	void showCreateForm() throws Exception{
		mockMvc.perform(get("/referees/new"))
				.andExpect(status().isOk())
				.andExpect(view().name("referees/form"))
				.andExpect(model().attribute("refereeForm", RefereeFormDTO.empty()))
				.andExpect(model().attribute("formAction","/referees/create"));
	}
	@Test
	void forbiddenAccess() throws Exception{
		mockMvc.perform(get("/referees/new").with(user(randomCoach())))
				.andExpect(status().isForbidden());
	}
	//--------------POST /referees/create--------------
	@Test
	void createReferee_formErrors() throws Exception{

		mockMvc.perform(post("/referees/create")
						.with(csrf())
						.param("name", "	")
						.param("surname", "aaaa")
						.param("username", "	")
						.param("birthdate", "1990-12-12")
						.param("email", "noEmail"))
				.andExpect(status().isOk())
				.andExpect(view().name("referees/form"))
				.andExpect(model().attributeHasFieldErrors("refereeForm", "name", "username", "email"))
				.andExpect(model().attributeErrorCount("refereeForm", 3))
				.andExpect(model().attribute("formAction", "/referees/create"));
		verifyNoInteractions(refereeService);
	}
	@Test
	void createReferee_businessRuleException() throws Exception{
		when(refereeService.save(any())).thenThrow(new BusinessRuleException("Lo username inserito è già in uso"));

		mockMvc.perform(post("/referees/create")
						.with(csrf())
						.param("name", "Osvaldo")
						.param("surname", "Paniccia")
						.param("username", "oswaldpan")
						.param("birthdate", "1990-12-12")
						.param("email", "email@mail.it"))
				.andExpect(status().isOk())
				.andExpect(view().name("referees/form"))
				.andExpect(model().attributeHasErrors("refereeForm"))
				.andExpect(model().attributeErrorCount("refereeForm", 1))
				.andExpect(model().attribute("formAction", "/referees/create"));
	}
	@Test
	void createReferee_correctlyCreated() throws Exception{
		when(refereeService.save(any())).thenReturn("Ab12Cd");

		mockMvc.perform(post("/referees/create")
						.with(csrf())
						.param("name", "Osvaldo")
						.param("surname", "Paniccia")
						.param("username", "oswaldpan")
						.param("birthdate", "1990-12-12")
						.param("email", "email@mail.it"))
				.andExpect(status().is3xxRedirection())
				.andExpect(redirectedUrl("/referees/list"))
				.andExpect(flash().attribute("tempPassword", "Ab12Cd"))
				.andExpect(flash().attribute("successMessage", "La creazione arbitro è avvenuta con successo!"));
		verify(refereeService).save(new RefereeFormDTO("Osvaldo", "Paniccia", "oswaldpan",
				LocalDate.of(1990, 12 ,12), null, "email@mail.it"));
	}
	//----------GET /referees/{refereeId}/edit----------
	@Test
	void showEditForm() throws Exception{
		Referee r = refereeTemplate();
		when(refereeService.findById(r.getId())).thenReturn(r);

		mockMvc.perform(get("/referees/{refereeId}/edit", r.getId()))
				.andExpect(status().isOk())
				.andExpect(view().name("referees/form"))
				.andExpect(model().attribute("refereeForm", RefereeFormDTO.fromEntity(r)))
				.andExpect(model().attribute("formAction", "/referees/" + r.getId() + "/update"));
	}
	//--------POST /referees/{refereeId}/update-----
	@Test
	void editReferee_fieldErrors() throws Exception{
		Referee r = refereeTemplate();

		mockMvc.perform(post("/referees/{refereeId}/update", r.getId())
						.with(csrf())
						.param("name", "")
						.param("surname", "Paniccia")
						.param("username", "")
						.param("birthdate", "1990-12-12")
						.param("email", "email"))
				.andExpect(status().isOk())
				.andExpect(view().name("referees/form"))
				.andExpect(model().attributeHasFieldErrors("refereeForm", "name", "username", "email"))
				.andExpect(model().attributeErrorCount("refereeForm", 3))
				.andExpect(model().attribute("formAction", "/referees/" + r.getId() + "/update"));
		verifyNoInteractions(refereeService);
	}
	@Test
	void editReferee_businessRuleException() throws Exception{
		Referee r = refereeTemplate();

		doThrow(new BusinessRuleException("Lo username inserito è già in uso"))
				.when(refereeService).updateReferee(eq(r.getId()), any());

		mockMvc.perform(post("/referees/{refereeId}/update", r.getId())
				.with(csrf())
				.param("name", "Romano")
				.param("surname", "Paniccia")
				.param("username", "rompan")
				.param("birthdate", "1990-12-12")
				.param("email", "emailNew@mail.it"))
				.andExpect(status().isOk())
				.andExpect(view().name("referees/form"))
				.andExpect(model().attributeHasErrors("refereeForm"))
				.andExpect(model().attributeErrorCount("refereeForm", 1))
				.andExpect(model().attribute("formAction", "/referees/" + r.getId() + "/update"));
	}
	@Test
	void editReferee_correctlyUpdated() throws Exception{
		Referee r = refereeTemplate();

		mockMvc.perform(post("/referees/{refereeId}/update", r.getId())
						.with(csrf())
						.param("name", "Romano")
						.param("surname", "Paniccia")
						.param("username", "rompan")
						.param("birthdate", "1990-12-12")
						.param("phone", "324432432")
						.param("email", "emailNew@mail.it"))
				.andExpect(status().is3xxRedirection())
				.andExpect(flash().attribute("successMessage", "Arbitro modificato con successo!"))
				.andExpect(redirectedUrl("/referees/" + r.getId() + "/details"));
		verify(refereeService).updateReferee(r.getId(), new RefereeFormDTO("Romano", "Paniccia",
				"rompan", LocalDate.of(1990,12,12), "324432432",
				"emailNew@mail.it"));
	}
	//-------GET /referees/list----------
	@Test
	void listReferee_noFilters() throws Exception{
		Referee r = refereeTemplate();
		when(refereeService.findAll()).thenReturn(List.of(r));

		mockMvc.perform(get("/referees/list").param("surname", "		"))
				.andExpect(status().isOk())
				.andExpect(view().name("referees/list"))
				.andExpect(model().attribute("referees", List.of(r)));
	}
	@Test
	void listReferee_surnameFilter() throws Exception{
		Referee r = refereeTemplate();
		when(refereeService.findBySurname("romanotti")).thenReturn(List.of(r));

		mockMvc.perform(get("/referees/list").param("surname", "romanotti"))
				.andExpect(status().isOk())
				.andExpect(view().name("referees/list"))
				.andExpect(model().attribute("referees", List.of(r)));
	}
	//-------GET /referees/{refereeId}/details-------
	@Test
	void showRefereeDetails() throws Exception{
		Referee r = refereeTemplate();
		RefereeDetailsDTO details = RefereeDetailsDTO.fullDetails(r);
		when(refereeService.getDetails(r.getId())).thenReturn(details);

		mockMvc.perform(get("/referees/{refereeId}/details", r.getId()))
				.andExpect(status().isOk())
				.andExpect(view().name("referees/detail"))
				.andExpect(model().attribute("referee", details));
	}
}
