package it.unifi.volleyballscouting.service;

import it.unifi.volleyballscouting.dto.forms.PlayerFormDTO;
import it.unifi.volleyballscouting.dto.forms.RefereeFormDTO;
import it.unifi.volleyballscouting.exception.BusinessRuleException;
import it.unifi.volleyballscouting.model.*;
import it.unifi.volleyballscouting.repository.PlayerRepository;
import it.unifi.volleyballscouting.repository.RefereeRepository;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.extension.ExtendWith;
import org.mockito.ArgumentCaptor;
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
		assertThatThrownBy(() -> playerService.findOwnedBy(p.getId(), null)).isInstanceOf(AccessDeniedException.class)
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
	}

	@Test
	void numberAlr

}
