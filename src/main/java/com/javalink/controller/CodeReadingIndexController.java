package com.javalink.controller;

import com.javalink.model.Lesson;
import com.javalink.service.CodeReadingLessonCatalog;
import com.javalink.service.CodeReadingStageProgressService;
import com.javalink.service.CodeReadingStageProgressService.StageProgress;
import jakarta.servlet.http.HttpSession;
import java.util.List;
import java.util.Map;
import org.springframework.stereotype.Controller;
import org.springframework.ui.Model;
import org.springframework.web.bind.annotation.GetMapping;

/**
 * 「コードを左から読む」のStage目次を表示するControllerです。
 */
@Controller
public class CodeReadingIndexController {

    private static final Map<String, String> STAGE_DESCRIPTIONS = Map.ofEntries(
            Map.entry(CodeReadingLessonCatalog.STAGE1_LESSON_ID,
                    "クラスとmainメソッドを作り、文字列を画面に表示する基本のコードを学びます。"),
            Map.entry(CodeReadingLessonCatalog.STAGE2_LESSON_ID,
                    "int型の変数に整数を代入し、その値を利用して表示する流れを学びます。"),
            Map.entry(CodeReadingLessonCatalog.STAGE3_LESSON_ID,
                    "変数と演算子を使って計算し、その結果を表示するコードを学びます。"),
            Map.entry(CodeReadingLessonCatalog.STAGE4_LESSON_ID,
                    "if・elseによる条件分岐と、equals()による文字列の比較を学びます。"),
            Map.entry(CodeReadingLessonCatalog.STAGE5_LESSON_ID,
                    "for文を使って処理を繰り返し、変数の値が変化する仕組みを学びます。"),
            Map.entry(CodeReadingLessonCatalog.STAGE6_LESSON_ID,
                    "配列に複数の値をまとめ、for文を使って各要素を順番に表示するコードを学びます。"),
            Map.entry(CodeReadingLessonCatalog.STAGE7_LESSON_ID,
                    "メソッドに値を渡して計算し、戻り値を受け取って表示するコードを学びます。"),
            Map.entry(CodeReadingLessonCatalog.STAGE8_LESSON_ID,
                    "同じクラスから2つの独立したインスタンスを作り、フィールドとメソッドを使うコードを学びます。"),
            Map.entry(CodeReadingLessonCatalog.STAGE9_LESSON_ID,
                    "コンストラクタへ色を渡してインスタンスを初期化し、thisでフィールドを指定するコードを学びます。"),
            Map.entry(CodeReadingLessonCatalog.STAGE10_LESSON_ID,
                    "privateフィールドとgetter・setterを使い、メソッドを通して車の色を取得・変更するコードを学びます。"),
            Map.entry(CodeReadingLessonCatalog.STAGE11_LESSON_ID,
                    "Carを継承したElectricCarを作り、継承したメソッドとサブクラス独自のメソッドを学びます。"),
            Map.entry(CodeReadingLessonCatalog.STAGE12_LESSON_ID,
                    "Vehicleのmove()をCarとAirplaneでオーバーライドし、乗り物ごとに異なる動作を定義します。"),
            Map.entry(CodeReadingLessonCatalog.STAGE13_LESSON_ID,
                    "共通のVehicle型からCarとAirplaneを扱い、実際のインスタンスに応じたmove()が実行される多態性を学びます。"),
            Map.entry(CodeReadingLessonCatalog.STAGE14_LESSON_ID,
                    "abstractで乗り物の共通ルールを宣言し、CarとAirplaneで具体的なmove()を実装する仕組みを学びます。"),
            Map.entry(CodeReadingLessonCatalog.STAGE15_LESSON_ID,
                    "interfaceで共通ルールを宣言し、CarとAirplaneがimplementsでmove()を実装する仕組みを学びます。"),
            Map.entry(CodeReadingLessonCatalog.STAGE16_LESSON_ID,
                    "try・catchで整数の0除算による例外に対応し、処理を継続する流れを学びます。")
    );

    private final CodeReadingLessonCatalog lessonCatalog;
    private final CodeReadingStageProgressService stageProgressService;

    public CodeReadingIndexController(
            CodeReadingLessonCatalog lessonCatalog,
            CodeReadingStageProgressService stageProgressService
    ) {
        this.lessonCatalog = lessonCatalog;
        this.stageProgressService = stageProgressService;
    }

    @GetMapping("/quiz/stages")
    public String showIndex(Model model, HttpSession session) {
        Map<String, StageProgress> progressByLessonId =
                stageProgressService.getStageProgresses(session);
        List<StageIndexItem> stages = lessonCatalog.getLessons().stream()
                .map(lesson -> toStageIndexItem(
                        lesson,
                        progressByLessonId.getOrDefault(
                                lesson.id(),
                                new StageProgress(
                                        CodeReadingStageProgressService
                                                .StageLearningStatus.NOT_STARTED,
                                        0
                                )
                        )
                ))
                .toList();
        model.addAttribute("stages", stages);
        return "code-reading-index";
    }

    private StageIndexItem toStageIndexItem(
            Lesson lesson,
            StageProgress progress
    ) {
        return new StageIndexItem(
                lesson.id(),
                lesson.title(),
                lesson.description(),
                STAGE_DESCRIPTIONS.getOrDefault(lesson.id(), lesson.description()),
                progress.status().getLabel(),
                progress.status().getCssClass(),
                progress.percentage()
        );
    }

    public record StageIndexItem(
            String lessonId,
            String stageName,
            String title,
            String description,
            String statusLabel,
            String statusCssClass,
            int progressPercentage
    ) {
    }
}
