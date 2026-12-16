package ro.mycode.onlineschool.courses.service;

import static org.assertj.core.api.Assertions.assertThat;
import static org.assertj.core.api.Assertions.assertThatThrownBy;
import static org.mockito.ArgumentMatchers.any;
import static org.mockito.Mockito.never;
import static org.mockito.Mockito.verify;
import static org.mockito.Mockito.when;

import java.lang.reflect.Method;
import java.util.Optional;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.extension.ExtendWith;
import org.mockito.ArgumentCaptor;
import org.mockito.InjectMocks;
import org.mockito.Mock;
import org.mockito.junit.jupiter.MockitoExtension;
import ro.mycode.onlineschool.courses.CourseFixtures;
import ro.mycode.onlineschool.courses.dto.CourseRequest;
import ro.mycode.onlineschool.courses.dto.CourseResponse;
import ro.mycode.onlineschool.courses.exceptions.CourseAlreadyExistsException;
import ro.mycode.onlineschool.courses.exceptions.CourseNotFoundException;
import ro.mycode.onlineschool.courses.model.Course;
import ro.mycode.onlineschool.courses.repository.CourseRepository;

@ExtendWith(MockitoExtension.class)
class CourseCommandServiceTest {

    @Mock
    private CourseRepository courseRepository;

    @InjectMocks
    private CourseCommandServiceImpl courseCommandService;

    @Test
    void createSavesCourseWhenTitleIsFree() {
        // Arrange
        when(courseRepository.existsByTitle(CourseFixtures.FIRST)).thenReturn(false);
        when(courseRepository.save(any(Course.class))).thenReturn(CourseFixtures.first(1L));

        // Act
        CourseResponse created = courseCommandService.create(CourseFixtures.firstRequest());

        // Assert
        assertThat(created).isEqualTo(CourseFixtures.firstResponse(1L));
    }

    @Test
    void createPassesRequestFieldsToSavedEntity() {
        // Arrange
        CourseRequest request = CourseFixtures.firstRequest();
        when(courseRepository.existsByTitle(CourseFixtures.FIRST)).thenReturn(false);
        when(courseRepository.save(any(Course.class))).thenReturn(CourseFixtures.first(1L));

        // Act
        courseCommandService.create(request);

        // Assert
        ArgumentCaptor<Course> saved = ArgumentCaptor.forClass(Course.class);
        verify(courseRepository).save(saved.capture());
        assertThat(saved.getValue().getTitle()).isEqualTo(request.title());
        assertThat(saved.getValue().getDescription()).isEqualTo(request.description());
        assertThat(saved.getValue().getPrice()).isEqualByComparingTo(request.price());
        assertThat(saved.getValue().getCapacity()).isEqualTo(request.capacity());
    }

    @Test
    void createThrowsWhenTitleIsTaken() {
        // Arrange
        when(courseRepository.existsByTitle(CourseFixtures.FIRST)).thenReturn(true);

        // Act + Assert
        assertThatThrownBy(() -> courseCommandService.create(CourseFixtures.firstRequest()))
                .isInstanceOf(CourseAlreadyExistsException.class)
                .hasMessage("Course with title '" + CourseFixtures.FIRST + "' already exists");
        verify(courseRepository, never()).save(any(Course.class));
    }

    @Test
    void updateCopiesRequestFieldsOntoExistingCourse() {
        // Arrange
        CourseRequest request = CourseFixtures.changedRequest();
        when(courseRepository.findById(1L)).thenReturn(Optional.of(CourseFixtures.first(1L)));
        when(courseRepository.existsByTitleAndIdNot(CourseFixtures.CHANGED, 1L)).thenReturn(false);
        when(courseRepository.save(any(Course.class))).thenAnswer(invocation -> invocation.getArgument(0));

        // Act
        CourseResponse response = courseCommandService.update(1L, request);

        // Assert
        assertThat(response.id()).isEqualTo(1L);
        assertThat(response.title()).isEqualTo(request.title());
        assertThat(response.description()).isEqualTo(request.description());
        assertThat(response.price()).isEqualByComparingTo(request.price());
        assertThat(response.capacity()).isEqualTo(request.capacity());
        assertThat(response.availableSeats()).isEqualTo(request.capacity());
        ArgumentCaptor<Course> saved = ArgumentCaptor.forClass(Course.class);
        verify(courseRepository).save(saved.capture());
        assertThat(saved.getValue().getTitle()).isEqualTo(request.title());
        assertThat(saved.getValue().getDescription()).isEqualTo(request.description());
        assertThat(saved.getValue().getPrice()).isEqualByComparingTo(request.price());
        assertThat(saved.getValue().getCapacity()).isEqualTo(request.capacity());
    }

    @Test
    void updateThrowsWhenCourseIsMissing() {
        // Arrange
        when(courseRepository.findById(99L)).thenReturn(Optional.empty());

        // Act + Assert
        assertThatThrownBy(() -> courseCommandService.update(99L, CourseFixtures.firstRequest()))
                .isInstanceOf(CourseNotFoundException.class);
        verify(courseRepository, never()).save(any(Course.class));
    }

    @Test
    void updateThrowsWhenTitleBelongsToAnotherCourse() {
        // Arrange
        when(courseRepository.findById(2L)).thenReturn(Optional.of(CourseFixtures.second(2L)));
        when(courseRepository.existsByTitleAndIdNot(CourseFixtures.FIRST, 2L)).thenReturn(true);

        // Act + Assert
        assertThatThrownBy(() -> courseCommandService.update(2L, CourseFixtures.firstRequest()))
                .isInstanceOf(CourseAlreadyExistsException.class);
        verify(courseRepository, never()).save(any(Course.class));
    }

    @Test
    void deleteRemovesExistingCourse() {
        // Arrange
        Course existing = CourseFixtures.first(1L);
        when(courseRepository.findById(1L)).thenReturn(Optional.of(existing));

        // Act
        courseCommandService.delete(1L);

        // Assert
        verify(courseRepository).delete(existing);
    }

    @Test
    void deleteThrowsWhenCourseIsMissing() {
        // Arrange
        when(courseRepository.findById(99L)).thenReturn(Optional.empty());

        // Act + Assert
        assertThatThrownBy(() -> courseCommandService.delete(99L))
                .isInstanceOf(CourseNotFoundException.class);
        verify(courseRepository, never()).delete(any(Course.class));
    }

    @Test
    void deleteReturnsVoid() throws NoSuchMethodException {
        // Arrange
        Method delete = CourseCommandService.class.getMethod("delete", Long.class);

        // Act
        Class<?> returnType = delete.getReturnType();

        // Assert
        assertThat(returnType).isEqualTo(void.class);
    }
}
