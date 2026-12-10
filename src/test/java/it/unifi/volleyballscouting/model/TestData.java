package it.unifi.volleyballscouting.model;

import it.unifi.volleyballscouting.dto.forms.CoachFormDTO;
import it.unifi.volleyballscouting.dto.forms.MatchFormDTO;
import it.unifi.volleyballscouting.dto.forms.PlayerFormDTO;
import it.unifi.volleyballscouting.dto.forms.RefereeFormDTO;
import it.unifi.volleyballscouting.dto.scouting.ScoutRowDTO;
import it.unifi.volleyballscouting.dto.scouting.ScoutSetFormDTO;
import org.springframework.test.util.ReflectionTestUtils;

import java.time.LocalDate;
import java.time.LocalDateTime;
import java.util.List;
import java.util.UUID;


public class TestData {
	public static <T extends BaseModel> T assignId(T entity){
		ReflectionTestUtils.setField(entity, "id", UUID.randomUUID());
		return entity;
	}

	public static Match startedMatch() {
		Match m = newMatch();
		m.start();
		return m;
	}

	public static Match newMatch() {
		Address homeAddress = new Address("Roma", "Firenze", "50555");
		Address guestAddress = new Address("Napoli", "Prato", "59100");
		Coach homeCoach = assignId(new Coach("Giulio", "Bianchi", "giubia", "test1234", LocalDate.of(1990, 10, 23)));
		Coach guestCoach = assignId(new Coach("Alessio", "Rossini", "aleros", "test1234", LocalDate.of(1984, 3, 15)));
		Referee ref = assignId(new Referee("Giulio", "Romanotti", "giuromanref", "test4321", LocalDate.of(1970, 5, 23)));
		Team home = assignId(new Team("CasaRosa", homeAddress, homeCoach));
		Team guest = assignId( new Team("Hohahola", guestAddress, guestCoach));
		homeCoach.setTeam(home);
		guestCoach.setTeam(guest);
		return assignId( new Match(home, guest, LocalDateTime.now(), ref));
	}

	public static Coach coachNoTeam(){
		return assignId(new Coach("test1", "test2", "test3", "test4", LocalDate.of(1970, 11, 23)));
	}

	public static Coach coachWithTeam(){
		Coach c = coachNoTeam();
		Address a = new Address("test1", "test2", "test3");
		Team t = assignId(new Team("test", a, c));
		c.setTeam(t);
		return c;
	}

	public static ScoutSetFormDTO scoutFormWithRow(Player p1, Player p2) {
		ScoutRowDTO row1 = new ScoutRowDTO(p1.getId(), 1, 1, 1, 0, 0, 0, 0, 0, 0, 0, 0, 0, 0);
		ScoutRowDTO row2 = new ScoutRowDTO(p2.getId(), 2, 2, 2, 2, 2, 2, 2, 2, 2, 2, 2, 2, 2);
		return new ScoutSetFormDTO(List.of(row1, row2));
	}

	public static Match matchAt(LocalDateTime time){
		Address homeAddress = new Address("Roma", "Firenze", "50555");
		Address guestAddress = new Address("Napoli", "Prato", "59100");
		Coach homeCoach = assignId(new Coach("Giulio", "Bianchi", "giubia", "test1234", LocalDate.of(1990, 10, 23)));
		Coach guestCoach = assignId(new Coach("Alessio", "Rossini", "aleros", "test1234", LocalDate.of(1984, 3, 15)));
		Referee ref = assignId(new Referee("Giulio", "Romanotti", "giuromanref", "test4321", LocalDate.of(1970, 5, 23)));
		Team home = assignId(new Team("CasaRosa", homeAddress, homeCoach));
		Team guest = assignId( new Team("Hohahola", guestAddress, guestCoach));
		homeCoach.setTeam(home);
		guestCoach.setTeam(guest);
		return assignId(new Match (home, guest, time, ref));
	}

	public static MatchFormDTO matchTemplateForm(){
		Address homeAddress = new Address("Roma", "Firenze", "50555");
		Address guestAddress = new Address("Napoli", "Prato", "59100");
		Coach homeCoach = assignId(new Coach("Giulio", "Bianchi", "giubia", "test1234", LocalDate.of(1990, 10, 23)));
		Coach guestCoach = assignId(new Coach("Alessio", "Rossini", "aleros", "test1234", LocalDate.of(1984, 3, 15)));
		Referee ref = assignId(new Referee("Giulio", "Romanotti", "giuromanref", "test4321", LocalDate.of(1970, 5, 23)));
		Team home = assignId(new Team("CasaRosa", homeAddress, homeCoach));
		Team guest = assignId( new Team("Hohahola", guestAddress, guestCoach));
		homeCoach.setTeam(home);
		guestCoach.setTeam(guest);
		return new MatchFormDTO(home.getId(), guest.getId(), ref.getId(), LocalDateTime.now().plusDays(1));
	}

	public static CoachFormDTO coachTemplateForm(){
		return CoachFormDTO.fromEntity(coachNoTeam());
	}


	public static Referee refereeTemplate(){
		return assignId(new Referee("Giulio", "Romanotti", "giuromanref", "test4321", LocalDate.of(1970, 5, 23)));
	}

	public static RefereeFormDTO refereeTemplateForm(){
		return RefereeFormDTO.fromEntity(refereeTemplate());
	}

	public static Player playerOfTeam(Team t, int playerNumber){
		Player p = assignId(new Player("Pietro", "Smusi", "pieSmu" + playerNumber, "test1234",
				LocalDate.of(2010, 11,10), playerNumber, PlayerRole.LIBERO));
		p.setPhone("3344553" + playerNumber);
		p.setEmail("pieSmu" + playerNumber + "@mail.it");
		p.setTeam(t);
		return p;
	}

	public static PlayerFormDTO playerTemplateForm(Coach c, int number){
		return PlayerFormDTO.fromEntity(playerOfTeam(c.getTeam(), number));
	}


}
