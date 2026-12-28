package com.examflow.service;

import com.examflow.dto.AttemptDtos.AnswerDetail;
import com.examflow.dto.QuestionDtos.OptionItem;
import com.examflow.entity.AttemptAnswerEntity;
import com.examflow.entity.AttemptEntity;
import com.examflow.entity.ExamEntity;
import com.examflow.entity.ExamQuestionEntity;
import com.examflow.entity.GradeEntity;
import com.examflow.entity.WrongQuestionEntity;
import com.examflow.mapper.AttemptAnswerMapper;
import com.examflow.mapper.AttemptMapper;
import com.examflow.mapper.ExamMapper;
import com.examflow.mapper.ExamQuestionMapper;
import com.examflow.mapper.GradeMapper;
import com.examflow.mapper.WrongQuestionMapper;
import com.examflow.util.JsonUtil;
import java.math.BigDecimal;
import java.time.LocalDateTime;
import java.util.ArrayList;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Map;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Propagation;
import org.springframework.transaction.annotation.Transactional;

@Service
public class GradePersistenceService {
    private final AttemptMapper attemptMapper;
    private final ExamMapper examMapper;
    private final ExamQuestionMapper examQuestionMapper;
    private final AttemptAnswerMapper answerMapper;
    private final GradeMapper gradeMapper;
    private final WrongQuestionMapper wrongQuestionMapper;

    public GradePersistenceService(
            AttemptMapper attemptMapper,
            ExamMapper examMapper,
            ExamQuestionMapper examQuestionMapper,
            AttemptAnswerMapper answerMapper,
            GradeMapper gradeMapper,
            WrongQuestionMapper wrongQuestionMapper) {
        this.attemptMapper = attemptMapper;
        this.examMapper = examMapper;
        this.examQuestionMapper = examQuestionMapper;
        this.answerMapper = answerMapper;
        this.gradeMapper = gradeMapper;
        this.wrongQuestionMapper = wrongQuestionMapper;
    }

    @Transactional(propagation = Propagation.REQUIRES_NEW)
    public GradeEntity persist(Long attemptId, String token) {
        AttemptEntity attempt = attemptMapper.findByIdForUpdate(attemptId);
        if (attempt == null
                || !"GRADING".equals(attempt.getExamStatus())
                || !token.equals(attempt.getGradingLeaseToken())) {
            return gradeMapper.findByAttemptId(attemptId);
        }
        GradeEntity existing = gradeMapper.findByAttemptId(attemptId);
        if (existing != null) {
            attemptMapper.completeGrading(
                    attemptId, token, existing.getScore(), existing.getPassed(), LocalDateTime.now());
            return existing;
        }
        ExamEntity exam = examMapper.selectById(attempt.getExamId());
        List<ExamQuestionEntity> questions = examQuestionMapper.findByExamId(attempt.getExamId());
        Map<Long, AttemptAnswerEntity> answerByQuestion = new LinkedHashMap<>();
        for (AttemptAnswerEntity answer : answerMapper.findByAttemptId(attemptId)) {
            answerByQuestion.put(answer.getQuestionId(), answer);
        }
        List<AnswerDetail> details = new ArrayList<>();
        BigDecimal total = BigDecimal.ZERO;
        LocalDateTime now = LocalDateTime.now();
        for (ExamQuestionEntity question : questions) {
            AttemptAnswerEntity answer = answerByQuestion.get(question.getId());
            List<String> submitted = answer == null || answer.getAnswerContent() == null
                    ? List.of()
                    : JsonUtil.stringList(answer.getAnswerContent());
            List<String> correct = JsonUtil.stringList(question.getCorrectAnswerJson());
            boolean isCorrect = AnswerEvaluator.isCorrect(submitted, correct);
            BigDecimal score = isCorrect ? question.getScore() : BigDecimal.ZERO;
            total = total.add(score);
            OptionItem[] options = JsonUtil.fromJson(question.getOptionsJson(), OptionItem[].class);
            details.add(new AnswerDetail(
                    question.getId(),
                    question.getContent(),
                    question.getType(),
                    List.of(options),
                    correct,
                    question.getAnalysis(),
                    submitted,
                    isCorrect,
                    score,
                    question.getScore()));
            if (answer != null) {
                answer.setCorrect(isCorrect);
                answer.setScore(score);
                answerMapper.updateById(answer);
            }
            if (!isCorrect) {
                WrongQuestionEntity wrong = new WrongQuestionEntity();
                wrong.setStudentId(attempt.getStudentId());
                wrong.setAttemptId(attemptId);
                wrong.setExamId(attempt.getExamId());
                wrong.setQuestionId(question.getId());
                wrong.setContent(question.getContent());
                wrong.setType(question.getType());
                wrong.setOptionsJson(question.getOptionsJson());
                wrong.setCorrectAnswerJson(question.getCorrectAnswerJson());
                wrong.setAnalysis(question.getAnalysis());
                wrong.setUserAnswerJson(answer == null ? null : JsonUtil.toJson(submitted));
                wrong.setScore(score);
                wrong.setMaxScore(question.getScore());
                wrongQuestionMapper.insert(wrong);
            }
        }
        boolean passed = total.compareTo(exam.getPassScore()) >= 0;
        GradeEntity grade = new GradeEntity();
        grade.setAttemptId(attemptId);
        grade.setExamId(attempt.getExamId());
        grade.setStudentId(attempt.getStudentId());
        grade.setScore(total);
        grade.setPassed(passed);
        grade.setBreakdownJson(JsonUtil.toJson(details));
        grade.setGradedAt(now);
        gradeMapper.insert(grade);
        attemptMapper.completeGrading(attemptId, token, total, passed, now);
        return grade;
    }
}
