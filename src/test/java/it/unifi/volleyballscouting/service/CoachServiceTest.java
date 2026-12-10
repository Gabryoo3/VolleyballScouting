package it.unifi.volleyballscouting.service;

import it.unifi.volleyballscouting.dto.details.CoachDetailsDTO;
import it.unifi.volleyballscouting.dto.forms.CoachFormDTO;
import it.unifi.volleyballscouting.exception.BusinessRuleException;
import it.unifi.volleyballscouting.model.Coach;
import it.unifi.volleyballscouting.repository.CoachRepository;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.extension.ExtendWith;
import org.junit.jupiter.params.ParameterizedTest;
import org.junit.jupiter.params.provider.CsvSource;
import org.mockito.InjectMocks;
import org.mockito.Mock;
import org.mockito.Spy;
import org.mockito.junit.jupiter.MockitoExtension;
import org.springframework.security.access.AccessDeniedException;
import org.springframework.security.crypto.bcrypt.BCryptPasswordEncoder;
import org.springframework.security.crypto.password.PasswordEncoder;

import java.time.LocalDate;
import java.util.Optional;
import java.util.UUID;

import static it.unifi.volleyballscouting.model.TestData.*;
import static org.assertj.core.api.Assertions.assertThat;
import static org.assertj.core.api.Assertions.assertThatThrownBy;
import static org.mockito.ArgumentMatchers.any;
import static org.mockito.Mockito.*;

@ExtendWith(MockitoExtension.class)
public class CoachServiceTest {

	@Mock private CoachRepository coachRepository;
	@Mock private UserAccountService userAccountService;
	@Spy private PasswordEncoder passwordEncoder = new BCryptPasswordEncoder(4);

	@InjectMocks CoachService coachService;

	//-----FIND OWNED BY----------
	@Test
	void editOtherCoach(){
		UUID invalidRequester = UUID.randomUUID();
		Coach c = coachNoTeam();
		assertThatThrownBy(() -> coachService.findOwnedBy(c.getId(), invalidRequester)).isInstanceOf(AccessDeniedException.class)
				.hasMessageContaining("Non puoi modificare un altro allenatore");
		verifyNoInteractions(coachRepository);
	}
	@Test
	void correctlyFindOwned(){
		Coach c = coachNoTeam();
		when(coachRepository.findById(c.getId())).thenReturn(Optional.of(c));
		assertThat(coachService.findOwnedBy(c.getId(), c.getId())).isEqualTo(c);
	}

	//---------SAVE----------------

	@Test
	void usernameAlreadyTakenInSave(){
		CoachFormDTO form = coachTemplateForm();
		when(userAccountService.isUsernameTaken(form.username())).thenReturn(true);
		assertThatThrownBy(() -> coachService.save(form)).isInstanceOf(BusinessRuleException.class)
				.hasMessageContaining("Lo username inserito è già in uso");
		verifyNoInteractions(coachRepository);
	}

	@Test
	void minorCoach(){
		CoachFormDTO form = new CoachFormDTO("test1", "test2", "test3", "test4", "test4", LocalDate.now().minusYears(18).plusDays(1), "test6", "test7@mail.it");
		assertThatThrownBy(() -> coachService.save(form)).isInstanceOf(BusinessRuleException.class)
				.hasMessageContaining("L'allenatore deve essere maggiorenne");
		verifyNoInteractions(coachRepository);
	}

	@Test
	void correctlySaved(){
		CoachFormDTO form = coachTemplateForm();
		when(coachRepository.save(any(Coach.class))).thenAnswer(i -> i.getArgument(0));
		Coach saved = coachService.save(form);
		assertThat(saved.getName()).isEqualTo(form.name());
		assertThat(saved.getSurname()).isEqualTo(form.surname());
		assertThat(saved.getUsername()).isEqualTo(form.username());
		assertThat(passwordEncoder.matches(form.password(), saved.getPassword())).isTrue();
		assertThat(saved.getBirthdate()).isEqualTo(form.birthdate());
		assertThat(saved.getPhone()).isEqualTo(form.phone());
		assertThat(saved.getEmail()).isEqualTo(form.email());
		assertThat(saved.getTeam()).isNull();
		verify(coachRepository).save(any(Coach.class));
	}

	//-------------UPDATE COACH-----------
	@Test
	void updateWithSameUsernameCaseInsensitive() {
		Coach c = coachNoTeam();
		String originalPassword = c.getPassword();
		LocalDate originalBirthdate = c.getBirthdate();
		when(coachRepository.findById(c.getId())).thenReturn(Optional.of(c));

		CoachFormDTO form = new CoachFormDTO(
				"newName", "newSurname", c.getUsername().toUpperCase(),
				"", "", LocalDate.of(2000, 1, 1), "3339999999",
				"new@mail.it"
		);

		coachService.updateCoach(c.getId(), c.getId(), form);

		verifyNoInteractions(userAccountService);
		assertThat(c.getName()).isEqualTo("newName");
		assertThat(c.getSurname()).isEqualTo("newSurname");
		assertThat(c.getUsername()).isEqualTo(form.username().toUpperCase());
		assertThat(c.getPhone()).isEqualTo("3339999999");
		assertThat(c.getEmail()).isEqualTo("new@mail.it");
		assertThat(c.getPassword()).isEqualTo(originalPassword);
		assertThat(c.getBirthdate()).isEqualTo(originalBirthdate);
	}

	@Test
	void usernameAlreadyTakenInUpdate(){
		Coach c = coachNoTeam();
		String originalUsername = c.getUsername();
		String originalName = c.getName();
		when(coachRepository.findById(c.getId())).thenReturn(Optional.of(c));
		when(userAccountService.isUsernameTaken("newUsername")).thenReturn(true);

		CoachFormDTO form = new CoachFormDTO("newName", "newSurname", "newUsername","",
				"", c.getBirthdate(), "333222111", "new4@mail.it");

		assertThatThrownBy(() -> coachService.updateCoach(c.getId(), c.getId(), form)).isInstanceOf(BusinessRuleException.class)
				.hasMessageContaining("Lo username inserito è già in uso");
		assertThat(c.getUsername()).isEqualTo(originalUsername);
		assertThat(c.getName()).isEqualTo(originalName);
	}

	@Test
	void correctUpdate(){
		Coach c = coachNoTeam();
		String originalPassword = c.getPassword();
		LocalDate originalBirthdate = c.getBirthdate();
		when(coachRepository.findById(c.getId())).thenReturn(Optional.of(c));

		CoachFormDTO form = new CoachFormDTO(
				"newName", "newSurname", "newUsername",
				"", "", LocalDate.of(2000, 1, 1), "3339999999",
				"new@mail.it"
		);

		coachService.updateCoach(c.getId(), c.getId(), form);
		assertThat(c.getName()).isEqualTo("newName");
		assertThat(c.getSurname()).isEqualTo("newSurname");
		assertThat(c.getUsername()).isEqualTo("newUsername");
		assertThat(c.getPhone()).isEqualTo("3339999999");
		assertThat(c.getEmail()).isEqualTo("new@mail.it");
		assertThat(c.getPassword()).isEqualTo(originalPassword);
		assertThat(c.getBirthdate()).isEqualTo(originalBirthdate);
		verify(userAccountService).isUsernameTaken("newUsername");
	}

	@ParameterizedTest
	@CsvSource({
			"false, false",
			"false, true",
			"true,  true"
	})
	void getDetailsVisibility(boolean owner, boolean showContacts) {
		Coach c = coachWithTeam();
		c.setPhone("3331234567");
		c.setEmail("coach@mail.it");
		when(coachRepository.findById(c.getId())).thenReturn(Optional.of(c));

		CoachDetailsDTO dto = coachService.getDetails(c.getId(), owner, showContacts);

		assertThat(dto.owner()).isEqualTo(owner);
		assertThat(dto.birthdate()).isEqualTo(owner ? c.getBirthdate() : null);
		assertThat(dto.phone()).isEqualTo(showContacts ? "3331234567" : null);
		assertThat(dto.email()).isEqualTo(showContacts ? "coach@mail.it" : null);
		assertThat(dto.teamId()).isEqualTo(c.getTeam().getId());
		assertThat(dto.teamName()).isEqualTo(c.getTeam().getName());
	}

}
