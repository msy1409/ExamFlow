package com.examflow.service;

import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertTrue;

import java.util.List;
import org.junit.jupiter.api.Test;

class AnswerEvaluatorTest {
    @Test
    void multipleChoiceOrderDoesNotAffectCorrectness() {
        assertTrue(AnswerEvaluator.isCorrect(List.of("C", "A"), List.of("A", "C")));
    }

    @Test
    void multipleChoicePartialSelectionIsIncorrect() {
        assertFalse(AnswerEvaluator.isCorrect(List.of("A"), List.of("A", "C")));
    }

    @Test
    void multipleChoiceExtraSelectionIsIncorrect() {
        assertFalse(AnswerEvaluator.isCorrect(List.of("A", "B", "C"), List.of("A", "C")));
    }

    @Test
    void nullAndEmptyAnswersAreUnansweredAndIncorrect() {
        assertFalse(AnswerEvaluator.isCorrect(null, List.of("A")));
        assertFalse(AnswerEvaluator.isCorrect(List.of(), List.of("A")));
    }

    @Test
    void singleChoiceAcceptsCanonicalEquivalentText() {
        assertTrue(AnswerEvaluator.isCorrect(List.of(" a "), List.of("A")));
    }
}
