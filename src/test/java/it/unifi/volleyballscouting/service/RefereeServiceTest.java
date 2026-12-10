package it.unifi.volleyballscouting.service;

import it.unifi.volleyballscouting.dto.details.CoachDetailsDTO;
import it.unifi.volleyballscouting.dto.forms.CoachFormDTO;
import it.unifi.volleyballscouting.dto.forms.RefereeFormDTO;
import it.unifi.volleyballscouting.exception.BusinessRuleException;
import it.unifi.volleyballscouting.model.Coach;
import it.unifi.volleyballscouting.model.Referee;
import it.unifi.volleyballscouting.repository.CoachRepository;
import it.unifi.volleyballscouting.repository.RefereeRepository;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.extension.ExtendWith;
import org.junit.jupiter.params.ParameterizedTest;
import org.junit.jupiter.params.provider.CsvSource;
import org.mockito.ArgumentCaptor;
import org.mockito.InjectMocks;
import org.mockito.Mock;
import org.mockito.Spy;
import org.mockito.junit.jupiter.MockitoExtension;
import org.springframework.security.access.AccessDeniedException;
import org.springframework.security.crypto.bcrypt.BCryptPasswordEncoder;
import org.springframework.security.crypto.password.PasswordEncoder;

import java.sql.Ref;
import java.time.LocalDate;
import java.util.Optional;
import java.util.UUID;

import static it.unifi.volleyballscouting.model.TestData.*;
import static org.assertj.core.api.Assertions.assertThat;
import static org.assertj.core.api.Assertions.assertThatThrownBy;
import static org.mockito.ArgumentMatchers.any;
import static org.mockito.Mockito.*;

@ExtendWith(MockitoExtension.class)
public class RefereeServiceTest {

	@Mock private RefereeRepository refereeRepository;
	@Mock private UserAccountService userAccountService;
	@Spy private PasswordEncoder passwordEncoder = new BCryptPasswordEncoder(4);

	@InjectMocks RefereeService refereeService;

	//-------------FIND OWNED BY--------------------
	@Test
	void editOtherReferee(){
		UUID invalidRequester = UUID.randomUUID();
		Referee r = refereeTemplate();
		assertThatThrownBy(() -> refereeService.findOwnedBy(r.getId(), invalidRequester)).isInstanceOf(AccessDeniedException.class)
				.hasMessageContaining("Non puoi modificare un altro arbitro");
		verifyNoInteractions(refereeRepository);
	}

	@Test
	void correctlyFindOwned(){
		Referee r = refereeTemplate();
		when(refereeRepository.findById(r.getId())).thenReturn(Optional.of(r));
		assertThat(refereeService.findOwnedBy(r.getId(), r.getId())).isEqualTo(r);
	}

	//-----------------SAVE TEST-------------------

	@Test
	void usernameAlreadyTakenInSave(){
		RefereeFormDTO form = refereeTemplateForm();
		when(userAccountService.isUsernameTaken(form.username())).thenReturn(true);
		assertThatThrownBy(() -> refereeService.save(form)).isInstanceOf(BusinessRuleException.class)
				.hasMessageContaining("Lo username inserito è già in uso");
	}

	@Test
	void saveCorrectly(){
		RefereeFormDTO form = refereeTemplateForm();

		String tempPassword = refereeService.save(form);

		ArgumentCaptor<Referee> captor = ArgumentCaptor.forClass(Referee.class);
		verify(refereeRepository).save(captor.capture());
		Referee saved = captor.getValue();

		assertThat(tempPassword).isNotBlank().hasSize(8);
		assertThat(saved.getPassword()).isNotEqualTo(tempPassword);
		assertThat(passwordEncoder.matches(tempPassword, saved.getPassword())).isTrue();

		assertThat(saved.getName()).isEqualTo(form.name());
		assertThat(saved.getSurname()).isEqualTo(form.surname());
		assertThat(saved.getUsername()).isEqualTo(form.username());
		assertThat(saved.getBirthdate()).isEqualTo(form.birthdate());
		assertThat(saved.getPhone()).isEqualTo(form.phone());
		assertThat(saved.getEmail()).isEqualTo(form.email());
	}

	//-----------REFEREE UPDATE---------
	@Test
	void updateWithSameUsernameCaseInsensitive(){
		Referee r = refereeTemplate();
		String originalPassword = r.getPassword();
		LocalDate originalBirthdate = r.getBirthdate();
		when(refereeRepository.findById(r.getId())).thenReturn(Optional.of(r));
		
		RefereeFormDTO form = new RefereeFormDTO(
				"newName", "newSurname", r.getUsername().toUpperCase(), 
				LocalDate.of(1970,5,23), "3344554454", "refnew@mail.it"
		);
		
		refereeService.updateReferee(r.getId(), form);
		
		verifyNoInteractions(userAccountService);
		assertThat(r.getName()).isEqualTo("newName");
		assertThat(r.getSurname()).isEqualTo("newSurname");
		assertThat(r.getUsername()).isEqualTo(form.username().toUpperCase());
		assertThat(r.getPhone()).isEqualTo("3344554454");
		assertThat(r.getEmail()).isEqualTo("refnew@mail.it");
		assertThat(r.getPassword()).isEqualTo(originalPassword);
		assertThat(r.getBirthdate()).isEqualTo(originalBirthdate);
	}

	@Test
	void usernameAlreadyTakenInUpdate(){
		Referee r = refereeTemplate();
		String originalPassword = r.getPassword();
		String originalUsername = r.getUsername();
		LocalDate originalBirthDate = r.getBirthdate();
		when(refereeRepository.findById(r.getId())).thenReturn(Optional.of(r));
		when(userAccountService.isUsernameTaken("newUsername")).thenReturn(true);

		RefereeFormDTO form = new RefereeFormDTO(
				"newName", "newSurname", "newUsername",
				LocalDate.of(1970,5,23), "3344554454", "refnew@mail.it"
		);

		assertThatThrownBy(() -> refereeService.updateReferee(r.getId(), form)).isInstanceOf(BusinessRuleException.class)
				.hasMessageContaining("Lo username inserito è già in uso");
		assertThat(r.getUsername()).isEqualTo(originalUsername);
		assertThat(r.getPassword()).isEqualTo(originalPassword);
		assertThat(r.getBirthdate()).isEqualTo(originalBirthDate);
		verify(refereeRepository, never()).save(any());
	}

	@Test
	void correctlyUpdated(){
		Referee r = refereeTemplate();
		String originalPassword = r.getPassword();
		LocalDate originalBirthdate = r.getBirthdate();
		when(refereeRepository.findById(r.getId())).thenReturn(Optional.of(r));

		RefereeFormDTO form = new RefereeFormDTO(
				"newName", "newSurname", "newUsername",
				LocalDate.of(1970,5,23), "3344554454", "refnew@mail.it"
		);

		refereeService.updateReferee(r.getId(), form);
		assertThat(r.getName()).isEqualTo("newName");
		assertThat(r.getSurname()).isEqualTo("newSurname");
		assertThat(r.getUsername()).isEqualTo("newUsername");
		assertThat(r.getPhone()).isEqualTo("3344554454");
		assertThat(r.getEmail()).isEqualTo("refnew@mail.it");
		assertThat(r.getPassword()).isEqualTo(originalPassword);
		assertThat(r.getBirthdate()).isEqualTo(originalBirthdate);
	}

}
