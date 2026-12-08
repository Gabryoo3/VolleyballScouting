package it.unifi.volleyballscouting.service;

import it.unifi.volleyballscouting.dto.UserAccount;
import it.unifi.volleyballscouting.exception.BusinessRuleException;
import it.unifi.volleyballscouting.exception.ResourceNotFoundException;
import it.unifi.volleyballscouting.model.*;
import it.unifi.volleyballscouting.repository.AdminRepository;
import it.unifi.volleyballscouting.repository.CoachRepository;
import it.unifi.volleyballscouting.repository.PlayerRepository;
import it.unifi.volleyballscouting.repository.RefereeRepository;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.extension.ExtendWith;
import org.junit.jupiter.params.ParameterizedTest;
import org.junit.jupiter.params.provider.NullAndEmptySource;
import org.junit.jupiter.params.provider.ValueSource;
import org.mockito.Mock;
import org.mockito.junit.jupiter.MockitoExtension;
import org.springframework.security.crypto.bcrypt.BCryptPasswordEncoder;
import org.springframework.security.crypto.password.PasswordEncoder;

import java.time.LocalDate;
import java.util.Optional;
import java.util.UUID;

import static org.assertj.core.api.Assertions.assertThat;
import static org.assertj.core.api.Assertions.assertThatThrownBy;
import static it.unifi.volleyballscouting.model.TestData.assignId;
import static org.mockito.Mockito.*;

@ExtendWith(MockitoExtension.class)
public class UserAccountServiceTest {
	@Mock private AdminRepository adminRepository;
	@Mock private CoachRepository coachRepository;
	@Mock private PlayerRepository playerRepository;
	@Mock private RefereeRepository refereeRepository;
	private final PasswordEncoder encoder = new BCryptPasswordEncoder();

	private UserAccountService service;

	@BeforeEach
	void setUp(){
		service = new UserAccountService(adminRepository, coachRepository, playerRepository, refereeRepository, encoder);
	}

	private Coach coachWithPassword(String raw){
		return assignId(new Coach("Ajeje", "Brazorf", "ajebra", encoder.encode(raw), LocalDate.of(1990, 9, 12)));
	}
	//------------------------------PASSWORD CHANGE---------------------------
	@Test
	void changePasswordSuccessfully(){
		Coach c = coachWithPassword("test1234");
		when(coachRepository.findById(c.getId())).thenReturn(Optional.of(c));
		service.changePassword(c.getId(), "test1234", "newTest5678", "newTest5678");
		assertThat(encoder.matches("newTest5678", c.getPassword())).isTrue();
		assertThat(encoder.matches("test1234", c.getPassword())).isFalse();
	}

	@Test
	void newAndRepeatMismatch(){
		Coach c = coachWithPassword("test1234");
		assertThatThrownBy(() -> service.changePassword(c.getId(), "test1234", "newTest5678", "newTest56710"))
				.isInstanceOf(BusinessRuleException.class).hasMessageContaining("La nuova password e la ripetuta non coincidono");
		assertThat(encoder.matches("test1234", c.getPassword())).isTrue();
		verifyNoInteractions(adminRepository, coachRepository, playerRepository, refereeRepository);
	}
	@Test
	void oldPasswordWrong(){
		Coach c = coachWithPassword("test1234");
		when(coachRepository.findById(c.getId())).thenReturn(Optional.of(c));
		assertThatThrownBy(() -> service.changePassword(c.getId(), "test1236", "newTest5678", "newTest5678"))
				.isInstanceOf(BusinessRuleException.class).hasMessageContaining("La password attuale non è corretta");
		assertThat(encoder.matches("test1234", c.getPassword())).isTrue();
	}

	@Test
	void oldAndNewPasswordEqual(){
		Coach c = coachWithPassword("test1234");
		when(coachRepository.findById(c.getId())).thenReturn(Optional.of(c));
		assertThatThrownBy(() -> service.changePassword(c.getId(), "test1234", "test1234", "test1234"))
				.isInstanceOf(BusinessRuleException.class).hasMessageContaining("La nuova password non può essere uguale alla vecchia");
		assertThat(encoder.matches("test1234", c.getPassword())).isTrue();
	}

	@Test
	void accountNotFound(){
		UUID id = UUID.randomUUID();
		assertThatThrownBy(() -> service.changePassword(id, "test1234","newTest5678", "newTest5678"))
				.isInstanceOf(ResourceNotFoundException.class).hasMessageContaining("Account non trovato");
	}
	//-----------------------FIND ACCOUNT BY ID-------------------------------
	@Test
	void findPlayer(){
		Player p1 = assignId(new Player ("test1", "test2", "test3", "test4", LocalDate.of(1990, 12, 10), 20, PlayerRole.ALZATORE));
		when(playerRepository.findById(p1.getId())).thenReturn(Optional.of(p1));
		assertThat(service.findAccountById(p1.getId())).isSameAs(p1);
	}
	@Test
	void findAccountStops(){
		Coach c = coachWithPassword("test1234");
		when(coachRepository.findById(c.getId())).thenReturn(Optional.of(c));
		assertThat(service.findAccountById(c.getId())).isSameAs(c);
		verifyNoInteractions(refereeRepository, playerRepository);
	}

	//---------------------FIND BY USERNAME----------------------------
	@Test
	void findByUsernameAdmin(){
		Admin a = assignId(new Admin("Mario", "Rossi", "mrossi", "hash"));
		when(adminRepository.findByUsernameIgnoreCase("mrossi")).thenReturn(Optional.of(a));

		Optional<UserAccount> result = service.findByUsername("mrossi");

		assertThat(result).isPresent();
		assertThat(result.get().role()).isEqualTo("ADMIN");
		assertThat(result.get().id()).isEqualTo(a.getId());
		assertThat(result.get().username()).isEqualTo("mrossi");
		verifyNoInteractions(coachRepository, refereeRepository, playerRepository);   // si ferma al primo
	}

	@Test
	void findByUsernameCoach(){
		Coach c = coachWithPassword("test1234");
		when(coachRepository.findByUsernameIgnoreCase("ajebra")).thenReturn(Optional.of(c));

		Optional<UserAccount> result = service.findByUsername("ajebra");

		assertThat(result).isPresent();
		assertThat(result.get().role()).isEqualTo("COACH");
		assertThat(result.get().id()).isEqualTo(c.getId());
		verifyNoInteractions(refereeRepository, playerRepository);
	}

	@Test
	void findByUsernameReferee(){
		Referee r = assignId(new Referee("Giulio", "Romanotti", "giuromanref", "hash", LocalDate.of(1970, 5, 23)));
		when(refereeRepository.findByUsernameIgnoreCase("giuromanref")).thenReturn(Optional.of(r));

		Optional<UserAccount> result = service.findByUsername("giuromanref");

		assertThat(result).isPresent();
		assertThat(result.get().role()).isEqualTo("REFEREE");
		assertThat(result.get().id()).isEqualTo(r.getId());
		verifyNoInteractions(playerRepository);
	}

	@Test
	void findByUsernamePlayer(){
		Player p = assignId(new Player("test1", "test2", "pluser", "hash", LocalDate.of(1990, 12, 10), 20, PlayerRole.ALZATORE));
		when(playerRepository.findByUsernameIgnoreCase("pluser")).thenReturn(Optional.of(p));

		Optional<UserAccount> result = service.findByUsername("pluser");

		assertThat(result).isPresent();
		assertThat(result.get().role()).isEqualTo("PLAYER");
		assertThat(result.get().id()).isEqualTo(p.getId());
	}

	@Test
	void findByUsernameNotFound(){
		assertThat(service.findByUsername("nessuno")).isEmpty();
	}

	@ParameterizedTest
	@NullAndEmptySource
	@ValueSource(strings = {" ", "   "})
	void findByUsernameBlank(String username){
		assertThat(service.findByUsername(username)).isEmpty();
		verifyNoInteractions(adminRepository, coachRepository, refereeRepository, playerRepository);
	}

	@Test
	void usernameTaken(){
		Admin a = assignId(new Admin("Mario", "Rossi", "mrossi", "hash"));
		when(adminRepository.findByUsernameIgnoreCase("mrossi")).thenReturn(Optional.of(a));

		assertThat(service.isUsernameTaken("mrossi")).isTrue();
		assertThat(service.isUsernameTaken("libero")).isFalse();
	}


}
