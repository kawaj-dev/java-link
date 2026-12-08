package com.javalink.service;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertTrue;
import static org.mockito.Mockito.mock;
import static org.mockito.Mockito.verify;
import static org.mockito.Mockito.verifyNoInteractions;
import static org.mockito.Mockito.verifyNoMoreInteractions;
import static org.mockito.Mockito.when;

import java.util.List;
import java.util.Map;
import java.util.Optional;
import java.util.Set;

import com.javalink.entity.LearningProgress;
import com.javalink.entity.UserAccount;
import com.javalink.model.CodeReadingPart;
import com.javalink.model.Lesson;
import com.javalink.model.LessonProgress;
import com.javalink.model.LessonStep;
import com.javalink.model.QuizQuestion;
import jakarta.servlet.http.HttpSession;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.extension.ExtendWith;
import org.mockito.Mock;
import org.mockito.junit.jupiter.MockitoExtension;

@ExtendWith(MockitoExtension.class)
class LearningProgressRestoreServiceTest {

    private static final String LESSON_ID = "stage1";

    @Mock
    private AuthenticatedUserService authenticatedUserService;

    @Mock
    private LearningProgressService learningProgressService;

    @Mock
    private LessonService lessonService;

    @Mock
    private HttpSession session;

    private LearningProgressRestoreService restoreService;

    @BeforeEach
    void setUp() {
        restoreService = new LearningProgressRestoreService(
                authenticatedUserService,
                learningProgressService,
                lessonService
        );
    }

    @Test
    void 未ログインならDB進捗を検索せず空を返す() {
        when(authenticatedUserService.findAuthenticatedUser(session))
                .thenReturn(Optional.empty());

        Optional<LessonProgress> result =
                restoreService.restoreIfAuthenticated(session, LESSON_ID);

        assertTrue(result.isEmpty());
        verifyNoInteractions(learningProgressService, lessonService);
    }

    @Test
    void ログイン済みでもDB進捗がなければ空を返す() {
        UserAccount userAccount = mock(UserAccount.class);
        when(authenticatedUserService.findAuthenticatedUser(session))
                .thenReturn(Optional.of(userAccount));
        when(learningProgressService.findProgressSnapshot(userAccount, LESSON_ID))
                .thenReturn(Optional.empty());

        Optional<LessonProgress> result =
                restoreService.restoreIfAuthenticated(session, LESSON_ID);

        assertTrue(result.isEmpty());
        verifyNoInteractions(lessonService);
    }

    @Test
    void 途中進捗は現在Stepより前のrequiredStepだけを完了済みにして復元する() {
        UserAccount userAccount = mock(UserAccount.class);
        LearningProgress storedProgress = storedProgress("third", false);
        LessonStep first = step("first", true);
        LessonStep optional = step("optional", false);
        LessonStep third = step("third", true);
        LessonStep last = step("last", true);
        Lesson lesson = lesson(first, optional, third, last);
        stubProgress(userAccount, storedProgress);
        when(lessonService.getLesson(LESSON_ID))
                .thenReturn(lesson);

        Optional<LessonProgress> result =
                restoreService.restoreIfAuthenticated(session, LESSON_ID);

        assertTrue(result.isPresent());
        LessonProgress restored = result.orElseThrow();
        assertEquals(LESSON_ID, restored.getLessonId());
        assertEquals("third", restored.getCurrentStepId());
        assertEquals(Set.of("first"), restored.getCompletedStepIds());
        assertFalse(restored.isStepCompleted("optional"));
        assertFalse(restored.isStepCompleted("third"));
        assertFalse(restored.isCompleted());
        assertEquals("", restored.getSelectedOptionId());
        assertFalse(restored.isAnswered());
        assertFalse(restored.isCorrect());
        assertFalse(restored.isProgramExecuted());
    }

    @Test
    void 完了済み進捗はすべてのrequiredStepを完了済みにして復元する() {
        UserAccount userAccount = mock(UserAccount.class);
        LearningProgress storedProgress = storedProgress("last", true);
        LessonStep first = step("first", true);
        LessonStep optional = step("optional", false);
        LessonStep last = step("last", true);
        Lesson lesson = lesson(first, optional, last);
        stubProgress(userAccount, storedProgress);
        when(lessonService.getLesson(LESSON_ID))
                .thenReturn(lesson);

        Optional<LessonProgress> result =
                restoreService.restoreIfAuthenticated(session, LESSON_ID);

        assertTrue(result.isPresent());
        LessonProgress restored = result.orElseThrow();
        assertEquals("last", restored.getCurrentStepId());
        assertEquals(Set.of("first", "last"), restored.getCompletedStepIds());
        assertFalse(restored.isStepCompleted("optional"));
        assertTrue(restored.isCompleted());
    }

    @Test
    void 詳細形式はDBに保存された完了済みStepだけを復元する() {
        UserAccount userAccount = mock(UserAccount.class);
        LearningProgress storedProgress = storedProgress("third", false);
        Lesson lesson = lesson(
                step("first", true),
                step("second", true),
                step("third", true),
                step("last", true)
        );
        stubDetailedProgress(
                userAccount,
                storedProgress,
                Set.of("first", "second")
        );
        when(lessonService.getLesson(LESSON_ID)).thenReturn(lesson);

        LessonProgress restored = restoreService
                .restoreIfAuthenticated(session, LESSON_ID)
                .orElseThrow();

        assertEquals(Set.of("first", "second"), restored.getCompletedStepIds());
        assertFalse(restored.isStepCompleted("third"));
        assertFalse(restored.isStepCompleted("last"));
        assertFalse(restored.isAnswered());
        assertFalse(restored.isCorrect());
        verify(learningProgressService)
                .findProgressSnapshot(userAccount, LESSON_ID);
        verifyNoMoreInteractions(learningProgressService);
    }

    @Test
    void 詳細形式で現在Stepが完了済みなら次のStepを操作できる() {
        UserAccount userAccount = mock(UserAccount.class);
        LearningProgress storedProgress = storedProgress("second", false);
        Lesson lesson = lesson(
                step("first", true),
                step("second", true),
                step("third", true)
        );
        stubDetailedProgress(
                userAccount,
                storedProgress,
                Set.of("first", "second")
        );
        when(lessonService.getLesson(LESSON_ID)).thenReturn(lesson);

        LessonProgress restored = restoreService
                .restoreIfAuthenticated(session, LESSON_ID)
                .orElseThrow();
        CodeReadingPart part = part("first", "second", "third");
        CodeReadingPartService partService = new CodeReadingPartService(
                mock(CodeReadingLessonCatalog.class)
        );

        assertTrue(restored.isAnswered());
        assertTrue(restored.isCorrect());
        assertEquals("", restored.getSelectedOptionId());
        assertEquals("third", partService.findActionableStepId(restored, part));
    }

    @Test
    void 詳細形式で未確認の現在Stepだけが操作対象になる() {
        UserAccount userAccount = mock(UserAccount.class);
        LearningProgress storedProgress = storedProgress("second", false);
        Lesson lesson = lesson(
                step("first", true),
                step("second", true),
                step("third", true)
        );
        stubDetailedProgress(userAccount, storedProgress, Set.of("first"));
        when(lessonService.getLesson(LESSON_ID)).thenReturn(lesson);

        LessonProgress restored = restoreService
                .restoreIfAuthenticated(session, LESSON_ID)
                .orElseThrow();
        CodeReadingPart part = part("first", "second", "third");
        CodeReadingPartService partService = new CodeReadingPartService(
                mock(CodeReadingLessonCatalog.class)
        );

        assertEquals("second", partService.findActionableStepId(restored, part));
        assertFalse(restored.isStepCompleted("third"));
    }

    @Test
    void 詳細形式はPart境界をまたいだ完了状態をそのまま復元する() {
        UserAccount userAccount = mock(UserAccount.class);
        LearningProgress storedProgress = storedProgress("part2-first", false);
        Lesson lesson = lesson(
                step("part1-first", true),
                step("part1-last", true),
                step("part2-first", true),
                step("part2-last", true)
        );
        stubDetailedProgress(
                userAccount,
                storedProgress,
                Set.of("part1-first", "part1-last")
        );
        when(lessonService.getLesson(LESSON_ID)).thenReturn(lesson);

        LessonProgress restored = restoreService
                .restoreIfAuthenticated(session, LESSON_ID)
                .orElseThrow();

        assertEquals("part2-first", restored.getCurrentStepId());
        assertEquals(
                Set.of("part1-first", "part1-last"),
                restored.getCompletedStepIds()
        );
        assertFalse(restored.isStepCompleted("part2-first"));
    }

    @Test
    void 詳細形式のStep0件は最初のStepなら未完了のまま復元する() {
        UserAccount userAccount = mock(UserAccount.class);
        LearningProgress storedProgress = storedProgress("first", false);
        Lesson lesson = lesson(step("first", true), step("last", true));
        stubDetailedProgress(userAccount, storedProgress, Set.of());
        when(lessonService.getLesson(LESSON_ID)).thenReturn(lesson);

        LessonProgress restored = restoreService
                .restoreIfAuthenticated(session, LESSON_ID)
                .orElseThrow();

        assertTrue(restored.getCompletedStepIds().isEmpty());
        assertFalse(restored.isAnswered());
        assertFalse(restored.isCompleted());
    }

    @Test
    void 詳細形式のStep0件で現在位置が後続Stepなら矛盾として復元しない() {
        UserAccount userAccount = mock(UserAccount.class);
        LearningProgress storedProgress = storedProgress("last", false);
        Lesson lesson = lesson(step("first", true), step("last", true));
        stubDetailedProgress(userAccount, storedProgress, Set.of());
        when(lessonService.getLesson(LESSON_ID)).thenReturn(lesson);

        Optional<LessonProgress> result =
                restoreService.restoreIfAuthenticated(session, LESSON_ID);

        assertTrue(result.isEmpty());
    }

    @Test
    void 詳細形式にLesson未登録のStepがあれば復元しない() {
        UserAccount userAccount = mock(UserAccount.class);
        LearningProgress storedProgress = storedProgress("last", false);
        Lesson lesson = lesson(step("first", true), step("last", true));
        stubDetailedProgress(
                userAccount,
                storedProgress,
                Set.of("first", "unknown")
        );
        when(lessonService.getLesson(LESSON_ID)).thenReturn(lesson);

        Optional<LessonProgress> result =
                restoreService.restoreIfAuthenticated(session, LESSON_ID);

        assertTrue(result.isEmpty());
    }

    @Test
    void 詳細形式のLesson完了は全requiredStepが保存済みの場合だけ復元する() {
        UserAccount userAccount = mock(UserAccount.class);
        LearningProgress storedProgress = storedProgress("last", true);
        Lesson lesson = lesson(step("first", true), step("last", true));
        stubDetailedProgress(
                userAccount,
                storedProgress,
                Set.of("first", "last")
        );
        when(lessonService.getLesson(LESSON_ID)).thenReturn(lesson);

        LessonProgress restored = restoreService
                .restoreIfAuthenticated(session, LESSON_ID)
                .orElseThrow();

        assertTrue(restored.isCompleted());
        assertEquals(Set.of("first", "last"), restored.getCompletedStepIds());
    }

    @Test
    void 詳細形式のLesson完了でrequiredStepが不足していれば復元しない() {
        UserAccount userAccount = mock(UserAccount.class);
        LearningProgress storedProgress = storedProgress("last", true);
        Lesson lesson = lesson(step("first", true), step("last", true));
        stubDetailedProgress(userAccount, storedProgress, Set.of("last"));
        when(lessonService.getLesson(LESSON_ID)).thenReturn(lesson);

        Optional<LessonProgress> result =
                restoreService.restoreIfAuthenticated(session, LESSON_ID);

        assertTrue(result.isEmpty());
    }

    @Test
    void DBの現在StepがLessonに存在しなければ空を返す() {
        UserAccount userAccount = mock(UserAccount.class);
        LearningProgress storedProgress = storedProgress("missing", false);
        Lesson lesson = lesson(step("first", true), step("last", true));
        stubProgress(userAccount, storedProgress);
        when(lessonService.getLesson(LESSON_ID))
                .thenReturn(lesson);

        Optional<LessonProgress> result =
                restoreService.restoreIfAuthenticated(session, LESSON_ID);

        assertTrue(result.isEmpty());
    }

    @Test
    void 完了済みでも現在Stepが最後のrequiredStepでなければ空を返す() {
        UserAccount userAccount = mock(UserAccount.class);
        LearningProgress storedProgress = storedProgress("first", true);
        Lesson lesson = lesson(step("first", true), step("last", true));
        stubProgress(userAccount, storedProgress);
        when(lessonService.getLesson(LESSON_ID))
                .thenReturn(lesson);

        Optional<LessonProgress> result =
                restoreService.restoreIfAuthenticated(session, LESSON_ID);

        assertTrue(result.isEmpty());
    }

    @Test
    void Stage4の詳細進捗は確認済みStepだけを復元する() {
        String stage4LessonId = CodeReadingLessonCatalog.STAGE4_LESSON_ID;
        UserAccount userAccount = mock(UserAccount.class);
        LearningProgress storedProgress = storedProgress("condition-signal", false);
        Set<String> completedStepIds = Set.of(
                "class-public",
                "class-keyword",
                "class-name",
                "class-open",
                "main-public",
                "static",
                "void",
                "main",
                "string-array",
                "args",
                "main-open",
                "signal-string-type",
                "signal-name",
                "signal-assignment",
                "signal-blue-literal",
                "signal-semicolon",
                "if-keyword"
        );
        when(authenticatedUserService.findAuthenticatedUser(session))
                .thenReturn(Optional.of(userAccount));
        when(learningProgressService.findProgressSnapshot(
                userAccount,
                stage4LessonId
        )).thenReturn(Optional.of(
                new LearningProgressService.ProgressSnapshot(
                        storedProgress,
                        completedStepIds,
                        true
                )
        ));
        when(lessonService.getLesson(stage4LessonId))
                .thenReturn(new CodeReadingLessonCatalog().getLesson(stage4LessonId));

        LessonProgress restored = restoreService.restoreIfAuthenticated(
                session,
                stage4LessonId
        ).orElseThrow();

        assertEquals("condition-signal", restored.getCurrentStepId());
        assertEquals(completedStepIds, restored.getCompletedStepIds());
        assertFalse(restored.isStepCompleted("condition-signal"));
        assertFalse(restored.isStepCompleted("equals-method"));
        assertFalse(restored.isCompleted());
    }

    @Test
    void Stage5の詳細進捗は確認済みStepと現在位置を復元する() {
        String stage5LessonId = CodeReadingLessonCatalog.STAGE5_LESSON_ID;
        UserAccount userAccount = mock(UserAccount.class);
        LearningProgress storedProgress = storedProgress("condition-i", false);
        Set<String> completedStepIds = Set.of(
                "class-public",
                "class-keyword",
                "class-name",
                "class-open",
                "main-public",
                "static",
                "void",
                "main",
                "string-array",
                "args",
                "main-open",
                "for-keyword",
                "loop-int",
                "initial-i",
                "initial-assignment",
                "initial-one",
                "initial-separator"
        );
        when(authenticatedUserService.findAuthenticatedUser(session))
                .thenReturn(Optional.of(userAccount));
        when(learningProgressService.findProgressSnapshot(
                userAccount,
                stage5LessonId
        )).thenReturn(Optional.of(
                new LearningProgressService.ProgressSnapshot(
                        storedProgress,
                        completedStepIds,
                        true
                )
        ));
        when(lessonService.getLesson(stage5LessonId))
                .thenReturn(new CodeReadingLessonCatalog().getLesson(stage5LessonId));

        LessonProgress restored = restoreService.restoreIfAuthenticated(
                session,
                stage5LessonId
        ).orElseThrow();

        assertEquals("condition-i", restored.getCurrentStepId());
        assertEquals(completedStepIds, restored.getCompletedStepIds());
        assertFalse(restored.isStepCompleted("condition-i"));
        assertFalse(restored.isStepCompleted("increment"));
        assertFalse(restored.isCompleted());
    }

    @Test
    void Stage6の詳細進捗は配列Stepと現在位置を復元する() {
        String lessonId = CodeReadingLessonCatalog.STAGE6_LESSON_ID;
        UserAccount userAccount = mock(UserAccount.class);
        LearningProgress storedProgress = storedProgress("scores-length", false);
        Set<String> completedStepIds = Set.of(
                "class-public",
                "class-keyword",
                "class-name",
                "class-open",
                "main-public",
                "static",
                "void",
                "main",
                "string-array",
                "args",
                "main-open",
                "int-array-type",
                "scores-name",
                "scores-assignment",
                "scores-initializer",
                "scores-semicolon",
                "for-keyword",
                "loop-int",
                "initial-i",
                "initial-assignment",
                "initial-zero",
                "initial-separator",
                "condition-i",
                "less-than"
        );
        when(authenticatedUserService.findAuthenticatedUser(session))
                .thenReturn(Optional.of(userAccount));
        when(learningProgressService.findProgressSnapshot(
                userAccount,
                lessonId
        )).thenReturn(Optional.of(
                new LearningProgressService.ProgressSnapshot(
                        storedProgress,
                        completedStepIds,
                        true
                )
        ));
        when(lessonService.getLesson(lessonId))
                .thenReturn(new CodeReadingLessonCatalog().getLesson(lessonId));

        LessonProgress restored = restoreService.restoreIfAuthenticated(
                session,
                lessonId
        ).orElseThrow();

        assertEquals("scores-length", restored.getCurrentStepId());
        assertEquals(completedStepIds, restored.getCompletedStepIds());
        assertFalse(restored.isStepCompleted("scores-length"));
        assertFalse(restored.isStepCompleted("scores-element"));
        assertFalse(restored.isCompleted());
    }

    @Test
    void Stage7の詳細進捗はメソッドStepと現在位置を復元する() {
        String lessonId = CodeReadingLessonCatalog.STAGE7_LESSON_ID;
        UserAccount userAccount = mock(UserAccount.class);
        LearningProgress storedProgress = storedProgress("add-return-type", false);
        Set<String> completedStepIds = Set.of(
                "class-public", "class-keyword", "class-name", "class-open",
                "main-public", "main-static", "main-void", "main-name",
                "main-string-array", "main-args", "main-open",
                "result-int", "result-name", "result-assignment", "add-call",
                "actual-argument-10", "actual-argument-20", "result-semicolon",
                "print-command", "result-use", "print-semicolon", "main-close",
                "add-public", "add-static"
        );
        when(authenticatedUserService.findAuthenticatedUser(session))
                .thenReturn(Optional.of(userAccount));
        when(learningProgressService.findProgressSnapshot(
                userAccount,
                lessonId
        )).thenReturn(Optional.of(
                new LearningProgressService.ProgressSnapshot(
                        storedProgress,
                        completedStepIds,
                        true
                )
        ));
        when(lessonService.getLesson(lessonId))
                .thenReturn(new CodeReadingLessonCatalog().getLesson(lessonId));

        LessonProgress restored = restoreService.restoreIfAuthenticated(
                session,
                lessonId
        ).orElseThrow();

        assertEquals("add-return-type", restored.getCurrentStepId());
        assertEquals(completedStepIds, restored.getCompletedStepIds());
        assertFalse(restored.isStepCompleted("add-return-type"));
        assertFalse(restored.isStepCompleted("return-keyword"));
        assertFalse(restored.isCompleted());
    }

    @Test
    void Stage8の詳細進捗は車ごとの完了Stepと現在位置を復元する() {
        String lessonId = CodeReadingLessonCatalog.STAGE8_LESSON_ID;
        UserAccount userAccount = mock(UserAccount.class);
        LearningProgress storedProgress = storedProgress("car1-color-field", false);
        Set<String> completedStepIds = Set.of(
                "class-public", "class-keyword", "class-name", "class-open",
                "main-public", "main-static", "main-void", "main-name",
                "main-string-array", "main-args", "main-open",
                "car1-type", "car1-name", "car1-assignment", "car1-new",
                "car1-constructor", "car1-semicolon",
                "car2-type", "car2-name", "car2-assignment", "car2-new",
                "car2-constructor", "car2-semicolon", "car1-field-owner"
        );
        when(authenticatedUserService.findAuthenticatedUser(session))
                .thenReturn(Optional.of(userAccount));
        when(learningProgressService.findProgressSnapshot(
                userAccount,
                lessonId
        )).thenReturn(Optional.of(
                new LearningProgressService.ProgressSnapshot(
                        storedProgress,
                        completedStepIds,
                        true
                )
        ));
        when(lessonService.getLesson(lessonId))
                .thenReturn(new CodeReadingLessonCatalog().getLesson(lessonId));

        LessonProgress restored = restoreService.restoreIfAuthenticated(
                session,
                lessonId
        ).orElseThrow();

        assertEquals("car1-color-field", restored.getCurrentStepId());
        assertEquals(completedStepIds, restored.getCompletedStepIds());
        assertFalse(restored.isStepCompleted("car1-color-field"));
        assertFalse(restored.isStepCompleted("car2-color-field"));
        assertFalse(restored.isCompleted());
    }

    @Test
    void Stage9の詳細進捗はコンストラクタの完了Stepと現在位置を復元する() {
        String lessonId = CodeReadingLessonCatalog.STAGE9_LESSON_ID;
        UserAccount userAccount = mock(UserAccount.class);
        LearningProgress storedProgress = storedProgress("this-color-field", false);
        Set<String> completedStepIds = Set.of(
                "class-public", "class-keyword", "class-name", "class-open",
                "main-public", "main-static", "main-void", "main-name",
                "main-string-array", "main-args", "main-open",
                "car1-type", "car1-name", "car1-assignment", "car1-new",
                "car1-constructor", "car1-argument", "car1-semicolon",
                "car2-type", "car2-name", "car2-assignment", "car2-new",
                "car2-constructor", "car2-argument", "car2-semicolon",
                "car1-method-owner", "car1-show-color", "car1-call-semicolon",
                "car2-method-owner", "car2-show-color", "car2-call-semicolon",
                "main-close", "main-class-close", "car-class-keyword",
                "car-class-name", "car-class-open", "color-string-type",
                "color-field-name", "color-field-semicolon", "constructor-name",
                "constructor-parameter-type", "constructor-parameter-name",
                "constructor-open", "this-keyword"
        );
        when(authenticatedUserService.findAuthenticatedUser(session))
                .thenReturn(Optional.of(userAccount));
        when(learningProgressService.findProgressSnapshot(userAccount, lessonId))
                .thenReturn(Optional.of(new LearningProgressService.ProgressSnapshot(
                        storedProgress,
                        completedStepIds,
                        true
                )));
        when(lessonService.getLesson(lessonId))
                .thenReturn(new CodeReadingLessonCatalog().getLesson(lessonId));

        LessonProgress restored = restoreService.restoreIfAuthenticated(session, lessonId).orElseThrow();

        assertEquals("this-color-field", restored.getCurrentStepId());
        assertEquals(completedStepIds, restored.getCompletedStepIds());
        assertFalse(restored.isStepCompleted("this-color-field"));
        assertFalse(restored.isStepCompleted("parameter-color"));
        assertFalse(restored.isCompleted());
    }

    @Test
    void Stage10の詳細進捗はprivateフィールドまでの完了Stepと現在位置を復元する() {
        String lessonId = CodeReadingLessonCatalog.STAGE10_LESSON_ID;
        UserAccount userAccount = mock(UserAccount.class);
        LearningProgress storedProgress = storedProgress("color-private", false);
        Set<String> completedStepIds = Set.of(
                "class-public", "class-keyword", "class-name", "class-open",
                "main-public", "main-static", "main-void", "main-name",
                "main-string-array", "main-args", "main-open",
                "car-type", "car-name", "car-assignment", "car-new",
                "car-constructor", "car-argument", "car-semicolon",
                "print-before-command", "getter-before-owner",
                "getter-before-call", "print-before-semicolon",
                "setter-owner", "setter-call", "setter-argument",
                "setter-call-semicolon", "print-after-command",
                "getter-after-owner", "getter-after-call",
                "print-after-semicolon", "main-close", "main-class-close",
                "car-class-keyword", "car-class-name", "car-class-open"
        );
        when(authenticatedUserService.findAuthenticatedUser(session))
                .thenReturn(Optional.of(userAccount));
        when(learningProgressService.findProgressSnapshot(userAccount, lessonId))
                .thenReturn(Optional.of(new LearningProgressService.ProgressSnapshot(
                        storedProgress,
                        completedStepIds,
                        true
                )));
        when(lessonService.getLesson(lessonId))
                .thenReturn(new CodeReadingLessonCatalog().getLesson(lessonId));

        LessonProgress restored = restoreService.restoreIfAuthenticated(
                session,
                lessonId
        ).orElseThrow();

        assertEquals("color-private", restored.getCurrentStepId());
        assertEquals(completedStepIds, restored.getCompletedStepIds());
        assertFalse(restored.isStepCompleted("color-private"));
        assertFalse(restored.isStepCompleted("getter-name"));
        assertFalse(restored.isCompleted());
    }

    @Test
    void Stage11の詳細進捗は完了Stepと現在位置を復元する() {
        String lessonId = CodeReadingLessonCatalog.STAGE11_LESSON_ID;
        UserAccount userAccount = mock(UserAccount.class);
        LearningProgress storedProgress = storedProgress("class-keyword", false);
        Set<String> completedStepIds = Set.of("class-public");
        when(authenticatedUserService.findAuthenticatedUser(session))
                .thenReturn(Optional.of(userAccount));
        when(learningProgressService.findProgressSnapshot(userAccount, lessonId))
                .thenReturn(Optional.of(new LearningProgressService.ProgressSnapshot(
                        storedProgress,
                        completedStepIds,
                        true
                )));
        when(lessonService.getLesson(lessonId))
                .thenReturn(new CodeReadingLessonCatalog().getLesson(lessonId));

        LessonProgress restored = restoreService.restoreIfAuthenticated(
                session,
                lessonId
        ).orElseThrow();

        assertEquals("class-keyword", restored.getCurrentStepId());
        assertEquals(completedStepIds, restored.getCompletedStepIds());
        assertTrue(restored.isStepCompleted("class-public"));
        assertFalse(restored.isStepCompleted("class-keyword"));
        assertFalse(restored.isCompleted());
    }

    @Test
    void Stage12の詳細進捗は完了Stepと現在位置を復元する() {
        String lessonId = CodeReadingLessonCatalog.STAGE12_LESSON_ID;
        UserAccount userAccount = mock(UserAccount.class);
        LearningProgress storedProgress = storedProgress("class-keyword", false);
        Set<String> completedStepIds = Set.of("class-public");
        when(authenticatedUserService.findAuthenticatedUser(session))
                .thenReturn(Optional.of(userAccount));
        when(learningProgressService.findProgressSnapshot(userAccount, lessonId))
                .thenReturn(Optional.of(new LearningProgressService.ProgressSnapshot(
                        storedProgress, completedStepIds, true)));
        when(lessonService.getLesson(lessonId))
                .thenReturn(new CodeReadingLessonCatalog().getLesson(lessonId));

        LessonProgress restored = restoreService.restoreIfAuthenticated(session, lessonId)
                .orElseThrow();

        assertEquals("class-keyword", restored.getCurrentStepId());
        assertEquals(completedStepIds, restored.getCompletedStepIds());
        assertTrue(restored.isStepCompleted("class-public"));
        assertFalse(restored.isStepCompleted("class-keyword"));
        assertFalse(restored.isCompleted());
    }

    @Test
    void Stage13の詳細進捗は完了Stepと現在位置を復元する() {
        String lessonId = CodeReadingLessonCatalog.STAGE13_LESSON_ID;
        UserAccount userAccount = mock(UserAccount.class);
        LearningProgress storedProgress = storedProgress("class-keyword", false);
        Set<String> completedStepIds = Set.of("class-public");
        when(authenticatedUserService.findAuthenticatedUser(session))
                .thenReturn(Optional.of(userAccount));
        when(learningProgressService.findProgressSnapshot(userAccount, lessonId))
                .thenReturn(Optional.of(new LearningProgressService.ProgressSnapshot(
                        storedProgress, completedStepIds, true)));
        when(lessonService.getLesson(lessonId))
                .thenReturn(new CodeReadingLessonCatalog().getLesson(lessonId));

        LessonProgress restored = restoreService.restoreIfAuthenticated(session, lessonId)
                .orElseThrow();

        assertEquals("class-keyword", restored.getCurrentStepId());
        assertEquals(completedStepIds, restored.getCompletedStepIds());
        assertTrue(restored.isStepCompleted("class-public"));
        assertFalse(restored.isStepCompleted("class-keyword"));
        assertFalse(restored.isCompleted());
    }

    @Test
    void Stage14の詳細進捗は完了Stepと現在位置を復元する() {
        String lessonId = CodeReadingLessonCatalog.STAGE14_LESSON_ID;
        UserAccount userAccount = mock(UserAccount.class);
        LearningProgress storedProgress = storedProgress("class-keyword", false);
        Set<String> completedStepIds = Set.of("class-public");
        when(authenticatedUserService.findAuthenticatedUser(session))
                .thenReturn(Optional.of(userAccount));
        when(learningProgressService.findProgressSnapshot(userAccount, lessonId))
                .thenReturn(Optional.of(new LearningProgressService.ProgressSnapshot(
                        storedProgress, completedStepIds, true)));
        when(lessonService.getLesson(lessonId))
                .thenReturn(new CodeReadingLessonCatalog().getLesson(lessonId));

        LessonProgress restored = restoreService.restoreIfAuthenticated(session, lessonId)
                .orElseThrow();

        assertEquals("class-keyword", restored.getCurrentStepId());
        assertEquals(completedStepIds, restored.getCompletedStepIds());
        assertTrue(restored.isStepCompleted("class-public"));
        assertFalse(restored.isStepCompleted("class-keyword"));
        assertFalse(restored.isCompleted());
    }

    @Test
    void Stage15の詳細進捗は完了Stepと現在位置を復元する() {
        String lessonId = CodeReadingLessonCatalog.STAGE15_LESSON_ID;
        UserAccount userAccount = mock(UserAccount.class);
        LearningProgress storedProgress = storedProgress("class-keyword", false);
        Set<String> completedStepIds = Set.of("class-public");
        when(authenticatedUserService.findAuthenticatedUser(session))
                .thenReturn(Optional.of(userAccount));
        when(learningProgressService.findProgressSnapshot(userAccount, lessonId))
                .thenReturn(Optional.of(new LearningProgressService.ProgressSnapshot(
                        storedProgress, completedStepIds, true)));
        when(lessonService.getLesson(lessonId))
                .thenReturn(new CodeReadingLessonCatalog().getLesson(lessonId));

        LessonProgress restored = restoreService.restoreIfAuthenticated(session, lessonId)
                .orElseThrow();

        assertEquals("class-keyword", restored.getCurrentStepId());
        assertEquals(completedStepIds, restored.getCompletedStepIds());
        assertTrue(restored.isStepCompleted("class-public"));
        assertFalse(restored.isStepCompleted("class-keyword"));
        assertFalse(restored.isCompleted());
    }

    @Test
    void Stage16の詳細進捗は完了Stepと現在位置を復元する() {
        String lessonId = CodeReadingLessonCatalog.STAGE16_LESSON_ID;
        UserAccount userAccount = mock(UserAccount.class);
        LearningProgress storedProgress = storedProgress("class-keyword", false);
        Set<String> completedStepIds = Set.of("class-public");
        when(authenticatedUserService.findAuthenticatedUser(session))
                .thenReturn(Optional.of(userAccount));
        when(learningProgressService.findProgressSnapshot(userAccount, lessonId))
                .thenReturn(Optional.of(new LearningProgressService.ProgressSnapshot(
                        storedProgress, completedStepIds, true)));
        when(lessonService.getLesson(lessonId))
                .thenReturn(new CodeReadingLessonCatalog().getLesson(lessonId));

        LessonProgress restored = restoreService.restoreIfAuthenticated(session, lessonId)
                .orElseThrow();

        assertEquals("class-keyword", restored.getCurrentStepId());
        assertEquals(completedStepIds, restored.getCompletedStepIds());
        assertTrue(restored.isStepCompleted("class-public"));
        assertFalse(restored.isStepCompleted("class-keyword"));
        assertFalse(restored.isCompleted());
    }

    @Test
    void ログインユーザーの複数Lessonを一括スナップショットから復元する() {
        String secondLessonId = "stage2";
        UserAccount userAccount = mock(UserAccount.class);
        LearningProgress firstProgress = storedProgress("first", false);
        LearningProgress secondProgress = storedProgress("last", true);
        when(authenticatedUserService.findAuthenticatedUser(session))
                .thenReturn(Optional.of(userAccount));
        when(learningProgressService.findProgressSnapshots(userAccount))
                .thenReturn(Map.of(
                        LESSON_ID,
                        new LearningProgressService.ProgressSnapshot(
                                firstProgress,
                                Set.of(),
                                true
                        ),
                        secondLessonId,
                        new LearningProgressService.ProgressSnapshot(
                                secondProgress,
                                Set.of("first", "last"),
                                true
                        )
                ));
        when(lessonService.getLesson(LESSON_ID))
                .thenReturn(lesson(step("first", true), step("last", true)));
        when(lessonService.getLesson(secondLessonId))
                .thenReturn(new Lesson(
                        secondLessonId,
                        "Stage 2",
                        "description",
                        "",
                        List.of(step("first", true), step("last", true))
                ));

        Map<String, LessonProgress> result =
                restoreService.restoreAllIfAuthenticated(
                        session,
                        List.of(LESSON_ID, secondLessonId)
                );

        assertEquals(2, result.size());
        assertFalse(result.get(LESSON_ID).isCompleted());
        assertTrue(result.get(secondLessonId).isCompleted());
        verify(learningProgressService).findProgressSnapshots(userAccount);
    }

    private void stubProgress(
            UserAccount userAccount,
            LearningProgress storedProgress
    ) {
        when(authenticatedUserService.findAuthenticatedUser(session))
                .thenReturn(Optional.of(userAccount));
        when(learningProgressService.findProgressSnapshot(userAccount, LESSON_ID))
                .thenReturn(Optional.of(
                        new LearningProgressService.ProgressSnapshot(
                                storedProgress,
                                Set.of(),
                                false
                        )
                ));
    }

    private void stubDetailedProgress(
            UserAccount userAccount,
            LearningProgress storedProgress,
            Set<String> completedStepIds
    ) {
        when(authenticatedUserService.findAuthenticatedUser(session))
                .thenReturn(Optional.of(userAccount));
        when(learningProgressService.findProgressSnapshot(userAccount, LESSON_ID))
                .thenReturn(Optional.of(
                        new LearningProgressService.ProgressSnapshot(
                                storedProgress,
                                completedStepIds,
                                true
                        )
                ));
    }

    private LearningProgress storedProgress(
            String currentStepId,
            boolean completed
    ) {
        LearningProgress progress = new LearningProgress();
        progress.setCurrentStepId(currentStepId);
        progress.setCompleted(completed);
        return progress;
    }

    private LessonStep step(String id, boolean required) {
        return new LessonStep(
                id,
                1,
                id,
                "",
                id,
                "",
                mock(QuizQuestion.class),
                required
        );
    }

    private Lesson lesson(LessonStep... steps) {
        return new Lesson(
                LESSON_ID,
                "Test lesson",
                "Test description",
                "",
                List.of(steps)
        );
    }

    private CodeReadingPart part(String... stepIds) {
        return new CodeReadingPart(
                "part-1",
                1,
                "Part 1",
                List.of(),
                "",
                List.of(stepIds),
                List.of(stepIds),
                List.of(),
                ""
        );
    }
}
