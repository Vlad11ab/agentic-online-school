package ro.mycode.onlineschool.courses.controller;

import static org.mockito.ArgumentMatchers.any;
import static org.mockito.ArgumentMatchers.anyLong;
import static org.mockito.Mockito.doThrow;
import static org.mockito.Mockito.mock;
import static org.mockito.Mockito.never;
import static org.mockito.Mockito.verify;
import static org.mockito.Mockito.when;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.delete;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.get;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.post;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.put;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.header;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.jsonPath;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.status;

import java.util.List;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.springframework.http.MediaType;
import org.springframework.test.web.servlet.MockMvc;
import org.springframework.test.web.servlet.setup.MockMvcBuilders;
import ro.mycode.onlineschool.courses.CourseFixtures;
import ro.mycode.onlineschool.courses.dto.CourseRequest;
import ro.mycode.onlineschool.courses.exceptions.CourseAlreadyExistsException;
import ro.mycode.onlineschool.courses.exceptions.CourseNotFoundException;
import ro.mycode.onlineschool.courses.service.CourseCommandService;
import ro.mycode.onlineschool.courses.service.CourseQueryService;
import ro.mycode.onlineschool.system.GlobalExceptionHandler;

class CourseControllerTest {

    private static final String VALID_BODY = """
            {"title":"Java Basics","description":"Syntax and collections","price":100.00,"capacity":20}
            """;

    private final CourseQueryService courseQueryService = mock(CourseQueryService.class);
    private final CourseCommandService courseCommandService = mock(CourseCommandService.class);
    private MockMvc mockMvc;

    @BeforeEach
    void setUp() {
        mockMvc = MockMvcBuilders
                .standaloneSetup(new CourseController(courseQueryService, courseCommandService))
                .setControllerAdvice(new GlobalExceptionHandler())
                .build();
    }

    @Test
    void findAllReturns200WithCourses() throws Exception {
        // Arrange
        when(courseQueryService.findAll()).thenReturn(List.of(CourseFixtures.firstResponse(1L)));

        // Act + Assert
        mockMvc.perform(get("/api/courses"))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.length()").value(1))
                .andExpect(jsonPath("$[0].id").value(1))
                .andExpect(jsonPath("$[0].title").value(CourseFixtures.FIRST))
                .andExpect(jsonPath("$[0].availableSeats").value(20));
    }

    @Test
    void findByIdReturns200WithCourse() throws Exception {
        // Arrange
        when(courseQueryService.findById(1L)).thenReturn(CourseFixtures.firstResponse(1L));

        // Act + Assert
        mockMvc.perform(get("/api/courses/1"))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.id").value(1))
                .andExpect(jsonPath("$.title").value(CourseFixtures.FIRST))
                .andExpect(jsonPath("$.capacity").value(20));
    }

    @Test
    void findByIdReturns404WhenCourseIsMissing() throws Exception {
        // Arrange
        when(courseQueryService.findById(999999L)).thenThrow(new CourseNotFoundException(999999L));

        // Act + Assert
        mockMvc.perform(get("/api/courses/999999"))
                .andExpect(status().isNotFound())
                .andExpect(jsonPath("$.detail").value("Course with id 999999 was not found"));
    }

    @Test
    void findByIdReturns400WhenIdIsNotANumber() throws Exception {
        // Act + Assert
        mockMvc.perform(get("/api/courses/abc"))
                .andExpect(status().isBadRequest())
                .andExpect(jsonPath("$.errors.id").exists());

        verify(courseQueryService, never()).findById(anyLong());
    }

    @Test
    void createReturns201WithLocationAndBody() throws Exception {
        // Arrange
        when(courseCommandService.create(any(CourseRequest.class))).thenReturn(CourseFixtures.firstResponse(7L));

        // Act + Assert
        mockMvc.perform(post("/api/courses").contentType(MediaType.APPLICATION_JSON).content(VALID_BODY))
                .andExpect(status().isCreated())
                .andExpect(header().string("Location", "/api/courses/7"))
                .andExpect(jsonPath("$.id").value(7))
                .andExpect(jsonPath("$.title").value(CourseFixtures.FIRST));
    }

    @Test
    void createReturns409WhenTitleIsTaken() throws Exception {
        // Arrange
        when(courseCommandService.create(any(CourseRequest.class)))
                .thenThrow(new CourseAlreadyExistsException(CourseFixtures.FIRST));

        // Act + Assert
        mockMvc.perform(post("/api/courses").contentType(MediaType.APPLICATION_JSON).content(VALID_BODY))
                .andExpect(status().isConflict())
                .andExpect(jsonPath("$.detail").value("Course with title 'Java Basics' already exists"));
    }

    @Test
    void createReturns400WhenBodyIsInvalid() throws Exception {
        // Arrange
        String body = """
                {"title":"","price":-1,"capacity":0}
                """;

        // Act + Assert
        mockMvc.perform(post("/api/courses").contentType(MediaType.APPLICATION_JSON).content(body))
                .andExpect(status().isBadRequest())
                .andExpect(jsonPath("$.errors.title").exists())
                .andExpect(jsonPath("$.errors.price").exists())
                .andExpect(jsonPath("$.errors.capacity").exists());

        verify(courseCommandService, never()).create(any());
    }

    @Test
    void createReturns400WhenTitleIsTooLong() throws Exception {
        // Arrange
        String body = """
                {"title":"%s","price":1,"capacity":1}
                """.formatted("a".repeat(121));

        // Act + Assert
        mockMvc.perform(post("/api/courses").contentType(MediaType.APPLICATION_JSON).content(body))
                .andExpect(status().isBadRequest())
                .andExpect(jsonPath("$.errors.title").exists());

        verify(courseCommandService, never()).create(any());
    }

    @Test
    void updateReturns200WithBody() throws Exception {
        // Arrange
        when(courseCommandService.update(anyLong(), any(CourseRequest.class)))
                .thenReturn(CourseFixtures.firstResponse(3L));

        // Act + Assert
        mockMvc.perform(put("/api/courses/3").contentType(MediaType.APPLICATION_JSON).content(VALID_BODY))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.id").value(3))
                .andExpect(jsonPath("$.title").value(CourseFixtures.FIRST));
    }

    @Test
    void updateReturns404WhenCourseIsMissing() throws Exception {
        // Arrange
        when(courseCommandService.update(anyLong(), any(CourseRequest.class)))
                .thenThrow(new CourseNotFoundException(5L));

        // Act + Assert
        mockMvc.perform(put("/api/courses/5").contentType(MediaType.APPLICATION_JSON).content(VALID_BODY))
                .andExpect(status().isNotFound())
                .andExpect(jsonPath("$.detail").value("Course with id 5 was not found"));
    }

    @Test
    void updateReturns409WhenTitleIsTaken() throws Exception {
        // Arrange
        when(courseCommandService.update(anyLong(), any(CourseRequest.class)))
                .thenThrow(new CourseAlreadyExistsException(CourseFixtures.FIRST));

        // Act + Assert
        mockMvc.perform(put("/api/courses/5").contentType(MediaType.APPLICATION_JSON).content(VALID_BODY))
                .andExpect(status().isConflict())
                .andExpect(jsonPath("$.detail").value("Course with title 'Java Basics' already exists"));
    }

    @Test
    void updateReturns400WhenBodyIsInvalid() throws Exception {
        // Arrange
        String body = """
                {"title":"x","price":1,"capacity":0}
                """;

        // Act + Assert
        mockMvc.perform(put("/api/courses/5").contentType(MediaType.APPLICATION_JSON).content(body))
                .andExpect(status().isBadRequest())
                .andExpect(jsonPath("$.errors.capacity").exists());

        verify(courseCommandService, never()).update(anyLong(), any());
    }

    @Test
    void updateReturns400WhenIdIsNotANumber() throws Exception {
        // Act + Assert
        mockMvc.perform(put("/api/courses/abc").contentType(MediaType.APPLICATION_JSON).content(VALID_BODY))
                .andExpect(status().isBadRequest())
                .andExpect(jsonPath("$.errors.id").exists());

        verify(courseCommandService, never()).update(anyLong(), any());
    }

    @Test
    void deleteReturns204() throws Exception {
        // Act + Assert
        mockMvc.perform(delete("/api/courses/4"))
                .andExpect(status().isNoContent());

        verify(courseCommandService).delete(4L);
    }

    @Test
    void deleteReturns404WhenCourseIsMissing() throws Exception {
        // Arrange
        doThrow(new CourseNotFoundException(4L)).when(courseCommandService).delete(4L);

        // Act + Assert
        mockMvc.perform(delete("/api/courses/4"))
                .andExpect(status().isNotFound())
                .andExpect(jsonPath("$.detail").value("Course with id 4 was not found"));
    }

    @Test
    void deleteReturns400WhenIdIsNotANumber() throws Exception {
        // Act + Assert
        mockMvc.perform(delete("/api/courses/abc"))
                .andExpect(status().isBadRequest())
                .andExpect(jsonPath("$.errors.id").exists());

        verify(courseCommandService, never()).delete(anyLong());
    }
}
