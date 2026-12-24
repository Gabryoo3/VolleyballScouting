package it.unifi.volleyballscouting.service;

import it.unifi.volleyballscouting.dto.PlayerRosterDTO;
import it.unifi.volleyballscouting.dto.details.PlayerDetailsDTO;
import it.unifi.volleyballscouting.dto.forms.PlayerFormDTO;

import it.unifi.volleyballscouting.exception.BusinessRuleException;
import it.unifi.volleyballscouting.model.*;
import it.unifi.volleyballscouting.repository.PlayerRepository;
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

import java.time.LocalDate;
import java.util.List;
import java.util.Optional;
import java.util.UUID;

import static it.unifi.volleyballscouting.model.TestData.*;
import static org.assertj.core.api.Assertions.assertThat;
import static org.assertj.core.api.Assertions.assertThatThrownBy;
import static org.mockito.ArgumentMatchers.any;
import static org.mockito.Mockito.*;

@ExtendWith(MockitoExtension.class)
public class PlayerServiceTest {

	@Mock private TeamService teamService;
	@Spy private PasswordEncoder passwordEncoder = new BCryptPasswordEncoder(4);
	@Mock private UserAccountService userAccountService;
	@Mock private PlayerRepository playerRepository;

	@InjectMocks PlayerService playerService;

	//------FIND OWNED BY--------

	@Test
	void playerWithNoTeam(){
		Player p = playerOfTeam(null, 0);
		when(playerRepository.findById(p.getId())).thenReturn(Optional.of(p));
		assertThatThrownBy(() -> playerService.findOwnedBy(p.getId(), UUID.randomUUID())).isInstanceOf(AccessDeniedException.class)
				.hasMessageContaining("Il giocatore non appartiene alla tua squadra");
	}

	@Test
	void playerInWrongTeam(){
		Coach c1 = coachWithTeam();
		Coach c2 = coachNoTeam();
		Address a = new Address("Roma", "Firenze", "50555");
		Team t = assignId(new Team("testT2", a, c2));
		c2.setTeam(t);
		Player p = playerOfTeam(t, 14);
		when(playerRepository.findById(p.getId())).thenReturn(Optional.of(p));
		assertThatThrownBy(() -> playerService.findOwnedBy(p.getId(), c1.getTeam().getId()))
				.isInstanceOf(AccessDeniedException.class).hasMessageContaining("Il giocatore non appartiene alla tua squadra");
	}

	@Test
	void playerCorrectlyOwned(){
		Coach c = coachWithTeam();
		Player p = playerOfTeam(c.getTeam(), 15);
		when(playerRepository.findById(p.getId())).thenReturn(Optional.of(p));
		assertThat(playerService.findOwnedBy(p.getId(), c.getTeam().getId())).isEqualTo(p);
	}

	//--------SAVE--------

	@Test
	void usernameAlreadyUsedInSave(){
		Coach c = coachWithTeam();
		PlayerFormDTO form = playerTemplateForm(c, 15);
		when(userAccountService.isUsernameTaken(form.username())).thenReturn(true);

		assertThatThrownBy(() -> playerService.save(form, c.getTeam().getId())).isInstanceOf(BusinessRuleException.class)
				.hasMessageContaining("Lo username inserito è già in uso");
		verifyNoInteractions(playerRepository, teamService);
	}

	@Test
	void numberAlreadyTakenInSave(){
		Coach c = coachWithTeam();
		PlayerFormDTO form = playerTemplateForm(c, 15);
		when(playerRepository.existsByTeamIdAndNumber(c.getTeam().getId(), 15)).thenReturn(true);
		assertThatThrownBy(() -> playerService.save(form, c.getTeam().getId())).isInstanceOf(BusinessRuleException.class)
				.hasMessageContaining("Il numero inserito è già assegnato nel team");
		verifyNoInteractions(teamService);
		verify(playerRepository, never()).save(any());
	}

	@Test
	void saveCorrectly(){
		Coach c = coachWithTeam();
		PlayerFormDTO form = playerTemplateForm(c, 15);
		when(teamService.findById(c.getTeam().getId())).thenReturn(c.getTeam());

		String tempPassword = playerService.save(form, c.getTeam().getId());
		ArgumentCaptor<Player> captor = ArgumentCaptor.forClass(Player.class);
		verify(playerRepository).save(captor.capture());
		Player saved = captor.getValue();

		assertThat(tempPassword).isNotBlank().hasSize(8);
		assertThat(saved.getPassword()).isNotEqualTo(tempPassword);
		assertThat(passwordEncoder.matches(tempPassword, saved.getPassword())).isTrue();

		assertThat(saved.getName()).isEqualTo(form.name());
		assertThat(saved.getSurname()).isEqualTo(form.surname());
		assertThat(saved.getUsername()).isEqualTo(form.username());
		assertThat(saved.getBirthdate()).isEqualTo(form.birthdate());
		assertThat(saved.getNumber()).isEqualTo(form.number());
		assertThat(saved.getRole()).isEqualTo(form.role());
		assertThat(saved.getPhone()).isEqualTo(form.phone());
		assertThat(saved.getEmail()).isEqualTo(form.email());
		assertThat(saved.getTeam()).isSameAs(c.getTeam());
	}

	//--------UPDATE------------
	@Test
	void usernameAlreadyTakenInUpdate(){
		Coach c = coachWithTeam();
		Player p = playerOfTeam(c.getTeam(), 15);
		String originalUsername = p.getUsername();
		when(playerRepository.findById(p.getId())).thenReturn(Optional.of(p));
		PlayerFormDTO form = new PlayerFormDTO("Pietro", "Smusi", "pieSmu99",
				LocalDate.of(2010, 11,10), 15, PlayerRole.LIBERO, "333445544", "piesmu@mail.it");
		when(userAccountService.isUsernameTaken(form.username())).thenReturn(true);
		assertThatThrownBy(() -> playerService.updatePlayer(c.getTeam().getId(), p.getId(), form)).isInstanceOf(BusinessRuleException.class)
				.hasMessageContaining("L'username inserito è già in uso");
		assertThat(p.getUsername()).isEqualTo(originalUsername);
	}

	@Test
	void numberAlreadyTakenInUpdate(){
		Coach c = coachWithTeam();
		Player p = playerOfTeam(c.getTeam(), 15);
		when(playerRepository.findById(p.getId())).thenReturn(Optional.of(p));
		PlayerFormDTO form = new PlayerFormDTO("Pietro", "Smusi", "pieSmu99",
				LocalDate.of(2010, 11,10), 15, PlayerRole.LIBERO, "333445544", "piesmu@mail.it");
		when(playerRepository.existsByTeamIdAndNumberAndIdNot(c.getTeam().getId(), 15, p.getId())).thenReturn(true);
		assertThatThrownBy(() -> playerService.updatePlayer(c.getTeam().getId(), p.getId(), form)).isInstanceOf(BusinessRuleException.class)
				.hasMessageContaining("Il numero inserito è già assegnato nel team");
	}
	@Test
	void sameUsernameInUpdate(){
		Coach c = coachWithTeam();
		Player p = playerOfTeam(c.getTeam(), 15);
		String originalPassword = p.getPassword();
		LocalDate originalBirthdate = p.getBirthdate();
		
		when(playerRepository.findById(p.getId())).thenReturn(Optional.of(p));
		PlayerFormDTO form = new PlayerFormDTO("newName", "newSurname", p.getUsername().toUpperCase(),
				LocalDate.of(2010, 11,10), 15, PlayerRole.LIBERO, "333445544", "piesmunew@mail.it");

		playerService.updatePlayer(c.getTeam().getId(), p.getId(), form);
		
		verifyNoInteractions(userAccountService);

		assertThat(p.getName()).isEqualTo("newName");
		assertThat(p.getSurname()).isEqualTo("newSurname");
		assertThat(p.getUsername()).isEqualTo(form.username().toUpperCase());
		assertThat(p.getPassword()).isEqualTo(originalPassword);
		assertThat(p.getBirthdate()).isEqualTo(originalBirthdate);
		assertThat(p.getRole()).isEqualTo(form.role());
		assertThat(p.getNumber()).isEqualTo(form.number());
		assertThat(p.getPhone()).isEqualTo("333445544");
		assertThat(p.getEmail()).isEqualTo("piesmunew@mail.it");
	}

	@Test
	void correctUpdate(){
		Coach c = coachWithTeam();
		Player p = playerOfTeam(c.getTeam(), 15);
		String originalPassword = p.getPassword();
		LocalDate originalBirthdate = p.getBirthdate();

		when(playerRepository.findById(p.getId())).thenReturn(Optional.of(p));
		PlayerFormDTO form = new PlayerFormDTO("newName", "newSurname", "newUsername",
				LocalDate.of(2010, 11,10), 15, PlayerRole.LIBERO, "333445544", "piesmunew@mail.it");

		playerService.updatePlayer(c.getTeam().getId(), p.getId(), form);

		assertThat(p.getName()).isEqualTo("newName");
		assertThat(p.getSurname()).isEqualTo("newSurname");
		assertThat(p.getUsername()).isEqualTo("newUsername");
		assertThat(p.getPassword()).isEqualTo(originalPassword);
		assertThat(p.getBirthdate()).isEqualTo(originalBirthdate);
		assertThat(p.getRole()).isEqualTo(form.role());
		assertThat(p.getNumber()).isEqualTo(form.number());
		assertThat(p.getPhone()).isEqualTo("333445544");
		assertThat(p.getEmail()).isEqualTo("piesmunew@mail.it");
	}

	//---------PLAYER NUMBERS--------
	@Test
	void numberTakenWithNoArguments(){
		Player p = playerOfTeam(null, 0);
		assertThat(playerService.isNumberAlreadyTaken(null, null, p.getId())).isFalse();
		assertThat(playerService.isNumberAlreadyTaken(null, 10, p.getId())).isFalse();
		assertThat(playerService.isNumberAlreadyTaken(UUID.randomUUID(), null, null)).isFalse();
		verifyNoInteractions(playerRepository);
	}
	@Test
	void numberCheckWithNoPlayerId(){
		UUID teamId = UUID.randomUUID();
		when(playerRepository.existsByTeamIdAndNumber(teamId, 10)).thenReturn(true);
		assertThat(playerService.isNumberAlreadyTaken(teamId, 10, null)).isTrue();
		verify(playerRepository).existsByTeamIdAndNumber(teamId, 10);
		verifyNoMoreInteractions(playerRepository);
	}
	@Test
	void numberCheckWithPlayerId() {
		UUID teamId = UUID.randomUUID();
		UUID playerId = UUID.randomUUID();
		when(playerRepository.existsByTeamIdAndNumberAndIdNot(teamId, 10, playerId)).thenReturn(true);

		assertThat(playerService.isNumberAlreadyTaken(teamId, 10, playerId)).isTrue();

		verify(playerRepository).existsByTeamIdAndNumberAndIdNot(teamId, 10, playerId);
		verifyNoMoreInteractions(playerRepository);
	}

	//--------SHOW CONTACTS--------------
	@ParameterizedTest
	@CsvSource({
			"false, false",
			"false, true",
			"true,  true"
	})
	void getDetailsVisibility(boolean owner, boolean showContacts) {
		Coach c = coachWithTeam();
		Player p = playerOfTeam(c.getTeam(), 15);

		when(playerRepository.findById(p.getId())).thenReturn(Optional.of(p));

		PlayerDetailsDTO dto = playerService.getDetails(p.getId(), owner ? c.getId() : UUID.randomUUID(), showContacts);

		assertThat(dto.editable()).isEqualTo(owner);
		assertThat(dto.birthdate()).isEqualTo(p.getBirthdate());
		assertThat(dto.phone()).isEqualTo(showContacts ? p.getPhone() : null);
		assertThat(dto.email()).isEqualTo(showContacts ? p.getEmail() : null);
	}

	//------ROSTER-----------
	@Test
	void getRosterOf2Players(){
		Coach c = coachWithTeam();
		Player p1 = playerOfTeam(c.getTeam(), 15);
		Player p2 = playerOfTeam(c.getTeam(), 3);
		p2.setName("Renzo");
		p2.setSurname("Raschioni");
		p2.setRole(PlayerRole.SCHIACCIATORE_BANDA);

		when(playerRepository.findByTeamIdOrderByNumberAsc(c.getTeam().getId()))
				.thenReturn(List.of(p1,p2));
		List<PlayerRosterDTO> roster = playerService.getRoster(c.getTeam().getId());

		assertThat(roster).hasSize(2);

		assertThat(roster.getFirst().id()).isEqualTo(p1.getId());
		assertThat(roster.getFirst().name()).isEqualTo(p1.getName());
		assertThat(roster.getFirst().surname()).isEqualTo(p1.getSurname());
		assertThat(roster.getFirst().number()).isEqualTo(p1.getNumber());
		assertThat(roster.getFirst().role()).isEqualTo(p1.getRole());

		assertThat(roster.get(1).id()).isEqualTo(p2.getId());
		assertThat(roster.get(1).name()).isEqualTo(p2.getName());
		assertThat(roster.get(1).surname()).isEqualTo(p2.getSurname());
		assertThat(roster.get(1).number()).isEqualTo(p2.getNumber());
		assertThat(roster.get(1).role()).isEqualTo(p2.getRole());
	}


}
