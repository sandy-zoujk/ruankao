package com.sandy.ruankao;

import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.*;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.*;

import com.fasterxml.jackson.databind.JsonNode;
import com.fasterxml.jackson.databind.ObjectMapper;
import com.sandy.ruankao.service.AuthService;
import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.test.autoconfigure.web.servlet.AutoConfigureMockMvc;
import org.springframework.boot.test.context.SpringBootTest;
import org.springframework.http.MediaType;
import org.springframework.test.context.ActiveProfiles;
import org.springframework.test.web.servlet.MockMvc;
import org.springframework.transaction.annotation.Transactional;

@SpringBootTest(properties =
    "spring.datasource.url=jdbc:h2:mem:study_api;MODE=MySQL;DB_CLOSE_DELAY=-1;DATABASE_TO_LOWER=TRUE")
@AutoConfigureMockMvc
@ActiveProfiles("test")
@Transactional
class StudyApiIntegrationTest {
  @Autowired MockMvc mvc;
  @Autowired AuthService auth;
  @Autowired ObjectMapper json;

  @Autowired com.sandy.ruankao.mapper.SysUserMapper users;

  private String signIn(String name) {
    Long id = auth.register(name, "Study12345!", name).getId();
    if (name.equals("operator")) users.updateRole(id, "ADMIN");
    return "Bearer " + auth.login(name, "Study12345!").get("token");
  }

  private long createRecord(String token, String path, String payload) throws Exception {
    String response = mvc.perform(post(path).header("Authorization", token)
        .contentType(MediaType.APPLICATION_JSON).content(payload))
        .andExpect(status().isOk()).andExpect(jsonPath("$.data.id").isNumber())
        .andReturn().getResponse().getContentAsString();
    return json.readTree(response).at("/data/id").asLong();
  }

  @Test
  void planEditsUseRouteAndOwnerEvenForUnchangedValues() throws Exception {
    String owner = signIn("planner");
    String other = signIn("visitor");
    String input = "{\"title\":\"复习成本偏差\",\"category\":\"成本\","
        + "\"planDate\":\"2026-10-08\",\"id\":999,\"userId\":999}";
    long id = createRecord(owner, "/plans", input);
    String plan = "/plans/" + id;
    mvc.perform(put(plan).header("Authorization", owner).contentType(MediaType.APPLICATION_JSON)
        .content(input)).andExpect(status().isOk()).andExpect(jsonPath("$.data.id").value((int) id))
        .andExpect(jsonPath("$.message").value("计划已更新"));
    mvc.perform(put(plan).header("Authorization", other).contentType(MediaType.APPLICATION_JSON)
        .content(input)).andExpect(status().isNotFound());
    mvc.perform(patch(plan + "/toggle").header("Authorization", other)).andExpect(status().isNotFound());
    mvc.perform(patch(plan + "/toggle").header("Authorization", owner))
        .andExpect(status().isOk()).andExpect(jsonPath("$.data.completed").value(true));
    mvc.perform(delete(plan).header("Authorization", other)).andExpect(status().isNotFound());
    mvc.perform(delete(plan).header("Authorization", owner)).andExpect(status().isNoContent());
    mvc.perform(patch(plan + "/toggle").header("Authorization", owner)).andExpect(status().isNotFound());
  }

  @Test
  void manualReviewChecksChapterOwnershipAndCountsOnlyPersonalReviews() throws Exception {
    String owner = signIn("reviewer");
    String other = signIn("bystander");
    String chapter = "{\"name\":\"挣值分析\",\"category\":\"成本\",\"mastery\":75}";
    long id = createRecord(owner, "/chapters", chapter);
    mvc.perform(put("/chapters/" + id).header("Authorization", other)
        .contentType(MediaType.APPLICATION_JSON).content(chapter)).andExpect(status().isNotFound());
    mvc.perform(put("/chapters/" + id).header("Authorization", owner)
        .contentType(MediaType.APPLICATION_JSON).content(chapter)).andExpect(status().isOk())
        .andExpect(jsonPath("$.data.lastReviewDate").isNotEmpty());
    String entry = "{\"title\":\"成本绩效\",\"content\":\"计算 CPI\",\"errorReason\":\"计算错误\","
        + "\"chapter\":{\"id\":" + id + ",\"name\":\"无效名称\"}}";
    mvc.perform(post("/wrong-questions").header("Authorization", other)
        .contentType(MediaType.APPLICATION_JSON).content(entry)).andExpect(status().isBadRequest());
    long question = createRecord(owner, "/wrong-questions", entry);
    String review = "/wrong-questions/" + question + "/review";
    mvc.perform(patch(review).header("Authorization", other)
        .contentType(MediaType.APPLICATION_JSON).content("{}")).andExpect(status().isNotFound());
    mvc.perform(patch(review).header("Authorization", owner)
        .contentType(MediaType.APPLICATION_JSON).content("{\"mastered\":false}"))
        .andExpect(status().isOk()).andExpect(jsonPath("$.data.chapter.name").value("挣值分析"))
        .andExpect(jsonPath("$.data.reviewCount").value(1))
        .andExpect(jsonPath("$.data.nextReviewDate").isNotEmpty());
    mvc.perform(patch(review).header("Authorization", owner)
        .contentType(MediaType.APPLICATION_JSON).content("{\"mastered\":true}"))
        .andExpect(status().isOk()).andExpect(jsonPath("$.data.reviewCount").value(2))
        .andExpect(jsonPath("$.data.mastered").value(true))
        .andExpect(jsonPath("$.data.nextReviewDate").doesNotExist());
  }

  @Test
  void overviewSeparatesCompletedPlansAndPendingReviewsByOwner() throws Exception {
    String owner = signIn("schedule");
    String other = signIn("independent");
    String plan = "{\"title\":\"范围核对\",\"category\":\"范围\",\"planDate\":\"2026-10-07\"}";
    long first = createRecord(owner, "/plans", plan);
    createRecord(owner, "/plans", plan);
    createRecord(other, "/plans", plan);
    mvc.perform(patch("/plans/" + first + "/toggle").header("Authorization", owner))
        .andExpect(status().isOk());
    String note = "{\"title\":\"需求跟踪\",\"content\":\"范围基准\",\"errorReason\":\"记忆混淆\"}";
    long reviewed = createRecord(owner, "/wrong-questions", note);
    createRecord(owner, "/wrong-questions", note);
    createRecord(other, "/wrong-questions", note);
    mvc.perform(patch("/wrong-questions/" + reviewed + "/review").header("Authorization", owner)
        .contentType(MediaType.APPLICATION_JSON).content("{\"mastered\":true}"))
        .andExpect(status().isOk());
    mvc.perform(get("/dashboard").header("Authorization", owner))
        .andExpect(status().isOk()).andExpect(jsonPath("$.data.totalPlans").value(2))
        .andExpect(jsonPath("$.data.completedPlans").value(1))
        .andExpect(jsonPath("$.data.completionRate").value(50))
        .andExpect(jsonPath("$.data.wrongQuestions").value(2))
        .andExpect(jsonPath("$.data.unmasteredQuestions").value(1));
  }

  @Test
  void questionIsGradedOnlyAfterSubmission() throws Exception {
    String admin = signIn("operator");
    String learner = signIn("learner");
    String draft = "{\"questionCode\":\" TEST-1 \",\"chapter\":\"成本\",\"content\":\"成本指标\","
        + "\"optionA\":\"PV\",\"optionB\":\"AC\",\"optionC\":\"EV\",\"optionD\":\"BAC\","
        + "\"correctOption\":\" b \",\"enabled\":true,\"updatedAt\":\"ignored\"}";
    mvc.perform(post("/admin/questions").header("Authorization", learner)
        .contentType(MediaType.APPLICATION_JSON).content(draft))
        .andExpect(status().isForbidden());
    mvc.perform(post("/admin/questions").header("Authorization", admin)
        .contentType(MediaType.APPLICATION_JSON).content(draft))
        .andExpect(status().isOk()).andExpect(jsonPath("$.data.questionCode").value("TEST-1"))
        .andExpect(jsonPath("$.data.enabled").value(true))
        .andExpect(jsonPath("$.data.correctOption").value("B"))
        .andExpect(jsonPath("$.data.updatedAt").doesNotHaveJsonPath());

    mvc.perform(get("/admin/questions").header("Authorization", admin).param("keyword", "TEST-1"))
        .andExpect(status().isOk())
        .andExpect(jsonPath("$.data.page").value(1))
        .andExpect(jsonPath("$.data.size").value(20))
        .andExpect(jsonPath("$.data.total").value(1))
        .andExpect(jsonPath("$.data.items[0].questionCode").value("TEST-1"))
        .andExpect(jsonPath("$.data.items[0].correctOption").value("B"));

    String response = mvc.perform(post("/practice/attempts").header("Authorization", learner)
        .contentType(MediaType.APPLICATION_JSON).content("{\"chapter\":\"成本\",\"questionCount\":1}"))
        .andExpect(status().isOk()).andExpect(jsonPath("$.data.questions[0].optionB").value("AC"))
        .andExpect(jsonPath("$.data.questions[0].correctOption").doesNotHaveJsonPath())
        .andExpect(jsonPath("$.data.questions[0].explanation").doesNotHaveJsonPath())
        .andReturn().getResponse().getContentAsString();
    JsonNode attempt = json.readTree(response).get("data");
    long questionId = attempt.at("/questions/0/id").asLong();
    mvc.perform(post("/practice/attempts/{id}/submit", attempt.get("id").asLong())
        .header("Authorization", learner).contentType(MediaType.APPLICATION_JSON)
        .content("{\"answers\":[{\"questionId\":" + questionId + ",\"selectedOption\":\"b\"}]}"))
        .andExpect(status().isOk()).andExpect(jsonPath("$.data.score").value(100.0))
        .andExpect(jsonPath("$.data.questions[0].correctOption").value("B"))
        .andExpect(jsonPath("$.data.questions[0].selectedOption").value("B"));
    mvc.perform(get("/practice/history").header("Authorization", learner))
        .andExpect(status().isOk()).andExpect(jsonPath("$.data[0].correctCount").value(1))
        .andExpect(jsonPath("$.data[0].questions").doesNotHaveJsonPath());
    mvc.perform(get("/practice/stats").header("Authorization", learner))
        .andExpect(status().isOk()).andExpect(jsonPath("$.data.attemptCount").value(1))
        .andExpect(jsonPath("$.data.accuracy").value(100.0));
  }

  @Test
  void emptyReadingProgressKeepsCountsAndChapterList() throws Exception {
    mvc.perform(get("/tutorials/progress").header("Authorization", signIn("reader")))
        .andExpect(status().isOk()).andExpect(jsonPath("$.data.sectionCount").value(0))
        .andExpect(jsonPath("$.data.completedCount").value(0))
        .andExpect(jsonPath("$.data.progress").value(0.0))
        .andExpect(jsonPath("$.data.chapters").isArray())
        .andExpect(jsonPath("$.data.chapters").isEmpty());
  }

  @Test
  void dashboardKeepsNumericCountsAndChapterSeries() throws Exception {
    mvc.perform(get("/dashboard").header("Authorization", signIn("overview")))
        .andExpect(status().isOk())
        .andExpect(jsonPath("$.data.totalPlans").isNumber())
        .andExpect(jsonPath("$.data.completedPlans").isNumber())
        .andExpect(jsonPath("$.data.completionRate").isNumber())
        .andExpect(jsonPath("$.data.wrongQuestions").isNumber())
        .andExpect(jsonPath("$.data.unmasteredQuestions").isNumber())
        .andExpect(jsonPath("$.data.weekPlans").isArray())
        .andExpect(jsonPath("$.data.mastery").isArray());
  }
}
