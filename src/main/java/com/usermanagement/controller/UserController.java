package com.usermanagement.controller;

import com.usermanagement.model.User;
import com.usermanagement.service.UserService;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.http.ResponseEntity;
import org.springframework.web.bind.annotation.*;

import java.util.List;
import java.util.concurrent.CompletableFuture;

@RestController
@RequestMapping("/api/users")
public class UserController {

	@Autowired
	private UserService userService;

	@PostMapping
	public CompletableFuture<ResponseEntity<User>> createUser(@RequestBody User user) {
		return userService.createUser(user).thenApply(ResponseEntity::ok);
	}

	@GetMapping
	public CompletableFuture<ResponseEntity<List<User>>> getAllUsers() {
		return userService.getAllUsers().thenApply(ResponseEntity::ok);
	}

	@GetMapping("/{id}")
	public CompletableFuture<ResponseEntity<User>> getUserById(@PathVariable Long id) {
		return userService.getUserById(id)
				.thenApply(user -> user != null ? ResponseEntity.ok(user) : ResponseEntity.notFound().build());
	}

	@GetMapping("/email/{email}")
	public CompletableFuture<ResponseEntity<User>> getUserByEmail(@PathVariable String email) {
		return userService.getUserByEmail(email)
				.thenApply(user -> user != null ? ResponseEntity.ok(user) : ResponseEntity.notFound().build());
	}

	@PutMapping("/{id}")
	public CompletableFuture<ResponseEntity<User>> updateUser(@PathVariable Long id, @RequestBody User userDetails) {
		return userService.updateUser(id, userDetails)
				.thenApply(user -> user != null ? ResponseEntity.ok(user) : ResponseEntity.notFound().build());
	}
}