package vn.pims;

import org.junit.jupiter.api.Test;
import vn.pims.exception.ApiError;
import vn.pims.service.ProjectRules;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertThrows;

class ProjectRulesTest {

    @Test
    void progressAt100RequiresReview() {
        assertEquals("PENDING_REVIEW", ProjectRules.progress("IN_PROGRESS", 100));
        assertEquals("IN_PROGRESS", ProjectRules.progress("NOT_STARTED", 25));
    }

    @Test
    void closedAndInvalidProgressAreRejected() {
        assertThrows(ApiError.class, () -> ProjectRules.progress("COMPLETED", 40));
        assertThrows(ApiError.class, () -> ProjectRules.progress("IN_PROGRESS", 101)
        );
        assertThrows(ApiError.class, () -> ProjectRules.progress("NOT_STARTED", 0));
    }

    @Test
    void reviewRequiresPendingStateAndValidReturnProgress() {
        assertEquals("COMPLETED", ProjectRules.review("PENDING_REVIEW", true, 100));
        assertEquals(
                "IN_PROGRESS",
                ProjectRules.review("PENDING_REVIEW", false, 70)
        );
        assertThrows(ApiError.class, () ->
                ProjectRules.review("IN_PROGRESS", true, 100)
        );
        assertThrows(ApiError.class, () ->
                ProjectRules.review("PENDING_REVIEW", false, 100)
        );
    }
}
