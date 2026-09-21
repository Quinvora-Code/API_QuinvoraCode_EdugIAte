package com.quinvoracode.iecmcr.student.mapper;

import com.quinvoracode.iecmcr.enrollment.entity.Enrollment;
import com.quinvoracode.iecmcr.identity.entity.User;
import com.quinvoracode.iecmcr.identity.mapper.PersonMapper;
import com.quinvoracode.iecmcr.student.dto.StudentResponse;
import com.quinvoracode.iecmcr.student.entity.Student;
import lombok.RequiredArgsConstructor;
import org.springframework.stereotype.Component;

@Component
@RequiredArgsConstructor
public class StudentMapper {

    private final PersonMapper personMapper;

    public StudentResponse toResponse(Student student, Enrollment enrollment, User user) {
        return new StudentResponse(
                student.getId(),
                student.getStudentCode(),
                student.getStatus(),
                student.getAdmissionDate(),
                personMapper.toResponse(student.getPerson()),
                student.getGuardianName(),
                student.getGuardianPhone(),
                student.getGuardianEmail(),
                student.getGuardianRelationship(),
                student.getObservations(),
                enrollment == null ? null : enrollment.getSection().getId(),
                enrollment == null ? null : enrollment.getSection().getDisplayName(),
                enrollment == null ? null : enrollment.getSection().getGrade().getId(),
                enrollment == null ? null : enrollment.getSection().getGrade().getName(),
                enrollment == null ? null : enrollment.getAcademicYear().getYear(),
                user == null ? null : user.getId(),
                user == null ? null : user.getUsername());
    }
}
