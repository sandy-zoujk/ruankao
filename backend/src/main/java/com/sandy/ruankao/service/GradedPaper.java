package com.sandy.ruankao.service;

import java.util.ArrayList;
import java.util.List;
import java.util.Map;

final class GradedPaper {
  final List<GradedAnswer> answers;
  final int correctCount;
  final double score;

  GradedPaper(List<PracticeQuestion.Review> questions, Map<Long, String> choices) {
    answers = new ArrayList<>(questions.size());
    int correct = 0;
    // 以组卷记录为准，漏答题保留在成绩分母中，卷外选项不计分。
    for (PracticeQuestion.Review question : questions) {
      GradedAnswer answer = new GradedAnswer(question, choices.get(question.id));
      answers.add(answer);
      if (answer.correct) {
        correct++;
      }
    }
    correctCount = correct;
    score = StudyRate.percent(correct, questions.size());
  }

  static final class GradedAnswer {
    final PracticeQuestion.Review question;
    final String selected;
    final boolean correct;

    GradedAnswer(PracticeQuestion.Review question, String selected) {
      this.question = question;
      this.selected = selected;
      this.correct = question.correctOption.equals(selected);
    }
  }
}
