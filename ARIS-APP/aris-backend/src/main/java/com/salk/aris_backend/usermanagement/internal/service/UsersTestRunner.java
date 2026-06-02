/*package com.salk.aris.service;

import com.salk.aris.usermanagement.entity.User;
import com.salk.aris.usermanagement.repository.UserRepository;
import org.springframework.boot.CommandLineRunner;
import org.springframework.stereotype.Component;

import java.util.List;

@Component
public class UsersTestRunner implements CommandLineRunner {

    private final UserRepository usersRepository;

    public UsersTestRunner(UserRepository usersRepository) {
        this.usersRepository = usersRepository;
    }

    @Override
    public void run(String... args) throws Exception {
        usersRepository.deleteAll();

        User user1 = new User();
        user1.setFirstname("John");
        user1.setLastname("Doe");
        user1.setTitle("Prof");
        user1.setEmail("john.doe@example.com");
        user1.setPwdhash("password123");
        user1.setEnabled(true);

        User user2 = new User();
        user2.setFirstname("Jane");
        user2.setLastname("Smith");
        user2.setTitle("Mag");
        user2.setEmail("jane.smith@example.com");
        user2.setPwdhash("password456");
        user2.setEnabled(true);

        User user3 = new User();
        user3.setFirstname("Alice");
        user3.setLastname("Johnson");
        user3.setTitle("Dr");
        user3.setEmail("alice.johnson@example.com");
        user3.setPwdhash("password789");
        user3.setEnabled(true);

        usersRepository.save(user1);
        usersRepository.save(user2);
        usersRepository.save(user3);

        System.out.println("=== Users saved ===");

        usersRepository.findByEmailContainingIgnoreCase("john")
                .forEach(u -> System.out.println("Found by email: " + u.getEmail()));

        String keyword = "Jo"; // matches John, Johnson
        List<User> keywordResults = usersRepository
                .findByFirstnameContainingIgnoreCaseOrLastnameContainingIgnoreCaseOrTitleContainingIgnoreCase(
                        keyword, keyword, keyword);

        System.out.println("=== Keyword search results for '" + keyword + "' ===");
        keywordResults.forEach(u -> System.out.println(u.getFirstname() + " " + u.getLastname() + " - " + u.getTitle()));
    }
}
*/