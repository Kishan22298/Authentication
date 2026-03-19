package com.example.Authentication_App;

import com.example.Authentication_App.config.AppConstant;
import com.example.Authentication_App.entity.Role;
import com.example.Authentication_App.repository.RoleRepository;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.CommandLineRunner;
import org.springframework.boot.SpringApplication;
import org.springframework.boot.autoconfigure.SpringBootApplication;

import java.util.UUID;

@SpringBootApplication
public class AuthenticationAppApplication implements CommandLineRunner {

	@Autowired
	private RoleRepository roleRepository;

	public static void main(String[] args) {
		SpringApplication.run(AuthenticationAppApplication.class, args);

		// Initialize default roles
		//ADMIN
		//GUEST

	}
//If you want to use non-stat
	@Override
	public void run(String... args) throws Exception {

		roleRepository.findByName("ROLE_"+AppConstant.ROLE_ADMIN).ifPresentOrElse(
				role ->
				{
					System.out.println("Admin role already exists: " + role.getName());
				},
				() ->{
					Role adminRole = Role.builder()
							.name("ROLE_"+AppConstant.ROLE_ADMIN)
							.id(UUID.randomUUID())
							.build();
					roleRepository.save(adminRole);
				}
		);

		roleRepository.findByName("ROLE_"+AppConstant.ROLE_GUEST).ifPresentOrElse(
				role ->
				{
					System.out.println("Guest role already exists: " + role.getName());
				},
				() ->{
					Role adminRole = Role.builder()
							.name("ROLE_"+AppConstant.ROLE_GUEST)
							.id(UUID.randomUUID())
							.build();
					roleRepository.save(adminRole);
				}
		);
	}
}
