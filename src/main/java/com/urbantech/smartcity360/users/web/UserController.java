package com.urbantech.smartcity360.users.web;

import jakarta.validation.Valid;
import java.util.List;
import org.springframework.http.HttpStatus;
import org.springframework.security.core.Authentication;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.PathVariable;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.PutMapping;
import org.springframework.web.bind.annotation.RequestBody;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.ResponseStatus;
import org.springframework.web.bind.annotation.RestController;

import com.urbantech.smartcity360.users.service.UserService.CreateUser;
import com.urbantech.smartcity360.users.service.UserService.UpdateUser;
import com.urbantech.smartcity360.users.service.UserService.UserView;
import com.urbantech.smartcity360.users.service.UserService;

/** Account administration. Restricted to the City Manager role in {@code SecurityConfig}. */
@RestController
@RequestMapping("/api/users")
public class UserController {

    private final UserService service;

    public UserController(UserService service) {
        this.service = service;
    }

    @GetMapping
    public List<UserView> list() {
        return service.list();
    }

    @PostMapping
    @ResponseStatus(HttpStatus.CREATED)
    public UserView create(@Valid @RequestBody CreateUser request) {
        return service.create(request);
    }

    @PutMapping("/{id}")
    public UserView update(@PathVariable long id, @Valid @RequestBody UpdateUser request, Authentication authentication) {
        return service.update(id, request, authentication.getName());
    }
}
