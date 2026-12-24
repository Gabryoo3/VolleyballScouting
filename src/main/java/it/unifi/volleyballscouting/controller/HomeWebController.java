package it.unifi.volleyballscouting.controller;

import it.unifi.volleyballscouting.model.Team;
import it.unifi.volleyballscouting.security.AppUserDetails;
import it.unifi.volleyballscouting.service.CoachService;
import org.springframework.security.core.annotation.AuthenticationPrincipal;
import org.springframework.stereotype.Controller;
import org.springframework.ui.Model;
import org.springframework.web.bind.annotation.GetMapping;

@Controller
public class HomeWebController {

	private final CoachService coachService;

	public HomeWebController(CoachService coachService){
		this.coachService = coachService;
	}

    @GetMapping("/")
    public String index(){
        return "index";
    }

    @GetMapping("/login")
    public String login(@AuthenticationPrincipal AppUserDetails user){
       if (user != null)
		   return "redirect:/home";
	   return "login";
    }

    @GetMapping("/home")
    public String home(@AuthenticationPrincipal AppUserDetails user, Model model){

		boolean isCoach = user.getAuthorities().stream().
				anyMatch(a -> "ROLE_COACH".equals(a.getAuthority()));
		if (isCoach){
			Team t = coachService.getCoachTeam(user.getId());
			model.addAttribute("coachTeam", t);
		}
		model.addAttribute("userId", user.getId());
		model.addAttribute("username", user.getUsername());
        return "home";
    }
}
