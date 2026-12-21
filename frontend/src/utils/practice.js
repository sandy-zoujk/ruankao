/* 知行软考学习与知识管理系统 V1.0  著作权人：邹军科  文件：practice.js 功能：组卷与交卷 */
export const optionKeys = ["A", "B", "C", "D"];

export function availableQuestions(chapters, selectedChapter) {
  if (selectedChapter) {
    return chapters.find(({ chapter }) => chapter === selectedChapter)?.questionCount ?? 0;
  }
  return chapters.reduce((count, chapter) => count + chapter.questionCount, 0);
}

// 按试卷顺序提交，漏答保留题号，未选的选项传 null。
export function submissionFor(questions, selections) {
  return questions.map(({ id }) => ({
    questionId: id,
    selectedOption: selections[id] || null,
  }));
}

// 自动收录的历史答案已含字段名，弹窗统一提供标签，解析正文保持原样。
export function reviewAnswerText(answer) {
  return answer?.replace(/^(?:\s*正确答案\s*[:：])+/, "").trim() || "未记录";
}
