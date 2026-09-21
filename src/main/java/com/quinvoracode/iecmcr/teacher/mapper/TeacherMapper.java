package com.quinvoracode.iecmcr.teacher.mapper;

import com.quinvoracode.iecmcr.identity.entity.User;
import com.quinvoracode.iecmcr.identity.mapper.PersonMapper;
import com.quinvoracode.iecmcr.teacher.dto.TeacherResponse;
import com.quinvoracode.iecmcr.teacher.entity.Teacher;
import lombok.RequiredArgsConstructor;
import org.springframework.stereotype.Component;

@Component
@RequiredArgsConstructor
public class TeacherMapper {

    private final PersonMapper personMapper;

    public TeacherResponse toResponse(Teacher teacher, long assignedCourses, User user) {
        return new TeacherResponse(
                teacher.getId(),
                teacher.getTeacherCode(),
                teacher.getStatus(),
                teacher.getSpecialty(),
                teacher.getHireDate(),
                personMapper.toResponse(teacher.getPerson()),
                assignedCourses,
                user == null ? null : user.getId(),
                user == null ? null : user.getUsername());
    }
}
