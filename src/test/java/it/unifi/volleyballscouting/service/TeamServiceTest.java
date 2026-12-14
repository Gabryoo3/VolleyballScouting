package it.unifi.volleyballscouting.service;

import it.unifi.volleyballscouting.dto.details.TeamDetailsDTO;
import it.unifi.volleyballscouting.dto.forms.TeamFormDTO;
import it.unifi.volleyballscouting.exception.BusinessRuleException;
import it.unifi.volleyballscouting.model.*;
import it.unifi.volleyballscouting.repository.TeamRepository;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.extension.ExtendWith;
import org.junit.jupiter.params.ParameterizedTest;
import org.junit.jupiter.params.provider.CsvSource;
import org.mockito.InjectMocks;
import org.mockito.Mock;
import org.mockito.junit.jupiter.MockitoExtension;
import org.springframework.security.access.AccessDeniedException;

import static org.assertj.core.api.Assertions.assertThat;
import static org.assertj.core.api.Assertions.assertThatThrownBy;
import static org.mockito.Mockito.*;
import static it.unifi.volleyballscouting.model.TestData.*;

import java.util.Optional;
import java.util.UUID;

@ExtendWith(MockitoExtension.class)
public class TeamServiceTest {

	@Mock private TeamRepository teamRepository;
	@Mock private CoachService coachService;

	@InjectMocks private TeamService teamService;

	//----FIND OWNED BY------
	@Test
	void coachWithNoTeam(){
		Coach c = coachWithTeam();
		Team t = c.getTeam();
		t.setCoach(null);
		when(teamRepository.findById(t.getId())).thenReturn(Optional.of(t));
		assertThatThrownBy(() -> teamService.findOwnedBy(t.getId(), c.getId())).isInstanceOf(AccessDeniedException.class)
				.hasMessageContaining("Non puoi modificare questo team");
	}
	@Test
	void wrongCoach(){
		Coach c = coachWithTeam();
		Team t = c.getTeam();
		when(teamRepository.findById(t.getId())).thenReturn(Optional.of(t));
		assertThatThrownBy(() -> teamService.findOwnedBy(t.getId(), UUID.randomUUID())).isInstanceOf(AccessDeniedException.class)
				.hasMessageContaining("Non puoi modificare questo team");
	}
	@Test
	void correctOwned(){
		Coach c = coachWithTeam();
		Team t = c.getTeam();
		when(teamRepository.findById(t.getId())).thenReturn(Optional.of(t));
		assertThat(teamService.findOwnedBy(t.getId(), c.getId())).isEqualTo(t);
	}

	//----------SAVE----------------
	@Test
	void nameAlreadyExists(){
		Coach c = coachNoTeam();
		TeamFormDTO form = teamTemplateForm();
		when(teamRepository.existsTeamByNameIgnoreCase(form.name())).thenReturn(true);
		assertThatThrownBy(() -> teamService.save(form, c.getId())).isInstanceOf(BusinessRuleException.class)
				.hasMessageContaining("Questo nome esiste già tra i team");
		verify(teamRepository, never()).save(any());

	}
	@Test
	void correctlySaved(){
		Coach c = coachNoTeam();
		TeamFormDTO form = teamTemplateForm();
		when(coachService.findById(c.getId())).thenReturn(c);
		when(teamRepository.save(any(Team.class))).thenAnswer(i -> i.getArgument(0));

		Team saved = teamService.save(form, c.getId());

		assertThat(saved.getName()).isEqualTo(form.name());
		assertThat(saved.getAddress()).isNotNull();
		assertThat(saved.getAddress().getStreet()).isEqualTo(form.address().street());
		assertThat(saved.getAddress().getCity()).isEqualTo(form.address().city());
		assertThat(saved.getAddress().getZipCode()).isEqualTo(form.address().zipCode());
		assertThat(saved.getCoach()).isSameAs(c);
		assertThat(c.getTeam()).isSameAs(saved);
		verify(teamRepository).save(any(Team.class));
	}

	//------UPDATE------
	@Test
	void coachNoTeamOnUpdate(){
		Coach c = coachNoTeam();
		TeamFormDTO form = teamTemplateForm();
		assertThatThrownBy(() -> teamService.updateTeam(UUID.randomUUID(), c.getId(), form)).isInstanceOf(AccessDeniedException.class)
				.hasMessageContaining("Non puoi modificare questo team");
		verifyNoInteractions(teamRepository);
	}
	@Test
	void coachWrongTeamOnUpdate(){
		Coach c = coachWithTeam();
		TeamFormDTO form = teamTemplateForm();
		when(coachService.getCoachTeam(c.getId())).thenReturn(c.getTeam());
		assertThatThrownBy(() -> teamService.updateTeam(UUID.randomUUID(), c.getId(), form)).isInstanceOf(AccessDeniedException.class)
				.hasMessageContaining("Non puoi modificare questo team");
		verifyNoInteractions(teamRepository);
	}
	@Test
	void nameAlreadyExistingInUpdate(){
		Coach c = coachWithTeam();
		Team t = c.getTeam();
		TeamFormDTO form = teamTemplateForm();

		when(teamRepository.findById(t.getId())).thenReturn(Optional.of(t));
		when(coachService.getCoachTeam(c.getId())).thenReturn(t);
		when(teamRepository.existsTeamByNameIgnoreCaseAndIdNot(form.name(), t.getId())).thenReturn(true);

		assertThatThrownBy(() -> teamService.updateTeam(t.getId(), c.getId(), form)).isInstanceOf(BusinessRuleException.class)
				.hasMessageContaining("Il nome del team inserito esiste già");
	}

	@Test
	void correctUpdate(){
		Coach c = coachWithTeam();
		Team t = c.getTeam();
		TeamFormDTO form = teamTemplateForm();

		when(teamRepository.findById(t.getId())).thenReturn(Optional.of(t));
		when(coachService.getCoachTeam(c.getId())).thenReturn(t);

		teamService.updateTeam(t.getId(), c.getId(), form);

		assertThat(t.getName()).isEqualTo(form.name());
		assertThat(t.getAddress()).isNotNull();
		assertThat(t.getAddress().getStreet()).isEqualTo(form.address().street());
		assertThat(t.getAddress().getCity()).isEqualTo(form.address().city());
		assertThat(t.getAddress().getZipCode()).isEqualTo(form.address().zipCode());
		assertThat(t.getCoach()).isSameAs(c);
		assertThat(c.getTeam()).isSameAs(t);
	}

	//--------GET DETAILS--------

	@ParameterizedTest
	@CsvSource({
			"true,  true,  true",
			"true,  true,  false",
			"false, false, true"
	})
	void getDetailsVisibility(boolean hasCoach, boolean hasAddress, boolean isOwnerCoach) {
		Coach c = coachWithTeam();
		Team t = c.getTeam();
		UUID viewerId = isOwnerCoach ? c.getId() : UUID.randomUUID();
		if (!hasCoach) t.setCoach(null);
		if (!hasAddress) t.setAddress(null);
		when(teamRepository.findById(t.getId())).thenReturn(Optional.of(t));

		TeamDetailsDTO dto = teamService.getDetails(t.getId(), viewerId);

		assertThat(dto.id()).isEqualTo(t.getId());
		assertThat(dto.name()).isEqualTo(t.getName());
		assertThat(dto.addressStreet()).isEqualTo(hasAddress ? t.getAddress().getStreet() : null);
		assertThat(dto.addressCity()).isEqualTo(hasAddress ? t.getAddress().getCity() : null);
		assertThat(dto.addressZipCode()).isEqualTo(hasAddress ? t.getAddress().getZipCode() : null);
		assertThat(dto.coachId()).isEqualTo(hasCoach ? c.getId() : null);
		assertThat(dto.coachName()).isEqualTo(hasCoach ? c.getName() + " " + c.getSurname() : null);
		assertThat(dto.editable()).isEqualTo(hasCoach && isOwnerCoach);
	}
}
