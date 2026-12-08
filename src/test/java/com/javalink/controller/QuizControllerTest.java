package com.javalink.controller;

import com.javalink.model.CodeReadingPageViewModel;
import com.javalink.model.CodeReadingFlowState;
import com.javalink.model.CodeReadingPhase;
import com.javalink.model.LessonProgress;
import com.javalink.service.CodeReadingCourseService;
import com.javalink.service.CodeReadingFlowService;
import com.javalink.service.CodeReadingLessonCatalog;
import com.javalink.service.LessonProgressService;
import com.javalink.service.LessonService;
import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.test.context.SpringBootTest;
import org.springframework.mock.web.MockHttpSession;
import org.springframework.test.web.servlet.MockMvc;
import org.springframework.test.web.servlet.setup.MockMvcBuilders;
import org.springframework.web.context.WebApplicationContext;

import java.util.LinkedHashMap;
import java.util.List;
import java.util.Map;

import static org.hamcrest.Matchers.containsString;
import static org.hamcrest.Matchers.not;
import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertTrue;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.get;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.post;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.content;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.jsonPath;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.model;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.redirectedUrl;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.status;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.view;

@SpringBootTest
class QuizControllerTest {

    private static final String LESSON_ID =
            LessonService.HELLO_PROGRAM_LESSON_ID;

    private final MockMvc mockMvc;

    @Autowired
    private CodeReadingCourseService courseService;

    @Autowired
    private LessonProgressService progressService;

    @Autowired
    private CodeReadingFlowService flowService;

    @Autowired
    private CodeReadingLessonCatalog lessonCatalog;

    QuizControllerTest(@Autowired WebApplicationContext context) {
        this.mockMvc = MockMvcBuilders.webAppContextSetup(context).build();
    }

    @Test
    void Stage2導入画面から独立した教材を開始できる() throws Exception {
        MockHttpSession session = new MockHttpSession();

        mockMvc.perform(get("/quiz")
                        .param("lessonId", "variable-program-reading")
                        .session(session))
                .andExpect(status().isOk())
                .andExpect(content().string(containsString("Stage 2")))
                .andExpect(content().string(containsString("変数を使って年齢を表示しよう")))
                .andExpect(content().string(containsString("int age = 20;")));

        mockMvc.perform(post("/quiz/start")
                        .param("lessonId", "variable-program-reading")
                        .session(session))
                .andExpect(status().is3xxRedirection())
                .andExpect(redirectedUrl("/quiz?lessonId=variable-program-reading"));

        mockMvc.perform(get("/quiz")
                        .param("lessonId", "variable-program-reading")
                        .session(session))
                .andExpect(status().isOk())
                .andExpect(content().string(containsString("Part 1 / 5")));
    }

    @Test
    void 目次へ戻っても学習中のStage進捗を維持する() throws Exception {
        MockHttpSession session = new MockHttpSession();

        mockMvc.perform(post("/quiz/start")
                        .param("lessonId", CodeReadingLessonCatalog.STAGE4_LESSON_ID)
                        .session(session))
                .andExpect(status().is3xxRedirection());

        mockMvc.perform(get("/quiz/stages").session(session))
                .andExpect(status().isOk())
                .andExpect(view().name("code-reading-index"));

        mockMvc.perform(get("/quiz")
                        .param("lessonId", CodeReadingLessonCatalog.STAGE4_LESSON_ID)
                        .session(session))
                .andExpect(status().isOk())
                .andExpect(model().attribute("phase", CodeReadingPhase.LEARNING))
                .andExpect(content().string(containsString("Part 1 / 9")))
                .andExpect(content().string(containsString("href=\"/quiz/stages\"")));
    }

    @Test
    void Stage3導入画面は完成コードと学習テーマを表示する() throws Exception {
        MockHttpSession session = new MockHttpSession();

        mockMvc.perform(get("/quiz")
                        .param("lessonId", CodeReadingLessonCatalog.STAGE3_LESSON_ID)
                        .session(session))
                .andExpect(status().isOk())
                .andExpect(content().string(containsString("Stage 3")))
                .andExpect(content().string(containsString("演算子を使って計算しよう")))
                .andExpect(content().string(containsString(
                        "変数に入れた値を使って、計算するコードを読めるようになろう"
                )))
                .andExpect(content().string(containsString("int c = a + b;")))
                .andExpect(content().string(containsString("System.out.println(c);")));
    }

    @Test
    void Stage4は導入から9Partを順番に学習して実行結果を表示できる() throws Exception {
        MockHttpSession session = new MockHttpSession();
        String lessonId = CodeReadingLessonCatalog.STAGE4_LESSON_ID;

        mockMvc.perform(get("/quiz")
                        .param("lessonId", lessonId)
                        .session(session))
                .andExpect(status().isOk())
                .andExpect(model().attribute("phase", CodeReadingPhase.INTRO))
                .andExpect(content().string(containsString("Stage 4")))
                .andExpect(content().string(containsString("信号を見て行動を決めよう")))
                .andExpect(content().string(containsString("String signal = &quot;青&quot;;")))
                .andExpect(content().string(containsString("signal.equals(&quot;青&quot;)")));

        mockMvc.perform(post("/quiz/start")
                        .param("lessonId", lessonId)
                        .session(session))
                .andExpect(status().is3xxRedirection())
                .andExpect(redirectedUrl("/quiz?lessonId=" + lessonId));

        for (int part = 1; part <= 9; part++) {
            mockMvc.perform(get("/quiz")
                            .param("lessonId", lessonId)
                            .session(session))
                    .andExpect(status().isOk())
                    .andExpect(content().string(containsString(
                            "Part " + part + " / 9"
                    )));
            courseService.markCurrentPartUnderstoodAndAdvance(session, lessonId);
        }

        mockMvc.perform(get("/quiz")
                        .param("lessonId", lessonId)
                        .session(session))
                .andExpect(status().isOk())
                .andExpect(model().attribute("phase", CodeReadingPhase.SUMMARY))
                .andExpect(content().string(containsString("このStageをもう一度")))
                .andExpect(content().string(containsString("String signal = &quot;青&quot;;")));

        mockMvc.perform(post("/quiz/run")
                        .param("lessonId", lessonId)
                        .session(session))
                .andExpect(status().isOk())
                .andExpect(content().string(containsString("data-console-output=\"進む\"")));
    }

    @Test
    void Stage5は導入から6Partを順番に学習して実行結果を表示できる() throws Exception {
        MockHttpSession session = new MockHttpSession();
        String lessonId = CodeReadingLessonCatalog.STAGE5_LESSON_ID;

        mockMvc.perform(get("/quiz")
                        .param("lessonId", lessonId)
                        .session(session))
                .andExpect(status().isOk())
                .andExpect(model().attribute("phase", CodeReadingPhase.INTRO))
                .andExpect(content().string(containsString("Stage 5")))
                .andExpect(content().string(containsString("繰り返し処理を使って数字を表示しよう")))
                .andExpect(content().string(containsString("for (int i = 1; i &lt;= 5; i++) {")))
                .andExpect(content().string(containsString("System.out.println(i);")));

        mockMvc.perform(post("/quiz/start")
                        .param("lessonId", lessonId)
                        .session(session))
                .andExpect(status().is3xxRedirection())
                .andExpect(redirectedUrl("/quiz?lessonId=" + lessonId));

        for (int part = 1; part <= 6; part++) {
            mockMvc.perform(get("/quiz")
                            .param("lessonId", lessonId)
                            .session(session))
                    .andExpect(status().isOk())
                    .andExpect(content().string(containsString(
                            "Part " + part + " / 6"
                    )));
            courseService.markCurrentPartUnderstoodAndAdvance(session, lessonId);
        }

        mockMvc.perform(get("/quiz")
                        .param("lessonId", lessonId)
                        .session(session))
                .andExpect(status().isOk())
                .andExpect(model().attribute("phase", CodeReadingPhase.SUMMARY))
                .andExpect(content().string(containsString("このStageをもう一度")))
                .andExpect(content().string(containsString("for (int i = 1; i &lt;= 5; i++) {")));

        mockMvc.perform(post("/quiz/run")
                        .param("lessonId", lessonId)
                        .session(session))
                .andExpect(status().isOk())
                .andExpect(result -> assertTrue(
                        normalizeLineEndings(
                                result.getResponse().getContentAsString()
                        ).contains("data-console-output=\"1\n2\n3\n4\n5\"")
                ));
    }

    @Test
    void Stage6は導入から7Partを順番に学習して実行結果を表示できる() throws Exception {
        MockHttpSession session = new MockHttpSession();
        String lessonId = CodeReadingLessonCatalog.STAGE6_LESSON_ID;

        mockMvc.perform(get("/quiz")
                        .param("lessonId", lessonId)
                        .session(session))
                .andExpect(status().isOk())
                .andExpect(model().attribute("phase", CodeReadingPhase.INTRO))
                .andExpect(content().string(containsString("Stage 6")))
                .andExpect(content().string(containsString("配列を使って複数の数字を表示しよう")))
                .andExpect(content().string(containsString("int[] scores = {80, 90, 100};")))
                .andExpect(content().string(containsString("i &lt; scores.length")))
                .andExpect(content().string(containsString("System.out.println(scores[i]);")));

        mockMvc.perform(post("/quiz/start")
                        .param("lessonId", lessonId)
                        .session(session))
                .andExpect(status().is3xxRedirection())
                .andExpect(redirectedUrl("/quiz?lessonId=" + lessonId));

        for (int part = 1; part <= 7; part++) {
            mockMvc.perform(get("/quiz")
                            .param("lessonId", lessonId)
                            .session(session))
                    .andExpect(status().isOk())
                    .andExpect(content().string(containsString(
                            "Part " + part + " / 7"
                    )));
            courseService.markCurrentPartUnderstoodAndAdvance(session, lessonId);
        }

        mockMvc.perform(get("/quiz")
                        .param("lessonId", lessonId)
                        .session(session))
                .andExpect(status().isOk())
                .andExpect(model().attribute("phase", CodeReadingPhase.SUMMARY))
                .andExpect(content().string(containsString("このStageをもう一度")))
                .andExpect(content().string(containsString("int[] scores = {80, 90, 100};")));

        mockMvc.perform(post("/quiz/run")
                        .param("lessonId", lessonId)
                        .session(session))
                .andExpect(status().isOk())
                .andExpect(result -> assertTrue(
                        normalizeLineEndings(
                                result.getResponse().getContentAsString()
                        ).contains("data-console-output=\"80\n90\n100\"")
                ));
    }

    @Test
    void Stage7は導入から9Partを順番に学習して実行結果を表示できる() throws Exception {
        MockHttpSession session = new MockHttpSession();
        String lessonId = CodeReadingLessonCatalog.STAGE7_LESSON_ID;

        mockMvc.perform(get("/quiz")
                        .param("lessonId", lessonId)
                        .session(session))
                .andExpect(status().isOk())
                .andExpect(model().attribute("phase", CodeReadingPhase.INTRO))
                .andExpect(content().string(containsString("Stage 7")))
                .andExpect(content().string(containsString("メソッドを使って計算結果を表示しよう")))
                .andExpect(content().string(containsString("int result = add(10, 20);")))
                .andExpect(content().string(containsString("public static int add(int a, int b) {")))
                .andExpect(content().string(containsString("return a + b;")));

        mockMvc.perform(post("/quiz/start")
                        .param("lessonId", lessonId)
                        .session(session))
                .andExpect(status().is3xxRedirection())
                .andExpect(redirectedUrl("/quiz?lessonId=" + lessonId));

        for (int part = 1; part <= 9; part++) {
            mockMvc.perform(get("/quiz")
                            .param("lessonId", lessonId)
                            .session(session))
                    .andExpect(status().isOk())
                    .andExpect(content().string(containsString(
                            "Part " + part + " / 9"
                    )));
            courseService.markCurrentPartUnderstoodAndAdvance(session, lessonId);
        }

        mockMvc.perform(get("/quiz")
                        .param("lessonId", lessonId)
                        .session(session))
                .andExpect(status().isOk())
                .andExpect(model().attribute("phase", CodeReadingPhase.SUMMARY))
                .andExpect(content().string(containsString("このStageをもう一度")))
                .andExpect(content().string(containsString("return a + b;")));

        mockMvc.perform(post("/quiz/run")
                        .param("lessonId", lessonId)
                        .session(session))
                .andExpect(status().isOk())
                .andExpect(content().string(containsString("data-console-output=\"30\"")));
    }

    @Test
    void Stage8は導入から12Partを順番に学習して2台の色を表示できる() throws Exception {
        MockHttpSession session = new MockHttpSession();
        String lessonId = CodeReadingLessonCatalog.STAGE8_LESSON_ID;

        mockMvc.perform(get("/quiz")
                        .param("lessonId", lessonId)
                        .session(session))
                .andExpect(status().isOk())
                .andExpect(model().attribute("phase", CodeReadingPhase.INTRO))
                .andExpect(content().string(containsString("Stage 8")))
                .andExpect(content().string(containsString("クラスから2台の車を作ってみよう")))
                .andExpect(content().string(containsString("Car car1 = new Car();")))
                .andExpect(content().string(containsString("class Car {")))
                .andExpect(content().string(containsString("void showColor() {")));

        mockMvc.perform(post("/quiz/start")
                        .param("lessonId", lessonId)
                        .session(session))
                .andExpect(status().is3xxRedirection())
                .andExpect(redirectedUrl("/quiz?lessonId=" + lessonId));

        for (int part = 1; part <= 12; part++) {
            mockMvc.perform(get("/quiz")
                            .param("lessonId", lessonId)
                            .session(session))
                    .andExpect(status().isOk())
                    .andExpect(content().string(containsString(
                            "Part " + part + " / 12"
                    )));
            courseService.markCurrentPartUnderstoodAndAdvance(session, lessonId);
        }

        mockMvc.perform(get("/quiz")
                        .param("lessonId", lessonId)
                        .session(session))
                .andExpect(status().isOk())
                .andExpect(model().attribute("phase", CodeReadingPhase.SUMMARY))
                .andExpect(content().string(containsString("このStageをもう一度")))
                .andExpect(content().string(containsString("System.out.println(color);")));

        mockMvc.perform(post("/quiz/run")
                        .param("lessonId", lessonId)
                        .session(session))
                .andExpect(status().isOk())
                .andExpect(result -> assertTrue(
                        result.getResponse().getContentAsString()
                                .contains("data-console-output=\"red\nblue\"")
                ));
    }

    @Test
    void Stage9は導入から12Partを順番に学習してコンストラクタで設定した色を表示できる() throws Exception {
        MockHttpSession session = new MockHttpSession();
        String lessonId = CodeReadingLessonCatalog.STAGE9_LESSON_ID;

        mockMvc.perform(get("/quiz")
                        .param("lessonId", lessonId)
                        .session(session))
                .andExpect(status().isOk())
                .andExpect(model().attribute("phase", CodeReadingPhase.INTRO))
                .andExpect(content().string(containsString("Stage 9")))
                .andExpect(content().string(containsString("コンストラクタを使って車の色を設定しよう")))
                .andExpect(content().string(containsString("Car car1 = new Car(&quot;red&quot;);")))
                .andExpect(content().string(containsString("Car(String color) {")))
                .andExpect(content().string(containsString("this.color = color;")));

        mockMvc.perform(post("/quiz/start")
                        .param("lessonId", lessonId)
                        .session(session))
                .andExpect(status().is3xxRedirection())
                .andExpect(redirectedUrl("/quiz?lessonId=" + lessonId));

        for (int part = 1; part <= 12; part++) {
            mockMvc.perform(get("/quiz")
                            .param("lessonId", lessonId)
                            .session(session))
                    .andExpect(status().isOk())
                    .andExpect(content().string(containsString("Part " + part + " / 12")));
            courseService.markCurrentPartUnderstoodAndAdvance(session, lessonId);
        }

        mockMvc.perform(get("/quiz")
                        .param("lessonId", lessonId)
                        .session(session))
                .andExpect(status().isOk())
                .andExpect(model().attribute("phase", CodeReadingPhase.SUMMARY))
                .andExpect(content().string(containsString("このStageをもう一度")))
                .andExpect(content().string(containsString("this.color = color;")));

        mockMvc.perform(post("/quiz/run")
                        .param("lessonId", lessonId)
                        .session(session))
                .andExpect(status().isOk())
                .andExpect(result -> assertTrue(
                        result.getResponse().getContentAsString()
                                .contains("data-console-output=\"red\nblue\"")
                ));
    }

    @Test
    void Stage10は導入から15Partを順番に学習しgetterとsetterの結果を表示できる() throws Exception {
        MockHttpSession session = new MockHttpSession();
        String lessonId = CodeReadingLessonCatalog.STAGE10_LESSON_ID;

        mockMvc.perform(get("/quiz").param("lessonId", lessonId).session(session))
                .andExpect(status().isOk())
                .andExpect(model().attribute("phase", CodeReadingPhase.INTRO))
                .andExpect(content().string(containsString("Stage 10")))
                .andExpect(content().string(containsString("メソッドを使って車の色を変更しよう")))
                .andExpect(content().string(containsString("private String color;")))
                .andExpect(content().string(containsString("getColor")))
                .andExpect(content().string(containsString("setColor")));

        mockMvc.perform(post("/quiz/start").param("lessonId", lessonId).session(session))
                .andExpect(status().is3xxRedirection())
                .andExpect(redirectedUrl("/quiz?lessonId=" + lessonId));

        for (int part = 1; part <= 15; part++) {
            mockMvc.perform(get("/quiz").param("lessonId", lessonId).session(session))
                    .andExpect(status().isOk())
                    .andExpect(content().string(containsString("Part " + part + " / 15")));
            courseService.markCurrentPartUnderstoodAndAdvance(session, lessonId);
        }

        mockMvc.perform(get("/quiz").param("lessonId", lessonId).session(session))
                .andExpect(status().isOk())
                .andExpect(model().attribute("phase", CodeReadingPhase.SUMMARY))
                .andExpect(content().string(containsString("private String color;")))
                .andExpect(content().string(containsString("this.color = color;")))
                .andExpect(result -> {
                    @SuppressWarnings("unchecked")
                    List<QuizController.IntroCodeLine> summaryCodeLines =
                            (List<QuizController.IntroCodeLine>) result.getModelAndView()
                                    .getModel()
                                    .get(QuizController.SUMMARY_CODE_LINES_ATTRIBUTE);
                    assertEquals(27, summaryCodeLines.size());
                    assertEquals(1, summaryCodeLines.get(0).lineNumber());
                    assertEquals("public class Main {", summaryCodeLines.get(0).code());
                    assertEquals(27, summaryCodeLines.get(26).lineNumber());
                    assertEquals("}", summaryCodeLines.get(26).code());
                });

        mockMvc.perform(post("/quiz/run").param("lessonId", lessonId).session(session))
                .andExpect(status().isOk())
                .andExpect(result -> assertTrue(result.getResponse().getContentAsString()
                        .contains("data-console-output=\"red\nblue\"")));
    }

    @Test
    void Stage11は導入から13Partを順番に学習し継承の結果を表示できる() throws Exception {
        MockHttpSession session = new MockHttpSession();
        String lessonId = CodeReadingLessonCatalog.STAGE11_LESSON_ID;

        mockMvc.perform(get("/quiz").param("lessonId", lessonId).session(session))
                .andExpect(status().isOk())
                .andExpect(model().attribute("phase", CodeReadingPhase.INTRO))
                .andExpect(content().string(containsString("Stage 11")))
                .andExpect(content().string(containsString("継承を使って電気自動車を作ろう")))
                .andExpect(content().string(containsString("data-glossary-card-term=\"継承\"")))
                .andExpect(content().string(containsString("data-glossary-card-term=\"super\"")))
                .andExpect(content().string(containsString("class ElectricCar extends Car")))
                .andExpect(content().string(containsString("super(color);")));

        mockMvc.perform(post("/quiz/start").param("lessonId", lessonId).session(session))
                .andExpect(status().is3xxRedirection())
                .andExpect(redirectedUrl("/quiz?lessonId=" + lessonId));

        for (int part = 1; part <= 13; part++) {
            mockMvc.perform(get("/quiz").param("lessonId", lessonId).session(session))
                    .andExpect(status().isOk())
                    .andExpect(content().string(containsString("Part " + part + " / 13")));
            courseService.markCurrentPartUnderstoodAndAdvance(session, lessonId);
        }

        mockMvc.perform(get("/quiz").param("lessonId", lessonId).session(session))
                .andExpect(status().isOk())
                .andExpect(model().attribute("phase", CodeReadingPhase.SUMMARY))
                .andExpect(content().string(containsString("class ElectricCar extends Car")))
                .andExpect(content().string(containsString("このStageをもう一度")));

        mockMvc.perform(post("/quiz/run").param("lessonId", lessonId).session(session))
                .andExpect(status().isOk())
                .andExpect(result -> assertTrue(result.getResponse().getContentAsString()
                        .contains("data-console-output=\"red\nCharging\"")));
    }

    @Test
    void Stage12は導入から14Partを順番に学習し乗り物ごとの結果を表示できる() throws Exception {
        MockHttpSession session = new MockHttpSession();
        String lessonId = CodeReadingLessonCatalog.STAGE12_LESSON_ID;

        mockMvc.perform(get("/quiz").param("lessonId", lessonId).session(session))
                .andExpect(status().isOk())
                .andExpect(model().attribute("phase", CodeReadingPhase.INTRO))
                .andExpect(content().string(containsString("Stage 12")))
                .andExpect(content().string(containsString("オーバーライドを使って乗り物ごとの動作を変えよう")))
                .andExpect(content().string(containsString("data-glossary-card-term=\"オーバーライド\"")))
                .andExpect(content().string(containsString("data-glossary-card-term=\"@Override\"")))
                .andExpect(content().string(containsString("class Car extends Vehicle")))
                .andExpect(content().string(containsString("class Airplane extends Vehicle")));

        mockMvc.perform(post("/quiz/start").param("lessonId", lessonId).session(session))
                .andExpect(status().is3xxRedirection())
                .andExpect(redirectedUrl("/quiz?lessonId=" + lessonId));

        for (int part = 1; part <= 14; part++) {
            mockMvc.perform(get("/quiz").param("lessonId", lessonId).session(session))
                    .andExpect(status().isOk())
                    .andExpect(content().string(containsString("Part " + part + " / 14")));
            courseService.markCurrentPartUnderstoodAndAdvance(session, lessonId);
        }

        mockMvc.perform(get("/quiz").param("lessonId", lessonId).session(session))
                .andExpect(status().isOk())
                .andExpect(model().attribute("phase", CodeReadingPhase.SUMMARY))
                .andExpect(content().string(containsString("@Override")))
                .andExpect(content().string(containsString("このStageをもう一度")));

        mockMvc.perform(post("/quiz/run").param("lessonId", lessonId).session(session))
                .andExpect(status().isOk())
                .andExpect(result -> assertTrue(result.getResponse().getContentAsString()
                        .contains("data-console-output=\"Driving on the road\nFlying in the sky\"")));
    }

    @Test
    void Stage13は導入から14Partを順番に学習し多態性の結果を表示できる() throws Exception {
        MockHttpSession session = new MockHttpSession();
        String lessonId = CodeReadingLessonCatalog.STAGE13_LESSON_ID;

        mockMvc.perform(get("/quiz").param("lessonId", lessonId).session(session))
                .andExpect(status().isOk())
                .andExpect(model().attribute("phase", CodeReadingPhase.INTRO))
                .andExpect(content().string(containsString("Stage 13")))
                .andExpect(content().string(containsString("多態性を使って乗り物を動かそう")))
                .andExpect(content().string(containsString("data-glossary-card-term=\"多態性")))
                .andExpect(content().string(containsString("Vehicle car = new Car();")))
                .andExpect(content().string(containsString("Vehicle airplane = new Airplane();")));

        mockMvc.perform(post("/quiz/start").param("lessonId", lessonId).session(session))
                .andExpect(status().is3xxRedirection())
                .andExpect(redirectedUrl("/quiz?lessonId=" + lessonId));

        for (int part = 1; part <= 14; part++) {
            mockMvc.perform(get("/quiz").param("lessonId", lessonId).session(session))
                    .andExpect(status().isOk())
                    .andExpect(content().string(containsString("Part " + part + " / 14")));
            courseService.markCurrentPartUnderstoodAndAdvance(session, lessonId);
        }

        mockMvc.perform(get("/quiz").param("lessonId", lessonId).session(session))
                .andExpect(status().isOk())
                .andExpect(model().attribute("phase", CodeReadingPhase.SUMMARY))
                .andExpect(content().string(containsString("Vehicle car = new Car();")))
                .andExpect(content().string(containsString("このStageをもう一度")));

        mockMvc.perform(post("/quiz/run").param("lessonId", lessonId).session(session))
                .andExpect(status().isOk())
                .andExpect(result -> assertTrue(result.getResponse().getContentAsString()
                        .contains("data-console-output=\"Driving on the road\nFlying in the sky\"")));
    }

    @Test
    void Stage14は導入から14Partを順番に学習し抽象クラスの結果を表示できる() throws Exception {
        MockHttpSession session = new MockHttpSession();
        String lessonId = CodeReadingLessonCatalog.STAGE14_LESSON_ID;

        mockMvc.perform(get("/quiz").param("lessonId", lessonId).session(session))
                .andExpect(status().isOk())
                .andExpect(model().attribute("phase", CodeReadingPhase.INTRO))
                .andExpect(content().string(containsString("Stage 14")))
                .andExpect(content().string(containsString("抽象クラスを使って乗り物の共通ルールを作ろう")))
                .andExpect(content().string(containsString("data-glossary-card-term=\"abstract 抽象クラス\"")))
                .andExpect(content().string(containsString("abstract class Vehicle")))
                .andExpect(content().string(containsString("public abstract void move();")));

        mockMvc.perform(post("/quiz/start").param("lessonId", lessonId).session(session))
                .andExpect(status().is3xxRedirection())
                .andExpect(redirectedUrl("/quiz?lessonId=" + lessonId));

        for (int part = 1; part <= 14; part++) {
            mockMvc.perform(get("/quiz").param("lessonId", lessonId).session(session))
                    .andExpect(status().isOk())
                    .andExpect(content().string(containsString("Part " + part + " / 14")));
            courseService.markCurrentPartUnderstoodAndAdvance(session, lessonId);
        }

        mockMvc.perform(get("/quiz").param("lessonId", lessonId).session(session))
                .andExpect(status().isOk())
                .andExpect(model().attribute("phase", CodeReadingPhase.SUMMARY))
                .andExpect(content().string(containsString("public abstract void move();")))
                .andExpect(content().string(containsString("このStageをもう一度")));

        mockMvc.perform(post("/quiz/run").param("lessonId", lessonId).session(session))
                .andExpect(status().isOk())
                .andExpect(result -> assertTrue(result.getResponse().getContentAsString()
                        .contains("data-console-output=\"Driving on the road\nFlying in the sky\"")));
    }

    @Test
    void Stage15は導入から14Partを順番に学習しインターフェースの結果を表示できる() throws Exception {
        MockHttpSession session = new MockHttpSession();
        String lessonId = CodeReadingLessonCatalog.STAGE15_LESSON_ID;

        mockMvc.perform(get("/quiz").param("lessonId", lessonId).session(session))
                .andExpect(status().isOk())
                .andExpect(model().attribute("phase", CodeReadingPhase.INTRO))
                .andExpect(content().string(containsString("Stage 15")))
                .andExpect(content().string(containsString("インターフェースを使って乗り物の共通ルールを定めよう")))
                .andExpect(content().string(containsString("data-glossary-card-term=\"interface インターフェース\"")))
                .andExpect(content().string(containsString("data-glossary-card-term=\"implements インターフェース 実装\"")))
                .andExpect(content().string(containsString("interface Vehicle")))
                .andExpect(content().string(containsString("class Car implements Vehicle")));

        mockMvc.perform(post("/quiz/start").param("lessonId", lessonId).session(session))
                .andExpect(status().is3xxRedirection())
                .andExpect(redirectedUrl("/quiz?lessonId=" + lessonId));

        for (int part = 1; part <= 14; part++) {
            mockMvc.perform(get("/quiz").param("lessonId", lessonId).session(session))
                    .andExpect(status().isOk())
                    .andExpect(content().string(containsString("Part " + part + " / 14")));
            courseService.markCurrentPartUnderstoodAndAdvance(session, lessonId);
        }

        mockMvc.perform(get("/quiz").param("lessonId", lessonId).session(session))
                .andExpect(status().isOk())
                .andExpect(model().attribute("phase", CodeReadingPhase.SUMMARY))
                .andExpect(content().string(containsString("void move();")))
                .andExpect(content().string(containsString("このStageをもう一度")));

        mockMvc.perform(post("/quiz/run").param("lessonId", lessonId).session(session))
                .andExpect(status().isOk())
                .andExpect(result -> assertTrue(result.getResponse().getContentAsString()
                        .contains("data-console-output=\"Driving on the road\nFlying in the sky\"")));
    }

    @Test
    void Stage16は導入から13Partを順番に学習し例外処理の結果を表示できる() throws Exception {
        MockHttpSession session = new MockHttpSession();
        String lessonId = CodeReadingLessonCatalog.STAGE16_LESSON_ID;

        mockMvc.perform(get("/quiz").param("lessonId", lessonId).session(session))
                .andExpect(status().isOk())
                .andExpect(model().attribute("phase", CodeReadingPhase.INTRO))
                .andExpect(content().string(containsString("Stage 16")))
                .andExpect(content().string(containsString("例外処理を使ってエラーに対応しよう")))
                .andExpect(content().string(containsString("data-glossary-card-term=\"try 例外処理\"")))
                .andExpect(content().string(containsString("data-glossary-card-term=\"catch 例外処理\"")))
                .andExpect(content().string(containsString("catch (ArithmeticException e)")));

        mockMvc.perform(post("/quiz/start").param("lessonId", lessonId).session(session))
                .andExpect(status().is3xxRedirection())
                .andExpect(redirectedUrl("/quiz?lessonId=" + lessonId));

        for (int part = 1; part <= 13; part++) {
            mockMvc.perform(get("/quiz").param("lessonId", lessonId).session(session))
                    .andExpect(status().isOk())
                    .andExpect(content().string(containsString("Part " + part + " / 13")));
            courseService.markCurrentPartUnderstoodAndAdvance(session, lessonId);
        }

        mockMvc.perform(get("/quiz").param("lessonId", lessonId).session(session))
                .andExpect(status().isOk())
                .andExpect(model().attribute("phase", CodeReadingPhase.SUMMARY))
                .andExpect(content().string(containsString("Cannot divide by zero")))
                .andExpect(content().string(containsString("このStageをもう一度")));

        mockMvc.perform(post("/quiz/run").param("lessonId", lessonId).session(session))
                .andExpect(status().isOk())
                .andExpect(result -> assertTrue(result.getResponse().getContentAsString()
                        .contains("data-console-output=\"Cannot divide by zero\nFinished\"")));
    }

    @Test
    void Stage1から15の導入コードは教材定義の行とPartを正確に対応させる() throws Exception {
        for (var entry : expectedIntroPartIdsByLesson().entrySet()) {
            String lessonId = entry.getKey();
            var result = mockMvc.perform(get("/quiz").param("lessonId", lessonId))
                    .andExpect(status().isOk())
                    .andExpect(content().string(containsString(
                            "action=\"/quiz/part/jump\""
                    )))
                    .andReturn();

            @SuppressWarnings("unchecked")
            var lines = (List<QuizController.IntroCodeLine>) result
                    .getModelAndView()
                    .getModel()
                    .get(QuizController.INTRO_CODE_LINES_ATTRIBUTE);
            List<String> codeLines = lessonCatalog.getDefinition(lessonId)
                    .completedCode()
                    .lines()
                    .toList();

            assertEquals(entry.getValue(), lines.stream()
                    .map(QuizController.IntroCodeLine::partId)
                    .toList());
            assertEquals(codeLines, lines.stream()
                    .map(QuizController.IntroCodeLine::code)
                    .toList());
            for (int index = 0; index < lines.size(); index++) {
                assertEquals(index + 1, lines.get(index).lineNumber());
                assertEquals(!entry.getValue().get(index).isBlank(),
                        lines.get(index).clickable());
            }
        }
    }

    @Test
    void Stage1から11の未学習Partへ移動しても既存の完了状態を維持する() throws Exception {
        for (var entry : expectedIntroPartIdsByLesson().entrySet()) {
            MockHttpSession session = new MockHttpSession();
            String lessonId = entry.getKey();
            var definition = lessonCatalog.getDefinition(lessonId);
            String completedStepId = definition.parts().get(0).stepIds().get(0);
            String targetPartId = entry.getValue().stream()
                    .filter(partId -> !partId.isBlank())
                    .reduce((first, second) -> second)
                    .orElseThrow();
            var targetPart = definition.parts().stream()
                    .filter(part -> part.id().equals(targetPartId))
                    .findFirst()
                    .orElseThrow();
            String targetStepId = targetPart.stepIds().get(0);
            LessonProgress progress = progressService.resetProgress(session, lessonId);
            progress.completeStep(completedStepId);
            progress.setSelectedOptionId("answered-option");
            progress.setAnswered(true);
            progress.setCorrect(true);
            progressService.saveProgress(session, lessonId, progress);

            mockMvc.perform(post("/quiz/part/jump")
                            .param("lessonId", lessonId)
                            .param("partId", targetPartId)
                            .session(session))
                    .andExpect(status().is3xxRedirection())
                    .andExpect(redirectedUrl(
                            CodeReadingLessonCatalog.STAGE1_LESSON_ID.equals(lessonId)
                                    ? "/quiz"
                                    : "/quiz?lessonId=" + lessonId
                    ));

            LessonProgress jumped = progressService.getProgress(session, lessonId);
            assertEquals(targetStepId, jumped.getCurrentStepId());
            assertTrue(jumped.isStepCompleted(completedStepId));
            assertFalse(jumped.isStepCompleted(targetStepId));
            assertFalse(jumped.isAnswered());
            assertFalse(jumped.isCorrect());
            assertEquals("", jumped.getSelectedOptionId());
            assertEquals(CodeReadingPhase.LEARNING,
                    flowService.getState(session, lessonId).phase());
        }
    }

    @Test
    void Stage4の不正解ではStepと電球を完了扱いにしない() {
        MockHttpSession session = new MockHttpSession();
        String lessonId = CodeReadingLessonCatalog.STAGE4_LESSON_ID;
        courseService.startLearning(session, lessonId);

        var result = courseService.answerCurrentItem(
                session,
                lessonId,
                "incorrect-option"
        );

        assertFalse(result.correct());
        assertFalse(result.progress().isStepCompleted("class-public"));
        assertEquals("class-public", result.progress().getCurrentStepId());
    }

    @Test
    void 初回GETは導入画面と完成コードだけを表示する() throws Exception {
        String completedCode = "public class Main {\n"
                + "    public static void main(String[] args) {\n"
                + "        System.out.println(\"Hello\");\n"
                + "    }\n"
                + "}";

        mockMvc.perform(get("/quiz"))
                .andExpect(status().isOk())
                .andExpect(view().name("quiz"))
                .andExpect(model().attribute("phase", CodeReadingPhase.INTRO))
                .andExpect(model().attributeExists("codeReadingPage"))
                .andExpect(content().string(containsString("完成コード")))
                .andExpect(content().string(containsString("Main.java")))
                .andExpect(content().string(containsString("quiz-intro-code")))
                .andExpect(result -> assertEquals(
                        completedCode,
                        normalizeLineEndings(
                                ((CodeReadingPageViewModel) result.getModelAndView()
                                        .getModel()
                                        .get("codeReadingPage"))
                                        .completedCode()
                        ).stripTrailing()
                ))
                .andExpect(content().string(containsString("スタート")));
    }

    private static String normalizeLineEndings(String value) {
        return value.replace("\r\n", "\n").replace('\r', '\n');
    }

    private static Map<String, List<String>> expectedIntroPartIdsByLesson() {
        Map<String, List<String>> mappings = new LinkedHashMap<>();
        mappings.put(CodeReadingLessonCatalog.STAGE1_LESSON_ID, List.of(
                "part-1", "part-2", "part-3", "part-4", "part-4"
        ));
        mappings.put(CodeReadingLessonCatalog.STAGE2_LESSON_ID, List.of(
                "part-1", "part-2", "part-3", "part-4", "part-5", "part-5"
        ));
        mappings.put(CodeReadingLessonCatalog.STAGE3_LESSON_ID, List.of(
                "part-1", "part-2", "part-3", "part-4", "part-5", "part-6",
                "part-7", "part-7"
        ));
        mappings.put(CodeReadingLessonCatalog.STAGE4_LESSON_ID, List.of(
                "part-1", "part-2", "part-3", "", "part-4", "part-5",
                "part-6", "part-7", "part-8", "part-9", "part-9"
        ));
        mappings.put(CodeReadingLessonCatalog.STAGE5_LESSON_ID, List.of(
                "part-1", "part-2", "", "part-3", "part-5", "part-6", "",
                "part-6", "part-6"
        ));
        mappings.put(CodeReadingLessonCatalog.STAGE6_LESSON_ID, List.of(
                "part-1", "part-2", "part-3", "", "part-4", "part-6",
                "part-7", "part-7", "part-7"
        ));
        mappings.put(CodeReadingLessonCatalog.STAGE7_LESSON_ID, List.of(
                "part-1", "part-2", "part-3", "part-4", "part-5", "",
                "part-6", "part-8", "part-9", "part-9"
        ));
        mappings.put(CodeReadingLessonCatalog.STAGE8_LESSON_ID, List.of(
                "part-1", "part-2", "part-3", "part-4", "", "part-5",
                "part-6", "", "part-7", "part-7", "part-8", "part-8", "",
                "part-9", "part-10", "", "part-11", "part-12", "part-12",
                "part-12"
        ));
        mappings.put(CodeReadingLessonCatalog.STAGE9_LESSON_ID, List.of(
                "part-1", "part-2", "part-3", "part-4", "", "part-5",
                "part-5", "part-6", "part-6", "", "part-7", "part-8", "",
                "part-9", "part-10", "part-11", "", "part-11", "part-12",
                "part-12", "part-12"
        ));
        mappings.put(CodeReadingLessonCatalog.STAGE10_LESSON_ID, List.of(
                "part-1", "part-2", "part-3", "", "part-4", "", "part-5",
                "", "part-6", "part-7", "part-7", "", "part-8", "part-9",
                "", "part-10", "part-11", "part-11", "", "part-12",
                "part-13", "part-13", "", "part-14", "part-15", "part-15",
                "part-15"
        ));
        mappings.put(CodeReadingLessonCatalog.STAGE11_LESSON_ID, List.of(
                "part-1", "part-2", "part-3", "", "part-4", "part-5",
                "part-6", "part-6", "", "part-7", "part-8", "",
                "part-9", "part-9", "part-9", "", "part-10", "part-10",
                "part-10", "part-10", "", "part-11", "part-12", "part-12",
                "part-12", "", "part-13", "part-13", "part-13", "part-13"
        ));
        mappings.put(CodeReadingLessonCatalog.STAGE12_LESSON_ID, List.of(
                "part-1", "part-2", "part-3", "part-4", "", "part-5",
                "part-6", "part-6", "part-6", "", "part-7", "part-8",
                "part-8", "part-8", "part-8", "", "part-9", "part-10",
                "part-10", "part-11", "part-11", "part-11", "", "part-12",
                "part-13", "part-13", "part-14", "part-14", "part-14"
        ));
        mappings.put(CodeReadingLessonCatalog.STAGE13_LESSON_ID, List.of(
                "part-1", "part-2", "part-3", "part-4", "", "part-5",
                "part-6", "part-6", "part-6", "", "part-7", "part-8",
                "part-8", "part-8", "part-8", "", "part-9", "part-10",
                "part-10", "part-11", "part-11", "part-11", "", "part-12",
                "part-13", "part-13", "part-14", "part-14", "part-14"
        ));
        mappings.put(CodeReadingLessonCatalog.STAGE14_LESSON_ID, List.of(
                "part-1", "part-2", "part-3", "part-4", "", "part-5",
                "part-6", "part-6", "part-6", "", "part-7", "part-8",
                "part-8", "", "part-9", "part-10", "part-10", "part-11",
                "part-11", "part-11", "", "part-12", "part-13", "part-13",
                "part-14", "part-14", "part-14"
        ));
        mappings.put(CodeReadingLessonCatalog.STAGE15_LESSON_ID, List.of(
                "part-1", "part-2", "part-3", "part-4", "", "part-5",
                "part-6", "part-6", "part-6", "", "part-7", "part-8",
                "part-8", "", "part-9", "part-10", "part-10", "part-11",
                "part-11", "part-11", "", "part-12", "part-13", "part-13",
                "part-14", "part-14", "part-14"
        ));
        mappings.put(CodeReadingLessonCatalog.STAGE16_LESSON_ID, List.of(
                "part-1", "part-2", "part-3", "part-4", "", "part-5",
                "part-6", "part-7", "part-8", "part-9", "part-10",
                "part-11", "part-12", "part-13"
        ));
        return mappings;
    }

    @Test
    void スタートでPart1の先頭へ進みリダイレクトする() throws Exception {
        MockHttpSession session = new MockHttpSession();

        mockMvc.perform(post("/quiz/start").session(session))
                .andExpect(status().is3xxRedirection())
                .andExpect(redirectedUrl("/quiz"));

        mockMvc.perform(get("/quiz").session(session))
                .andExpect(status().isOk())
                .andExpect(model().attribute("phase", CodeReadingPhase.LEARNING))
                .andExpect(model().attributeExists("lessonViewModel"))
                .andExpect(content().string(containsString("Part 1 / 4")))
                .andExpect(content().string(containsString("クラスを作る")));

        assertEquals(
                "class-public",
                progressService.getProgress(session, LESSON_ID)
                        .getCurrentStepId()
        );
    }

    @Test
    void 全Part共通で正解後も現在stepに留まり確認画面を表示する() throws Exception {
        MockHttpSession session = new MockHttpSession();
        courseService.startLearning(session, LESSON_ID);

        mockMvc.perform(post("/quiz/answer")
                        .session(session)
                        .param("selectedOption", "accessible"))
                .andExpect(status().is3xxRedirection())
                .andExpect(redirectedUrl("/quiz"));

        LessonProgress progress = progressService.getProgress(session, LESSON_ID);
        assertEquals("class-public", progress.getCurrentStepId());
        assertTrue(progress.isStepCompleted("class-public"));
        assertTrue(progress.isAnswered());
        assertTrue(progress.isCorrect());

        mockMvc.perform(get("/quiz").session(session))
                .andExpect(status().isOk())
                .andExpect(content().string(not(containsString("正解です！"))))
                .andExpect(content().string(containsString("アクセス修飾子")))
                .andExpect(content().string(not(containsString("quiz-reading-step-heading"))))
                .andExpect(content().string(not(containsString("次の問題へ"))))
                .andExpect(content().string(containsString("data-answer-enabled=\"true\"")))
                .andExpect(content().string(containsString("ほかの場所からも使える")))
                .andExpect(content().string(containsString("アクセスできる範囲の違い")))
                .andExpect(content().string(containsString("data-section-type=\"text\"")))
                .andExpect(content().string(containsString("data-section-type=\"table\"")))
                .andExpect(content().string(not(containsString("data-section-layout"))))
                .andExpect(content().string(containsString("（指定なし）")))
                .andExpect(content().string(containsString("ほかの場所からも")))
                .andExpect(content().string(not(containsString("今回はこれだけ"))));
    }

    @Test
    void classとMainの正解後に図とQAndAを表示する() throws Exception {
        MockHttpSession session = new MockHttpSession();
        courseService.startLearning(session, LESSON_ID);

        courseService.answerCurrentItem(session, LESSON_ID, "accessible");
        courseService.moveToNextItem(session, LESSON_ID);
        courseService.answerCurrentItem(session, LESSON_ID, "declare-class");

        mockMvc.perform(get("/quiz").session(session))
                .andExpect(status().isOk())
                .andExpect(content().string(containsString("クラス宣言の基本形")))
                .andExpect(content().string(containsString("ポイント")))
                .andExpect(content().string(containsString("class クラス名")))
                .andExpect(content().string(containsString(
                        "作るクラスの名前（自分で決めることができます）"
                )))
                .andExpect(content().string(not(containsString("家でたとえると"))));

        courseService.moveToNextItem(session, LESSON_ID);
        courseService.answerCurrentItem(session, LESSON_ID, "main-class-name");

        mockMvc.perform(get("/quiz").session(session))
                .andExpect(status().isOk())
                .andExpect(content().string(containsString("名前を付けるときのルール")))
                .andExpect(content().string(containsString("自分で決めるクラスの名前")))
                .andExpect(content().string(containsString("自由に決めてOK")))
                .andExpect(content().string(containsString("大文字で始めるのが慣習")))
                .andExpect(content().string(containsString("Main や Test")))
                .andExpect(content().string(containsString("Main.java")))
                .andExpect(content().string(containsString(
                        "これから作るクラスの名前をJavaに伝えます。"
                )))
                .andExpect(content().string(not(containsString("大文字で始めるのがマナー"))))
                .andExpect(content().string(not(containsString(
                        "作成するプログラムの部品（クラス）に付ける固有の名前です。"
                ))));

        mockMvc.perform(post("/quiz/answer/interactive")
                        .session(session)
                        .param("targetStepId", "class-open")
                        .param("selectedOption", "block-start"))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.correct").value(true))
                .andExpect(jsonPath("$.explanationSections[0].title")
                        .value("セパレータ（左波括弧）　separator"))
                .andExpect(jsonPath("$.explanationSections[2].entries[0].before")
                        .value("閉じ忘れがあると、Javaはプログラムの構造を正しく理解できずエラーになります。"))
                .andExpect(jsonPath("$.explanationSections[3].officialReferences.length()").value(3))
                .andExpect(jsonPath("$.explanationSections.length()").value(4));
    }

    @Test
    void 次の問題へで同じPart内の次stepへ進み回答状態を初期化する() throws Exception {
        MockHttpSession session = new MockHttpSession();
        courseService.startLearning(session, LESSON_ID);
        courseService.answerCurrentItem(session, LESSON_ID, "accessible");

        mockMvc.perform(post("/quiz/item/next").session(session))
                .andExpect(status().is3xxRedirection())
                .andExpect(redirectedUrl("/quiz"));

        LessonProgress progress = progressService.getProgress(session, LESSON_ID);
        assertEquals("class-keyword", progress.getCurrentStepId());
        assertFalse(progress.isAnswered());
        assertFalse(progress.isCorrect());
        assertEquals("", progress.getSelectedOptionId());
    }

    @Test
    void 学習画面には共通レイアウトと完了ラベルがある() throws Exception {
        MockHttpSession session = new MockHttpSession();
        courseService.startLearning(session, LESSON_ID);

        mockMvc.perform(get("/quiz").session(session))
                .andExpect(status().isOk())
                .andExpect(content().string(containsString(
                        "data-interactive-answer-url=\"/quiz/answer/interactive\""
                )))
                .andExpect(content().string(containsString(
                        "quiz-circuit-code-button"
                )))
                .andExpect(content().string(containsString(
                        "data-code-step=\"class-public\""
                )))
                .andExpect(content().string(containsString(
                        "value=\"accessible\""
                )))
                .andExpect(content().string(not(containsString(
                        "ほかの場所からも使える。知識スイッチを入れる"
                ))))
                .andExpect(content().string(containsString(
                        "data-current-meaning-slot"
                )))
                .andExpect(content().string(containsString(
                        "quiz-circuit-code-button--next"
                )))
                .andExpect(content().string(containsString(
                        "data-bulb-step=\"class-open\""
                )))
                .andExpect(content().string(containsString(
                        "/js/quiz-reading.js"
                )))
                .andExpect(content().string(containsString("data-explanation-sections")))
                .andExpect(content().string(not(containsString("data-explanation-technical"))))
                .andExpect(content().string(not(containsString("data-explanation-beginner"))))
                .andExpect(content().string(not(containsString("今回読むコード"))))
                .andExpect(content().string(containsString("data-part-complete")))
                .andExpect(content().string(containsString("data-circuit-group=\"class-declaration\"")))
                .andExpect(content().string(not(containsString("data-circuit-group=\"main-method\""))))
                .andExpect(content().string(containsString("quiz-code-circuit-connector")))
                .andExpect(content().string(containsString("理解済み　次のPartへ")))
                .andExpect(content().string(not(containsString("data-part-progress"))))
                .andExpect(content().string(not(containsString("完了 0 / 4"))))
                .andExpect(content().string(not(containsString("QUESTION 1 / 4"))))
                .andExpect(content().string(not(containsString("コード回路</h3>"))))
                .andExpect(content().string(not(containsString("quiz-reading-step-heading"))))
                .andExpect(content().string(not(containsString("public の意味はどれですか？"))));
    }

    @Test
    void 対話回答はサーバー判定結果をJSONで返す() throws Exception {
        MockHttpSession session = new MockHttpSession();
        courseService.startLearning(session, LESSON_ID);

        mockMvc.perform(post("/quiz/answer/interactive")
                        .session(session)
                        .param("targetStepId", "class-public")
                        .param("selectedOption", "accessible"))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.correct").value(true))
                .andExpect(jsonPath("$.answeredStepId").value("class-public"))
                .andExpect(jsonPath("$.meaning").value("ほかの場所からも使える"))
                .andExpect(jsonPath("$.completedCount").value(1))
                .andExpect(jsonPath("$.partCompleted").value(false))
                .andExpect(jsonPath("$.technicalTerm").value("アクセス修飾子"))
                .andExpect(jsonPath("$.technicalExplanation").doesNotExist())
                .andExpect(jsonPath("$.beginnerExplanations").doesNotExist())
                .andExpect(jsonPath("$.explanationSections[1].sectionType").value("table"))
                .andExpect(jsonPath("$.explanationSections[1].tableHeader").value(true))
                .andExpect(jsonPath("$.explanationSections[1].kind").doesNotExist())
                .andExpect(jsonPath("$.explanationSections[1].entries[0].label")
                        .value("書き方"))
                .andExpect(jsonPath("$.explanationSections[1].entries[0].before")
                        .value("アクセスできる範囲"))
                .andExpect(jsonPath("$.explanationSections[1].entries[2].label")
                        .value("protected"))
                .andExpect(jsonPath("$.explanationSections[3].sectionType")
                        .value("official-references"))
                .andExpect(jsonPath("$.explanationSections[3].officialReferences.length()")
                        .value(2))
                .andExpect(jsonPath("$.explanationSections[3].officialReferences[0].source")
                        .value("jls"))
                .andExpect(jsonPath("$.explanationSections[3].officialReferences[0].version")
                        .value("Java SE 21"))
                .andExpect(jsonPath("$.explanationSections[3].officialReferences[0].sourceName")
                        .value("JLS Java SE 21"))
                .andExpect(jsonPath("$.explanationSections[3].officialReferences[0].sectionNumber")
                        .value("§6.6"))
                .andExpect(jsonPath("$.explanationSections[3].officialReferences[0].sectionTitle")
                        .value("Access Control"))
                .andExpect(jsonPath("$.explanationSections[3].officialReferences[0].description")
                        .value("Javaのアクセス制御について定めています。"))
                .andExpect(jsonPath("$.explanationSections[3].officialReferences[0].uri")
                        .value("https://docs.oracle.com/javase/specs/jls/se21/html/jls-6.html#jls-6.6"))
                .andExpect(jsonPath("$.nextStepId").value("class-keyword"));

        assertEquals(
                "class-public",
                progressService.getProgress(session, LESSON_ID)
                        .getCurrentStepId()
        );
    }

    @Test
    void 直後のコードは一回のクリックで移動と回答を完了する() throws Exception {
        MockHttpSession session = new MockHttpSession();
        courseService.startLearning(session, LESSON_ID);
        courseService.answerCircuitStep(
                session, LESSON_ID, "class-public", "accessible"
        );

        mockMvc.perform(post("/quiz/answer/interactive")
                        .session(session)
                        .param("targetStepId", "class-keyword")
                        .param("selectedOption", "declare-class"))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.correct").value(true))
                .andExpect(jsonPath("$.answeredStepId").value("class-keyword"))
                .andExpect(jsonPath("$.completedCount").value(2))
                .andExpect(jsonPath("$.nextStepId").value("class-name"));

        LessonProgress progress = progressService.getProgress(session, LESSON_ID);
        assertEquals("class-keyword", progress.getCurrentStepId());
        assertTrue(progress.isStepCompleted("class-public"));
        assertTrue(progress.isStepCompleted("class-keyword"));
    }

    @Test
    void step飛ばしと完了済みstepの再送信を拒否する() throws Exception {
        MockHttpSession session = new MockHttpSession();
        courseService.startLearning(session, LESSON_ID);
        courseService.answerCircuitStep(
                session, LESSON_ID, "class-public", "accessible"
        );

        mockMvc.perform(post("/quiz/answer/interactive")
                        .session(session)
                        .param("targetStepId", "class-name")
                        .param("selectedOption", "main-class-name"))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.correct").value(false));
        mockMvc.perform(post("/quiz/answer/interactive")
                        .session(session)
                        .param("targetStepId", "class-public")
                        .param("selectedOption", "accessible"))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.correct").value(false));

        LessonProgress progress = progressService.getProgress(session, LESSON_ID);
        assertEquals("class-public", progress.getCurrentStepId());
        assertFalse(progress.isStepCompleted("class-name"));
        assertEquals(1, progress.getCompletedStepIds().size());
    }

    @Test
    void 次stepでも不正なcardIdは進捗を変更しない() throws Exception {
        MockHttpSession session = new MockHttpSession();
        courseService.startLearning(session, LESSON_ID);
        courseService.answerCircuitStep(
                session, LESSON_ID, "class-public", "accessible"
        );

        mockMvc.perform(post("/quiz/answer/interactive")
                        .session(session)
                        .param("targetStepId", "class-keyword")
                        .param("selectedOption", "no-return"))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.correct").value(false));

        LessonProgress progress = progressService.getProgress(session, LESSON_ID);
        assertEquals("class-public", progress.getCurrentStepId());
        assertFalse(progress.isStepCompleted("class-keyword"));
    }

    @Test
    void 未回答スイッチは各stepのコードを教材定義から表示する() throws Exception {
        MockHttpSession classSession = new MockHttpSession();
        courseService.startLearning(classSession, LESSON_ID);
        courseService.answerCurrentItem(classSession, LESSON_ID, "accessible");
        courseService.moveToNextItem(classSession, LESSON_ID);

        mockMvc.perform(get("/quiz").session(classSession))
                .andExpect(status().isOk())
                .andExpect(content().string(containsString("data-code-step=\"class-keyword\"")))
                .andExpect(content().string(not(containsString(
                        "クラスを作る。知識スイッチを入れる"
                ))));

        courseService.answerCurrentItem(classSession, LESSON_ID, "declare-class");
        courseService.moveToNextItem(classSession, LESSON_ID);
        mockMvc.perform(get("/quiz").session(classSession))
                .andExpect(status().isOk())
                .andExpect(content().string(containsString("data-code-step=\"class-name\"")));

        MockHttpSession printSession = new MockHttpSession();
        completePart1(printSession);
        courseService.moveToNextPart(printSession, LESSON_ID);
        completePart2(printSession);
        courseService.moveToNextPart(printSession, LESSON_ID);
        mockMvc.perform(get("/quiz").session(printSession))
                .andExpect(status().isOk())
                .andExpect(content().string(containsString(
                        "data-code-step=\"print-command\""
                )));
    }

    @Test
    void 不正解の対話回答は進捗を増やさない() throws Exception {
        MockHttpSession session = new MockHttpSession();
        courseService.startLearning(session, LESSON_ID);

        mockMvc.perform(post("/quiz/answer/interactive")
                        .session(session)
                        .param("targetStepId", "class-public")
                        .param("selectedOption", "no-return"))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.correct").value(false))
                .andExpect(jsonPath("$.completedCount").value(0));

        assertEquals(
                "class-public",
                progressService.getProgress(session, LESSON_ID)
                        .getCurrentStepId()
        );
    }

    @Test
    void 更新後は完了済みカードと点灯状態を復元する() throws Exception {
        MockHttpSession session = new MockHttpSession();
        courseService.startLearning(session, LESSON_ID);
        courseService.answerCurrentItem(session, LESSON_ID, "accessible");

        mockMvc.perform(get("/quiz").session(session))
                .andExpect(status().isOk())
                .andExpect(content().string(containsString(
                        "quiz-reading-code-meaning--visible"
                )))
                .andExpect(content().string(containsString("ほかの場所からも使える")))
                .andExpect(content().string(containsString(
                        "quiz-part-circuit-step--completed"
                )))
                .andExpect(content().string(not(containsString("正解です！"))))
                .andExpect(content().string(containsString("アクセス修飾子")))
                .andExpect(content().string(not(containsString("quiz-reading-step-heading"))))
                .andExpect(content().string(not(containsString("次の問題へ"))))
                .andExpect(content().string(containsString("data-answer-enabled=\"true\"")));
    }

    @Test
    void 更新後は完了説明中次操作未到達の四状態を復元する() throws Exception {
        MockHttpSession session = new MockHttpSession();
        courseService.startLearning(session, LESSON_ID);
        courseService.answerCircuitStep(
                session, LESSON_ID, "class-public", "accessible"
        );
        courseService.answerCircuitStep(
                session, LESSON_ID, "class-keyword", "declare-class"
        );

        mockMvc.perform(get("/quiz").session(session))
                .andExpect(status().isOk())
                .andExpect(content().string(containsString(
                        "quiz-circuit-code-button--completed"
                )))
                .andExpect(content().string(containsString(
                        "quiz-circuit-code-button--explaining"
                )))
                .andExpect(content().string(containsString(
                        "quiz-circuit-code-button--next"
                )))
                .andExpect(content().string(containsString(
                        "quiz-circuit-code-button--locked"
                )))
                .andExpect(content().string(containsString(
                        "aria-current=\"step\""
                )))
                .andExpect(content().string(containsString(
                        "aria-pressed=\"true\""
                )))
                .andExpect(content().string(not(containsString("次の問題へ"))));
    }

    @Test
    void 不正解では同じstepに留まる() throws Exception {
        MockHttpSession session = new MockHttpSession();
        courseService.startLearning(session, LESSON_ID);

        mockMvc.perform(post("/quiz/answer")
                        .session(session)
                        .param("selectedOption", "no-return"))
                .andExpect(status().is3xxRedirection());

        LessonProgress progress = progressService.getProgress(session, LESSON_ID);
        assertEquals("class-public", progress.getCurrentStepId());
        assertTrue(progress.isAnswered());
        assertFalse(progress.isCorrect());
    }

    @Test
    void Part最後の正解後は同じPartに留まる() {
        MockHttpSession session = new MockHttpSession();
        completePart1(session);

        LessonProgress progress = progressService.getProgress(session, LESSON_ID);
        assertEquals("class-open", progress.getCurrentStepId());
        assertTrue(progress.isStepCompleted("class-open"));
        assertTrue(progress.isAnswered());
        assertTrue(progress.isCorrect());
    }

    @Test
    void 完了したPartだけ次のPartへ進める() throws Exception {
        MockHttpSession session = new MockHttpSession();
        completePart1(session);

        mockMvc.perform(post("/quiz/part/next").session(session))
                .andExpect(status().is3xxRedirection())
                .andExpect(redirectedUrl("/quiz"));

        assertEquals(
                "main-public",
                progressService.getProgress(session, LESSON_ID)
                        .getCurrentStepId()
        );
    }

    @Test
    void 未完了では次Partへ進まない() throws Exception {
        MockHttpSession session = new MockHttpSession();
        courseService.startLearning(session, LESSON_ID);

        mockMvc.perform(post("/quiz/part/next").session(session))
                .andExpect(status().is3xxRedirection());

        assertEquals(
                "class-public",
                progressService.getProgress(session, LESSON_ID)
                        .getCurrentStepId()
        );
    }

    @Test
    void 最終Part完了後に次のコードへ進むとまとめ画面になる() throws Exception {
        MockHttpSession session = new MockHttpSession();
        completeAllParts(session);

        assertEquals(
                "class-close",
                progressService.getProgress(session, LESSON_ID)
                        .getCurrentStepId()
        );

        mockMvc.perform(post("/quiz/part/next").session(session))
                .andExpect(status().is3xxRedirection());

        mockMvc.perform(get("/quiz").session(session))
                .andExpect(status().isOk())
                .andExpect(model().attribute("phase", CodeReadingPhase.SUMMARY))
                .andExpect(content().string(not(containsString(">SUMMARY<"))))
                .andExpect(content().string(not(containsString("今日読めるようになったコード"))))
                .andExpect(content().string(containsString("Helloと表示して改行する")));
    }

    @Test
    void 更新後もPart完了待機状態をセッションから復元する() throws Exception {
        MockHttpSession session = new MockHttpSession();
        completePart1(session);

        mockMvc.perform(get("/quiz").session(session))
                .andExpect(status().isOk())
                .andExpect(model().attribute("phase", CodeReadingPhase.LEARNING))
                .andExpect(content().string(containsString("public</code>")))
                .andExpect(content().string(containsString("ほかの場所からも使える")))
                .andExpect(content().string(containsString("次のコードへ")))
                .andExpect(content().string(not(containsString(
                        "MainはJavaの固定名ではなく"
                ))))
                .andExpect(content().string(not(containsString(
                        "今回は分かりやすくMain"
                ))));
    }

    @Test
    void Part2以降もPart1と同じレイアウトと正解後停止を使用する() throws Exception {
        MockHttpSession session = new MockHttpSession();
        completePart1(session);
        courseService.moveToNextPart(session, LESSON_ID);

        mockMvc.perform(get("/quiz").session(session))
                .andExpect(status().isOk())
                .andExpect(content().string(containsString(
                        "quiz-reading-code-structure"
                )))
                .andExpect(content().string(containsString(
                        "data-code-step=\"main-public\""
                )))
                .andExpect(content().string(containsString(
                        "data-quiz-answer-form=\"true\""
                )))
                .andExpect(content().string(not(containsString("今回読むコード"))))
                .andExpect(content().string(containsString("data-circuit-group=\"main-method\"")))
                .andExpect(content().string(not(containsString("data-circuit-group=\"class-declaration\""))))
                .andExpect(content().string(not(containsString("QUESTION 1 / 7"))))
                .andExpect(content().string(not(containsString("quiz-reading-step-heading"))))
                .andExpect(content().string(not(containsString("public の意味はどれですか？"))))
                .andExpect(content().string(not(containsString("現在の用語："))))
                .andExpect(content().string(containsString("data-part-complete")));

        courseService.answerCurrentItem(session, LESSON_ID, "accessible");
        LessonProgress progress = progressService.getProgress(session, LESSON_ID);
        assertEquals("main-public", progress.getCurrentStepId());
        assertTrue(progress.isAnswered());
        assertTrue(progress.isCorrect());

        mockMvc.perform(get("/quiz").session(session))
                .andExpect(content().string(not(containsString("正解です！"))))
                .andExpect(content().string(containsString("アクセス修飾子")))
                .andExpect(content().string(not(containsString("quiz-reading-step-heading"))))
                .andExpect(content().string(not(containsString("次の問題へ"))))
                .andExpect(content().string(containsString("quiz-part-circuit-step--completed")))
                .andExpect(content().string(containsString("ほかの場所からも使える")))
                .andExpect(content().string(containsString("data-part-complete")));
    }

    @Test
    void Part2は七問で不正解では進まず正解ごとに点灯する() throws Exception {
        MockHttpSession session = new MockHttpSession();
        completePart1(session);
        courseService.moveToNextPart(session, LESSON_ID);

        mockMvc.perform(post("/quiz/answer/interactive")
                        .session(session)
                        .param("targetStepId", "main-public")
                        .param("selectedOption", "no-return"))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.correct").value(false))
                .andExpect(jsonPath("$.completedCount").value(0))
                .andExpect(jsonPath("$.partCompleted").value(false));

        LessonProgress afterIncorrect =
                progressService.getProgress(session, LESSON_ID);
        assertFalse(afterIncorrect.isStepCompleted("main-public"));

        mockMvc.perform(get("/quiz").session(session))
                .andExpect(status().isOk())
                .andExpect(content().string(containsString("data-part-complete")));

        mockMvc.perform(post("/quiz/answer/interactive")
                        .session(session)
                        .param("targetStepId", "main-public")
                        .param(
                                "selectedOption",
                                "accessible"
                        ))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.correct").value(true))
                .andExpect(jsonPath("$.completedCount").value(1))
                .andExpect(jsonPath("$.partCompleted").value(false));

        courseService.moveToNextItem(session, LESSON_ID);
        mockMvc.perform(post("/quiz/answer/interactive")
                        .session(session)
                        .param("targetStepId", "static")
                        .param("selectedOption", "without-instance"))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.correct").value(true))
                .andExpect(jsonPath("$.completedCount").value(2))
                .andExpect(jsonPath("$.partCompleted").value(false));

        mockMvc.perform(get("/quiz").session(session))
                .andExpect(status().isOk())
                .andExpect(content().string(containsString(
                        "data-bulb-step=\"main-public\""
                )))
                .andExpect(content().string(containsString(
                        "quiz-part-circuit-step--completed"
                )))
                .andExpect(content().string(containsString(
                        "quiz-reading-code-meaning--visible"
                )));

        courseService.moveToNextItem(session, LESSON_ID);
        answerAll(
                session,
                "no-return", "program-entry", "multiple-strings",
                "argument-variable", "block-start"
        );
        assertEquals(
                7,
                progressService.getProgress(session, LESSON_ID)
                        .getCompletedStepIds().stream()
                        .filter(serviceStep -> serviceStep.equals("main-public")
                                || serviceStep.equals("static")
                                || serviceStep.equals("void")
                                || serviceStep.equals("main")
                                || serviceStep.equals("string-array")
                                || serviceStep.equals("args")
                                || serviceStep.equals("main-open"))
                        .count()
        );
    }

    @Test
    void Part3の完了画面に括弧とドットの補足を表示する() throws Exception {
        MockHttpSession session = new MockHttpSession();
        completePart1(session);
        courseService.moveToNextPart(session, LESSON_ID);
        completePart2(session);
        courseService.moveToNextPart(session, LESSON_ID);
        answerAll(session, "display-and-newline", "display-text", "command-end");

        mockMvc.perform(get("/quiz").session(session))
                .andExpect(content().string(containsString("System.out.println(...) は、かっこの中の内容を画面へ表示して改行します。")))
                .andExpect(content().string(containsString(". は、左側のものが持つ機能へ順番につなぐ記号です。")));
    }

    @Test
    void Part4の同じ閉じ括弧をstepIdで別々に配置して復元する() throws Exception {
        MockHttpSession session = new MockHttpSession();
        completePart1(session);
        courseService.moveToNextPart(session, LESSON_ID);
        completePart2(session);
        courseService.moveToNextPart(session, LESSON_ID);
        answerAll(session, "display-and-newline", "display-text", "command-end");
        courseService.moveToNextPart(session, LESSON_ID);
        courseService.answerCurrentItem(session, LESSON_ID, "close-main");

        mockMvc.perform(get("/quiz").session(session))
                .andExpect(status().isOk())
                .andExpect(content().string(containsString(
                        "data-step-id=\"main-close\""
                )))
                .andExpect(content().string(containsString(
                        "data-code-step=\"main-close\""
                )))
                .andExpect(content().string(containsString(
                        "data-code-step=\"class-close\""
                )))
                .andExpect(content().string(containsString(
                        "mainメソッド終了"
                )))
                .andExpect(content().string(containsString(
                        "quiz-part-circuit-step--completed"
                )));
    }

    @Test
    void まとめ画面でも導入と同じIDE風完成コードを表示する() throws Exception {
        MockHttpSession session = new MockHttpSession();
        completeAllParts(session);
        courseService.moveToNextPart(session, LESSON_ID);

        mockMvc.perform(get("/quiz").session(session))
                .andExpect(status().isOk())
                .andExpect(content().string(containsString("quiz-ide-window")))
                .andExpect(content().string(containsString("Main.java")))
                .andExpect(content().string(containsString("quiz-summary-code-row")))
                .andExpect(content().string(containsString("quiz-summary-code-line-number")))
                .andExpect(content().string(containsString("System.out.println")))
                .andExpect(content().string(not(containsString(">SUMMARY<"))))
                .andExpect(content().string(not(containsString("今日読めるようになったコード"))))
                .andExpect(content().string(containsString("quiz-summary-development-flow")))
                .andExpect(content().string(containsString("▶ Run")))
                .andExpect(content().string(containsString("プログラムを実行します")))
                .andExpect(content().string(not(containsString("data-summary-terminal"))));
    }

    @Test
    void Run成功後は段階表示用TERMINAL構造を表示する() throws Exception {
        MockHttpSession session = new MockHttpSession();
        completeAllParts(session);
        courseService.moveToNextPart(session, LESSON_ID);

        mockMvc.perform(post("/quiz/run").session(session))
                .andExpect(status().isOk())
                .andExpect(content().string(containsString("data-summary-process")))
                .andExpect(content().string(containsString("data-process-primary")))
                .andExpect(content().string(containsString("data-summary-terminal")))
                .andExpect(content().string(containsString("data-terminal-primary")))
                .andExpect(content().string(not(containsString("data-terminal-explanation"))))
                .andExpect(content().string(containsString("data-run-complete")))
                .andExpect(content().string(containsString("data-console-output=\"Hello\"")))
                .andExpect(content().string(containsString("プログラムが正常に実行されました")))
                .andExpect(content().string(not(containsString("▶ Run"))))
                .andExpect(content().string(containsString("/js/quiz-summary-run.js")));
    }

    @Test
    void Stage1完了画面は再挑戦とStage2への2操作だけを表示する() throws Exception {
        MockHttpSession session = new MockHttpSession();
        flowService.showSummary(session, LESSON_ID);

        mockMvc.perform(get("/quiz").session(session))
                .andExpect(status().isOk())
                .andExpect(content().string(containsString("このStageをもう一度")))
                .andExpect(content().string(containsString("Stage 2へ →")))
                .andExpect(content().string(not(containsString("Stage 1からやり直す"))))
                .andExpect(content().string(not(containsString("最初からやり直す"))));
    }

    @Test
    void Stage2完了画面は再挑戦とStage3への遷移とStage1からの再開を表示する() throws Exception {
        MockHttpSession session = new MockHttpSession();
        flowService.showSummary(
                session,
                CodeReadingLessonCatalog.STAGE2_LESSON_ID
        );

        mockMvc.perform(get("/quiz")
                        .param(
                                "lessonId",
                                CodeReadingLessonCatalog.STAGE2_LESSON_ID
                        )
                        .session(session))
                .andExpect(status().isOk())
                .andExpect(content().string(containsString("このStageをもう一度")))
                .andExpect(content().string(containsString("Stage 1からやり直す")))
                .andExpect(content().string(containsString("Stage 3へ →")))
                .andExpect(content().string(not(containsString("最初からやり直す"))));
    }

    @Test
    void Stage3完了画面はStage4への遷移を表示する() throws Exception {
        MockHttpSession session = new MockHttpSession();
        flowService.showSummary(
                session,
                CodeReadingLessonCatalog.STAGE3_LESSON_ID
        );

        mockMvc.perform(get("/quiz")
                        .param("lessonId", CodeReadingLessonCatalog.STAGE3_LESSON_ID)
                        .session(session))
                .andExpect(status().isOk())
                .andExpect(content().string(containsString("このStageをもう一度")))
                .andExpect(content().string(containsString("Stage 1からやり直す")))
                .andExpect(content().string(containsString("Stage 4へ →")));
    }

    @Test
    void Stage4完了画面はStage5への遷移を表示する() throws Exception {
        MockHttpSession session = new MockHttpSession();
        flowService.showSummary(
                session,
                CodeReadingLessonCatalog.STAGE4_LESSON_ID
        );

        mockMvc.perform(get("/quiz")
                        .param("lessonId", CodeReadingLessonCatalog.STAGE4_LESSON_ID)
                        .session(session))
                .andExpect(status().isOk())
                .andExpect(content().string(containsString("このStageをもう一度")))
                .andExpect(content().string(containsString("Stage 1からやり直す")))
                .andExpect(content().string(containsString("Stage 5へ →")));
    }

    @Test
    void Stage5完了画面はStage6への遷移を表示する() throws Exception {
        MockHttpSession session = new MockHttpSession();
        flowService.showSummary(
                session,
                CodeReadingLessonCatalog.STAGE5_LESSON_ID
        );

        mockMvc.perform(get("/quiz")
                        .param("lessonId", CodeReadingLessonCatalog.STAGE5_LESSON_ID)
                        .session(session))
                .andExpect(status().isOk())
                .andExpect(content().string(containsString("このStageをもう一度")))
                .andExpect(content().string(containsString("Stage 1からやり直す")))
                .andExpect(content().string(containsString("Stage 6へ →")));
    }

    @Test
    void Stage6完了画面はStage7への遷移を表示する() throws Exception {
        MockHttpSession session = new MockHttpSession();
        flowService.showSummary(
                session,
                CodeReadingLessonCatalog.STAGE6_LESSON_ID
        );

        mockMvc.perform(get("/quiz")
                        .param("lessonId", CodeReadingLessonCatalog.STAGE6_LESSON_ID)
                        .session(session))
                .andExpect(status().isOk())
                .andExpect(content().string(containsString("このStageをもう一度")))
                .andExpect(content().string(containsString("Stage 1からやり直す")))
                .andExpect(content().string(containsString("Stage 7へ →")));
    }

    @Test
    void Stage7完了画面はStage8への遷移を表示する() throws Exception {
        MockHttpSession session = new MockHttpSession();
        flowService.showSummary(
                session,
                CodeReadingLessonCatalog.STAGE7_LESSON_ID
        );

        mockMvc.perform(get("/quiz")
                        .param("lessonId", CodeReadingLessonCatalog.STAGE7_LESSON_ID)
                        .session(session))
                .andExpect(status().isOk())
                .andExpect(content().string(containsString("このStageをもう一度")))
                .andExpect(content().string(containsString("Stage 1からやり直す")))
                .andExpect(content().string(containsString("Stage 8へ →")));
    }

    @Test
    void Stage8完了画面はStage9への遷移を表示する() throws Exception {
        MockHttpSession session = new MockHttpSession();
        flowService.showSummary(
                session,
                CodeReadingLessonCatalog.STAGE8_LESSON_ID
        );

        mockMvc.perform(get("/quiz")
                        .param("lessonId", CodeReadingLessonCatalog.STAGE8_LESSON_ID)
                        .session(session))
                .andExpect(status().isOk())
                .andExpect(content().string(containsString("このStageをもう一度")))
                .andExpect(content().string(containsString("Stage 1からやり直す")))
                .andExpect(content().string(containsString("Stage 9へ →")));
    }

    @Test
    void Stage9完了画面はStage10への遷移を表示する() throws Exception {
        MockHttpSession session = new MockHttpSession();
        flowService.showSummary(session, CodeReadingLessonCatalog.STAGE9_LESSON_ID);

        mockMvc.perform(get("/quiz")
                        .param("lessonId", CodeReadingLessonCatalog.STAGE9_LESSON_ID)
                        .session(session))
                .andExpect(status().isOk())
                .andExpect(content().string(containsString("このStageをもう一度")))
                .andExpect(content().string(containsString("Stage 1からやり直す")))
                .andExpect(content().string(containsString("Stage 10へ →")));
    }

    @Test
    void Stage10完了画面はStage11への遷移を表示する() throws Exception {
        MockHttpSession session = new MockHttpSession();
        flowService.showSummary(session, CodeReadingLessonCatalog.STAGE10_LESSON_ID);

        mockMvc.perform(get("/quiz")
                        .param("lessonId", CodeReadingLessonCatalog.STAGE10_LESSON_ID)
                        .session(session))
                .andExpect(status().isOk())
                .andExpect(content().string(containsString("このStageをもう一度")))
                .andExpect(content().string(containsString("Stage 1からやり直す")))
                .andExpect(content().string(containsString("Stage 11へ →")));
    }

    @Test
    void Stage11完了画面はStage12への遷移を表示する() throws Exception {
        MockHttpSession session = new MockHttpSession();
        flowService.showSummary(session, CodeReadingLessonCatalog.STAGE11_LESSON_ID);

        mockMvc.perform(get("/quiz")
                        .param("lessonId", CodeReadingLessonCatalog.STAGE11_LESSON_ID)
                        .session(session))
                .andExpect(status().isOk())
                .andExpect(content().string(containsString("このStageをもう一度")))
                .andExpect(content().string(containsString("Stage 1からやり直す")))
                .andExpect(content().string(containsString("Stage 12へ →")));
    }

    @Test
    void Stage12完了画面はStage13への遷移を表示する() throws Exception {
        MockHttpSession session = new MockHttpSession();
        flowService.showSummary(session, CodeReadingLessonCatalog.STAGE12_LESSON_ID);

        mockMvc.perform(get("/quiz")
                        .param("lessonId", CodeReadingLessonCatalog.STAGE12_LESSON_ID)
                        .session(session))
                .andExpect(status().isOk())
                .andExpect(content().string(containsString("このStageをもう一度")))
                .andExpect(content().string(containsString("Stage 1からやり直す")))
                .andExpect(content().string(containsString("Stage 13へ →")));
    }

    @Test
    void Stage13完了画面はStage14への遷移を表示する() throws Exception {
        MockHttpSession session = new MockHttpSession();
        flowService.showSummary(session, CodeReadingLessonCatalog.STAGE13_LESSON_ID);

        mockMvc.perform(get("/quiz")
                        .param("lessonId", CodeReadingLessonCatalog.STAGE13_LESSON_ID)
                        .session(session))
                .andExpect(status().isOk())
                .andExpect(content().string(containsString("このStageをもう一度")))
                .andExpect(content().string(containsString("Stage 1からやり直す")))
                .andExpect(content().string(containsString("Stage 14へ →")));
    }

    @Test
    void Stage14完了画面はStage15への遷移を表示する() throws Exception {
        MockHttpSession session = new MockHttpSession();
        flowService.showSummary(session, CodeReadingLessonCatalog.STAGE14_LESSON_ID);

        mockMvc.perform(get("/quiz")
                        .param("lessonId", CodeReadingLessonCatalog.STAGE14_LESSON_ID)
                        .session(session))
                .andExpect(status().isOk())
                .andExpect(content().string(containsString("このStageをもう一度")))
                .andExpect(content().string(containsString("Stage 1からやり直す")))
                .andExpect(content().string(containsString("Stage 15へ →")));
    }

    @Test
    void Stage15完了画面はStage16への遷移を表示する() throws Exception {
        MockHttpSession session = new MockHttpSession();
        flowService.showSummary(session, CodeReadingLessonCatalog.STAGE15_LESSON_ID);

        mockMvc.perform(get("/quiz")
                        .param("lessonId", CodeReadingLessonCatalog.STAGE15_LESSON_ID)
                        .session(session))
                .andExpect(status().isOk())
                .andExpect(content().string(containsString("このStageをもう一度")))
                .andExpect(content().string(containsString("Stage 1からやり直す")))
                .andExpect(content().string(containsString("Stage 16へ →")));
    }

    @Test
    void Stage16完了画面は次Stageへの遷移を表示しない() throws Exception {
        MockHttpSession session = new MockHttpSession();
        flowService.showSummary(session, CodeReadingLessonCatalog.STAGE16_LESSON_ID);

        mockMvc.perform(get("/quiz")
                        .param("lessonId", CodeReadingLessonCatalog.STAGE16_LESSON_ID)
                        .session(session))
                .andExpect(status().isOk())
                .andExpect(content().string(containsString("このStageをもう一度")))
                .andExpect(content().string(containsString("Stage 1からやり直す")))
                .andExpect(content().string(not(containsString("Stage 17へ →"))));
    }

    @Test
    void Stage3をもう一度は他Stageの進捗を維持する() throws Exception {
        MockHttpSession session = new MockHttpSession();
        courseService.startLearning(session, LESSON_ID);
        courseService.startLearning(
                session,
                CodeReadingLessonCatalog.STAGE2_LESSON_ID
        );
        courseService.startLearning(
                session,
                CodeReadingLessonCatalog.STAGE3_LESSON_ID
        );
        courseService.startLearning(
                session,
                CodeReadingLessonCatalog.STAGE4_LESSON_ID
        );
        courseService.startLearning(
                session,
                CodeReadingLessonCatalog.STAGE5_LESSON_ID
        );
        courseService.startLearning(
                session,
                CodeReadingLessonCatalog.STAGE6_LESSON_ID
        );
        courseService.startLearning(
                session,
                CodeReadingLessonCatalog.STAGE7_LESSON_ID
        );
        courseService.startLearning(
                session,
                CodeReadingLessonCatalog.STAGE8_LESSON_ID
        );
        courseService.startLearning(
                session,
                CodeReadingLessonCatalog.STAGE9_LESSON_ID
        );

        mockMvc.perform(post("/quiz/reset")
                        .param(
                                "lessonId",
                                CodeReadingLessonCatalog.STAGE3_LESSON_ID
                        )
                        .session(session))
                .andExpect(status().is3xxRedirection())
                .andExpect(redirectedUrl(
                        "/quiz?lessonId="
                                + CodeReadingLessonCatalog.STAGE3_LESSON_ID
                ));

        assertEquals(
                CodeReadingPhase.LEARNING,
                flowService.getState(session, LESSON_ID).phase()
        );
        assertEquals(
                CodeReadingPhase.LEARNING,
                flowService.getState(
                        session,
                        CodeReadingLessonCatalog.STAGE2_LESSON_ID
                ).phase()
        );
        assertEquals(
                CodeReadingPhase.INTRO,
                flowService.getState(
                        session,
                        CodeReadingLessonCatalog.STAGE3_LESSON_ID
                ).phase()
        );
        assertEquals(
                CodeReadingPhase.LEARNING,
                flowService.getState(
                        session,
                        CodeReadingLessonCatalog.STAGE4_LESSON_ID
                ).phase()
        );
        assertEquals(
                CodeReadingPhase.LEARNING,
                flowService.getState(
                        session,
                        CodeReadingLessonCatalog.STAGE5_LESSON_ID
                ).phase()
        );
        assertEquals(
                CodeReadingPhase.LEARNING,
                flowService.getState(
                        session,
                        CodeReadingLessonCatalog.STAGE6_LESSON_ID
                ).phase()
        );
        assertEquals(
                CodeReadingPhase.LEARNING,
                flowService.getState(
                        session,
                        CodeReadingLessonCatalog.STAGE7_LESSON_ID
                ).phase()
        );
        assertEquals(
                CodeReadingPhase.LEARNING,
                flowService.getState(
                        session,
                        CodeReadingLessonCatalog.STAGE8_LESSON_ID
                ).phase()
        );
        assertEquals(
                CodeReadingPhase.LEARNING,
                flowService.getState(session, CodeReadingLessonCatalog.STAGE9_LESSON_ID).phase()
        );
    }

    @Test
    void Stage1からやり直すは全Stageを初期化してStage1へ戻る() throws Exception {
        MockHttpSession session = new MockHttpSession();
        courseService.startLearning(session, LESSON_ID);
        courseService.startLearning(
                session,
                CodeReadingLessonCatalog.STAGE2_LESSON_ID
        );
        courseService.startLearning(
                session,
                CodeReadingLessonCatalog.STAGE3_LESSON_ID
        );
        courseService.startLearning(
                session,
                CodeReadingLessonCatalog.STAGE4_LESSON_ID
        );
        courseService.startLearning(
                session,
                CodeReadingLessonCatalog.STAGE5_LESSON_ID
        );

        courseService.startLearning(
                session,
                CodeReadingLessonCatalog.STAGE6_LESSON_ID
        );
        courseService.startLearning(
                session,
                CodeReadingLessonCatalog.STAGE7_LESSON_ID
        );
        courseService.startLearning(
                session,
                CodeReadingLessonCatalog.STAGE8_LESSON_ID
        );
        courseService.startLearning(
                session,
                CodeReadingLessonCatalog.STAGE9_LESSON_ID
        );

        mockMvc.perform(post("/quiz/reset-all").session(session))
                .andExpect(status().is3xxRedirection())
                .andExpect(redirectedUrl("/quiz"));

        assertEquals(
                CodeReadingPhase.INTRO,
                flowService.getState(session, LESSON_ID).phase()
        );
        assertEquals(
                CodeReadingPhase.INTRO,
                flowService.getState(
                        session,
                        CodeReadingLessonCatalog.STAGE2_LESSON_ID
                ).phase()
        );
        assertEquals(
                CodeReadingPhase.INTRO,
                flowService.getState(
                        session,
                        CodeReadingLessonCatalog.STAGE3_LESSON_ID
                ).phase()
        );
        assertEquals(
                CodeReadingPhase.INTRO,
                flowService.getState(
                        session,
                        CodeReadingLessonCatalog.STAGE4_LESSON_ID
                ).phase()
        );
        assertEquals(
                CodeReadingPhase.INTRO,
                flowService.getState(
                        session,
                        CodeReadingLessonCatalog.STAGE5_LESSON_ID
                ).phase()
        );
        assertEquals(
                CodeReadingPhase.INTRO,
                flowService.getState(
                        session,
                        CodeReadingLessonCatalog.STAGE6_LESSON_ID
                ).phase()
        );
        assertEquals(
                CodeReadingPhase.INTRO,
                flowService.getState(
                        session,
                        CodeReadingLessonCatalog.STAGE7_LESSON_ID
                ).phase()
        );
        assertEquals(
                CodeReadingPhase.INTRO,
                flowService.getState(
                        session,
                        CodeReadingLessonCatalog.STAGE8_LESSON_ID
                ).phase()
        );
        assertEquals(
                CodeReadingPhase.INTRO,
                flowService.getState(session, CodeReadingLessonCatalog.STAGE9_LESSON_ID).phase()
        );
    }

    @Test
    void リセットで問題進捗と画面フェーズが導入へ戻る() throws Exception {
        MockHttpSession session = new MockHttpSession();
        completePart1(session);

        mockMvc.perform(post("/quiz/reset").session(session))
                .andExpect(status().is3xxRedirection())
                .andExpect(redirectedUrl("/quiz"));

        mockMvc.perform(get("/quiz").session(session))
                .andExpect(model().attribute("phase", CodeReadingPhase.INTRO));
        LessonProgress progress = progressService.getProgress(session, LESSON_ID);
        assertEquals("class-public", progress.getCurrentStepId());
        assertTrue(progress.getCompletedStepIds().isEmpty());
    }

    @Test
    void 旧stepを含むセッションは安全に導入へ戻る() throws Exception {
        MockHttpSession session = new MockHttpSession();
        LessonProgress oldProgress = new LessonProgress(
                LESSON_ID,
                "main-method-declaration"
        );
        oldProgress.completeStep("main-method-declaration");
        Map<String, LessonProgress> progressMap = new LinkedHashMap<>();
        progressMap.put(LESSON_ID, oldProgress);
        session.setAttribute(
                LessonProgressService.LESSON_PROGRESS_MAP,
                progressMap
        );
        Map<String, CodeReadingFlowState> flowMap = new LinkedHashMap<>();
        flowMap.put(
                LESSON_ID,
                new CodeReadingFlowState(LESSON_ID, CodeReadingPhase.LEARNING)
        );
        session.setAttribute(CodeReadingFlowService.CODE_READING_FLOW_MAP, flowMap);

        mockMvc.perform(get("/quiz").session(session))
                .andExpect(status().isOk())
                .andExpect(model().attribute("phase", CodeReadingPhase.INTRO))
                .andExpect(content().string(containsString("スタート")));

        assertEquals(
                "class-public",
                progressService.getProgress(session, LESSON_ID)
                        .getCurrentStepId()
        );
    }

    private void completePart1(MockHttpSession session) {
        courseService.startLearning(session, LESSON_ID);
        courseService.answerCurrentItem(session, LESSON_ID, "accessible");
        courseService.moveToNextItem(session, LESSON_ID);
        courseService.answerCurrentItem(session, LESSON_ID, "declare-class");
        courseService.moveToNextItem(session, LESSON_ID);
        courseService.answerCurrentItem(session, LESSON_ID, "main-class-name");
        courseService.moveToNextItem(session, LESSON_ID);
        courseService.answerCurrentItem(session, LESSON_ID, "block-start");
    }

    private void completeAllParts(MockHttpSession session) {
        completePart1(session);
        courseService.moveToNextPart(session, LESSON_ID);

        completePart2(session);
        courseService.moveToNextPart(session, LESSON_ID);

        answerAll(session, "display-and-newline", "display-text", "command-end");
        courseService.moveToNextPart(session, LESSON_ID);

        answerAll(session, "close-main", "close-class");
    }

    private void completePart2(MockHttpSession session) {
        answerAll(
                session,
                "accessible",
                "without-instance",
                "no-return",
                "program-entry",
                "multiple-strings",
                "argument-variable",
                "block-start"
        );
    }

    private void answerAll(MockHttpSession session, String... optionIds) {
        for (String optionId : optionIds) {
            courseService.answerCurrentItem(session, LESSON_ID, optionId);
            courseService.moveToNextItem(session, LESSON_ID);
        }
    }
}
