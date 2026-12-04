package org.example.smart_school_attendance.service.childDetails.impl;

import lombok.extern.slf4j.Slf4j;
import org.example.smart_school_attendance.dto.childDetails.response.ChildDetailsResponseDTO;
import org.example.smart_school_attendance.dto.childDetails.request.CreateChildDetailsRequestDTO;
import org.example.smart_school_attendance.entity.childDetails.ChildDetails;
import org.example.smart_school_attendance.entity.school.School;
import org.example.smart_school_attendance.entity.school.classRoom.ClassRoom;
import org.example.smart_school_attendance.entity.user.Role;
import org.example.smart_school_attendance.entity.user.User;
import org.example.smart_school_attendance.mapper.ChildDetailsMapper;
import org.example.smart_school_attendance.repository.ChildDetailsRepository;
import org.example.smart_school_attendance.service.childDetails.ChildDetailsService;
import org.example.smart_school_attendance.service.classRoom.ClassRoomService;
import org.example.smart_school_attendance.service.school.SchoolService;
import org.example.smart_school_attendance.service.user.UserService;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import java.util.ArrayList;
import java.util.List;
import java.util.Set;
import java.util.stream.Collectors;

@Service
@Slf4j
public class ChildDetailsServiceImpl implements ChildDetailsService {

    private final ChildDetailsRepository childDetailsRepository;
    private final ChildDetailsMapper childDetailsMapper;
    private final UserService userService;
    private final SchoolService schoolService;
    private final ClassRoomService classRoomService;

    @Autowired
    public ChildDetailsServiceImpl(ChildDetailsRepository childDetailsRepository, ChildDetailsMapper childDetailsMapper
            , UserService userService, SchoolService schoolService, ClassRoomService classRoomService) {
        this.childDetailsRepository = childDetailsRepository;
        this.childDetailsMapper = childDetailsMapper;
        this.userService = userService;
        this.schoolService = schoolService;
        this.classRoomService = classRoomService;
    }

    @Override
    @Transactional
    public ChildDetailsResponseDTO createChildDetails(CreateChildDetailsRequestDTO request) {
        if (request == null) {
            throw new IllegalArgumentException("Create Child details can't be null");
        }
        log.debug("Attempting to create new child details with id: {}, school: {}, class room: {}"
                , request.childId(), request.schoolId(), request.classRoomId());

        User child = userService.entityById(request.childId());
        if (child.getRole() != Role.CHILD) {
            throw new IllegalArgumentException(
                    "Child details can't be created for user with id: " + request.childId() + " and role: " + child.getRole()
            );
        }

        School school = schoolService.entityById(request.schoolId());
        ClassRoom classRoom = classRoomService.entityById(request.classRoomId());

        List<User> foundParents = userService.findAllByIds(request.parentIds());
        if (foundParents == null || foundParents.isEmpty()) {
            throw new IllegalArgumentException("Child parents can't be null or empty");
        }

        Set<Long> foundIds = foundParents.stream().map(User::getId).collect(Collectors.toSet());

        List<Long> missedIds = request.parentIds().stream().filter(id -> !foundIds.contains(id)).toList();

        if (!missedIds.isEmpty()) {
            throw new IllegalArgumentException("User not found with ids:" + missedIds);
        }

        for (User parents : foundParents) {
            if (parents.getRole() != Role.PARENT) {
                throw new IllegalArgumentException("Parents with id " + parents.getId() + " is not a parent");
            }
        }

        ChildDetails childDetails = new ChildDetails(
                child,
                school,
                classRoom,
                foundParents
        );

        ChildDetails savedChildDetails = childDetailsRepository.save(childDetails);
        if(classRoom.getChildren() != null){
            classRoom.getChildren().add(savedChildDetails);
        }

        return childDetailsMapper.toChildDetailsResponseDTO(childDetails);
    }

    @Override
    @Transactional(readOnly = true)
    public List<ChildDetails> findAllById(List<Long> ids) {
        if (ids == null || ids.isEmpty()) {
            return List.of();
        }
        return childDetailsRepository.findAllById(ids);
    }
}
