package com.quinvoracode.iecmcr.bootstrap;

import com.quinvoracode.iecmcr.academic.entity.AcademicPeriod;
import com.quinvoracode.iecmcr.academic.entity.AcademicYear;
import com.quinvoracode.iecmcr.academic.entity.Course;
import com.quinvoracode.iecmcr.academic.entity.CourseAssignment;
import com.quinvoracode.iecmcr.academic.entity.Grade;
import com.quinvoracode.iecmcr.academic.entity.Section;
import com.quinvoracode.iecmcr.academic.enums.AcademicYearStatus;
import com.quinvoracode.iecmcr.academic.enums.Shift;
import com.quinvoracode.iecmcr.academic.repository.AcademicPeriodRepository;
import com.quinvoracode.iecmcr.academic.repository.AcademicYearRepository;
import com.quinvoracode.iecmcr.academic.repository.CourseAssignmentRepository;
import com.quinvoracode.iecmcr.academic.repository.CourseRepository;
import com.quinvoracode.iecmcr.academic.repository.GradeRepository;
import com.quinvoracode.iecmcr.academic.repository.SectionRepository;
import com.quinvoracode.iecmcr.announcement.entity.Announcement;
import com.quinvoracode.iecmcr.announcement.enums.AnnouncementAudience;
import com.quinvoracode.iecmcr.announcement.enums.AnnouncementPriority;
import com.quinvoracode.iecmcr.announcement.enums.AnnouncementStatus;
import com.quinvoracode.iecmcr.announcement.repository.AnnouncementRepository;
import com.quinvoracode.iecmcr.assignment.entity.Assignment;
import com.quinvoracode.iecmcr.assignment.enums.AssignmentStatus;
import com.quinvoracode.iecmcr.assignment.enums.AssignmentType;
import com.quinvoracode.iecmcr.assignment.repository.AssignmentRepository;
import com.quinvoracode.iecmcr.attendance.entity.AttendanceSettings;
import com.quinvoracode.iecmcr.attendance.repository.AttendanceSettingsRepository;
import com.quinvoracode.iecmcr.config.AppProperties;
import com.quinvoracode.iecmcr.enrollment.entity.Enrollment;
import com.quinvoracode.iecmcr.enrollment.enums.EnrollmentStatus;
import com.quinvoracode.iecmcr.enrollment.repository.EnrollmentRepository;
import com.quinvoracode.iecmcr.identity.entity.Person;
import com.quinvoracode.iecmcr.identity.entity.User;
import com.quinvoracode.iecmcr.identity.enums.DocumentType;
import com.quinvoracode.iecmcr.identity.enums.Gender;
import com.quinvoracode.iecmcr.identity.enums.RoleCode;
import com.quinvoracode.iecmcr.identity.enums.UserStatus;
import com.quinvoracode.iecmcr.identity.repository.PersonRepository;
import com.quinvoracode.iecmcr.identity.repository.RoleRepository;
import com.quinvoracode.iecmcr.identity.repository.UserRepository;
import com.quinvoracode.iecmcr.schedule.entity.ScheduleSlot;
import com.quinvoracode.iecmcr.schedule.repository.ScheduleSlotRepository;
import com.quinvoracode.iecmcr.student.entity.Student;
import com.quinvoracode.iecmcr.student.enums.StudentStatus;
import com.quinvoracode.iecmcr.student.repository.StudentRepository;
import com.quinvoracode.iecmcr.submission.entity.Submission;
import com.quinvoracode.iecmcr.submission.enums.SubmissionStatus;
import com.quinvoracode.iecmcr.submission.repository.SubmissionRepository;
import com.quinvoracode.iecmcr.teacher.entity.Teacher;
import com.quinvoracode.iecmcr.teacher.enums.TeacherStatus;
import com.quinvoracode.iecmcr.teacher.repository.TeacherRepository;
import lombok.RequiredArgsConstructor;
import lombok.extern.slf4j.Slf4j;
import org.springframework.boot.ApplicationArguments;
import org.springframework.boot.ApplicationRunner;
import org.springframework.boot.autoconfigure.condition.ConditionalOnProperty;
import org.springframework.core.annotation.Order;
import org.springframework.security.crypto.password.PasswordEncoder;
import org.springframework.stereotype.Component;
import org.springframework.transaction.annotation.Transactional;

import java.math.BigDecimal;
import java.time.DayOfWeek;
import java.time.LocalDate;
import java.time.LocalTime;
import java.time.OffsetDateTime;
import java.util.ArrayList;
import java.util.List;

@Slf4j
@Order(2)
@Component
@RequiredArgsConstructor
@ConditionalOnProperty(prefix = "app.seed", name = "demo-data", havingValue = "true")
public class DemoDataSeeder implements ApplicationRunner {

    private static final List<String> TEACHER_NAMES = List.of(
            "Jamir|Villar|Rojas|Ciencia y Tecnologia",
            "Lucia|Campos|Diaz|Matematica",
            "Andres|Quispe|Soto|Comunicacion",
            "Marisol|Perez|Alva|Ciencias Sociales");

    private static final List<String> STUDENT_NAMES = List.of(
            "Ana|Torres|Lopez", "Bruno|Salas|Vega", "Carla|Mendoza|Rios", "Diego|Huaman|Cruz",
            "Elena|Castro|Paz", "Fabio|Nunez|Ramos", "Gabriela|Leon|Vera", "Hugo|Ramirez|Silva",
            "Ines|Chavez|Ortiz", "Julio|Reyes|Flores");

    private final AcademicYearRepository academicYearRepository;
    private final AcademicPeriodRepository academicPeriodRepository;
    private final AttendanceSettingsRepository attendanceSettingsRepository;
    private final GradeRepository gradeRepository;
    private final CourseRepository courseRepository;
    private final SectionRepository sectionRepository;
    private final CourseAssignmentRepository courseAssignmentRepository;
    private final ScheduleSlotRepository scheduleSlotRepository;
    private final PersonRepository personRepository;
    private final UserRepository userRepository;
    private final RoleRepository roleRepository;
    private final TeacherRepository teacherRepository;
    private final StudentRepository studentRepository;
    private final EnrollmentRepository enrollmentRepository;
    private final AssignmentRepository assignmentRepository;
    private final SubmissionRepository submissionRepository;
    private final AnnouncementRepository announcementRepository;
    private final PasswordEncoder passwordEncoder;
    private final AppProperties appProperties;

    @Override
    @Transactional
    public void run(ApplicationArguments args) {
        if (teacherRepository.count() > 0) {
            return;
        }
        log.info("Generando datos de demostracion para el entorno de desarrollo");

        AcademicYear year = createAcademicYear();
        createSecretary();
        List<Teacher> teachers = createTeachers();
        List<Section> sections = createSections(year, teachers);
        List<CourseAssignment> assignments = createCourseAssignments(sections, teachers);
        createSchedule(assignments);
        createStudents(sections);
        createAssignments(assignments);
        createAnnouncements();

        log.info("Datos de demostracion generados: {} salones, {} docentes, {} alumnos",
                sections.size(), teachers.size(), studentRepository.count());
    }

    private AcademicYear createAcademicYear() {
        int currentYear = LocalDate.now().getYear();
        AcademicYear year = academicYearRepository.findByYear(currentYear)
                .orElseGet(() -> academicYearRepository.save(AcademicYear.builder()
                        .year(currentYear)
                        .name("Anio Academico " + currentYear)
                        .startDate(LocalDate.of(currentYear, 3, 1))
                        .endDate(LocalDate.of(currentYear, 12, 20))
                        .status(AcademicYearStatus.ACTIVE)
                        .build()));

        if (academicPeriodRepository.findByAcademicYearIdOrderByOrdinalAsc(year.getId()).isEmpty()) {
            LocalDate start = year.getStartDate();
            for (int i = 1; i <= 4; i++) {
                LocalDate end = start.plusMonths(2).minusDays(1);
                academicPeriodRepository.save(AcademicPeriod.builder()
                        .academicYear(year)
                        .name("Bimestre " + romanOf(i))
                        .ordinal(i)
                        .startDate(start)
                        .endDate(i == 4 ? year.getEndDate() : end)
                        .build());
                start = end.plusDays(1);
            }
        }

        if (attendanceSettingsRepository.findByAcademicYearId(year.getId()).isEmpty()) {
            AppProperties.Attendance defaults = appProperties.attendance();
            attendanceSettingsRepository.save(AttendanceSettings.builder()
                    .academicYear(year)
                    .lateToleranceMinutes(defaults.defaultGraceMinutes())
                    .editWindowMinutes(defaults.defaultEditWindowMinutes())
                    .postWindowEditLimit(defaults.defaultPostWindowEdits())
                    .allowBackdatedSessions(true)
                    .backdateLimitDays(3)
                    .build());
        }
        return year;
    }

    private void createSecretary() {
        Person person = savePerson("Rosa", "Aguirre", "Mendez", "40000001", Gender.FEMENINO);
        saveUser(person, RoleCode.SECRETARIA, "secretaria");
    }

    private List<Teacher> createTeachers() {
        List<Teacher> teachers = new ArrayList<>();
        int sequence = 1;
        for (String definition : TEACHER_NAMES) {
            String[] parts = definition.split("\\|");
            Person person = savePerson(parts[0], parts[1], parts[2],
                    "4100000" + sequence, sequence % 2 == 0 ? Gender.FEMENINO : Gender.MASCULINO);
            Teacher teacher = teacherRepository.save(Teacher.builder()
                    .person(person)
                    .teacherCode("D%d%03d".formatted(LocalDate.now().getYear(), sequence))
                    .status(TeacherStatus.ACTIVE)
                    .specialty(parts[3])
                    .hireDate(LocalDate.now().minusYears(sequence))
                    .build());
            saveUser(person, RoleCode.DOCENTE, "docente" + sequence);
            teachers.add(teacher);
            sequence++;
        }
        return teachers;
    }

    private List<Section> createSections(AcademicYear year, List<Teacher> teachers) {
        List<Grade> grades = gradeRepository.findByActiveTrueOrderByOrdinalAsc();
        List<Section> sections = new ArrayList<>();
        int index = 0;
        for (Grade grade : grades) {
            sections.add(sectionRepository.save(Section.builder()
                    .academicYear(year)
                    .grade(grade)
                    .name("A")
                    .capacity(30)
                    .room("Aula " + (101 + index))
                    .floor(grade.getOrdinal() <= 2 ? "1er Piso" : "3r Piso")
                    .shift(Shift.MANANA)
                    .tutorTeacher(teachers.get(index % teachers.size()))
                    .active(true)
                    .build()));
            index++;
        }
        return sections;
    }

    private List<CourseAssignment> createCourseAssignments(List<Section> sections, List<Teacher> teachers) {
        List<Course> courses = courseRepository.findByActiveTrueOrderByNameAsc().stream().limit(5).toList();
        List<CourseAssignment> assignments = new ArrayList<>();
        for (Section section : sections) {
            int index = 0;
            for (Course course : courses) {
                assignments.add(courseAssignmentRepository.save(CourseAssignment.builder()
                        .section(section)
                        .course(course)
                        .teacher(teachers.get(index % teachers.size()))
                        .weeklyHours(index < 2 ? 4 : 2)
                        .active(true)
                        .build()));
                index++;
            }
        }
        return assignments;
    }

    private void createSchedule(List<CourseAssignment> assignments) {
        List<DayOfWeek> days = List.of(DayOfWeek.MONDAY, DayOfWeek.TUESDAY, DayOfWeek.WEDNESDAY,
                DayOfWeek.THURSDAY, DayOfWeek.FRIDAY);
        List<LocalTime> startTimes = List.of(
                LocalTime.of(8, 0), LocalTime.of(10, 30), LocalTime.of(13, 0), LocalTime.of(15, 0));

        for (CourseAssignment assignment : assignments) {
            int sectionOffset = Math.toIntExact(assignment.getSection().getId() % days.size());
            int courseOffset = Math.toIntExact(assignment.getCourse().getId() % startTimes.size());
            DayOfWeek day = days.get((sectionOffset + courseOffset) % days.size());
            LocalTime start = startTimes.get(courseOffset);

            boolean sectionBusy = !scheduleSlotRepository.findSectionOverlaps(
                    assignment.getSection().getId(), day, start, start.plusMinutes(90), null).isEmpty();
            boolean teacherBusy = !scheduleSlotRepository.findTeacherOverlaps(
                    assignment.getTeacher().getId(), assignment.getSection().getAcademicYear().getId(),
                    day, start, start.plusMinutes(90), null).isEmpty();
            if (sectionBusy || teacherBusy) {
                continue;
            }

            scheduleSlotRepository.save(ScheduleSlot.builder()
                    .courseAssignment(assignment)
                    .dayOfWeek(day)
                    .startTime(start)
                    .endTime(start.plusMinutes(90))
                    .room(assignment.getSection().getRoom())
                    .floor(assignment.getSection().getFloor())
                    .active(true)
                    .build());
        }
    }

    private void createStudents(List<Section> sections) {
        int sequence = 1;
        for (Section section : sections) {
            for (String definition : STUDENT_NAMES) {
                String[] parts = definition.split("\\|");
                Person person = savePerson(parts[0], parts[1], parts[2],
                        "7%07d".formatted(sequence), sequence % 2 == 0 ? Gender.FEMENINO : Gender.MASCULINO);
                Student student = studentRepository.save(Student.builder()
                        .person(person)
                        .studentCode("A%d%04d".formatted(LocalDate.now().getYear(), sequence))
                        .status(StudentStatus.ACTIVE)
                        .admissionDate(LocalDate.now().minusYears(1))
                        .guardianName("Apoderado de " + parts[0])
                        .guardianPhone("9%08d".formatted(sequence))
                        .guardianRelationship("Padre")
                        .build());
                saveUser(person, RoleCode.ESTUDIANTE, "alumno" + sequence);

                enrollmentRepository.save(Enrollment.builder()
                        .student(student)
                        .section(section)
                        .academicYear(section.getAcademicYear())
                        .enrollmentDate(section.getAcademicYear().getStartDate())
                        .status(EnrollmentStatus.ACTIVE)
                        .build());
                sequence++;
            }
        }
    }

    private void createAssignments(List<CourseAssignment> assignments) {
        OffsetDateTime now = OffsetDateTime.now();
        int created = 0;
        for (CourseAssignment assignment : assignments) {
            if (created >= 10) {
                break;
            }
            Assignment work = assignmentRepository.save(Assignment.builder()
                    .courseAssignment(assignment)
                    .title("Practica de " + assignment.getCourse().getName())
                    .description("Resolver la practica dirigida y subir el archivo en formato PDF.")
                    .type(AssignmentType.FILE_UPLOAD)
                    .maxScore(new BigDecimal("20.00"))
                    .startDate(now.minusDays(3))
                    .dueDate(now.plusDays(4))
                    .allowLate(true)
                    .latePenaltyPercent(new BigDecimal("10.00"))
                    .status(AssignmentStatus.PUBLISHED)
                    .publishedAt(now.minusDays(3))
                    .build());

            enrollmentRepository.findBySectionAndStatus(assignment.getSection().getId(), EnrollmentStatus.ACTIVE)
                    .forEach(enrollment -> submissionRepository.save(Submission.builder()
                            .assignment(work)
                            .student(enrollment.getStudent())
                            .status(SubmissionStatus.PENDING)
                            .late(false)
                            .build()));
            created++;
        }
    }

    private void createAnnouncements() {
        User author = userRepository.findByUsernameOrEmail("director").orElse(null);
        if (author == null) {
            return;
        }
        OffsetDateTime now = OffsetDateTime.now();
        announcementRepository.save(Announcement.builder()
                .title("Inicio del segundo bimestre")
                .content("Se recuerda a la comunidad educativa que el segundo bimestre inicia la proxima semana.")
                .author(author)
                .audience(AnnouncementAudience.ALL)
                .status(AnnouncementStatus.PUBLISHED)
                .priority(AnnouncementPriority.HIGH)
                .pinned(true)
                .publishedAt(now.minusDays(1))
                .build());

        announcementRepository.save(Announcement.builder()
                .title("Reunion de docentes")
                .content("Reunion de coordinacion academica el viernes a las 4:00 PM en la sala de profesores.")
                .author(author)
                .audience(AnnouncementAudience.TEACHERS)
                .status(AnnouncementStatus.PUBLISHED)
                .priority(AnnouncementPriority.NORMAL)
                .pinned(false)
                .publishedAt(now.minusDays(2))
                .build());

        announcementRepository.save(Announcement.builder()
                .title("Entrega de trabajos pendientes")
                .content("Los alumnos con trabajos pendientes deben regularizar su entrega antes del fin de mes.")
                .author(author)
                .audience(AnnouncementAudience.STUDENTS)
                .status(AnnouncementStatus.PUBLISHED)
                .priority(AnnouncementPriority.NORMAL)
                .pinned(false)
                .publishedAt(now.minusDays(3))
                .build());
    }

    private Person savePerson(String firstName, String paternal, String maternal, String document, Gender gender) {
        return personRepository.findByDocumentTypeAndDocumentNumber(DocumentType.DNI, document)
                .orElseGet(() -> personRepository.save(Person.builder()
                        .documentType(DocumentType.DNI)
                        .documentNumber(document)
                        .firstName(firstName)
                        .paternalSurname(paternal)
                        .maternalSurname(maternal)
                        .gender(gender)
                        .phone("9%08d".formatted(Integer.parseInt(document.substring(1))))
                        .build()));
    }

    private void saveUser(Person person, RoleCode roleCode, String username) {
        if (userRepository.existsByUsernameIgnoreCase(username)) {
            return;
        }
        userRepository.save(User.builder()
                .username(username)
                .passwordHash(passwordEncoder.encode(appProperties.security().defaultPassword()))
                .person(person)
                .role(roleRepository.findByCode(roleCode).orElseThrow())
                .status(UserStatus.ACTIVE)
                .mustChangePassword(false)
                .failedAttempts(0)
                .passwordChangedAt(OffsetDateTime.now())
                .build());
    }

    private String romanOf(int value) {
        return switch (value) {
            case 1 -> "I";
            case 2 -> "II";
            case 3 -> "III";
            default -> "IV";
        };
    }
}
