package de.fhdo.PlanTogether.services.user;

import de.fhdo.PlanTogether.converters.UserMapper;
import de.fhdo.PlanTogether.dto.user.UserDto;
import de.fhdo.PlanTogether.exceptions.ResourceNotFoundException;
import de.fhdo.PlanTogether.repositories.UserRepository;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import java.util.List;
import java.util.UUID;
import java.util.stream.StreamSupport;

@Service
public class UserService {

    private final UserRepository userRepository;
    private final UserMapper userMapper;

    public UserService(
            UserRepository userRepository,
            UserMapper userMapper) {
        this.userRepository = userRepository;
        this.userMapper = userMapper;
    }

    @Transactional(readOnly = true)
    public List<UserDto> getAllUsers() {

        return StreamSupport.stream(
                userRepository.findAll().spliterator(),
                false)
                .map(userMapper::userToDto)
                .toList();
    }
        @Transactional(readOnly = true)
    public UserDto getUser(UUID userId) {

        return userRepository.findById(userId)
                .map(userMapper::userToDto)
                .orElseThrow(() ->
                    new ResourceNotFoundException(
                        "User", userId));
    }
}