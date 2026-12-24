package it.unifi.volleyballscouting.controller;

import it.unifi.volleyballscouting.config.SecurityConfig;
import it.unifi.volleyballscouting.dto.forms.ChangePasswordFormDTO;
import it.unifi.volleyballscouting.exception.BusinessRuleException;
import it.unifi.volleyballscouting.security.AppUserDetails;
import it.unifi.volleyballscouting.service.UserAccountService;
import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.test.autoconfigure.web.servlet.WebMvcTest;
import org.springframework.context.annotation.Import;
import org.springframework.test.context.ActiveProfiles;
import org.springframework.test.context.bean.override.mockito.MockitoBean;
import org.springframework.test.web.servlet.MockMvc;

import java.util.UUID;

import static org.mockito.ArgumentMatchers.anyString;
import static org.mockito.Mockito.*;
import static org.springframework.security.test.web.servlet.request.SecurityMockMvcRequestPostProcessors.csrf;
import static org.springframework.security.test.web.servlet.request.SecurityMockMvcRequestPostProcessors.user;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.get;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.post;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.*;


@WebMvcTest(AccountWebController.class)
@Import(SecurityConfig.class)
@ActiveProfiles("test")
public class AccountWebControllerTest {
	@Autowired
	private MockMvc mockMvc;
	@MockitoBean
	private UserAccountService userAccountService;

	private final AppUserDetails userPrincipal =
			new AppUserDetails(UUID.randomUUID(), "user","pass", "PLAYER");

	//--------GET /account/changePassword----------
	@Test
	void showEditPasswordForm() throws Exception{
		mockMvc.perform(get("/account/changePassword").with(user(userPrincipal)))
				.andExpect(status().isOk())
				.andExpect(view().name("account/change_password"))
				.andExpect(model().attribute("changePasswordForm", ChangePasswordFormDTO.empty()))
				.andExpect(model().attribute("formAction", "/account/changePassword"));
	}
	@Test
	void showEditPasswordForm_notAuthenticated() throws Exception{
		mockMvc.perform(get("/account/changePassword"))
				.andExpect(status().is3xxRedirection())
				.andExpect(redirectedUrlPattern("**/login"));
	}
	//----------POST /account/changePassword------------
	@Test
	void setNewPassword_formErrors() throws Exception{
		mockMvc.perform(post("/account/changePassword")
				.with(user(userPrincipal))
				.with(csrf())
				.param("oldPassword", "pass")
				.param("newPassword", "Test1")
				.param("repeatNewPassword", "		"))
				.andExpect(status().isOk())
				.andExpect(view().name("account/change_password"))
				.andExpect(model().attributeHasFieldErrors("changePasswordForm",
						"newPassword", "repeatNewPassword"))
				.andExpect(model().attributeErrorCount("changePasswordForm", 2))
				.andExpect(model().attribute("formAction", "/account/changePassword"));
		verifyNoInteractions(userAccountService);
	}
	@Test
	void setNewPassword_businessRuleException() throws Exception{
		doThrow(new BusinessRuleException("La nuova password e la ripetuta non coincidono")).
		when(userAccountService).changePassword(eq(userPrincipal.getId()), anyString(), anyString(), anyString());

		mockMvc.perform(post("/account/changePassword")
				.with(user(userPrincipal))
				.with(csrf())
				.param("oldPassword", "pass")
				.param("newPassword", "Test1234")
				.param("repeatNewPassword", "Test4321"))
				.andExpect(status().isOk())
				.andExpect(view().name("account/change_password"))
				.andExpect(model().attributeHasErrors("changePasswordForm"))
				.andExpect(model().attributeErrorCount("changePasswordForm", 1))
				.andExpect(model().attribute("formAction", "/account/changePassword"));
	}
	@Test
	void setNewPassword_correct() throws Exception{
		mockMvc.perform(post("/account/changePassword")
						.with(user(userPrincipal))
						.with(csrf())
						.param("oldPassword", "pass")
						.param("newPassword", "Test1234")
						.param("repeatNewPassword", "Test1234"))
				.andExpect(status().is3xxRedirection())
				.andExpect(redirectedUrl("/home"))
				.andExpect(flash().attribute("successMessage", "Password cambiata con successo!"));
		verify(userAccountService).changePassword(userPrincipal.getId(), "pass", "Test1234",
				"Test1234");
	}
	@Test
	void setNewPassword_anonymous() throws Exception{
		mockMvc.perform(post("/account/changePassword")
						.with(csrf())
						.param("oldPassword", "pass")
						.param("newPassword", "Test1234")
						.param("repeatNewPassword", "Test1234"))
				.andExpect(status().is3xxRedirection())
				.andExpect(redirectedUrlPattern("**/login"));
	}
}
