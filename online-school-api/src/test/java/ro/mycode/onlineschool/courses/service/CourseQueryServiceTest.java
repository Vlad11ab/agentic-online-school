package ro.mycode.onlineschool.courses.service;

import static org.assertj.core.api.Assertions.assertThat;
import static org.assertj.core.api.Assertions.assertThatThrownBy;
import static org.mockito.Mockito.when;

import java.util.List;
import java.util.Optional;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.extension.ExtendWith;
import org.mockito.InjectMocks;
import org.mockito.Mock;
import org.mockito.junit.jupiter.MockitoExtension;
import ro.mycode.onlineschool.courses.CourseFixtures;
import ro.mycode.onlineschool.courses.dto.CourseResponse;
import ro.mycode.onlineschool.courses.exceptions.CourseNotFoundException;
import ro.mycode.onlineschool.courses.repository.CourseRepository;

@ExtendWith(MockitoExtension.class)
class CourseQueryServiceTest {

    @Mock
    private CourseRepository courseRepository;

    @InjectMocks
    private CourseQueryServiceImpl courseQueryService;

    @Test
    void findAllKeepsRepositoryOrder() {
        // Arrange
        when(courseRepository.findAllByOrderByTitleAsc())
                .thenReturn(List.of(CourseFixtures.first(1L), CourseFixtures.second(2L)));

        // Act
        List<CourseResponse> found = courseQueryService.findAll();

        // Assert
        assertThat(found).extracting(CourseResponse::title)
                .containsExactly(CourseFixtures.FIRST, CourseFixtures.SECOND);
    }

    @Test
    void findByIdReturnsCourseWhenItExists() {
        // Arrange
        when(courseRepository.findById(1L)).thenReturn(Optional.of(CourseFixtures.first(1L)));

        // Act
        CourseResponse found = courseQueryService.findById(1L);

        // Assert
        assertThat(found).isEqualTo(CourseFixtures.firstResponse(1L));
    }

    @Test
    void findByIdThrowsWhenCourseIsMissing() {
        // Arrange
        when(courseRepository.findById(99L)).thenReturn(Optional.empty());

        // Act + Assert
        assertThatThrownBy(() -> courseQueryService.findById(99L))
                .isInstanceOf(CourseNotFoundException.class)
                .hasMessage("Course with id 99 was not found");
    }
}
