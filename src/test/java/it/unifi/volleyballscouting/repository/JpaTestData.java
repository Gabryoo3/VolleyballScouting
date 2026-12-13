package it.unifi.volleyballscouting.repository;

import it.unifi.volleyballscouting.dto.scouting.ScoutRowDTO;
import it.unifi.volleyballscouting.model.*;
import org.springframework.boot.test.autoconfigure.orm.jpa.TestEntityManager;
import org.springframework.security.core.parameters.P;

import java.time.LocalDate;
import java.time.LocalDateTime;

public class JpaTestData {
	private final TestEntityManager em;
	private int seq = 0;

	public JpaTestData(TestEntityManager em){
		this.em = em;
	}

	public Coach persistentCoach(){
		int n = ++seq;
		return em.persist(new Coach("coachName"+n, "coachSurname"+n, "coach"+n, "pwd",
				LocalDate.of(1975, 10, 10)));
	}

	public Team persistentTeam(String name, String city){
		Coach c = persistentCoach();
		Team t = em.persist(new Team(name, new Address("Via Roma 1", city, "50100"), c));
		c.setTeam(t);
		return t;
	}

	public Player persistentPlayer(String name, String surname, int number, PlayerRole role, Team t){
		int n = ++seq; //no seq++ because first n = seq and then seq++. Other way, first seq increase and then n is set
		Player p = new Player(name, surname, "player" + n, "pwd" + n,
				LocalDate.of(2000, 3,3), number, role);
		p.setTeam(t);
		return em.persist(p);
	}

	public Referee persistentReferee(){
		int n = ++seq;
		return em.persist(new Referee("refName" + n, "refSurname" + n, "ref" + n, "pwd",
				LocalDate.of(1989, 3, 4)));
	}

	public Match persistentMatch(Team home, Team guest, Referee ref, LocalDateTime dateTime){
		return em.persist(new Match(home, guest, dateTime, ref));
	}

	public Performance persistentPerformance(Player p, GameSet set, Team t, ScoutRowDTO row){
		return em.persist(new Performance(p, set, t, row));
	}

	public void flushAndClear(){
		em.flush();
		em.clear();
	}

	public void flush(){
		em.flush();
	}
}
