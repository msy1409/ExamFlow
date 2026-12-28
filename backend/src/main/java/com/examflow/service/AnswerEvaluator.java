package com.examflow.service;

import java.util.HashSet;
import java.util.List;
import java.util.Locale;
import java.util.Set;

public final class AnswerEvaluator {
    private AnswerEvaluator() {}

    public static boolean isCorrect(List<String> submitted, List<String> correct) {
        Set<String> submittedSet = normalize(submitted);
        Set<String> correctSet = normalize(correct);
        return !submittedSet.isEmpty() && submittedSet.equals(correctSet);
    }

    public static Set<String> normalize(List<String> answers) {
        if (answers == null) {
            return Set.of();
        }
        Set<String> result = new HashSet<>();
        for (String answer : answers) {
            if (answer != null && !answer.isBlank()) {
                result.add(answer.trim().toUpperCase(Locale.ROOT));
            }
        }
        return result;
    }
}
