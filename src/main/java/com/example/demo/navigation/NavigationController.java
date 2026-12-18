package com.example.demo.navigation;

import com.example.demo.security.CurrentUser;
import org.springframework.security.access.prepost.PreAuthorize;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RequestParam;
import org.springframework.web.bind.annotation.RestController;

import java.util.List;

/** Campus map and walking directions. Students only. */
@RestController
@RequestMapping("/api/navigation")
public class NavigationController {

    private final NavigationService navigationService;
    private final CurrentUser currentUser;

    public NavigationController(NavigationService navigationService, CurrentUser currentUser) {
        this.navigationService = navigationService;
        this.currentUser = currentUser;
    }

    /** Every place on the campus map, the student's classroom and lab, and the walkways. */
    @GetMapping("/places")
    @PreAuthorize("hasRole('STUDENT')")
    public NavigationService.MapView places() {
        return navigationService.map(currentUser.require());
    }

    /** Places on the campus map that match the search text. */
    @GetMapping("/search")
    @PreAuthorize("hasRole('STUDENT')")
    public List<NavigationService.Place> search(@RequestParam(name = "q", defaultValue = "") String query) {
        return navigationService.search(currentUser.require(), query);
    }

    /** The shortest walking route between two places. */
    @GetMapping("/route")
    @PreAuthorize("hasRole('STUDENT')")
    public NavigationService.RouteView route(@RequestParam String from, @RequestParam String to) {
        return navigationService.route(currentUser.require(), from, to);
    }
}
