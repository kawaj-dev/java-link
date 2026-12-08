package com.javalink.controller;

import static org.hamcrest.Matchers.contains;
import static org.hamcrest.Matchers.containsString;
import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.mockito.ArgumentMatchers.any;
import static org.mockito.Mockito.when;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.get;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.content;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.model;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.status;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.view;

import com.javalink.service.CodeReadingLessonCatalog;
import com.javalink.service.CodeReadingStageProgressService;
import com.javalink.service.CodeReadingStageProgressService.StageLearningStatus;
import com.javalink.service.CodeReadingStageProgressService.StageProgress;
import jakarta.servlet.http.HttpSession;
import java.util.Map;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.test.autoconfigure.web.servlet.WebMvcTest;
import org.springframework.context.annotation.Import;
import org.springframework.test.context.bean.override.mockito.MockitoBean;
import org.springframework.test.web.servlet.MockMvc;

@WebMvcTest(CodeReadingIndexController.class)
@Import(CodeReadingLessonCatalog.class)
class CodeReadingIndexControllerTest {

    @Autowired
    private MockMvc mockMvc;

    @MockitoBean
    private CodeReadingStageProgressService stageProgressService;

    @BeforeEach
    void setUpProgress() {
        when(stageProgressService.getStageProgresses(any(HttpSession.class)))
                .thenReturn(Map.ofEntries(
                        Map.entry("hello-program-reading", notStarted()),
                        Map.entry("variable-program-reading", notStarted()),
                        Map.entry("operator-program-reading", notStarted()),
                        Map.entry("conditional-program-reading", notStarted()),
                        Map.entry("loop-program-reading", notStarted()),
                        Map.entry("array-program-reading", notStarted()),
                        Map.entry("method-program-reading", notStarted()),
                        Map.entry("car-instance-reading", notStarted()),
                        Map.entry("constructor-program-reading", notStarted()),
                        Map.entry("encapsulation-program-reading", notStarted()),
                        Map.entry("inheritance-program-reading", notStarted()),
                        Map.entry("override-program-reading", notStarted()),
                        Map.entry("polymorphism-program-reading", notStarted()),
                        Map.entry("abstract-class-program-reading", notStarted()),
                        Map.entry("interface-program-reading", notStarted()),
                        Map.entry("exception-program-reading", notStarted())
                ));
    }

    @Test
    void 目次にStage1から16を教材定義の順番で表示する() throws Exception {
        mockMvc.perform(get("/quiz/stages"))
                .andExpect(status().isOk())
                .andExpect(view().name("code-reading-index"))
                .andExpect(model().attribute("stages", contains(
                        new CodeReadingIndexController.StageIndexItem(
                                "hello-program-reading",
                                "Stage 1",
                                "「Hello」と表示するプログラムを読めるようになろう",
                                "クラスとmainメソッドを作り、文字列を画面に表示する基本のコードを学びます。",
                                "未学習", "is-not-started", 0),
                        new CodeReadingIndexController.StageIndexItem(
                                "variable-program-reading",
                                "Stage 2",
                                "変数を使って年齢を表示しよう",
                                "int型の変数に整数を代入し、その値を利用して表示する流れを学びます。",
                                "未学習", "is-not-started", 0),
                        new CodeReadingIndexController.StageIndexItem(
                                "operator-program-reading",
                                "Stage 3",
                                "演算子を使って計算しよう",
                                "変数と演算子を使って計算し、その結果を表示するコードを学びます。",
                                "未学習", "is-not-started", 0),
                        new CodeReadingIndexController.StageIndexItem(
                                "conditional-program-reading",
                                "Stage 4",
                                "信号を見て行動を決めよう",
                                "if・elseによる条件分岐と、equals()による文字列の比較を学びます。",
                                "未学習", "is-not-started", 0),
                        new CodeReadingIndexController.StageIndexItem(
                                "loop-program-reading",
                                "Stage 5",
                                "繰り返し処理を使って数字を表示しよう",
                                "for文を使って処理を繰り返し、変数の値が変化する仕組みを学びます。",
                                "未学習", "is-not-started", 0),
                        new CodeReadingIndexController.StageIndexItem(
                                "array-program-reading",
                                "Stage 6",
                                "配列を使って複数の数字を表示しよう",
                                "配列に複数の値をまとめ、for文を使って各要素を順番に表示するコードを学びます。",
                                "未学習", "is-not-started", 0),
                        new CodeReadingIndexController.StageIndexItem(
                                "method-program-reading",
                                "Stage 7",
                                "メソッドを使って計算結果を表示しよう",
                                "メソッドに値を渡して計算し、戻り値を受け取って表示するコードを学びます。",
                                "未学習", "is-not-started", 0),
                        new CodeReadingIndexController.StageIndexItem(
                                "car-instance-reading",
                                "Stage 8",
                                "クラスから2台の車を作ってみよう",
                                "同じクラスから2つの独立したインスタンスを作り、フィールドとメソッドを使うコードを学びます。",
                                "未学習", "is-not-started", 0),
                        new CodeReadingIndexController.StageIndexItem(
                                "constructor-program-reading",
                                "Stage 9",
                                "コンストラクタを使って車の色を設定しよう",
                                "コンストラクタへ色を渡してインスタンスを初期化し、thisでフィールドを指定するコードを学びます。",
                                "未学習", "is-not-started", 0),
                        new CodeReadingIndexController.StageIndexItem(
                                "encapsulation-program-reading",
                                "Stage 10",
                                "メソッドを使って車の色を変更しよう",
                                "privateフィールドとgetter・setterを使い、メソッドを通して車の色を取得・変更するコードを学びます。",
                                "未学習", "is-not-started", 0),
                        new CodeReadingIndexController.StageIndexItem(
                                "inheritance-program-reading",
                                "Stage 11",
                                "継承を使って電気自動車を作ろう",
                                "Carを継承したElectricCarを作り、継承したメソッドとサブクラス独自のメソッドを学びます。",
                                "未学習", "is-not-started", 0),
                        new CodeReadingIndexController.StageIndexItem(
                                "override-program-reading",
                                "Stage 12",
                                "オーバーライドを使って乗り物ごとの動作を変えよう",
                                "Vehicleのmove()をCarとAirplaneでオーバーライドし、乗り物ごとに異なる動作を定義します。",
                                "未学習", "is-not-started", 0),
                        new CodeReadingIndexController.StageIndexItem(
                                "polymorphism-program-reading",
                                "Stage 13",
                                "多態性を使って乗り物を動かそう",
                                "共通のVehicle型からCarとAirplaneを扱い、実際のインスタンスに応じたmove()が実行される多態性を学びます。",
                                "未学習", "is-not-started", 0),
                        new CodeReadingIndexController.StageIndexItem(
                                "abstract-class-program-reading",
                                "Stage 14",
                                "抽象クラスを使って乗り物の共通ルールを作ろう",
                                "abstractで乗り物の共通ルールを宣言し、CarとAirplaneで具体的なmove()を実装する仕組みを学びます。",
                                "未学習", "is-not-started", 0),
                        new CodeReadingIndexController.StageIndexItem(
                                "interface-program-reading",
                                "Stage 15",
                                "インターフェースを使って乗り物の共通ルールを定めよう",
                                "interfaceで共通ルールを宣言し、CarとAirplaneがimplementsでmove()を実装する仕組みを学びます。",
                                "未学習", "is-not-started", 0),
                        new CodeReadingIndexController.StageIndexItem(
                                "exception-program-reading",
                                "Stage 16",
                                "例外処理を使ってエラーに対応しよう",
                                "try・catchで整数の0除算による例外に対応し、処理を継続する流れを学びます。",
                                "未学習", "is-not-started", 0)
                )))
                .andExpect(content().string(containsString("コードを左から読む")))
                .andExpect(content().string(containsString("学習の目次")));
    }

    @Test
    void 各Stageの既存URLへのリンクを表示する() throws Exception {
        mockMvc.perform(get("/quiz/stages"))
                .andExpect(status().isOk())
                .andExpect(result -> assertEquals(
                        16,
                        countOccurrences(
                                result.getResponse().getContentAsString(),
                                "class=\"code-reading-stage-card "
                        )
                ))
                .andExpect(content().string(containsString(
                        "href=\"/quiz?lessonId=hello-program-reading\"")))
                .andExpect(content().string(containsString(
                        "href=\"/quiz?lessonId=variable-program-reading\"")))
                .andExpect(content().string(containsString(
                        "href=\"/quiz?lessonId=operator-program-reading\"")))
                .andExpect(content().string(containsString(
                        "href=\"/quiz?lessonId=conditional-program-reading\"")))
                .andExpect(content().string(containsString(
                        "href=\"/quiz?lessonId=loop-program-reading\"")))
                .andExpect(content().string(containsString(
                        "href=\"/quiz?lessonId=array-program-reading\"")))
                .andExpect(content().string(containsString(
                        "href=\"/quiz?lessonId=method-program-reading\"")))
                .andExpect(content().string(containsString(
                        "href=\"/quiz?lessonId=car-instance-reading\"")))
                .andExpect(content().string(containsString(
                        "href=\"/quiz?lessonId=constructor-program-reading\"")))
                .andExpect(content().string(containsString(
                        "href=\"/quiz?lessonId=encapsulation-program-reading\"")))
                .andExpect(content().string(containsString(
                        "href=\"/quiz?lessonId=inheritance-program-reading\"")))
                .andExpect(content().string(containsString(
                        "href=\"/quiz?lessonId=override-program-reading\"")))
                .andExpect(content().string(containsString(
                        "href=\"/quiz?lessonId=polymorphism-program-reading\"")))
                .andExpect(content().string(containsString(
                        "href=\"/quiz?lessonId=abstract-class-program-reading\"")))
                .andExpect(content().string(containsString(
                        "href=\"/quiz?lessonId=interface-program-reading\"")))
                .andExpect(content().string(containsString(
                        "href=\"/quiz?lessonId=exception-program-reading\"")));
    }

    @Test
    void 各Stageの学習状況と進捗率を表示する() throws Exception {
        when(stageProgressService.getStageProgresses(any(HttpSession.class)))
                .thenReturn(Map.ofEntries(
                        Map.entry("hello-program-reading",
                                new StageProgress(StageLearningStatus.COMPLETED, 100)),
                        Map.entry("variable-program-reading",
                                new StageProgress(StageLearningStatus.IN_PROGRESS, 30)),
                        Map.entry("operator-program-reading", notStarted()),
                        Map.entry("conditional-program-reading", notStarted()),
                        Map.entry("loop-program-reading", notStarted()),
                        Map.entry("array-program-reading", notStarted()),
                        Map.entry("method-program-reading", notStarted()),
                        Map.entry("car-instance-reading", notStarted()),
                        Map.entry("constructor-program-reading", notStarted()),
                        Map.entry("encapsulation-program-reading", notStarted()),
                        Map.entry("inheritance-program-reading", notStarted()),
                        Map.entry("override-program-reading", notStarted()),
                        Map.entry("polymorphism-program-reading", notStarted()),
                        Map.entry("abstract-class-program-reading", notStarted()),
                        Map.entry("interface-program-reading", notStarted()),
                        Map.entry("exception-program-reading", notStarted())
                ));

        mockMvc.perform(get("/quiz/stages"))
                .andExpect(status().isOk())
                .andExpect(content().string(containsString("✓ 学習完了")))
                .andExpect(content().string(containsString("学習中")))
                .andExpect(content().string(containsString("未学習")))
                .andExpect(content().string(containsString("100%")))
                .andExpect(content().string(containsString("30%")))
                .andExpect(content().string(containsString(
                        "aria-valuenow=\"30\""
                )));
    }

    private static int countOccurrences(String text, String target) {
        return (text.length() - text.replace(target, "").length()) / target.length();
    }

    private static StageProgress notStarted() {
        return new StageProgress(StageLearningStatus.NOT_STARTED, 0);
    }
}
