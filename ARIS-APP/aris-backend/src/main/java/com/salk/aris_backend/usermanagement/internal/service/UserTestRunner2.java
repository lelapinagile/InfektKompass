/*package com.salk.aris.usermanagement.service;

import com.salk.aris.usermanagement.entity.User;
import org.springframework.boot.CommandLineRunner;
import org.springframework.context.annotation.Profile;
import org.springframework.stereotype.Component;

import java.util.List;

@Component
@Profile("test")
public class UserTestRunner2 implements CommandLineRunner {

    private final UserService userService;

    public UserTestRunner2(UserService userService) {
        this.userService = userService;
    }

    @Override
    public void run(String... args) throws Exception {

        if (userService.getUserByEmail("alice@example.com").isEmpty()) {
            User user1 = new User();
            user1.setFirstname("Alice");
            user1.setLastname("Smith");
            user1.setEmail("alice@example.com");
            user1.setPwdhash("password123");
            user1.setEnabled(true);
            user1.setVerified(true);
            user1.setVerify_code("sigma");
            userService.createUser(user1);

            User user2 = new User();
            user2.setFirstname("Bob");
            user2.setLastname("Johnson");
            user2.setEmail("bob@example.com");
            user2.setPwdhash("password456");
            user2.setEnabled(false);
            user1.setVerified(false);
            user1.setVerify_code("sigma");
            userService.createUser(user2);

            User user3 = new User();
            user3.setFirstname("Alina");
            user3.setLastname("Brown");
            user3.setEmail("alina@example.com");
            user3.setPwdhash("password789");
            user3.setEnabled(true);0ß0
            user1.setVerified(false);
            user1.setVerify_code("sigma");
            userService.createUser(user3);
        }

        List<User> usersByFirstname = userService.searchUsers(
                "ali",  // partial firstname
                null,   // lastname
                null,   // email
                null    // enabled
        );

        System.out.println("Search results for firstname containing 'ali':");
        usersByFirstname.forEach(u ->
                System.out.println(u.getFirstname() + " " + u.getLastname() + " | " + u.getEmail())
        );

        List<User> usersByEmail = userService.searchUsers(
                null,
                null,
                "example.com", // partial email
                null
        );

        System.out.println("\nSearch results for email containing 'example.com':");
        usersByEmail.forEach(u ->
                System.out.println(u.getFirstname() + " " + u.getLastname() + " | " + u.getEmail())
        );
    }
}
*/